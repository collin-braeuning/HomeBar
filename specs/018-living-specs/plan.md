# Implementation Plan: Living Specs (018)

**Branch**: `018-living-specs` | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)
**Input**: [spec.md](./spec.md), issue #114 and its parts #115, #116, #117

## Summary

Move the app's current rules out of twelve feature folders into seven area specs under
`specs/areas/`, each rule with a permanent id and the change that last altered it; amend the
constitution so the area specs are the source of truth and every feature PR keeps them current; then
point the verify scripts, the CI path check and the code comments at them, and leave a pointer where
each old contract was. No app behaviour changes.

## Technical Context

**Language/Version**: Markdown (specs); Python 3 (the `scripts/verify-*.py` checks); comments only in
Swift 6 and Kotlin 2.
**Primary Dependencies**: none new.
**Storage**: n/a.
**Testing**: every `make verify-*` target, run in the cloud; each is broken once on purpose to show it
still fails (FR-020). Platform suites are unaffected (comment-only changes), but SwiftLint and ktlint
still apply to edited comments: lines stay within 120 characters.
**Target Platform**: the repository and its CI.
**Project Type**: two native mobile apps with shared contracts.
**Performance Goals**: n/a.
**Constraints**: the constitution's Governance (an amendment is its own PR and commit); Principle I
and Agent conduct (spec changes are deliberate and instructed; this one is, by Collin, 2026-12-26);
*Contract changes* (no version bump without a change in meaning, under the amended wording).
**Scale/Scope**: 7 area specs, about 3,400 lines, 362 rules; 12 scripts and 34 Swift and Kotlin
files mention a numbered folder today.

## Constitution Check

*GATE: checked before research, re-checked after design.*

| Principle / rule | Status | Note |
|---|---|---|
| I. Spec-governed development | Pass, with amendment | The amendment (part 1) is what makes area specs the source of truth. Writing them is an explicit instruction (Collin, 2026-12-26), so Agent conduct is met. |
| I. No spec edit as a side effect | Pass | Every edit to a spec or contract here is the task itself. The area specs restate rules, they don't change them; where the code differs the area records it rather than changing either (A13). The one correction to an existing contract, `expectations.md`'s stale validation-order section, is called out as its own decision (A23). |
| II. Unidirectional state flow | n/a | No code changes. |
| III. Contract parity | Pass, with amendment | The contracts' text moves into area specs; their meaning, fixtures and versions don't change (FR-015). The Principle III sentence that names "the domain schema" is corrected (A8). |
| IV. Offline-first data | n/a | |
| V. State-layer tests | Pass | No state transitions change. The verify checks keep their coverage and are shown to still fail (FR-020). |
| VI. Reference slice | n/a | |
| VII. Ship narrow and finished | Pass | Docs and tooling only; nothing partial ships on one platform. |
| *Contract changes* | Pass, under 4.1.0 wording | Moving text is not a change in meaning (A12). Under the 4.0.1 wording ("a change to anything under `specs/contracts/`") nothing under `specs/contracts/` changes in parts 1 and 2 except `expectations.md`'s prose; that correction describes the behaviour both platforms and the fixtures already have, so no decoder or fixture changes. |
| Governance: amendments standalone | Pass | Part 1 is a PR of its own with a single amendment commit. `AGENTS.md`, `CLAUDE.md` and the template change ride in the index PR, not the amendment. |
| Merge gates 1, 2, 3, 5, 6 | Pass | No state transitions, fixtures, screens or slices change. |
| Merge gate 4 | Pass | The feature's spec (this folder) describes what is built; under 4.1.0 it also lists the area specs it changes (all seven, newly written). |

Re-check after design: no change.

## Project Structure

### Documentation (this feature)

```text
specs/018-living-specs/
├── spec.md
├── plan.md                  # this file
├── research.md
├── data-model.md            # area spec, rule, index
├── quickstart.md            # how to check each part
├── decisions.md             # every call, ★ for Collin
├── contracts/
│   └── area-spec-format.md  # the shape every area spec follows
├── checklists/
│   └── requirements.md
└── tasks.md
```

### What the stack adds or changes

```text
.specify/memory/constitution.md        # part 1: 4.1.0
AGENTS.md, CLAUDE.md                   # part 2, index PR
.specify/templates/plan-template.md    # part 2, index PR: "Area specs this changes"
.specify/templates/spec-template.md    # part 2, index PR: "Current rules this builds on"
.specify/templates/tasks-template.md   # part 2, index PR: a task that updates the area specs
specs/areas/README.md                  # part 2, index PR
specs/areas/<slug>.md × 7              # part 2, one PR each
specs/contracts/expectations.md        # part 2, catalog-format PR: stale section corrected (A23)
scripts/*.py, Makefile, .github/workflows/tests.yml   # part 3
ios/**/*.swift, android/**/*.kt (comments)            # part 3
specs/NNN-*/contracts/*.md → stubs     # part 3
specs/areas/writing-an-area.md         # part 3: this folder's format contract, moved whole
specs/NNN-*/spec.md (one-line pointer) # part 3
specs/data/iba/, specs/data/ci/        # part 3: moved build inputs
```

## Parts and stacking

Each part is a draft PR stacked on the one before, starting on `82-tablet-layout` (#112), which is
the top of the open stack #114 says to wait for. Each closes its own sub-issue.

| # | Branch | PR closes | Contents |
|---|---|---|---|
| 1 | `018-living-specs` | #118 | This spec folder. |
| 2 | `115-constitution-area-specs` | #115 | Constitution 4.1.0, one commit. |
| 3 | `119-area-index` | #119 | Index, `AGENTS.md`, `CLAUDE.md`, plan template. |
| 4 | `120-area-app-shell` | #120 | `app-shell.md` |
| 5 | `121-area-recipes` | #121 | `recipes.md` |
| 6 | `122-area-pantry` | #122 | `pantry.md` |
| 7 | `123-area-matching` | #123 | `matching.md` |
| 8 | `124-area-catalog-format` | #124 | `catalog-format.md`, `expectations.md` correction |
| 9 | `125-area-units` | #125 | `units.md` |
| 10 | `126-area-screenshots-and-ci` | #126, #116 | `screenshots-and-ci.md`; last area, closes #116 |
| 11 | `117-point-at-area-specs` | #117, #114 | Scripts, comments, stubs, moved data; closes #114 |

Why this order: the constitution first, as #114 lists it, so every area PR is reviewed against the
rule it implements. Between the amendment merging and the last area merging, the amendment's
transition sentence keeps feature folders authoritative for any area not yet written. Part 3 last,
because it removes the old contracts the scripts read.

Merging: the eleven can merge one by one in order. Parts 1 to 10 move no
check to a new source. Part 8 does edit one file a check reads, `specs/contracts/expectations.md`:
only prose changes, but `verify-expectations` must still pass, and 012's rule 1 starts both platform
suites for it. Part 11 changes what the checks read, so it is the likeliest to break CI, and every
`make verify-*` target is run before it is opened.

## Complexity Tracking

None. The seventh area (A1) and the `specs/data/` folder (A19) are each the smaller of the
alternatives considered (research R1, R7).
