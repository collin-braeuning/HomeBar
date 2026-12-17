# Merge gate 6 screenshots

Twelve shots: three screens — recipe list, recipe detail, ingredient list — at a compact and
an expanded window size on both platforms. All captured from a running app.

| Screen | Platform | Device | Width |
|--------|----------|--------|-------|
| Recipe list      | iOS     | iPhone 18 Pro         | 402pt  |
| Recipe list      | iOS     | iPad Pro 13-inch (M5) | 1032pt |
| Recipe list      | Android | phone emulator        | 411dp  |
| Recipe list      | Android | phone emulator, resized | 1333dp |
| Recipe detail    | iOS     | iPhone 18 Pro         | 402pt  |
| Recipe detail    | iOS     | iPad Pro 13-inch (M5) | 1032pt |
| Recipe detail    | Android | phone emulator        | 411dp  |
| Recipe detail    | Android | phone emulator, resized | 1333dp |
| Ingredient list  | iOS     | iPhone 18 Pro         | 402pt  |
| Ingredient list  | iOS     | iPad Pro 13-inch (M5) | 1032pt |
| Ingredient list  | Android | phone emulator        | 411dp  |
| Ingredient list  | Android | phone emulator, resized | 1333dp |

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
