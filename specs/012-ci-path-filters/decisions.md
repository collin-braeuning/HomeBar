# Decisions: Run Only the Tests a Change Needs (012)

Every call made while specifying this feature. **Owner** means Collin decided it. **Agent** means a
call made under the agreed split, with its reason; any of them can be overturned. ★ marks agent calls
about what the checks promise or what is in scope. This was specified overnight with nobody to ask, so
every ★ call is the recommended answer and is **pending Collin's review**.

## For Collin to review

| # | Call (recommendation taken) | If you pick otherwise |
|---|---|---|
| A2 ★ | A platform job that doesn't run shows as **skipped** under its usual name, which GitHub counts as passing. No ruleset change. | The alternative is one always-running "Tests passed" gate job as the only required check. You'd change the ruleset by hand: Settings → Rules → Rulesets → **Main** → Require status checks to pass → remove `Catalog parity`, `iOS state-layer tests` and `Android state-layer tests`, add the gate's name, keep `Linked issue`, Save. Nothing else would improve. |
| A3 ★ | The path table in [contracts/path-rules.md](./contracts/path-rules.md): `ios/` → iOS, `android/` → Android, `specs/contracts/` → both; docs, feature specs (`specs/NNN-*`), `.specify/` (the constitution), `.claude/`, `scripts/`, `Brewfile`, `.githooks/`, root `*.md`, `linked-issue.yml`, `actionlint.yaml` → neither. So **constitution-only and spec-only pull requests run no platform tests**. | Making specs run both would bring back the waits the issue is about on every spec PR. Making `scripts/` run both costs a full run on verify-script changes that catalog parity already tests. |
| A4 ★ | A path the table doesn't name runs **everything**. | Running nothing for unknown paths would be faster for new kinds of file, but a forgotten folder that the apps do read would then skip tests silently. |
| A5 ★ | Lint follows the same rules: skipped for docs-only and `specs/contracts/`-only pull requests. It isn't required. | Always running lint costs about a minute of Linux per pull request and catches nothing on a docs change. |
| A9 ★ | Scope: the iOS runner, its image and timeout are untouched (that is #46). This feature stops the iOS job from running when nothing iOS changed; it doesn't explain or fix the 15-minute waits when it does run. | Folding #46's runner change in would make this a much larger change with Mac setup steps; better as its own item. |
| A10 ★ | No label or manual "run everything" switch on a pull request. | A `workflow_dispatch` or `ci:full` label is a small follow-up if you find you want it. Today, touching `tests.yml` or `Makefile` runs everything, and so does `make test` locally. |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Only run tests when a relevant folder changes; an iOS-only fix needn't run Android (issue #61). | spec Input, US1 |
| O2 | Run the full Spec Kit flow on every unplanned board item, with a plan on the issue and the "has plan" label (2026-12-25). | this folder |
| O3 | Overnight, take the recommended answer for product questions and record them for review (2026-12-18). | spec Clarifications |
| O4 | A push to `main` follows the same path rules as a pull request (2026-12-26). Replaces A1, which ran every job on `main`: the project has one maintainer, and iOS changes in most pull requests, so the extra run isn't worth it. | FR-006, research R6 |

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A2 ★ – A5 ★, A9 ★, A10 ★ | See "For Collin to review" above. | | spec Clarifications |
| A1 | Replaced by O4. | | |
| A6 | On a pull request, "changed" means `git diff --name-only --no-renames HEAD^1 HEAD` on the pull request's merge commit, checked out with `fetch-depth: 2`. | The merge commit's first parent is the current base tip, so this is exactly what the pull request changes in what it would merge into, with no API call or extra permission. `--no-renames` counts both sides of a move. | research R2, FR-001 |
| A7 | If classifying fails, or the checkout isn't a merge commit, every job runs. Dependent jobs use `!cancelled() && (needs.changes.result != 'success' \|\| … != 'false')`, and the step uses `shell: bash` for `pipefail`. | A skipped required check counts as passing, so a broken classifier that skipped jobs would let untested code merge. | research R5, FR-007 |
| A8 | Catalog parity is never filtered, and it runs the path rules' self-test. | It takes seconds, it's required, and it's the natural home of the self-test. | research R4, FR-005, FR-008 |
| A11 | No third-party action (`dorny/paths-filter`, `tj-actions/changed-files`); plain `git` and a Python script. | Supply chain: `tj-actions/changed-files` was compromised in March 2025. Plain git needs no pinning, and the repo already avoids third-party actions apart from `gradle/actions`. | research R2 |
| A12 | The rules live in `scripts/ci-changed-areas.py`, with recorded cases in this folder's `contracts/path-cases.json` and a `make verify-ci-paths` target. | Principle I wants falsifiable claims; inline YAML can only be tested by opening pull requests. Matches the existing `scripts/verify-*.py` style. Not under `specs/contracts/`, which is for app contracts both platforms read. | research R3, FR-008 |
| A13 | A change to the rules' own script runs everything once. | Cheap insurance on a rare change; the self-test is the main guard. | path-rules.md rule 5 |
| A14 | No `edited` trigger for retargeted stacked pull requests. | The ruleset's "up to date with `main`" rule forces a fresh push, and so a fresh run, before a retargeted pull request can merge; `edited` would rerun the iOS job on every description edit. | research R7 |
| A15 | The `changes` job isn't added to the required checks. | If it fails, everything runs (A7), so its result is already reflected in the required checks. | research R5 |
| A16 | Job names, `runs-on`, steps and caches of the existing jobs don't change. | The required check names are what the ruleset matches; the runner is #46's. | FR-009 |
| A17 | Matching is by whole folder name, case-sensitive; first rule wins per file; results are ORed across files. | Avoids `iosx/` matching `ios/`; first-match order lets `specs/contracts/` win over `specs/`. | path-rules.md |
| A18 | The contract carries its own `pathRulesVersion`, not a `schemaVersion`. | The constitution's version rule is for `specs/contracts/`; this is CI, not an app contract. | path-rules.md |
| A19 | On `main`, "changed" means the diff from `github.event.before` to the new tip. | Merging a stack is one push of several merges, so the last merge's first parent would hide every pull request but one. | research R6, FR-006 |

## Analysis (speckit-analyze, 2026-12-25)

Fixed during analysis:
- The lint answer in Clarifications said "anything shared", which contradicted rule 1 (`specs/contracts/`
  doesn't run lint). Reworded.
- T007 was marked parallel while editing the same file as T006; the README part is now its own
  parallel task (T008).
- SC-004 (then: a push to `main` runs all four jobs; changed by O4) had no verifying task; added to T010.
- US3 scenario 2 (rules script runs everything) is now named in T005.

Left open, on purpose:
- US3's independent test (make the classifier fail on a test branch) needs a throwaway push and isn't
  a task; the expression is checked by reading it (T006). Worth one manual try if you want proof.
- Constitution merge gates 1 and 2 hold, but an environment-only break (a new runner image, a failed
  download) now shows on the next change touching that platform, not on every pull
  request. Recorded in plan.md's Constitution Check; no amendment proposed.

## Second analysis, on top of the IBA stack (speckit-analyze, 2026-12-25)

Run again before building, against the code as it is after PR #105. The fixes below were applied
without waiting for the owner, who was away; each can be overturned.

| # | Severity | Finding | What was done |
|---|---|---|---|
| B1 | High | If the `changes` job succeeded but set no output, `== 'true'` would skip the platform jobs, and a skipped job counts as passing. FR-007 didn't cover it. | The jobs test `!= 'false'` instead, so an empty answer runs them. FR-007, R5 and T006 say so. |
| B2 | Low | Git quotes paths with accented letters, so `docs/Piña.png` would match no rule and run everything. Safe, but not what the table says. | `core.quotePath=false` on the diff. |
| B3 | Low | SC-001 promised no iOS job in 100% of cases, which FR-007's fail-safe contradicts. | SC-001 excludes runs where the files couldn't be worked out. |
| B4 | Low | R4's list of scripts and the branch base were out of date. | Updated. Neither test suite reads anything new outside its own folder and `specs/contracts/`. |
| B5 | Note | `main`'s ruleset was read again: same four required checks, "up to date" still on. | Nothing to do. |

No constitution conflicts. All 9 requirements have a task.

Found while building: when `git diff` fails, the step fails but has already written `false` for every
area, because the script read an empty list. The jobs still run, because their `if:` also checks that
the `changes` job succeeded. Both halves of that condition are needed.

## Related items

- **#46 Run the iOS test job on a self-hosted Mac runner** (open). Its PR #47 was **closed without
  merging** on Dec 23 (the board notes say merged; GitHub says not), so `tests.yml` on `main` still
  runs iOS on the hosted `xcode-27` image with no `timeout-minutes`. Both items edit the `ios` job.
  If #46 is picked up again, its fork guard (`if: github.event_name == 'push' || …head.repo.full_name
  == github.repository`) has to be combined with this feature's `if:` using `&&`, not replace it, and
  the job name must stay `iOS state-layer tests`. This feature makes #46 less urgent: only pull
  requests that touch iOS, shared contracts or CI wait for the iOS runner.
- **Every spec PR** (#24, #26, #27, #53, #55 and tonight's 013–017): once this merges, a spec-only pull
  request skips both platform jobs. Pull requests that edit `specs/contracts/` still run both.
- **#86 retire `recipes.schema.json`** (spec 013): deletes a file under `specs/contracts/`, so it will
  run both platforms (rule 1). Correct, since the Android `Recipe` comment points at it.
- **#50 / #84 catalog formats**: change both catalog copies and fixtures under `specs/contracts/`, so
  they run everything. No conflict.
- **Linked issue** (`linked-issue.yml`): untouched, still always runs and still required.
- No other board item is known to touch `.github/workflows/` or `scripts/`. If another item adds a
  `make verify-*` target first, merge the `Makefile` `test` line by hand.
