# Tasks: Choices, Water and Ice, and Brands on a Recipe Line

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[contracts/recipe-lines.md](./contracts/recipe-lines.md) ("the contract" below), [quickstart.md](./quickstart.md)

**Tests**: Required. The shared fixtures and both platforms' tests are written first and must fail first.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** choices, **[US2]** water and ice, **[US3]** brands
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`,
`fixtures/…` is `specs/contracts/fixtures/…`, `data/…` is `specs/data/iba/…`.

**True of every pull request**: it opens as a draft; changed area rules end with `*(changed in 028)*`, the area gains a
History row and loses what is now built from "Not built yet"; code cites rule ids; the affected tests, every
`verify-*` check and lint pass; its part of [quickstart.md](./quickstart.md) is done before it is marked ready.
**A pull request that changes the shipped catalog's ingredients or recipes**, not only its version, also moves `updatedAt` on in `data/recipe-text.json` and in CAT-051,
and generates both `catalog.json` copies with `scripts/convert-iba-catalog.py`.

## Phase 1: Setup

- [X] T001 [any] Check in `specs/areas/catalog-format.md`, `specs/areas/matching.md` and `specs/areas/units.md` that the next versions are still format 10, match contract 3 and unit contract 5. Renumber the tasks if they aren't

## Phase 2: Pull request 2, catalog format 10

Closes #300.

**Goal**: both apps can read everything in the contract's *The document*. Nothing a person sees changes.

**Independent test**: both apps read `fixtures/line-choices.json` alike, and every image is the same.

- [X] T002 [any] Move every catalog fixture in `fixtures/` to version 10 and add `fixtures/v9-document.json`. Add `fixtures/line-choices.json`: one, two and three alternatives; brands on the line and on an alternative; absent, `null` and empty `alternatives`; grams; `alwaysOwned` true, false and `"yes"`; each fault in the contract; an alternative naming a skipped ingredient. Describe them in `specs/contracts/expectations.md`. Move `fixtures/units/unit-cases.json` to version 5 with grams at quantities 1 and 3, spoken, 1 gram, and a recipe where grams aren't part of `base`
- [X] T003 [P] [Mac] Read those cases, and refuse version 9, in `ios-test/CatalogClientTests.swift` and `ios-test/CatalogLineDecoderTests.swift`, and the grams in `ios-test/MeasureFormatterTests.swift`
- [X] T004 [P] [PC] The same in `android-test/catalog/CatalogRepositoryTest.kt` and `android-test/units/MeasureFormatterTest.kt`
- [X] T005 [any] Write version 10 in `scripts/convert-iba-catalog.py`. In `scripts/verify-references.py`: version 10, the new keys and their faults, grams, `MAX_ALTERNATIVES = 2`, and that an ingredient has a color exactly when it isn't always owned. Generate both `catalog.json` copies; only the version changes
- [X] T006 [P] [Mac] Add the fields to `ios/Catalog/Recipe.swift` and `ios/Ingredients/Ingredient.swift`, with one property giving a line's choices in order, and read them in `ios/Catalog/CatalogLineDecoder.swift` and `ios/Catalog/CatalogClient.swift`. Accept version 10. Show and speak grams in `ios/Units/MeasureFormatter.swift`
- [X] T007 [P] [PC] The same in `android/catalog/Recipe.kt`, `android/ingredients/Ingredient.kt`, `android/catalog/CatalogRepository.kt` and `android/units/MeasureFormatter.kt`
- [X] T008 [P] [any] `specs/areas/catalog-format.md`: add rules for alternatives, brands, always-owned ingredients and the limit; change CAT-005, CAT-006, CAT-028, CAT-034, CAT-035, CAT-037, CAT-038, CAT-045, CAT-057, CAT-071 and the skip-reporting table. `specs/areas/units.md`: UNT-002, UNT-011, UNT-012, UNT-014, UNT-020, version 5
- [X] T038 [any] The limit, from review: in `fixtures/line-choices.json`, a line with three alternatives loads with two and is reported, a faulty third doesn't skip the recipe, and a skipped recipe gives no such report. Spread the faults that sit past the second entry over more lines. Describe it in `specs/contracts/expectations.md`, add the channel to `specs/contracts/diagnostics.md`, and change CAT-072 and CAT-075 in `specs/areas/catalog-format.md`. `scripts/verify-references.py` compares its number with both apps'
- [X] T039 [Mac] Enforce the limit in `ios/Catalog/CatalogLineDecoder.swift`, return the reports from `ios/Catalog/CatalogClient.swift`, and log them through `ios/Catalog/DiagnosticsClient.swift`, with tests
- [X] T040 [PC] The same in `android/catalog/CatalogRepository.kt`, `android/catalog/SharedCatalog.kt` and `android/catalog/Diagnostics.kt`, with tests

**Checkpoint**: every image is the same.

## Phase 3: Pull request 3, choices (P1)

Closes #96.

**Goal**: 45 drinks accept a common bottle too.

**Independent test**: with everything for the Old Cuban but Champagne, plus Prosecco, it is ready.

- [X] T009 [US1] [any] Move `fixtures/match/match-cases.json` to version 3: lists of names in `missing` and `optionalMissing`, and the contract's new cases for choices. Every existing case keeps its result
- [X] T010 [P] [US1] [any] Add `fixtures/units/choice-names.json`: names joined for one to four choices, a count's plural with choices, with and without a preparation, and the near-miss text for one and two with and without a choice
- [X] T011 [P] [US1] [Mac] Read both in `ios-test/MatchEngineTests.swift` and `ios-test/MeasureFormatterTests.swift`. In `ios-test/ShippedCatalogTests.swift`: 134 ingredients (in `ios-test/CatalogClientTests.swift` too), 55 lines with a choice in 45 drinks, and for each, either choice gives the same group
- [X] T012 [P] [US1] [PC] The same in `android-test/match/MatchEngineTest.kt`, `android-test/match/NearMissTest.kt`, `android-test/units/MeasureFormatterTest.kt` and `android-test/catalog/ShippedCatalogTest.kt`, with the ingredient count in `android-test/catalog/CatalogRepositoryTest.kt` and `android-test/theme/ContrastTest.kt`
- [X] T013 [US1] [any] In `data/ingredient-map.json`: add Demerara syrup (syrup) and Peach brandy (liqueur) with ids as the file's note says and colors as research R9 says; map "Demerara sugar syrup" and "Peach Brandy" to them; add `swaps` with the spec's 19 rows. Change the Jungle Bird's and Missionary's Downfall's steps in `data/recipe-text.json`. Write `alternatives` in `scripts/convert-iba-catalog.py`, failing on a swap that names an unknown ingredient, itself or one twice. Generate the catalogs
- [X] T014 [US1] [Mac] Rewrite `ios/Match/MatchEngine.swift` to the contract's *Matching* 1 to 7, with "is this line settled" in one place in `ios/Match/MatchPolicy.swift`
- [X] T015 [US1] [PC] The same in `android/match/MatchEngine.kt` and `android/match/MatchPolicy.kt`
- [X] T016 [US1] [Mac] Show the choices as the contract's *Text* says (cards name only the first): lines in `ios/Catalog/RecipeCardView.swift`, near misses in `ios/Catalog/CatalogFeature.swift` and `ios/Match/MatchCopy.swift`, and the owned mark in `ios/Catalog/RecipeDetailView.swift` from T014's function
- [X] T017 [US1] [PC] The same in `android/catalog/CatalogUi.kt`, `android/match/NearMiss.kt`, `android/catalog/RecipeCard.kt`, `android/catalog/RecipeDetailUi.kt` and `android/app/src/main/res/values/strings.xml`
- [X] T018 [P] [US1] [any] `specs/areas/matching.md`: MAT-005, MAT-009, MAT-013 to MAT-015, MAT-019, MAT-020, MAT-022, MAT-023, MAT-028, a rule for twins, version 3. `specs/areas/units.md`: UNT-021 to UNT-023. `specs/areas/recipes.md`: REC-011, REC-019, REC-034 and its Copy. `specs/areas/catalog-format.md`: CAT-045, CAT-048, CAT-050 to CAT-053
- [X] T019 [P] [US1] [Mac] [PC] Measure the match in a release build as MAT-026's row in "Differences from the code" of `specs/areas/matching.md` says, and update that row

## Phase 4: Pull request 4, water and ice (P2)

Closes #164.

**Goal**: measured water and ice are ingredients nobody has to own.

**Independent test**: the four drinks at quantity 3 match the spec's table, and My Ingredients doesn't list water.

- [X] T020 [US2] [any] Move `fixtures/match/match-cases.json` to version 4 with the contract's always-owned cases
- [X] T021 [P] [US2] [Mac] Read them in `ios-test/MatchEngineTests.swift`. In `ios-test/IngredientsFeatureTests.swift` and `ios-test/IngredientsPantryFeatureTests.swift`: an always-owned ingredient is never listed, found or counted; a stray mark for one leaves the bar empty and reports no orphan. In `ios-test/ShippedCatalogTests.swift`: 136 ingredients, 134 listed, the four lines, and no step with "per drink". Change the count in `ios-test/CatalogClientTests.swift` too, and check colors in `ios-test/ContrastTests.swift` only for ingredients that have one
- [X] T022 [P] [US2] [PC] The same in `android-test/match/MatchEngineTest.kt`, `android-test/ingredients/IngredientsPresenterTest.kt`, `android-test/catalog/ShippedCatalogTest.kt` and `android-test/catalog/CatalogRepositoryTest.kt`. `android-test/theme/ContrastTest.kt` checks only ingredients that have a color
- [X] T023 [US2] [any] In `data/ingredient-map.json`: add Water and Cracked ice (other, `alwaysOwned`, no color) and map "Water" and "Plain Water" to Water. Add `data/method-lines.json` with the Zombie's 170 g, and read both in `scripts/convert-iba-catalog.py`. Change the four drinks' steps in `data/recipe-text.json`. Generate the catalogs
- [X] T024 [US2] [Mac] Settle a line with an always-owned choice in `ios/Match/MatchPolicy.swift` and `ios/Match/MatchEngine.swift`, and leave always-owned ingredients out of the list in `ios/Ingredients/IngredientsFeature.swift`, stray marks included
- [X] T025 [US2] [PC] The same in `android/match/MatchPolicy.kt`, `android/match/MatchEngine.kt` and `android/ingredients/IngredientsPresenter.kt`
- [X] T026 [P] [US2] [any] `specs/areas/matching.md`: MAT-005, MAT-006, a rule for always-owned ingredients, version 4. `specs/areas/pantry.md`: PAN-001, PAN-031, PAN-035, PAN-049, PAN-059. `specs/areas/catalog-format.md`: CAT-045, CAT-048, CAT-052, CAT-053, CAT-060

## Phase 5: Pull request 5, brands and every screenshot (P3)

Closes #256.

**Goal**: the recipe screen says which bottle the source had in mind.

**Independent test**: the 21 lines in the spec's brands table show their brand, and no match result changes.

- [X] T027 [P] [US3] [Mac] Test in `ios-test/ShippedCatalogTests.swift` that exactly the spec's 21 lines have their brand, and that removing brands changes no match result; in `ios-test/QuantityAccessibilityTests.swift` that a line reads its brand before `Optional` and the owned words, and that a card has no brand. Also in `ios-test/ShippedCatalogTests.swift`: 73 lines with a choice in 56 drinks, since Simple syrup also accepts Demerara syrup
- [X] T028 [P] [US3] [PC] The same in `android-test/catalog/ShippedCatalogTest.kt` and `android-test/ui/AccessibilityGateTest.kt`
- [X] T029 [US3] [any] Add `brand` to the 13 wordings in `data/ingredient-map.json` that research R5 counts, spelled as the spec's table, and write it in `scripts/convert-iba-catalog.py`. Generate the catalogs
- [X] T030 [US3] [Mac] Show the brand under the line's text in `ios/Catalog/RecipeDetailView.swift`, smaller, at a contrast SHL-056 allows on owned and not-owned rows, and read it as the contract says
- [X] T031 [US3] [PC] The same in `android/catalog/RecipeDetailUi.kt` and `android/app/src/main/res/values/strings.xml`
- [X] T032 [P] [US3] [any] `specs/areas/recipes.md`: REC-018, REC-034, REC-035, a rule for the brand, and its Copy. `specs/areas/catalog-format.md`: CAT-048, CAT-052
- [X] T033 [US3] [any] Add a scenario to `specs/contracts/screenshots/scenarios.json` that opens the Dark 'n' Stormy, compact and expanded, so an image shows a brand, and list it, and correct the image counts, in `docs/screenshots/README.md` and `specs/areas/screenshots-and-ci.md`
- [X] T034 [P] [US3] [Mac] Retake every changed iOS image in `docs/screenshots/`, the iPhone Duo ones included, for pull requests 3 to 5
- [X] T035 [P] [US3] [PC] The same for Android's images in `docs/screenshots/`

## Phase 6: Polish

- [X] T036 [Mac] [PC] Install the last pull request's build over the app from `main` and see marks, a favorite and the unit kept (SC-006). Go through the rest of `specs/028-recipe-lines/quickstart.md`, and record both in the pull request's description
- [X] T037 [any] Run `/speckit-converge` after pull request 5, and check that `specs/028-recipe-lines/spec.md` describes what was built

## Dependencies

- T001 comes first. The pull requests are a stack, in order.
- In each: fixtures, then both platforms' tests, then data and code, then area specs beside the code.
- T013 and T023 change the shipped catalog, so the shipped-catalog tests of their pull request pass only after them.
- T034 and T035 come after T033 and all other code.

## In parallel

The iOS and Android tasks of each step, and the area specs beside them.

## Strategy

Pull request 2 is invisible, so any image that changes is a bug. Pull request 3 is the one that matters most to a
person. Images are retaken once, in pull request 5, so the stack merges together. To merge pull request 3 or 4 earlier,
retake its images first.

## Phase 7: Convergence

- [X] T041 [any] Remove the entries for #96 and #164 from "Not built yet" in `specs/areas/recipes.md` and `specs/areas/pantry.md` per plan: Area Specs This Changes (partial)
