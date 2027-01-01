# Data Model: Recipe List Filters

Nothing here is saved on the device.

## In the catalog

| Entity | Fields | Rules |
|---|---|---|
| Liquor | `name`, `color` | [contracts/catalog-liquors.md](./contracts/catalog-liquors.md) |
| Ingredient | gains `liquor`, a liquor or none | The same |

## In the list's state

| Value | Holds | Starts as |
|---|---|---|
| `filter` | `favoritesOnly`; `liquors`, a set of names; `ingredients`, a set of ids | Nothing on |
| `search` | The text as typed | Empty |
| `sheet` | Absent when closed. Open: `choices`, a filter, and `query`, the ingredient search | Absent |

Worked out from those, never stored: the listed drinks, the "Show" number, how many filters are on, and which empty
message shows.

**How many are on**: each chosen liquor and ingredient, plus one for Favorites. The search isn't counted.

## What changes it

| Event | Effect |
|---|---|
| Open the sheet | `sheet` = the filter that is on, and an empty `query`. Only when the list is loaded |
| Toggle Favorites, a liquor or an ingredient | Changes `sheet.choices` only |
| Type in the sheet's search | Changes `sheet.query` only |
| Clear all | `sheet.choices` = nothing on. `query` stays |
| Show | `filter` = `sheet.choices`, and the sheet closes |
| Cancel, or dismissing the sheet | The sheet closes |
| Type in the list's search | Changes `search` |
| Clear filters | `filter` = nothing on, and `search` is empty |

- Every sheet event is ignored while the sheet is closed.
- Show, the list's search and Clear filters can take the open recipe off the list. REC-026 then decides whether it closes,
  as it does today for Favorites.
- Removing a heart with Favorites on takes that drink off the list. REC-026 decides for the open one here too.
- A favorite that changes while the sheet is open changes the "Show" number.
- `filter`, `search` and `sheet` outlive a rotation, a fold and a visit to Ingredients, and not the process.
