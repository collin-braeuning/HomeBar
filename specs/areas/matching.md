# Matching

**Area**: `matching` · **Rule prefix**: `MAT`
**Covers**: The match engine: its inputs, which recipe lines are required, the three tiers, grouping and order, next bottles, the properties every implementation has, the shared match fixture and the match contract version.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the app does now and is the source of truth for matching (constitution,
Principle I). Where it and an implementation disagree, the implementation is wrong. The feature
folders it names explain why a rule changed; they are the record of one change each, not the
current rules. The constitution's "Matching semantics" paragraph fixes the three tiers; this area
is the "match engine contract" that paragraph says defines which recipe lines are required.

## Scope

In this area: the one match function each platform provides; what it takes and returns; which
lines count as required; how owned ingredient ids are compared with the ids a recipe needs; the
three tiers and the missing lists; the four presentation groups and their order; the unlock score;
next-bottle suggestions; the rule that match results are derived, never stored; the shared match
fixture, its format, and the match contract version.

Neighbouring topics and the areas that own them:

- How the recipe list shows the groups (headers, the near-miss row text, hiding empty groups, the
  ungrouped list before the pantry is read, the empty-pantry note, the pantry notices, the "Worth
  buying next" surface, the favorites filter) and how the recipe screen shows owned marks, the
  `(Optional)` label and the match status, with all their copy:
  [recipes](./recipes.md#rules).
- The fields of a recipe line, how the `optional` field is decoded, how identifiers are
  canonicalised when the catalog is read, which entries are skipped, and which lines of the
  shipped catalog are marked optional: [catalog-format](./catalog-format.md#rules).
- The owned set (the pantry store and what it returns) and ingredient name normalisation:
  [pantry](./pantry.md#rules).
- Amounts, units and quantity, none of which take part in matching:
  [units](./units.md#rules).
- The shared catalog load that supplies the decoded catalog: [app-shell](./app-shell.md#rules).
- What `make verify-match-coverage` checks and where it runs in CI:
  [screenshots-and-ci](./screenshots-and-ci.md#rules).

## Rules

### The engine and its inputs

- **MAT-001** Each platform provides exactly one pure match function. It takes the decoded catalog
  (its ingredients, and its recipes in catalog order, with every skipped entry already removed) and
  the owned set, and returns a result for every decoded recipe. It does no I/O, reads no clock and
  holds no state: the same inputs always give the same output. There is no third input; the match
  policy input of contract version 1 no longer exists. A skipped recipe is never matched.
  *(changed in 008)*
- **MAT-002** The owned set is the set of ingredient ids the pantry returns
  ([pantry](./pantry.md#rules)). It may contain ids the catalog does not contain. Owned ids compare
  with catalog ids case-insensitively: an owned id that differs from a catalog id only in letter
  case is that catalog id. An implementation that holds ids as strings canonicalises the owned set
  to lower case (root locale) before any comparison; catalog ids are already canonical when the
  catalog is read ([catalog-format](./catalog-format.md#rules)). *(changed in 004)*
- **MAT-003** An owned id that the catalog does not contain, or that no recipe requires, changes no
  result: not a tier, a missing list, an optional-missing list, an unlock score, nor a next-bottle
  suggestion. *(changed in 004)*
- **MAT-004** Nothing outside the catalog and the owned set changes a match result or a next-bottle
  suggestion. In particular favorites, the favorites filter, the display unit, the quantity and a
  recipe's source do not. A list narrowed by the favorites filter shows a subset of the engine's
  groups in the engine's order; unlock scores and next bottles stay computed over the whole
  catalog. *(changed in 014)*
- **MAT-005** A line's **choices** are its own ingredient, then its alternatives in order
  ([catalog-format](./catalog-format.md#rules), CAT-072). A line is **settled** when any of its choices
  is owned or always owned (MAT-032). Nothing else stands in: there is no substitution or equivalence beyond what the line lists,
  and a choice on one line says nothing about any other. Each platform answers "is this line settled" in
  exactly one place, which the match engine and the recipe screen's owned mark both ask.
  *(changed in 028)*
- **MAT-006** There is no list of implicit staples. Only catalog ingredients can be required, so
  something the catalog does not list never blocks a drink, and a catalog ingredient such as Sugar is
  required wherever a recipe lists it on a required line. Measured water and ice are listed, and never
  block a drink because the catalog marks them always owned (MAT-032). *(changed in 028)*
- **MAT-032** An ingredient the catalog marks `alwaysOwned`
  ([catalog-format](./catalog-format.md#ingredients), CAT-074) settles every line that has it among its
  choices, whatever is owned. So it is never in a need, never listed as optional-missing, and never a
  next-bottle candidate or suggestion. The engine reads this from the ingredient: it never joins the
  owned set, which the empty-bar message and the orphan report read, and a saved mark for it changes
  nothing. *(added in 028)*

### Which lines are required

- **MAT-007** A line is optional exactly when its decoded `optional` field is true
  ([catalog-format](./catalog-format.md#rules) says how the field is decoded; a missing or
  malformed value decodes as required). Every other line is required. The ingredient's category,
  the line's amount, unit and preparation never decide it: an unmarked garnish line with no
  measure is required, and a marked line with a measure is optional. *(changed in 008)*
- **MAT-008** Each platform answers "is this line optional" in exactly one place, which the match
  engine and the recipe screen's optional label both ask, so a label cannot disagree with a match.
  No setting, switch or fallback rule (such as "garnishes are optional") exists beside it.
  *(changed in 008)*
- **MAT-009** A **need** is the set of choices of a required line that isn't settled. A recipe's needs
  are those sets with equal ones counted once, and without any need that has another need as a proper
  subset, since whatever settles the smaller settles both. A need shows its choices in the order of the
  first line that has them. An ingredient named on both a required line and an optional line of the same
  recipe is required. *(changed in 028)*
- **MAT-010** A recipe with no required line is ready for everyone. *(changed in 004)*
- **MAT-011** Changing one line's `optional` field changes only whether that line counts as
  required. Making a line optional or required is a one-line change to the catalog, with no change
  to either engine or to the shared fixture. *(changed in 008)*

### Missing lists and tiers

- **MAT-012** Ingredient ids are ordered by name key: first the ingredient's normalised name (the
  ingredient-name normalisation in [pantry](./pantry.md#rules)), then the id as its canonical
  lower-case string. Names compare as ordinary strings in code point order, never with a locale
  collator. *(changed in 004)*
- **MAT-013** A recipe's missing list is its needs, each a list of ingredient ids. Needs are ordered by
  their choices' name keys, one by one in shown order; when one need runs out, the shorter is first.
  *(changed in 028)*
- **MAT-014** A recipe's optional-missing list is built as the missing list is, from the optional lines
  that aren't settled, and without any set that contains every choice of some required line of the recipe.
  It is reported for every result, ready ones included, and never affects the tier or the group. So an
  ingredient that is required is never also listed as optional. *(changed in 028)*
- **MAT-015** The engine resolves each recipe into exactly one of three tiers and no other:
  `ready` when the missing list is empty, `missingOne` when it has exactly one need (the result
  names its choices), and `unavailable` when it has two or more. Every result, of every tier,
  carries its full missing list. *(changed in 028)*
- **MAT-016** The tier boundaries are contract, not implementation detail (constitution, Matching
  semantics, v4.0.1, which counts required ingredients in every tier). Changing them takes a match
  contract version bump (MAT-030) and a constitutional amendment. *(changed in 004)*

### Groups and order

- **MAT-017** The engine returns four presentation groups, in this order: `ready` (tier `ready`),
  `oneAway` (tier `missingOne`), `twoAway` (tier `unavailable`, exactly two missing) and `notYet`
  (tier `unavailable`, three or more missing). `twoAway` and `notYet` are groups within one tier,
  not tiers: their results carry the tier `unavailable`. Every decoded recipe appears in exactly
  one group. *(changed in 004)*
- **MAT-018** `ready` and `notYet` keep catalog order. *(changed in 004)*
- **MAT-019** A recipe's unlock score is the number of recipes with at least one need whose every need
  has one of this recipe's needs as a subset, this recipe included, so it is at least 1 for any recipe
  that is not ready: whichever choices are bought for this one, those are finished too. It is reported for
  `oneAway` and `twoAway` results and is 0 for every other result. *(changed in 028)*
- **MAT-020** `oneAway` and `twoAway` are each ordered by unlock score, highest first; then by the
  missing list, compared need by need as MAT-013 orders needs, by normalised names as ordinary strings in
  code point order (never a locale collator), a shorter list first; then by catalog index, lowest first.
  The same catalog and owned set give the same order on iOS and Android. *(changed in 028)*
- **MAT-021** The engine returns every group already ordered. Callers MUST NOT re-sort a group; a
  caller that narrows a group (MAT-004) keeps the engine's order. *(changed in 004)*

### Next bottles

- **MAT-022** A next-bottle candidate is an unowned ingredient in some recipe's need; an ingredient
  that is only ever on optional lines is never a candidate. A candidate **finishes** the recipes where
  every need holds it, and **brings closer** the recipes where any need does. Only candidates that finish
  at least one recipe are suggested. *(changed in 028)*
- **MAT-023** The engine ranks candidates by recipes finished, most first; then by recipes brought
  closer, most first; then by name key (MAT-012). It returns at most three, taken going down that order
  and leaving out those MAT-031 does. When no candidate finishes a recipe, there are no suggestions.
  *(changed in 028)*
- **MAT-031** Going down the order of MAT-023, a candidate is left out when one bottle already suggested
  finishes every recipe it finishes, so two bottles that are choices for the same drinks don't take two
  places. A recipe set covered only by several suggestions together doesn't count. *(added in 028)*

### Derived state

- **MAT-024** Match results and next bottles are derived state: recomputed from the catalog and the
  owned set whenever either changes, and never stored or cached (constitution, Principle II).
  *(changed in 004)*
- **MAT-025** There is no match outcome until the owned set has been read once: the engine is never
  run against an assumed empty owned set. When a later read of the owned set fails, the outcome
  stays the one computed from the last owned set read, until a read succeeds. What the recipe list
  shows in each case is in [recipes](./recipes.md#rules). *(changed in 004)*
- **MAT-026** With the shipped catalog, the median match computation after a pantry change takes
  under 16 ms in a release build on each platform's minimum supported OS version (iOS 27.1, Android
  API 31), so groups update within one frame. *(changed in 022)*

### The shared fixture

- **MAT-027** The shared fixture `specs/contracts/fixtures/match/match-cases.json` is the executable
  form of the rules in this area. Both platforms reproduce every case exactly, order included: the
  four groups, each result's tier, missing list, optional-missing list and unlock score, and the
  next-bottle suggestions with their counts. A case that passes on one platform and fails on the
  other is a release blocker (constitution, Principle V and merge gate 2). *(changed in 008)*
- **MAT-028** The fixture is one JSON object with these keys: `matchContractVersion` (an integer
  equal to the contract version in this area), `contract` (the path of the contract document),
  `note` (free text), `catalog` and `cases`. `catalog` holds `ingredients` (each `{ id, name,
  category }`, with `alwaysOwned: true` on an ingredient everybody has) and `recipes` (each `{ id, name, ingredients }`, whose lines use the catalog's line
  fields `ingredientId`, `amount`, `unit` (`ml` or `dash`), `alternatives` (each `{ ingredientId }`), `preparation` and
  `optional`). Each case is `{ id, description, owned, expected }`, and may have `recipes`, which replace
  the catalog's recipes for that case alone, so a new case changes no other case's result: `id` is unique kebab-case,
  `owned` is a list of ingredient ids, and `expected` holds `ready`, `oneAway`, `twoAway` and
  `notYet` (lists of `{ recipe, tier, missing, optionalMissing }`, with `unlockScore` on `oneAway`
  and `twoAway` entries only; each entry of `missing` and `optionalMissing` is a list of names, one need) and `nextBottles` (a list of `{ ingredient, readyUnlocks,
  recipesCloser }`). Tiers are written `ready`, `missingOne` and `unavailable`. Recipe and
  ingredient names are unique within the fixture catalog, so expected values use names, and each
  platform's test resolves them to ids before comparing. *(changed in 028)*
- **MAT-029** The fixture carries its own small catalog and never reads the shipped catalog, so a
  change to the shipped catalog never changes the fixture. It lives in the `match/` subfolder so
  that it is not read as a catalog document by the catalog fixture checks. Each platform's suite
  reads it from `specs/` directly (no copy), runs one test per case named with the case id, and
  has one test that the fixture's `matchContractVersion` is the current version. Every case id is
  named in both suites ([screenshots-and-ci](./screenshots-and-ci.md#rules) says how this is
  checked). *(changed in 004)*

### Versioning

- **MAT-030** Any change to a rule in this area that alters a fixture result is a contract change:
  it bumps the match contract version (see Contract versions), updates the fixture, and updates
  both engines in the same milestone. The fixture's `matchContractVersion` always equals the
  version stated in this area. *(changed in 008)*

### Removed

None.

## Copy

None. This area has no screens.

## Contract versions

**matchContractVersion**: 4

Version 4 (028) adds always-owned ingredients. Version 3 (028) gives a line choices: a missing entry is a need, a list of ids. Version 2 (008) removed version 1's policy input: a line is optional because the catalog marks it
(MAT-007), not because of its category and measure. `scripts/verify-match-coverage.py` reads the
version line above (since 018).

## Shared fixtures

- [`specs/contracts/fixtures/match/match-cases.json`](../contracts/fixtures/match/match-cases.json)
  (contract version 4, 30 cases, a catalog of 24 ingredients and 11 recipes) asserts MAT-001 to
  MAT-023, MAT-031 and MAT-032 as follows:

  | Case | Rules it asserts |
  |---|---|
  | `empty-pantry` | MAT-013, MAT-015, MAT-017, MAT-019, MAT-020, MAT-022 |
  | `all-owned` | MAT-014, MAT-017, MAT-018, MAT-023 |
  | `optional-garnish-does-not-block` | MAT-007, MAT-014 |
  | `garnish-category-required-line` | MAT-007 |
  | `one-away-ordered-by-unlock-score` | MAT-019, MAT-020, MAT-022, MAT-023 |
  | `one-away-tie-broken-by-missing-name` | MAT-012, MAT-020 |
  | `duplicate-line-counts-once` | MAT-009, MAT-013 |
  | `owned-ids-compare-case-insensitively` | MAT-002 |
  | `unknown-and-unreferenced-owned-ids-ignored` | MAT-003 |
  | `next-bottles-capped-at-three` | MAT-022, MAT-023 |
  | `every-required-owned-no-garnish` | MAT-014, MAT-017, MAT-018 |
  | `unmarked-garnish-blocks` | MAT-007 |
  | `unmarked-garnish-owned-is-ready` | MAT-007, MAT-014 |
  | `marked-line-with-measure-is-optional` | MAT-007, MAT-011, MAT-014 |
  | `same-ingredient-optional-and-required-is-required` | MAT-009, MAT-014 |
  | `either-choice-owned`, `other-choice-owned` | MAT-005 |
  | `unowned-choice-counts-once` | MAT-009, MAT-015, MAT-031 |
  | `two-choices-missing` | MAT-013, MAT-022 |
  | `same-choices-on-two-lines`, `need-inside-another` | MAT-009 |
  | `optional-choice` | MAT-005, MAT-014 |
  | `unlock-score-with-choice` | MAT-019, MAT-020, MAT-022, MAT-031 |
  | `next-bottle-skipped-for-twin`, `next-bottle-kept-when-no-one-bottle-covers-it` | MAT-023, MAT-031 |
  | `one-bottle-settles-two-needs` | MAT-019, MAT-022 |
  | `water-never-missing`, `only-always-owned-lines`, `stray-water-mark` | MAT-006, MAT-032 |
  | `choice-with-always-owned` | MAT-005, MAT-032 |

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| MAT-012, MAT-020 | Normalised names compare as ordinary strings in code point order. | Compares with Swift `String` `<` (and `lexicographicallyPrecedes` over name lists), which orders by Unicode scalar values after canonical (NFC) equivalence, so a normalised name that still holds a sequence NFC recomposes (for example decomposed Hangul) can order differently from its raw code points. `ios/HomeBar/Sources/Match/MatchEngine.swift` (`IngredientLookup.precedes`, `precedes`). | Compares with Kotlin `String.compareTo`, which orders by UTF-16 code units, so a character above U+FFFF orders below one in U+E000 to U+FFFF, unlike code point order. `android/app/src/main/kotlin/com/homebar/match/MatchEngine.kt` (`nameOrder`, `nearMissOrder`, next-bottle sort). | 2026-12-26. Both agree with code point order for every name in the fixture and the shipped catalog; no case exercises the inputs where they would differ. |
| MAT-026 | A median under 16 ms per match on the minimum supported OS versions (iOS 27.1, API 31). | Measured on an iOS 27.3 simulator (iPhone 18 Pro), release build, 105 recipes, with lines with choices (028): median 0.6 to 2.3 ms, worst 7.4 ms. Not measured on iOS 27.1 or a device; 004 task T031 is still open. | Measured on an API 37 emulator, release build, 105 recipes, with lines with choices (028): median 0.25 to 3.7 ms, worst 22.0 ms (the slowest call of a first pass; every later pass stayed under 9 ms). Not measured on API 31 or a device. | 2026-12-31, for 028 (T019), measured as in 010 research R7 with an empty bar, a home shelf of 9 and everything owned. |

Compared, on both platforms: `MatchEngine` and `MatchPolicy` against MAT-001 to MAT-023; the
callers in `CatalogFeature.swift`, `CatalogListView.swift`, `RecipeDetailView.swift`,
`CatalogPresenter.kt`, `RecipeDetailPresenter.kt` and `RecipeDetailUi.kt` against MAT-004,
MAT-008, MAT-021, MAT-024 and MAT-025; `MatchEngineTests.swift`, `MatchEngineTest.kt`,
`CatalogMatchTests.swift` and `CatalogPresenterTest.kt` against MAT-027 to MAT-029; and
`python3 scripts/verify-match-coverage.py`, which passed with 15 cases named in both suites on that date.

## Not built yet

- **017 custom cocktails** (PR #93, branch `017-custom-cocktails`): a person's own cocktails would
  join the engine's recipe input after the catalog's recipes, oldest created first (MAT-001,
  MAT-018); a line whose ingredient has left the catalog would count as missing when required and
  would never be suggested as a next bottle, by giving the engine a display-only ingredient and
  filtering the suggestions to catalog ids rather than changing the engine (017 decisions D20, A6;
  touches MAT-021, MAT-022, MAT-023); its `Yours` filter would not change matching (MAT-004).
- **015 recipe list filters** (PR #95, branch `015-recipe-list-filters`): every list filter and
  the text search would narrow only what is listed, with groups and next bottles still computed
  over the whole catalog (015 FR-011; widens MAT-004).

The other open specs (019 two panes, #7; 003 UI components, PRs #18 and #27; 007
pantry save-failure notice, PR #26; 016 sign-in, PR #92) change how results are shown or stored,
not how they are computed, and touch no rule here.

## History

| Change | What it changed here | Record |
|---|---|---|
| 028 | Lines with choices: settled lines, needs, the order of needs, unlock score, next bottles and twins (MAT-005, MAT-009, MAT-013 to MAT-015, MAT-019, MAT-020, MAT-022, MAT-023, MAT-028, MAT-031); 11 cases; contract version 3 | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | Always-owned ingredients settle their lines (MAT-005, MAT-006, MAT-028, MAT-032); 4 cases; contract version 4 | [specs/028-recipe-lines](../028-recipe-lines/) |
| 022 | The 16 ms budget is for the median match (MAT-026); engine unchanged, 105 recipes shipped | [specs/022-iba-2026-drinks](../022-iba-2026-drinks/) |
| 014 | The quantity changes no match result or next bottle (014 FR-007) | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 010 | Engine unchanged; the 16 ms budget re-measured on the 90-recipe catalog (SC-005); Brandy, Cointreau, Pernod and Gold rum became ingredients of their own, so exact-id matching keeps them apart from Cognac, Triple sec, Absinthe and Aged rum (A25) | [specs/010-iba-catalog](../010-iba-catalog/) |
| 009 | A recipe's source takes no part in matching | [specs/009-recipe-source](../009-recipe-source/) |
| 008 (PR #73, issue #67) | A line is optional only when the catalog marks it; `garnishesOptional` and the policy input removed; one place per platform answers "is this line optional"; a required line wins over an optional one for the same ingredient; the favorites filter changes no result; contract version 2; fixture rewritten to catalog format 3 shapes, 15 cases | [specs/008-recipe-options](../008-recipe-options/) |
| Constitution 4.0.1 (PR #57) | The three tiers count required ingredients; the match engine contract defines which lines are required | [constitution](../../.specify/memory/constitution.md) |
| 004 (PR #31, which carried the engine first written on PR #15) | The match engine, three tiers, four groups, unlock score, next bottles, derived state, the shared fixture and its coverage check, contract version 1; owned ids compare case-insensitively | [specs/004-match-tiers](../004-match-tiers/) |
