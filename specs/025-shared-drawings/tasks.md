# Tasks: One Drawings File for Both Apps

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [research.md](./research.md),
[contracts/drawings-file.md](./contracts/drawings-file.md), [quickstart.md](./quickstart.md)

**Tests**: Required. Each platform tests reading the shipped file, each fault, and the report.

## Format: `[ID] [P?] [Story?] [Where] Description`

- **[P]**: can run beside its neighbors
- **[US1]** a drawing is changed once, **[US2]** nothing looks different, **[US3]** an unreadable file
- **[any]** edits only; **[Mac]** needs Xcode; **[PC]** needs the Android SDK

Paths are shortened: `ios/…` is `ios/HomeBar/Sources/…`, `ios-test/…` is `ios/HomeBarTests/…`, `android/…` is
`android/app/src/main/kotlin/com/homebar/…`, `android-test/…` is `android/app/src/test/kotlin/com/homebar/…`.

**True of both pull requests**: it opens as a draft; changed area rules end with `*(changed in 025)*` and the area gains
a History row; code cites rule ids; a new iOS file means running `make ios-project`; the affected tests,
`make verify-*` and lint pass; and its part of [quickstart.md](./quickstart.md) is done before it is marked ready.

## Phase 1: Setup

- [X] T001 [P] [US2] [Mac] Draw all 154 pairs in light and dark from `main` with `ios/Drawing/DrinkDrawing.swift`'s all-pairs preview, and keep the images outside the repository
- [X] T002 [P] [US2] [PC] The same with `android/drawing/DrinkDrawing.kt`'s

## Phase 2: Pull request 1, the file, its check and the glasses

Closes #277.

**Goal**: both apps draw their glasses from one file.

**Independent test**: change a glass's shape in the source, make the copies, and see it change in both apps.

- [X] T003 [US1] [any] Add `specs/data/drawings.json` with the version and the 11 glasses' shapes, from `ios/Drawing/Glasses.swift`. Compare each number with `android/drawing/Glasses.kt`, and stop and ask if the two differ
- [X] T004 [US1] [any] Add `scripts/build-drawings.py`, which writes `ios/HomeBar/Resources/drawings.json` and `android/app/src/main/assets/drawings.json`, and with `--check` finds the faults in [the contract](./contracts/drawings-file.md#faults) that apply to glasses. Add `make drawings` and `make verify-drawings` to `Makefile`, the second to `make test`, and a step to `.github/workflows/tests.yml`
- [X] T005 [P] [US3] [Mac] Add `ios-test/DrawingsTests.swift`: the shipped file reads, has all 11 glasses, and each kind of fault gives its reason. In `ios-test/SharedCatalogTests.swift`: a failure is recorded once, before the catalog's reports, and the catalog still loads
- [X] T006 [P] [US3] [PC] The same in `android-test/drawing/DrawingsTest.kt` and `android-test/catalog/SharedCatalogTest.kt`. Add the channel to `android-test/catalog/RecordingDiagnostics.kt`
- [X] T007 [P] [US1] [Mac] Add the reader, `ios/Drawing/Drawings.swift`, and use it for the glasses in `ios/Drawing/DrinkDrawing.swift` and `ios/Drawing/MessageDrawing.swift`. Remove the shapes from `ios/Drawing/Glasses.swift`. Add *Drawings failed* to `ios/Catalog/DiagnosticsClient.swift` and report it from `ios/Catalog/SharedCatalog.swift`. With no drawings, a drawing keeps its size and draws nothing
- [X] T008 [P] [US1] [PC] The same with `android/drawing/Drawings.kt`, `android/drawing/DrinkDrawing.kt`, `android/drawing/MessageDrawing.kt`, `android/drawing/Glasses.kt`, `android/catalog/Diagnostics.kt`, `android/catalog/SharedCatalog.kt` and `android/HomeBarGraph.kt`, holding the drawings as [R3](./research.md#r3-reading-the-file) says
- [X] T009 [P] [US1] [any] Add `specs/areas/drawings.md` with DRW-001 to DRW-005, DRW-009 and DRW-010, and list it in `specs/areas/README.md` and `specs/areas/writing-an-area.md`. Change SHL-016, SHL-037 and SHL-038 in `specs/areas/app-shell.md`, SCI-044 and SCI-058 in `specs/areas/screenshots-and-ci.md`, and add the channel to `specs/contracts/diagnostics.md`
- [X] T010 [P] [US2] [Mac] Compare the pairs with T001's and the screenshots with `docs/screenshots/`. All 154 pairs and
  the message drawings have the same pixels in light and dark. No screenshot was retaken: renders of this branch and its
  base differ by at most 2 of 255, in translucent bars, and the larger differences from `docs/screenshots/` are on the
  base too (2026-12-30)
- [X] T011 [P] [US2] [PC] Compare the pairs with T002's and the screenshots with `docs/screenshots/`. All 154 pairs are the same. One image was retaken, the empty recipe list: its martini's foot was a copy drawn with arcs and is now the glass's own rounded rectangle, 61 pixels different at the edges (accepted 2026-12-30)

**Checkpoint**: nothing looks different, and no glass shape is left in code.

## Phase 3: Pull request 2, the garnishes

Closes #278.

**Goal**: both apps draw everything from the file.

**Independent test**: move the cherry on the rocks glass in the source and see it move in both apps.

- [X] T012 [US1] [any] Add the garnishes, their shapes, the named colors, and each glass's rim, sizes, places and what is behind it to `specs/data/drawings.json`, from `ios/Drawing/Glasses.swift`, `ios/Drawing/Garnishes.swift` and `ios/Theme/DrawingColors.swift`. Compare each number with Android's, and stop and ask if the two differ
- [X] T013 [US1] [any] Work out the slice, peel, rims and celery for each glass in `scripts/build-drawings.py`, by [the contract's table](./contracts/drawings-file.md#what-only-the-source-has), and check the garnish faults
- [X] T014 [P] [US3] [Mac] In `ios-test/DrawingsTests.swift`: every garnish has its shapes and a place on every glass, and the garnish faults. In `ios-test/DrinkDrawingTests.swift` change only how a test gets a glass's rim, shapes and garnishes, never what it expects, so it checks the move
- [X] T015 [P] [US3] [PC] The same in `android-test/drawing/DrawingsTest.kt`, and in `android-test/drawing/DrinkDrawingTest.kt`
- [X] T016 [P] [US1] [Mac] Read the garnishes in `ios/Drawing/Drawings.swift`. Reduce `ios/Drawing/Garnishes.swift` to moving shapes to their place and choosing behind or in front. Remove `GlassPlacement`, and every color but the glass's mix from `ios/Theme/DrawingColors.swift`
- [X] T017 [P] [US1] [PC] The same in `android/drawing/Drawings.kt`, `android/drawing/Garnishes.kt`, `android/drawing/Glasses.kt` and `android/theme/DrawingColors.kt`
- [X] T018 [P] [US1] [any] Add DRW-006 to DRW-008 to `specs/areas/drawings.md`, change CAT-062 in `specs/areas/catalog-format.md`, and point from `specs/021-visual-design/contracts/look.md` to the area
- [X] T019 [P] [US2] [Mac] Compare the pairs with T001's and the screenshots with `docs/screenshots/`. Of the 308 pair
  images, 47 differ, by at most 1 of 255, and the 14 message drawings have the same pixels. No screenshot was retaken: what
  differs by more than 2 is a few pixels of ingredient images that also differ between renders of the base (2026-12-30)
- [X] T020 [P] [US2] [PC] Compare the pairs with T002's and the screenshots with `docs/screenshots/`. At most 13
  pixels of the 154 pairs differ, by at most 2 of 255, and the message drawings and all 40 screenshots are byte-identical
  (2026-12-30)

**Checkpoint**: a drawing is changed in one place.

## Phase 4: Polish

- [ ] T021 [any] Run `/speckit-converge` after pull request 2. Then do T001 of `specs/024-drink-looks/tasks.md`

## Dependencies

- T001 and T002 come before any app code changes.
- In pull request 1: T003, then T004, then T005 and T006, then T007 and T008, then T010 and T011.
- In pull request 2: T012, then T013, then T014 and T015, then T016 and T017, then T019 and T020.

## In parallel

The iOS and Android tasks of each step, and the area specs (T009, T018) beside them.

## Strategy

Pull request 1 proves the file, the script and the readers on the simpler half. Neither changes what a person sees, so
any image that differs is a bug.
