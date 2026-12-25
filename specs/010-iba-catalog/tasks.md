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

- [ ] T001 [cloud] Merge `origin/85-source-line` (or `main` if #53, #87 and #88 have merged). Confirm
  `.specify/feature.json` → `specs/010-iba-catalog`.
- [ ] T002 [cloud] Version check: confirm both decoders and `verify-references.py` read version 4,
  so 5 is the next free number. If something else has taken 5, stop and ask.
- [ ] T003 [cloud] Confirm the format 4 decoders, `MeasureFormatter`, the unit fixture, and
  `source` with its `url` and tappable line exist on the branch; if not, stop and ask. Run every cloud gate and record that they pass.

## Phase 2: Format and units (US1)

- [ ] T004 [cloud] Fixtures: write `specs/contracts/fixtures/line-fields-iba.json` per the
  contract (*New*); write `v4-document.json` (*New*); move the 13 fixtures at
  `schemaVersion` 4 to 5 and change nothing else in them; leave `v1-`, `v2-` and
  `v3-document.json`, `unknown-schema-version.json` and `scenarios.json` alone; add the 15 cases in the contract's table to
  `specs/contracts/fixtures/units/unit-cases.json`, set `unitContractVersion` to 2, and add the
  new fault table to `scripts/verify-rule-coverage.py`'s inputs. In
  `specs/contracts/expectations.md`, add both fixtures and bring its `amount` and `unit` fault rows
  in line with the contract, with a new `amountMax` row. `scripts/verify-references.py` expects 5.
- [ ] T005 [P] [cloud] iOS decoder: `supportedSchemaVersion` becomes 5. `Recipe.swift` — `LineUnit` gains `drop, barspoon, teaspoon,
  tablespoon, shot, splash, pinch, top`; add the four predicates in data-model.md; the line holds
  `amountQuarters: Int?` (replacing 008's `amount: Int?`; update every use) and `amountMax: Int?`.
  `CatalogClient.swift` — accept a JSON number when `x * 4` is an integer (check exactly: decode
  as `Decimal` or compare `(x * 4).rounded() == x * 4` on the parsed `Double`, since every valid
  value is exact in binary), enforce the contract's combination table, report its field paths.
- [ ] T006 [P] [cloud] Android decoder: the same, `SUPPORTED_SCHEMA_VERSION` included, in `Recipe.kt` / `CatalogRepository.kt`
  (`JsonPrimitive.doubleOrNull`, then the same exactness check).
- [ ] T007 [P] [cloud] iOS formatter (`Units/MeasureFormatter.swift`): new shapes, quarters,
  ranges, half ml (one decimal, full stop), spoken forms; oz and parts on `h2 = amountQuarters / 2`
  for ml lines (ml amounts are always even quarters). Integer arithmetic only.
- [ ] T008 [P] [cloud] Android formatter (`units/MeasureFormatter.kt`): the same.
- [ ] T009 [P] [cloud] iOS tests: `CatalogClientTests.swift` covers `line-fields-iba.json`;
  `MeasureFormatterTests.swift` names every new case id (`verify-unit-coverage`). Inline documents
  move to version 5, `v4-document.json` is refused beside `v3-document.json`, and any inline case
  that version 5 newly accepts (half ml, a dash with no amount) moves from faulted to accepted.
- [ ] T010 [P] [cloud] Android tests, the same: `CatalogRepositoryTest.kt`, `MeasureFormatterTest.kt`; the
  state-layer test naming `line-fields-iba.json` in `CatalogPresenterTest.kt` and iOS's in
  `CatalogFeatureTests.swift` (`verify-expectations` reads the fixture folder).

**Checkpoint**: cloud gates green; existing unit cases unchanged.

## Phase 3: Catalog (US1, US2)

- [ ] T011 [cloud] [US1] Write `scripts/convert-iba-catalog.py` (stdlib only):
  1. Fetch `https://github.com/rasmusab/iba-cocktails` at commit `9148d33` into a temporary
     directory (`git clone` then `git checkout`), or take `--dataset <path>`.
  2. Read `iba-web/iba-cocktails-web.json`; NFC-normalise and trim every ingredient name.
  3. For each drink in `data/recipes.json` order (A to Z, never the dataset's order, O9): map each line through `data/ingredient-map.json` (drop
     `ingredient: null` lines); quantity → `amount` (`"22.5"` → 22.5, `"1/2"` → 0.5, `"6-8"` →
     6 + `amountMax` 8, `"few"` → no amount); unit → `ml`, `dash`, `drop` (`drops`), `barspoon`
     (`bar spoon`), `teaspoon`, `tablespoon`, `shot`, `splash` (no amount), `pinch` (no amount),
     `top` (`top up`, `fill up`; no amount), count (`piece`); `"optional": true` when the
     `direction` contains "(optional)" case-insensitively; the map's `preparation`.
  4. Append the drink's garnish lines from `data/garnish-lines.json`.
  5. Name and id from `data/recipes.json`; never read the dataset's `category`; descriptor and steps from
     `data/recipe-text.json`; `source` per FR-007; `updatedAt` the conversion date given as
     `--date` (default the date the catalog was last generated, so reruns are identical);
     `deletedAt` and `ownerId` null.
  6. Ingredients from `data/ingredient-map.json`'s `ingredients`, in that order.
  7. Fail on: an unmapped name, an unknown unit, a quantity it can't encode, a garnish for a drink
     not in the dataset, a drink missing from `recipes.json` or `recipe-text.json`, a duplicate id.
  8. Set `schemaVersion` to 5. Write with the existing catalog's formatting (2-space indent, `ensure_ascii=False`, trailing
     newline). `--check` regenerates in memory and fails if either shipped copy differs.
- [ ] T012 [cloud] [US1] Licence: `THIRD_PARTY_NOTICES.md` at the repo root with the dataset name,
  URL, commit, and its `LICENSE` text verbatim (MIT, Copyright (c) 2023 Rasmus Bååth), and a line
  saying the recipes were adapted from it, then the non-affiliation sentence in FR-016. Put the
  same sentence in `README.md`. Copy the same text to
  `ios/HomeBar/Resources/ThirdPartyNotices.txt` and
  `android/app/src/main/assets/third-party-notices.txt`.
- [ ] T013 [cloud] [US1] `scripts/verify-references.py`: accept the new line shapes (keep it
  content-neutral; it doesn't check which source a recipe names). Add
  `python3 scripts/convert-iba-catalog.py --check` to `make test` and the CI gate list.
- [ ] T014 [cloud] [US1] Write `data/recipe-text.json`: a descriptor and steps for all 90 drinks,
  following research R6 (keep the 21 existing descriptors unless wrong for the IBA recipe; name
  the alternative in either-or drinks; say when to add water where it was dropped; never paste
  or lightly reword the dataset's method, FR-017). This is the big authoring task; split it into three commits, A to Z, so
  each can be reviewed.
- [ ] T015 [cloud] [US1] Run the script; write both catalog copies; `make verify-catalog
  verify-references`; run `--check` twice.
- [ ] T016 [cloud] [US1] 001 note: catalog size and no-search assumptions (spec commit, A28).

## Phase 4: Tests over the real catalog (US1, US2)

- [ ] T017 [P] [cloud] [US1] iOS and Android: a test decoding each shipped catalog asserts 90
  recipes, 114 ingredients, zero skips, every source `IBA Official Cocktails`/`2023` with no
  collection and with the url in FR-007, and names in A to Z order (SC-001).
- [ ] T018 [P] [cloud] [US1] Spot-check tests (both platforms) on the shipped catalog: Old
  Fashioned, Last Word (oz and parts), Tuxedo, Mojito, as spec US1's acceptance scenarios state.
- [ ] T019 [P] [cloud] [US2] Pantry carry-over (both platforms, store level): a pantry with all
  68 carried-over ids plus Tonic water; after loading the new catalog, 68 owned shown, Tonic water
  hidden and still stored, one orphan reported (SC-003, US2 scenario 2).
- [ ] T020 [P] [cloud] [US2] Owning Triple sec makes the Margarita, Cosmopolitan and Sidecar count
  that line as owned (both platforms, engine level against the shipped catalog).

## Phase 5: Devices, performance, screenshots

- [ ] T021 [Mac] `make ios-project` (new resource), `make ios-test ios-test-turkish`; open five
  drinks by hand (Old Fashioned, Tuxedo, Mojito, Penicillin, Brandy Crusta) with VoiceOver.
- [ ] T022 [PC] `make android-test`; the same five with TalkBack.
- [ ] T023 [Mac] [PC] Re-render all recipe screenshots; check scenarios open the Old Fashioned and
  Dry Martini.
- [ ] T024 [Mac] [PC] Remeasure 004 SC-002 on the 90-recipe catalog; record in research R7. If it
  misses 16 ms, stop and ask before changing the engine.
- [ ] T025 [cloud] Spec commit: update anything implementation changed (gate 4); tick the
  checklist.

## Dependencies

T002 confirms the version. Until T015 writes the format 5 catalogs, the shipped-catalog tests and
`verify-references` fail, so T004 to T015 merge as one PR or a stack that merges together. T004 before T005–T010. T011–T015 after T005/T006 (the catalog has to
decode). T017–T020 after T015. Phase 5 last.
