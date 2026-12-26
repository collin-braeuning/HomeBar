# Contract: Pantry Store Failure Notice

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) | **Model**: [../data-model.md](../data-model.md)

Every expectation here MUST hold on **both** platforms. It extends 002's
[`pantry.md`](../../002-ingredient-pantry/contracts/pantry.md) — the boundary, the diagnostics
channel and the failure behaviour stay as written there — and takes its strings from 002's
[`copy.md`](../../002-ingredient-pantry/contracts/copy.md#pantry-store-notices-007). Behaviour is
contracted; chrome is not (Principle III).

## The boundary gains durability

The pantry abstraction (`PantryClient` on iOS, `PantryRepository` on Android) gains one operation.
Like the rest of the boundary it carries a plain value and nothing else.

| Operation | Effect |
|---|---|
| Report durability | `persistent` if the on-disk store opened; `sessionOnly` if opening it failed and the session fell back to a temporary store. If the store has not been used yet, this opens it. Never throws. Never changes for the life of the process |

Why a query and not a stream: the answer is decided once, at the first use of the store, and the
fallback is never undone mid-session (002 `pantry.md`). A stream would carry one value forever.

Why on the boundary and not on the diagnostics client: diagnostics is an output the state layer
writes to, not an input it reads, and making the state layer read its own log to decide what to
show would couple the two. The store already knows; it says so through the same boundary it uses
for everything else.

### Durability expectations

Each row MUST be covered by a store-level test on **each** platform, naming the row id: iOS in
`PantryStoreTests.swift`, Android in `FallbackPantryRepositoryTest.kt`. `verify-expectations.py`
is extended to read these ids (tasks T006), as it reads 002's P-rows.

| # | Given | When | Then |
|---|---|---|---|
| D1 | An on-disk store that opens | Report durability | `persistent`. Nothing is reported on the *Pantry store failed* channel |
| D2 | An on-disk store that cannot be opened | Report durability | `sessionOnly`. `open` is reported on the channel **exactly once**, and before durability is returned |
| D3 | A store that has reported `sessionOnly` | Report durability again, and use the store | Still `sessionOnly`. Nothing further is reported for the open; reads and writes go to the temporary store |

## The notices

Two values decide what is shown, both owned by the state layer (TCA reducer on iOS, Circuit
presenter on Android), never by a view:

- **Store is session-only**: true once the store has reported `sessionOnly`. Never returns to
  false within a process.
- **Write failure**: the ingredient whose write most recently failed, and when, or nothing.

The **store notice** shows when *store is session-only* and the ingredient catalog is loaded
(including when a filter leaves nothing visible). The **write notice** shows when a *write failure*
exists, less than ten seconds old, and the catalog is loaded; it names that ingredient.

### Notice expectations

Each row MUST be covered by a state-layer test on **each** platform, naming the row id: iOS in
`IngredientsFeatureTests.swift` (TCA `TestStore`), Android in `IngredientsPresenterTest.kt`
(Circuit `presenterTestOf` / `test`). The store is substituted in every one; none touches a real
file.

| # | Given | When | Then |
|---|---|---|---|
| N1 | A `persistent` store and a catalog that loads | The destination is shown | No store notice and no write notice, at any point |
| N2 | A `sessionOnly` store and a catalog that loads | The destination is shown | Store notice shows. The *Pantry store failed* `open` report already exists when it does (ordering: 002 `pantry.md`) |
| N3 | A `sessionOnly` store | The catalog is loading, is empty, or cannot be read | No store notice. Only that presentation |
| N4 | The store notice is showing | Search, category and owned-only filters change; a row is marked and unmarked; the filter leaves nothing visible; the person leaves the destination and returns | Store notice still shows. There is no event that dismisses it |
| N5 | A loaded catalog | A write for ingredient X fails | `write` is reported, then X returns to the store's state (002 behaviour, unchanged), and the write notice names X |
| N6 | The write notice names X | Ten seconds pass after the failure | No write notice. At 9.9 seconds it still shows |
| N7 | The write notice names X | Any ingredient is marked or unmarked | No write notice, at once, before that write completes |
| N8 | The write notice names X | A write for Y fails | The write notice names Y, and shows until ten seconds after Y's failure |
| N9 | Two taps on X in one frame, so the first write is superseded | The first write is cancelled | No write notice for it |
| N10 | A write that succeeds, and a write that changes nothing (already in the requested state) | It completes | No write notice |
| N11 | The observation fails, or a read fails | The failure is handled as 002 says | No notice of either kind |
| N12 | A `sessionOnly` store and the store notice showing | A write fails | Both notices show |
| N13 | The write notice names X | The person leaves the destination and returns before ten seconds after the failure, or after | Before: it still shows, until ten seconds after the failure. After: it does not show |

N6 and N13 are asserted with a controlled clock on both platforms (iOS: TCA `TestClock` through
`@Dependency(\.continuousClock)`; Android: the coroutine test scheduler's virtual time plus an
injected time source). A test that waits ten real seconds is not acceptable.

## Announcements

Each notice is announced with its contracted announcement (copy.md) **when it begins to show**:
the store notice when *store is session-only* first becomes visible, the write notice each time a
failure sets it. iOS posts an `AccessibilityNotification.Announcement`; Android exposes the notice
as an assertive live region whose content description is the announcement. Returning to the
destination while a notice already shows MAY repeat it and need not.

Announcements are verified by a person with VoiceOver and TalkBack (`quickstart.md`) and, on
Android, by the Robolectric semantics assertions in `AccessibilityGateTest.kt` (the notice node's
content description equals the announcement, and it is a live region). They are not asserted at
the state layer, which does not speak.

## Placement rules (behaviour, not chrome)

- Neither notice is a dialog, sheet or alert. Neither takes focus. Neither has a control.
- The store notice is above the list's content; the write notice is below it. Both may show at
  once.
- Both wrap at the largest text size rather than truncating.
- When a fully occluding vertical fold crosses the window (the same test as 002
  [`layout.md`](../../002-ingredient-pantry/contracts/layout.md#the-fold-decision)), each notice is
  confined to the leading side of the fold. A notice never renders beneath a hinge or occlusion.
- On Android the store notice sits in the header that 002 caps at 40% of the height, so it cannot
  push the list out of reach; it scrolls within that cap with the rest of the header.

## What this contract does not cover

- A notice for read or observe failures (spec FR-007).
- Recovery: no mid-session retry of the open, no repair, no export.
- New diagnostics. The channel, its values and its privacy rules are 002's and are unchanged.
