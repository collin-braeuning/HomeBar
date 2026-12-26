# Implementation Plan: Run Only the Tests a Change Needs

**Branch**: `012-ci-path-filters` (stacked on `101-iba-catalog-switch`, PR #105) | **Date**: 2026-12-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/012-ci-path-filters/spec.md`

## Summary

A new `changes` job at the front of `tests.yml` works out which areas a pull request touches, from
`git diff` against the merge commit's first parent, through a small tested script. The iOS, Android
and lint jobs depend on it and skip themselves with a job-level `if:` when their area isn't touched.
A skipped job still reports under its own name and counts as passing, so `main`'s required checks need
no change. Catalog parity always runs and gains a step that tests the path rules. A push to `main`
follows the same rules, compared with `main` before the push. Any failure to classify runs everything.

## Technical Context

**Language/Version**: GitHub Actions YAML; Python 3 (stdlib only), as the other `scripts/verify-*.py`

**Primary Dependencies**: None new. `actions/checkout@v7`, already used. No third-party action

**Storage**: N/A

**Testing**: `make verify-ci-paths` (the recorded cases), run locally and in catalog parity

**Target Platform**: GitHub-hosted `ubuntu-latest` for the new job; the platform jobs' runners are unchanged

**Project Type**: CI configuration for two native mobile apps

**Performance Goals**: The `changes` job finishes in well under a minute; skipped jobs cost nothing

**Constraints**: Required check names unchanged (`Catalog parity`, `iOS state-layer tests`,
`Android state-layer tests`, `Linked issue`); no ruleset change; no new token permissions

**Scale/Scope**: One workflow file, one new script, one Makefile target, one README line

## Constitution Check

| Clause | Result |
|---|---|
| I. Spec-governed | Pass. This spec and the implementation share a branch, which Principle I allows. Every rule is falsifiable by a recorded case (FR-008). |
| II, III, IV, VI | Not applicable: no app code, contract or slice changes. Nothing under `specs/contracts/` changes, so no `schemaVersion` bump. |
| V. State-layer tests, merge gates 1 and 2 | Pass, with one recorded trade. Gates 1 and 2 still hold: any change to a platform's code, or to the shared fixtures, runs that platform (rules 1 to 3), and any unknown file runs both (rule 7). What changes is that a pull request no longer re-tests a platform it didn't touch. Its code and fixtures are the same as when a run last tested them, because any change to them runs it (research R6). An environment-only break (a new runner image, a dependency download failing) now shows on the next change that touches that platform, rather than on every pull request. |
| VII. Narrow and finished; Compliance (simplest approach) | Pass. The simpler `paths:` filter doesn't work with required checks (research R1). The script is about 60 lines, and exists so the rules can be tested (research R3). |
| Merge gate 6 (screenshots) | Not applicable: no screen changes. |
| Agent conduct | No other spec, contract or the constitution is edited. |

Checked again after the design below: no change.

## Project Structure

### Documentation (this feature)

```text
specs/012-ci-path-filters/
├── spec.md
├── decisions.md
├── plan.md
├── research.md
├── quickstart.md
├── contracts/
│   ├── path-rules.md       # the rule table (the contract)
│   └── path-cases.json     # recorded cases the script must pass
├── checklists/requirements.md
└── tasks.md
```

There is no `data-model.md`: the only entity is three yes/no outputs of one job, described in
`contracts/path-rules.md`, "Output".

### Source Code (repository root)

```text
scripts/ci-changed-areas.py       # new: paths on stdin → ios=/android=/lint=; --self-test
Makefile                          # new target verify-ci-paths; added to `test` and .PHONY
.github/workflows/tests.yml       # new `changes` job; needs/if on ios, android, lint; self-test step in catalog-parity
README.md                         # one line on what CI runs
```

**Structure Decision**: The rules live in a script beside the other verify scripts so they can be
tested without opening pull requests (research R3).

## Design

### `scripts/ci-changed-areas.py`

- Reads paths from stdin, one per line; strips trailing whitespace and skips blank lines.
- Applies [contracts/path-rules.md](./contracts/path-rules.md) rules 1 to 7 in order, first match per
  file, and ORs the results across files.
- Prints exactly `ios=<true|false>`, `android=<true|false>`, `lint=<true|false>`, lowercase, one per
  line, in that order. Exit 0.
- `--self-test`: loads `ROOT / "specs/012-ci-path-filters/contracts/path-cases.json"` (`ROOT` from
  `Path(__file__).resolve().parent.parent`, as `scripts/verify-unit-coverage.py` does), runs every case
  through the same function, checks `pathRulesVersion` equals the script's own constant and the
  contract's `**pathRulesVersion**`, prints `FAIL <id>: got … expected …` for each failure and exits 1
  if any failed, else prints `<n> path cases pass.`
- Module docstring names the contract and says the table wins if they disagree.

### `.github/workflows/tests.yml`

Shape of the change (comments abbreviated here; the file's existing comment style applies):

```yaml
jobs:
  changes:
    name: Changed areas
    runs-on: ubuntu-latest
    timeout-minutes: 5
    outputs:
      ios: ${{ steps.areas.outputs.ios }}
      android: ${{ steps.areas.outputs.android }}
      lint: ${{ steps.areas.outputs.lint }}
    steps:
      - uses: actions/checkout@v7
        with:
          fetch-depth: 2          # the PR merge commit and both parents
          persist-credentials: false
      - name: Work out which areas this change touches
        id: areas
        shell: bash               # -eo pipefail, so a failure in the pipe fails the step
        env:
          EVENT_NAME: ${{ github.event_name }}
          PUSH_BEFORE: ${{ github.event.before }} # empty on a pull request
        run: |
          if [ "$EVENT_NAME" = "push" ]; then
            # Everything the push added to main. Merging a stack is one push of several merges, so
            # HEAD^1 would show only the last pull request.
            git fetch --quiet --depth=1 origin "$PUSH_BEFORE"
            base="$PUSH_BEFORE"
          elif git rev-parse --verify --quiet HEAD^2 >/dev/null; then
            base="HEAD^1"
          else
            echo "::warning::Not a merge commit; running every job."
            printf 'ios=true\nandroid=true\nlint=true\n' | tee -a "$GITHUB_OUTPUT"
            exit 0
          fi
          git -c core.quotePath=false diff --name-only --no-renames "$base" HEAD | tee "$RUNNER_TEMP/changed-files.txt" \
            | python3 -I scripts/ci-changed-areas.py | tee -a "$GITHUB_OUTPUT"

  catalog-parity:            # unchanged, no `needs`; one step added at the end:
      - name: Verify the CI path rules against their recorded cases
        run: make verify-ci-paths

  lint:
    needs: changes
    if: ${{ !cancelled() && (needs.changes.result != 'success' || needs.changes.outputs.lint != 'false') }}

  ios:
    needs: changes
    if: ${{ !cancelled() && (needs.changes.result != 'success' || needs.changes.outputs.ios != 'false') }}

  android:
    needs: changes
    if: ${{ !cancelled() && (needs.changes.result != 'success' || needs.changes.outputs.android != 'false') }}
```

Everything else in each job stays as it is: names, `runs-on: xcode-27`, steps, caches. The header
comment gains a short paragraph: which checks `main` requires, why there is no `paths:` filter (R1),
that a skipped job reports as passing, and a pointer to `contracts/path-rules.md`. The `changes` job
is not a required check and doesn't need to be (R5).

### `Makefile`

```make
verify-ci-paths: ## Fail if the CI path rules break a recorded case (specs/012-ci-path-filters)
	@python3 -I scripts/ci-changed-areas.py --self-test
```

Add `verify-ci-paths` to `.PHONY` and to the `test` target's prerequisites, after
`verify-screenshot-scenarios`.

### `README.md`

After the `make` block in "Build and test", one sentence: on a pull request, CI runs a platform's tests only when a pull
request touches that platform or something both share; see `specs/012-ci-path-filters/contracts/path-rules.md`.

## Complexity Tracking

None. No constitution deviation.
