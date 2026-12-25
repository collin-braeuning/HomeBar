# Contract change: Screenshot Scenarios, `recipeFilters`

**Status**: Proposed | **Amends**:
[005 contracts/scenarios.md](../../005-state-driven-screenshots/contracts/scenarios.md) (version 3) |
**Spec**: [../spec.md](../spec.md) FR-021 | **Research**: [R9](../research.md#r9--screenshots-and-scenarios-merge-gate-6)

Named "v4" for the version it would be on `main` today. If another feature adds a scenario key
first (#82's quantity, #7), this takes the next number; the rules below don't change.

## New key

| Key | Required | Type | Default | Rule |
|---|---|---|---|---|
| `recipeFilters` | no | object | none | The recipe list's filters at start (015). Only valid with `destination: recipes`. Delivered as part of the starting state, like `favoritesOnly` |

### `recipeFilters`

| Key | Type | Default | Meaning |
|---|---|---|---|
| `query` | string | `""` | The recipe search text, as typed |
| `spirits` | array of strings | `[]` | Chosen families, each by its **shown name** (e.g. `"Whiskey"`). The reader normalises each to its key. No duplicates after normalisation |
| `ingredients` | array of ingredient uuids | `[]` | Chosen ingredients. No duplicates |
| `pickerOpen` | boolean | `false` | The ingredient choices are open (with an empty choices query) |

An object with every key at its default is a contract error (it seeds nothing). Unknown keys inside
it are an error, as elsewhere in the file.

For a `bundled` catalog the contract check (`scripts/verify-screenshot-scenarios.py`) MUST fail
when a `spirits` name is not a spirit choice of the bundled catalog (`contracts/recipe-filtering.md`,
Families) or an `ingredients` id is not used by a bundled recipe. A combination that lists nothing
is valid (it is `recipe-list-filters-empty`).

## Applying it

Step 4 of 005's "Applying a scenario" also sets the recipe list's criteria and picker state from
`recipeFilters` (iOS: `state.catalog.recipeFilter` and `state.catalog.ingredientPicker` in
`ScenarioLoader.swift`; Android: a `startRecipeFilter` and `startPickerOpen` seed through
`HomeBarGraph` to `CatalogPresenter`, as `initialFavoritesOnly` is passed today). A family or
ingredient the loaded catalog cannot satisfy MUST fail the render with the scenario id.

## New scenarios

```jsonc
{ "id": "recipe-list-spirit", "screen": "recipe-list", "variant": "spirit", "destination": "recipes",
  "pantry": "home-shelf", "recipeFilters": { "spirits": ["Whiskey"] } },
{ "id": "recipe-list-ingredients", "screen": "recipe-list", "variant": "ingredients", "destination": "recipes",
  "pantry": "home-shelf",
  "recipeFilters": { "ingredients": ["b7835c30-799d-45a6-b569-f11b31578a7f", "a0da79f5-65ca-4411-8921-c5945855f7e6"] },
  "sizes": ["compact"] },
{ "id": "recipe-list-search", "screen": "recipe-list", "variant": "search", "destination": "recipes",
  "pantry": "home-shelf", "recipeFilters": { "query": "rye" }, "sizes": ["compact"] },
{ "id": "recipe-list-filters-empty", "screen": "recipe-list", "variant": "filters-empty", "destination": "recipes",
  "pantry": "home-shelf",
  "recipeFilters": { "spirits": ["Brandy"], "ingredients": ["dc4519c0-404a-41fb-a07b-0fc1f32c5550"] },
  "sizes": ["compact"] },
{ "id": "recipe-list-ingredient-picker", "screen": "recipe-list", "variant": "ingredient-picker", "destination": "recipes",
  "pantry": "home-shelf",
  "recipeFilters": { "ingredients": ["b7835c30-799d-45a6-b569-f11b31578a7f"], "pickerOpen": true } }
```

The ids are Lime juice, Simple syrup and Mint in today's bundled catalog. If #50's catalog is on
`main` first, they keep their ids (010 A17), and `Whiskey` and `Brandy` are still families there.

## Versioning

The file, 005's contract, both readers (`ios/HomeBar/Sources/App/Scenario/Scenario.swift`,
`android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt`) and the contract check move to the
new version together; version 3 files are then refused, and the reader tests say so (as 008 T050
did for version 3).
