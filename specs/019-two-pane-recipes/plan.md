# Implementation Plan: The Recipe List Beside a Recipe

**Branch**: `142-two-pane-spec` | **Date**: 2026-12-26 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/019-two-pane-recipes/spec.md`

## Summary

Show the recipe list and the selected recipe side by side when the window allows, using each platform's
own list-and-detail container, which also keeps the panes clear of a hinge. The selection stays in the
state layer. The recipe-unavailable state goes, because a selection limited to loaded recipes can't
reach it.

## Technical Context

**Language/Version**: Swift with SwiftUI; Kotlin 2.4.21 with Compose

**Primary Dependencies**: iOS: TCA, `NavigationSplitView`. Android: Circuit 0.40.0, and new
`androidx.compose.material3.adaptive:adaptive` and `adaptive-layout` 1.3.0, versioned by the Compose BOM

**Storage**: None added. Android saves the selected id with the Activity

**Testing**: Swift Testing with `TestStore`; `presenterTestOf` with Turbine; Robolectric for Compose

**Target Platform**: iOS 27.1 and later; Android at the current minimum

**Project Type**: Two native apps with shared specs and fixtures

**Performance Goals**: No new catalog reads. Selecting a recipe shows it with no loading state

**Constraints**: Offline; nothing under a hinge; no layout decision from device identity

**Scale/Scope**: One destination on each platform, 90 recipes

No open unknowns block the design. The iOS container passed a trial build
([R7](./research.md#r7-the-ios-trial)). Three things still need a device and are listed in
[research.md](./research.md#to-prove-on-a-device).

## Constitution Check

*Checked against 4.1.0 before research and again after design. The one conflict is resolved by 4.2.0
(#174, PR #175), which hasn't merged yet.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. Area specs change in the pull requests that change behaviour |
| II. One-way state | Pass. The view reports the pane count and the state layer decides; the Android scaffold's navigator isn't used |
| III. Native, with parity | **Conflict on iOS until 4.2.0 merges.** 4.1.0 names `ArrangementView`; this plan uses `NavigationSplitView`. Everything else passes. See Complexity Tracking |
| IV. Offline, sync-ready | Pass. No stored data changes |
| V. Tested at the state layer | Pass. Every row of the [transitions](./data-model.md#transitions) is tested on both platforms |
| VI. Reference slice | Pass. The catalog is the reference slice, so `docs/reference-slice.md` is updated |
| VII. Narrow and finished | Pass. Android and iOS panes merge together |

**Gate**: iOS pane work (#145) must not start until the amendment has merged.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| recipes | Two panes, prompt, selected card, focus, clear of the hinge; ids assigned when written | REC-026, REC-027, REC-028, REC-030, REC-040, REC-045, REC-051 | REC-059; REC-054 if FR-017 allows |
| app-shell | none | SHL-006, SHL-010, SHL-012, SHL-017, SHL-034; the SHL-025 difference narrows to the ingredient list | none |
| screenshots-and-ci | none | none; its "Not built yet" entry goes | none |

`specs/contracts/expectations.md` drops the recipe-unavailable state.

## Project Structure

### Documentation (this feature)

```text
specs/019-two-pane-recipes/
├── spec.md
├── decisions.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md             # from /speckit-tasks
```

No `contracts/` folder: the prompt's strings go straight into the recipes area spec, and the message
rule reuses `specs/contracts/fixtures/fold-cases.json` unchanged.

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── App/RootView.swift                       # hosts the split view
├── Catalog/CatalogFeature.swift             # pane count, focus request
├── Catalog/CatalogFeature+Preferences.swift # filter closes a hidden recipe
├── Catalog/CatalogSplitView.swift           # new: the two columns
├── Catalog/CatalogListView.swift            # loses its NavigationStack; selected card
├── Catalog/CatalogStateViews.swift          # prompt; messages clear of a hinge
├── Catalog/MessagePlacement.swift           # new: which side of a hinge
└── Ingredients/Copy.swift                   # prompt strings
ios/HomeBarTests/

android/app/src/main/kotlin/com/homebar/
├── HomeBarGraph.kt                          # RecipeDetailScreen removed
├── catalog/CatalogPresenter.kt              # owns the open recipe
├── catalog/CatalogScreen.kt                 # state gains the open recipe
├── catalog/CatalogUi.kt                     # the scaffold; selected card
├── catalog/CatalogStateUi.kt                # prompt; messages; RecipeUnavailable removed
├── catalog/MessagePlacement.kt              # new: which side of a hinge
├── catalog/RecipeDetailUi.kt                # drawn from the catalog's state
└── catalog/RecipeDetailPresenter.kt, RecipeDetailScreen.kt  # removed
android/app/src/main/res/values/strings.xml
android/app/src/test/kotlin/com/homebar/
```

**Structure Decision**: stay inside each platform's existing catalog slice.

## Delivery

| Order | What | Issue |
|---|---|---|
| 1 | Constitution amendment 4.2.0, alone (PR #175) | #174 |
| 2 | Spec, plan and tasks. Replaces PR #24 | #142 |
| 3 | On both platforms: pane count, filter and focus rules in state, and messages clear of the hinge | #143 |
| 4 | Android panes, prompt and selected card; the recipe-unavailable state removed | #144 |
| 5 | iOS panes, prompt and selected card; screenshots; area specs finished; FR-017 | #145 |

4 and 5 reach `main` in one merge, so it never has two panes on one platform or area specs that don't
match: #145's pull request targets #144's branch and merges into it first, then #144's merges to `main`.
GitHub closes issues only on a merge to `main`, so #144's description closes #144, #145, #7 and #8. The prompt's copy enters the area
spec in 5, when both platforms have it, so `verify-copy` passes at every step.

## Complexity Tracking

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| iOS uses `NavigationSplitView`, where Principle III names `ArrangementView` | Selection, collapse to one pane and navigation bars, which `ArrangementView` lacks (research R1) | `ArrangementView` drops the recipe on an iPad in portrait and needs hand-built compact navigation. Resolved by amending the constitution (PR #175) before iOS pane work, not by an exception |
