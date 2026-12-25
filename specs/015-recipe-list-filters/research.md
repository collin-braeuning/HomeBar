# Research: Recipe List Filters (015)

Each section ends with the decision it supports in [decisions.md](./decisions.md).

## R1 — What exists to build on

- **Favorites filter (008).** iOS keeps `favoritesOnly` in `CatalogFeature.State`
  (`ios/HomeBar/Sources/Catalog/CatalogFeature.swift`); `CatalogFeature+Filter.swift` derives
  `visibleGroups(of:)`, `listedRecipes` and `showsEmptyFavorites` through one private
  `isListed(_:)`. Android keeps `favoritesOnly` in `rememberRetained` in
  `android/app/src/main/kotlin/com/homebar/catalog/CatalogPresenter.kt`, narrows `recipes` and
  `match` (`MatchOutcome.only`) before building `CatalogScreen.State.Loaded`, and
  `CatalogScreen.State.Loaded.showsEmptyFavorites` is derived. Both compute the match over the whole
  catalog first, so "filters don't change groups or suggestions" is already how the code is
  shaped. This feature widens `isListed` (iOS) and the narrowing in the presenter (Android) from
  one criterion to four.
- **Ingredient list filters (002).** `ios/HomeBar/Sources/Ingredients/IngredientFilter.swift`
  (`FilterCriteria`, `IngredientFilter.apply`) and
  `android/app/src/main/kotlin/com/homebar/ingredients/IngredientFilter.kt` implement
  `002 contracts/filtering.md`: normalise (trim, NFD, strip U+0300–U+036F, expand ß, root-locale
  lowercase), substring containment, empty set means no restriction, conjunction, order kept.
  `normalizeIngredientName` is the one implementation per platform
  (`Ingredients/IngredientName.swift`, `ingredients/Ingredient.kt`). Recipe search and family
  comparison call it unchanged: a second normaliser would be the drift `filtering.md` was
  written to prevent.
- **Controls (002).** iOS: `.searchable` on the `NavigationStack`, a toolbar `Menu` of category
  toggles, an owned-only toggle, a pinned "Showing n of m" banner with Clear filters
  (`IngredientsView.swift`). Android: an `OutlinedTextField`, a horizontally scrolling row of
  `FilterChip`s, the count with a live region and a `TextButton` to clear, all in a header capped
  at 40% of the height (`IngredientsUi.kt`, FR-026 there). This feature copies that layout onto the
  recipe list rather than inventing a second one.
- **001 out of scope.** "No search, filter, or sort. With roughly 24 entries, scrolling is
  sufficient." 010 A18 deferred search for the 90-drink catalog to "its own item if the list feels
  long". This feature is that item.

## R2 — "Types of liquor": where the kind of spirit comes from

The catalog's ingredient categories are a closed set of eight (`spirit`, `liqueur`, `mixer`, `juice`,
`syrup`, `bitters`, `garnish`, `other`). "Spirit" is one of them and covers 19 ingredients today,
27 after #50 (010 `data/ingredient-map.json`).

Options considered:

| Option | What a person sees | Data-driven? | Cost |
|---|---|---|---|
| **A. `family` on each spirit ingredient (chosen)** | 7 choices today (Absinthe, Brandy, Gin, Rum, Tequila and mezcal, Vodka, Whiskey) | Yes: the choices are whatever families the recipes' spirits carry | A catalog format bump (R3) and 19 values to write |
| B. One choice per spirit ingredient | 15 choices today (only spirits a recipe uses), 27 after #50; four rums, five whiskies | Yes | None to the format; overlaps the ingredient filter, which can already pick one spirit |
| C. A family table in each app's code | As A | No: #50's new spirits need code on two platforms; the brief rules it out | Two tables to keep equal |
| D. Guess the family from the name ("… rum") | As A, wrong for Bourbon, Cognac, Pisco, Mezcal | No | Fragile; fails silently |

A wins because B duplicates the ingredient filter (US2 can already choose Aged rum alone) and C and
D are not data-driven. A missing family falls back to B's behaviour for that one spirit (the
ingredient is its own family), so a catalog edit can never hide a spirit from the filter.

### The mapping (proposed; ★ A3)

Today's 19 spirits (`ios/HomeBar/Resources/catalog.json`):

| Family | Spirits | Recipes today |
|---|---|---|
| Absinthe | Absinthe | Sazerac (rinse) |
| Brandy | Cognac, Pisco | Sidecar |
| Cachaça | Cachaça | none (not offered) |
| Gin | Gin | Negroni, Martini, Gin and Tonic, Tom Collins, Gimlet, Last Word, French 75 |
| Rum | White rum, Aged rum, Dark rum, Overproof rum | Daiquiri, Mojito, Dark and Stormy, Mai Tai |
| Tequila and mezcal | Tequila blanco, Tequila reposado, Mezcal | Margarita |
| Vodka | Vodka, Vodka citron | Moscow Mule, Cosmopolitan, Espresso Martini |
| Whiskey | Bourbon, Rye whiskey, Irish whiskey, Blended Scotch, Islay Scotch | Old Fashioned, Manhattan, Whiskey Sour, Sazerac, Boulevardier, Paper Plane, Penicillin |

#50's eight new spirits, for its converter (010's `data/ingredient-map.json` has no family yet):
Calvados and Grappa → Brandy; Cuban aguardiente, Demerara rum, Jamaican rum and Rhum agricole →
Rum; Old Tom gin → Gin; Vanilla vodka → Vodka.

Judgement calls in the table: Pisco is a grape brandy, so Brandy; Cachaça stays separate (Brazil
defines it apart from rum and bartenders treat it so); Cuban aguardiente is the rum base it is
sold as; tequila and mezcal share one family because both are agave spirits and a person asking
for "tequila drinks" usually means both; "Whiskey" is spelled the American way, the audience
being primarily American (008 O11), and covers Scotch.

## R3 — The format change and the constitution

The constitution's Contract changes clause: "A change to anything under `specs/contracts/` MUST bump
the contract's `schemaVersion`". The catalog's format is defined by feature contracts and fixtures
under `specs/contracts/fixtures/`; 008 (v3) and 009 (v4, PR #87) both bumped for a new field. Every
reader already ignores unknown keys (v4's contract says so), so an old binary would read a newer
catalog, but no device ever holds a newer catalog than its binary, and the rule is about the
contract's honesty, not about compatibility. Bump.

Which number: `main` is at 3. #84 (PR #87) takes 4. #50 (PR #55) may take 5 (half millilitres, new
measures). This feature therefore names no number: `contracts/catalog-family.md` defines "the
next version after the one on `main` when this part is built", and task T005 fills it in. If #50
has not been built when this part starts, the cheapest order is to land `family` first (one
field, 19 values) and let #50's converter carry it; the reverse order means writing 27 values
after #50. Either works.

A build-time check keeps the shipped data honest: `scripts/verify-references.py` already walks the
shipped catalog; it gains "every `spirit` ingredient has a non-blank `family`". The fallback in
FR-003 exists for robustness, not as a way to ship unclassified spirits.

`specs/contracts/recipes.schema.json` (#86) still describes format 1 and is not touched (008 A30).

## R4 — Matching rules

- **Any line counts, optional or not** (★ A11). A recipe "uses" Mint if any line names Mint. The
  alternative, required lines only, would make "drinks with mint" miss the Mai Tai, which is
  served with mint, and the person asking is usually looking for a use for the mint they have.
  The spirit filter shares the rule so there is one definition of "uses".
- **Spirit: any of; ingredients: all of; across kinds: all of** (★ A4). The usual rule is OR inside a
  kind. It suits families (a drink rarely has two base spirits, so AND would almost always be
  empty) but not ingredients: someone who chooses Lime juice and Mint wants the drinks that use
  both, and OR would return every lime drink plus every mint drink, a longer list than either
  alone. The copy doesn't need to explain this: the count shows the effect at once.
- **Search: substring, as 002** (★ A5). `gin` also finds Ginger beer drinks. Word-prefix matching
  doesn't fix that (`Ginger` starts with `gin`); only whole-word matching would, and it would
  break `negr` → Negroni. The spirit filter is the precise tool, and 002's rule is already shipped
  and fixture-tested on both platforms. Search covers recipe names and ingredient names, not
  descriptors or steps: "spicy" matching a descriptor is a different feature.
- **Order**: filtering never reorders (002, 004 FR-011). The spirit choices are ordered by
  normalised family name and the ingredient choices by category then normalised name, the order
  the ingredient list already uses.

## R5 — Controls on each platform (★ A13)

**iOS** (`CatalogListView.swift`, mirroring `IngredientsView.swift`):

- `.searchable(text:prompt: "Search recipes")` on the recipes `NavigationStack`.
- Toolbar, trailing: the existing `FavoritesFilterToggle`; a `Menu` labelled `Spirit` holding one
  `Toggle` per family (as the ingredient list's `Categories` menu); a `Button` labelled
  `Ingredients` that sends `ingredientPickerOpened`. Menu and button carry
  `.accessibilityValue("<n> selected" / "None selected")`. Three toolbar items, where the
  ingredient list has two; each is an icon at compact width.
- The narrowing line as a row at the top of the `LazyVStack` content (under any pantry notice),
  with its announcement posted from `body` on change, as `IngredientsView` does.
- The ingredient choices: `.sheet(isPresented:)` bound to `isPickingIngredients`, a
  `NavigationStack` with `.searchable(prompt: "Search ingredients")`, a `List` with one `Section` per
  category (`IngredientCategory.displayName`), each row a `Button` with a checkmark and the
  `.isSelected` trait, and a `Done` toolbar button sending `ingredientPickerClosed`.

The `Menu` is drawn and dismissed by the system and holds no app state, as the ingredient list's
category menu doesn't. The sheet is state (`isPickingIngredients`), because it has content of its
own (its search text) and a screenshot scenario.

**Android** (`CatalogUi.kt`, mirroring `IngredientsUi.kt`):

- The `FavoritesBar` `TopAppBar` (which exists only to hold the Favorites chip) is replaced by a
  header like the ingredient list's: an `OutlinedTextField` (`Search recipes`); a row with the
  `Favorites` `FilterChip` and an `Ingredients` `FilterChip` (selected while any ingredient is
  chosen; `stateDescription` `<n> selected` / `None selected`) that sends `IngredientPickerOpened`;
  a second row, horizontally scrolling, with a `Spirit` label and one `FilterChip` per family;
  and the narrowing line with `Clear filters`. The header keeps 002's cap of 40% of the height and
  scrolls inside it.
- Families as chips inline, not behind a dropdown: one tap (SC-001) and no menu-open flag to hold
  in the view, which Principle II would otherwise ask the presenter to own. The iOS menu is the
  same idiom split the ingredient list already has (menu on iOS, chips on Android).
- The ingredient choices: a `ModalBottomSheet` shown while `ingredientPicker != null`, with an
  `OutlinedTextField` (`Search ingredients`), section headers, one row per ingredient with a
  `Checkbox` (`Modifier.toggleable`, role `Checkbox`), and a `Done` `TextButton`.

**Why move the Android Favorites chip**: the `TopAppBar` with an empty title holds only that chip
today; two bars above the list would waste height at large text. The chip keeps its label, state
and spoken strings (008 `copy.md`).

**Keeping the list at the top**: `CatalogUi.kt` asks a list still at the top to stay there when the
favorites filter changes (`remember(grouped, state.pantryNotice, state.favoritesOnly)`, #59). Every
criterion now changes what is listed, so the key widens to the whole criteria value, and
`CatalogListPositionTest.kt` gains a case.

## R6 — State shape and the selection rule

**iOS.** `CatalogFeature.State` keeps `favoritesOnly` (008's tests, the scenario key and
`FavoritesFilterToggle` stay as they are) and gains `recipeFilter: RecipeFilterCriteria` (`query`,
`families: Set<String>` of normalised keys, `ingredients: Set<UUID>`) and
`ingredientPicker: IngredientPickerState?` (`query`; `nil` when closed). New actions:
`searchChanged(String)`, `familyToggled(String)`, `ingredientToggled(UUID)`,
`ingredientPickerOpened`, `ingredientPickerQueryChanged(String)`, `ingredientPickerClosed`,
`filtersCleared`. Spirit choices, ingredient choices, the listed recipes, the count and the
emptiness are computed properties, never stored (Principle II, as 004's `match`). The predicate is
one function, `RecipeFilter.passes(_:criteria:favorites:favoritesOnly:index:)`, in a new pure
`Catalog/RecipeFilter.swift` that the fixture tests call directly; `isListed` delegates to it.

**Android.** `CatalogPresenter` holds `RecipeFilterCriteria` and `IngredientPickerState?` in
`rememberRetained` beside `favoritesOnly` (survives configuration changes and a trip to another
destination, gone with the process: FR-012). A pure `catalog/RecipeFilter.kt` holds the same
predicate and derivations. `CatalogScreen.State.Loaded` gains `query`, `spiritChoices`,
`chosenFamilies`, `chosenIngredients`, `ingredientPicker` (choices, sections, query) or `null`,
`listedCount`, `totalCount` and `emptiness`; `recipes` and `match` stay narrowed as today. New
events mirror the iOS actions.

**The derived index.** Both platforms build, once per loaded catalog, a `RecipeFilterIndex`: per
recipe, its set of ingredient ids, its set of family keys and its normalised name plus normalised
ingredient names. iOS keeps it as a stored value set in `apply(_:)` (it is derived from the
catalog alone and never changes while loaded; storing it avoids rebuilding on every read); Android
`remember(r)`. Each filter change is then one pass over the recipes with set lookups (SC-005).

**Selection.** Neither platform puts the detail beside the list on `main` today: iOS pushes it with
`navigationDestination(item:)`, Android navigates to `RecipeDetailScreen`. So FR-016's "stays open"
half is today's behaviour, and nothing in this feature clears a selection. Exactly as 008 T043 did,
the "beside the list" half is specified and is built by whichever of #7 and this feature lands
second (task T045 here), by asking the one predicate whether the selected recipe is still listed after every
criteria change. `CatalogFeature+Filter.swift` and the Android presenter expose
`isListed(recipeId)` for that purpose. A note for #7 goes on that issue.

## R7 — Keeping the ingredient choices off a hinge (A27)

On an unfolded iPhone Duo or Android foldable, a sheet can be wider than one side of a vertical
hinge: iOS presents a form sheet centred on a regular-width window; Material's `ModalBottomSheet`
is up to 640 dp wide and centred. Centred on a central hinge, its rows would cross it, which the
constitution forbids ("Content MUST NOT render beneath a hinge division").

Decision: inside the sheet, read the fold the platform reports and, when a separating vertical
fold crosses the sheet's content, pad the content so every row sits on the leading side of it.

- iOS: a `GeometryReader` around the sheet's `List`, reading
  `proxy.reservedRegions(kind: .division) + proxy.reservedRegions(kind: .occlusion)` as
  `IngredientsView` does, and applying trailing padding of `proxy.size.width - fold.minX` when a
  region spans the content's height and lies inside its width.
- Android: `rememberFoldBounds()` from `IngredientsUi.kt` (made `internal`, it is `private` today),
  converted to the sheet's coordinates with `onGloballyPositioned`, and end padding to the fold's
  left edge. `splitsColumns()` already defines which folds count.

The sheet's surface may still cross the hinge; its rows, text and controls don't. This is checked
by the Duo captures (`make ios-screenshots-duo`) and the `recipe-list-ingredient-picker` scenario at
expanded size. Fallback if a native sheet can't be measured this way on one platform: present the
choices as a pushed screen in the list's own navigation, which then lives in the list pane and
inherits its hinge handling. Recorded as a risk for T030/T031.

## R8 — Proving parity: the shared fixture

`specs/contracts/fixtures/recipe-filter-cases.json` (defined in `contracts/recipe-filtering.md`)
carries a small catalog chosen to break wrong implementations (two spellings of one family, a
spirit with no family, one with a malformed family, a liqueur with a family that must not be
offered, an unused spirit whose family must not be offered, an accented recipe name, a capital I
for the Turkish locale, Ginger beer for the substring rule, an optional line) and cases giving
criteria and the expected recipe names in order, the expected emptiness, and whether a filter
counts as on. It also pins the derived choices: families in order, ingredient sections in order,
and ingredient search results.

Gate: a new `scripts/verify-recipe-filter-coverage.py`, a copy of `verify-match-coverage.py`
checking every case id appears in `ios/HomeBarTests/RecipeFilterTests.swift` and
`android/app/src/test/kotlin/com/homebar/catalog/RecipeFilterTest.kt`; a `verify-recipe-filter-coverage`
Make target, added to `test`; a step in `.github/workflows/tests.yml`'s catalog job beside
`verify-match-coverage`. `verify-expectations.py`'s `EXCLUSIONS` gains the file with its reason,
as `filter-cases.json` has. The Turkish run comes free: `make ios-test-turkish` runs the whole iOS
suite with `-testLanguage tr -testRegion TR`, and the Android test sets the default locale for one
pass, as `IngredientFilterTest.kt` does.

## R9 — Screenshots and scenarios (merge gate 6)

New scenarios (★ names in A25):

| id | Seed | Sizes |
|---|---|---|
| `recipe-list-spirit` | `home-shelf`, spirits `["Whiskey"]` | compact, expanded |
| `recipe-list-ingredients` | `home-shelf`, ingredients Lime juice + Simple syrup | compact |
| `recipe-list-search` | `home-shelf`, query `rye` | compact |
| `recipe-list-filters-empty` | `home-shelf`, spirits `["Brandy"]`, ingredients Mint | compact |
| `recipe-list-ingredient-picker` | `home-shelf`, ingredients Lime juice, picker open | compact, expanded |

Seeding them needs a key the readers don't know, so `scenarios.json` takes a version bump (005's
rule): `recipeFilters` = `{ query, spirits, ingredients, pickerOpen }`, valid only with
`destination: recipes` (`contracts/scenarios-v4.md`). Spirits are given by the family's shown name,
which is what a reader of the file recognises; the contract check resolves it against the bundled
catalog. Every existing `recipe-list` scenario is re-rendered, because the controls change on
both platforms; 008's two favorites scenarios also gain the narrowing line.

**Risk: rendering an open sheet.** Android's renderer captures `compose.onRoot()`
(`ScenarioScreenshotTest.kt`), and a `ModalBottomSheet` draws in a window of its own, so the root
capture would show the list without the sheet. Roborazzi's `captureScreenRoboImage` captures every
window; the picker scenario uses it. iOS renders with `drawHierarchy` on a `UIWindow`
(`ScreenshotRenderer.swift`); a sheet presented from that window's root should be in its hierarchy,
which T038 checks before relying on it.

## R10 — Merge order with in-flight work

| Item | Touches | Order |
|---|---|---|
| #84 / PR #87 (catalog v4) | catalog format, both decoders, fixtures | Before this feature's catalog part; this part then takes v5 (or whatever is next) |
| #50 / PR #55 (IBA catalog) | rebuilds the ingredient list and catalog; may take a format version | Either order; see R3. Its ingredient map must carry `family` once this lands |
| #82 / spec 014 (quantity) | recipe detail; may add a scenario key | Whichever bumps `scenarios.json` second takes the next version |
| #7 / PR #24 (two-pane) | list and detail layout, selection | Builds FR-016's beside-the-list half if it lands second; else this feature builds it |
| #14 / PRs #18, #27 (UI components, restyle) | recipe card, colours | Filter controls use whatever accent and card are on `main` |
| #61 (CI path filters) | `.github/workflows/tests.yml` | The new verify step and its paths must be inside the catalog job's path filter |
| #64 (custom cocktails) | user-authored recipes and ingredients | Authored spirits need a family to appear under Spirit |
