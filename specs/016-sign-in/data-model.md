# Data Model: Sign-in and Account Identity (016)

No new store, no new table, no new column, no schema version bump. What changes is **which owner**
records are read and written under, and one operation every user-owned store gains.

## Unchanged records (owner reference already present)

| Record | Defined in | Owner field | Key for the move |
|---|---|---|---|
| Pantry record | 002 `data-model.md` | `ownerId` | `ingredientId` |
| Favorite record | 008 `data-model.md` | `ownerId` | `recipeId` |
| Unit preference record | 008 `data-model.md` | `ownerId` | one per owner |
| Custom cocktail (future, #64 / spec 017) | 017 | `ownerId` | record `id` |

`ownerId` keeps its type (UUID; a lower-case string on Android). A Supabase user id is a UUID, so
an account id fits without conversion (FR-022). The bundled catalog's `Recipe.ownerId` stays null
and is never touched (Principle IV: the catalog is not user data).

## Local owner (002, unchanged)

Generated once on first launch; `UserDefaults` key `com.homebar.ownerID` (iOS),
`SharedPreferences` key `com.homebar.ownerId` (Android). Never regenerated, never replaced by an
account id. Signed out, it is the active owner.

## Account session (new, not a record)

| Field | Type | Rule |
|---|---|---|
| `userId` | UUID | The Supabase user id. |
| `provider` | `apple` \| `google` | The identity used for this session. |
| `email` | string or null | As the provider gave it; may be an Apple relay address. Shown, never logged (FR-028). |
| access / refresh tokens | opaque | Kept by the sign-in library in its own secure store (Keychain on iOS; supabase-kt's settings store on Android). Never in SwiftData or Room, never in a log, never in state. |

Not stored by the app. `AccountState` (contracts/account.md) is derived from it.

## Active owner (new, derived)

```text
activeOwner = switch on && account is signedIn(userId, ...) ? userId : localOwner
```

Read on every store call (research R2). Never persisted.

## New store operations (each user-owned store)

| Operation | Rule |
|---|---|
| `adopt(from: L, to: A)` | `contracts/record-merge.md`, one transaction. Returns how many records moved and merged, for the log (counts only). |
| `deleteAll(owner: A)` | Deletes outright every record owned by A (FR-017, FR-019). |
| `hasRecords(owner: L)` | Cheap existence check used at signed-in launch (FR-012). |

iOS: methods on `PantryStore` (`ios/HomeBar/Sources/Pantry/PantryStore.swift`) and
`RecipePreferencesStore` (`ios/HomeBar/Sources/Preferences/RecipePreferencesStore.swift`), surfaced
through a new `UserDataClient` that the account flow calls, so the account reducer never touches
two store clients directly.

Android: DAO queries and repository methods in `pantry/PantryDao.kt`, `pantry/PantryRepository.kt`,
`preferences/RecipePreferencesDatabase.kt`, `preferences/RecipePreferencesRepository.kt`, gathered
by a new `UserDataMover` in `com.homebar.account`.

## State transitions of a record under this feature

```text
owned by L ──sign in (no A record)──▶ owned by A (same id, same updatedAt)
owned by L ──sign in (A record exists)──▶ merged into A's record (newer wins), L record removed
owned by A ──sign out──▶ owned by A, hidden (no change)
owned by A ──account deleted──▶ removed from the device
```

## Migrations

None. Principle IV's "every schema change ships with a versioned, tested migration" is not
triggered: no store's schema changes. 002's and 008's schema round-trip tests stay as they are
and still pass unchanged, which is itself the check (task T013).
