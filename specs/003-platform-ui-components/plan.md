# Implementation Plan: Platform-Native UI Components

**Branch**: `003-ui-components` (planned on `003-ui-components-plan`) | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/003-platform-ui-components/spec.md`

## Summary

Turn the three repeated pieces of UI — the recipe card, the ingredient row and the full-screen
state message — into one named component each per platform, styled in that platform's idiom
(grouped and inset on iOS, Material 3 tonal and elevated on Android), reading every colour, shape,
spacing and text role from one token file per platform. Nothing a person reads or hears changes:
every string, label, action and announcement is passed in by the existing feature code, and every
existing test passes unchanged (FR-002).

The technical approach is deliberately small: six new source files and one test file per component
per platform, the existing screens reduced to calling them, no new dependency, no new state, no
contract change. The work that needs care is elsewhere: keeping Android's semantics chain identical
(research R7), asserting semantics on iOS without a view-inspection library (R3), two iOS colours
that fail the spec's contrast rule today (R5), and landing beside #7, 004 and 005, which touch the
same screens (R12).

## Technical Context

**Language/Version**: Swift 6 (`SWIFT_STRICT_CONCURRENCY: complete`, warnings as errors) · Kotlin
2.4.21 (`allWarningsAsErrors`)

**Primary Dependencies**: SwiftUI, The Composable Architecture 1.27.0 (unchanged) · Jetpack Compose
BOM 2026.12.00, Material 3, `material-icons-core` 1.7.8 (BOM-pinned, already a dependency), Circuit
0.40.0 (unchanged). **No new dependency** (FR-015).

**Storage**: N/A. Nothing persisted; no schema change ([data-model.md](./data-model.md)).

**Testing**: Swift Testing (iOS), asserting each component's `Presentation` value and token
contrast; JUnit4 + Robolectric 4.15.1 + Compose UI test (Android), asserting the live semantics
tree and token contrast. Existing suites unchanged, including Android's `AccessibilityGateTest`.

**Target Platform**: iOS 27.1+ (iPhone, iPad, iPhone Duo) · Android API 31+, compiled against 37.2

**Project Type**: Two independent native mobile apps sharing a specification, not a codebase

**Performance Goals**: No measurable change. The recipe list is ~24 cards and the ingredient grid
~60–80 rows; components add no work per frame beyond today's views.

**Constraints**: No change to content, copy, order, labels, actions or announcements. No fixed
heights or line limits. No reading of window size or fold geometry inside a component. No custom
animation; the only added motion (iOS press scale) is suppressed under Reduce Motion.

**Scale/Scope**: 3 components × 2 platforms; 2 token files; 7 full-screen messages (6 on iOS);
2 screens visibly touched (recipe list, ingredient list) plus Android's recipe-unavailable message.

## Constitution Check

*GATE: evaluated against constitution v3.0.0 before Phase 0 and re-checked after Phase 1.*

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS** | Spec and its three clarify sessions are committed in spec-only commits before any code. Implementation continues on `003-ui-components` (PR #18), so the PR carries spec, plan and code in that order (gate 7). |
| II — Unidirectional State Flow | **PASS** | Components are stateless: they render inputs and call back. `isSelected` and `isOwned` come from state the reducers/presenters already own. The only interaction state is the system's pressed state inside `ButtonStyle` / Compose `Indication`, which the state layer never owned (same footing as scroll position, 002 R10). |
| III — Platform-Native With Contract Parity | **PASS** | Tokens per platform, never shared; chrome differs by design (FR-003). Components never read posture or fold geometry (FR-007); the ingredient grid's fold logic is untouched. Behavioural parity is carried by [contracts/components.md](./contracts/components.md). |
| IV — Offline-First, Sync-Ready Data | **N/A** | No data. |
| V — Behavior Tested At The State Layer | **PASS** | No new state transition, so no new reducer/presenter test is owed; the existing ones must pass unchanged. FR-014 adds semantics and contrast assertions. No snapshot tests (not required, not added). |
| VI — Reference Slice Convention | **PASS, with a required update** | A shared component layer is a new pattern outside both slices. Recorded in `docs/reference-slice.md` (task T040), not by a constitution change. |
| VII — Ship Narrow And Finished | **PASS** | Three components only (Collin's default 1); both platforms in one PR; empty and error states, accessibility and screenshots at both sizes are the feature. |

**Merge gates.** 1: no new transitions; existing tests pass. 2: match fixtures untouched. 3: both
platforms in one PR. 4: spec reflects what is built (update it first if implementation disagrees).
5: deviation from the reference slice documented (R1). 6: recipe list and ingredient list at both
sizes, both platforms, plus the six Duo images of those screens (R11). 7: spec commits precede code
commits; merge with a merge commit.

**Agent conduct.** The three earlier defaults and this run's product calls are listed in
[decisions.md](./decisions.md). Two colour changes on iOS (R5) are product calls made because the
spec's FR-010 cannot be met with today's colours; the alternative is a spec amendment, which is
Collin's.

**Post-design re-check (after Phase 1)**: unchanged. No contract under `specs/contracts/` changes,
so the contract-change rule does not apply. No constitution change is proposed.

## Project Structure

### Documentation (this feature)

```text
specs/003-platform-ui-components/
├── spec.md              # Feature spec, with 2026-12-17 defaults and 2026-12-20 clarifications
├── plan.md              # This file
├── research.md          # R1–R12
├── data-model.md        # Component inputs and derived values (no persisted data)
├── quickstart.md        # How to show it works
├── contracts/
│   ├── components.md    # The three components: inputs, states, semantics
│   └── tokens.md        # Token names, per-platform values, contrast pairs
├── decisions.md         # Every call, owner and agent, for review
├── checklists/
│   └── requirements.md
└── tasks.md             # Ordered tasks with exact files and machine tags
```

### Source Code (repository root)

```text
ios/
├── HomeBar/Sources/
│   ├── DesignSystem/                     # NEW — shared components (research R1)
│   │   ├── HomeBarTokens.swift
│   │   ├── PressFeedbackStyle.swift
│   │   ├── RecipeCard.swift
│   │   ├── IngredientRow.swift
│   │   ├── StateMessage.swift
│   │   └── ComponentCatalog.swift        # #Previews only (FR-013)
│   ├── Catalog/
│   │   ├── CatalogListView.swift         # CHANGED — calls RecipeCard; RecipeCardView removed
│   │   └── CatalogStateViews.swift       # CHANGED — wrappers call StateMessage; CenteredMessage removed
│   └── Ingredients/
│       ├── IngredientsView.swift         # CHANGED — calls IngredientRow; IngredientRowView removed
│       └── IngredientsStateViews.swift   # CHANGED — wrappers call StateMessage; CenteredMessage removed
├── HomeBarTests/
│   ├── RecipeCardTests.swift             # NEW
│   ├── IngredientRowTests.swift          # NEW
│   ├── StateMessageTests.swift           # NEW
│   └── TokenContrastTests.swift          # NEW
└── HomeBar.xcodeproj/project.pbxproj     # REGENERATED by `make ios-project` (Mac)

android/app/src/
├── main/kotlin/com/homebar/
│   ├── theme/HomeBarTokens.kt            # NEW
│   ├── ui/components/                    # NEW — shared components (research R1)
│   │   ├── RecipeCard.kt
│   │   ├── IngredientRow.kt
│   │   ├── StateMessage.kt
│   │   └── ComponentCatalogPreviews.kt   # @Previews only (FR-013)
│   ├── catalog/CatalogUi.kt              # CHANGED — calls RecipeCard; private RecipeCard removed
│   ├── catalog/CatalogStateUi.kt         # CHANGED — wrappers call StateMessage; private StateMessage removed
│   ├── ingredients/IngredientsUi.kt      # CHANGED — calls IngredientRow from ui.components
│   └── ingredients/IngredientsStateUi.kt # CHANGED — wrappers call StateMessage; IngredientsStateMessage removed
└── test/kotlin/com/homebar/
    ├── theme/TokenContrastTest.kt        # NEW (plain JVM)
    └── ui/components/
        ├── RecipeCardTest.kt             # NEW (Robolectric)
        ├── IngredientRowTest.kt          # NEW (Robolectric)
        └── StateMessageTest.kt           # NEW (Robolectric)

docs/
├── reference-slice.md                    # CHANGED — "Shared components" section
└── screenshots/                          # REFRESHED — 8 gate 6 images + 6 Duo images (R11)
```

**Structure Decision**: Two native apps, unchanged. The one new structural element is a shared
component folder per platform (`DesignSystem/` on iOS, `ui/components/` plus `theme/HomeBarTokens.kt`
on Android), justified in research R1 and recorded in the reference slice.

**Files that must keep their public names** (tests call them; FR-002): iOS
`RecipeIngredientLine.displayText(in:)`, `Recipe.accessibilityLabel(in:)` (stay in
`CatalogListView.swift`), `Ingredient.accessibilityLabel(owned:)`; Android
`RecipeIngredientLine.displayText` (stays in `CatalogUi.kt`), `Catalog`, `Ingredients`,
`RecipeDetail`, `foldGridPlan`, `foldCells`, `INGREDIENT_GRID_SPACING`, `ingredientGridCells`,
`HomeBarTheme`.

## Order of work

1. **Prerequisites**: #17 merged; #18 retargeted to `main`; this PR merged into `003-ui-components`.
   Recommended but not required: #7 (`001-us3-two-pane`) merged first (R12).
2. **Foundational**: tokens, press style, contrast tests (both platforms). The contrast tests are
   written before the components so the two known iOS failures (R5) show up as a test, not a
   surprise.
3. **US1** recipe card → **US2** ingredient row → **US3** state message, each finished on both
   platforms before the next (they share only the tokens, so US2/US3 could run in parallel).
4. **Polish**: previews, reference slice, gates, screenshots.

## Complexity Tracking

No constitution violations. Nothing to justify.
