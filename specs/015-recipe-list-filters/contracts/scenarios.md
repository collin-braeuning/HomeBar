# Contract: Screenshot Scenarios

Scenario file version 6, or the next free one. It moves into
[screenshots-and-ci](../../areas/screenshots-and-ci.md).

| Key | Rule |
|---|---|
| `recipeFilter` | Object with `favoritesOnly` (boolean), `liquors` (names), `ingredients` (ids) and `search` (text), each optional. Only with `destination: recipes` |
| `filterSheet` | Object, `{}` or with `query`. The sheet is open with the filters that are on. Only with `destination: recipes` and no `openRecipe` |
| `favoritesOnly`, at the top level | Removed. The two favorites scenarios use `recipeFilter` |

Version 6 has all of these keys from pull request 3 on (SCI-014), and nothing uses `search` until pull request 4.

Every name and id must be in the shipped catalog.

| New scenario | Sizes | Inputs |
|---|---|---|
| `recipe-list-filtered` | both | `home-shelf`; Whiskey, Gin, Lemon juice |
| `recipe-list-filter-sheet` | both | The same, sheet open |
| `recipe-list-filter-sheet-dark` | compact | The same, dark |
| `recipe-list-filter-sheet-search` | compact | The same, `query` is `rum` |
| `recipe-list-search` | compact | `home-shelf`; `search` is `sour` |
| `recipe-list-no-matches` | compact | `home-shelf`; `search` is `zzz` |

That makes 32 scenarios and 50 images per platform. Every `recipe-list` image is taken again, because the top changes.
