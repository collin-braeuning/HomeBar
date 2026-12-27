# Implementation Plan: Screen Reader Parity

**Branch**: `181-screen-reader-parity-spec` | **Date**: 2026-12-27 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/020-screen-reader-parity/spec.md`

## Summary

iOS posts an announcement when an empty, nothing-visible or error message appears, with a priority that
matches Android's polite and assertive live regions. Android groups its category chips under a spoken
label, and joins a card's spoken ingredients with the system's list formatter. The category control's
label becomes `Filter by category` on both platforms.

## Technical Context

**Language/Version**: Swift with SwiftUI; Kotlin with Compose

**Primary Dependencies**: iOS: `AccessibilityNotification.Announcement` with an announcement priority.
Android: `android.icu.text.ListFormatter` and Compose semantics. Nothing new is added

**Storage**: N/A

**Testing**: Swift Testing against the hosted accessibility tree (`MatchAccessibilityTests.read`);
Robolectric with Compose semantics; plain unit tests for the joined list

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with shared specs

**Performance Goals**: None beyond today's

**Constraints**: Offline; no visible change

**Scale/Scope**: Four full-screen message views and one label on iOS; one row and one label on Android

No open unknowns. What only a person with a screen reader can confirm is in
[quickstart.md](./quickstart.md#by-ear).

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. Each pull request updates the area rules it changes |
| II. One-way state | Pass. Views announce what state already shows, as the narrowing text and favorites note do. No new state |
| III. Native, with parity | Pass. The same outcome through each platform's own mechanism |
| IV. Offline, sync-ready | Not affected |
| V. Tested at the state layer | Pass. No transition changes; the views' output is tested on both platforms |
| VI. Reference slice | Pass. No new slice |
| VII. Narrow and finished | Pass. Each pull request leaves its rules met on both platforms |

Gate 6: no screen changes appearance, so no screenshot is retaken.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| app-shell | none | SHL-034, and its difference goes | none |
| pantry | none | PAN-018, PAN-029, and their differences go | none |
| recipes | none | REC-020, and its difference goes | none |

## Project Structure

### Documentation (this feature)

```text
specs/020-screen-reader-parity/
├── spec.md
├── plan.md
├── research.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md             # from /speckit-tasks
```

No `data-model.md` or `contracts/`: no data, state or shared contract changes.

### Source Code (repository root)

```text
ios/HomeBar/Sources/
├── App/ScreenAnnouncement.swift              # new: text, priority, the poster, the modifier
├── Catalog/CatalogStateViews.swift           # empty and error announce
├── Ingredients/Copy.swift                    # the category label
├── Ingredients/IngredientsStateViews.swift   # empty, error, nothing-visible announce
└── Ingredients/IngredientsView.swift         # narrowing text uses the same poster
ios/HomeBarTests/StateAnnouncementTests.swift # new
ios/HomeBarTests/MatchAccessibilityTests.swift # the category label

android/app/src/main/kotlin/com/homebar/
├── catalog/CatalogUi.kt                      # the joined list
├── catalog/SpokenList.kt                     # new: the system list format, in the app's language
└── ingredients/IngredientsUi.kt              # the labelled group
android/app/src/main/res/values/strings.xml   # the category label
android/app/src/test/kotlin/com/homebar/
├── catalog/SpokenListTest.kt                 # new
└── ui/AccessibilityGateTest.kt
```

**Structure Decision**: stay in the existing slices. The iOS poster is shared by two of them, so it sits
in `App/`.

## Delivery

| Order | What | Issue | Base |
|---|---|---|---|
| 1 | Spec, plan and tasks | #181 | `145-ios-two-panes` (PR #180) |
| 2 | Android: card list and category group; both platforms: the category label; REC-020 and PAN-029 | #182 | #181's branch |
| 3 | iOS: announcements; SHL-034 and PAN-018 | #183 | #182's branch |

The iOS label ships with the Android one because `make verify-copy` fails unless both platforms have the
string in the Copy section.

Any of them can merge after the one before it. GitHub closes issues only on a merge to `main`, so each
pull request names its own issue and the last also closes #168.
