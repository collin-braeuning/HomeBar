# Merge gate 6 screenshots

Current as of the grid-unification commit. Each is the ingredient list, captured from a
running app, at a compact and an expanded window size per platform.

| File | Device | Width | Columns |
|------|--------|-------|---------|
| `ios-compact-ingredients.png`      | iPhone 18 Pro        | 402pt  | 1 |
| `ios-expanded-ingredients.png`     | iPad Pro 13-inch (M5)| 1032pt | 3 |
| `android-compact-ingredients.png`  | phone emulator       | 411dp  | 1 |
| `android-expanded-ingredients.png` | phone emulator, `wm size 2000x1200 wm density 240` | 1333dp | 4 |

The column counts follow `contracts/layout.md`: `max(1, floor((width + 12) / 292))` over the
content width, after the grid's padding.

An expanded Android size needs no tablet AVD — `adb shell wm size 2000x1200 && adb shell wm
density 240` reconfigures a phone emulator, and `wm size reset` / `wm density reset` undoes it.
On iOS an iPad is genuinely required: the iPhone Duo unfolded is 466pt, which is a medium width
and still one column, so it does not demonstrate the expanded layout.

Recapture without tapping through the UI, using the debug-only start destination:

    xcrun simctl launch <device> com.homebar.HomeBar -startDestination ingredients
    adb shell am start -S -n com.homebar/.MainActivity --es startDestination ingredients

Screens not shown here are not yet built; see `known-gaps/`.
