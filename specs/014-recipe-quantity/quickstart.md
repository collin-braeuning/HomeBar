# Quickstart: checking 014 by hand

Run after the implementation PR builds. Commands are the repo's Makefile targets.

## Gates (cloud)

```sh
make verify-catalog verify-references verify-expectations verify-match-coverage \
     verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios
```

## Tests

- Mac: `make ios-test` (and `make ios-test-turkish`, which reruns everything under a Turkish
  locale; the formatter must not change there).
- PC: `make android-test` (on Windows, `gradlew.bat :app:testDebugUnitTest` inside `android/`).
- Both: `make lint`.

## By hand, phone (iPhone 18 Pro simulator / phone emulator)

1. Open the Daiquiri (oz). Quantity shows `1` with the decrease button unavailable. Lines:
   `2 oz`, `¾ oz`, `2 barspoons`.
2. Press increase: `4 oz`, `1½ oz`, `4 barspoons`. Press until 4: `8 oz`, `3 oz`, `8 barspoons`; increase is
   unavailable.
3. Choose parts: `12 parts`, `4 parts`, `8 barspoons`; quantity still 4. Choose ml: `240 ml`,
   `80 ml`, `8 barspoons`.
4. Rotate to landscape: quantity still 4, and the ingredients and steps now sit side by side.
5. Back, then reopen the Daiquiri: quantity 1, unit still ml. The list's cards never changed.
6. Open the Old Fashioned, quantity 2: `3 oz Bourbon` (in oz), `2 Sugar cubes`,
   `4 dashes Angostura bitters`, `Orange slice (Optional)`.
7. Largest text size: the quantity moves below the unit control; nothing is cut off.
8. VoiceOver / TalkBack: the control reads `Quantity`, the buttons `Decrease quantity, 2 drinks`
   and `Increase quantity, 2 drinks`; pressing one announces the new value; a line reads
   `3 ounces Bourbon`; every ingredient is read before the first step.

## By hand, wide (iPad 13-inch, Android expanded window 2000×1200 at 240 dpi)

1. Dry Martini: name, descriptor and status across the top; ingredients with controls on the left,
   steps on the right; the unit control no wider than its three options.
2. Canchanchara at quantity 2: the water step says `per drink`.
3. iPhone Duo partially open (`docs/screenshots/README.md` has the command, with `RECIPE_ID`): the hinge runs between ingredients and steps,
   with no text beneath it.

## Screenshots

- Mac: `make ios-screenshots` then `make screenshots-copy PLATFORM=ios`; `make ios-screenshots-duo`.
- PC: `make android-screenshots` then `make screenshots-copy PLATFORM=android`.
