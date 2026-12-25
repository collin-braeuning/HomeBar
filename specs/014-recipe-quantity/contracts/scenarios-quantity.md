# Contract amendment: Screenshot Scenarios — `quantity` (014)

**Status**: Applied (T035) | **Amends**: [005's scenarios.md](../../005-state-driven-screenshots/contracts/scenarios.md)
(`schemaVersion` 3 → 4; decisions A21) |
**Spec**: [../spec.md](../spec.md) (FR-018)

Applied by task T035 to 005's `scenarios.md`, `specs/contracts/screenshots/scenarios.json`,
`scripts/verify-screenshot-scenarios.py` and both platforms' scenario readers, in one change.

## New key

| Key | Required | Type | Default | Rule |
|---|---|---|---|---|
| `quantity` | no | integer | `1` | Version 4 (014). The recipe detail's quantity when it opens, 1 to 4. Only valid with `openRecipe`. |

Adding a key is a `schemaVersion` bump under 005's own rule ("Adding a key ... is a schemaVersion
bump"), as 008's `favorites`, `unit` and `favoritesOnly` were (008 A32). Version 3 files are then
refused.

## Applying it (step 4 of "Applying a scenario")

`quantity` is an input field the state layer exposes for an initial selection, beside
`openRecipe`; the multiplied lines are derived by the state layer, never supplied.

- iOS: `CatalogFeature.State.pendingQuantity`, consumed with `pendingSelectionID` in `apply(_:)`
  (set only by the DEBUG scenario loader; `nil` for a real user).
- Android: `RecipeDetailScreen.initialQuantity` (default 1), set only on the screen
  `CatalogPresenter` pushes for the seeded `initialRecipeId`, passed through `HomeBarGraph`'s
  launch-time seed (debug only, like `initialFavoritesOnly`).

Either way it seeds only the detail opened by the scenario: going back and opening a recipe starts
at 1, as for a person (spec FR-001).

## New scenario

```json
{ "id": "recipe-detail-quantity", "screen": "recipe-detail", "variant": "quantity",
  "destination": "recipes", "pantry": "home-shelf",
  "openRecipe": "6aa052e5-d35d-5d5e-8e77-8abaa15963e9", "quantity": 2 }
```

The Old Fashioned at quantity 2, in the default oz: `3 oz Bourbon`, `2 Sugar cubes`,
`4 dashes Angostura bitters`, `Orange slice (Optional)`. One image shows a volume, a plural count,
dashes and an unchanged unmeasured line. Every shipped recipe has steps, so FR-014's
ingredients-only column is shown by tests, not by an image. Both sizes (default `sizes`).

The existing `recipe-detail-matched` (Dry Martini, three steps), `recipe-detail-ml` and
`recipe-detail-parts` (Daiquiri, three steps) expanded images then show the two columns; the
`recipe-detail` (Old Fashioned) images show the controls row and, expanded, the columns. All are re-rendered.
