# Implementation Plan: Recipe Source

**Branch**: `009-recipe-source` (stacked on `008-recipe-options`, PR #51) | **Date**: 2026-12-24 |
**Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/009-recipe-source/spec.md`

## Summary

One required field on every catalog recipe, and one line on recipe detail.

- **Catalog** (US2): each recipe gains a `source` object (`name`, optional `edition`, optional
  `collection`), part of 008's format v3, or v4 if 008's v3 code has already merged (research
  R4). Both decoders report four new recipe-level faults; one new fixture; every v3 fixture's
  recipes gain a source. `verify-references.py` gains four cross-recipe checks. Both shipped
  copies get `"source": { "name": "HomeBar" }` on all 24 recipes.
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

**Scale/Scope**: 24 recipes. No new source files. About 6 source files and 4 test files touched
across both platforms; 2 catalog files; 13 fixtures gain `source`, 1 new; 3 Python scripts
changed, 1 new.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-checked after Phase 1 design: still passes. Checked
against constitution v4.0.0.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, three clarify runs, plan, research, data model, two contracts, quickstart and tasks under `specs/009-recipe-source/`; spec commits precede code. 001's provenance assumption and 008's v3 contract get notes pointing here (A20). | Pass |
| **II. Unidirectional state flow** | The source is part of the `Recipe` value already in detail state; the formatter is pure; the view renders strings it is given. No new effect. | Pass |
| **III. Platform-native with contract parity** | One contract for the wire shape and faults (with fixtures on both platforms), one for copy (formatter cases on both, fixed string checked by `verify-copy`). Native text styles on each. | Pass |
| **IV. Offline-first, sync-ready** | Catalog stays bundled and read-only; nothing fetched; no user data. | Pass |
| **V. Tested at the state layer** | Decoder fixture tests and formatter tests on both platforms; a detail state test that the selected recipe carries its source. | Pass |
| **VI. Reference slice** | No new slice; follows the catalog decoder's existing field pattern. | Pass |
| **VII. Ship narrow and finished** | Both platforms in one PR; accessibility (one spoken element), large text (wraps) and two-pane covered. | Pass |
| **Contract changes** — bump `schemaVersion`, both decoders and fixtures in one milestone | Joins 008's 2 → 3 bump in the same milestone, or bumps 3 → 4 if 008's v3 is already on `main` (T002). Both decoders and every fixture change together. No persisted shape. | Pass |
| Gate 1 transitions tested | No new transitions; decoding and formatting tested. | Pass |
| Gate 2 match fixtures | Unaffected; still pass. | Pass |
| Gate 3 both platforms | Yes. | Pass |
| Gate 4 spec reflects behaviour | Quickstart; spec updated if implementation finds a gap. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | Old Fashioned detail re-rendered on both platforms (research R6). | Pass (needs Mac and PC) |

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
│   ├── catalog-format-v3-source.md      # amends 008's v3
│   └── copy.md
├── checklists/requirements.md
├── decisions.md
└── tasks.md

specs/001-recipe-catalog-browsing/spec.md                   # note on the provenance assumption
specs/008-recipe-options/contracts/catalog-format-v3.md     # note pointing to the amendment
specs/contracts/fixtures/*.json                             # every v3 fixture gains source (T005)
specs/contracts/fixtures/source-fields.json                 # new (T006)
```

### Source Code (repository root)

```text
ios/HomeBar/Resources/catalog.json                    # source on every recipe
ios/HomeBar/Sources/
├── Catalog/Recipe.swift                              # RecipeSource, displayText, spokenText
├── Catalog/CatalogClient.swift                       # decode source, four faults
├── Catalog/RecipeDetailView.swift                    # last element: source line
└── Ingredients/Copy.swift                            # Copy.Source.label
ios/HomeBarTests/
├── CatalogClientTests.swift                          # source-fields.json, shipped catalog, and a
│                                                     #   RecipeSource suite for the four copy.md cases (*)
└── CatalogFeatureTests.swift                         # source-fields.json state test; detail carries the source

android/app/src/main/assets/catalog.json              # source on every recipe
android/app/src/main/kotlin/com/homebar/catalog/
├── Recipe.kt                                         # RecipeSource, displayText, spokenText
├── CatalogRepository.kt                              # decode source, four faults
└── RecipeDetailUi.kt                                 # last element: source line
android/app/src/main/res/values/strings.xml           # recipe_detail_source_label
android/app/src/test/kotlin/com/homebar/catalog/
├── CatalogRepositoryTest.kt                          # source-fields.json, shipped catalog
├── RecipeSourceTest.kt                               # new: the four copy.md cases
├── CatalogPresenterTest.kt                           # source-fields.json state test
└── RecipeDetailPresenterTest.kt                      # detail state carries the source

scripts/
├── add-recipe-source.py                              # new, one-off: adds source to both copies
├── verify-references.py                              # four source checks
├── verify-rule-coverage.py                           # + catalog-format-v3-source.md table
└── verify-copy.py                                    # + 009 copy.md
```

(*) A new Swift test file would also need `make ios-project` on the Mac to join the test target,
so the four formatter cases go in `CatalogClientTests.swift` as their own `@Suite` (A17).
Gradle picks up new Kotlin files by folder, so Android gets its own `RecipeSourceTest.kt`.

**Structure Decision**: existing layout; no new app source files on either platform (A17).

## Merge order and expected conflicts

| PR | Relation | Expected conflict |
|---|---|---|
| #51 `008-recipe-options` | Base of this branch; defines v3 | Fixtures and `CatalogClient`/`CatalogRepository`: this feature's edits sit beside 008's. If both are implemented on one branch, do 008's format commits first, then this |
| #31 `004-match-ui` | Base of #51 | `RecipeDetailView`/`RecipeDetailUi`: the source line goes after whatever is last |
| #50 IBA catalog | Depends on this | Sets real sources on every recipe |
| #24 `001-us3-two-pane` | Detail pane | None; the line is inside the detail content |

## Complexity Tracking

None.
