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

## iPhone Duo shots (taken by hand, one per fold posture)

Nine shots from the Device Hub app on the iPhone Duo simulator, taken by hand on 2026-12-18
between 12:20 and 12:22 PM: the recipe list, the Old Fashioned detail and the ingredient list,
each with the device Open, Partially Open and Closed. Posture comes from the order they were
taken, as reported by the person who took them. The postures are not visible in the images.

The installed build's source commit is not recorded: the binary was built at 11:47 local, after
commit 4d0eeba (about 11:38), so it is probably that tip, but that was not proven.

Name: `ios_iphone-duo_<screen>-<posture>.png`.

| Screen | Open | Partially Open | Closed |
|---|---|---|---|
| Recipe list | `ios_iphone-duo_recipe-list-open.png` | `ios_iphone-duo_recipe-list-partially-open.png` | `ios_iphone-duo_recipe-list-closed.png` |
| Recipe detail | `ios_iphone-duo_recipe-detail-open.png` | `ios_iphone-duo_recipe-detail-partially-open.png` | `ios_iphone-duo_recipe-detail-closed.png` |
| Ingredient list | `ios_iphone-duo_ingredient-list-open.png` | `ios_iphone-duo_ingredient-list-partially-open.png` | `ios_iphone-duo_ingredient-list-closed.png` |

The ingredient list's columns differ between Open and Partially Open: the fold decision in
`contracts/layout.md` changing with posture.

## Capture record

The twelve gate 6 shots were retaken on 2026-12-18 from `origin/002-ingredient-pantry` at 4d0eeba:
iPhone 18 Pro and iPad Pro 13-inch (M5) on iOS 27.3, and the `HomeBar_API37` emulator. Before this,
both platforms' shots dated from 86055f0, which predates the Android per-side fold columns
(4df9e10) and the scroll-state changes.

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

## Ingredient list shots show a seeded pantry

From the pantry feature on, the four ingredient-list shots show the owned marks and the search,
category and owned-only controls. There is no launch argument for ownership, so each app was
launched once, closed, and its pantry store seeded with twelve owned ingredients: Absinthe, Aged
rum, Angostura bitters, Aperol, Bourbon, Cachaça, Campari, Cognac, Dry vermouth, Gin, Lemon juice
and Sweet vermouth. The rows go in the SwiftData store (iOS) or the Room `pantry` table (Android)
under the app's own owner id; the app is then relaunched with `startDestination ingredients`. The
recipe shots are unaffected.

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

## iPhone Duo postures

The layout contract checks hinge avoidance with screenshots at both postures
(`specs/002-ingredient-pantry/contracts/layout.md`, "What is NOT asserted by tests"). These are
captured at each of Device Hub's three poses: Closed, Partially Open and Open. Partially Open is
included because Apple's iPhone Duo adaptive-layout tech talk is reported to describe the hinge
division as inactive and zero-width when the device is flat, so Open alone may show no gutter.
That claim comes from a secondhand summary; the captures themselves will show which is true.

| Pose | Display | Files |
|---|---|---|
| Closed | cover | `ios_iphone-duo_<screen>-closed.png` |
| Partially Open | inner | `ios_iphone-duo_<screen>-partially-open.png` |
| Open | inner | `ios_iphone-duo_<screen>-open.png` |

`<screen>` is `recipe-list`, `recipe-detail` and `ingredient-list`, so nine files. The pose goes
where the size class goes in the other names, because it is what distinguishes these captures.

### Capturing them

    make ios-screenshots-duo

That builds the app, installs it on the iPhone Duo simulator, and runs
`scripts/capture-duo-screenshots.sh`, which for each pose presses Device Hub's pose button,
relaunches the app once per screen with the launch arguments above, and screenshots the display
that pose lights. The screen is black for a few seconds after each pose change (2 to 4 seconds
for Open and Partially Open, 5 to 7 for Closed, measured on Xcode 27.3), so the script polls
until the display shows something, for up to 20 seconds (`FOLD_TIMEOUT`), and retries a black
screenshot for up to 10 (`SHOT_TIMEOUT`). It reports any image still black after that and exits
non-zero.

**Why it presses buttons.** `simctl` has no fold command and Apple documents no scripting
interface for the fold; the pose buttons are the only public control. Third-party CLIs fold the
simulator through a private HID event and are not used here, because they need an install and a
private interface can stop working on any Xcode update.

**What it needs on the Mac:**

- Device Hub showing the iPhone Duo's screen with its pose buttons (select it in the sidebar;
  View > Show Bezels if they are hidden).
- Accessibility permission for the app running the command (Terminal, iTerm or Claude), in
  System Settings > Privacy & Security > Accessibility, and permission to control
  "System Events" when macOS asks. Without it, run
  `scripts/capture-duo-screenshots.sh --driver manual`, which waits for you to click each pose.
- The device in portrait. The script does not rotate it.

**If something does not match:**

- `--dump-ui` prints the labels of Device Hub's buttons. If the pose buttons are labelled
  differently, set `LABEL_CLOSED`, `LABEL_PARTIALLY_OPEN` or `LABEL_OPEN`.
- `--list-displays` prints the simulator's displays. The script assumes the cover is display 1
  and the inner screen display 3; set `OUTER_DISPLAY` or `INNER_DISPLAY` if they differ. A
  screenshot of a display that is switched off comes back black rather than failing, which is
  what the blank check catches.
