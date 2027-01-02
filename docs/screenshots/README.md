# Merge gate 6 screenshots

There are two kinds of image here.

- **Rendered (140 files, 62 iOS and 78 Android):** every gate 6 state and the store listing's screens, drawn from a named scenario in
  [`specs/contracts/screenshots/scenarios.json`](../../specs/contracts/screenshots/scenarios.json)
  by each platform's real reducer or presenter. Nothing taps, and no emulator runs. They are
  rendered locally, iOS on a Mac and Android on any machine with the Android SDK, and copied in
  with `make screenshots-copy`. The rules are SCI-001 to SCI-037 in
  [screenshots-and-ci](../../specs/areas/screenshots-and-ci.md); feature 005 is the record of why.
- **Device captures (21 files):** the iPhone Duo fold postures and store listing screens, which need a real hinge state that no
  renderer can fake. These are captured by their own script and never touched by the copy script.

## Rendered images

Name: `<platform>_<width><unit>_<screen>-<size>[-<variant>].png` (SCI-029). The width is the window
width in points (`pt`, iOS) or dp (`dp`, Android), which is what tells the copy script that a file
is rendered (SCI-030). The size class comes before the variant:
`ios_402pt_recipe-list-compact.png`, `android_1333dp_ingredient-list-expanded-owned-only.png`.

| Scenario | Sizes | What it shows |
|---|---|---|
| `recipe-list` | compact, expanded | the bundled catalog |
| `recipe-detail` | compact, expanded | Old Fashioned open |
| `recipe-detail-brand` | compact, expanded | Dark 'n' Stormy open, its dark rum with a suggested brand |
| `recipe-list-matched` | compact, expanded | the list grouped by what the sample pantry can make |
| `recipe-detail-matched` | compact, expanded | Dry Martini open, one ingredient short of the sample pantry |
| `recipe-list-matched-dark`, `recipe-detail-matched-dark` | compact, expanded | the two above in dark |
| `recipe-detail-ml`, `recipe-detail-parts` | compact, expanded | Daiquiri open, measured in milliliters and in parts |
| `recipe-detail-quantity` | compact, expanded | Old Fashioned open at quantity 2, with the sample pantry |
| `recipe-list-favorites` | compact, expanded | the favorites filter on, with the Daiquiri and Negroni as favorites |
| `recipe-list-favorites-empty` | compact, expanded | the favorites filter on with no favorites |
| `recipe-list-filtered` | compact, expanded | narrowed to Whiskey or Gin with Lemon juice |
| `recipe-list-filter-sheet` | compact, expanded, foldables | the filter sheet open over that |
| `recipe-list-filter-sheet-dark`, `-search` | compact | the sheet in dark, and with its ingredients narrowed by `rum` |
| `recipe-list-search`, `recipe-list-no-matches` | compact | the list's search for `sour`, and for `zzz`, which finds nothing |
| `ingredient-list` | compact, expanded | no pantry |
| `ingredient-list-marked` | compact, expanded | a sample pantry marked as owned, no filter |
| `ingredient-list-marked-dark` | compact, expanded | the one above in dark |
| `ingredient-list-owned-only` | compact, expanded | the sample pantry with only the owned filter on |
| `ingredient-list-search` | compact | narrowed by the search `rum` |
| `ingredient-list-category` | compact | narrowed to Liqueurs, with the filter applied after the list has loaded |
| `ingredient-list-search-empty` | compact | a search that matches nothing ("No matches") |
| `ingredient-list-bar-empty` | compact | the owned filter on with nothing owned ("Your bar is empty") |
| `recipe-list-empty`, `-failed`, `-loading` | compact | the catalog's empty, failed and loading states |
| `ingredient-list-empty`, `-failed`, `-loading` | compact | the same states for ingredients |
| `settings` | compact, expanded | the Settings screen |
| `settings-dark` | compact | the one above in dark |
| `ingredient-list-store` | compact, expanded, 16:9 tablet, foldables | the store listing's pantry marked as owned |
| `recipe-list-store` | compact, closed foldable | the list grouped by what that pantry can make |
| `recipe-detail-store` | compact, expanded, 16:9 tablet, foldables | Old Fashioned open, with that pantry |
| `recipe-detail-store-ready`, `-store-ready-dark` | compact, expanded, 16:9 tablet, foldables | Manhattan open, which that pantry can make, in light and in dark |

Compact is 402pt on iOS (iPhone 18 Pro) and 411dp on Android. Expanded is 1032pt (an iPad-width
window with the pad idiom, SCI-027) and 1333dp. The 16:9 tablet (1440dp) and the
foldables are Android only: 802dp square (1:1), 1024dp (4:3) and 480dp closed (10:16), the shapes
Google Play asks for. `scenarios.json` is the source of truth; this
table is a summary.

### How to refresh them

Render on the machine that has the platform's toolchain, then copy the render in:

| Platform | Where | Render | Copy into this folder |
|---|---|---|---|
| iOS | Mac with Xcode | `make ios-screenshots` | `make screenshots-copy PLATFORM=ios` |
| Android | any machine with the Android SDK, no emulator | `make android-screenshots` | `make screenshots-copy PLATFORM=android` |

On Windows, where the Makefile can't run, render from `android\` with
`gradlew.bat :app:testDebugUnitTest -Pscreenshots --tests "com.homebar.screenshots.*"` and copy
with `python -I scripts\copy-screenshots.py android` from the repository root.

Renders go to `.build/screenshots/<platform>/` first, so you can look at them before anything in
this folder changes. The copy:

- refuses, copying nothing, if the render is missing any image `scenarios.json` lists for that
  platform;
- removes that platform's rendered images whose scenario is gone;
- leaves the other platform's images and the device captures alone;
- rewrites that platform's entry in [`manifest.json`](manifest.json).

Commit the refresh as its own commit. Nothing in CI renders, compares or fails on these images; a
reviewer sees what changed in the pull request's diff of this folder.

To add a screenshot, add a scenario to `scenarios.json` (`make verify-screenshot-scenarios` checks
it), render and copy on both platforms.

### Renders from different machines can differ slightly

Fonts, OS builds and anti-aliasing vary between machines, so an image can change by a few pixels
with no change to the screen. When a diff looks like that, compare the `host` and toolchain fields
in `manifest.json` with the previous version before treating it as a real change.

### Capture record

See [`manifest.json`](manifest.json). Each platform has its own entry, because the two are
rendered on different machines and may be refreshed in different commits: the commit the render
ran on, whether the working tree had uncommitted changes, the host OS, the toolchain (Xcode,
simulator and runtime; Robolectric SDK and Roborazzi version) and the file list. The first
rendered set replaced the twelve running-app captures taken on 2026-12-18.

**Look for a stray sidebar button** in the expanded iOS recipe images. The renderer sometimes draws one
at the top of the list, which the app on an iPad does not show. Render again until there is none.

## Device captures: iPhone Duo postures

Nine shots from the iPhone Duo simulator (Xcode 27.3, iOS 27.3), captured with
`scripts/capture-duo-screenshots.sh`: the recipe list, the Old Fashioned detail and the ingredient
list, each with the device Open, Partially Open and Closed. On 2026-12-29, the three detail shots
were taken from commit cb2470f for the unit control (#244), and the six recipe list and ingredient
list shots from commit e9935e6 for the 15 new drinks (022), on a new iPhone Duo simulator with
`LAUNCH_SECONDS` 20 for the recipe list and 12 for the ingredient list.
On 2026-12-31, the three detail shots and the three recipe list shots were taken again from commit
5775d04 for the new garnishes (#271), with `LAUNCH_SECONDS` 9. The detail shots had still shown the
recipe list from before the 15 new drinks.
Also on 2026-12-31, the three detail shots and the Open and Partially Open recipe list shots were
taken again from commit 4517be7 for the cherry's lower place in the drink (#271), with `LAUNCH_SECONDS`
20. Only the Old Fashioned's cherry changed in them.
Also on 2026-12-31, the three recipe list shots and the Open and Partially Open detail shots were
taken again from commit 0b7b6c7 for "twist" in place of "zest" (#274), with `LAUNCH_SECONDS` 20. Only
that word changed in them, apart from the clock and the home indicator.
Also on 2026-12-31, the three ingredient list shots were taken again for each ingredient's own color
on its tile (#282), with `LAUNCH_SECONDS` 20.
Also on 2026-12-31, the three detail shots were taken again from commit 9f513b6 for the Old
Fashioned's choice of whiskey and its water line (028), with `LAUNCH_SECONDS` 20.
Also on 2026-12-31, the three detail shots and the three recipe list shots were taken again from commit
f1dcfa0 for the list's search field and Filter button (015), with `LAUNCH_SECONDS` 20.
On 2027-01-01, all nine were taken again from commit 4753458 for the Settings tab (029, #318), with
`LAUNCH_SECONDS` 20.
The pantry is empty, so every ingredient but water shows as not owned.

The detail shots need `RECIPE_ID` set to the Old Fashioned's id. Without it the script opens the
first recipe in the catalog, which is now the Alexander.

Use a `LAUNCH_SECONDS` of 9 or more for the ingredient list and 20 for the recipe shots: at the default 4, some shots caught a blank or loading
screen, or a transition, which the script's black-image check does not catch. Even at 9 seconds,
a run can leave a shot blank apart from the status bar. Look at every image before committing.

Name: `ios_iphone-duo_<screen>-<posture>.png`.

| Screen | Open | Partially Open | Closed |
|---|---|---|---|
| Recipe list | `ios_iphone-duo_recipe-list-open.png` | `ios_iphone-duo_recipe-list-partially-open.png` | `ios_iphone-duo_recipe-list-closed.png` |
| Recipe detail | `ios_iphone-duo_recipe-detail-open.png` | `ios_iphone-duo_recipe-detail-partially-open.png` | `ios_iphone-duo_recipe-detail-closed.png` |
| Ingredient list | `ios_iphone-duo_ingredient-list-open.png` | `ios_iphone-duo_ingredient-list-partially-open.png` | `ios_iphone-duo_ingredient-list-closed.png` |

The ingredient list's columns differ between Open and Partially Open: the grid's fold decision
([PAN-038 to PAN-043](../../specs/areas/pantry.md#the-grid-and-its-fold-decision)) changing with
posture. The recipe shots show two panes both Open and Partially Open
([REC-068 to REC-073](../../specs/areas/recipes.md#two-panes)): Partially Open, the hinge falls between
them; Open, the crease is flat and not reported as active, so the system's own widths apply. The recipe
pane is under 600 wide in both, so the recipe is one column.

### Store listing captures

`make ios-screenshots-duo-store` captures six scenarios Closed and Open, as
`ios_iphone-duo_<scenario id>-<posture>.png`. The app starts in the scenario itself, so the
simulator's own pantry is neither shown nor changed, and the status bar is fixed at 9:41. Look at
every image before committing, and use `LAUNCH_SECONDS` as above.

The twelve were taken on 2027-01-01 with Xcode 27.3 on iOS 27.3, with `LAUNCH_SECONDS` 20, from the
iOS code commit of #331.

## What the expanded shots show

The ingredient list adapts: 1 column compact, 3 or more at expanded widths, following
PAN-065: `max(1, floor((width + 12) / 292))` over the content width.

The recipe list and recipe detail show side by side at expanded sizes (REC-068). The recipe-list
images have nothing selected, so the recipe pane shows the prompt. Inside the recipe pane,
ingredients and steps are side by side when the pane is at least 600 wide (REC-052).

## Recapturing the iPhone Duo shots

The nine device captures in "Device captures: iPhone Duo postures" above can be recaptured by
script, under the same names, so a run replaces the committed files.

    RECIPE_ID=6aa052e5-d35d-5d5e-8e77-8abaa15963e9 LAUNCH_SECONDS=9 make ios-screenshots-duo

That builds the app, installs it on the iPhone Duo simulator, and runs
`scripts/capture-duo-screenshots.sh`, which for each pose folds the simulator with
[hinge](https://github.com/artemnovichkov/hinge) (Closed = `close`, Partially Open = `half`,
Open = `open`), relaunches the app once per screen with the debug launch arguments `-startDestination` and
`-startRecipe`, and
screenshots the display that pose lights. The screen is black for a few seconds after each pose
change, so the script polls until the display shows something, for up to 20 seconds
(`FOLD_TIMEOUT`), and retries a black screenshot for up to 10 (`SHOT_TIMEOUT`). It reports any
image still black after that and exits non-zero.

**Why hinge, not Device Hub's buttons.** `simctl` has no fold command and Apple documents no
scripting interface for the fold. Device Hub's pose buttons cannot be pressed by UI scripting
either: on Xcode 27.3, System Events finds no elements in its window through `entire contents`,
and a level-by-level walk finds no pose buttons. hinge sends the same private HID event as
Device Hub's hidden hinge slider and confirms each new angle through CoreMotion, so if an Xcode
update breaks the event, the run fails instead of capturing the wrong pose. Verified end to end
on Xcode 27.3 (2026-12-21): nine images, none blank.

**What it needs on the Mac:**

- hinge: `brew bundle` from the repo root (the `Brewfile` lists it), or set `HINGE=/path/to/hinge`. Without it,
  run `scripts/capture-duo-screenshots.sh --driver manual`, which waits for you to click each
  pose in Device Hub.
- The device in portrait. The script does not rotate it.

The cover is simctl display 1 (1398×2034 px) and the inner screen is display 3 (2853×2007 px as
captured). Set `OUTER_DISPLAY` or `INNER_DISPLAY` if a later Xcode moves them; `--list-displays`
dumps simctl's display enumeration. A screenshot of a display that is switched off comes back
black rather than failing, which is what the blank check catches.
