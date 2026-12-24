# Implementation Plan: Keep a Choice That Can't Be Saved

**Branch**: `79-keep-unsaved-choice` (stacked on `70-favorites`) | **Date**: 2026-12-24 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/011-keep-unsaved-choice/spec.md`

## Summary

008 shows a choice at once, saves it, and puts the old value back if the save fails. This feature
removes the last step. Each platform already tracks which choices are still being saved so that an
older value can't overwrite them. A failed choice now stays in that same tracking until a later save
of the same thing succeeds, so nothing new has to be remembered or stored.

## Technical Context

**Language/Version**: Swift 6 on iOS, Kotlin on Android

**Primary Dependencies**: The Composable Architecture; Circuit. No new dependency

**Storage**: SwiftData and Room, unchanged. No new field, record or schema version

**Testing**: Swift Testing with `TestStore`; JUnit with Turbine

**Target Platform**: iOS 27.1 and later; Android as today

**Project Type**: Two native mobile apps with shared specs

**Performance Goals**: None beyond 008: a choice shows in the same frame

**Constraints**: No network code. A failure is logged once, with no user data

**Scale/Scope**: One app source file changes behavior on each platform, plus their tests

## Constitution Check

| Principle | Result |
|---|---|
| I. Spec-driven | Pass. This spec precedes the merge, and 008's documents are amended in the same PR. |
| II. Unidirectional state | Pass. The unsaved choice is state on iOS, and part of what the repository emits on Android. |
| III. Contract parity | Pass. One rule for both, in 008's `recipe-preferences.md` (Observe, "A choice whose write failed"). Nothing under `specs/contracts/` changes, so no version bump. |
| IV. Offline-first, sync-ready | Pass. Saves stay local, and the four sync fields are untouched. A record's `updatedAt` moves only when a save succeeds. |
| V. State-layer tests | Pass. Every changed transition is tested on both platforms (tasks T004 to T009). |
| VI. Reference slice | Pass. No new slice or file. |
| VII. Narrow and finished | Pass. Both platforms ship in one PR. |

Merge gate 6 (screenshots): no screen looks different, so none are retaken.

Checked again after the design below: no change.

## Project Structure

### Documentation (this feature)

```text
specs/011-keep-unsaved-choice/
├── spec.md
├── decisions.md
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md
```

There is no `contracts/` folder: the contract is 008's `recipe-preferences.md`, amended in place.

### Source Code (repository root)

```text
ios/HomeBar/Sources/Catalog/
├── CatalogFeature.swift                 # `unsaved` replaces the two "before write" fields
└── CatalogFeature+Preferences.swift     # no revert; emissions skip what is unsaved
ios/HomeBarTests/
├── CatalogUnitsTests.swift
└── CatalogFavoritesTests.swift

android/app/src/main/kotlin/com/homebar/preferences/
├── RecipePreferencesRepository.kt       # a failed change stays in `pending`
└── ObserveRecipePreferences.kt          # comment only
android/app/src/test/kotlin/com/homebar/
├── preferences/RecipePreferencesEmissionTest.kt
└── catalog/{RecipeDetailPresenterTest,CatalogPresenterTest}.kt
```

**Structure Decision**: The rule lives where each platform already guards choices in flight: the
reducer on iOS, the repository on Android (008 A29). See [research.md](./research.md) R1.
