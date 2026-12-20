# Quickstart: Platform-Native UI Components

**Phase 1 output** | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

How to show this feature works, cheapest evidence first. Mechanical checks fail fastest, and a
failing gate makes the manual passes meaningless.

> **Machines.** Gates and code edits run anywhere (the cloud included). iOS builds, tests,
> previews and screenshots need the Mac (Xcode, simulator). Android tests, previews and
> screenshots need the PC (Android SDK, emulator). If 005 has merged, the eight gate 6 images
> are rendered in CI and pulled from any session (research R11).

## Prerequisites

- PR #17 (filtering) merged to `main`; PR #18 retargeted to `main`; this planning PR merged into
  `003-ui-components`.
- A baseline before any code: the test counts from `make ios-test` (Mac) and `make android-test`
  (PC) on the branch head, written into the PR description. SC-002 is "no assertion changed",
  and a count is how a reviewer sees that nothing was deleted to get there.

## 1 — The gates

```bash
make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy
python3 scripts/verify-commit-order.py origin/main    # gate 7, once #18 targets main
make ios-test            # Mac
make ios-test-turkish    # Mac
make android-test        # PC
```

**Expected**: all pass, with every pre-existing test unchanged (`git diff --stat <baseline>
-- ios/HomeBarTests android/app/src/test` shows only **added** files). `verify-copy` reports no
missing string: the copy stays in `Copy.swift`, `CatalogStateViews.swift` and `strings.xml`.

## 2 — One definition each (FR-001, SC-001)

```bash
# Each component is defined exactly once per platform
grep -rn "struct RecipeCard\b\|struct IngredientRow\b\|struct StateMessage\b" ios/HomeBar/Sources
grep -rn "fun RecipeCard(\|fun IngredientRow(\|fun StateMessage(" android/app/src/main/kotlin
# Nothing else draws a card, row or message surface
grep -rn "CenteredMessage\|RecipeCardView\|IngredientRowView\|IngredientsStateMessage" ios android
grep -rn "RoundedRectangle(cornerRadius" ios/HomeBar/Sources | grep -v DesignSystem
grep -rn "Card(\|ElevatedCard(" android/app/src/main/kotlin | grep -v ui/components
# Components never read posture, fold or window-size APIs (FR-007)
grep -rn "reservedRegions\|onHingeChange\|DeviceHingeContext\|horizontalSizeClass" ios/HomeBar/Sources/DesignSystem
grep -rn "FoldingFeature\|WindowInfoTracker\|WindowSizeClass\|currentWindowAdaptiveInfo\|LocalConfiguration" android/app/src/main/kotlin/com/homebar/ui/components
# No new dependency (FR-015)
git diff <baseline> -- ios/project.yml android/gradle/libs.versions.toml android/app/build.gradle.kts
```

**Expected**: three definitions per platform in the first two; nothing in any of the rest.

## 3 — Semantics and non-colour cues (FR-002, FR-005, FR-014)

Covered by the new tests, which run in step 1:

- iOS `RecipeCardTests`, `IngredientRowTests`, `StateMessageTests`, `TokenContrastTests`.
- Android `RecipeCardTest`, `IngredientRowTest`, `StateMessageTest` (Robolectric) and
  `TokenContrastTest` (JVM).
- Unchanged: `AccessibilityGateTest` (Android), `IngredientsFeatureTests` label tests (iOS).

## 4 — Previews (FR-013)

Open `ios/HomeBar/Sources/DesignSystem/ComponentCatalog.swift` in Xcode's canvas and
`android/app/src/main/kotlin/com/homebar/ui/components/ComponentCatalogPreviews.kt` in Android
Studio. Each shows every component in every state at the default and the largest text size, in
light and dark, and once right-to-left.

**Expected**: at the largest text size nothing is truncated or clipped (SC-004); the selected card
and the owned row are identifiable in every preview; right-to-left previews mirror (indicator and
text swap sides).

## 5 — The running app, both platforms

For each platform, with the shipped catalog:

1. Recipe list: every recipe is a card; press and hold one (pressed state shows); release (the
   recipe opens, as before). Back returns to the same scroll position (001 FR-009).
2. Ingredient list: mark one owned (filled indicator and tonal fill appear at once); mark it not
   owned. Filter to "Owned only" with nothing owned (empty-bar message with `Clear filters`);
   search for `zzz` (no-matches message). Tap `Clear filters` in each: it must be visible and
   work (the Android check in contracts/components.md).
3. Turn on VoiceOver / TalkBack and repeat 1–2: every card, row and message reads exactly as before.
4. Set the largest text size; repeat 1–2 (SC-004).
5. Turn on dark mode, then increased contrast (iOS) / high-contrast text (Android): states stay
   distinguishable (FR-010).
6. Turn on Reduce Motion (iOS) / Remove animations (Android): press a card; nothing scales or
   animates (FR-011; research R6 is the Android check).
7. Android only: the recipe-unavailable message is not reachable from the running app (an
   unknown `startRecipe` id is ignored by `CatalogPresenter`). It is checked by its preview and by
   the existing `AccessibilityGateTest` cases, which render `RecipeDetailScreen.State.Unavailable`.
8. The empty and unreadable catalogs: use the `not-json.json` / `empty-catalog.json` fixtures
   through 005's scenarios if merged; otherwise they are covered by previews and tests only.

## 6 — Greyscale (SC-003)

On the committed screenshots, view each in greyscale (on the Mac, Preview → Tools → Adjust
Color → Saturation to 0) and check that the owned rows in the ingredient-list images are
identifiable without colour. The selected card can only be checked once #7 exists.

## 7 — One token, every instance (SC-006)

Change `cardShape` (iOS) / `cardShape` (Android) to a visibly different value, open the previews,
see every card change, and revert. Nothing is committed.

## 8 — Screenshots (merge gate 6)

Follow research R11: either `make screenshots-pull` after CI renders the head commit (005 merged),
or device captures on the Mac and PC. Then the six iPhone Duo images on the Mac. Update the
capture record in `docs/screenshots/README.md` with the commit.
