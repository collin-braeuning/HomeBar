# Quickstart: Recipe List Filters (015)

How to check the feature once it is built. Nothing here can run in the cloud except step 0; the
numbers below are for today's 24-recipe catalog (recompute them if #50's catalog is on `main`).

## 0. Cloud gates

```bash
make verify-catalog verify-references verify-expectations verify-copy \
     verify-recipe-filter-coverage verify-screenshot-scenarios
```

All pass. `verify-references` names no spirit without a family; `verify-recipe-filter-coverage`
finds every case of `recipe-filter-cases.json` in both suites.

## 1. Tests

- Mac: `make ios-test` and `make ios-test-turkish` (the Turkish run covers the search fixture's
  `search-turkish-hazard` case).
- PC (from `android/`): `gradlew.bat :app:testDebugUnitTest` (or `make android-test` where bash
  is available).

## 2. Spirit (US1)

On a simulator or emulator with an empty pantry, then with a few ingredients marked:

1. Open Recipes. iOS: the toolbar has Favorites, Spirit and Ingredients. Android: a search field,
   a row with Favorites and Ingredients, a row "Spirit" with Absinthe, Brandy, Gin, Rum, Tequila
   and mezcal, Vodka, Whiskey.
2. Choose Whiskey. Seven recipes, still under their group headers; "Showing 7 of 24 recipes" with
   Clear filters. VoiceOver/TalkBack reads the line.
3. Add Gin: "Showing 14 of 24 recipes". Turn on Favorites with no favorites: "No favorites yet".
   Turn Favorites off, favorite the Negroni from its row, turn Favorites on: only the Negroni,
   "Showing 1 of 24 recipes".
4. Choose Brandy only and add the Mint ingredient (US2): "No matches" with Clear filters; "Worth
   buying next" still shows above it if the pantry has suggestions.
5. Clear filters: all 24, no line, Favorites off.
6. Choose Rum, open the Daiquiri, go back: Rum still chosen. Switch to Ingredients and back: still
   chosen. Close and relaunch the app: nothing chosen.

## 3. Ingredients (US2)

1. Tap Ingredients. A sheet titled "Choose ingredients" lists 47 ingredients in sections Spirit,
   Liqueur, Mixer, Juice, Syrup, Bitters, Garnish, Other (only those with entries).
2. Type `lim`: Lime and Lime juice. Choose Lime juice; the list behind narrows at once.
3. Clear the search, choose Simple syrup: behind, the Daiquiri, Mojito and Gimlet. Tap Done.
4. The Ingredients control reads "2 selected". Reopen: both still checked, search empty.
5. On an unfolded iPhone Duo / Android foldable, open the sheet: no row, checkbox or text sits on
   the hinge.

## 4. Search (US3)

1. Type `rye`: Manhattan and Sazerac, "Showing 2 of 24 recipes".
2. Type `campari`: Negroni and Boulevardier. Type `gin`: the gin drinks plus Moscow Mule, Dark and
   Stormy and Penicillin (ginger).
3. Type three spaces: everything, no line.

## 5. Layout and text size

- Largest text size: on Android the header scrolls within 40% of the height and the list is
  reachable; on iOS the toolbar and menus stay usable.
- Expanded width and, once #7 is on the branch, two panes: controls stay with the list; with a
  recipe open beside the list, choosing a spirit that excludes it closes the detail and shows the
  prompt; on a phone the detail stays open.

## 6. Screenshots

- Mac: `make ios-screenshots`, then `make screenshots-copy PLATFORM=ios`; `make ios-screenshots-duo`
  for the fold captures.
- PC: `make android-screenshots` (or from `android/`: `gradlew.bat :app:testDebugUnitTest
  -Pscreenshots --tests "com.homebar.screenshots.*"` with `HOMEBAR_SCREENSHOT_DIR` set), then
  `make screenshots-copy PLATFORM=android`.
- Check `docs/screenshots/` has `recipe-list-*-spirit`, `-ingredients`, `-search`, `-filters-empty`,
  `-ingredient-picker` for both platforms, and every older recipe-list image re-rendered.
