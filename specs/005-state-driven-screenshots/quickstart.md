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

## 6. Refresh from CI, in the cloud (FR-010, FR-011, FR-013, SC-004, SC-005)

In a session with only `gh` and repository access, on a pushed branch whose CI run finished:

```sh
make screenshots-pull
git status docs/screenshots
```

Expected: changed and new rendered PNGs, removed PNGs for deleted scenarios, an updated
`manifest.json` whose `commit` equals `git rev-parse HEAD`, and no change to any `ios_iphone-duo_*`
file. Then make a commit without pushing and run it again: it refuses, because `HEAD` has no run.

## 7. The report never fails the build (FR-012)

Push a change that shifts a screen's spacing. Expected: the `screenshot-report` job passes and its
summary lists the affected files as "would change".

## 8. Debug launch (User Story 3, FR-014, FR-015)

```sh
xcrun simctl launch booted com.homebar.HomeBar -scenario recipe-detail
adb shell am start -S -n com.homebar/.MainActivity --es scenario recipe-detail
```

Expected: both open on the Old Fashioned. Then launch with `ingredient-list-owned`, quit, launch
with no argument, and confirm the device's own pantry is unchanged. A release build launched with
`-scenario` starts normally.
