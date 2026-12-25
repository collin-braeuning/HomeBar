# Data Model: IBA Catalog (010)

Only the bundled catalog changes, from format 4 to format 5. No user data, no store, no migration.

## Bundled catalog

### RecipeIngredientLine (changed again; 008's line, as format 4 has it)

| Field | Type | Rule |
|---|---|---|
| `amount` | quarters, Int? | Decoded from a JSON number that is a multiple of 0.25 (0.5 on ml); held as `amount × 4` |
| `amountMax` | Int? | New. Whole number greater than `amount`; not on ml lines |
| `unit` | LineUnit? | Now `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top` |
| `ingredientId`, `preparation`, `optional` | | Unchanged |

iOS `enum LineUnit: String` and Android `enum class LineUnit` gain eight cases. A pure check per
platform (`LineUnit.requiresAmount`, `forbidsAmount`, `allowsRange`, `converts`) holds the table
in the contract so the decoder and formatter ask one place.

### Catalog content

- 90 recipes, 114 ingredients (research R3, R5).
- Every recipe: `source = { name: "IBA Official Cocktails", edition: "2023", collection: <IBA category>, url: "https://iba-world.com/cocktails/all-cocktails/" }`.

## Authoring data (repository only, not shipped)

`specs/010-iba-catalog/data/`:

| File | Shape | Used by |
|---|---|---|
| `ingredient-map.json` | `lines[]`: `{ iba, ingredient \| null, category, preparation, note }`; `ingredients[]`: `{ name, category, id, existing }` | conversion script |
| `garnish-lines.json` | `{ <IBA drink>: [{ ingredient, preparation, optional }] }` | conversion script |
| `recipes.json` | `[{ iba, name, collection, id, replaces }]` | conversion script |

Descriptors and steps are hand-written into a fourth file during implementation,
`data/recipe-text.json` (`{ <IBA drink>: { descriptor, steps[] } }`), so the conversion stays a
pure function of committed inputs.

## Derived state

Unchanged. Formatter output for new shapes is in the contract.
