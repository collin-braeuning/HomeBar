# Quickstart: Validating the Shared Catalog Load (006)

How to prove the feature works once it is implemented. Mechanism details are in
[`contracts/shared-catalog.md`](contracts/shared-catalog.md); the rule is in
[`specs/002-ingredient-pantry/contracts/catalog-loading.md`](../002-ingredient-pantry/contracts/catalog-loading.md).

## Where each step runs

| Step | Where |
|---|---|
| Cloud gates | Any cloud session (`python3` only) |
| iOS tests, iOS manual check | MacBook Air (Xcode, simulator) |
| Android tests, Android manual check | Windows PC (Android Studio, emulator), or any machine with the Android SDK |

## 1. Cloud gates (no change expected)

```bash
make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy verify-screenshot-scenarios
```

Expected: all pass. `verify-expectations` still finds every fixture in
`CatalogFeatureTests.swift` and `CatalogPresenterTest.kt`.

## 2. State-layer suites

```bash
make ios-test          # Mac
make ios-test-turkish  # Mac; CI runs it too
make android-test      # PC (Windows: cd android && gradlew.bat testDebugUnitTest)
```

Expected, by spec requirement:

| Check | iOS test | Android test |
|---|---|---|
| FR-010a recipes absent | `IngredientsFeatureTests` "ingredient skips are reported once without the recipe list" | `IngredientsPresenterTest` same name; `TopLevelNavigationTest` "starting at ingredients reports every problem once without recipes" |
| FR-010b switching | `RootFeatureTests` "both destinations share one read" | `TopLevelNavigationTest` "switching destinations does not re-read the catalog or re-report its problems" |
| FR-010c entry after read | `CatalogFeatureTests` / `IngredientsFeatureTests` "a kept outcome is applied on appear" | `CatalogPresenterTest`, `IngredientsPresenterTest`, `RecipeDetailPresenterTest` "starts loaded when the shared load has finished" |
| FR-010d concurrent askers | `SharedCatalogTests` "concurrent askers share one read" | `SharedCatalogTest` same name |
| FR-010e expectations | every existing per-fixture case in `CatalogFeatureTests` | every existing per-fixture case in `CatalogPresenterTest` |
| S4 cancelled asker | `SharedCatalogTests` "a cancelled first asker still keeps and reports the read" | `SharedCatalogTest` same name |

## 3. Manual check on a device

Step 2 on iOS is required, from a screen recording (T035): it is the only check that SC-003 holds
for rendered frames. The rest is optional.

1. Build and run the debug app.
2. Wait for Recipes to load. Switch to Ingredients. **Expected**: the ingredient list appears with
   no loading indicator.
3. Scroll, switch back and forth five times, open a recipe and go back. **Expected**: no loading
   indicator at any point; scroll positions and the open recipe preserved as before.
4. Read the catalog log (Android: `adb logcat -s HomeBarCatalog`; iOS: Console.app, subsystem
   `com.homebar.HomeBar`, category `catalog`). The shipped catalog has no problems, so
   **expected**: no catalog lines at all, and in particular no repeats after switching.
5. Debug start at Ingredients (iOS `-startDestination ingredients`; Android
   `adb shell am start -n com.homebar/.MainActivity --es startDestination ingredients`).
   **Expected**: the list loads as on a normal launch.

A catalog with a deliberate problem is exercised by the automated tests above, not by editing the
shipped catalog (`make verify-catalog` and the shipped-catalog assertions would fail).

## 4. Scenario renders

```bash
make ios-screenshots       # Mac
make android-screenshots   # PC
```

Expected: every scenario renders, and no image differs from `docs/screenshots/`.

## 5. Documents

- `docs/reference-slice.md` names the shared load as a pattern.
- `android/app/src/main/kotlin/com/homebar/RootUi.kt` no longer says the catalog is read again on
  return.
- `specs/006-shared-catalog-load/tasks.md` has every task ticked or explained.
