# Tasks: The 15 IBA Drinks HomeBar Doesn't Have

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts](./contracts/), [quickstart.md](./quickstart.md)

**Tests**: Both platforms' shipped-catalog tests are how the spec is checked, so they are written before the
catalog changes and must fail first.

`[Mac]` runs on the MacBook Air, `[PC]` on the Windows PC. Everything is one pull request, for #258, after #263.

## Phase 1: Setup

- [ ] T001 Create the build branch from `263-plural-counts` and point `.specify/feature.json` to `specs/022-iba-2026-drinks`. Then save the 15 IBA pages in a folder outside the repository, named by the last part of each address. Compare them with the spec's lines, and stop and ask if one has changed since 2026-12-28

## Phase 2: The scripts (block every story)

- [ ] T002 Read `iba-site-lines.json` beside `iba-lines.json`, give each drink its file's edition, check `read` and `page`, and refuse unknown keys, in `scripts/convert-iba-catalog.py` ([data-files.md](./contracts/data-files.md))
- [ ] T003 Add `countInPreparation` in `scripts/convert-iba-catalog.py`
- [ ] T004 Add `--check-text --pages DIR` in `scripts/convert-iba-catalog.py`
- [ ] T005 [P] Remove the edition half of item 7, and its line in the file's description, in `scripts/verify-references.py`
- [ ] T006 Create `specs/data/iba/iba-site-lines.json` with no drinks, and see `make verify-conversion verify-references` pass with the catalog unchanged

## Phase 3: User Story 1 - Find and make the new drinks (P1)

**Goal**: 105 drinks on both platforms, each of the 15 with its lines, words, look and source.

**Independent test**: Open each of the 15 and compare it with the spec's tables.

- [ ] T007 [P] [US1] Test 105 recipes and 132 ingredients, edition `2026` for exactly the 15 and `2023` for the rest, and every line of the 15 as shown in ml with its optional mark, in `ios/HomeBarTests/ShippedCatalogTests.swift`; the counts and sources in `ios/HomeBarTests/CatalogClientTests.swift`; the count in `ios/HomeBarTests/DrinkContrastTests.swift`
- [ ] T008 [P] [US1] The same in `android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt`, `CatalogRepositoryTest.kt` beside it, and `android/app/src/test/kotlin/com/homebar/theme/ContrastTest.kt`
- [ ] T009 [US1] Write the 15 drinks' lines in `specs/data/iba/iba-site-lines.json`
- [ ] T010 [US1] Add the wordings, the 13 ingredients with the ids in [data-model.md](./data-model.md), and the `iba-2026/` note in `specs/data/iba/ingredient-map.json`
- [ ] T011 [US1] Add the 15 in A to Z place, with their ids, in `specs/data/iba/recipes.json`
- [ ] T012 [P] [US1] Add their garnish lines in `specs/data/iba/garnish-lines.json`
- [ ] T013 [P] [US1] Add their words from [drinks.md](./contracts/drinks.md) and an `updatedAt` later than `2026-12-29T00:00:00Z` in `specs/data/iba/recipe-text.json`, and their looks in `specs/data/iba/looks.json`
- [ ] T014 [US1] Generate `ios/HomeBar/Resources/catalog.json` and `android/app/src/main/assets/catalog.json`, and run the copied-words check on the pages from T001
- [ ] T015 [US1] Compare the catalog with the one on `main`: the 90 recipes are equal without `updatedAt`, and the 119 ingredients are equal (FR-002, FR-008)
- [ ] T016 [US1] Read the two new plurals, `Cocktail cherries` and `Fresh ginger slices`, and add them to `specs/contracts/fixtures/units/shipped-plurals.json`

## Phase 4: User Story 2 - See what the bar can make (P2)

**Goal**: The 15 match like any other drink, and saved marks are kept.

**Independent test**: Mark Campari and Orange juice only. The Garibaldi is ready.

- [ ] T017 [P] [US2] Test that each of the 15 is ready with exactly its required ingredients and not with any one of them missing (SC-004), and the spec's Garibaldi and Rabo de Galo cases, in `ios/HomeBarTests/ShippedCatalogTests.swift`
- [ ] T018 [P] [US2] The same in `android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt`

## Phase 5: User Story 3 - Mark the new ingredients (P3)

**Goal**: The 13 are in the ingredient list, in their categories.

**Independent test**: Search `passion`. Four are found.

- [ ] T019 [P] [US3] Test the 13 names with their categories and that `passion` finds four, in `ios/HomeBarTests/ShippedCatalogTests.swift`
- [ ] T020 [P] [US3] The same in `android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt`

## Phase 6: Records, checks and screenshots

- [ ] T021 [P] Say that 90 drinks come from the dataset and its MIT notice, and 15 from the IBA's site, in `THIRD_PARTY_NOTICES.md`, its two bundled copies and `README.md` (FR-011)
- [ ] T022 [P] Update the rules the plan lists, the counts, the MAT-026 row and History in `specs/areas/catalog-format.md`, `specs/areas/matching.md` and `specs/areas/units.md`. MAT-026 says the 16 ms is for the median. Remove the note in `catalog-format.md` that the IBA's current list isn't checked, and correct the plural lines in `units.md`'s UNT-024 difference row. Take the number out of the comment in `ios/HomeBar/Sources/Drawing/DrinkDrawing.swift`
- [ ] T023 Break the data in each way quickstart step 4 lists, in a copy of the repository, and see the converter name the drink
- [ ] T024 [Mac] Run the changed iOS suites, the `make verify-*` checks and `make lint`
- [ ] T025 [Mac] [PC] Measure MAT-026 on 105 recipes in release builds, as 010's R7 did, and record the median and the worst in `specs/areas/matching.md`. If a median misses 16 ms, stop and ask
- [ ] T026 [Mac] [PC] Install over the app from `main` and see marks, a favorite and the unit kept (SC-003), then open the four drinks quickstart step 6 names
- [ ] T027 [Mac] Render the iOS images and the six iPhone Duo list captures, and keep the ones that really changed, in `docs/screenshots/`. Record how the iPhone Duo ones were taken in `docs/screenshots/README.md` (SCI-041)
- [ ] T028 [PC] The same for Android's rendered images
- [ ] T029 Correct #256, which says the new wordings are in `iba-lines.json`. Then sync the stack, mark the pull request ready, and see both platforms' suites pass in CI

## Dependencies

- Phase 2 comes before the rest. T007 and T008 come before T009, and fail until T014.
- T009 to T013 come before T014, and T014 before T015, T016 and phases 4 and 5.
- Phases 4 and 5 need phase 3's data and not each other.
- T025 to T028 come last and once.

## In parallel

T007 with T008, T012 with T013, T017 with T018, T019 with T020, and T021 with T022.

## Strategy

The stories are one catalog, so they ship together. Commits follow the plan's order of work, so each can be read
by itself.
