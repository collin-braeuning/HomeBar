# Implementation Plan: Recipe Source

**Branch**: `009-recipe-source` (based on `main`) | **Date**: 2026-12-24 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/009-recipe-source/spec.md`

## Summary

One optional field on a catalog recipe, set on every shipped one, and one line on recipe detail.

- **Catalog** (US2): each recipe gains a `source` object (`name`, optional `edition`, optional
  `collection`). That makes the catalog **format 4** (research R4). Both decoders report four new
  recipe-level faults; two new fixtures; every v3 fixture moves to v4 and its recipes gain a
  source. `verify-references.py` gains four source checks. Both shipped copies move to
  `schemaVersion` 4 with `"source": { "name": "HomeBar" }` on all 24 recipes.
- **Display** (US1): a pure formatter per platform builds the visible and spoken text from the
  source; recipe detail shows it as its last element in secondary footnote style.

What doesn't change: the list, rows and cards, matching, units, favorites, the pantry and its
store, the shared catalog load, diagnostics channels.

## Technical Context

**Language/Version**: Swift 6.0 (strict concurrency, warnings as errors); Kotlin with
`allWarningsAsErrors`

**Primary Dependencies**: iOS — The Composable Architecture 1.27.0, SwiftUI. Android — Circuit,
Jetpack Compose with Material 3, kotlinx.serialization (`JsonObject` reading, as today). **No new
library.**

**Storage**: Bundled catalog only (read-only JSON). No store change, no migration.

**Testing**: iOS — Swift Testing + TCA `TestStore` (`make ios-test`, Mac). Android — JUnit4,
Circuit presenter tests (`make android-test`, PC). Shared catalog fixtures in
`specs/contracts/fixtures/`. Python gates in `scripts/`.

**Target Platform**: iOS 27.1+; Android (existing minSdk)

**Project Type**: mobile-app, two native codebases with contract parity

**Performance Goals**: none new; one small object decoded per recipe.

**Constraints**: In the shipped catalog nothing changes but one new line per detail (SC-005). The
two catalog copies stay byte-identical.

**Scale/Scope**: 24 recipes. No new source files. About 7 source files touched across both
platforms, plus the test files listed below; 2 catalog files; 12 fixtures move to v4, 11 of them
gaining `source` (`empty-catalog.json` has no recipes), 2 new; 3 Python scripts changed, 1 new.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design: still passes. Checked
against constitution v4.0.1.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, three clarify runs, plan, research, data model, two contracts, quickstart and tasks under `specs/009-recipe-source/`; spec commits precede code. 001's provenance assumption and 008's v3 contract get notes pointing here (A20). | Pass |
| **II. Unidirectional state flow** | The source is part of the `Recipe` value already in detail state; the formatter is pure; the view renders strings it is given. No new effect. | Pass |
| **III. Platform-native with contract parity** | One contract for the wire shape and faults (with fixtures on both platforms), one for copy (formatter cases on both, fixed string checked by `verify-copy`). Native text styles on each. | Pass |
| **IV. Offline-first, sync-ready** | Catalog stays bundled and read-only; nothing fetched; no user data. | Pass |
| **V. Tested at the state layer** | Decoder fixture tests and formatter tests on both platforms; a detail state test that the selected recipe carries its source; accessibility tests that the line is last, one element, and absent from cards. | Pass |
| **VI. Reference slice** | No new slice; follows the catalog decoder's existing field pattern. | Pass |
| **VII. Ship narrow and finished** | Two implementation PRs, each complete on both platforms (*Pull requests* below); accessibility (one spoken element), large text (wraps) and two-pane covered. | Pass |
| **Contract changes** — bump `schemaVersion`, both decoders and fixtures in one milestone | Bumps 3 → 4. Both decoders, every fixture and both shipped copies change in one PR. No persisted shape. | Pass |
| Gate 1 transitions tested | No new transitions; decoding and formatting tested. | Pass |
| Gate 2 match fixtures | Unaffected; still pass. | Pass |
| Gate 3 both platforms | Yes. | Pass |
| Gate 4 spec reflects behaviour | Quickstart; spec updated if implementation finds a gap. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | All four recipe-detail scenarios re-rendered on both platforms, plus the iPhone Duo detail shots (research R6). | Pass (needs Mac and PC) |

No violations; Complexity Tracking is empty.

## Project Structure

### Documentation (this feature)

```text
specs/009-recipe-source/
├── spec.md
├── plan.md                              # this file
├── research.md                          # R1–R6
├── data-model.md
├── quickstart.md
├── contracts/
│   ├── catalog-format-v4.md             # supersedes 008's v3
│   └── copy.md
├── checklists/requirements.md
├── decisions.md
└── tasks.md

specs/001-recipe-catalog-browsing/spec.md                   # note on the provenance assumption
specs/008-recipe-options/contracts/catalog-format-v3.md     # note pointing to the amendment
specs/contracts/fixtures/*.json                             # every v3 fixture moves to v4 with source (T005)
specs/contracts/fixtures/source-fields.json                 # new (T006)
specs/contracts/fixtures/v3-document.json                   # new, refused (T006)
specs/contracts/expectations.md                             # rows, field paths, order, assistive tech (T006)
```

### Source Code (repository root)

```text
ios/HomeBar/Resources/catalog.json                    # schemaVersion 4, source on every recipe
ios/HomeBar/Sources/
├── Catalog/Recipe.swift                              # RecipeSource, displayText, spokenText
├── Catalog/CatalogClient.swift                       # decode source, four faults
├── Catalog/RecipeDetailView.swift                    # last element: source line
└── Ingredients/Copy.swift                            # Copy.Source.label
ios/HomeBarTests/
├── CatalogClientTests.swift                          # source-fields.json, shipped catalog, and a
│                                                     #   RecipeSource suite for the four copy.md cases (*)
├── CatalogLineDecoderTests.swift                     # inline document moves to v4 with source
├── MatchEngineTests.swift                            # builds Recipe values: add a source
├── CatalogFeatureTests.swift                         # source-fields and v3-document state tests; detail carries the source
└── MatchAccessibilityTests.swift                     # builds Recipe values; source line last, one element, not on cards

android/app/src/main/assets/catalog.json              # schemaVersion 4, source on every recipe
android/app/src/main/kotlin/com/homebar/catalog/
├── Recipe.kt                                         # RecipeSource, displayText, spokenText
├── CatalogRepository.kt                              # decode source, four faults
└── RecipeDetailUi.kt                                 # last element: source line
android/app/src/main/res/values/strings.xml           # recipe_detail_source_label
android/app/src/test/kotlin/com/homebar/catalog/
├── CatalogRepositoryTest.kt                          # source-fields.json, shipped catalog; inline document to v4
├── RecipeSourceTest.kt                               # new: the four copy.md cases
├── CatalogPresenterTest.kt                           # source-fields and v3-document state tests
└── RecipeDetailPresenterTest.kt                      # detail state carries the source; inline document to v4
android/app/src/test/kotlin/com/homebar/
├── TopLevelNavigationTest.kt                         # inline document to v4 with source
├── ingredients/IngredientsPresenterTest.kt           # inline document to v4 (it has no recipes)
├── match/MatchEngineTest.kt                          # builds Recipe values: add a source
└── ui/                                               # CatalogListPositionTest builds Recipe values;
                                                      #   AccessibilityGateTest also gains the source line tests

scripts/
├── add-recipe-source.py                              # new, one-off: schemaVersion 4 and source
├── verify-references.py                              # expects v4; four source checks; optional path argument
├── verify-rule-coverage.py                           # + catalog-format-v4.md table
└── verify-copy.py                                    # + 009 copy.md
```

(*) A new Swift test file would also need `make ios-project` on the Mac to join the test target,
so the four formatter cases go in `CatalogClientTests.swift` as their own `@Suite` (A17).
Gradle picks up new Kotlin files by folder, so Android gets its own `RecipeSourceTest.kt`.

**Structure Decision**: existing layout; no new app source files on either platform (A17).

## Pull requests

Three, stacked, each with its own issue so each can be read line by line (decision A21):

| PR | Contents | Tasks |
|---|---|---|
| Spec (#53) | These documents | None |
| Format 4 | Gates, fixtures, decoders, shipped catalog and their tests, on both platforms. Nothing on screen changes | T001–T011 |
| Source line | Formatter, copy, view, accessibility tests and screenshots, on both platforms | T012–T023 |

## Related work

| Item | Relation | Expected conflict |
|---|---|---|
| #50 IBA catalog (PR #55, `010-iba-catalog`) | Depends on this; sets real sources on every recipe | Its plan amends v3. It has to build on v4 and take the next version |
| #24 `001-us3-two-pane` | Detail pane | None; the line is inside the detail content |

## Complexity Tracking

None.
