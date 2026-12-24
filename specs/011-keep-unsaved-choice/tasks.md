# Tasks: Keep a Choice That Can't Be Saved

**Input**: Design documents from `specs/011-keep-unsaved-choice/`

**Tests**: Required (constitution Principle V).

`[Mac]` and `[PC]` say which machine does the work. *Kept*, *Set again* and *Relaunched* are the
cases under "A choice whose write failed" in `specs/008-recipe-options/contracts/recipe-preferences.md`.

## Phase 1: Setup

- [x] T001 [Mac] Amend 008 to the new rule: `spec.md` (FR-023, Edge Cases), `decisions.md` (O12, A12),
  `data-model.md`, `contracts/recipe-preferences.md` (Observe, "When the store fails") and
  `tasks.md` in `specs/008-recipe-options/`.

## Phase 2: Foundational (the rule itself, shared by both stories)

- [x] T002 [P] [Mac] iOS, in `ios/HomeBar/Sources/Catalog/CatalogFeature.swift` and
  `CatalogFeature+Preferences.swift`: replace `unitBeforeWrite` and `favoriteBeforeWrite` with the set
  `unsaved`, remove `preferencesWriteFailed`, and leave unsaved choices alone when saved values
  arrive (FR-001 to FR-004, FR-006).
- [x] T003 [P] [PC] Android, in
  `android/app/src/main/kotlin/com/homebar/preferences/RecipePreferencesRepository.kt`: remove a
  change from `pending` only when it is saved or replaced, and show pending changes over empty
  preferences until a read succeeds, without counting the store as read (research R3). Correct the
  comment on `save` in `ObserveRecipePreferences.kt` (FR-001 to FR-004, FR-006).

## Phase 3: User Story 1 - The unit stays where the person put it (P1)

**Goal**: a unit that can't be saved stays chosen on the control, the recipe and every card.

**Independent test**: make unit saves fail, choose parts, and see parts from then on.

- [x] T004 [P] [US1] [Mac] iOS tests in `ios/HomeBarTests/CatalogUnitsTests.swift`: a failed save keeps
  the choice and logs once; a favorite saved afterwards leaves it alone (*Kept*); the next choice is
  saved and the store is followed again (*Set again*); when the latest of two saves fails, the latest choice stays.
- [x] T005 [US1] [Mac] iOS tests in the same file for the two cases the spec check found missing: a new
  launch shows the last saved unit (*Relaunched*, FR-005), and after a failed save, choosing the unit that is
  already saved leaves nothing unsaved (Edge Cases).
- [x] T006 [P] [US1] [PC] Android tests in
  `android/app/src/test/kotlin/com/homebar/preferences/RecipePreferencesEmissionTest.kt` and
  `catalog/RecipeDetailPresenterTest.kt`: the same cases as T004 and T005, plus a choice made while
  reads fail, before and after they recover.

## Phase 4: User Story 2 - A heart stays where the person put it (P2)

**Goal**: a favorite that can't be saved stays as tapped on the card, the detail and in the filter.

**Independent test**: make favorite saves fail, tap a heart, and see it stay filled.

- [x] T007 [P] [US2] [Mac] iOS tests in `ios/HomeBarTests/CatalogFavoritesTests.swift`: a failed save keeps
  the heart and logs once; a unit saved afterwards leaves it alone (*Kept*); of two recipes, only the
  failed one stays unsaved; a failed unfavorite stays off.
- [x] T008 [US2] [Mac] iOS test in the same file for the case the spec check found missing: with the
  filter on, a recipe whose favorite wasn't saved is listed, and one whose unfavorite wasn't saved is
  not (US2 scenarios 1 and 2).
- [x] T009 [P] [US2] [PC] Android tests in
  `android/app/src/test/kotlin/com/homebar/catalog/CatalogPresenterTest.kt` and
  `RecipeDetailPresenterTest.kt`: the same cases as T007 and T008.

## Phase 5: Polish

- [x] T010 [Mac] Run `make ios-test`, `make ios-test-turkish`, `make lint` and every `make verify-*`
  check from the `Makefile`.
- [x] T011 [PC] Run `make android-test` and ktlint from the `Makefile`.
- [x] T012 [Mac] Tick T067 and T068 in `specs/008-recipe-options/tasks.md`, set `spec.md`'s status, and
  open the PR on top of `70-favorites`, closing #79.

## Dependencies

- T001 comes first. T002 blocks T004, T005, T007 and T008. T003 blocks T006 and T009.
- iOS and Android don't depend on each other. US1 and US2 don't either, but on each platform they
  share test files or the same rule, so one session does both.
- T012 needs everything else.

## Parallel example

T002 on the Mac and T003 on the PC, then each platform's tests on its own machine.

## Implementation strategy

US1 alone would be a usable first step, but both stories come from one rule, so they ship in one PR.
