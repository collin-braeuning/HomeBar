# Data Model: Recipe Quantity and a Recipe Screen That Fits a Tablet (014)

Nothing here is stored. No catalog field, no preference record, no schema version or migration
changes (constitution IV is untouched). Everything below is screen state or a pure value derived
from it.

## Quantity

| Field | Type | Rule |
|---|---|---|
| `quantity` | whole number | 1 to 4. 1 whenever a recipe is opened (FR-001). Not saved, not synced, not in the catalog |

- **iOS**: `CatalogFeature.State.quantity: Int = 1` (the detail has no reducer of its own; research
  R5). Debug-only seed: `CatalogFeature.State.pendingQuantity: Int?`, consumed with
  `pendingSelectionID` in `apply(_:)`.
- **Android**: `RecipeDetailScreen.State.Loaded.quantity: Int`, held by `RecipeDetailPresenter` in
  retained state. Debug-only seed: `RecipeDetailScreen.initialQuantity: Int = 1`.

### Transitions

| From | Event | To | Notes |
|---|---|---|---|
| any | a recipe is opened (iOS `.select(id)` with a different id, or from none; Android a new `RecipeDetailScreen`) | 1 | Also iOS `.deselect` and `apply(_:)` |
| n < 4 | increase | n + 1 | |
| 4 | increase | 4 | No-op; the button is disabled, this guards a stale tap |
| n > 1 | decrease | n − 1 | |
| 1 | decrease | 1 | No-op, as above |
| n | unit chosen, favorite tapped, pantry or preferences emission | n | Unchanged |
| n | rotation, fold, resize, background (no new recipe) | n | Unchanged: no event reaches the state layer |

## Derived values (computed, never stored)

| Value | From | Meaning |
|---|---|---|
| `hasVolume(lines)` | 008 | Show the unit control |
| `hasAmount(lines)` | new (008's `units.md`) | Show the quantity control |
| `canDecrease` / `canIncrease` | `quantity > 1` / `quantity < 4` | Button availability; on Android exposed on `State.Loaded`, on iOS read in the view from state |
| measure text and spoken text | `(line, unit, base, quantity)` | 008's `units.md` |
| line text | measure + name + preparation, with the count-noun rule | 008's `units.md` |
| detail layout | `(areaWidth, fold, hasSteps)` | `single` or `split(leading, gutter, trailing, atHinge)`; `detail-layout.md` |

## Detail layout value

| Case | Fields |
|---|---|
| `single` | none |
| `split` | `leading`, `gutter`, `trailing` (widths, summing to the content width); `atHinge`, whether the gutter is a hinge |

Swift: an `enum RecipeDetailLayout { case single; case split(leading: CGFloat, gutter: CGFloat,
trailing: CGFloat, atHinge: Bool) }` with `static func make(areaWidth:folds:hasSteps:)`. Kotlin: a `sealed
interface RecipeDetailLayout` with `data object Single` and `data class Split(...)`, made by an
`internal fun recipeDetailLayout(...)`. A closed set modelled as an enum / sealed interface, per
`docs/reference-slice.md`.
