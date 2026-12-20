# Research: Pantry Store Failure Notice (007)

Each entry: the question, what was decided, why, and what was rejected. Code references are to
`002-us2-us3-pantry-filtering` at `76e769d`, the branch this feature is stacked on.

## R1 — How the state layer learns the store could not be opened

**Today.** The open failure is caught and absorbed below the state layer on both platforms.

- iOS: `PantryClient.liveContainer(storeURL:diagnostics:)` (`ios/HomeBar/Sources/Pantry/PantryClient.swift`)
  catches the failure, calls `diagnostics.recordPantryFailure("open", …)` and returns an in-memory
  `ModelContainer`. `liveValue` is a `static let`, so this runs once, at first access of the
  dependency, before any view exists. The reducer never hears about it.
- Android: `FallbackPantryRepository` (`android/app/src/main/kotlin/com/homebar/pantry/FallbackPantryRepository.kt`)
  resolves lazily on the first call to any operation: it calls `primary().owned()`, and on a
  throw reports `pantryFailed("open", …)` and uses `fallback()` for the rest of the process. The
  presenter never hears about it either.

**Decision.** Add *Report durability* to the boundary (`contracts/store-failure-notice.md`):

- iOS: `enum PantryDurability: Equatable, Sendable { case persistent, sessionOnly }` and
  `var durability: @Sendable () async -> PantryDurability = { .persistent }` on `PantryClient`.
  The default keeps every existing memberwise `PantryClient(owned:setOwned:observe:)` in the tests
  compiling, and makes `testValue` and `.inMemory` report `persistent` unless a test says
  otherwise. `liveContainer` returns the durability alongside the container
  (`(container: ModelContainer, durability: PantryDurability)`), and `liveValue` passes it into
  `backed(by:owner:now:durability:)`.
- Android: `enum class PantryDurability { Persistent, SessionOnly }` and
  `suspend fun durability(): PantryDurability = PantryDurability.Persistent` as a default method on
  `PantryRepository`, so `RoomPantryRepository`, `ThrowingPantryRepository` and other fakes need no
  change. `FallbackPantryRepository` overrides it: `active()` (which forces resolution), then
  returns `SessionOnly` iff `resolve()` took the fallback branch, held in a `@Volatile` flag set
  inside the existing lock. `FakePantryRepository` gains `var durability = PantryDurability.Persistent`.

**Why.** The owner's standing note: don't tie UI and data layers together to fix data issues.
Principle II: views render state; side effects belong to the state layer. A value on the existing
boundary is the smallest change that puts the fact in state, and Principle V requires it be
substitutable in a test, which a value is and a broken file is not.

**Rejected.**
- *The view asks the store.* Forbidden by Principle II and by the owner's note.
- *Read it from diagnostics.* Diagnostics is output; a state layer that reads its own log couples
  presentation to logging, and the diagnostics contract says channels are for operators.
- *An observable stream of durability.* The value is decided once and never changes; a stream is
  more API for no behaviour. If a later feature adds mid-session retry, it becomes a stream then.
- *A throwing initialiser that the reducer catches.* Moves store construction into the reducer,
  which 002's SC-001a already flags as a first-paint risk.

## R2 — When the reducer and presenter ask

**Decision.** iOS: in `IngredientsFeature`'s `.onAppear` merge, a third `.run` effect awaits
`pantry.durability()` and sends `.storeIsSessionOnly` **only when the answer is `sessionOnly`**.
Android: `val durability by produceRetainedState(PantryDurability.Persistent) { value = pantry.durability() }`
in `IngredientsPresenter.present()`.

**Why only on `sessionOnly` (iOS).** `State.storeIsSessionOnly` starts `false`, so a `persistent`
answer changes nothing. Sending no action for it keeps every existing exhaustive `TestStore` in
`IngredientsFeatureTests` (which uses the default `persistent`) passing without a new
`receive`. The state value is the contract; the action is plumbing.

**Why retained (Android).** Same reason as the owned set: the producer re-runs on re-entry, and a
retained value means a return to the destination does not briefly show the notice missing.

## R3 — Timing the write notice testably

**Decision.**

- iOS: `@Dependency(\.continuousClock) var clock` in `IngredientsFeature`. On `.writeFailed(id)`:
  set `state.writeFailure = id` and return
  `.run { send in try await clock.sleep(for: .seconds(10)); await send(.writeNoticeExpired) }
  .cancellable(id: WriteNoticeTimerID(), cancelInFlight: true)`. `.toggleOwned` sets
  `writeFailure = nil` and merges `.cancel(id: WriteNoticeTimerID())` into its effect. Tests use
  `TestClock` and `await clock.advance(by: .seconds(10))`. Because the timer lives in the store,
  it keeps counting while another destination shows (spec FR-005), with no extra work.
- Android: `data class WriteFailure(val ingredientId: String, val failedAtMillis: Long)` held in
  `rememberRetained { mutableStateOf<WriteFailure?>(null) }`, so it survives a destination switch
  and a configuration change like the filter criteria do. The presenter takes a new constructor
  parameter `now: () -> Long` (default: a monotonic millisecond clock,
  `{ android.os.SystemClock.elapsedRealtime() }`), stamps `failedAtMillis = now()` on failure, and
  runs `LaunchedEffect(writeFailure) { val f = writeFailure ?: return@LaunchedEffect;
  delay((f.failedAtMillis + 10_000 - now()).coerceAtLeast(0)); if (writeFailure == f) writeFailure = null }`.
  The state exposes the notice only while `now() < failedAtMillis + 10_000`, so a return after
  expiry never shows a stale frame before the effect clears it. Tests pass
  `now = { testScheduler.currentTime }` and use `advanceTimeBy`.

**Why the asymmetry.** TCA effects outlive the view; Circuit presenter coroutines end when the
destination leaves composition. Counting from a stamped instant is how Android gets the same rule
iOS gets for free. This is the documented TCA/Circuit asymmetry (constitution, "Architectural
asymmetry is accepted"), stated here so it is not mistaken for drift.

**Rejected.** A platform transient-message host (`SnackbarHostState.showSnackbar`) owning the
timing: it holds the timer in the view, which Principle II forbids, and its duration differs by
accessibility setting on Android only, which breaks parity.

**Robolectric caveat (not verified here).** `IngredientsPresenterTest` mixes plain JVM tests and
Robolectric ones. `SystemClock.elapsedRealtime()` is only the default; tests always inject `now`, so
plain JVM tests never call it.

## R4 — Announcements

**Decision.** iOS: on the `NavigationStack` in `IngredientsView` (where the narrowing
announcement already lives, because a modifier on a view created by the change misses its first
value), `.onChange(of: store.storeNoticeShowing)` posts `Copy.StoreNotice.announcement` when it
becomes `true`, and `.onChange(of: store.writeNotice?.id)` posts `Copy.writeNoticeAnnouncement(name)`
when it becomes non-nil. Android: each notice's container has
`Modifier.semantics(mergeDescendants = true) { contentDescription = announcement; liveRegion = LiveRegionMode.Assertive }`,
the same pattern `IngredientsError` (`IngredientsStateUi.kt`) uses for the unreadable catalog.

**Repeated failures of the same ingredient.** A second failure of X can only follow a new tap,
and every tap clears the notice (N7), so the value always passes through `nil` and `onChange`
fires. No sequence number is needed.

**Rejected.** `View.announceForAccessibility` on Android: deprecated from API 36 in favour of
live regions and panes.

## R5 — Where each notice sits (chrome)

**iOS.** Store notice: a new first row in the existing `.safeAreaInset(edge: .top)`, stacked above
`narrowingBanner` in a `VStack(spacing: 0)`; `exclamationmark.triangle.fill` SF Symbol, heading
in `.subheadline.weight(.semibold)`, body in `.footnote`, `.background(.bar)`. Write notice:
`.safeAreaInset(edge: .bottom)` with a capsule-shaped `.regularMaterial` label, above the tab bar.
Both `.accessibilityElement(children: .combine)` with the announcement as label.

**Android.** Store notice: the first child of the header `Column` in `IngredientsLoaded`
(`IngredientsUi.kt`), inside the 40% height cap, as a Material 3 `Surface` in
`colorScheme.errorContainer` with a `Icons.Filled.Warning` icon. Write notice: overlaid at the
bottom of `IngredientsLoaded`'s `BoxWithConstraints`, a Material 3 `Snackbar` composable used
directly (no `SnackbarHost`, so the presenter owns the lifetime; see R3).

**Fold.** Both platforms already detect a fully occluding vertical fold for the grid: iOS reads
`proxy.reservedRegions(kind: .division)` and `(kind: .occlusion)` in `IngredientsView`; Android has
`rememberFoldBounds()` (private, and the notices go in the same file, so it stays private) and `FoldingFeature.splitsColumns()` in `IngredientsUi.kt`. Each notice
reuses that result to cap its width at the fold's leading edge (minus the screen's horizontal
padding) and align leading. Partially Open is the owner's low priority ("as long as it isn't
completely broken").

**Noticed, not changed.** The existing narrowing banner and search field span the full width and
are not fold-confined. That is 002's, not this feature's; recorded in `decisions.md`.

## R6 — Gating the copy before the code exists

**Decision.** Strings in 002's `copy.md` under `<!-- verify-copy: not-yet-met -->` now; the
implementation's first commit removes the marker. See spec Clarifications.

**Why not a 007 copy file.** `verify-copy.py` reads one file, 002's `copy.md`, described as
"every string on the ingredient screens, written once". The notices are on that screen. A second
file means teaching the gate a second path for no gain.

**Why not gated now.** `verify-copy` would fail on this pull request until code lands, and the
shared rule is that cloud gates pass before every push.

## R7 — Making the failures reachable for screenshots and screen-reader walks

A real open failure needs a full disk or a damaged file; a real write failure needs the disk to
fill mid-session. Neither is something a person checking a screen can arrange.

**Decision.** One debug-only switch per platform, following the existing launch-option pattern:

- iOS: `-simulatePantryFailure open|write`, parsed in `ios/HomeBar/Sources/App/LaunchArguments.swift`
  beside `-startDestination`. Under `#if DEBUG`, `PantryClient.liveValue` reads it: `open` makes the
  `storeURL` closure throw (exercising the real fallback and its `open` report); `write` wraps the
  live client so `setOwned` throws `PantryFailure()`.
- Android: intent extra `simulatePantryFailure` (`open`|`write`), camelCase like the existing `startDestination`, read in `MainActivity` under
  `BuildConfig.DEBUG` beside `START_DESTINATION_EXTRA`, stored on `HomeBarApplication` as
  `@Volatile var debugPantryFailure: String?`. The `primary` lambda in `HomeBarApplication`
  throws `java.io.IOException("simulated")` when it is `open` (resolution is lazy, so it runs after
  `MainActivity.onCreate` sets the flag). For `write`, `HomeBarApplication` wraps the repository
  in a small decorator whose `setOwned` throws when the flag is `write`. The process must be
  force-stopped before launching with the extra, because the store resolves once per process.

Release builds ignore both. Neither touches the stored pantry.

**If 005 merges first.** 005 (state-driven screenshots, PR not yet merged) replaces launch options
with named scenarios rendered from state. Then the store notice screenshot is a scenario input
(`pantryDurability: sessionOnly`) instead, and the `open` switch is still useful for the
screen-reader walk only. Recorded in tasks as an alternative path.

## R8 — Extending `verify-expectations` to the D-rows

**Decision.** `scripts/verify-expectations.py` gains a second contract-row check modelled on
`check_pantry()`: read `^\|\s*(D\d+)\s*\|` from `specs/007-pantry-store-failure-notice/contracts/store-failure-notice.md`
and require each id to appear in `ios/HomeBarTests/PantryStoreTests.swift` and
`android/app/src/test/kotlin/com/homebar/pantry/FallbackPantryRepositoryTest.kt`; likewise
`N\d+` against `ios/HomeBarTests/IngredientsFeatureTests.swift` and
`android/app/src/test/kotlin/com/homebar/ingredients/IngredientsPresenterTest.kt`.

**Why.** 002's `pantry.md` records that an expectation table no script reads "reverts to review
vigilance — which is the gap that script exists because of". Same reasoning, same crude check.
It lands with the tests, not before: adding it tonight would fail the gate on a spec-only branch.
