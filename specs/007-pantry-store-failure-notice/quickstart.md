# Quickstart: Pantry Store Failure Notice (007)

How to see both notices, hear them, and capture the gate 6 evidence. The state-layer tests prove
the behaviour; these walks prove what a person sees and hears, which no state-layer test can.

Machines: iOS steps run on the **Mac** (Xcode, simulator). Android steps run on the **Windows PC**
(Android SDK, emulator). The cloud can run only the `verify-*` scripts.

## 0. Gates (cloud, any machine)

```sh
make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy
python3 scripts/verify-commit-order.py origin/002-us2-us3-pantry-filtering   # while stacked
python3 scripts/verify-commit-order.py                                        # after retarget to main
```

`verify-copy` must report **no** 007 string under "not yet met" (spec SC-003).
`verify-expectations` must report the D- and N-rows covered on both platforms (spec SC-001).

## 1. State-layer tests

```sh
make ios-test           # Mac
make ios-test-turkish   # Mac
make android-test       # PC
```

## 2. Store notice (User Story 1)

### iOS (Mac)

1. Build and run the debug app on **iPhone 18 Pro** with launch arguments
   `-simulatePantryFailure open -startDestination ingredients` (Xcode scheme, or
   `xcrun simctl launch booted com.homebar.HomeBar -simulatePantryFailure open -startDestination ingredients`).
2. Expect the store notice above the list: `Your bar can't be saved` and the body from copy.md.
   Earlier marks do not show (the session is on a temporary store).
3. Search, toggle a category, turn *Owned only* on and off, mark and unmark two rows, switch to
   Recipes and back, rotate. The notice stays throughout; there is no close control.
4. Console.app, subsystem `com.homebar.HomeBar`, category `pantry`: exactly one
   `Pantry store failed op=open` line.
5. VoiceOver on (Settings → Accessibility, or Accessibility Inspector). Relaunch with the same
   arguments. Expect `Error. Your bar can't be saved. Marks you make now will be lost when the app
   closes.` spoken when the list appears.
6. Relaunch **without** `-simulatePantryFailure`: no notice. Marks made in step 3 are gone; marks
   from before step 1 are back.

### Android (PC)

1. `adb shell am force-stop com.homebar` (the store resolves once per process).
2. `adb shell am start -n com.homebar/.MainActivity --es simulatePantryFailure open --es startDestination ingredients`
3. Same checks as iOS steps 2–3.
4. `adb logcat -s HomeBarCatalog` (the tag `LogDiagnostics` uses): exactly one `Pantry store failed: open`.
5. TalkBack on; force-stop and relaunch as in steps 1–2; expect the announcement.
6. Force-stop and relaunch without the extra: no notice.

## 3. Write notice (User Story 2)

### iOS (Mac)

1. Launch with `-simulatePantryFailure write -startDestination ingredients`.
2. Tap any row. It returns to its previous state, and the write notice reads
   `Couldn't save your change to <that ingredient>. Try again.` below the list.
3. Wait: it disappears about ten seconds after the tap.
4. Tap a row, then within ten seconds tap another: the first notice disappears at the second tap,
   and the second notice names the second ingredient.
5. Turn *Owned only* on with something owned (from a normal launch), relaunch with `write`, unmark
   an owned row: it disappears, comes back, and the notice names it.
6. VoiceOver on: each failure speaks `Error. Couldn't save your change to <name>. Try again.`

### Android (PC)

Force-stop, then launch with `--es simulatePantryFailure write`. Same checks.

## 4. Fold and large text

- iPhone Duo simulator, **Open**: both notices sit on the leading side of the hinge; no text under
  it. Partially Open: not broken (owner's low priority). Closed: full width.
- Largest accessibility text size on both platforms: notices wrap, nothing truncates, and on
  Android the list still has room below the header.

## 5. Gate 6 screenshots

With the store notice showing (section 2, step 1/2), capture:

| Platform | Device | Width | File |
|---|---|---|---|
| iOS | iPhone 18 Pro | 402pt | `docs/screenshots/ios_iphone-18-pro_ingredient-list-store-notice-compact.png` |
| iOS | iPad Pro 13-inch (M5) | 1032pt | `docs/screenshots/ios_ipad-pro-13-m5_ingredient-list-store-notice-expanded.png` |
| Android | phone emulator | 411dp | `docs/screenshots/android_phone-emulator-411dp_ingredient-list-store-notice-compact.png` |
| Android | phone emulator, resized | 1333dp | `docs/screenshots/android_phone-emulator-1333dp_ingredient-list-store-notice-expanded.png` |

Add the four rows to `docs/screenshots/README.md`. The existing ingredient-list screenshots stay:
with a healthy store nothing on that screen changes.

If 005's scenario rendering has merged by then, render these from a scenario with a
`sessionOnly` store instead, and follow its file naming.
