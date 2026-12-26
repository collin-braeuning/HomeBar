# Tasks: IBA Catalog

**Input**: `/specs/010-iba-catalog/` (spec, plan, research, data-model, contracts/measures-iba.md,
data/*.json)

**Tests**: REQUIRED (Principle V).

## Format: `[ID] [P?] [Story] [Machine] Description`

[P] parallel; US1 browse IBA / US2 keep marks / US3 honest and licensed; [cloud] / [Mac] / [PC].

**Commit discipline**: spec edits are separate commits (Principle I). If the data files turn out
wrong while building (a mapping, a garnish), fix the data file in its own commit with the reason,
and update research R3/R4 to match.

**Baseline**: `010-iba-catalog` = `009-recipe-source` (#53) + spec commits. Merge, never rebase.
The code needs format 4 (#87) and the source line (#88) under it: this feature extends their
decoders and 008's formatter and unit fixture, and fills the source and its link.

---

## Phase 1: Setup

- [X] T001 [cloud] Bring the branch up to date with `origin/85-source-line` (last merged 2026-12-25),
  or with `main` once #53, #87 and #88 have merged. Confirm
  `.specify/feature.json` → `specs/010-iba-catalog`.
- [X] T002 [cloud] Version check: confirm both decoders and `verify-references.py` read version 4,
  so 5 is the next free number. If something else has taken 5, stop and ask.
- [X] T003 [cloud] Confirm the format 4 decoders, `MeasureFormatter`, the unit fixture, and
  `source` with its `url` and tappable line exist on the branch; if not, stop and ask. Run every cloud gate and record that they pass.

## Phase 2: Format and units (US1)

- [X] T004 [cloud] Fixtures: write `specs/contracts/fixtures/line-fields-iba.json` per the
  contract (*New*); write `v4-document.json` (*New*); move the 13 fixtures at
  `schemaVersion` 4 to 5 and change nothing else in them; leave `v1-`, `v2-` and
  `v3-document.json`, `unknown-schema-version.json` and `scenarios.json` alone; add the 27 cases the contract describes to
  `specs/contracts/fixtures/units/unit-cases.json`, set `unitContractVersion` to 2 there and in
  `specs/008-recipe-options/contracts/units.md` (`verify-unit-coverage` compares the two), folding the
  contract's new unit rules into `units.md`; and add the
  new fault table to `scripts/verify-rule-coverage.py`'s inputs. In
  `specs/contracts/expectations.md`, add both fixtures and bring its `amount` and `unit` fault rows
  in line with the contract. `scripts/verify-references.py` expects 5
  and accepts the new line shapes. Set both shipped `catalog.json` copies to version 5 and change nothing
  else in them: every version 4 line is a valid version 5 line.
- [X] T005 [P] [cloud] iOS decoder: `supportedSchemaVersion` becomes 5. `Recipe.swift` — `LineUnit` gains `drop, barspoon, teaspoon,
  tablespoon, shot, splash, pinch, top`; add the four predicates in data-model.md; the line holds
  `amountQuarters: Int?` (replacing 008's `amount: Int?`; update every use).
  `CatalogLineDecoder.swift` — accept a JSON number when `x * 4` is an integer (check exactly: decode
  as `Decimal` or compare `(x * 4).rounded() == x * 4` on the parsed `Double`, since every valid
  value is exact in binary), enforce the contract's combination table and
  its order for lines with several faults, report its field paths.
- [X] T006 [P] [cloud] Android decoder: the same, `SUPPORTED_SCHEMA_VERSION` included, in `Recipe.kt` / `CatalogRepository.kt`
  (`JsonPrimitive.doubleOrNull`, then the same exactness check).
- [X] T007 [P] [cloud] iOS formatter (`Units/MeasureFormatter.swift`): new shapes, quarters,
  half ml (one decimal, full stop), spoken forms; oz and parts on `h2 = amountQuarters / 2`
  for ml lines (ml amounts are always even quarters). Integer arithmetic only.
- [X] T008 [P] [cloud] Android formatter (`units/MeasureFormatter.kt`): the same.
- [X] T009 [P] [cloud] iOS tests: `CatalogLineDecoderTests.swift` covers `line-fields-iba.json`;
  `MeasureFormatterTests.swift` names every new case id (`verify-unit-coverage`). Inline documents
  move to version 5, `v4-document.json` is refused beside `v3-document.json`, and any inline case
  that version 5 newly accepts (half ml) moves from faulted to accepted.
- [X] T010 [P] [cloud] Android tests, the same: `CatalogRepositoryTest.kt`, `MeasureFormatterTest.kt`; the
  state-layer test naming `line-fields-iba.json` in `CatalogPresenterTest.kt` and iOS's in
  `CatalogFeatureTests.swift` (`verify-expectations` reads the fixture folder).

**Checkpoint**: every gate and both suites green, with the 24 current drinks at format 5. Existing unit
cases unchanged, and nothing changes on screen.

## Phase 3: Catalog (US1, US2)

- [X] T011 [cloud] [US1] Write `scripts/convert-iba-catalog.py` (stdlib only):
  1. `--extract --dataset <path>`: from a checkout of `https://github.com/rasmusab/iba-cocktails` at
     commit `9148d33`, write `data/iba-lines.json` from `iba-web/iba-cocktails-web.json` (shape in
     data-model.md; `optional` is true when `direction` contains "(optional)", ignoring case; never
     `method`, `garnish`, `direction` or `category`). Run once and commit the file with T012's
     notices. Every other mode except `--check-text` reads committed files only, with no network.
  2. Read `data/iba-lines.json`; NFC-normalise and trim every ingredient name.
  3. For each drink in `data/recipes.json` order (A to Z, never the dataset's order, O9): map each line through `data/ingredient-map.json` (drop
     `ingredient: null` lines); quantity → `amount` (`"22.5"` → 22.5, `"1/2"` → 0.5, `"6-8"` →
     6, the lower number, O11; `"few"` → 2 for `dash`, 3 for `drops`, O10); unit → `ml`, `dash`, `drop` (`drops`), `barspoon`
     (`bar spoon`), `teaspoon`, `tablespoon`, `shot`, `splash` (no amount), `pinch` (no amount),
     `top` (`top up`, `fill up`; no amount), count (`piece`); `"optional": true` when the
     extracted line is optional; the map's `preparation`.
  4. Append the drink's garnish lines from `data/garnish-lines.json`.
  5. Name and id from `data/recipes.json`; never read the dataset's `category`; descriptor and steps from
     `data/recipe-text.json`; `source` per FR-007; `updatedAt` from
     `data/recipe-text.json`, so reruns are identical;
     `deletedAt` and `ownerId` null.
  6. Ingredients from `data/ingredient-map.json`'s `ingredients`, in that order.
  7. Fail on: an unmapped name, an unknown unit, a quantity it can't encode, a garnish for a drink
     not in the dataset, a drink missing from `recipes.json` or `recipe-text.json`, a duplicate id.
  8. Set `schemaVersion` to 5. Write with the existing catalog's formatting (2-space indent, `ensure_ascii=False`, trailing
     newline). `--check` regenerates in memory and fails if either shipped copy differs.
  9. `--check-text --dataset <path>`: fail, naming the drink and the words, if a descriptor or step
     shares 8 or more consecutive words (ignoring case and punctuation) with any `method` or
     `garnish` in the dataset (FR-017). Run by hand in T014, not in CI, since it needs the dataset.
- [X] T012 [cloud] [US1] Licence: `THIRD_PARTY_NOTICES.md` at the repo root with the dataset name,
  URL, commit, and its `LICENSE` text verbatim (MIT, Copyright (c) 2023 Rasmus Bååth), and a line
  saying the recipes were adapted from it, then the non-affiliation sentence in FR-016. Put the
  same sentence in `README.md`. Copy the same text to
  `ios/HomeBar/Resources/ThirdPartyNotices.txt` and
  `android/app/src/main/assets/third-party-notices.txt`, and make `make verify-catalog` fail if the
  three copies differ.
- [X] T013 [cloud] [US1] Add
  `python3 scripts/convert-iba-catalog.py --check` to `make test` and the CI gate list.
- [X] T014 [cloud] [US1] Write `data/recipe-text.json`: a descriptor and steps for all 90 drinks,
  following research R6 (keep the 21 existing descriptors unless wrong for the IBA recipe; name
  the alternative in the five either-or drinks FR-008 lists; say when to add water where it was dropped; never paste
  or lightly reword the dataset's method, FR-017). This is the big authoring task; split it into three commits, A to Z, so
  each can be reviewed. Set its `updatedAt`. Run `--check-text` on each part and record the result in
  the PR.
- [X] T015 [cloud] [US1] Run the script; write both catalog copies; `make verify-catalog
  verify-references`; run `--check` twice.
- [X] T016 [cloud] [US1] 001 note: catalog size and no-search assumptions (spec commit, A28).

## Phase 4: Tests over the real catalog (US1, US2)

- [X] T017 [P] [cloud] [US1] iOS and Android: a test decoding each shipped catalog asserts 90
  recipes, 118 ingredients, zero skips, every source `IBA Official Cocktails`/`2023` with no
  collection and with the url in FR-007, and names in A to Z order as FR-007 defines it (SC-001);
  and that the notices file is in the app bundle (Android: assets) with the MIT notice and the
  non-affiliation line (US3 scenario 2).
- [X] T018 [P] [cloud] [US1] Spot-check tests (both platforms) on the shipped catalog: Old
  Fashioned, Last Word (oz and parts), Tuxedo, Mojito, as spec US1's acceptance scenarios state.
- [X] T019 [P] [cloud] [US2] Pantry carry-over (both platforms, store level): a pantry with all
  68 carried-over ids plus Tonic water; after loading the new catalog, 68 owned shown, Tonic water
  hidden and still stored, one orphan reported (SC-003, US2 scenario 2). The same for favorites: one
  on the Daiquiri still shows, one on the Gimlet's old id is ignored and still stored (FR-014).
- [X] T020 [P] [cloud] [US2] Owning Triple sec makes the Margarita, Cosmopolitan and Sidecar count
  that line as owned (both platforms, engine level against the shipped catalog).
- [X] T026 [cloud] [US1] iOS: update the existing tests that read the shipped catalog, right after
  T015. Known: `CatalogClientTests` (24 recipes, 76 ingredients), `MatchAccessibilityTests` and
  `CatalogUnitsTests` (`Martini` is now Dry Martini, with new amounts), `FavoritesAccessibilityTests`
  (Old Fashioned now has steps; test the no-steps case on an inline recipe). Also check
  `CatalogMatchTests`, `IngredientFilterTests` and `RecipePreferencesStoreTests`. Change expected
  values to the IBA's, never delete an assertion to pass.
- [X] T027 [P] [cloud] [US1] Android: the same. Known: `CatalogRepositoryTest` (24, 76),
  `MatchEngineTest` (the IBA Sidecar has no sugar rim; use the Lemon Drop Martini, which does),
  `AccessibilityGateTest` (Old Fashioned's steps). Also check `CatalogPresenterTest`,
  `IngredientListReachabilityTest` and `ScenarioContractTest`.

## Phase 5: Devices, performance, screenshots

- [ ] T021 [Mac] `make ios-project` (new resource), `make ios-test ios-test-turkish`; open five
  drinks by hand (Old Fashioned, Tuxedo, Mojito, Penicillin, Brandy Crusta) with VoiceOver. *Tests pass; the VoiceOver pass is still to do.*
- [ ] T022 [PC] `make android-test`; the same five with TalkBack. *Tests pass and the five were
  looked at on the emulator; the TalkBack pass is still to do.*
- [X] T023 [Mac] [PC] Re-render all recipe screenshots; check scenarios open the Old Fashioned,
  Dry Martini and Daiquiri, and the favorites scenario shows the Daiquiri and Negroni.
- [X] T024 [Mac] [PC] Remeasure 004 SC-002 on the 90-recipe catalog; record in research R7. If it
  misses 16 ms, stop and ask before changing the engine.
- [X] T025 [cloud] Spec commit: update anything implementation changed (gate 4); tick the
  checklist.

## Dependencies

T002 confirms the version. T004 before T005–T010. T011 after T005/T006 (the catalog has to
decode). T017–T020, T026 and T027 after T015, in the same PR.

**Pull requests**, one issue each, stacked in this order. Each is green on its own.

| Part | Tasks |
|---|---|
| 1 (#97) | this spec |
| 2 (#98) | T001–T010: format 5 and the new measures |
| 3 (#99) | T011, T012: conversion script, extracted lines, notices |
| 4 (#100) | T014: descriptors and steps |
| 5 (#101) | T013, T015, T017–T027: the 90 drinks, tests, screenshots, timing |

Phase 5 last.

## After review (2026-12-25)

- T028 Split Brandy, Cointreau, Pernod and Gold rum into ingredients of their own (A25, FR-005): the
  map, the steps of the nine drinks involved, both catalog copies and the counts in both platforms'
  tests. T020's drinks become the Margarita, White Lady and Sidecar, since the Cosmopolitan lists
  Cointreau, and a test checks that owning Triple sec leaves the Cosmopolitan missing Cointreau.
