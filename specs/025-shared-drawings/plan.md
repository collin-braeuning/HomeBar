# Implementation Plan: One Drawings File for Both Apps

**Branch**: `247-shared-drawings` | **Date**: 2026-12-30 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/025-shared-drawings/spec.md`

## Summary

The shapes, positions and fixed colors in `Glasses`, `Garnishes` and `DrawingColors` on both platforms move to one
source file. A script makes the two copies the apps ship and works out the shapes that depend on a glass's size. Each
app reads its copy once and draws it as it does now.

## Technical Context

**Language/Version**: Swift and SwiftUI; Kotlin and Compose; Python 3 for the script

**Primary Dependencies**: None added

**Storage**: One more bundled, read-only file. Nothing of the person's changes

**Testing**: Swift Testing; JUnit with Robolectric; `make verify-drawings`

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with shared data files

**Performance Goals**: The file is read once; the recipe list scrolls as it does now

**Constraints**: Offline; no shared code; nothing looks different

**Scale/Scope**: 11 glasses, 13 garnishes, about 20 named colors

[research.md](./research.md) has the decisions, and
[contracts/drawings-file.md](./contracts/drawings-file.md) the format, which is also the data model.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. How things are drawn gets an area spec |
| II. One-way state | Pass. No state, action or event changes. The new channel can be replaced in tests |
| III. Native, with parity | Pass. The apps share data, not code, as they share the catalog. Each draws natively |
| IV. Offline, sync-ready | Pass. The file is bundled and read-only |
| V. Tested at the state layer | Pass. Both apps test reading the shipped file, each fault, and the report |
| VI. Reference slice | Pass. No slice changes |
| VII. Narrow and finished | Pass. Both apps are complete after each pull request |

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| drawings (new) | DRW-001 (the source and the two copies), DRW-002 (the version), DRW-003 (the grid and what a shape is), DRW-004 (paint), DRW-005 (a glass), DRW-006 (a garnish and its place), DRW-007 (behind and in front), DRW-008 (shapes sized by the script), DRW-009 (an unreadable file), DRW-010 (`make verify-drawings`) | none | none |
| catalog-format | none | CAT-062 | none |
| app-shell | none | SHL-016, SHL-037, SHL-038 | none |
| screenshots-and-ci | none | SCI-044 (the checks CI runs) and SCI-058 (what each check guards) | none |

`specs/areas/README.md` and `writing-an-area.md` list the new area. `specs/contracts/diagnostics.md` gains the
channel. 021's look contract gains a pointer.

## Project Structure

```text
specs/data/drawings.json               the source (new)
scripts/build-drawings.py              makes the copies; --check compares them (new)
Makefile, .github/workflows/tests.yml  make drawings, make verify-drawings
specs/areas/drawings.md                the new area
ios/HomeBar/Resources/drawings.json    made by the script (new)
ios/HomeBar/Sources/Drawing/           Drawings.swift (new, the reader); Glasses.swift and Garnishes.swift shrink
                                       to finding pieces; DrawingElement, DrinkDrawing, MessageDrawing
ios/HomeBar/Sources/Theme/             DrawingColors.swift keeps only the glass's mix
ios/HomeBar/Sources/Catalog/           DiagnosticsClient.swift, SharedCatalog.swift
android/app/src/main/assets/drawings.json
android/.../drawing/                   the same files in Kotlin
android/.../theme/DrawingColors.kt     keeps only the glass's mix
android/.../catalog/                   Diagnostics.kt, SharedCatalog.kt; HomeBarGraph.kt passes it the drawings
```

## Order of Work

| Pull request | What a person sees |
|---|---|
| 1. The file, its check and the glasses (#277) | Nothing changes |
| 2. The garnishes (#278) | Nothing changes |

They are a stack. Each covers both platforms. After pull request 1 the garnishes are still code, placed by the
`Glasses` files' numbers, so those numbers move in pull request 2.

## Complexity Tracking

No violations.
