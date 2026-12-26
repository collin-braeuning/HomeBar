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
- **MAT-005** A line is satisfied exactly when an id in its acceptable set is owned, and a line's
  acceptable set is exactly the line's own ingredient id. There is no substitution or equivalence:
  owning Rye whiskey does not satisfy a Bourbon line, and owning Cointreau does not satisfy a
  Triple sec line. The acceptable set is kept as a set so that a later substitution feature changes
  only what is in it. *(changed in 004)*
- **MAT-006** There is no list of implicit staples. Only catalog ingredients can be required, so
  something the catalog does not list (ice, water) never blocks a drink, and a catalog ingredient
  such as Sugar is required wherever a recipe lists it on a required line. *(changed in 004)*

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
- **MAT-009** A recipe's required set is the distinct ingredient ids of its required lines. An
  ingredient named on two required lines is needed once. An ingredient named on both a required
  line and an optional line of the same recipe is required. *(changed in 008)*
- **MAT-010** A recipe with no required line is ready for everyone. *(changed in 004)*
- **MAT-011** Changing one line's `optional` field changes only whether that line counts as
  required. Making a line optional or required is a one-line change to the catalog, with no change
  to either engine or to the shared fixture. *(changed in 008)*

### Missing lists and tiers

- **MAT-012** Ingredient ids are ordered by name key: first the ingredient's normalised name (the
  ingredient-name normalisation in [pantry](./pantry.md#rules)), then the id as its canonical
  lower-case string. Names compare as ordinary strings in code point order, never with a locale
  collator. *(changed in 004)*
- **MAT-013** A recipe's missing list is the ids in its required set whose lines are not
  satisfied, each listed once, in name-key order. *(changed in 004)*
- **MAT-014** A recipe's optional-missing list is the distinct ingredient ids of its optional lines
  that are not satisfied, minus every id in its required set, in name-key order. It is reported for
  every result, ready ones included, and never affects the tier or the group. An ingredient that
  is required is listed only in the missing list, never also in the optional-missing list.
  *(changed in 008)*
- **MAT-015** The engine resolves each recipe into exactly one of three tiers and no other:
  `ready` when the missing list is empty, `missingOne` when it has exactly one entry (the result
  names that ingredient), and `unavailable` when it has two or more. Every result, of every tier,
  carries its full missing list. *(changed in 004)*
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
- **MAT-019** A recipe's unlock score is the number of recipes whose missing list is non-empty and
  a subset of this recipe's missing list, this recipe included, so it is at least 1 for any recipe
  that is not ready. It is reported for `oneAway` and `twoAway` results and is 0 for every other
  result. *(changed in 004)*
- **MAT-020** `oneAway` and `twoAway` are each ordered by unlock score, highest first; then by the
  list of normalised names of the missing ingredients, in missing-list order, compared element by
  element as ordinary strings in code point order (never a locale collator); then by catalog index,
  lowest first. The same catalog and owned set give the same order on iOS and Android.
  *(changed in 004)*
- **MAT-021** The engine returns every group already ordered. Callers MUST NOT re-sort a group; a
  caller that narrows a group (MAT-004) keeps the engine's order. *(changed in 004)*

### Next bottles

- **MAT-022** A next-bottle candidate is an unowned ingredient in some recipe's required set; an
  ingredient that is only ever on optional lines is never a candidate. For a candidate, recipes
  made ready is the number of recipes whose missing list is exactly that one ingredient, and
  recipes brought closer is the number of recipes whose missing list contains it. Only candidates
  that make at least one recipe ready are suggested. *(changed in 004)*
- **MAT-023** The engine returns at most three suggestions, ordered by recipes made ready, highest
  first; then by recipes brought closer, highest first; then by name key (MAT-012). When no
  candidate makes a recipe ready, there are no suggestions. *(changed in 004)*

### Derived state

- **MAT-024** Match results and next bottles are derived state: recomputed from the catalog and the
  owned set whenever either changes, and never stored or cached (constitution, Principle II).
  *(changed in 004)*
- **MAT-025** There is no match outcome until the owned set has been read once: the engine is never
  run against an assumed empty owned set. When a later read of the owned set fails, the outcome
  stays the one computed from the last owned set read, until a read succeeds. What the recipe list
  shows in each case is in [recipes](./recipes.md#rules). *(changed in 004)*
- **MAT-026** With the shipped catalog, one match computation after a pantry change takes under
  16 ms in a release build on each platform's minimum supported OS version (iOS 27.1, Android API
  31), so groups update within one frame. *(changed in 010)*

### The shared fixture

- **MAT-027** The shared fixture `specs/contracts/fixtures/match/match-cases.json` is the executable
  form of the rules in this area. Both platforms reproduce every case exactly, order included: the
  four groups, each result's tier, missing list, optional-missing list and unlock score, and the
  next-bottle suggestions with their counts. A case that passes on one platform and fails on the
  other is a release blocker (constitution, Principle V and merge gate 2). *(changed in 008)*
- **MAT-028** The fixture is one JSON object with these keys: `matchContractVersion` (an integer
  equal to the contract version in this area), `contract` (the path of the contract document),
  `note` (free text), `catalog` and `cases`. `catalog` holds `ingredients` (each `{ id, name,
  category }`) and `recipes` (each `{ id, name, ingredients }`, whose lines use the catalog's line
  fields `ingredientId`, `amount`, `unit` (`ml` or `dash`), `preparation` and `optional`, as in
  catalog format 3). Each case is `{ id, description, owned, expected }`: `id` is unique kebab-case,
  `owned` is a list of ingredient ids, and `expected` holds `ready`, `oneAway`, `twoAway` and
  `notYet` (lists of `{ recipe, tier, missing, optionalMissing }`, with `unlockScore` on `oneAway`
  and `twoAway` entries only) and `nextBottles` (a list of `{ ingredient, readyUnlocks,
  recipesCloser }`). Tiers are written `ready`, `missingOne` and `unavailable`. Recipe and
  ingredient names are unique within the fixture catalog, so expected values use names, and each
  platform's test resolves them to ids before comparing. *(changed in 008)*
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

**matchContractVersion**: 2

Version 2 (008) removed version 1's policy input: a line is optional because the catalog marks it
(MAT-007), not because of its category and measure. Until part 3 of issue #114 points
`scripts/verify-match-coverage.py` at this file, the script reads the same version line from
[`specs/004-match-tiers/contracts/match-engine.md`](../004-match-tiers/contracts/match-engine.md),
which also states 2.

## Shared fixtures

- [`specs/contracts/fixtures/match/match-cases.json`](../contracts/fixtures/match/match-cases.json)
  (contract version 2, 15 cases, a catalog of 23 ingredients and 11 recipes) asserts MAT-001 to
  MAT-023 as follows:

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

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| MAT-012, MAT-020 | Normalised names compare as ordinary strings in code point order. | Compares with Swift `String` `<` (and `lexicographicallyPrecedes` over name lists), which orders by Unicode scalar values after canonical (NFC) equivalence, so a normalised name that still holds a sequence NFC recomposes (for example decomposed Hangul) can order differently from its raw code points. `ios/HomeBar/Sources/Match/MatchEngine.swift` (`IngredientLookup.precedes`, `precedes`). | Compares with Kotlin `String.compareTo`, which orders by UTF-16 code units, so a character above U+FFFF orders below one in U+E000 to U+FFFF, unlike code point order. `android/app/src/main/kotlin/com/homebar/match/MatchEngine.kt` (`nameOrder`, `nearMissOrder`, next-bottle sort). | 2026-12-26. Both agree with code point order for every name in the fixture and the shipped catalog; no case exercises the inputs where they would differ. |
| MAT-026 | Under 16 ms per match on the minimum supported OS versions (iOS 27.1, API 31). | Measured on an iOS 27.3 simulator, release build, 90 recipes: median 0.5 to 1.8 ms, worst 4.9 ms (010 research R7). Not measured on iOS 27.1 or a device; 004 task T031 is still open. | Measured on an API 37 emulator, release build: median 0.2 to 1.8 ms, worst 17.8 ms; over 16 ms in 2 of 12 passes, cause not traced (010 research R7). Not measured on API 31 or a device. The owner accepted the Android result as meeting the budget on 2026-12-25. | 2026-12-26, from 010 research R7 and 004 tasks.md; not re-measured. |

Compared, on both platforms: `MatchEngine` and `MatchPolicy` against MAT-001 to MAT-023; the
callers in `CatalogFeature.swift`, `CatalogListView.swift`, `RecipeDetailView.swift`,
`CatalogPresenter.kt`, `RecipeDetailPresenter.kt` and `RecipeDetailUi.kt` against MAT-004,
MAT-008, MAT-021, MAT-024 and MAT-025; `MatchEngineTests.swift`, `MatchEngineTest.kt`,
`CatalogMatchTests.swift` and `CatalogPresenterTest.kt` against MAT-027 to MAT-029; and
`python3 scripts/verify-match-coverage.py`, which passes with 15 cases named in both suites.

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
- **Either-or ingredients** (issue #96, no spec yet): a line such as "Bourbon or Rye whiskey" that
  any one of several ingredients satisfies. It would widen a line's acceptable set (MAT-005) and
  needs a catalog format change and a match contract version bump (010 decision A3). Until then
  such a line names only its first choice.
- **Measured water and ice** (issue #164, no spec yet): an ingredient the catalog marks as always
  available would satisfy its line without being owned, and never be missing or a next bottle. It
  would touch MAT-005 and the next-bottle rules, and needs a catalog format change and a match
  contract version bump.

The other open specs (001 user story 3 two panes, PR #24; 003 UI components, PRs #18 and #27; 007
pantry save-failure notice, PR #26; 016 sign-in, PR #92) change how results are shown or stored,
not how they are computed, and touch no rule here.

## History

| Change | What it changed here | Record |
|---|---|---|
| 014 | The quantity changes no match result or next bottle (014 FR-007) | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 010 | Engine unchanged; the 16 ms budget re-measured on the 90-recipe catalog (SC-005); Brandy, Cointreau, Pernod and Gold rum became ingredients of their own, so exact-id matching keeps them apart from Cognac, Triple sec, Absinthe and Aged rum (A25) | [specs/010-iba-catalog](../010-iba-catalog/) |
| 009 | A recipe's source takes no part in matching | [specs/009-recipe-source](../009-recipe-source/) |
| 008 (PR #73, issue #67) | A line is optional only when the catalog marks it; `garnishesOptional` and the policy input removed; one place per platform answers "is this line optional"; a required line wins over an optional one for the same ingredient; the favorites filter changes no result; contract version 2; fixture rewritten to catalog format 3 shapes, 15 cases | [specs/008-recipe-options](../008-recipe-options/) |
| Constitution 4.0.1 (PR #57) | The three tiers count required ingredients; the match engine contract defines which lines are required | [constitution](../../.specify/memory/constitution.md) |
| 004 (PR #31, which carried the engine first written on PR #15) | The match engine, three tiers, four groups, unlock score, next bottles, derived state, the shared fixture and its coverage check, contract version 1; owned ids compare case-insensitively | [specs/004-match-tiers](../004-match-tiers/) |
