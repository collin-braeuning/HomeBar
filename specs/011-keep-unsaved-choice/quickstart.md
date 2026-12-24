# Quickstart: Keep a Choice That Can't Be Saved (011)

A failing save can't be produced by hand in a normal build, so the tests carry this feature.

## Automated

1. `make ios-test` and `make ios-test-turkish` (Mac), `make android-test` (PC): all pass.
2. `make lint` and the `make verify-*` checks: all pass.

The tests that prove it are `CatalogUnitsTests` and `CatalogFavoritesTests` on iOS, and
`RecipePreferencesEmissionTest`, `RecipeDetailPresenterTest` and `CatalogPresenterTest` on Android.
They cover "A choice whose write failed" in [recipe-preferences.md](../008-recipe-options/contracts/recipe-preferences.md).

## By hand (optional)

With the network off, choose a unit and favorite a recipe, then close and reopen the app. Both are
still there (FR-007, SC-004).
