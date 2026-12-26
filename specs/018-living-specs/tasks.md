# Tasks: Living Specs (018)

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [contracts/area-spec-format.md](./contracts/area-spec-format.md)

Each phase is one stacked draft PR (plan, "Parts and stacking"). `[P]` marks tasks that can run in
parallel. Every task names its files.

## Phase 1: Spec (PR closes #118)

- [x] T001 Write the format contract `specs/018-living-specs/contracts/area-spec-format.md`
- [x] T002 Write `spec.md` with three clarify runs, `plan.md`, `research.md`, `data-model.md`,
  `quickstart.md`, `decisions.md`, `checklists/requirements.md`, this file
- [x] T003 Run analyze; record findings E1 to E13 in `decisions.md`

## Phase 2: Constitution 4.1.0 (PR closes #115)

- [x] T004 Amend `.specify/memory/constitution.md`: Principle I (area specs, feature folders as
  records, tags, A7 reconciliation, A16 transition); Principle III second bullet and Technology
  sentences (A8); *Contract changes* (A12); Flow (update areas in the same PR); gate 4; Agent
  conduct; Sync Impact Report with the migration plan; footer 4.1.0, last amended 2026-12-26

## Phase 3: Index and agent pointer (PR closes #119)

- [x] T005 Write `specs/areas/README.md`: areas, coverage, status, shared contracts, how to change
  an area
- [x] T006 [P] Write `AGENTS.md` and `CLAUDE.md` (`@AGENTS.md`)
- [x] T007 [P] Add "Area specs this changes" to `.specify/templates/plan-template.md`, "Current rules
  this builds on" to `spec-template.md`, and an area spec update task to `tasks-template.md` (A31)

## Phase 4: Area specs (one PR each, closes #120 to #126; the last also closes #116)

- [x] T008 [P] `specs/areas/app-shell.md` (#120)
- [x] T009 [P] `specs/areas/recipes.md` (#121)
- [x] T010 [P] `specs/areas/pantry.md` (#122)
- [x] T011 [P] `specs/areas/matching.md` (#123)
- [x] T012 [P] `specs/areas/catalog-format.md` (#124) and the `expectations.md` correction (A23)
- [x] T013 [P] `specs/areas/units.md` (#125)
- [x] T014 [P] `specs/areas/screenshots-and-ci.md` (#126)
- [x] T015 Script check: every old copy string, `P`/`F`/`U`/`B` row and skip-table fixture is in
  the areas (research R4)
- [x] T016 Flip each area to "written" in the index in its own PR

## Phase 5: Point everything at the area specs (PR closes #117 and #114)

- [x] T017 `scripts/verify-copy.py`: read the `## Copy` section of `app-shell`, `recipes`, `pantry`
- [x] T018 [P] `scripts/verify-rule-coverage.py`: read the one table in `catalog-format`
- [x] T019 [P] `scripts/verify-expectations.py`: store rows from `pantry` and `recipes`; exclusion
  reasons cite area rule ids
- [x] T020 [P] `scripts/verify-match-coverage.py`, `scripts/verify-unit-coverage.py`: versions from
  `matching`, `units`
- [x] T021 [P] `scripts/ci-changed-areas.py`: version from `screenshots-and-ci`, cases from
  `specs/data/ci/path-cases.json`
- [x] T022 Move `specs/010-iba-catalog/data/` to `specs/data/iba/` and
  `specs/012-ci-path-filters/contracts/path-cases.json` to `specs/data/ci/`; update
  `convert-iba-catalog.py` and every other reader
- [x] T023 [P] Comments in the other scripts, `Makefile` and `.github/workflows/tests.yml`
- [x] T024 Comments in the Swift and Kotlin files that name a spec folder or cite a feature by number
  (`004 FR-014`), citing rule ids; a reference kept for its reason is marked `why:`; lines within
  120 characters
- [x] T025 Replace each `specs/NNN-*/contracts/*.md` with a stub (A17); move this folder's format
  contract whole to `specs/areas/writing-an-area.md` first (A29)
- [x] T026 [P] One-line pointer at the top of each merged feature's `spec.md` (A18)
- [x] T027 [P] `docs/screenshots/README.md` file-name template (E7); other docs that say where rules
  live
- [x] T028 Run every `make verify-*` target; break each once and record that it fails (FR-020)
- [x] T029 `grep` for numbered folders in scripts, `Makefile`, workflows and sources, then for
  citations without a path (SC-003; both greps are in quickstart.md, part 3)

## Phase 6: After merge (Collin's machines)

- [ ] T030 Mac: `make lint-ios` (comment line length). PC: `make lint-android`. No behaviour
  changes, so platform suites are optional.

## Phase 7: Convergence

- [x] T031 State in Principle I of `.specify/memory/constitution.md` that #117's one-time pointers
  are the exception to "MUST NOT be edited after the feature merges"; today only the Sync Impact
  Report says so. Make it on `115-constitution-area-specs` and merge it up, per FR-009 (partial).
  Then replaced by A30's wording, which needs no exception
- [x] T032 Cite PAN-065 in place of `contracts/layout.md` in
  `ios/HomeBar/Sources/Ingredients/IngredientGridPlan.swift` line 72, per FR-016 (contradicts)
- [x] T033 Link the path rules in `README.md` to `specs/areas/screenshots-and-ci.md`, not 012's
  stub, per US3/AC2 (partial)
- [x] T034 Name the area specs in place of the old contracts in the `note` or `contract` text of
  `detail-layout-cases.json`, `filter-cases.json`, `fold-cases.json`, `match/match-cases.json`
  (all in `specs/contracts/fixtures/`) and `specs/contracts/screenshots/scenarios.json`, and in
  `specs/contracts/diagnostics.md` and `specs/contracts/expectations.md`. Text only, so no version
  changes (FR-015), per US3/AC2 (partial)
- [x] T035 Describe the CI path-rule table in `specs/areas/writing-an-area.md` as the one in
  `screenshots-and-ci`, not 012's `path-rules.md`, per US3/AC2 (partial)
- [x] T036 Correct the rule counts in `specs/018-living-specs/data-model.md`: `catalog-format` 60,
  total 364, per plan: data model counts (partial)
- [x] T037 Point `docs/screenshots/README.md`, `specs/areas/app-shell.md` and
  `specs/areas/catalog-format.md` at the rules and `expectations.md`, not at stubs that no longer
  hold the rows (found while doing T034), per US3/AC2 (partial)
- [ ] T038 Add the exact expected results of the nine catalog fixtures `expectations.md` does not
  list (`absent-metadata-key`, `accumulation-edges`, `dangling-reference`, `empty-ingredients`,
  `malformed-ingredient`, `mixed-case-ids`, `multiple-failures`, `unreferenced-ingredient`,
  `v1-document`). They were in 002's `catalog-format-v2.md` table; check each against the current
  fixture first, since that table predates formats 3 to 5, per FR-001 (partial)
