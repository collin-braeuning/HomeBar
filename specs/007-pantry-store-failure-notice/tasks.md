# Tasks: Pantry Store Failure Notice

**Input**: Design documents from `specs/007-pantry-store-failure-notice/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/store-failure-notice.md, quickstart.md

**Tests**: Required. Constitution Principle V makes state-layer tests mandatory on both platforms,
and the contract names a test per row.

**Machine tags**: `[cloud]` code or doc edits any session can make · `[Mac]` needs Xcode / the iOS
simulator · `[PC]` needs the Android SDK / emulator. Code for both platforms can be written in the
cloud; only building, running and capturing needs the machine.

**Commit rule (merge gate 7)**: T001 is a spec-content commit and MUST be the first commit after
the spec commits already on this branch, before any platform code. No later commit may touch
`spec.md`, `plan.md`, `research.md`, `data-model.md`, `quickstart.md` or anything under
`contracts/` together with code; if one must change, stop and ask (constitution, Agent conduct).

## Format: `[ID] [P?] [Story] Description`

## Phase 1: Setup

- [ ] T001 [cloud] Remove the `<!-- verify-copy: not-yet-met -->` line above `## Pantry store notices (007)` and the paragraph explaining it ("**Contract, not yet met on either platform.** …") in `specs/002-ingredient-pantry/contracts/copy.md`. Commit alone with a `spec:` subject. `make verify-copy` now fails until T011/T012/T021/T022 land; that is expected.

---

## Phase 2: Foundational — durability on the boundary (blocks both stories)

**Purpose**: the store reports `persistent` / `sessionOnly` as a plain value (contract "The boundary gains durability").

### Tests

- [ ] T002 [P] [cloud] iOS D1–D3 in `ios/HomeBarTests/PantryStoreTests.swift`, in `PantryFallbackTests`: D1 a store URL that opens → `.persistent`, no report; D2 a throwing `storeURL` → `.sessionOnly`, `["open:Unopenable"]` exactly once (extend the existing `openFailureIsReported`); D3 the `PantryClient` built over the fallback answers `.sessionOnly` on repeated calls and `setOwned`/`owned` work on the temporary store with no further report. Name each test with its row id in the `@Test` title.
- [ ] T003 [P] [cloud] Android D1–D3 in `android/app/src/test/kotlin/com/homebar/pantry/FallbackPantryRepositoryTest.kt`: D1 healthy primary → `Persistent`, no failures; D2 `ThrowingPantryRepository` primary → `SessionOnly`, `listOf("open" to "IllegalStateException")`; D3 repeated `durability()` stays `SessionOnly`, reads/writes hit the fallback, no extra report. Put the row id in each test name.

### Implementation

- [ ] T004 [cloud] iOS: in `ios/HomeBar/Sources/Pantry/PantryClient.swift` add `enum PantryDurability: Equatable, Sendable { case persistent, sessionOnly }`; add `var durability: @Sendable () async -> PantryDurability = { .persistent }` to `PantryClient`; change `liveContainer(storeURL:diagnostics:)` to return `(container: ModelContainer, durability: PantryDurability)` (`.sessionOnly` in the `catch`); add a `durability: PantryDurability = .persistent` parameter to `backed(by:owner:now:)` and pass it through; `liveValue` passes the container's durability. Update the `_ = PantryClient.liveContainer(...)` call in `PantryStoreTests.swift` to destructure. Depends on nothing; T002 asserts it.
- [ ] T005 [cloud] Android: in `android/app/src/main/kotlin/com/homebar/pantry/PantryRepository.kt` add `enum class PantryDurability { Persistent, SessionOnly }` and `suspend fun durability(): PantryDurability = PantryDurability.Persistent` to the interface. In `FallbackPantryRepository.kt` add `@Volatile private var sessionOnly = false`, set it to `true` in `resolve()`'s catch before returning `fallback()`, and `override suspend fun durability(): PantryDurability { active(); return if (sessionOnly) PantryDurability.SessionOnly else PantryDurability.Persistent }`. In `android/app/src/test/kotlin/com/homebar/pantry/FakePantryRepository.kt` add `var durability = PantryDurability.Persistent` and override `durability()` to return it. T003 asserts it.
- [ ] T006 [cloud] Extend `scripts/verify-expectations.py`: add a check modelled on `check_pantry()` that reads `^\|\s*(D\d+)\s*\|` from `specs/007-pantry-store-failure-notice/contracts/store-failure-notice.md` and requires each id in `ios/HomeBarTests/PantryStoreTests.swift` and `android/app/src/test/kotlin/com/homebar/pantry/FallbackPantryRepositoryTest.kt`, and `^\|\s*(N\d+)\s*\|` required in `ios/HomeBarTests/IngredientsFeatureTests.swift` and `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt`. Wire it into `main()` like the pantry check. Land it in the same commit as the last of T002/T003/T008/T009/T018/T019 so the gate never fails at head.
- [ ] T007 [Mac] `make ios-test` — D-rows pass. [PC] `make android-test` — D-rows pass.

**Checkpoint**: both stores report durability; nothing user-visible yet.

---

## Phase 3: User Story 1 — Know when my marks won't be kept (P1) 🎯 MVP

**Goal**: the store notice (spec FR-001–FR-004, FR-008–FR-014; contract N1–N4, N12 in part).
**Independent test**: a substituted `sessionOnly` store shows the notice on a loaded list and only there; a `persistent` one never does.

### Tests

- [ ] T008 [P] [US1] [cloud] iOS N1–N4 in `ios/HomeBarTests/IngredientsFeatureTests.swift`, `IngredientsPantryFeatureTests` (helper `store(...)` gains a `durability` argument that sets `pantry.durability`): N1 `.persistent` → `storeNoticeShowing == false` after load; N2 `.sessionOnly` → `receive(\.storeIsSessionOnly)`, `storeNoticeShowing == true` once loaded; N3 `.sessionOnly` with `empty-catalog.json`, `not-json.json`, and before `loadFinished` → `false`; N4 after N2, send `.queryChanged`, `.categoryToggled`, `.ownedOnlyChanged(true)`, `.toggleOwned` twice, `.clearFilters` → still `true`; and in a `RootFeature` `TestStore` (pattern at the existing destination-switch tests in this file), switch to the recipes destination and back → `ingredients.storeNoticeShowing` still `true`. Row id in each `@Test` title.
- [ ] T009 [P] [US1] [cloud] Android N1–N4 in `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt` using `FakePantryRepository().apply { durability = SessionOnly }`: N1 `Loaded.storeNotice == false`; N2 `true` once `Loaded`; N3 `Empty` / `Error` / `Loading` carry no notice (they have no field — assert the state type); N4 after events (query, category, owned-only, two toggles, clear) still `true`, and across leaving and re-entering the destination (the `rememberRetainedStateHolder` pattern of `filters survive the destination leaving and are gone after process death`). Row id in each test name.
- [ ] T010 [US1] [cloud] Android semantics in `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt`: render `Ingredients(Loaded(..., storeNotice = true))`; assert a node with content description `Error. Your bar can't be saved. Marks you make now will be lost when the app closes.` that is a live region (assertive), and that the heading and body text are present.

### Implementation

- [ ] T011 [P] [US1] [cloud] iOS copy in `ios/HomeBar/Sources/Ingredients/Copy.swift`: `enum StoreNotice { static let heading = "Your bar can't be saved"; static let body = "Something went wrong opening your saved ingredients. Marks you make now will be lost when the app closes. Try closing and reopening the app."; static let announcement = "Error. Your bar can't be saved. Marks you make now will be lost when the app closes." }` — verbatim from copy.md.
- [ ] T012 [P] [US1] [cloud] Android copy in `android/app/src/main/res/values/strings.xml`: `pantry_store_notice_title`, `pantry_store_notice_body`, `pantry_store_notice_announcement`, verbatim, apostrophes escaped `\'`.
- [ ] T013 [US1] [cloud] iOS reducer `ios/HomeBar/Sources/Ingredients/IngredientsFeature.swift`: `State.storeIsSessionOnly = false`; computed `storeNoticeShowing` (`.loaded` && flag); `Action.storeIsSessionOnly`; in `.onAppear`'s `.merge`, add `.run { [pantry] send in if await pantry.durability() == .sessionOnly { await send(.storeIsSessionOnly) } }`; reducer case sets the flag, returns `.none`. (Sending only on `sessionOnly` keeps the existing exhaustive tests unchanged — research R2.)
- [ ] T014 [US1] [cloud] iOS view `ios/HomeBar/Sources/Ingredients/IngredientsView.swift`: in `.safeAreaInset(edge: .top)` render `VStack(spacing: 0) { storeNotice; narrowingBanner }`; `storeNotice` shows when `store.storeNoticeShowing`: `exclamationmark.triangle.fill`, heading `.subheadline.weight(.semibold)`, body `.footnote`, `.fixedSize(horizontal: false, vertical: true)` to wrap, `.background(.bar)`, `.accessibilityElement(children: .combine)`, `.accessibilityLabel(Copy.StoreNotice.announcement)`. Add `.onChange(of: store.storeNoticeShowing) { _, on in if on { AccessibilityNotification.Announcement(Copy.StoreNotice.announcement).post() } }` on the `NavigationStack`, beside the narrowing one. Fold cap: read `.division` and `.occlusion` reserved regions without letting the reader take layout space (a `GeometryReader` in the notice's `.background`, or `onGeometryChange(for:)`; a bare `GeometryReader` in the inset expands to fill the proposed height); pass them to `IngredientGridPlan.make(width:folds:)` (it already applies the active / vertical / intersecting test of 002 `layout.md`) and, when it returns a plan, cap the notice's width at `plan.leftWidth` minus horizontal padding and align leading.
- [ ] T015 [US1] [cloud] Android presenter `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsPresenter.kt`: `val durability by produceRetainedState(PantryDurability.Persistent) { value = pantry.durability() }`; pass `storeNotice = durability == PantryDurability.SessionOnly` into `Loaded`. Screen `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsScreen.kt`: add `val storeNotice: Boolean = false` to `Loaded`.
- [ ] T016 [US1] [cloud] Android UI `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsUi.kt`: first child of the header `Column` in `IngredientsLoaded` (inside the 40% cap) when `state.storeNotice`: Material 3 `Surface(color = MaterialTheme.colorScheme.errorContainer)` with `Icons.Filled.Warning`, title (`titleSmall`) and body (`bodySmall`), `Modifier.semantics(mergeDescendants = true) { contentDescription = announcement; liveRegion = LiveRegionMode.Assertive }`. Fold cap: use `rememberFoldBounds()` (same file); when non-null, `widthIn(max = <fold left in dp> - 16.dp)`.
- [ ] T017 [Mac] `make ios-test` and `make ios-test-turkish` green. [PC] `make android-test` green.

**Checkpoint**: User Story 1 complete and independently shippable.

---

## Phase 4: User Story 2 — Know when one change didn't save (P2)

**Goal**: the write notice (spec FR-005–FR-008; contract N5–N13).
**Independent test**: a substituted store whose writes fail shows the named notice, which clears at ten seconds or on the next tap; successes and superseded writes show nothing.

### Tests

- [ ] T018 [P] [US2] [cloud] iOS N5–N13 in `ios/HomeBarTests/IngredientsFeatureTests.swift` with `$0.continuousClock = clock` (`let clock = TestClock()`), extending the store helper: N5 failing `setOwned` → `failures == ["write:PantryFailure"]` before `receive(\.writeFailed)`, then the existing revert, `writeNotice?.id == x`; N6 `clock.advance(by: .milliseconds(9_900))` still set, `+ .milliseconds(100)` → `receive(\.writeNoticeExpired)`, `nil`; N7 `.toggleOwned(y)` → `writeFailure == nil` in the send's state assertion; N8 fail X, then fail Y → names Y, expires 10 s after Y; N9 two `.toggleOwned(x)` in a row with a slow `setOwned` → no `.writeFailed`; N10 `.inMemory` store, toggle twice and once onto the same state → no `.writeFailed`; N11 an `observe` stream that finishes and an `owned` that throws → no notice of either kind; N12 `sessionOnly` + failing write → `storeNoticeShowing && writeNotice != nil`; N13 timer keeps running with no view (advance 5 s → set, 10 s → cleared). Update `failedWriteRevertsOnlyThatMark` and `failedUnmarkReturnsToOwned` to receive `\.writeFailed` first.
- [ ] T019 [P] [US2] [cloud] Android N5–N13 in `android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt`, constructing the presenter with `now = { testScheduler.currentTime }`: N5 `writeFailure` set → `diagnostics.failures == listOf("write" to …)` and `Loaded.writeNotice?.id == x`; N6 `advanceTimeBy(9_900)` still set, `advanceTimeBy(100)` + `runCurrent()` → `null`; N7 next `ToggleOwned` → `null` in the very next emission; N8 two failures → names the second, expiry from the second; N9 `writeGate` + two taps → the first is cancelled, no notice; N10 success and no-op writes → no notice; N11 `observeFailure` → no notice; N12 `durability = SessionOnly` + failing write → both; N13 use the existing `filters survive the destination leaving…` pattern (`rememberRetainedStateHolder`) to leave and return before and after 10 s. Update the two existing failed-write tests if they assert the whole `Loaded`.
- [ ] T020 [US2] [cloud] Android semantics in `android/app/src/test/kotlin/com/homebar/ui/AccessibilityGateTest.kt`: `Loaded(..., writeNotice = <an ingredient>)` → node with content description `Error. Couldn't save your change to <name>. Try again.`, assertive live region, visible message text.

### Implementation

- [ ] T021 [P] [US2] [cloud] iOS copy in `Copy.swift`: `static func writeNotice(name: String) -> String { "Couldn't save your change to \(name). Try again." }` and `static func writeNoticeAnnouncement(name: String) -> String { "Error. Couldn't save your change to \(name). Try again." }`.
- [ ] T022 [P] [US2] [cloud] Android copy in `strings.xml`: `pantry_write_notice` = `Couldn\'t save your change to %1$s. Try again.` and `pantry_write_notice_announcement` = `Error. Couldn\'t save your change to %1$s. Try again.`
- [ ] T023 [US2] [cloud] iOS reducer `IngredientsFeature.swift`: `@Dependency(\.continuousClock) var clock`; `State.writeFailure: Ingredient.ID?`; computed `writeNotice: Ingredient?`; actions `.writeFailed(Ingredient.ID)`, `.writeNoticeExpired`; `private struct WriteNoticeTimerID: Hashable {}`. In `.toggleOwned`: `state.writeFailure = nil` and `return .merge(.cancel(id: WriteNoticeTimerID()), <existing write effect>)`. In the write effect's non-cancellation `catch`, after `diagnostics.recordPantryFailure`, `await send(.writeFailed(id))` before the existing resync. `.writeFailed`: set, return the 10 s `clock.sleep` effect `.cancellable(id: WriteNoticeTimerID(), cancelInFlight: true)`. `.writeNoticeExpired`: clear.
- [ ] T024 [US2] [cloud] iOS view `IngredientsView.swift`: `.safeAreaInset(edge: .bottom)` showing `Copy.writeNotice(name:)` for `store.writeNotice` in a capsule `.regularMaterial` label, wrapping, combined element labelled with the announcement; `.onChange(of: store.writeNotice?.id)` on the `NavigationStack` posts `Copy.writeNoticeAnnouncement(name:)` when non-nil; same fold cap as T014.
- [ ] T025 [US2] [cloud] Android presenter `IngredientsPresenter.kt`: constructor param `now: () -> Long = { android.os.SystemClock.elapsedRealtime() }` after `diagnostics`; `data class WriteFailure(val ingredientId: String, val failedAtMillis: Long)` (private, in the file); `var writeFailure by rememberRetained { mutableStateOf<WriteFailure?>(null) }`; in `ToggleOwned` set `writeFailure = null` first; in the write's non-cancellation `catch`, after `diagnostics.pantryFailed`, `writeFailure = WriteFailure(event.ingredientId, now())`; `LaunchedEffect(writeFailure) { val f = writeFailure ?: return@LaunchedEffect; delay((f.failedAtMillis + 10_000 - now()).coerceAtLeast(0)); if (writeFailure == f) writeFailure = null }`; `Loaded.writeNotice` = the catalog `Ingredient` for `writeFailure` while `now() < failedAtMillis + 10_000`. `IngredientsScreen.kt`: add `val writeNotice: Ingredient? = null` to `Loaded`. `HomeBarGraph.kt` keeps the default.
- [ ] T026 [US2] [cloud] Android UI `IngredientsUi.kt`: in `IngredientsLoaded`'s `BoxWithConstraints`, overlay `Snackbar` (the composable, no `SnackbarHost`) aligned `BottomStart` with padding, text `stringResource(R.string.pantry_write_notice, name)`, `Modifier.semantics(mergeDescendants = true) { contentDescription = announcement; liveRegion = LiveRegionMode.Assertive }`; same fold cap as T016.
- [ ] T027 [Mac] `make ios-test`, `make ios-test-turkish` green. [PC] `make android-test` green.

**Checkpoint**: both stories complete.

---

## Phase 5: Polish & evidence

- [ ] T028 [P] [cloud] iOS debug switch: `LaunchArguments.simulatedPantryFailure() -> String?` in `ios/HomeBar/Sources/App/LaunchArguments.swift` (`-simulatePantryFailure open|write`, unit test beside the existing ones in `ios/HomeBarTests/LaunchArgumentsTests.swift`); in `PantryClient.liveValue` under `#if DEBUG`, `open` → the `storeURL` closure throws a private `SimulatedFailure` error, `write` → wrap `setOwned` to throw `PantryFailure()`.
- [ ] T029 [P] [cloud] Android debug switch: `SIMULATE_PANTRY_FAILURE_EXTRA = "simulatePantryFailure"` read in `android/app/src/main/kotlin/com/homebar/MainActivity.kt` under `BuildConfig.DEBUG`, set on `HomeBarApplication.debugPantryFailure` (`@Volatile var … : String?`) **before** `setContent`; in `HomeBarApplication.kt` the `primary` lambda throws `java.io.IOException("simulated")` when it is `"open"`, and a private decorator around the repository throws from `setOwned` when it is `"write"`. Release builds never read the extra.
- [ ] T030 [Mac] Walk quickstart §2–§4 on iOS: notices, VoiceOver announcements, largest text, iPhone Duo Open / Partially Open / Closed.
- [ ] T031 [PC] Walk quickstart §2–§4 on Android: notices, TalkBack announcements, largest font, foldable emulator.
- [ ] T032 [Mac] Capture `docs/screenshots/ios_iphone-18-pro_ingredient-list-store-notice-compact.png` and `docs/screenshots/ios_ipad-pro-13-m5_ingredient-list-store-notice-expanded.png` (quickstart §5). If 005's scenario rendering has merged, render from a `sessionOnly` scenario instead.
- [ ] T033 [PC] Capture `docs/screenshots/android_phone-emulator-411dp_ingredient-list-store-notice-compact.png` and `docs/screenshots/android_phone-emulator-1333dp_ingredient-list-store-notice-expanded.png`.
- [ ] T034 [cloud] Add the four rows to `docs/screenshots/README.md`.
- [ ] T035 [cloud] Run `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy` and `python3 scripts/verify-commit-order.py origin/002-us2-us3-pantry-filtering` (or no argument once retargeted to `main`). `verify-copy` must list no 007 string as "not yet met".
- [ ] T036 [cloud] Tick these tasks and update `specs/007-pantry-store-failure-notice/decisions.md` "Not verified yet" with what T030–T033 found (work-tracking commit; `decisions.md` is classed as spec content by `verify-commit-order`, so if code has already landed, put this in the PR description instead of the file, or ask).

---

## Dependencies & Execution Order

- T001 first, alone.
- Phase 2 (T002–T007) blocks both stories: the reducer and presenter call `durability()`.
- US1 (Phase 3) and US2 (Phase 4) are independent of each other once Phase 2 is done; both edit `IngredientsFeature.swift`, `IngredientsView.swift`, `IngredientsPresenter.kt`, `IngredientsUi.kt`, `IngredientsScreen.kt`, `Copy.swift`, `strings.xml`, so do them in sequence in one branch, US1 first.
- T006 lands with the last D-/N-row test so `verify-expectations` never fails at head.
- Phase 5 after both stories. T032/T033 need T028/T029.

### Parallel opportunities

- T002 ∥ T003; T004 ∥ T005.
- Within each story: the iOS and Android test tasks are parallel, and the copy tasks are parallel.
- [Mac] and [PC] tasks can run at the same time on the two machines.

## Implementation Strategy

- **MVP**: Phase 1 + Phase 2 + User Story 1. That alone closes the silent data loss issue #22 was
  opened for.
- **Then** User Story 2, then Phase 5 evidence. Merge only with both stories done on both
  platforms (Principle VII; merge gate 3).
