# Tasks: Screen Reader Parity

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[quickstart.md](./quickstart.md)

**Tests**: required for each requirement a test can reach. What only an ear can check is in the
quickstart.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run in parallel with its neighbours (different files, no unfinished dependency)
- **[US1]** empty and error messages, **[US2]** category chips, **[US3]** card ingredients
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Phases follow the stacked pull requests, so the P1 story comes last: it is all iOS, and nothing
depends on the order. If building shows the spec is wrong, stop and raise it; don't edit it quietly.

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is
`android/app/src/test/kotlin/com/homebar/…`.

---

## Phase 1: Setup (#181)

- [x] T001 [any] Open the spec pull request from `181-screen-reader-parity-spec` onto `145-ios-two-panes`, with `specs/020-screen-reader-parity/` and `.specify/feature.json`

There is no foundational phase: the stories share no code.

---

## Phase 2: User Stories 2 and 3 (#182, stacked on #181)

**Goal**: both screen readers hear `Filter by category`, and TalkBack hears a card's ingredients joined as
the system joins a list. All Android except the iOS label (T022, T020), which `make verify-copy` requires
in the same pull request.

**Independent test**: the suites below and `make verify-copy` pass, and the Android screenshot test
reports no change.

### Tests first

- [x] T002 [P] [US3] [PC] New `android-test/catalog/SpokenListTest.kt`: for US English, one, two and three lines give `A`, `A and B`, `A, B, and C`; for UK English three lines give `A, B and C`; for a German locale the joining word is `and`; a locale with no region works; an empty list gives an empty string (FR-008)
- [x] T003 [P] [US2] [PC] In `android-test/ui/AccessibilityGateTest.kt`: one node is described as `Filter by category`; its children are exactly the eight category chips in `IngredientCategory` order, each still selectable by itself; the `Owned only` chip is not among them (FR-006)
- [x] T004 [US3] [PC] In `android-test/ui/AccessibilityGateTest.kt`: a card of three lines, and a near-miss card, read the whole label with `, and ` before the last line and the near-miss text unchanged (FR-008, FR-009). Update any test that expects the old joining. Also assert that the four empty and nothing-visible messages are polite live regions and the two errors assertive ones, each described by its Copy string, where no test does yet (FR-001 to FR-003) (after T003, same file)
- [x] T022 [P] [US2] [any] In `ios/HomeBarTests/MatchAccessibilityTests.swift`: the hosted `IngredientsView` has one element labelled `Filter by category` and none labelled `Categories` (FR-010). If the hosted tree doesn't expose toolbar items, say so in the pull request and rely on `make verify-copy` and the quickstart

### Implementation

- [x] T005 [P] [US3] [PC] New `android/catalog/SpokenList.kt`: a pure function from the spoken lines and a `Locale` to the text, using `android.icu.text.ListFormatter` in English with that locale's region. Use it for the list in `RecipeCard` in `android/catalog/CatalogUi.kt`, with the locale from the current configuration. Cite REC-020
- [x] T006 [P] [US2] [PC] `android/ingredients/IngredientsUi.kt`, `IngredientsLoaded`: put the category chips in a row of their own inside the scrolling row, with the same 8 dp spacing, `ingredient_categories_label` as its content description, and a traversal group. Leave the `Owned only` chip after it. Cite PAN-029. In `res/values/strings.xml`, `ingredient_categories_label` becomes `Filter by category`
- [x] T020 [P] [US2] [any] `ios/Ingredients/Copy.swift`: `Controls.categories` becomes `Filter by category` (FR-010). The menu in `IngredientsView.swift` already uses it
- [x] T007 [P] [any] `specs/areas/recipes.md`: REC-020 says the lines are joined by the system's "and" list format, in the app's language and the device's region; tag it, remove its difference (say "None found" with the date and what was compared), add a History row
- [x] T008 [P] [any] `specs/areas/pantry.md`: PAN-029 says the category control is labelled `Filter by category`, that the label may be spoken only, and that `Owned only` is outside its group; change the label in the Copy section to match; tag the rule, remove its difference, add a History row
- [x] T009 [PC] Run `gradlew.bat test` and ktlint. No committed screenshot may change (FR-007)
- [x] T021 [Mac] Run `make ios-test`, and check in the simulator that the category menu still shows only its icon, at compact and expanded widths (FR-007)

**Checkpoint**: REC-020 and PAN-029 are met on both platforms.

---

## Phase 3: iOS, User Story 1 (#183, stacked on #182)

**Goal**: VoiceOver hears each empty, nothing-visible and error message when it appears.

**Independent test**: `StateAnnouncementTests` passes.

### Tests first

- [x] T010 [US1] [any] New `ios/HomeBarTests/StateAnnouncementTests.swift`, an extension of the serialized `MatchAccessibilityTests`, recording what is posted: each of the six messages posts its Copy string once, polite for the four empty and nothing-visible ones and assertive for the two errors (FR-001 to FR-003); a poster's polite text carries the low priority and assertive the high one. Also a card label with one, two and three lines, in US English, reads `A`, `A and B` and `A, B, and C` (SC-003)
- [x] T011 [US1] [any] In the same file, through `IngredientsView` with a store: a search that matches nothing posts the narrowing text and then the message; another letter that still matches nothing posts neither again; nothing matched turning into an empty bar posts the new message; a width change posts nothing; the message going away and coming back posts it again (FR-004, FR-005) (after T010)

### Implementation

- [x] T012 [US1] [any] New `ios/App/ScreenAnnouncement.swift`: a value with the text and its politeness; the poster, held in the environment so tests can replace it; and a view modifier that posts from `.task(id:)`. Cite SHL-034
- [x] T013 [P] [US1] [any] `ios/Catalog/CatalogStateViews.swift`: the empty view announces politely, the error view assertively. The loading view and prompt announce nothing (after T012)
- [x] T014 [P] [US1] [any] `ios/Ingredients/IngredientsStateViews.swift`: the empty and nothing-visible views announce politely, the error view assertively. `ios/Ingredients/IngredientsView.swift`: the narrowing text goes through the same poster at the priority it has today (after T012)
- [x] T015 [P] [any] `specs/areas/app-shell.md`: SHL-034 says when an announcement is made (FR-004); tag it, remove its difference, add a History row
- [x] T016 [P] [any] `specs/areas/pantry.md`: PAN-018 gains the same timing by linking to SHL-034, and that the narrowing text comes first on iOS (FR-005); tag it, remove its difference, extend the 020 History row
- [x] T017 [Mac] Run `make ios-project` for the new files, then `make ios-test` and SwiftLint

**Checkpoint**: SHL-034 and PAN-018 are met on both platforms, and SC-002 holds.

---

## Phase 4: Finish

- [x] T018 [any] Set `specs/020-screen-reader-parity/spec.md` to Built, run converge, and list the quickstart's "By ear" checks in #183's pull request for Collin

## Dependencies

- Phase 2 and Phase 3 share no source file, so they can be built at the same time. #183's branch still
  sits on #182's, because both edit `specs/areas/pantry.md`.
- T006, T008 and T020 change the same string in three places and must land together.
- Within a phase, tests come before the code they check.
- T013 and T014 need T012; T011 needs T010; T004 follows T003.

## Parallel Example

```text
PC:  T002, T003 → T004 → T005, T006 → T009
Mac: T022 → T020 → T021
Mac: T010 → T011 → T012 → T013, T014 → T017
```

## Implementation Strategy

Each pull request is complete without the next. If only one could ship, it would be User Story 1.

## Phase 5: Convergence

- [x] T019 In `ios/HomeBarTests/StateAnnouncementTests.swift`, test through `RootView` that leaving for the other destination and coming back with a message showing posts it once more, for an ingredient message and a recipe one per FR-004 (partial)
