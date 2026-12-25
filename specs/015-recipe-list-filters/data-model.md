# Data Model: Recipe List Filters (015)

Nothing here is saved. The only new data on disk is the catalog's `family` field, which is bundled
and read-only (constitution IV, tier 1). Everything else is screen state or derived from the
catalog on each change.

## Catalog: ingredient (changed)

| Field | Type | Rule |
|---|---|---|
| `id`, `name`, `category` | unchanged | 002 |
| `family` | optional string | The kind of spirit, as written, trimmed. `nil` when absent, `null`, blank or not a string (never a fault). Allowed on any category; only spirits' families are offered (FR-003) |

iOS: `Ingredient` (`ios/HomeBar/Sources/Ingredients/Ingredient.swift`) gains `let family: String?`.
Android: `Ingredient` (`android/app/src/main/kotlin/com/homebar/ingredients/Ingredient.kt`) gains
`val family: String? = null` (defaulted, so the many test builders keep compiling).

## Family key (derived)

`familyKey(ingredient) = normalize(ingredient.family ?? ingredient.name)`, using
`normalizeIngredientName` (002). Two ingredients are in the same family exactly when their keys are
equal. A spirit with no family has its own name as its key, so it is a family of one.

## Spirit choice (derived)

| Field | Meaning |
|---|---|
| `key` | The family key; what the criteria store |
| `name` | The family as written on the first ingredient, in catalog order, with that key (its own name if it has no family) |

Built from the loaded catalog: for each `spirit` ingredient named by at least one line of a loaded
recipe, its family key; one choice per distinct key; ordered by `key` ascending (code-point order of
the normalised form, as 002 orders names).

## Ingredient choice section (derived)

| Field | Meaning |
|---|---|
| `category` | One of 002's eight, in `IngredientCategory` declaration order |
| `ingredients` | Every ingredient of that category named by at least one line of a loaded recipe, ordered by normalised name |

Sections with no ingredients are left out. The picker's search narrows each section's
`ingredients` to those whose normalised name contains the normalised picker query, then drops
sections left empty.

## Recipe filter index (derived, once per loaded catalog)

Per loaded recipe: `ingredientIds: Set<ID>` (every line, optional or not), `familyKeys: Set<String>`
(the family keys of the lines' `spirit` ingredients), `searchTexts: [String]` (its normalised name,
then each line ingredient's normalised name). Rebuilt only when the catalog outcome is applied.

## Recipe filter criteria (screen state)

| Field | Type | Initial | Notes |
|---|---|---|---|
| `query` | string | `""` | As typed. Normalised only when compared |
| `families` | set of family keys | empty | Empty means no restriction |
| `ingredients` | set of ingredient ids | empty | Empty means no restriction |

Beside it, unchanged from 008: `favoritesOnly: Bool`, `favorites: Set<RecipeID>`.

`isActive = favoritesOnly || !normalize(query).isEmpty || !families.isEmpty || !ingredients.isEmpty`.

## Ingredient picker state (screen state)

`nil` when closed; otherwise `{ query: String }`, `""` on opening.

## The predicate

```text
passes(recipe) =
     (normalize(query) is empty  or  any of recipe.searchTexts contains normalize(query))
  && (not favoritesOnly          or  recipe.id ∈ favorites)
  && (families is empty          or  recipe.familyKeys ∩ families ≠ ∅)
  && (ingredients is empty       or  ingredients ⊆ recipe.ingredientIds)
```

Listed recipes: `match` groups (004 order) each narrowed by `passes`, empty groups dropped; or,
before the pantry is read, loaded recipes in catalog order narrowed by `passes`.

## Derived for display

| Value | Rule |
|---|---|
| `listedCount` | Number of distinct recipes listed |
| `totalCount` | Number of loaded recipes |
| `emptiness` | `nil` if `listedCount > 0` or the catalog isn't loaded; else `.noFavorites` if `favoritesOnly` and no loaded recipe is in `favorites`; else `.noMatches` |
| `isFiltering` | `isActive` and the catalog is loaded |
| narrowing line | Shown iff `isFiltering`, including when `listedCount` is 0 |

`emptiness == .noFavorites` is exactly 008's `showsEmptyFavorites` today; 008's property is
redefined in terms of it so its tests keep passing.

## Transitions

| Event (iOS action / Android event) | Effect on state |
|---|---|
| `searchChanged(text)` / `SearchChanged` | `query = text` |
| `familyToggled(key)` / `FamilyToggled` | Toggle `key` in `families`; ignored if `key` is not a current spirit choice |
| `ingredientToggled(id)` / `IngredientToggled` | Toggle `id` in `ingredients`; ignored if `id` is not a current ingredient choice |
| `ingredientPickerOpened` / `IngredientPickerOpened` | `ingredientPicker = { query: "" }`; ignored unless the catalog is loaded |
| `ingredientPickerQueryChanged(text)` / `IngredientPickerQueryChanged` | `ingredientPicker.query = text`; ignored while closed |
| `ingredientPickerClosed` / `IngredientPickerClosed` | `ingredientPicker = nil`; `ingredients` unchanged |
| `filtersCleared` / `FiltersCleared` | `query = ""`, `families = []`, `ingredients = []`, `favoritesOnly = false`; picker untouched |
| `favoritesFilterToggled` (008) | Unchanged |
| catalog applied (`apply(_:)` / new `Loaded`) | Rebuild the index; criteria kept (the catalog loads once per process, 006) |

No transition writes to a store or runs an effect. Selection: no transition here clears
`selectedRecipeID` / `selectedId` while the detail is a screen of its own (FR-016); the beside-the-list
half is added by T045 if #7 is on `main` first, otherwise by #7 (research R6).
