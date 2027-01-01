# Quickstart: Checking the Recipe List Filters

## Checks

```bash
make verify-catalog verify-conversion verify-references verify-expectations verify-copy \
     verify-rule-coverage verify-screenshot-scenarios
make ios-test ios-test-turkish     # Mac
make android-test                  # PC, or gradlew.bat :app:testDebugUnitTest in android/
make lint
```

## By hand, on both platforms

With nothing marked as owned and no favorites:

| Do | Expect |
|---|---|
| Open Filter | Favorites, "Liquors · any of these" with ten, then "Ingredients · all of these" with 134 by name. "Show 105 drinks" |
| Choose Whiskey | "Show 14 drinks". The list behind hasn't changed |
| Also choose Gin | "Show 41 drinks" |
| Also choose Lemon juice, and press the button | 19 drinks, and the Filter button says 3 |
| Open Filter, press Clear all, then Cancel | Still 19 |
| Open Filter, choose Vodka, swipe the sheet away | Still 19 |
| Open Filter, press Clear all, then the button | 105, and no number on the Filter button |
| Choose only Rye whiskey under Ingredients | 10 drinks, the Boulevardier among them |
| Choose only Lime juice and Mint | 8 drinks |
| Search the sheet for `rum`, close it, open it | 8 ingredients, then all of them again |
| Turn on Favorites with none | "Show 0 drinks", then "No favorites yet" |
| Search the list for `sour` | 4 drinks. The sheet's search is empty |
| Search the list for `campari` | "No matches". Clear filters brings back all 105 |
| Filter, visit Ingredients, come back | Still filtered. Close and open the app: not filtered |

## Also

- VoiceOver and TalkBack: every control and choice has a name and state, the button's number is announced after a choice,
  and the count after Show, though the list doesn't show it.
- The largest text size: nothing is cut off, ingredients are one to a row, and the button stays in view.
- iPad and a wide Android window: filter away the open recipe, and it closes. On a phone it stays.
- iPhone Duo and the foldable emulator, partly open: nothing in the sheet is under the hinge.
