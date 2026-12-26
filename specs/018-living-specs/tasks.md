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

- [ ] T017 `scripts/verify-copy.py`: read the `## Copy` section of `app-shell`, `recipes`, `pantry`
- [ ] T018 [P] `scripts/verify-rule-coverage.py`: read the one table in `catalog-format`
- [ ] T019 [P] `scripts/verify-expectations.py`: store rows from `pantry` and `recipes`; exclusion
  reasons cite area rule ids
- [ ] T020 [P] `scripts/verify-match-coverage.py`, `scripts/verify-unit-coverage.py`: versions from
  `matching`, `units`
- [ ] T021 [P] `scripts/ci-changed-areas.py`: version from `screenshots-and-ci`, cases from
  `specs/data/ci/path-cases.json`
- [ ] T022 Move `specs/010-iba-catalog/data/` to `specs/data/iba/` and
  `specs/012-ci-path-filters/contracts/path-cases.json` to `specs/data/ci/`; update
  `convert-iba-catalog.py` and every other reader
- [ ] T023 [P] Comments in the other scripts, `Makefile` and `.github/workflows/tests.yml`
- [ ] T024 Comments in the Swift and Kotlin files that name a spec folder or cite a feature by number
  (`004 FR-014`), citing rule ids; a reference kept for its reason is marked `why:`; lines within
  120 characters
- [ ] T025 Replace each `specs/NNN-*/contracts/*.md` with a stub (A17); move this folder's format
  contract whole to `specs/areas/writing-an-area.md` first
- [ ] T026 [P] One-line pointer at the top of each merged feature's `spec.md` (A18)
- [ ] T027 [P] `docs/screenshots/README.md` file-name template (E7); other docs that say where rules
  live
- [ ] T028 Run every `make verify-*` target; break each once and record that it fails (FR-020)
- [ ] T029 `grep` for numbered folders in scripts, `Makefile`, workflows and sources, then for
  citations without a path (SC-003; both greps are in quickstart.md, part 3)

## Phase 6: After merge (Collin's machines)

- [ ] T030 Mac: `make lint-ios` (comment line length). PC: `make lint-android`. No behaviour
  changes, so platform suites are optional.
