# Quickstart: State-Driven Screenshots

**Feature**: [spec.md](spec.md) | **Plan**: [plan.md](plan.md)

How to prove the feature works once it is built. Each section names the spec requirement it
validates.

## 1. The contract is valid (FR-008)

Anywhere with Python 3:

```sh
make verify-screenshot-scenarios
```

Expected: `Scenarios: 15 scenarios, 20 images per platform, 40 in total.` Then break it on
purpose and confirm each failure names the scenario:

- Change `openRecipe` in `recipe-detail` to a random UUID → fails, naming `recipe-detail` and the id.
- Duplicate the `recipe-list` entry → fails on the duplicate id and file name.
- Add `"ownedonly": true` to a filters block → fails on the unknown key.

## 2. Android renders with no emulator (FR-009, SC-001)

On the Windows PC (`gradlew.bat`) or any machine with the Android SDK, with no emulator or device
attached:

```sh
make android-screenshots
```

Expected: 20 PNGs in `.build/screenshots/android/`, names per the schema, plus
`manifest-android.json`. Open `android_1333dp_ingredient-list-expanded.png`: four columns and the
expanded navigation. Open `android_411dp_recipe-list-compact-loading.png`: the loading state.
Open `android_411dp_ingredient-list-compact-search-empty.png` and
`android_411dp_ingredient-list-compact-bar-empty.png`: "No matches" and "Your bar is empty", each
with its own body text, and neither is "No ingredients yet" (spec US1 scenario 6).

## 3. iOS renders without launching the app (FR-009, SC-001)

On the Mac, without launching or touching the app yourself (it runs only as the test host):

```sh
make ios-screenshots          # hosts on iPhone 18 Pro by default
```

Expected: 20 PNGs in `.build/screenshots/ios/` plus `manifest-ios.json`. Open
`ios_1032pt_ingredient-list-expanded.png`: three columns, expanded navigation. Open the
`ios_402pt_ingredient-list-compact-search-empty.png` and `…-bar-empty.png` pair and check them as
in §2.

## 4. Determinism (SC-003)

Run either render twice and compare:

```sh
make android-screenshots && cp -r .build/screenshots/android /tmp/a1
make android-screenshots && diff -r /tmp/a1 .build/screenshots/android && echo identical
```

## 5. A new scenario needs no platform code (SC-002)

Add to `scenarios.json`:

```json
{ "id": "ingredient-list-garnish", "screen": "ingredient-list", "variant": "garnish",
  "destination": "ingredients", "filters": { "categories": ["garnish"] }, "sizes": ["compact"] }
```

Run both renders. Expected: `*_ingredient-list-compact-garnish.png` on each platform showing only
garnishes, with no file outside `specs/contracts/screenshots/` changed (`git status`).

## 6. Refresh one platform locally (FR-010, FR-011, FR-013, SC-005, SC-006)

On the machine that rendered it, after §2 or §3:

```sh
make screenshots-copy                          # every platform with a render in .build/screenshots
python -I scripts\copy-screenshots.py android  # Windows, without make
git status docs/screenshots
```

Expected: changed and new rendered PNGs for that platform only, removed PNGs for its deleted
scenarios, and `manifest.json` with that platform's entry rewritten (`commit` equal to
`git rev-parse HEAD`, `host` naming this machine) and the other platform's entry unchanged. No
`ios_iphone-duo_*` file changes. Then delete one PNG from `.build/screenshots/<platform>/` and run
it again: it refuses, names the missing file, and copies nothing.

## 7. Nothing fails the build on a pixel difference (FR-012)

Change a screen's spacing, render, copy and push. Expected: CI passes, and the pull request's
diff of `docs/screenshots/` shows the affected images as changed.

## 8. Debug launch (User Story 3, FR-014, FR-015)

```sh
xcrun simctl launch booted com.homebar.HomeBar -scenario recipe-detail
adb shell am start -S -n com.homebar/.MainActivity --es scenario recipe-detail
```

Expected: both open on the Old Fashioned. Then launch with `ingredient-list-marked`, quit, launch
with no argument, and confirm the device's own pantry is unchanged. A release build launched with
`-scenario` starts normally.

## 9. Filters after load (FR-018, SC-007, SC-008)

**Contract check.** `make verify-screenshot-scenarios` passes with `Scenarios: 15 scenarios, 20
images per platform, 40 in total.` Then, on a scratch copy of `scenarios.json`, each of these must
fail and name the scenario: `"filtersApplied": "afterLoad"` on a scenario with no `filters`; on one
whose filters are `{}` or `{ "query": "", "categories": [], "ownedOnly": false }`; on one with
`"catalog": "pending"`; `"filtersApplied": "later"`; and `"schemaVersion": 1` or `3`.

**State layer (SC-008).** `make ios-test` and, on the PC,
`gradlew.bat :app:testDebugUnitTest --tests "com.homebar.scenario.*"`. The loader suites apply
`ingredient-list-category` after load and compare it with the same filter given initially.

**Evidence (SC-007), on the Mac.**

```sh
git switch -c scratch/sc-007            # never pushed
git revert --no-commit ffdbc6a 231424e ea154dd
make ios-screenshots
cp .build/screenshots/ios/ios_402pt_ingredient-list-compact-category.png /tmp/without-fix.png
git revert --abort 2>/dev/null || git reset --hard HEAD
git switch - && git branch -D scratch/sc-007
make ios-screenshots
cp .build/screenshots/ios/ios_402pt_ingredient-list-compact-category.png /tmp/with-fix.png
```

Expected: `without-fix.png` shows empty space above the search field where the large "Ingredients"
title belongs; `with-fix.png` shows the title directly above the search field and the "Showing N
of M" banner below it. Both go to `docs/evidence/005-sc-007/` (R16). If `without-fix.png` shows no
gap, stop: SC-007 fails and the owner decides what happens next.
