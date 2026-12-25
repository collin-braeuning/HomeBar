# Data Model: Recipe Options (008)

Three tiers, as Principle IV keeps them apart: the bundled catalog (changed shape), user data (two
new record types), and derived state (display text and the filtered list, never stored).

## Bundled catalog

### RecipeIngredientLine (changed)

| Field | Type | v2 | v3 | Notes |
|---|---|---|---|---|
| `ingredientId` | UUID | yes | yes | Unchanged |
| `measure` | String? | yes | **removed** | Replaced by `amount` + `unit` |
| `amount` | Int? (1–10000) | — | new | Absent means no measure |
| `unit` | `LineUnit`? | — | new | `ml` or `dash`; absent with an amount means a count |
| `preparation` | String? | yes | yes | Unchanged |
| `optional` | Bool | — | new | Decoded `false` when absent or `null` |

`LineUnit` is the catalog's unit vocabulary (`ml`, `dash`). It is not the display unit.

Wire rules and faults: [contracts/catalog-format-v3.md](./contracts/catalog-format-v3.md).

### MatchPolicy (changed)

`garnishesOptional` and its default constant are removed. What remains is the one function each
platform asks, `isOptional(line) = line.optional`, kept in `MatchPolicy` so the engine and the
detail label still ask one place (004's reason for giving it a home). The engine's `policy` input
is removed from its signature and from the fixture.

## User data (new store, schema version 1)

Both records carry Principle IV's four fields from the first write. Identifiers are lower-case
UUIDs (002 *Identifier comparison*); timestamps are UTC (`Date` on iOS, epoch milliseconds on
Android, as the pantry does).

### FavoriteRecord

| Field | Type | Notes |
|---|---|---|
| `id` | UUID | Primary key. Kept across unfavorite and re-favorite |
| `recipeId` | UUID | The catalog recipe. One record per owner and recipe |
| `ownerId` | UUID | Never null (contract B8) |
| `updatedAt` | timestamp | Advanced only by a write that changes something (F5, F6) |
| `deletedAt` | timestamp? | `null` = a favorite. Set = not a favorite; the row is kept |

Index: `(ownerId, recipeId)`.

Transitions (desired state `favorite: true/false`):

```
none          --true-->  new record, deletedAt null
deletedAt nil --false--> deletedAt = now, updatedAt = now
deletedAt set --true-->  deletedAt = nil, updatedAt = now     (same id)
same state    --any-->   no write
```

### UnitPreferenceRecord

One per owner: the unit is a setting of the person, not of a recipe (O9).

| Field | Type | Notes |
|---|---|---|
| `id` | UUID | Primary key |
| `ownerId` | UUID | Never null. One record per owner |
| `unit` | `DisplayUnit` stored as `"ml"`, `"oz"`, `"parts"` | An unknown stored value reads as absent (U6) |
| `updatedAt` | timestamp | Advanced only when `unit` changes |
| `deletedAt` | timestamp? | Always `null` in this feature; reserved for sync and a later reset |

Index: `(ownerId)`.

Transitions: none → new record; different unit → update `unit` and `updatedAt`, same id; same
unit → no write.

### DisplayUnit

`ml | oz | parts`. Stored as its lower-case name. Default `oz` when no record exists (O11).

## Derived state (never stored)

### Recipe list (iOS `CatalogFeature.State`, Android `CatalogPresenter` state)

| Field | Type | Source |
|---|---|---|
| `favorites` | Set of recipe ids | Observed from the preferences store |
| `unit` | `DisplayUnit` | Observed from the preferences store, else `oz`; every card renders in it |
| `favoritesOnly` | Bool | Screen state. `false` at launch, never saved (FR-016) |
| visible groups | 004's groups | 004's `MatchOutcome`, each group filtered to `favorites` when `favoritesOnly`; empty groups hidden |
| `showsEmptyFavorites` | Bool | `favoritesOnly` and no visible recipe |

### Recipe detail (iOS detail state within `CatalogFeature`, Android `RecipeDetailPresenter` state)

| Field | Type | Source |
|---|---|---|
| `unit` | `DisplayUnit` | The same observed setting as the list's |
| `isFavorite` | Bool | `favorites` contains the recipe |
| `showsUnitControl` | Bool | `hasVolume(lines)` (units.md) |
| line text / spoken text | per line | `units.md` from lines and `unit` |

### Events

| Event | State change | Effect |
|---|---|---|
| Favorite tapped (detail or row) | Flip `favorites` membership for the recipe at once | Set favorite (desired state); cancel any in-flight favorite write for that recipe; on failure keep the choice and report |
| Unit chosen | Set the unit at once, for every recipe | Set unit; cancel any in-flight unit write; on failure keep the choice and report |
| Favorites filter toggled | Flip `favoritesOnly`; clear selection if the selected recipe is no longer visible and the detail is beside the list | none |
| Preferences observed | Replace `favorites` and `unit`, except a choice not yet saved, which stays as shown; the same selection rule | none |
