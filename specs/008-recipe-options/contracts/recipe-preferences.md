# Contract: Recipe Preferences Persistence

**Status**: Accepted (implemented in PR #58) | **Spec**: [../spec.md](../spec.md) (FR-012, FR-014, FR-015, FR-020 to
FR-023) | **Model**: [../data-model.md](../data-model.md) |
**Research**: [R4](../research.md#r4--where-the-chosen-unit-and-favorites-are-stored)

Every expectation here MUST hold on **both** platforms. Written as behaviour, not schema, like
002's `pantry.md`: SwiftData and Room produce different schemas from the same rules, and parity
lives in what the store does.

## The boundary

Each platform exposes the store to its state layer through one injectable abstraction —
`RecipePreferencesClient` on iOS, `RecipePreferencesRepository` on Android — whose surface is
plain values. No `@Model`, `ModelContext`, entity or DAO crosses it, and a state-layer test MUST
be able to substitute an in-memory implementation (Principle V, 002 R4).

| Operation | Effect |
|---|---|
| Read favorites | The recipe ids with an undeleted favorite record for the current owner. Order is not part of the contract |
| Set favorite (recipe, `true`/`false`) | Applies the favorite transitions below. Sets a desired state; never toggles. Idempotent |
| Read unit | The current owner's display unit, or none if they have never chosen. None shows `oz` |
| Set unit (unit) | Applies the unit transitions below. Idempotent |
| Observe | Emits favorites and the unit on every change, so screens reflect a write without re-reading. Where two state holders show the same recipe at once (Android's list and detail presenters on a two-pane layout), the boundary emits the desired state as soon as a set is called and keeps emitting it if the write then fails, so both agree in the same frame (FR-014) |

The store is separate from the pantry store, with its own schema at version 1 (research R4). It
does not read or write pantry records.

## Expectations: favorites

The favorite record follows 002's pantry record exactly; rows F2–F6 are P2–P6 with "owned" read
as "favorite".

| # | Given | When | Then |
|---|---|---|---|
| F1 | An empty store | Read favorites | Empty. Not an error, not null |
| F2 | An empty store | Set favorite R true | One record: new id, `recipeId` R, owner = current, `deletedAt` null, `updatedAt` set |
| F3 | R is a favorite | Set favorite R false | Same record id. `deletedAt` set, `updatedAt` advanced. Record count unchanged |
| F4 | R was favorited then unfavorited | Set favorite R true | Same record id revived: `deletedAt` null, `updatedAt` advanced. Still exactly one record for R |
| F5 | R is a favorite | Set favorite R true | No write. `updatedAt` unchanged |
| F6 | R is not a favorite (soft-deleted) | Set favorite R false | No write. `updatedAt` unchanged |
| F7 | R favorite, S soft-deleted, T never touched | Read favorites | `{R}` only |

## Expectations: units

| # | Given | When | Then |
|---|---|---|---|
| U1 | An empty store | Read unit | None. Every recipe shows `oz` |
| U2 | No unit record | Set unit `ml` | One record: new id, `unit` ml, owner = current, `deletedAt` null, `updatedAt` set |
| U3 | The unit is `oz` | Set unit `parts` | Same record id, `unit` parts, `updatedAt` advanced. Still exactly one unit record for the owner |
| U4 | The unit is `oz` | Set unit `oz` | No write. `updatedAt` unchanged |
| U5 | No unit record | Set unit `oz` | One record with `unit` oz. Choosing the default is still a choice, and keeping it means a later change of default can't override it |
| U6 | A record whose stored `unit` is not `ml`, `oz` or `parts` | Read unit | None (shows `oz`). The record is not rewritten or deleted |
| U7 | The owner's unit record is soft-deleted (`deletedAt` set) | Read unit, then set unit `oz` | The read gives none (shows `oz`). The set revives the same record id: `unit` oz, `deletedAt` null, `updatedAt` advanced. Still exactly one unit record for the owner, as F4 for favorites |

## Expectations: both

| # | Given | When | Then |
|---|---|---|---|
| B1 | Several favorites and a unit set | Close the store and reopen it | Identical favorites and unit (FR-015, SC-004) |
| B2 | A store written at schema version 1 | Open it with the current app | Reads successfully. The round-trip that makes a future migration's absence fail loudly (002 R9) |
| B3 | Records owned by a different owner id | Read for the current owner | Invisible. Not deleted, not adopted |
| B4 | A favorite record whose `recipeId` the catalog does not contain | Read for display | Not shown, **not** deleted (FR-022) |
| B5 | Set favorite R true twice without awaiting | Both complete | One record for R, a favorite |
| B6 | Set favorite R true then false without awaiting | Both complete | One record for R, soft-deleted. Order preserved |
| B7 | Set unit `oz` then `parts` without awaiting | Both complete | One unit record, `parts` |
| B8 | Any write | Inspect the record | `ownerId` non-null and equal to the injected owner identity |

As in 002, the state layer applies a change to state immediately and keeps only the latest
write in flight, per recipe for favorites and overall for the unit; the store tests assert convergence (B5 to B7) and the feature
tests assert that the last action wins.

## When the store fails

| Failure | Behaviour |
|---|---|
| The store can't be opened | Report once on the "Recipe preferences store failed" channel (`specs/contracts/diagnostics.md`) and use an in-memory store for the rest of the session. Recipes show `oz` and no favorites until the person sets some; those don't survive the session |
| A read or observe fails | Report; state keeps what it last had (`oz` and no favorites if nothing was read) |
| A write fails | Report once; the choice stays on screen until the app closes or the person changes it, as below. It is not retried by itself |

### A choice whose write failed

| Case | When | Then |
|---|---|---|
| Kept | Something else is saved, or the store emits again | The choice still shows; everything else shows what the store holds |
| Set again | The same thing is set again and that write succeeds | The new choice shows and is saved |
| Relaunched | The app is closed and reopened | The last saved value shows |

These are tested where each platform keeps the choice: the state layer on iOS, the repository on
Android. They are not store-level rows, so `verify-expectations.py` does not count them.

No notice is shown to the person in this feature (spec A12). Catalog, pantry and matching are
unaffected in every case (FR-023).

## Coverage

Each row F1–F7, U1–U7, B1–B8 MUST be covered by a store-level test on each platform.
`scripts/verify-expectations.py` gains this table, as 002 extended it for `pantry.md`.
