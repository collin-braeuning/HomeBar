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
- A drink's colors are in [looks.json](../contracts/looks.json), and the rest in
  [tokens-ios.json](../contracts/tokens-ios.json) and [tokens-android.json](../contracts/tokens-android.json).
  The few that are in none of them belong to the platform's own bars and buttons.

## Comparing them with the spec

Check each screen against the spec, the design contract and the token files, then list every difference
before building. Where they disagree the spec wins, but say so in the pull request instead of settling it
quietly. Ask when it changes what a person sees.

Not drawn, so only the spec covers them: accessibility text sizes, ingredients on a foldable, loading on a
foldable or a tablet, and the pantry notice of REC-013.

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

| In [`sheets/`](./sheets) | Shows |
|---|---|
| `drinks` | All 90 drinks with their color, glass and garnish |
| `rules` | Colors, type, corners and spacing |
