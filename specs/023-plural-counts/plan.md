# Implementation Plan: A Count Above 1 Is Plural

**Branch**: `263-plural-counts` | **Date**: 2026-12-29 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/023-plural-counts/spec.md`

## Summary

Extend one rule, UNT-023, so that a recipe's count above 1 is made plural unless it already ends in "s". Each
app changes the one place that joins a line's words. The shared fixture gains six cases, and the unit contract
goes to version 4. A shared list of approved plurals catches a word the rule gets wrong.

## Technical Context

**Language/Version**: Swift; Kotlin

**Primary Dependencies**: None added

**Storage**: N/A

**Testing**: The shared unit fixture, run by Swift Testing and JUnit; `make verify-unit-coverage`

**Target Platform**: iOS 27.1 and later; Android API 31 and later

**Project Type**: Two native apps with shared specs and fixtures

**Performance Goals**: None. The check reads one letter of a line

**Constraints**: No line of the 90 drinks may change. English only

**Scale/Scope**: One rule, one function on each platform, six fixture cases, one list

Nothing is unknown.

## Constitution Check

*Checked against 4.2.0 before research and again after design.*

| Principle | Result |
|---|---|
| I. Spec-governed | Pass. UNT-023 changes in the same pull request |
| II. One-way state | Pass. The formatter is pure, and no state changes |
| III. Native, with parity | Pass. One contract version and one fixture for both platforms, in one pull request |
| IV. Offline, sync-ready | Pass. Nothing is stored |
| V. Tested at the state layer | Pass. The fixture covers the rule on both platforms. No transition changes |
| VI. Reference slice | Pass. No slice changes shape |
| VII. Narrow and finished | Pass. Both platforms, one pull request |

Merge gate 6 needs no screenshots, because no line on screen changes.

## Area Specs This Changes

| Area | Rules added | Rules changed | Rules removed |
|------|-------------|---------------|---------------|
| units | UNT-031 | UNT-023; UNT-028 (its example's version); `unitContractVersion` 4; the shared fixtures table and case counts | none |

## The Rule

UNT-023 becomes:

> A line that is a count has the last word of its text made plural: the last word of the preparation when there
> is one, otherwise the last word of the ingredient's name. When the catalog amount is 1, that happens only when
> `n` is greater than 1 (`1 Sugar cube`, `2 Sugar cubes`, `2 Egg whites`). When the catalog amount is above 1,
> it happens at every `n`, unless the word already ends in "s", in either case (`3 Cocktail cherries`, and
> `6 Mint leaves` as the catalog writes it). No other line's words change: dashes, drops, shots and spoons take
> their plural from UNT-014.

Today's list of the shipped lines the rule affects stays, for the amounts of 1.

## The New Cases

| Id | Line | `n` | Reads |
|---|---|---|---|
| `count-above-1-plural-name` | 3 of `Cocktail cherry` | 1 | `3 Cocktail cherries` |
| `count-above-1-plural-name-times-2` | 3 of `Cocktail cherry` | 2 | `6 Cocktail cherries` |
| `count-above-1-plural-preparation` | 2 of `Lime`, `wedge` | 1 | `2 Lime wedges` |
| `count-above-1-plural-preparation-times-2` | 2 of `Lime`, `wedge` | 2 | `4 Lime wedges` |
| `count-above-1-ends-in-s` | 6 of `Mint`, `leaves`; 3 of `Coffee beans`; 2 of `COFFEE BEANS` | 1 | `6 Mint leaves`; `3 Coffee beans`; `2 COFFEE BEANS` |
| `count-of-1-ends-in-s` | 1 of `Glass` | 2 | `2 Glasses` |

Spoken text is the same as shown. `quantity-no-plural-when-written-plural` already covers an ending in "s" at 2
drinks; its description says "a count written above 1 keeps its words", which becomes "a word that already ends
in s stays as written". Its result doesn't change.

## The Approved Plurals

UNT-031, new:

> `specs/contracts/fixtures/units/shipped-plurals.json` lists, A to Z, every plural UNT-023 makes from the
> shipped catalog: the name and preparation of each count line whose words change at 1 or 2 drinks, as changed.
> Both platforms' shipped-catalog tests fail unless the plurals they make are exactly that list. A plural is
> added only after someone has read it.

```json
{ "plurals": ["Egg whites", "Limes", "Sugar cubes"] }
```

022 adds `Cocktail cherries` and `Fresh ginger slices`.

## Design

- `MeasureFormatter.pluralizes` stops being a yes or no about the amount alone. It is replaced, on both
  platforms, by a function that takes the joined text, the line and the quantity, and returns the text with
  its plural when UNT-023 asks for one. `plural` (UNT-024) doesn't change.
- `joined` on iOS and `joinLine` on Android call it, so shown and spoken lines, cards and the recipe screen all
  follow (FR-004).
- **Alternative**: make `plural` itself leave a final "s" alone. Rejected: a count of 1 of a word such as
  `glass` must still give `glasses` (FR-002).

There is no research, data model or contracts file: nothing was unknown, no data changes, and the contract is
UNT-023.

## Project Structure

```text
specs/023-plural-counts/                       spec.md, plan.md, quickstart.md, tasks.md, checklists/
specs/areas/units.md                           UNT-023, version, fixture table, History
specs/contracts/fixtures/units/unit-cases.json version 4, 69 cases
specs/contracts/fixtures/units/shipped-plurals.json  the approved plurals (new)
ios/HomeBar/Sources/Units/MeasureFormatter.swift
ios/HomeBar/Sources/Catalog/RecipeCardView.swift
ios/HomeBarTests/MeasureFormatterTests.swift, ShippedCatalogTests.swift
android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt
android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt
android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt, catalog/ShippedCatalogTest.kt
```

**Structure Decision**: No new files in either app.

## Complexity Tracking

No violations.
