# Implementation Plan: A New Look for Every Screen

**Branch**: `146-visual-design-spec` | **Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/021-visual-design/spec.md`

## Summary

Restyle both apps in four phases. Each phase is one stack that covers iOS and Android, and the app is
consistent after each: first the app's own colors, then the ingredient tiles, then every drink's look on
the recipe list and recipe screen, then loading and messages. A drink's look is catalog data, and both apps
work out its shades by one tested rule.

## Technical Context

**Language/Version**: Swift with SwiftUI; Kotlin with Compose

**Primary Dependencies**: TCA on iOS; Circuit and Material 3 on Android. None added

**Storage**: No stored data changes. The bundled catalog goes to format version 6

**Testing**: Swift Testing; JUnit with Robolectric; shared fixtures; the `make verify-*` checks

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with shared specs and fixtures

**Performance Goals**: Shades are worked out once per look, not on every redraw. No new catalog reads

**Constraints**: Offline; contrast in FR-022; nothing under a hinge; no string added or changed

**Scale/Scope**: Three screens and their states, 90 drinks, 11 glasses, 13 garnishes, 8 category icons

No open unknowns block the plan. Two things need a device and are listed in
[research.md](./research.md#still-to-check-on-a-device).

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. Each pull request updates the area specs it changes |
| II. One-way state | Pass. Views draw existing state, and no view gains state of its own |
| III. Native, with parity | Pass. Shared: the look, the shades rule and the column rule, each with a fixture. Not shared: bars, controls, control icons, shapes and drawing code. The glasses, garnishes and category icons look alike in both apps because they are pictures of the content, not chrome. Each app draws them in its own code |
| IV. Offline, sync-ready | Pass. No stored data changes |
| V. Tested at the state layer | Pass. Decoding, shades and columns are pure and tested on both platforms. No transition is added |
| VI. Reference slice | Pass. Phase 3 changes the catalog slice, so it updates `docs/reference-slice.md` |
| VII. Narrow and finished | Pass. Each phase reaches both platforms in the same pull requests |

## Area Specs This Changes

New rules get their ids when they are written.

| Phase | Area | Rules added | Rules changed |
|---|---|---|---|
| 1 | app-shell | The app's own colors in light and dark; contrast; no state by color alone | none |
| 1 | screenshots-and-ci | none | SCI-007, SCI-010, SCI-014, SCI-015, SCI-024, SCI-027 |
| 2 | pantry | The tile's category color, icon and owned fill | PAN-037 to PAN-040, PAN-042, PAN-065 |
| 2 | app-shell | none | SHL-027 |
| 3 | catalog-format | The look, its lists and faults; the default look; the shades rule; the build check | CAT-005, CAT-006, CAT-032, CAT-052, CAT-053 |
| 3 | recipes | The recipe header, ingredient rows and suggestion colors; what gives way at accessibility text sizes | REC-011, REC-018 |
| 4 | app-shell | none | none; the SHL-025 difference goes |
| 4 | recipes | An error always has a warning mark | REC-001 |
| 4 | pantry | An error always has a warning mark; messages clear of a hinge; `Clear filters` always reachable; controls shown while loading | PAN-013 |

No rule is removed. Area specs leave out visual design, so a new rule says only what a test can check. Colors,
sizes and corners stay in each app's theme. `specs/contracts/expectations.md` gains the new fixtures in phase 3,
and its loading text stops describing a spinner in phase 4.

## Project Structure

### Documentation (this feature)

```text
specs/021-visual-design/
├── spec.md
├── decisions.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/look.md, shades.md, design.md
├── design/                  # screens, starting values and asks
├── checklists/requirements.md
└── tasks.md                 # from /speckit-tasks
```

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── Theme/                                   # new: colors, type, sizes, contrast pairs
├── Drawing/                                 # new: drink drawing, category icons, message drawings
├── App/RootView.swift                       # root tint
├── App/Scenario/Scenario.swift              # appearance
├── Catalog/Look.swift, Shades.swift         # new
├── Catalog/CatalogClient.swift              # format 6
├── Catalog/RecipeCardView.swift, CatalogListView.swift, RecipeDetailView.swift
├── Catalog/RecipeDetailControls.swift, FavoriteViews.swift, CatalogStateViews.swift
└── Ingredients/IngredientGridPlan.swift, IngredientsView.swift, IngredientsStateViews.swift
ios/HomeBarScreenshots/ScreenshotRenderer.swift
ios/HomeBarTests/

android/app/src/main/kotlin/com/homebar/
├── theme/                                   # fixed schemes, tokens, contrast pairs
├── drawing/                                 # new: the same three kinds of drawing
├── catalog/Look.kt, Shades.kt               # new
├── catalog/CatalogRepository.kt, Recipe.kt  # format 6
├── catalog/CatalogUi.kt, RecipeDetailUi.kt, QuantityControl.kt, FavoriteButton.kt, CatalogStateUi.kt
└── ingredients/IngredientsUi.kt, IngredientsStateUi.kt
android/app/src/debug/kotlin/com/homebar/scenario/Scenario.kt
android/app/src/test/kotlin/com/homebar/

specs/data/iba/looks.json                    # new: the 90 looks
specs/contracts/fixtures/                    # look faults, v5-document, shade-cases; fold-cases changes
specs/contracts/screenshots/scenarios.json
scripts/convert-iba-catalog.py, verify-screenshot-scenarios.py
```

**Structure Decision**: stay in each platform's existing slices. Only the theme and the drawings are shared
between slices, so they get folders of their own.

## Delivery

Each phase is one stack, and the next one starts from `main` after it merges. Each pull request does one
piece on both platforms and closes its own sub-issue, made when the phase starts.

| Phase | Pull requests, in order | Covers |
|---|---|---|
| 1. The app's own colors (#207) | 1. Neutral and warning colors, with filled filters<br>2. Dark screenshots | FR-021, FR-028; User Story 5 begins |
| 2. Ingredient tiles (#208) | 1. Category colors, icons and the new tile<br>2. The column rule | FR-014 to FR-016; User Story 3 |
| 3. Every drink's look (#209) | 1. The look in the catalog<br>2. The shades rule<br>3. Glass and garnish drawings<br>4. The recipe list<br>5. The recipe screen | FR-001 to FR-013; User Stories 1 and 2 |
| 4. Loading and messages (#210) | 1. Message drawings and `Clear filters` (#202)<br>2. Placeholders | FR-017 to FR-020; User Story 4 |

FR-022 to FR-027 hold in every phase for what it changes: contrast tests for the pairs it adds, light and dark,
and accessibility text sizes.

- **A phase merges in one go.** Its pull requests merge back to back once all are approved. In phase 3 this
  matters most, because a tablet shows the list beside the recipe.
- **Nothing waits on design work.** Every [ask](./design/asks.md) the build needs was answered on 2026-12-27.
- **Two machines, one branch.** The iOS and Android halves are separate commits on the same branch, because
  each platform is built and rendered on its own machine.
- **Screenshots** are retaken in every pull request that changes a screen, as a commit of their own (SCI-037).
- **The look picker** (ask 14) waits for 017.

## Complexity Tracking

No violations.
