# Data Model: A New Look for Every Screen (021)

No stored data changes, so no migration.

## Catalog format, version 6 (phase 3)

A recipe gains one optional key.

| Field | Type | Rule |
|---|---|---|
| `look` | object or absent | Absent means the default look |
| `look.glass` | string | Required. One of the 11 in [look.md](./contracts/look.md#glasses) |
| `look.garnish` | string or absent | One of the 13 in [look.md](./contracts/look.md#garnishes) |
| `look.color` | string | Required. `#` and six hex digits, upper or lower case |

**Faults**, each skipping the recipe and recorded by its path (CAT-012, CAT-018, CAT-022):

| Fault | `field` |
|---|---|
| `look` is null or isn't an object | `look` |
| `glass` missing, null, not a string or not in the list | `look.glass` |
| `garnish` null, not a string or not in the list | `look.garnish` |
| `color` missing, null, not a string or not a hex value | `look.color` |

A structural fault in `look` suppresses only the checks inside it (CAT-020). An unknown key inside `look` is
ignored (CAT-004). Both decoders accept version 6 only, and `v5-document.json` joins the refused fixtures. If
015 lands first, this takes the next number.

## In each app

| Type | Holds | Notes |
|---|---|---|
| `Look` | Glass, garnish or none, color | Decoded with the recipe. Enums, not strings |
| `Shades` | The eight shades for one appearance | Worked out from the color, never stored |
| Column plan | Columns and widths each side of a fold | Pure function of width, fold and text size |

## State

No reducer or presenter gains a transition, action or event. The look is part of the decoded recipe, and
colors, columns and placeholders are drawn from state that exists today.

One view input changes: while ingredients load, Android's search field and chips are drawn but
disabled (FR-018). iOS keeps text typed then, as it does today.

## Scenario file, version 5 (phase 1)

| Key | Type | Default |
|---|---|---|
| `appearance` | `light` or `dark` | `light` |
