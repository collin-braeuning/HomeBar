# The final design, as HTML

The screens Collin reviewed and settled on 2026-12-27 and 2026-12-28 ("Layout 4: Tinted header"). They
are the reference to build against and to check [spec.md](../spec.md) and
[contracts/design.md](../contracts/design.md) with.

## Reading them

- One file is one screen. `ios-` and `android-` files are separate designs. `-dark` is the dark version of
  the same screen, with the same text and positions.
- Every element has its position, size, color and type inline. `px` means points on iOS and dp on Android.
  Most controls have an `id` and an `aria-label`.
- Drawings are inline SVG. Files need nothing else, except that Android ones load Roboto from Google Fonts.
- They are pictures of screens, not code to copy. Bars, sheets and controls come from each platform.
- [`starting-values/`](./starting-values) has the values to build from: each drink's glass, garnish and color,
  the drawings' fixed colors, and each platform's colors, type, spacing and corners. They can change.
- Where a value and a screen differ, the value is newer.
- The three drink sheets and the pantry notice use the rule in [shades.md](../contracts/shades.md). The other
  screens were drawn before it, so their drink colors differ from it a little. The rule wins.
- What was asked for, and where it is, is in [asks.md](./asks.md). Only the look picker is left, for 017.

## Comparing them with the spec

Check each screen against the spec, the contracts and the starting values, then list every difference
before building. Where they disagree the spec wins, but say so in the pull request instead of settling it
quietly. Ask when it changes what a person sees.

The largest text sizes are drawn on phones only. Foldables and tablets follow the same rules.

## Screens

Sample data is the bundled catalog and the `home-shelf` pantry unless a row says otherwise. "Scenario" is
the closest one in [scenarios.json](../../contracts/screenshots/scenarios.json).

| In [`screens/`](./screens) | Shows | Scenario |
|---|---|---|
| `recipe-list` | The list, with the Negroni a favorite | `recipe-list-matched` |
| `recipe-detail` | The Dry Martini, one ingredient missing | `recipe-detail-matched` |
| `ingredients` | Ingredients, some owned | `ingredient-list-marked` |
| `foldable` | The list beside the Old Fashioned | None |
| `tablet` | The list beside the Dry Martini | `recipe-detail-matched`, expanded |

| In [`states/`](./states) | Shows | Scenario |
|---|---|---|
| `recipes-loading` | The recipe list loading | `recipe-list-loading` |
| `recipes-empty` | An empty catalog | `recipe-list-empty` |
| `recipes-error` | A catalog that can't be read | `recipe-list-failed` |
| `first-launch` | Nothing owned yet | `recipe-list` |
| `favorites` | The favorites filter on | `recipe-list-favorites` |
| `favorites-empty` | The favorites filter on, no favorites | `recipe-list-favorites-empty` |
| `out-of-date` | The notice of REC-014 | None |
| `pantry-notice` | The notice of REC-013, over a list with no groups | None |
| `recipe-ready` | The Negroni, ready to make, for two | None |
| `ingredients-loading` | Ingredients loading | `ingredient-list-loading` |
| `ingredients-empty` | An empty catalog | `ingredient-list-empty` |
| `ingredients-error` | A catalog that can't be read | `ingredient-list-failed` |
| `search` | A search for `rum` | `ingredient-list-search` |
| `category` | Liqueurs only | `ingredient-list-category` |
| `owned-only` | The owned filter on | `ingredient-list-owned-only` |
| `no-matches` | A search that finds nothing | `ingredient-list-search-empty` |
| `bar-empty` | The owned filter on, nothing owned | `ingredient-list-bar-empty` |
| `tablet-ingredients` | Ingredients on a tablet | `ingredient-list-marked`, expanded |
| `tablet-choose` | A tablet with no recipe open | `recipe-list-matched`, expanded |
| `recipes-largest-text` | The list at the largest text size | None |
| `recipe-largest-text` | The Dry Martini at the largest text size | None |
| `ingredients-largest-text` | Ingredients at the largest text size | None |
| `foldable-ingredients` | Ingredients on a foldable, open flat | None |
| `foldable-ingredients-folded` | The same, partly folded | None |
| `foldable-recipes-loading` | The list loading on a foldable | None |
| `foldable-ingredients-loading` | Ingredients loading on a foldable | None |
| `tablet-recipes-loading` | The list loading on a tablet | `recipe-list-loading`, expanded |
| `tablet-ingredients-loading` | Ingredients loading on a tablet | `ingredient-list-loading`, expanded |

| In [`sheets/`](./sheets) | Shows |
|---|---|
| `drinks` | All 90 drinks with their color, glass and garnish |
| `garnishes` | All 11 glasses with no garnish and with each of the 13. Each cell's `id` is `glass-garnish` |
| `amounts` | The unit and quantity controls side by side and stacked, and the match status on one line and wrapped |
| `rules` | Colors, type, corners and spacing |

## Notes on the newer screens

- **Quantity**: it moves to its own line when it and the unit control, 8 apart, don't fit. At the default text
  size that is below 278 on iOS and 336 on Android.
- **Largest text**: iOS is at accessibility size 5 and Android at a font scale of 2. The pages are as tall as
  their text, so nothing is hidden below the edge. Text in the platform's own bars keeps the size the platform
  gives it.
- **Match status**: when its text wraps, it stops being a pill over the header's edge and becomes a box inside
  the header, with a card's corners.
- **Long words**: at the largest iOS size a word such as `Worcestershire` is wider than a tile. It breaks onto
  the next line and is never cut off. No screen shows one.
- **Partly folded**: the gap between the two sides is the fold's own width, 20 in the drawings. On Android the
  search sits on one side of it and the filters on the other. On iOS the title and buttons sit on one side and
  the search on the other.
- **Loading on a wide screen**: the recipe placeholders keep to the list's column, and the rest of the window is
  empty (REC-068). Ingredient placeholders use the same columns as the loaded tiles.
- **Unavailable on Android**: search and filters are drawn with their text at 38% strength, as Material does.
