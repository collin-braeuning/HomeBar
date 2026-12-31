# Tasks: Say "Twist", Not "Zest", for a Peel Garnish

**Input**: [spec.md](./spec.md), [plan.md](./plan.md), [quickstart.md](./quickstart.md)

**Tests**: The plan asks for one new test on each platform, seen to fail against the old catalog.

`[Opus]` is the Windows Opus session, `[PC]` Windows RC Dev and `[Mac]` Mac RC Dev.

## Phase 1: Setup

None. No project or dependency changes.

## Phase 2: The rules

- [X] T001 [Opus] Change CAT-040, CAT-048 and CAT-051 to the plan's wording, each ending `*(changed in 027)*`, and add a History row, in `specs/areas/catalog-format.md`

## Phase 3: User Story 1 - The recipe says what to cut (P1)

**Goal**: The 19 drinks say "twist" on both platforms, in their lines and steps.

**Independent test**: The 19 drinks read as the spec's table says, and nothing else in the catalog differs but `updatedAt`.

- [ ] T002 [US1] [PC] In `android/app/src/test/kotlin/com/homebar/catalog/ShippedCatalogTest.kt`, add the plan's test that no shipped preparation or step contains "zest" in any case, citing CAT-048, and expect "Lemon twist" for Cardinale and Remember the Maine. See the new test and the one that reads those lines fail
- [ ] T003 [US1] [PC] Change the 20 preparations in `specs/data/iba/garnish-lines.json`, and the 19 steps (as in the spec's table) and `updatedAt` (`2026-12-31T12:00:00Z`) in `specs/data/iba/recipe-text.json`. Generate `ios/HomeBar/Resources/catalog.json` and `android/app/src/main/assets/catalog.json` with `scripts/convert-iba-catalog.py`, and see T002's tests pass
- [ ] T004 [US1] [PC] Run the copied-words check (quickstart step 5) on `specs/data/iba/recipe-text.json`
- [ ] T005 [US1] [Opus] Compare `ios/HomeBar/Resources/catalog.json` with the spec's table and with the catalog before it (quickstart steps 3 and 4)
- [ ] T006 [US1] [Mac] The same as T002 in `ios/HomeBarTests/ShippedCatalogTests.swift` and `ios/HomeBarTests/SiteDrinks.swift`. See the tests fail with the catalog from before T003 put back for the run, and pass with the new one

## Phase 4: Checks and images

- [ ] T007 [PC] Run the Android unit tests, every `verify-*` check and ktlint
- [ ] T008 [PC] Render Android's images and copy them into `docs/screenshots/`, in a commit of their own. Only the plan's 12 change
- [ ] T009 [Mac] Run the iOS tests and SwiftLint
- [ ] T010 [Mac] Render iOS's images and take the iPhone Duo captures in the plan's table into `docs/screenshots/`, with the captures recorded in `docs/screenshots/README.md` (SCI-041), in a commit of their own. Look at every image that changed, and leave out any with only render noise
- [ ] T011 [Opus] Run `/speckit-converge`, and see that `specs/027-twist-garnish/spec.md` describes what was built

## Dependencies

- T001 can be done at any time before T011.
- T002, then T003, then T004, T005 and T007. T008 follows T005, so no image is made from wrong wording.
- T006 needs T003 pushed. T009 and T010 follow T006.
- T011 is last.

## In parallel

T004, T005 and T007, once T003 is done. T008 and the Mac's tasks, once T005 is done and the branch is pushed.

## Strategy

One story, one pull request on top of #293. The images are made once, at the end.
