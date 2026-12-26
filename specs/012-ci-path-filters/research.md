# Research: Run Only the Tests a Change Needs (012)

## R1 - Why not a `paths:` filter on the workflow

**Decision**: Keep `on: pull_request` unfiltered and skip jobs with a job-level `if:`.

**Rationale**: `main`'s ruleset (read 2026-12-25) requires `Catalog parity`, `iOS state-layer tests`,
`Android state-layer tests` and `Linked issue`. When a workflow-level `paths:` or `paths-ignore:`
filter skips the whole workflow, GitHub creates no check runs at all, and a required check that never
reports stays "Expected — waiting for status" forever, so the pull request can't merge. A job skipped
by its own `if:` creates a check run under the job's `name:` with conclusion `skipped`, which GitHub
counts as passing for a required check. The job names don't change, so the ruleset needs no edit.

**Alternatives considered**:
- *`paths:` on the workflow.* Rejected for the reason above.
- *One always-running gate job ("Tests passed") that is the only required check.* It works, but the
  ruleset would have to drop three required checks and add one, which the owner would have to do by
  hand in the GitHub settings. It adds a job and changes nothing the `if:` approach doesn't already
  give. Kept as the fallback if GitHub ever stops counting skipped jobs as passing.

## R2 - How to work out the changed files

**Decision**: A small `changes` job checks out the pull request's merge commit with `fetch-depth: 2`
and runs `git diff --name-only --no-renames HEAD^1 HEAD`, with `core.quotePath` off so a path with an
accented letter is matched like any other.

**Rationale**: For `pull_request`, `actions/checkout` checks out `refs/pull/<n>/merge`, the merge
of the pull request into the current tip of its base branch. Its first parent is that base tip, so
the diff against `HEAD^1` is exactly what the pull request changes in what it would merge into
(FR-001), with no API call and no token beyond `contents: read`. Depth 2 fetches the merge commit and
both its parents, nothing more. `--no-renames` lists a rename as a deletion plus an addition, so both
folders count. If `HEAD^2` doesn't exist (not a merge commit), the step treats it as "can't tell" and
runs everything (FR-007).

**Alternatives considered**:
- *`dorny/paths-filter` or `tj-actions/changed-files`.* Rejected: a third-party action would run with
  the workflow's token on every pull request, and `tj-actions/changed-files` was compromised in a
  supply-chain attack in March 2025. Pinning by SHA would contain that, but plain `git` needs no
  pinning and the repo already uses only `actions/*`, `gradle/actions` and Docker images it names by
  version.
- *`gh api repos/.../pulls/<n>/files`.* Works, but needs `pull-requests: read` and paginates. Git
  already has the answer locally.
- *`github.event.pull_request.base.sha`.* That is the base when the pull request was opened or last
  synced, not necessarily the current tip. The merge commit is what GitHub tests.

## R3 - Where the rules live

**Decision**: A Python script, `scripts/ci-changed-areas.py`, reads paths on stdin and prints
`ios=`, `android=`, `lint=` lines. `--self-test` runs every case in
`specs/012-ci-path-filters/contracts/path-cases.json`. A Makefile target, `verify-ci-paths`, runs the
self-test, and catalog parity runs that target.

**Rationale**: Principle I wants every behavioural claim falsifiable. Rules written inline in YAML
can only be tested by opening pull requests; a script can be tested in a second, on any machine, and
in CI on every pull request. It follows the existing `scripts/verify-*.py` style (`python3 -I`, root
found from the script's own path, stdlib only). Python 3 is on `ubuntu-latest`.

**Alternatives considered**:
- *A `case` statement in the workflow's shell step.* Shorter, but untestable outside a real run.
- *Cases under `specs/contracts/fixtures/`.* Rejected: that folder holds app contracts that both
  platforms read, and anything there runs both platforms and falls under the `schemaVersion` rule.

## R4 - Which files can affect which job

Found by reading what each job runs:

- **iOS** runs `make ios-build-for-testing`, `make ios-test-without-building` and
  `make ios-test-turkish-without-building`: everything under `ios/`, plus `Makefile`.
  `ios/HomeBarTests/FixtureLoader.swift` reads `specs/contracts/fixtures/` and
  `specs/contracts/screenshots/scenarios.json` from the repository at test time.
- **Android** runs `make android-test`: everything under `android/`, plus `Makefile`.
  `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`, `MatchEngineTest.kt` and
  `MeasureFormatterTest.kt` read `../../specs/contracts/...` at test time.
- **Lint** runs SwiftLint (`.swiftlint.yml` includes only `ios`) and `make lint-android`
  (`git ls-files` of `android/*.kt`/`*.kts`, rules from `android/.editorconfig`).
- **Catalog parity** runs the `make verify-*` targets, which read `scripts/`, both catalog copies,
  `specs/contracts/` and some feature contracts. It is never filtered.
- `scripts/` holds the verify scripts, the catalog and screenshot authoring scripts, and the local
  `capture-duo-screenshots.sh`; neither platform job runs any of them.
- Neither suite reads anything in a feature folder (`specs/NNN-*/`); references there are comments.

## R5 - Keeping a broken classifier from skipping tests

**Decision**: The platform jobs and lint use
`if: ${{ !cancelled() && (needs.changes.result != 'success' || needs.changes.outputs.<area> != 'false') }}`.
The classification step runs with `shell: bash` so a failure anywhere in the pipe fails the step.

**Rationale**: By default a job whose `needs` failed is skipped, and a skipped required check counts
as passing, so a failing `changes` job would have let every pull request through untested. With
`!cancelled()` replacing the implicit `success()`, a failed `changes` job leads to a full run instead
(FR-007). Testing for `!= 'false'` rather than `== 'true'` covers the other gap: a `changes` job that
succeeds but sets no output leaves the value empty, and an empty value must run the job. `!cancelled()` keeps a superseded run (concurrency cancel) from starting jobs. GitHub's
default shell for an unnamed `run` on Linux is `bash -e {0}`, without `pipefail`; naming
`shell: bash` gives `bash --noprofile --norc -eo pipefail {0}`, so `git diff | python3` fails if
either side fails.

## R6 - Push to `main` and other events

*Changed 2026-12-26 by the owner (O4). Before, a push to `main` ran every job.*

**Decision**: A push to `main` follows the same path rules. The `changes` job fetches the commit
`main` was at before the push (`github.event.before`) and diffs it against the new tip.

**Rationale**: The ruleset makes a pull request be up to date with `main` before it merges, so its
own checks already tested what lands. A platform the push doesn't touch has the same code and
fixtures as when it was last tested. iOS changes in most pull requests, so an environment-only break
still shows soon.

`HEAD^1` is not enough on `main`. Merging a stack is one push holding a merge commit per pull
request: on 2026-12-26, PRs #55 and #102 to #105 arrived as a single push, and `HEAD^1` would have
shown only #105. A rebase merge of several commits has the same problem. If the earlier commit can't
be fetched, the step fails and every job runs (FR-007).

## R7 - Stacked pull requests after a retarget

**Decision**: No `edited` trigger.

**Rationale**: Retargeting fires `pull_request` `edited`, which `tests.yml` doesn't listen for, so the
last result (computed against the old base) stays. It can't merge on that result: the ruleset requires
the branch to be up to date with `main`, and once its base has merged into `main`, the branch is
behind and has to take `main` in. That push (`synchronize`) reruns the checks against `main`. Adding
`edited` would rerun every job, the iOS job included, on every description edit.
