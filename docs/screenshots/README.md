# Merge gate 6 screenshots

Twelve shots: three screens — recipe list, recipe detail, ingredient list — at a compact and
an expanded window size on both platforms. All captured from a running app.

| Screen | Platform | Device | Width | File |
|---|---|---|---|---|
| Recipe list | iOS | iPhone 18 Pro | 402pt | `ios_iphone-18-pro_recipe-list-compact.png` |
| Recipe list | iOS | iPad Pro 13-inch (M5) | 1032pt | `ios_ipad-pro-13-m5_recipe-list-expanded.png` |
| Recipe list | Android | phone emulator | 411dp | `android_phone-emulator-411dp_recipe-list-compact.png` |
| Recipe list | Android | phone emulator, resized | 1333dp | `android_phone-emulator-1333dp_recipe-list-expanded.png` |
| Recipe detail | iOS | iPhone 18 Pro | 402pt | `ios_iphone-18-pro_recipe-detail-compact.png` |
| Recipe detail | iOS | iPad Pro 13-inch (M5) | 1032pt | `ios_ipad-pro-13-m5_recipe-detail-expanded.png` |
| Recipe detail | Android | phone emulator | 411dp | `android_phone-emulator-411dp_recipe-detail-compact.png` |
| Recipe detail | Android | phone emulator, resized | 1333dp | `android_phone-emulator-1333dp_recipe-detail-expanded.png` |
| Ingredient list | iOS | iPhone 18 Pro | 402pt | `ios_iphone-18-pro_ingredient-list-compact.png` |
| Ingredient list | iOS | iPad Pro 13-inch (M5) | 1032pt | `ios_ipad-pro-13-m5_ingredient-list-expanded.png` |
| Ingredient list | Android | phone emulator | 411dp | `android_phone-emulator-411dp_ingredient-list-compact.png` |
| Ingredient list | Android | phone emulator, resized | 1333dp | `android_phone-emulator-1333dp_ingredient-list-expanded.png` |

## Filename schema

`<platform>_<device>_<state>.png`, lowercase, hyphens inside a field and underscores between them,
so every file says what it is without opening it.

- **platform** — `ios` or `android`.
- **device** — the hardware or emulator, with the window width when the device was resized
  (`android_phone-emulator-1333dp`), so two captures from one emulator stay distinguishable.
- **state** — the screen, then the window size class: `recipe-list-compact`,
  `ingredient-list-expanded`. Later states add a suffix for the thing being shown, e.g.
  `ingredient-list-compact-filtered`, `ingredient-list-compact-search-empty`.

## What the expanded shots show, and why two of them look wrong

Only the ingredient list adapts: 1 column compact, 3 on iPad, 4 at 1333dp, following
`contracts/layout.md` — `max(1, floor((width + 12) / 292))` over the content width.

The recipe list and recipe detail do **not** adapt. At an expanded size the list is one
full-width column with most of the window empty, and detail is a narrow column of text on a
large screen. That is 001's US3, which was never built: T043–T053 in
`specs/001-recipe-catalog-browsing/tasks.md` are unchecked, and there is no two-pane layout on
either platform. Tracked as issue #7.

These shots are kept rather than withheld. Gate 6 asks what the app looks like now, and a gate
that only records the parts that look good is not a record. Put beside the ingredient list at
the same width, they are also the clearest statement of what issue #7 is for.

## Recapturing

No tapping and no coordinates. Both platforms take debug-only launch arguments:

    xcrun simctl launch <device> com.homebar.HomeBar -startDestination ingredients
    xcrun simctl launch <device> com.homebar.HomeBar -startRecipe <recipe-uuid>

    adb shell am start -S -n com.homebar/.MainActivity --es startDestination ingredients
    adb shell am start -S -n com.homebar/.MainActivity --es startRecipe <recipe-uuid>

`startRecipe` opens that recipe's detail and implies the recipes destination. An id absent from
the catalog falls back to the list. Both are compiled out of (iOS) or disabled in (Android)
release builds.

An expanded Android size needs no tablet AVD:

    adb shell wm size 2000x1200 && adb shell wm density 240
    adb shell wm size reset && adb shell wm density reset

An iPad is genuinely required for expanded iOS. The iPhone Duo unfolded is 466pt — a medium
width that still gives one column, so it does not demonstrate the expanded layout.

Allow a cold start to finish before capturing. A first launch after install runs profile
installation, and a screenshot taken too early catches a loading spinner.
