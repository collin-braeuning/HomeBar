# Data Model: Pantry Store Failure Notice (007)

Nothing persisted changes. No schema version, no migration, no new record (Principle IV is
untouched). What is added is one boundary value and two pieces of state-layer state per platform.

## Boundary value: `PantryDurability`

| Platform | Declaration | File |
|---|---|---|
| iOS | `enum PantryDurability: Equatable, Sendable { case persistent, sessionOnly }` | `ios/HomeBar/Sources/Pantry/PantryClient.swift` |
| Android | `enum class PantryDurability { Persistent, SessionOnly }` | `android/app/src/main/kotlin/com/homebar/pantry/PantryRepository.kt` |

Exposed by:

| Platform | Member | Default |
|---|---|---|
| iOS | `PantryClient.durability: @Sendable () async -> PantryDurability` | `{ .persistent }` |
| Android | `PantryRepository.durability(): PantryDurability` (`suspend`) | `PantryDurability.Persistent` (interface default) |

Who answers `sessionOnly`: iOS `PantryClient.liveValue` when `liveContainer` took the in-memory
branch; Android `FallbackPantryRepository` when `resolve()` took the `fallback()` branch. Every
other implementation (Room store, in-memory test store, fakes) reports the default unless a test
sets it.

Lifecycle: decided at first use; constant thereafter (contract D3).

## State: iOS `IngredientsFeature.State`

| Field | Type | Initial | Meaning |
|---|---|---|---|
| `storeIsSessionOnly` | `Bool` | `false` | The store reported `sessionOnly`. Never reset |
| `writeFailure` | `Ingredient.ID?` | `nil` | The ingredient whose write most recently failed, while its notice lasts |

Derived, never stored (Principle II):

| Computed | Rule |
|---|---|
| `storeNoticeShowing: Bool` | `status` is `.loaded` **and** `storeIsSessionOnly` |
| `writeNotice: Ingredient?` | `status` is `.loaded(all)` and `writeFailure` is non-nil → `all[id: writeFailure]`; else `nil` |

New actions:

| Action | Sent by | Effect on state | Effect |
|---|---|---|---|
| `.storeIsSessionOnly` | `.onAppear`'s durability effect, only on `sessionOnly` | `storeIsSessionOnly = true` | none |
| `.writeFailed(Ingredient.ID)` | `.toggleOwned`'s write effect, in its non-cancellation `catch`, **after** `diagnostics.recordPantryFailure("write", …)` and **before** the existing `.ownedChanged` / `.writeReverted` | `writeFailure = id` | start (or restart) the 10 s timer, `cancellable(id: WriteNoticeTimerID(), cancelInFlight: true)` |
| `.writeNoticeExpired` | the timer | `writeFailure = nil` | none |

Changed action:

| Action | Added behaviour |
|---|---|
| `.toggleOwned` | `writeFailure = nil`, and `.cancel(id: WriteNoticeTimerID())` merged with the existing write effect |

New dependency: `@Dependency(\.continuousClock) var clock`.

## State: Android `IngredientsScreen.State.Loaded`

| Field | Type | Default | Meaning |
|---|---|---|---|
| `storeNotice` | `Boolean` | `false` | Show the store notice. The presenter sets it from durability; `Loaded` is already the only state in which it can show |
| `writeNotice` | `Ingredient?` | `null` | The ingredient to name in the write notice, or none |

Defaults keep every existing `Loaded(...)` construction (previews, `AccessibilityGateTest`) compiling.

Presenter-held (not in `State`):

| Holder | Type | Kept by | Meaning |
|---|---|---|---|
| `durability` | `PantryDurability` | `produceRetainedState(Persistent) { value = pantry.durability() }` | The store's answer |
| `writeFailure` | `WriteFailure?` where `data class WriteFailure(val ingredientId: String, val failedAtMillis: Long)` | `rememberRetained { mutableStateOf(null) }` | Survives a destination switch and a configuration change, like `criteria` |

Mapping to `Loaded`:

- `storeNotice = durability == PantryDurability.SessionOnly`
- `writeNotice = writeFailure?.takeIf { now() < it.failedAtMillis + 10_000 }?.let { f -> all.firstOrNull { it.id == f.ingredientId } }`

Transitions inside the presenter:

| Trigger | Change |
|---|---|
| `Event.ToggleOwned` | `writeFailure = null` before launching the write |
| A write's non-cancellation `catch` | after `diagnostics.pantryFailed("write", …)`: `writeFailure = WriteFailure(id, now())` (then the existing override handling) |
| `LaunchedEffect(writeFailure)` | waits until `failedAtMillis + 10_000`, then clears it if unchanged |

New constructor parameter: `now: () -> Long = { SystemClock.elapsedRealtime() }`, after
`diagnostics`. `HomeBarGraph` keeps the default.

## Copy accessors

| Platform | Accessor | Strings (copy.md "Pantry store notices (007)") |
|---|---|---|
| iOS | `Copy.StoreNotice.heading`, `.body`, `.announcement` | store notice |
| iOS | `Copy.writeNotice(name:)`, `Copy.writeNoticeAnnouncement(name:)` | write notice |
| Android | `R.string.pantry_store_notice_title`, `_body`, `_announcement` | store notice |
| Android | `R.string.pantry_write_notice` (`%1$s`), `R.string.pantry_write_notice_announcement` (`%1$s`) | write notice |

`Copy.swift` and `strings.xml` hold the literals; `verify-copy` checks them once the marker is
removed. Android escapes the apostrophes as `\'`.
