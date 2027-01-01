# Catalog format

**Area**: `catalog-format` · **Rule prefix**: `CAT`
**Covers**: The bundled catalog document at format 11: its shape, liquors, ingredients, recipes, lines and their measures, looks, sources, identifiers, version handling, failure semantics and skip reporting; the build-time checks on the shipped catalog; and where the shipped catalog comes from.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the app does now and is the source of truth for this area (constitution,
Principle I). The feature folders it names explain why a rule changed; where this document and a
feature folder disagree, this document is current. The written format contracts it replaces as the
day-to-day reference are 002's
[catalog-format-v2.md](../002-ingredient-pantry/contracts/catalog-format-v2.md), 008's
[catalog-format-v3.md](../008-recipe-options/contracts/catalog-format-v3.md), 009's
[catalog-format-v4.md](../009-recipe-source/contracts/catalog-format-v4.md) and 010's
[measures-iba.md](../010-iba-catalog/contracts/measures-iba.md); each states only what its version
changed, so reading any one of them alone gives an out-of-date picture.

## Scope

In scope: the wire format of `catalog.json` as both decoders read it, what makes a document, an
ingredient, a recipe or a line acceptable, what is recorded when one is not, the content rules of
the catalog that ships, the files and script it is built from, the licence notices that ship with
it, and the `make` checks that guard all of this.

Neighbouring topics and their owners:

- **Loading the catalog once per process, who reports skips and failures, and the diagnostic
  channels** (what each carries, privacy, ordering): [app-shell](./app-shell.md), which points to
  [specs/contracts/diagnostics.md](../contracts/diagnostics.md). This area defines what a skip
  record and a catalog failure contain; app-shell defines when and where they are reported.
- **The empty and error states as a person sees them** (copy, announcements):
  [recipes](./recipes.md) for the recipe list and recipe screen, [pantry](./pantry.md) for the
  ingredient list. This area says which document produces the error state and which the empty
  state.
- **How a line is shown and spoken** (ml, oz and parts, rounding, the IBA measure wording, counts
  and plurals, multiplying by the quantity): [units](./units.md). This area says only which
  `amount` and `unit` combinations a document may hold.
- **Which lines are required for matching**: [matching](./matching.md). This area says only how
  the `optional` key is read.
- **The source line on the recipe screen** (wording, link, accessibility): [recipes](./recipes.md).
  This area says what a `source` may hold.
- **Ingredient name normalisation, category labels, the ingredient list's order, and orphaned
  pantry marks**: [pantry](./pantry.md). This area uses the normalisation for its duplicate-name
  rule.
- **CI wiring of the `make verify-*` checks** (which job runs them, path filters):
  [screenshots-and-ci](./screenshots-and-ci.md). This area says what the catalog checks assert.
- **What each catalog fixture must produce, and the coverage each platform owes**:
  [specs/contracts/expectations.md](../contracts/expectations.md), which stays where it is. This
  area lists which rules each fixture asserts and does not copy its expected outcomes.

## Rules

### The document

- **CAT-001** The bundled catalog is one JSON document shipped in two copies, one per platform:
  `ios/HomeBar/Resources/catalog.json` and `android/app/src/main/assets/catalog.json`. The two
  copies are byte-identical ([CAT-055](#build-time-checks)). *(changed in 002)*
- **CAT-002** The catalog is read-only and versioned. Nothing in either app writes to it, migrates
  it at runtime or syncs it (constitution, Principle IV). *(changed in 001)*
- **CAT-003** The document is a JSON object with four keys: `schemaVersion` (an integer),
  `liquors` (an array of kinds of spirit, [CAT-076](#liquors)), `ingredients` (an array of ingredient
  entries) and `recipes` (an array of recipe entries). The last two arrays are required; either may be
  empty. *(changed in 015)*
- **CAT-004** A key the format does not define is ignored by both decoders wherever it appears: at
  the top level, in an ingredient, in a recipe, in a line, and inside `source` and `look`. Two keys
  are the exception: a line's `measure` key is a fault ([CAT-042](#lines)), and an unknown key inside
  `source` fails the build gate ([CAT-057](#build-time-checks)) though the decoders still ignore
  it. *(changed in 021)*

### Version handling

- **CAT-005** The current format is version 11. Both decoders accept `"schemaVersion": 11` and no
  other value. *(changed in 015)*
- **CAT-006** A document whose `schemaVersion` is any other value is refused as a whole, before
  either array is read: an earlier version (1, 2, 3, 4, 5, 6, 7, 8, 9 or 10), an unknown integer, an absent key, or a
  value that is not an integer. A refused document produces the catalog-level failure
  ([CAT-009](#failure-semantics)), never a partial read. There is no upgrade path from an older
  version, because no device holds an older catalog with a newer app. *(changed in 015)*
- **CAT-007** A change to the format takes a new version. The change that makes it moves both
  decoders, every catalog fixture and both shipped copies in one milestone, adds a
  `v<N>-document.json` fixture for the newly refused version N, and keeps
  `unknown-schema-version.json`'s value (`99`) one that no reader knows and no earlier version
  used. *(changed in 010)*

### Failure semantics

- **CAT-008** Failures happen at three levels and are never collapsed into one another: the
  document, one ingredient entry, and one recipe entry. *(changed in 002)*
- **CAT-009** A catalog-level failure is: the file absent or unreadable, not valid JSON, a top-level
  value that is not an object, a refused `schemaVersion` ([CAT-006](#version-handling)), or an
  `ingredients` or `recipes` key that is absent or not an array. Nothing loads, and the screens show
  their error state, which is distinct from the empty state (001 FR-007). *(changed in 002)*
- **CAT-010** A document that decodes with no recipes, including one where every recipe was skipped
  (`empty-ingredients.json`), is the empty state, not an error. A document with no ingredients is
  the ingredient list's empty state, not an error. *(changed in 002)*
- **CAT-011** An ingredient entry that breaks any ingredient rule is skipped: the other ingredients
  load and the skip is recorded as an ingredient skip record, on a channel distinct from recipe
  skips (002 FR-023). *(changed in 002)*
- **CAT-012** A recipe entry that breaks any recipe, line or source rule is skipped: the other
  recipes load, the person sees no error, and the skip is recorded as a recipe skip record (001
  FR-019, FR-020). *(changed in 009)*
- **CAT-013** Ingredients are decoded before any recipe, and a recipe's lines resolve only against
  ingredients that loaded. *(changed in 002)*
- **CAT-014** A recipe with a line that does not resolve is skipped whole. It is never shown with
  the line left out, because that would present a wrong recipe as a right one. *(changed in 002)*
- **CAT-015** Cascade: a recipe that names an ingredient which was itself skipped is skipped, and
  its record carries only `ingredients[<n>].ingredientId` for that line, not the ingredient's own
  fault, which is already on the ingredient channel (`malformed-ingredient.json`). *(changed in
  002)*

### Skip records

- **CAT-016** A recipe skip record carries `index` (the entry's position in `recipes`, always
  present), `recipeId` (the entry's id if it was readable, otherwise null), `field` (a list, below)
  and `reason` (free text for diagnostics, never shown to a person and never asserted). `recipeId`
  is filled whenever the id was readable, even when the entry was skipped for another field.
  *(changed in 002)*
- **CAT-017** An ingredient skip record has the same shape: `index` in `ingredients`,
  `ingredientId` if readable, `field` and `reason`. *(changed in 002)*
- **CAT-018** A skipped entry records every field that failed, not the first one: `field` is a list
  of every independently checkable failure in that entry, on both channels. *(changed in 002)*
- **CAT-019** The list is sorted lexicographically by Unicode code point, with no locale-aware
  collator, before it is recorded, so both platforms emit the same list. A consequence that is
  correct and must not be "fixed" on one platform: `ingredients[10].measure` sorts before
  `ingredients[2].measure`, and `steps[12]` before `steps[3]`. Indices are not zero-padded. Every
  field path is ASCII (`multiple-failures.json`). *(changed in 002)*
- **CAT-020** A structural failure suppresses only the checks nested inside it, never its siblings.
  A recipe whose `ingredients` is absent, empty or not an array reports `ingredients` and no
  `ingredients[<n>]…` path, but its `name`, `descriptor`, `source`, `steps`, `updatedAt`,
  `deletedAt` and `ownerId` are still checked. A line that is not an object reports
  `ingredients[<n>]` alone. A `source` that is not an object reports `source` alone, and a `look`
  that is not an object reports `look` alone. A `look.garnish` that is not a list, or is longer than
  three, reports `look.garnish` alone; an item that is not an object reports `look.garnish[<n>]`
  alone; and an item with a bad `shape` reports no `fruit` path. A line's `alternatives` that is not a
  list reports `ingredients[<n>].alternatives` alone, and an alternative that is not an object reports
  `ingredients[<n>].alternatives[<m>]` alone (`accumulation-edges.json`, `source-fields.json`,
  `look-fields.json`, `line-choices.json`). *(changed in 028)*
- **CAT-021** An `id`, or an ingredient `name`, is reserved only by an entry that loads. A malformed
  entry reserves nothing, so it never costs a later valid entry its identity. A duplicate of a
  loaded entry is a fault like any other and accumulates with the entry's other faults: an
  ingredient that duplicates a loaded id and has a bad `category` reports `["category", "id"]`
  (`accumulation-edges.json`). *(changed in 002)*
- **CAT-022** `field` names a path to the smallest thing that failed, using array indices inside a
  collection: `ingredients[2].amount`, `steps[1]`, `source.url`,
  `look.glass`, `look.garnish[1].fruit`, `ingredients[0].alternatives[1].ingredientId`. A fault inside one line is never
  reported as a bare `ingredients`. A recipe entry that is not an object reports `recipe`; an
  entry in the top-level `ingredients` array that is not an object reports `ingredient` (never
  `ingredients[<n>]`, which means a line inside a recipe). A recipe's `steps` that is absent or not
  an array reports `steps`. Every other fault reports the key's own name (`name`, `descriptor`,
  `updatedAt`, `deletedAt`, `ownerId`, `id`, `category`, `color`). The full vocabulary, with the fixture
  that asserts each path, is the skip-reporting table below and the table in
  [expectations.md, "field names a path"](../contracts/expectations.md#field-names-a-path-not-a-field).
  *(changed in 028)*

#### Skip reporting

The table below is every rule that contributes a path to `field`, across all format versions,
each with the fixture that asserts it. `make verify-rule-coverage` reads it: every row must name at
least one backticked fixture file that exists under `specs/contracts/fixtures/`. All the rules in
it accumulate and sort as [CAT-018](#skip-records) and [CAT-019](#skip-records) say. *(changed in 010)*

| Failure | contributes to `field` | Asserted by |
|---|---|---|
| An entry in the top-level `ingredients` array is not an object | `ingredient` | `unreadable-entries.json` |
| Ingredient `id` absent, not a string, or not a well-formed UUID | `id` | `unreadable-entries.json` |
| Ingredient `id` duplicating a **loaded** ingredient, compared case-insensitively | `id` | `accumulation-edges.json`, `mixed-case-ids.json` |
| Ingredient `name` absent, not a string, blank, or duplicating a loaded ingredient's name after normalisation | `name` | `accumulation-edges.json`, `unreadable-entries.json` |
| Ingredient `category` outside the eight values, or not a string | `category` | `malformed-ingredient.json` |
| Ingredient `category` present but blank | `category` | `accumulation-edges.json` |
| Ingredient `color` present and `null`, not a string, or not `#` and six hex digits ([CAT-071](#ingredients)) | `color` | `ingredient-colors.json` |
| An entry in `recipes` is not an object | `recipe` | `unreadable-entries.json` |
| Recipe `id` absent, not a string, or not a well-formed UUID | `id` | `unreadable-entries.json` |
| Recipe `id` duplicating a **loaded** recipe | `id` | `accumulation-edges.json` |
| Recipe `name` absent, not a string, or blank | `name` | `accumulation-edges.json`, `source-fields.json` |
| Recipe `descriptor` absent, not a string, or blank | `descriptor` | `accumulation-edges.json` |
| Recipe `ingredients` absent, empty, or not an array | `ingredients` | `accumulation-edges.json`, `one-malformed-entry.json` |
| Recipe `steps` absent or not an array | `steps` | `unreadable-entries.json` |
| Step at index *n* blank, whitespace-only, or not a string | `steps[<n>]` | `multiple-failures.json` |
| `updatedAt` absent, `null`, or ill-formed | `updatedAt` | `unreadable-entries.json` |
| `deletedAt` absent | `deletedAt` | `absent-metadata-key.json` |
| `ownerId` absent | `ownerId` | `absent-metadata-key.json` |
| A line in a recipe's `ingredients` array is not an object | `ingredients[<n>]` | `unreadable-entries.json` |
| Line's `ingredientId` absent or not a well-formed UUID | `ingredients[<n>].ingredientId` | `unreadable-entries.json` |
| Line names an ingredient that did not load (absent from `ingredients`, or skipped) | `ingredients[<n>].ingredientId` | `dangling-reference.json`, `malformed-ingredient.json`, `empty-ingredients.json` |
| Line's `amount` present and not a JSON number greater than 0, at most 10000, that is a multiple of 0.25 (a string, a boolean, `0` and `22.4` are faults) | `ingredients[<n>].amount` | `line-fields-iba.json`, `line-fields-v3.json`, `multiple-failures.json` |
| Line's `amount` on an `ml` line not a multiple of 0.5 | `ingredients[<n>].amount` | `line-fields-iba.json` |
| Line's `amount` with a fractional part on a count, `dash`, `drop`, `shot` or `g` line | `ingredients[<n>].amount` | `line-choices.json`, `line-fields-iba.json`, `line-fields-v3.json` |
| Line's `unit` is `splash`, `pinch` or `top` and the line has an `amount` | `ingredients[<n>].amount` | `line-fields-iba.json` |
| Line's `unit` present and not one of `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`, `g` | `ingredients[<n>].unit` | `line-fields-iba.json`, `line-fields-v3.json` |
| Line's `unit` is `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot` or `g` and `amount` is absent or `null` | `ingredients[<n>].unit` | `line-choices.json`, `line-fields-iba.json`, `line-fields-v3.json` |
| Line has a `measure` key, whatever its value, `null` included | `ingredients[<n>].measure` | `line-fields-v3.json` |
| Line's `preparation` present, not `null`, and not a non-blank string | `ingredients[<n>].preparation` | `unreadable-entries.json` |
| Line's `brand` present, not `null`, and not a non-blank string ([CAT-073](#lines)) | `ingredients[<n>].brand` | `line-choices.json` |
| Line's `alternatives` present, not `null`, and not a list ([CAT-072](#lines)) | `ingredients[<n>].alternatives` | `line-choices.json` |
| An alternative that is not an object | `ingredients[<n>].alternatives[<m>]` | `line-choices.json` |
| An alternative's `ingredientId` absent, not a well-formed UUID, naming no loaded ingredient, or naming the line's own ingredient or an earlier alternative's | `ingredients[<n>].alternatives[<m>].ingredientId` | `line-choices.json` |
| An alternative's `brand` present, not `null`, and not a non-blank string | `ingredients[<n>].alternatives[<m>].brand` | `line-choices.json` |
| Recipe `source` present, not `null`, and not an object | `source` | `source-fields.json` |
| `source.name` absent, not a string, or blank | `source.name` | `source-fields.json` |
| `source.edition` present, not `null`, and not a non-blank string | `source.edition` | `source-fields.json` |
| `source.collection` present, not `null`, and not a non-blank string | `source.collection` | `source-fields.json` |
| `source.url` present, not `null`, and not a web address ([CAT-044](#sources)) | `source.url` | `source-fields.json` |
| Recipe `look` present and `null` or not an object | `look` | `look-fields.json` |
| `look.glass` absent, `null`, not a string, or not one of the glasses ([CAT-062](#looks)) | `look.glass` | `look-fields.json` |
| `look.garnish` present and `null` or not a list | `look.garnish` | `look-fields.json` |
| `look.garnish` longer than three, and then no item is checked | `look.garnish` | `look-fields.json` |
| A garnish that is not an object | `look.garnish[<n>]` | `look-fields.json` |
| A garnish's `shape` absent, `null`, not a string, or not one of the shapes ([CAT-062](#looks)) | `look.garnish[<n>].shape` | `look-fields.json` |
| A peel's or slice's `fruit` absent, `null`, not a string, or not one of the fruits | `look.garnish[<n>].fruit` | `look-fields.json` |
| A `fruit` key on any other shape, even `null` | `look.garnish[<n>].fruit` | `look-fields.json` |
| A garnish the same as an earlier one ([CAT-070](#looks)) | `look.garnish[<n>]`, the later one | `look-fields.json` |
| A second rim ([CAT-070](#looks)) | `look.garnish[<n>]`, the later one | `look-fields.json` |
| `look.color` absent, `null`, not a string, or not `#` and six hex digits | `look.color` | `look-fields.json` |
| `look.ice` present and `null`, not a string, or not one of the kinds of ice ([CAT-069](#looks)) | `look.ice` | `look-fields.json` |

The "Asserted by" column says that a fixture claims the rule; it does not prove the fixture
exercises it (`verify-rule-coverage.py` states the same limit). On 2026-12-26 every
row was checked to name a fixture that carries at least one form of its fault.

### What counts as a bad string

- **CAT-023** A **required** string field is a fault when it is absent, not a string, empty, or
  whitespace-only. An **optional** string field (a line's `preparation` and `brand`, an
  alternative's `brand`, `source.edition`, `source.collection`) is a fault only when it is present, not `null`, and fails those tests;
  absent and `null` both mean none. Whitespace-only counts as blank because it renders as a
  defect, not as nothing. *(changed in 028)*
- **CAT-024** A string that loads is kept exactly as written: names, descriptors, steps,
  preparations and source parts are not trimmed or re-cased by the decoders. *(changed in 009)*

### Identifiers

- **CAT-025** Every identifier in the document (an ingredient's `id`, a recipe's `id`, a line's
  `ingredientId`, a recipe's non-null `ownerId`) is a UUID in the 8-4-4-4-12 hexadecimal form.
  *(changed in 002)*
- **CAT-026** Identifiers compare case-insensitively on both platforms. A decoder canonicalises
  every identifier it reads to lower case before it is compared, stored or used as a key, so a
  line naming `A1000000-…` resolves to an ingredient declared `a1000000-…`, and a second ingredient
  differing from a loaded id only in case is a duplicate (`mixed-case-ids.json`).
  `scripts/verify-references.py` compares the same way. *(changed in 002)*
- **CAT-027** An ingredient's or recipe's `id` is stable across app versions forever: a pantry mark
  or favorite written today names it next year. A catalog change that keeps the thing keeps its id.
  *(changed in 010)*

### Ingredients

- **CAT-028** An ingredient entry is an object with `id` (required, a UUID, unique among loaded
  ingredients), `name` (a required string: the one canonical name shown everywhere the ingredient
  appears, 002 FR-006), `category` (required, one value from [CAT-029](#ingredients)), `color` (optional,
  [CAT-071](#ingredients)), `alwaysOwned` (optional, [CAT-074](#ingredients)) and `liquor` (optional,
  [CAT-076](#liquors)). *(changed in 015)*
- **CAT-029** `category` is one of exactly eight wire values: `spirit`, `liqueur`, `mixer`, `juice`,
  `syrup`, `bitters`, `garnish`, `other`. Any other value, a blank value, or a value that is not a
  string is a fault; it is never coerced to `other`. Adding a ninth value is a format change.
  What each category covers, and its label, are in [pantry](./pantry.md). *(changed in 002)*
- **CAT-030** No two loaded ingredients share a name after the ingredient-name normalisation (trim,
  canonical decomposition, combining marks U+0300 to U+036F removed, `ß` and `ẞ` expanded to `ss`,
  lower-cased; defined in [pantry](./pantry.md)). An entry whose normalised name equals a loaded
  entry's reports `name`. *(changed in 002)*
- **CAT-031** An ingredient that no recipe references is valid: it loads, and no check fails on it
  (002 FR-029, `unreferenced-ingredient.json`). *(changed in 002)*
- **CAT-071** An ingredient's `color` is based on the real thing's: `#` and six hex digits, upper or
  lower case, never a name. An absent key means `#ABABB0`, the default look's color
  ([CAT-064](#looks)), and is not a fault. Any other value, `null` included, is an ingredient fault
  ([CAT-011](#failure-semantics)) that reports `color` (`ingredient-colors.json`). Every shipped
  ingredient that isn't always owned ([CAT-074](#ingredients)) has a color, and an always-owned one has
  none: its own made light and vivid, or a light, playful one where it is clear or
  white. Near-black (`#17171B`) has at least 4.5 to 1 contrast with each. Lemon, Lime and Orange have
  the color of their slice's rind in a drink's drawing ([drawings](./drawings.md), DRW-010).
  *(changed in 028)*
- **CAT-074** An ingredient with `alwaysOwned` is one everybody has. Only a JSON `true` means so.
  Every other value means no and is never a fault: an absent key, `false`, `null`, and malformed values
  such as `"yes"` (`line-choices.json`). The shipped catalog's are Water and
  Cracked ice. *(added in 028)*

### Liquors

- **CAT-076** The top-level `liquors` lists the broad kinds of spirit, each an object with a `name`
  and a `color` (`#` and six hex digits), and an ingredient's `liquor` holds the name of the one it is.
  They are only used for filtering, so nothing about them is a fault, skips anything or is reported.
  `liquors` that is absent, `null` or not a list means no liquors. An entry that is not an object, or
  whose `name` is absent, blank or not text, is left out. An entry whose `color` is absent or
  malformed is kept, with `#ABABB0`. A second entry with the same name is left out. An ingredient
  whose `liquor` is absent, `null`, not text or not a listed name has none, and loads. Names match
  exactly, case included (`liquors.json`). *(added in 015)*

### Recipes

- **CAT-032** A recipe entry is an object with these keys. *(changed in 021)*
  - `id`: required, a UUID, unique among loaded recipes.
  - `name`: a required string.
  - `descriptor`: a required string, one short phrase.
  - `source`: optional ([CAT-043](#sources)).
  - `look`: optional ([CAT-061](#looks)).
  - `ingredients`: a required array of at least one line ([CAT-034](#lines)). A recipe with no
    lines is malformed (`one-malformed-entry.json`).
  - `steps`: a required array of strings, in order. It may be empty (a drink built in the glass),
    but every entry must be a non-blank string.
  - `updatedAt`: required, an ISO 8601 UTC timestamp, never `null`.
  - `deletedAt`: the key is required; its value is `null` or an ISO 8601 UTC timestamp.
  - `ownerId`: the key is required; its value is `null` (owned by the bundled catalog) or a UUID.
  - `updatedAt`, `deletedAt` and `ownerId` are inert in the app: they exist so that sync needs no
    migration (001 FR-016), and no value of them changes whether or how a recipe is shown.
- **CAT-033** An **absent** `deletedAt` or `ownerId` key is a fault even though `null` is a legal
  value: `null` means "not deleted" or "the catalog's", while an absent key means something dropped
  it (`absent-metadata-key.json`). *(changed in 002)*

### Lines

- **CAT-034** A line is an object in a recipe's `ingredients` array. It has one required key,
  `ingredientId`, and six optional keys, `amount`, `unit`, `preparation`, `optional`, `brand` and
  `alternatives`; for each
  optional key an absent key and an explicit `null` mean the same thing, none. Lines are in array
  order and have no identity of their own. A line carries no name: the name shown is the resolved
  ingredient's canonical name. The measure and the preparation belong to the line, not the
  ingredient, so one ingredient can carry a different measure in every recipe. *(changed in 028)*
- **CAT-035** `ingredientId` must be a well-formed UUID naming an ingredient that loaded. An absent,
  malformed or unresolvable `ingredientId` all report `ingredients[<n>].ingredientId`. The same holds for
  an alternative's ([CAT-072](#lines)). *(changed in 028)*
- **CAT-036** `amount`, when present and not `null`, is a JSON number (not a string, not a boolean)
  greater than 0 and at most 10000 that is a whole multiple of 0.25. The multiple is checked
  exactly: the decoder multiplies by 4 and requires an integer, so `22.5` is accepted and `22.4` is
  not. `60` and `60.0` are the same amount. After decoding, both platforms hold an amount as an
  integer number of quarters (`amount × 4`), never as floating point. *(changed in 010)*
- **CAT-037** `unit`, when present and not `null`, is one of eleven wire values: `ml`, `dash`, `drop`,
  `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`, `g`. Any other value, or a
  value that is not a string, is a `unit` fault. An absent or `null` unit with an amount means a
  count. *(changed in 028)*
- **CAT-038** `amount` and `unit` must form one of these combinations; anything else is a fault as
  the skip-reporting table says. How each is shown and spoken is in [units](./units.md).
  *(changed in 028)*

  | `unit` | `amount` | Meaning |
  |---|---|---|
  | `ml` | required, a multiple of 0.5 | a volume; the only unit that converts |
  | `dash`, `drop` | required, whole | a small count |
  | `barspoon`, `teaspoon`, `tablespoon` | required, a multiple of 0.25 | spoon measures |
  | `shot` | required, whole | a bar's shot |
  | `g` | required, whole | grams; a weight never converts |
  | `splash`, `pinch`, `top` | must be absent | an amount the drink defines by taste or by the glass |
  | none | whole | a count |
  | none | absent | no measure |

- **CAT-039** When a line breaks more than one measure rule, each key is judged once and both
  platforms report the same paths. `unit` is judged first. With an unknown `unit`, the rules that
  depend on the unit are skipped and `amount` is checked only as a positive multiple of 0.25 up to
  10000: `2.5` with `"oz"` reports `unit` alone, `0.3` with `"oz"` reports both. A bad `amount`
  still counts as an amount, so it is never also reported as a `unit` with no amount. A `splash`,
  `pinch` or `top` line with an amount reports `amount`, not `unit` (`line-fields-iba.json`).
  *(changed in 010)*
- **CAT-040** `preparation`, when present and not `null`, is a non-blank string naming the form the
  ingredient takes in this recipe (`peel`, `wedge`, `slice`, `twist`, `sprig`, `cube`, `rim` and
  the like). It is free text, not a closed list. *(changed in 027)*
- **CAT-041** Only a JSON `true` makes a line optional. Every other value means required and is
  never a fault: `false`, an absent key, `null`, and malformed values such as `"yes"` or `1`
  (`line-fields-v3.json`). Which lines count as required for matching is in
  [matching](./matching.md). *(changed in 008)*
- **CAT-042** A line with a `measure` key is a fault, whatever its value and even when it is `null`,
  so that a catalog half converted from version 2 cannot load quietly. *(changed in 008)*
- **CAT-072** A line's `alternatives` is a list of objects, each with an `ingredientId` and optionally a
  `brand`: what the line accepts besides its own ingredient. An absent key, `null` and an empty list
  all mean none. The line's **choices** are its own ingredient, then its alternatives in order. An
  alternative's `ingredientId` follows [CAT-035](#lines) and is neither the line's own nor an earlier
  alternative's, compared as [CAT-026](#identifiers) says and even when the earlier one has a fault. An alternative that names a skipped
  ingredient skips the recipe ([CAT-015](#failure-semantics)). The decoders read only as many
  entries as the limit allows ([CAT-075](#lines)). How they are matched is in [matching](./matching.md) and how they are
  shown in [units](./units.md) (`line-choices.json`). *(added in 028)*
- **CAT-073** A line, and each alternative, may name a `brand`: a non-blank string, kept as written.
  An absent key or `null` means none. The recipe screen shows it ([recipes](./recipes.md), REC-089); 21 shipped lines in 18 drinks have one
  (`line-choices.json`). *(added in 028)*
- **CAT-075** A line has at most 2 alternatives. A decoder reads the first 2 entries of
  `alternatives` and ignores the rest, faults included: the recipe loads, the person sees nothing,
  and each line cut short is reported once on the *Alternatives dropped* channel
  ([diagnostics](../contracts/diagnostics.md)), unless the recipe is skipped. The first 2 are judged
  as CAT-072 says, and a faulty one isn't replaced by the third. A shipped line with more fails the
  build's checks. The number is one constant in each app and `MAX_ALTERNATIVES` in
  `scripts/verify-references.py`, which fails when the three differ; changing it needs no new
  format. *(added in 028)*

### Sources

- **CAT-043** A recipe's `source` is optional. An absent key or `null` means the recipe has no
  source, which is not a fault. Otherwise it is a JSON object with the keys below. Source faults
  are recipe-level faults on the recipe channel; there is no separate channel. *(changed in 009)*
  - `name`: required inside `source`, a non-blank string, shown as written.
  - `edition`: optional, a non-blank string; free text (a year, "2024 revision").
  - `collection`: optional, a non-blank string; a named group within the source. Not checked
    against any list.
  - `url`: optional, a web address ([CAT-044](#sources)). It never changes the words of the source
    line, only whether the line is a link ([recipes](./recipes.md)).
- **CAT-044** A **web address** is a string that this pattern matches as a whole, case-sensitively,
  character by character (by Unicode scalar on iOS), and not each platform's URL parser, because
  the parsers accept different strings. It allows `https` only, needs a dotted host, and allows no
  port, user name, space or unescaped non-ASCII character. Each platform's decoder test asserts the
  cases in the table. *(changed in 009)*

  ```text
  https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?
  ```

  | `url` | |
  |---|---|
  | `https://iba-world.com` | accepted |
  | `https://iba-world.com/cocktails/all-cocktails/?page=2#top` | accepted |
  | `https://example.com/caf%C3%A9` | accepted |
  | `http://iba-world.com` | fault |
  | `iba-world.com` | fault |
  | `https://` | fault |
  | `https://localhost/` | fault |
  | `https://iba-world.com/a b` | fault |
  | `https://example.com/%zz` | fault |
  | `https://iba-world.com/` followed by a line break | fault |
  | `javascript:alert(1)` | fault |
  | an empty string, or `3` (a number) | fault |

### Looks

- **CAT-061** A recipe's `look` says how its drink is drawn. It is optional; when present it is a
  JSON object with `glass` (required, a string from [CAT-062](#looks)), `ice` (optional, a string
  from [CAT-069](#looks)), `garnish` (optional, a list of up to three garnishes; an absent key or an
  empty list means none) and `color` (required, the drink's color: `#` and six hex digits, upper or
  lower case, never a name). A garnish is an object with a `shape` and, for a peel or a slice, a
  `fruit`, both from CAT-062. *(changed in 024)*
- **CAT-062** The lists are closed, and their values are matched exactly, case included. Glasses:
  `cocktail`, `martini`, `rocks`, `highball`, `flute`, `wine`, `goblet`, `mug`, `julep`,
  `hurricane`, `tiki`. Garnish shapes: `peel`, `slice`, `cherry`, `pineapple`, `berry`, `mint`,
  `celery`, `salt-rim`, `sugar-rim`, `passion-fruit`. Fruits, which `peel` and `slice` must have and
  no other shape may: `lemon`, `lime`, `orange`, `grapefruit`. A look names the fruit, never its
  color. Adding a value is a format change. What each is drawn as is in [drawings](./drawings.md)
  (DRW-004 to DRW-008). *(changed in 024)*
- **CAT-063** A `look` that is present and `null` or not an object is a fault, and so, inside it, is
  a missing, `null`, non-string or unlisted `glass`; a `null`, non-string or unlisted `ice`; a
  missing, `null`, non-string or malformed `color`; and a `garnish` that is `null`, not a list or
  longer than three, or has an item that is not an object, has a missing, `null`, non-string or
  unlisted `shape`, is a `peel` or `slice` with a missing, `null`, non-string or unlisted `fruit`,
  is any other shape with a `fruit` key (even `null`), or breaks CAT-070. Each skips the recipe, like
  any recipe fault ([CAT-012](#failure-semantics)), with the paths in the skip-reporting table; every
  bad key is reported (`look-fields.json`). *(changed in 024)*
- **CAT-070** Two garnishes of one look can't be the same, the same shape and, where it takes one,
  the same fruit, and a look can't have both a `salt-rim` and a `sugar-rim`. The later of the two is
  the fault. Only items with no fault of their own are compared. Any other combination is accepted,
  two slices or two peels of different fruits among them (`look-fields.json`). *(added in 024)*
- **CAT-064** A recipe with no `look` key has the default look, which is not a fault: a `cocktail`
  glass, so no ice ([CAT-069](#looks)), no garnish and the color `#ABABB0`, the same on both
  platforms (`look-fields.json`). *(changed in 024)*
- **CAT-069** The kinds of ice are `none`, `cubes`, `large` (one large cube) and `crushed`, matched
  exactly, and any of them goes with any glass. Adding a value is a format change. A look with no
  `ice` has its glass's own, which is not a fault: `cubes` in `rocks`, `highball` and `mug`,
  `crushed` in `julep`, and `none` in the others (`look-fields.json`). A flute's bubbles are part of
  the glass, not ice. *(added in 024)*

### Shades

- **CAT-066** Both apps work out a drink's shades from its look's one `color` by the same rule, and
  keep its hue. The color is read as sRGB and converted to CIELAB (D65). Each shade takes the
  lightness (L*) in the table and the color's own chroma or the table's limit, whichever is smaller.
  A result outside sRGB has its chroma reduced in steps of 1% of that starting chroma until it fits,
  to 0 if needed; each linear channel may be over or under by 0.0001, and is then clamped. Each
  channel is rounded to the nearest whole number from 0 to 255, halves up. A color with no chroma
  gives grey shades. *(changed in #253)*

  | Shade | Light: L*, chroma limit | Dark: L*, chroma limit |
  |---|---|---|
  | `card` | 96, 12 | 9, 12 |
  | `header` | 88, 35 | 26, 35 |
  | `text` | 9, 20 | 93, 12 |
  | `quietText` | 30, 25 | 80, 18 |
  | `strong` | 39, 60 | 76, 60 |

  | Shade | Both appearances: L*, chroma limit |
  |---|---|
  | `ice` | the color's own L* plus 45% of the way to 100, 45 |
  | `stem` | 67, 35 |

  Why CIELAB: it writes the same color as the hex as lightness, chroma (how vivid it is) and hue, and
  its lightness follows what people see, which RGB's and HSL's don't. So a set lightness gives about
  the same contrast for every drink. White on the light `strong` is about 6.7 to 1 for any color; an
  HSL lightness of 39% would give 4.2 for `#D9780F` and 2.6 for `#E8D21A`, under the 4.5 needed. The
  catalog still stores hex, because design tools and color pickers use it, it is always a color a
  screen can show, and it is one exact whole number. The numbers in these tables are HomeBar's design
  choices; those in CAT-067 are the published sRGB and CIELAB (D65) ones. One known limit: a strong
  blue turns slightly purple when lightened, so `#1A3CE8` gives the ice `#A393E3`.

- **CAT-067** Both apps use double precision and these constants. sRGB to linear is `v / 12.92` up to
  0.04045, else `((v + 0.055) / 1.055) ^ 2.4`; back is `12.92 v` up to 0.0031308, else
  `1.055 v ^ (1 / 2.4) - 0.055`. The white is 0.95047, 1, 1.08883. CIELAB's ε is 216 / 24389 and its
  κ is 24389 / 27. *(changed in 021)*

  | Linear RGB to XYZ | R | G | B |
  |---|---|---|---|
  | X | 0.4124564 | 0.3575761 | 0.1804375 |
  | Y | 0.2126729 | 0.7151522 | 0.0721750 |
  | Z | 0.0193339 | 0.1191920 | 0.9503041 |

  | XYZ to linear RGB | X | Y | Z |
  |---|---|---|---|
  | R | 3.2404542 | -1.5371385 | -0.4985314 |
  | G | -0.9692660 | 1.8760108 | 0.0415560 |
  | B | 0.0556434 | -0.2040259 | 1.0572252 |

- **CAT-068** `shade-cases.json` lists colors with all their shades, and the default look's color.
  Both apps match every channel to within 1. Changing a number in CAT-066 or CAT-067 changes the
  fixture and both apps in one pull request; it is not a format change, since no document changes.
  Shades meet the contrast [021's design contract](../021-visual-design/contracts/design.md#contrast)
  asks of them, for every shipped look and every color in the fixture. *(changed in 021)*

### The shipped catalog

- **CAT-045** Both shipped copies are at format 11 and hold exactly 105 recipes of the IBA's list and
  136 ingredients, of which Water and Cracked ice are always owned. 73 lines in 56 of the recipes have an alternative. They list ten liquors, and every spirit
  is one of them ([CAT-076](#liquors)). 90 recipes are the IBA dataset's `iba-web/iba-cocktails-web.json`
  (rasmusab/iba-cocktails at commit `9148d33`, the March 2023 snapshot), under the names in 010
  research R5. 15 were read from the IBA's site on 2026-12-28. All of them load on both platforms
  with no recipe or ingredient skipped. Each platform's tests decode its own shipped copy and assert
  those counts, which turns a skipped entry into a test failure rather than silent loss.
  *(changed in 015)*
- **CAT-046** Every shipped recipe carries `"source": { "name": "IBA Official Cocktails",
  "edition": "2023", "url": "https://iba-world.com/cocktails/all-cocktails/" }`, with no
  `collection`. The 15 read from the IBA's site carry `"edition": "2026"`, the year they were read,
  because the site shows none. The IBA's three groups appear nowhere in the catalog, the data files
  or the apps. *(changed in 022)*
- **CAT-047** The shipped catalog lists recipes A to Z by name, ignoring case and accents: names
  compare by code point after canonical decomposition, removal of combining marks and case
  folding, so Piña Colada comes before Pisco Sour. How the recipe list orders what it shows is in
  [recipes](./recipes.md). *(changed in 010)*
- **CAT-048** Each shipped recipe's lines are its source's lines (the dataset's, or those read from
  the IBA's site) mapped through `data/ingredient-map.json`, with any name mapped to nothing removed (none is today),
  then the lines from `data/method-lines.json` (the Zombie's cracked ice), followed by its garnish lines from `data/garnish-lines.json`, in that order.
  A line whose wording's entry in the map has a `brand` carries it, on that ingredient and not on
  its alternatives. A required line whose ingredient is in the map's `swaps` also lists
  what that entry accepts, as its `alternatives`; an optional line doesn't. Amounts and units are the
  source's, encoded as [CAT-036](#lines) to [CAT-039](#lines) allow, never
  rounded or converted; the dataset's "few" becomes 2 for dashes and 3 for drops, a range becomes its
  lower number, and a site line with no unit, where ml is clear, is in ml. Where the map marks a
  count `countInPreparation`, the preparation says how much and the line has no amount (the Sherry
  Cobbler's `half wheel` of orange and of lemon). A garnish line has an amount only when the garnish
  table gives it a count (the Espresso Martini's 3 coffee beans and the Three Dots and a Dash's 3
  cocktail cherries). A garnish the IBA calls a zest is a `twist` here, in its line and in the
  recipe's steps, because at home zest usually means grated peel. No shipped line or step says
  "zest". Lines a source marks "(optional)", and garnish lines the garnish table marks
  optional, carry `"optional": true`; no shipped line writes `"optional": false`.
  *(changed in 028)*
- **CAT-049** The 21 recipes and 69 ingredients that carried over from the catalog before 010 keep
  their ids; new ids are UUIDv5 values recorded in the data files (`data/ingredient-map.json`
  states the namespaces; the 15 read from the IBA's site take the `iba-2026/` prefix).
  *(changed in 022)*
- **CAT-050** Every shipped recipe has a descriptor and at least one step written for HomeBar, not
  copied from the source: no descriptor or step shares a run of 8 or more consecutive words with
  the dataset's `method` or `garnish` text, or, for the 15 read from the IBA's site, with any text of
  their pages. Where the IBA recipe offers an alternative that is a different HomeBar
  ingredient, the line accepts it, and the steps name it too (Old Fashioned and Boulevardier: rye; New York
  Sour: bourbon; Old Cuban: Prosecco; Suffering Bastard: brandy). For HomeBar's own swaps the steps name
  only what the recipe asks for. HomeBar uses no IBA photo,
  video, logo or descriptive text; the IBA's name appears only as a factual credit.
  *(changed in 028)*
- **CAT-060** A shipped recipe's steps do not state how much of an ingredient to use: a step names
  the ingredient ("Add the Angostura bitters"), and the amount is on its ingredient line, where the
  quantity multiplies it. Garnish cuts ("half slice"), the ratio of a mix, "fill with ice" and
  using part of an ingredient early (the Mojito's "a little soda water") are not amounts in this
  sense. *(changed in 028)*
- **CAT-051** Every shipped recipe has the same `updatedAt`, the value in `data/recipe-text.json`
  (`2026-12-31T23:30:00Z`), changed by hand when the catalog's content changes, and `null`
  `deletedAt` and `ownerId`. *(changed in 015)*

### Where the shipped catalog comes from

- **CAT-052** The shipped catalog is generated, not hand-edited. Its inputs are the committed files
  in [`specs/data/iba/`](../data/iba/) (moved from 010's folder by 018), which are repository-only
  and never shipped: *(changed in 015)*
  - `iba-lines.json`: the dataset's lines (quantity, unit, ingredient name, optional flag) for each
    drink, A to Z, with the dataset address and commit; none of the IBA's prose.
  - `iba-site-lines.json`: the same for the drinks read from the IBA's site, with the list's
    address, the date read and each drink's page address. `ingredient` is the IBA's wording, brand
    included; no other key is allowed, so none of a page's prose gets in.
  - `ingredient-map.json`: each source ingredient name mapped to a HomeBar ingredient or dropped
    (`null`), with a preparation, a note and, where CAT-048 says, `countInPreparation`, and where the wording names one, a `brand`; the `swaps`, each
    an ingredient a recipe asks for and the ones to accept instead; the 136
    ingredients with id, name, category and color, or `alwaysOwned` and no color for Water and Cracked
    ice, and each spirit's `liquor`; the `liquors`, each with its name and color, written to the
    catalog as they are; and a
    note on how new ids were made. Changing an ingredient's color is an edit here.
  - `method-lines.json`: the lines a source measures only in its method, by drink, each with exactly
    an ingredient, an amount, a unit, a preparation (or `null`) and whether it is optional. It is a file
    of its own because `iba-lines.json` is regenerated from the dataset.
  - `garnish-lines.json`: each drink's garnish lines (ingredient, an optional count, preparation,
    optional).
  - `recipes.json`: each IBA name with its display name, id and the earlier recipe it replaces, A
    to Z by display name.
  - `recipe-text.json`: the catalog's `updatedAt` and each recipe's descriptor and steps.
  - `looks.json`: each shipped recipe's look ([CAT-061](#looks)), matched to the recipe by id, with
    the recipe's name for readers. Changing a drink's color is an edit here. A look states its `ice`
    only where the recipe's steps serve it with other than its glass's own
    ([CAT-069](#looks)): cracked and pebble ice are `crushed`, and a blended drink has `none`. A
    look's `garnish` is the catalog's list of garnishes, each a `shape` and, for a peel or slice, a
    `fruit`.
    *(changed in 028)*
- **CAT-053** `scripts/convert-iba-catalog.py` writes both copies from those files alone, with no
  network, deterministically: two runs produce byte-identical output (two-space indent, UTF-8 with
  non-ASCII kept, a final newline). It fails, writing nothing, on any of: a source ingredient name
  with no mapping (names are NFC-normalised and trimmed before lookup), a mapped name missing from
  the ingredient list, an unknown unit, a quantity it cannot encode under [CAT-038](#lines), a
  drink missing from or extra in any data file, a drink in both line files, a duplicate drink, recipe
  name, ingredient name or id, `recipes.json` out of A to Z order, an `updatedAt` not of the form
  `2026-12-25T00:00:00Z`, a recipe without a descriptor or a non-empty list of non-blank steps, a
  look [CAT-065](#build-time-checks) refuses, a JSON object that repeats a key, an
  `iba-site-lines.json` with a `read` that is not a date, a `page` that is not an `https` address on
  `iba-world.com` or a key it does not have (or lacking one), and `countInPreparation` on a line
  that is not a count with a preparation, a `brand` that isn't a non-blank string, an ingredient with an
  `alwaysOwned` that isn't `true` or with both that and a color, a `method-lines.json` that isn't an
  object of non-empty lists, or whose line lacks a key, has another, names an ingredient that isn't
  listed, has a unit that takes no amount or is unknown, an amount that isn't a number
  [CAT-038](#lines) allows, a blank preparation or an `optional` that isn't `true` or `false`, or a `swaps` entry that names an unknown ingredient, accepts
  itself or one twice, or repeats another entry's ingredient. `--check` compares instead of writing. `--extract`
  regenerates `iba-lines.json` from a local checkout of the dataset. `--check-text` runs the
  copied-words check of [CAT-050](#the-shipped-catalog) against that checkout, against saved copies
  of the 15 pages (`--pages`), or both. Neither is part of `make test`, and the pages are never
  committed. *(changed in 028)*
- **CAT-054** The dataset's MIT copyright and permission notice ships in three byte-identical
  copies: `THIRD_PARTY_NOTICES.md` in the repository, `ios/HomeBar/Resources/ThirdPartyNotices.txt`
  and `android/app/src/main/assets/third-party-notices.txt`. It names the dataset and commit and
  says that its MIT notice covers 90 recipes and that the other 15 were read from the IBA's site. It
  includes the line "HomeBar is not affiliated with or endorsed by the International Bartenders
  Association.", which `README.md` also carries. Each platform's tests check the bundled copy for
  the notice and that line. There is no acknowledgements screen. *(changed in 022)*

### Build-time checks

- **CAT-055** `make verify-catalog` fails unless the two catalog copies are byte-identical, and
  unless both bundled notices files are byte-identical to `THIRD_PARTY_NOTICES.md`.
  *(changed in 010)*
- **CAT-056** `make verify-conversion` (`convert-iba-catalog.py --check`) fails if either catalog
  copy differs from what the data files produce, so a hand edit to a shipped copy fails the build.
  *(changed in 010)*
- **CAT-057** `make verify-references` (`scripts/verify-references.py`) reads both copies and fails,
  naming what it found, when: *(changed in 015)*
  1. `schemaVersion` is not 11, or the document lacks an `ingredients` or `recipes` array;
  2. an ingredient is not an object, has an `id` that is missing or not a UUID, or duplicates
     another ingredient's id (compared case-insensitively);
  3. two ingredients share a name after the normalisation of [CAT-030](#ingredients), or a name is
     missing or blank;
  4. a `category` is outside the eight values; an ingredient has an `alwaysOwned` that isn't `true`; an
     always-owned ingredient has a `color`; or any other has no `color` or one
     [CAT-071](#ingredients) refuses (stricter than the decoders, which give a missing one the default), or one too dark for its
     near-black picture;
  5. a recipe is not an object or has no lines; a line is not an object, has an `ingredientId` that
     is missing, not a UUID, or not in `ingredients`, breaks the `amount` and `unit` combinations,
     carries a `measure` key, has a `preparation` that is present and blank, or has an `optional`
     that is present and not `true` or `false` (stricter than the decoders, which read a malformed
     `optional` as required: a typo is caught in CI), has a `brand` that is not a non-blank string, or
     has `alternatives` that [CAT-072](#lines) refuses or that are more than [CAT-075](#lines) allows;
  6. a recipe's `source` is present and not `null` but is not an object, lacks a non-blank `name`,
     has a key other than `name`, `edition`, `collection` and `url`, or has a `url` that is not a web
     address;
  7. two recipes' source names are equal after trimming, lower-casing and collapsing each run of
     whitespace, but not equal as written (`HomeBar` and `Homebar`). One source may have different
     `edition` and `url` values on different recipes;
  8. `liquors` is not a list; an entry there is not an object, lacks a non-blank name of its own or a
     valid color, or no ingredient uses it; a `spirit` ingredient has no `liquor` or one that isn't
     listed; or any other ingredient has one ([CAT-076](#liquors)).

  It deliberately does not fail on an ingredient no recipe references (002 FR-029). It does not
  check recipe-level fields (ids, names, descriptors, steps, timestamps); the shipped-catalog tests
  of [CAT-045](#the-shipped-catalog) cover those.
- **CAT-058** `make verify-rule-coverage` fails if a row of the skip-reporting table names no
  fixture, or names a fixture file that does not exist. `make verify-expectations` fails if a
  catalog fixture has no test at each platform's state layer; what each fixture must produce is in
  [expectations.md](../contracts/expectations.md). Both run in `make test`
  ([screenshots-and-ci](./screenshots-and-ci.md)). *(changed in 010)*
- **CAT-065** Every shipped recipe has a `look`. `convert-iba-catalog.py`, and so
  `make verify-conversion`, fails, naming the recipe, when a recipe has no look in `looks.json`,
  when a look breaks [CAT-063](#looks), when a recipe has two, or when a look's id belongs to no
  recipe (there it names the look). It also fails, naming the recipe and the key, when an entry in
  `looks.json` has a key other than `id`, `name`, `glass`, `ice`, `garnish` and `color`, or a garnish
  there has one other than `shape` and `fruit`; the decoders still ignore an unknown key in a
  catalog's `look` or garnish ([CAT-004](#the-document)). Each platform's shipped-catalog tests assert that no shipped
  recipe shows the default look. *(changed in 024)*

### The written format, and no JSON Schema

- **CAT-059** No JSON Schema describes the catalog: `specs/contracts/recipes.schema.json`, which
  still described format 1, was deleted without a `schemaVersion` bump because nothing decoded it.
  The format is defined by this area spec, the build checks above, and both decoders' fixture
  tests. Each decoder's source comment cites this area's rules for the version it supports (iOS
  `CatalogDecoder`, Android `Recipe`), and a change that bumps the format updates both comments.
  *(changed in 018)*

### Removed

None. This area is written for the first time here.

## Copy

None. This area has no screens.

## Contract versions

No script reads a catalog format version line, so none is written in the scripts' `**name**: n`
form. The catalog format is **version 11**: the `schemaVersion` both shipped copies carry, the only
value both decoders accept ([CAT-005](#version-handling)), and the value
`scripts/verify-references.py` and `scripts/convert-iba-catalog.py` hard-code. Every catalog
fixture is at version 11 except the refusal fixtures (`v1-document.json` to `v10-document.json`,
`unknown-schema-version.json` at 99) and `not-json.json`.

## Shared fixtures

All under `specs/contracts/fixtures/`. What each must produce, in counts and skip records, is in
[expectations.md](../contracts/expectations.md); this list says which rules each asserts.

| Fixture | Rules it asserts |
|---|---|
| `valid-minimal.json` | CAT-034, CAT-032, CAT-038, CAT-041, CAT-043: the happy path, a line with no measure, empty `steps`, a dash line, an optional line, a name-only source and a source with edition and collection |
| `empty-catalog.json` | CAT-010: no recipes and no ingredients is the empty state |
| `empty-ingredients.json` | CAT-003, CAT-010, CAT-014: every recipe dangles, both lists empty, no error |
| `one-malformed-entry.json` | CAT-012, CAT-016, CAT-032: one recipe with no lines skipped at index 1, the rest load |
| `dangling-reference.json` | CAT-014, CAT-035: an unresolvable line skips its recipe, every ingredient loads |
| `malformed-ingredient.json` | CAT-011, CAT-029, CAT-013, CAT-015: an unknown category skips one ingredient and cascades |
| `unreferenced-ingredient.json` | CAT-031: an ingredient no recipe uses loads |
| `mixed-case-ids.json` | CAT-026: case-insensitive resolution and duplicate detection |
| `multiple-failures.json` | CAT-018, CAT-019: every fault reported, sorted by code point (`[10]` before `[2]`) |
| `absent-metadata-key.json` | CAT-033: an absent `deletedAt` or `ownerId` key is a fault |
| `accumulation-edges.json` | CAT-018, CAT-021, CAT-020: ingredient faults accumulate, duplicates accumulate, a structural fault keeps its siblings |
| `unreadable-entries.json` | CAT-022, CAT-023, CAT-025, CAT-030, CAT-032, CAT-035, CAT-040: an entry or a line that is not an object, an unreadable id, a name repeated after normalisation, a blank preparation, `steps` that is not an array, a missing or ill-formed `updatedAt` |
| `ingredient-colors.json` | CAT-018, CAT-071: a color in upper or lower case and no color load, and each color fault reports `color`, beside another fault in the same entry too |
| `line-fields-v3.json` | CAT-036, CAT-041, CAT-037, CAT-038, CAT-042: JSON type checks on `amount`, malformed `optional` read as required, unknown unit, unit with no amount, leftover `measure` |
| `line-fields-iba.json` | CAT-036, CAT-037, CAT-038, CAT-039: every format 5 shape loads, and each combination fault reports the right path |
| `line-choices.json` | CAT-015, CAT-020, CAT-038, CAT-072 to CAT-074: alternatives, brands, grams and `alwaysOwned` load, and each of their faults reports its path |
| `source-fields.json` | CAT-043, CAT-044, CAT-020, CAT-004: sources present, null and absent, each source fault, an unknown key ignored beside a sibling fault |
| `look-fields.json` | CAT-004, CAT-020, CAT-061 to CAT-064, CAT-069, CAT-070: every good look and the default load, each look fault reports the right path, an unknown key inside `look` is ignored |
| `liquors.json` | CAT-076: each good entry and the default color, every entry left out, and every ingredient with no liquor |
| `shade-cases.json` | CAT-064, CAT-066 to CAT-068: the default look's color, and the shades of pale, mid, dark, grey, black, white and saturated colors |
| `v1-document.json`, `v2-document.json`, `v3-document.json`, `v4-document.json`, `v5-document.json`, `v6-document.json`, `v7-document.json`, `v8-document.json`, `v9-document.json`, `v10-document.json` | CAT-006: each earlier version is refused |
| `unknown-schema-version.json` | CAT-006, CAT-007: an unknown version is refused |
| `not-json.json` | CAT-009: not JSON is the error state, never the empty state |

The shipped catalog itself is asserted by each platform's shipped-catalog tests (iOS
`ShippedCatalogTests.swift`, `ShippedCatalogSiteTests.swift` and `CatalogClientTests.swift`, Android `ShippedCatalogTest.kt`):
CAT-045 to CAT-051, CAT-054 and CAT-065.

## Differences from the code

Found on 2026-12-26 by reading `CatalogClient.swift`, `CatalogLineDecoder.swift`, `Recipe.swift`,
`Ingredient.swift` and `IngredientName.swift` on iOS, and `CatalogRepository.kt`, `Recipe.kt` and
`Ingredient.kt` on Android, against every rule above, and by running the catalog `verify-*` scripts.
None of these is asserted by a shared fixture.

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| CAT-016 | A skip record carries the entry's id "if it was readable", and identifiers are canonicalised to lower case before they are stored | Records the id only when it is a well-formed UUID (`UUID(uuidString:)`), otherwise `nil` (`CatalogClient.swift`, `entryId`) | Records any string `id` as written, malformed or not, in its original case (`CatalogRepository.kt`, `load`, for both recipe and ingredient skip records) | 2026-12-26 |
| CAT-023 | An ingredient `name` is a fault when absent, not a string, empty or whitespace-only | Loads a name made only of combining marks (U+0300 to U+036F), which normalises to an empty string (`CatalogClient.swift`, `decodeIngredient`) | Also reports `name` when the name normalises to an empty string, so such an ingredient is skipped (`CatalogRepository.kt`, `decodeIngredient`) | 2026-12-26 |
| CAT-023 | Whitespace-only counts as blank | Blank means only characters in `.whitespacesAndNewlines`, which includes U+0085 (next line) | Blank means Kotlin `isBlank()`, which does not count U+0085, so a string of only U+0085 is blank on iOS and not on Android | 2026-12-26 |
| CAT-032 | `updatedAt` and a non-null `deletedAt` are ISO 8601 UTC timestamps | Accepts any ISO 8601 internet date-time with a time-zone offset, with or without fractional seconds (`ISO8601DateFormatter`, `parseISO8601`), so `2026-12-16T00:00:00+01:00` loads | Accepts the same through `Instant.parse` (checked on JDK 21: an offset is converted to UTC, and a lower-case `z` is accepted) | 2026-12-26 |

## Not built yet

- **017 custom cocktails** (PR #93, branch `017-custom-cocktails`): states that the catalog and its
  `schemaVersion` are unchanged; user recipes reuse the decoded `Recipe` and line types but live in
  their own store. No rule here would change; the shared load's invalidation note in
  [app-shell](./app-shell.md) would.

## History

| Change | What it changed here | Record |
|---|---|---|
| 015 | Format 11: the liquors with their colors, each spirit's liquor, and the build checks on both (CAT-003, CAT-005, CAT-006, CAT-028, CAT-045, CAT-051, CAT-052, CAT-057, CAT-076) | [specs/015-recipe-list-filters](../015-recipe-list-filters/) |
| 028 | Brands: 21 shipped lines in 18 drinks (CAT-048, CAT-052, CAT-053, CAT-073) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | Measured water and ice: Water and Cracked ice, `method-lines.json`, no exceptions to amount-free steps (CAT-045, CAT-048, CAT-052, CAT-053, CAT-060, CAT-074) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | The swaps: 73 lines in 56 drinks have an alternative, with Simple syrup and Demerara syrup swapping both ways; Demerara syrup and Peach brandy added (CAT-045, CAT-048, CAT-050 to CAT-053) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | Format 10: a line's alternatives and brand, always-owned ingredients, grams, and the limit on a line's alternatives, which the apps enforce (CAT-005, CAT-006, CAT-020, CAT-022, CAT-023, CAT-028, CAT-034, CAT-035, CAT-037, CAT-038, CAT-045, CAT-057, CAT-071 to CAT-075) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 026 | Format 9: an ingredient's color, its fault and its default, and the build checks that every shipped ingredient has one (CAT-005, CAT-006, CAT-022, CAT-028, CAT-045, CAT-052, CAT-057, CAT-071) | [specs/026-ingredient-colors](../026-ingredient-colors/) |
| 027 | A garnish the IBA calls a zest is a twist, in 19 drinks' lines and steps (CAT-040, CAT-048, CAT-051) | [specs/027-twist-garnish](../027-twist-garnish/) |
| 024 | Format 8: a look's garnish is a list of up to three, each a shape, with a fruit for a peel or slice; the passion fruit half; which garnishes can't go together (CAT-005, CAT-006, CAT-020, CAT-022, CAT-045, CAT-052, CAT-057, CAT-061 to CAT-063, CAT-065, CAT-070) | [specs/024-drink-looks](../024-drink-looks/) |
| 024 | Format 7: the optional `look.ice`, its fault and each glass's own ice, and 14 drinks' ice (CAT-005, CAT-006, CAT-052, CAT-061, CAT-063 to CAT-065, CAT-069) | [specs/024-drink-looks](../024-drink-looks/) |
| 025 | What each glass and garnish is drawn as is in the drawings area (CAT-062) | [specs/025-shared-drawings](../025-shared-drawings/) |
| 022 | The 15 IBA drinks read from its site and 13 ingredients: 105 recipes and 132 ingredients, editions 2023 and 2026, `iba-site-lines.json`, `countInPreparation`, the copied-words check on saved pages, and one source allowed several editions (CAT-045, CAT-046, CAT-048 to CAT-054, CAT-057) | [specs/022-iba-2026-drinks](../022-iba-2026-drinks/) |
| #246 | Why shades are worked out in CIELAB, beside CAT-066. No rule changed | Issue #246 |
| #253 | The `ownedRow` shade is removed (CAT-066) | Issue #253 |
| 021 | Format 6: the optional `look` (glass, garnish, color), its faults and default, `looks.json`, and the build check that every shipped recipe has one (CAT-004 to CAT-006, CAT-020, CAT-022, CAT-032, CAT-045, CAT-051 to CAT-053, CAT-057, CAT-061 to CAT-065); how a drink's shades are worked out from its color, and their fixture (CAT-066 to CAT-068) | [specs/021-visual-design](../021-visual-design/) |
| #204 | The Espresso Martini gained its 3 coffee beans, and Coffee beans returned with its earlier id: 119 ingredients, 69 of them carried over (CAT-045, CAT-048, CAT-049, CAT-051, CAT-052) | Issue #204 |
| 018 | The IBA data moved to `specs/data/iba/` (CAT-052); `verify-rule-coverage` reads this area's table; `unreadable-entries.json` carries the faults no fixture had | [specs/018-living-specs](../018-living-specs/) |
| 014 | Steps no longer state an ingredient's amount, with four exceptions for water and ice (CAT-060) | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 013 | Retired `specs/contracts/recipes.schema.json`; code comments point to the written contract | [specs/013-retire-recipes-schema](../013-retire-recipes-schema/) |
| 010 | Format 5: amounts in quarters (half ml, quarter spoons), eight new units, the combination table and its faults; the 90-recipe IBA catalog, its data files, `convert-iba-catalog.py`, `verify-conversion`, the licence notices and their check (built in #98) | [specs/010-iba-catalog](../010-iba-catalog/) |
| 009 | Format 4: the optional `source` object, the web address pattern, the source build checks (built in #87) | [specs/009-recipe-source](../009-recipe-source/) |
| 008 | Format 3: `optional` on a line, structured `amount` and `unit` replacing `measure`, a leftover `measure` key as a fault (built in #66) | [specs/008-recipe-options](../008-recipe-options/) |
| 006 | Moved the read and its reporting into one shared load per process (owned by [app-shell](./app-shell.md)) | [specs/006-shared-catalog-load](../006-shared-catalog-load/) |
| 002 | Format 2: the `ingredients` array and references, `catalog.json` renamed from `recipes.json`, identifier comparison, three failure levels, the cascade, reporting every failure, sorted `field` lists, `verify-references` | [specs/002-ingredient-pantry](../002-ingredient-pantry/) |
| 001 | Format 1: recipes with free-text measures, `schemaVersion`, skipping a malformed entry, the error and empty states, the shipped-catalog count assertion, `verify-catalog` | [specs/001-recipe-catalog-browsing](../001-recipe-catalog-browsing/) |

The one-off scripts that moved the shipped catalog between earlier versions,
`scripts/convert-catalog-v3.py` (2 to 3) and `scripts/add-recipe-source.py` (3 to 4), are records of
those changes. No `make` target runs them, and neither applies to format 6.
