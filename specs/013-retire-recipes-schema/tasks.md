# Tasks: Retire the Stale Recipe JSON Schema

**Input**: Design documents from `specs/013-retire-recipes-schema/`

**Tests**: No new tests (Principle V: no state transition changes). Existing checks must give the same
result.

`[cloud]`, `[Mac]` and `[PC]` say where the work runs. Start only after #87 merges to `main`: merge
`main` into this branch first (never rebase or force-push).

## Phase 1: Setup

- [ ] T000 [cloud] Merge `origin/main` (with #87) into `013-retire-recipes-schema`. Confirm
  `git grep -n recipes.schema origin/main` still matches research R1; if a new reference appeared, add
  it to T002–T005.

## Phase 2: User Story 1 - One description of the catalog format (P1)

**Goal**: the stale schema is gone and every current pointer leads to the written format contract.

**Independent test**: quickstart.md.

- [ ] T001 [cloud] Delete `specs/contracts/recipes.schema.json` with `git rm` (FR-001).
- [ ] T002 [P] [cloud] In `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` line 5, replace
  "wire format is `recipes.schema.json`" with a pointer to the written contract for the supported
  version, for example:
  `/** One cocktail. Shape and rules follow 001's data-model.md; the wire format is the catalog format contract for [CatalogRepository.SUPPORTED_SCHEMA_VERSION], specs/*/contracts/catalog-format-v<N>.md. */`
  Keep it within ktlint's line length (wrap to a multi-line KDoc if needed) (FR-002).
- [ ] T003 [P] [cloud] In `README.md` (the "Why the architectures differ" paragraph, line ~116), change
  "the domain schema and the shared match fixtures" to "the catalog format contracts and the shared
  fixtures" (FR-003).
- [ ] T004 [P] [cloud] In `specs/001-recipe-catalog-browsing/plan.md` line ~79, append to the
  `recipes.schema.json` tree entry: "(retired by 013, #86; the format is in the written catalog format
  contracts)". Leave `tasks.md` T001 and T005 as written (FR-006).
- [ ] T005 [P] [cloud] In `specs/008-recipe-options/decisions.md`, add "Retired by 013 (#86)." to row
  A30 and to the closing note on line ~118. Leave research R8 as written (FR-006).

## Phase 3: Polish

- [ ] T006 [cloud or Mac] Run the checks in `quickstart.md`: the `git grep`, the empty diff on catalogs
  and fixtures (FR-004, SC-001, SC-003), and every `make verify-*` target (FR-005, SC-002).
- [ ] T007 [PC] Run `make lint-android` for the KDoc edit (or rely on the CI lint job if the PC is not
  available). `make android-test` is optional: no code changed.
- [ ] T008 [cloud] Set `spec.md` status to "Implemented", tick these tasks, and mark the PR ready for
  review. Its body already starts with `Closes #86`.

## Dependencies

- #87 merged → T000 → T001–T005 (T002–T005 in parallel) → T006, T007 → T008.
- No dependency on #88, #53 or #55 (research R5).

## Implementation strategy

One PR, one sitting. The whole change is cloud work except the lint run.
