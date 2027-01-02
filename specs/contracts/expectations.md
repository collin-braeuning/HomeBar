# Shared Expectations

Every expectation here MUST hold on **both** platforms. One that holds on one platform and
not the other is a release blocker, not a known issue (Constitution Principle III).

These are the catalog analogue of the shared match fixtures the constitution requires. They
exist so that "both platforms behave identically" is a test result rather than a claim.

The document began as decode expectations only. It was widened after a review of US1/US2
found four defects that were each one platform having got something right and the other not
— scrolling, heading structure, the loading label, idempotent selection. None of them was a
decoding fault, and none was covered here, so nothing made the two platforms answer to the
same description. Parity of *data* was contracted; parity of *behaviour* was not.

| Fixture | Recipes loaded | Skips | Resulting state |
|---|---|---|---|
| `valid-minimal.json` | 2 | none | Loaded |
| `empty-catalog.json` | 0 | none | **Empty** — not an error |
| `one-malformed-entry.json` | 2 | 1 | Loaded (FR-019) |
| `unknown-schema-version.json` | — | — | **Error** (FR-017) |
| `not-json.json` | — | — | **Error** (FR-007) |
| `v2-document.json` | — | — | **Error** (FR-017) |
| `line-fields-v3.json` | 2 | 3 | Loaded (FR-019) |
| `source-fields.json` | 3 | 5 | Loaded (FR-019) |
| `v3-document.json` | — | — | **Error** (FR-017) |
| `line-fields-iba.json` | 1 | 7 | Loaded (FR-019) |
| `v4-document.json` | — | — | **Error** (FR-017) |
| `v5-document.json` | — | — | **Error** (CAT-006) |
| `v6-document.json` | — | — | **Error** (CAT-006) |
| `v7-document.json` | — | — | **Error** (CAT-006) |
| `v8-document.json` | — | — | **Error** (CAT-006) |
| `v9-document.json` | — | — | **Error** (CAT-006) |
| `v10-document.json` | — | — | **Error** (CAT-006) |
| `liquors.json` | 1 | none | Loaded (CAT-076) |
| `line-choices.json` | 1 | 7, and 1 ingredient | Loaded (CAT-072) |
| `ingredient-colors.json` | 1 | 1, and 9 ingredients | Loaded (CAT-071) |
| `look-fields.json` | 15 | 24 | Loaded (CAT-063) |
| `v1-document.json` | — | — | **Error** (CAT-006) |
| `dangling-reference.json` | 1 | 1 | Loaded (CAT-014) |
| `malformed-ingredient.json` | 1 | 1, and 1 ingredient | Loaded (CAT-013) |
| `unreferenced-ingredient.json` | 1 | none | Loaded (CAT-031) |
| `empty-ingredients.json` | 0 | 2 | **Empty** — not an error (CAT-010) |
| `mixed-case-ids.json` | 1 | 1 ingredient | Loaded (CAT-026) |
| `multiple-failures.json` | 1 | 2 | Loaded (CAT-018, CAT-019) |
| `absent-metadata-key.json` | 1 | 2 | Loaded (CAT-033) |
| `accumulation-edges.json` | 1 | 4, and 3 ingredients | Loaded (CAT-018, CAT-020, CAT-021) |
| `unreadable-entries.json` | 1 | 6, and 3 ingredients | Loaded (CAT-022) |

"Skips" counts recipes unless it says ingredients.

## Per-fixture detail

### `valid-minimal.json`

Exercises the two shapes that trip naive decoders:

- **A line with no measure.** The Daiquiri's lime wheel line carries no `amount` and no `unit`.
  It MUST render as a bare ingredient name — never an empty row, a dash, or the string "null".
  Both spellings of "no measure" are valid and must render identically: an absent key, and an
  explicit `null`.
- **An empty `steps` array.** The Negroni is built in the glass. An empty step list is valid
  and MUST NOT be confused with a malformed recipe.

The Negroni also carries a dash line and a line marked `"optional": true`, so the happy path
covers both.

### `empty-catalog.json`

The distinction this protects: a valid document containing no drinks is the **empty state**.
Collapsing it into the error state is a defect, and vice versa (FR-006, FR-007).

### `one-malformed-entry.json`

Entry at index 1 has `"ingredients": []`, violating `minItems: 1`.

Required outcome: Daiquiri and Negroni both load. The person sees no error. Exactly one
`SkipRecord` is produced, and a test can assert on it:

| Field | Expected |
|---|---|
| `index` | `1` |
| `recipeId` | `"2c9e6679-7425-40de-944b-e07fc1f90ae7"` |
| `field` | `"ingredients"` |
| `reason` | non-empty; wording is not asserted |

`index` is asserted rather than `recipeId` alone, because an entry too corrupt to yield an id
must still be reportable by position.

### `unknown-schema-version.json`

`schemaVersion: 99`. The reader MUST refuse the document outright rather than decode the
`recipes` array it can technically parse. Skipping version checking is how a future format
change becomes silent data corruption instead of a clean failure.

### `not-json.json`

Truncated mid-document. Produces the error state, never the empty state.

### `v2-document.json`

A well-formed version 2 document. The reader MUST refuse it and produce the error state, not
read its `recipes` array.

### `line-fields-v3.json`

Five recipes. The first is valid, with one line of each shape (ml, dash, count, unmeasured,
optional). The second, Bad Optional, has `"optional": "yes"` and `"optional": 1`; it loads, and
both lines are required. The other three are skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `2` | Bad Amount | `["ingredients[0].amount", "ingredients[1].amount", "ingredients[2].amount", "ingredients[3].amount"]` |
| `3` | Bad Unit | `["ingredients[0].unit", "ingredients[1].unit"]` |
| `4` | Leftover Measure | `["ingredients[0].measure"]` |

### `source-fields.json`

Eight recipes. The first, All Fields, loads with a source name, edition, collection and url. The
second, Null Edition, loads with a name and `"edition": null`, which means none. The
third, No Source, has no `source` key and loads with no source. The
other five are skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `3` | String Source | `["source"]` |
| `4` | Blank Source Name | `["source.name"]` |
| `5` | Bad Edition and Collection | `["source.collection", "source.edition"]` |
| `6` | (blank name) | `["name"]` |
| `7` | Bad Link | `["source.url"]` |

Entry 6's source also has a misspelt key, `colection`. The reader ignores it, as it does
any unknown key, and still reports the blank `name` beside it.

### `v3-document.json`

A well-formed version 3 document, with no `source`. The reader MUST refuse it and produce the
error state, not read its `recipes` array.

### `line-fields-iba.json`

Eight recipes. The first, Every Shape, is valid, with one line of each shape version 5 added (half
ml, drop, half a barspoon, teaspoon, tablespoon, shot, splash, pinch, top). The other seven are
skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | Quarter Millilitre | `["ingredients[0].amount"]` |
| `2` | Uneven Spoon | `["ingredients[0].amount"]` |
| `3` | Half Count | `["ingredients[0].amount"]` |
| `4` | Measured Splash | `["ingredients[0].amount"]` |
| `5` | Unmeasured Teaspoon | `["ingredients[0].unit"]` |
| `6` | Unknown Unit | `["ingredients[0].unit"]` |
| `7` | Unknown Unit and Amount | `["ingredients[0].amount", "ingredients[0].unit"]` |

### `v4-document.json`

A well-formed version 4 document with a full `source`. The reader MUST refuse it and produce the
error state, not read its `recipes` array.

### `v5-document.json`

A well-formed version 5 document, whose recipe has no `look`. The reader MUST refuse it and produce
the error state, not read its `recipes` array.

### `v6-document.json`

A well-formed version 6 document, whose look has no `ice`. The reader MUST refuse it and produce the
error state, not read its `recipes` array.

### `v7-document.json`

A well-formed version 7 document, whose look's `garnish` is one string. The reader MUST refuse it and
produce the error state, not read its `recipes` array.

### `v8-document.json`

A well-formed version 8 document, whose ingredients have no `color`. The reader MUST refuse it and produce
the error state, not read its `recipes` array.

### `v9-document.json`

A well-formed version 9 document. The reader MUST refuse it and produce the error state, not read its
`recipes` array.

### `v10-document.json`

A well-formed version 10 document, which has no liquors. The reader MUST refuse it and produce the error
state, not read its `recipes` array.

### `liquors.json`

Nine `liquors` entries, ten ingredients and one recipe that uses every ingredient. Everything loads, and
nothing is skipped or reported (CAT-076).

Four liquors load, in this order, with their colors: Whiskey `#FFA24A`, Gin `#45C1DE` (written in lower
case), No color `#ABABB0` (no `color`) and Bad color `#ABABB0` (`"red"`). Left out are the entry that is
text, the one with no `name`, the one whose name is spaces, the one whose name is a number, and the second
Whiskey.

Bourbon is Whiskey, Old Tom is Gin, Colorless is No color and Miscolored is Bad color. The other six have
no liquor: no key, `null`, a number, a name that isn't listed, `whiskey` in lower case, and spaces.

One document can't say what a `liquors` that is no list does, so each platform's decoder suite also reads
three documents of its own: one with no `liquors` key, one with `null` and one with an object. Each has a
Gin that names `Gin`, loads it with no liquor, and lists no liquors.

### `line-choices.json`

Eight ingredients and eight recipes. Skipped, with an unknown category, is the ingredient at index 7.
Of the other seven only Water is always owned: Cracked ice says `false` and Salt says `"yes"`.

Every Choice loads. Its lines' choices, by ingredient, in order: Blackstrap rum or Dark rum, with the
brands ` Example ` (spaces kept) and `Goslings`, the alternative's id written in upper case; Gin, Dark
rum or Bourbon, with a `null` brand; Gin, Bourbon or Blackstrap rum, from a list of three whose Dark rum is
past the limit; three lines of Gin alone, with a `null` brand, `null` alternatives and an empty list; 170 g
of Cracked ice; 1 g of Water; and Gin, Bourbon or Dark rum, from a list whose third entry is not a UUID and
so isn't judged.

Two lines are cut short and reported (CAT-075), both of Every Choice at index 0 and with 3 entries:
`ingredients[2].alternatives` and `ingredients[8].alternatives`. Skipped Alternative also has a line of
three, and gives no such report. The other seven recipes are skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | Not A List | `["ingredients[0].alternatives", "ingredients[1].alternatives"]` |
| `2` | Not Objects | `["ingredients[0].alternatives[0]", "ingredients[0].alternatives[1]"]` |
| `3` | Bad Alternative Ids (absent, a number, not a UUID, not in the catalog) | `["ingredients[0].alternatives[0].ingredientId", "ingredients[0].alternatives[1].ingredientId", "ingredients[1].alternatives[0].ingredientId", "ingredients[1].alternatives[1].ingredientId"]` |
| `4` | Repeats (the line's own in upper case, then one twice) | `["ingredients[0].alternatives[0].ingredientId", "ingredients[1].alternatives[1].ingredientId"]` |
| `5` | Bad Brands (the last one's ingredient is then repeated) | `["ingredients[0].brand", "ingredients[1].brand", "ingredients[2].alternatives[0].brand", "ingredients[2].alternatives[1].ingredientId"]` |
| `6` | Bad Grams (no amount, then 1.5) | `["ingredients[0].unit", "ingredients[1].amount"]` |
| `7` | Skipped Alternative | `["ingredients[0].alternatives[0].ingredientId"]` |

### `ingredient-colors.json`

Twelve ingredients. Upper and Lower, a color in each case, and No color, with no `color` key, load; No color
has `#ABABB0`. Indexes 3 to 10 (`null`, a number, no `#`, three digits, eight digits, not hex, a name, an empty
string) are each skipped with `field` `["color"]`, and index 11, whose category is unknown too, with
`["category", "color"]`. Three Good Colors loads. Bad Color names Null, so it is skipped with `field`
`["ingredients[1].ingredientId"]`.

### `garnish-cases.json`

Not a catalog document. Each case is a glass, a list of garnishes and, for each, the place it takes
(`edge 1` to `edge 3`, `right`, `middle`, `left` or `rim`) and its layer (`behind` or `front`), in
drawing order, back to front. Both platforms' drawing tests match every case (DRW-011, DRW-012).

### `look-fields.json`

Thirty-nine recipes. Fifteen load:

| `index` | Recipe | Look |
|---|---|---|
| `0` | Full Look | `rocks`, an orange slice, `#E8412C`; it says no ice, so it has its glass's own, `cubes` (CAT-069) |
| `1` | No Garnish | `flute`, no `garnish` key, `#f08a2b` (a color may be upper or lower case), ice `none` |
| `2` | No Look | the default look (CAT-064): `cocktail`, no garnish, `#ABABB0` |
| `3` | Unknown Key | as Full Look; the extra keys `straw`, and `size` in the garnish, are ignored (CAT-004) |
| `15` | No Ice | `rocks`, ice `none` |
| `16` | Cubed Ice | `wine`, ice `cubes` |
| `17` | One Large Cube | `julep`, ice `large` |
| `18` | Crushed Ice | `flute`, ice `crushed` |
| `19` | Empty List | `rocks`, an empty list: none |
| `20` | Peels | `rocks`, peel lemon, peel lime, peel orange |
| `21` | Slices | `rocks`, slice lemon, slice lime, slice grapefruit |
| `22` | Grapefruit and Passion Fruit | `rocks`, peel grapefruit, slice orange, passion-fruit |
| `23` | Cherry Pineapple Berry | `rocks`, cherry, pineapple, berry |
| `24` | Mint Celery Salt | `rocks`, mint, celery, salt-rim |
| `25` | Sugar Rim | `rocks`, sugar-rim |

The other twenty-four are skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `4` | Null Look | `["look"]` |
| `5` | String Look | `["look"]` |
| `6` | Missing Glass and Color | `["look.color", "look.glass"]` |
| `7` | Null Parts | `["look.color", "look.garnish", "look.glass", "look.ice"]` |
| `8` | Number Parts | `["look.color", "look.garnish", "look.glass", "look.ice"]` |
| `9` | Unlisted Values (`Rocks`, `olive`, `red`, `Crushed`) | `["look.color", "look.garnish", "look.glass", "look.ice"]` |
| `10` | Short Color (`#FFF`) | `["look.color"]` |
| `11` | Bare Color (no `#`) | `["look.color"]` |
| `12` | Long Color (eight digits) | `["look.color"]` |
| `13` | Not Hex Color | `["look.color"]` |
| `14` | (blank name) | `["look", "name"]` |
| `26` | Garnish String | `["look.garnish"]` |
| `27` | Garnish Object | `["look.garnish"]` |
| `28` | Four Garnishes | `["look.garnish"]` |
| `29` | Items Not Objects | `["look.garnish[0]", "look.garnish[1]", "look.garnish[2]"]` |
| `30` | Bad Shapes | `["look.garnish[0].shape", "look.garnish[1].shape", "look.garnish[2].shape"]` |
| `31` | Unlisted Shape | `["look.garnish[0].shape"]` |
| `32` | Missing Fruits | `["look.garnish[0].fruit", "look.garnish[1].fruit", "look.garnish[2].fruit"]` |
| `33` | Unlisted Fruit | `["look.garnish[0].fruit"]` |
| `34` | Fruit On Others | `["look.garnish[0].fruit", "look.garnish[1].fruit"]` |
| `35` | Same Twice | `["look.garnish[2]"]` |
| `36` | Same Shape Twice | `["look.garnish[1]"]` |
| `37` | Both Rims | `["look.garnish[2]"]` |
| `38` | Faulty Twins | `["look.garnish[0].fruit", "look.garnish[1].fruit"]` |

### `v1-document.json`

A well-formed version 1 document, with no `ingredients` array. The reader MUST refuse it and produce
the error state, not read its `recipes` array.

### `dangling-reference.json`

Two recipes. The Daiquiri loads, and so do all seven ingredients. Ghost Drink, at index 1, names an
ingredient the catalog does not contain on its second line, and is skipped with `field`
`["ingredients[1].ingredientId"]`. The person sees no error.

### `malformed-ingredient.json`

Three ingredients. Campari, at index 1, has an unknown category and is skipped on the ingredient
channel with `field` `["category"]`; Gin and Sweet vermouth load. The Negroni, at index 0, names
Campari, so it is skipped too, with `field` `["ingredients[1].ingredientId"]`. Gin and Vermouth
loads, because it names nothing that was skipped.

### `unreferenced-ingredient.json`

Eight ingredients and one recipe, all of which load with no skips. No recipe uses Orgeat, which is
valid.

### `empty-ingredients.json`

Two recipes and no ingredients. Every line of both recipes is unresolvable and every one is
reported: `ingredients[0].ingredientId` to `ingredients[3].ingredientId` for the Daiquiri, and to
`ingredients[2].ingredientId` for the Negroni. Nothing loads, and the result is the **empty state**,
never the error state.

### `mixed-case-ids.json`

Identifiers compare without regard to case. The Negroni names Gin in upper case and Campari in lower
case, each declared the other way, and loads with no recipe skip. Gin Again, the ingredient at index
2, has Gin's id in upper case and is skipped as a duplicate with `field` `["id"]`. Two ingredients
load.

### `multiple-failures.json`

Three recipes. The Negroni loads, and so does every ingredient. The other two are skipped with these
`field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | Three Faults | `["ingredients[0].ingredientId", "ingredients[1].amount", "steps[1]"]` |
| `2` | Index Order | `["ingredients[10].amount", "ingredients[2].amount"]` |

`[10]` sorts before `[2]` because the list is sorted by code point (CAT-019).

### `absent-metadata-key.json`

Three recipes. The Negroni loads, with `"deletedAt": null`. An absent key is a fault even where
`null` is a legal value, so the other two are skipped with these `field` lists:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | No Deleted At | `["deletedAt"]` |
| `2` | No Metadata | `["deletedAt", "ownerId"]` |

### `accumulation-edges.json`

Five ingredients and five recipes. Gin, Campari and the Negroni load. Three ingredients are skipped:

| `index` | Ingredient | `field` |
|---|---|---|
| `2` | (blank name, unknown category) | `["category", "name"]` |
| `3` | Gin Again (Gin's id, unknown category) | `["category", "id"]` |
| `4` | Blank Category | `["category"]` |

Four recipes are skipped:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | (blank name, `ingredients` not an array) | `["ingredients", "name"]` |
| `2` | (blank name, no `ingredients` key) | `["ingredients", "name"]` |
| `3` | (blank name, `ingredients` empty) | `["ingredients", "name"]` |
| `4` | Negroni Again (the Negroni's id, blank descriptor) | `["descriptor", "id"]` |

### `unreadable-entries.json`

Four ingredients and seven recipes. Gin and Cold Gin load. Three ingredients are skipped:

| `index` | Ingredient | `field` |
|---|---|---|
| `1` | (a string, not an object) | `["ingredient"]` |
| `2` | Bad Id | `["id"]` |
| `3` | `GÍN` with spaces around it, the same as Gin after normalisation | `["name"]` |

Six recipes are skipped:

| `index` | Recipe | `field` |
|---|---|---|
| `1` | (a string, not an object) | `["recipe"]` |
| `2` | Bad Id | `["id"]` |
| `3` | Bad Lines | `["ingredients[0]", "ingredients[1].ingredientId", "ingredients[2].ingredientId", "ingredients[3].preparation"]` |
| `4` | Bad Steps | `["steps"]` |
| `5` | Bad Updated At | `["updatedAt"]` |
| `6` | No Updated At (no `updatedAt` key) | `["updatedAt"]` |

## Skip reporting

The fixtures above pin one `field` value. That was not enough: two independent
implementations of this contract agreed on every fixture and still disagreed on what a
`SkipRecord` says, because the rules below were unwritten. They are part of the contract.

### `field` names a path, not a field

`field` identifies the smallest thing that failed, using array indices where the failure is
inside a collection:

| Failure | `field` |
|---|---|
| Entry is not an object | `recipe` |
| `id` unreadable, or duplicating an earlier entry | `id` |
| `source` present, not `null`, and not an object | `source` |
| `source.name` absent, not a string, or blank | `source.name` |
| `source.edition` present, not `null`, and not a non-blank string | `source.edition` |
| `source.collection` present, not `null`, and not a non-blank string | `source.collection` |
| `source.url` present, not `null`, and not a web address (CAT-044) | `source.url` |
| `look` present and `null` or not an object | `look` |
| `look.glass` absent, `null`, not a string, or not one of the glasses (CAT-062) | `look.glass` |
| `look.garnish` present and `null` or not a list, or a list of more than three (CAT-063) | `look.garnish` |
| Garnish *n* is not an object, repeats an earlier one, or is the second rim (CAT-063, CAT-070) | `look.garnish[n]` |
| Garnish *n*'s `shape` absent, `null`, not a string, or not a shape (CAT-062) | `look.garnish[n].shape` |
| Garnish *n*'s `fruit` absent or unlisted on a peel or slice, or present on another shape (CAT-062) | `look.garnish[n].fruit` |
| `look.ice` present and `null`, not a string, or not one of the kinds of ice (CAT-069) | `look.ice` |
| `look.color` absent, `null`, not a string, or not `#` and six hex digits | `look.color` |
| An ingredient's `color` present and `null`, not a string, or not `#` and six hex digits (CAT-071) | `color` |
| `ingredients` missing, not an array, or empty | `ingredients` |
| A line at index *n* is not an object | `ingredients[n]` |
| Line *n*'s `ingredientId` absent, malformed, or unresolvable | `ingredients[n].ingredientId` |
| Line *n*'s `amount` present and not a positive multiple of 0.25 up to 10000 | `ingredients[n].amount` |
| Line *n*'s `amount` on an `ml` line not a multiple of 0.5 | `ingredients[n].amount` |
| Line *n*'s `amount` with a fractional part on a count, `dash`, `drop`, `shot` or `g` line | `ingredients[n].amount` |
| Line *n*'s `amount` present on a `splash`, `pinch` or `top` line | `ingredients[n].amount` |
| Line *n*'s `unit` present and not one of `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`, `g` | `ingredients[n].unit` |
| Line *n*'s `unit` is `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot` or `g` with no `amount` | `ingredients[n].unit` |
| Line *n* has a `measure` key | `ingredients[n].measure` |
| Line *n*'s `preparation` present but empty or not a string | `ingredients[n].preparation` |
| Line *n*'s `brand` present, not `null`, and not a non-blank string | `ingredients[n].brand` |
| Line *n*'s `alternatives` present, not `null`, and not a list | `ingredients[n].alternatives` |
| Alternative *m* is not an object | `ingredients[n].alternatives[m]` |
| Its `ingredientId` absent, malformed, unresolvable, or already on the line | `ingredients[n].alternatives[m].ingredientId` |
| Its `brand` present, not `null`, and not a non-blank string | `ingredients[n].alternatives[m].brand` |
| `steps` missing or not an array | `steps` |
| Step at index *n* empty, whitespace-only, or not a string | `steps[n]` |
| `name`, `descriptor`, `updatedAt`, `deletedAt`, `ownerId` absent, blank, or ill-formed | the key's own name |

Each key of a line is judged once. With an unknown `unit`, `amount` is checked only as a positive
multiple of 0.25 up to 10000. A bad `amount` still counts as an amount, so it is never also
reported as a `unit` with no amount. See
the catalog format area spec, [Lines](../areas/catalog-format.md#lines).

A bare `ingredients` for a fault inside one entry is wrong: it sends a reader looking through
every line instead of at the one that failed.

`field` is a **list** carrying every failure of that entry, sorted lexicographically by code
point. See the catalog format area spec, [Skip records](../areas/catalog-format.md#skip-records), for the rules; the
sort is what lets both platforms assert the same list, and it puts `ingredients[10]` before
`ingredients[2]`.

Note that since version 2 a recipe's `ingredients` entries are **lines**, not ingredients: a
line carries an `ingredientId` and no `name`, and the displayed name comes from the catalog
entry it resolves to. `field` values naming a line's `name` no longer have a referent.

`amount`, `unit`, `preparation`, `optional`, `brand` and `alternatives` are all **optional on a line**. An absent key and
an explicit `null` both mean none. Only `true` makes `optional` true: every other value, malformed ones included,
means required and is never a failure. A `preparation` that is present but
empty or whitespace-only is a failure. `measure` is the version 2 key: present at all, it is a
failure. See
the catalog format area spec, [Lines](../areas/catalog-format.md#lines).

Version 1 required `measure` as a key, so that "no measure" could be told apart from a field an
authoring tool had dropped. That reasoning was sound and is being given up knowingly: a v2 line
has two optional fields, and keeping the rule would mean writing `"preparation": null` on every
non-garnish line in a 24-recipe catalog to guard against a failure mode no fixture exhibits. The
protection now comes from `verify-references`, which reads the shipped catalog on every run and
fails on a line whose `preparation` is present and blank.

`reason` stays free text. Its wording is never asserted, so the specific cause belongs there
rather than encoded into `field`.

### Validation order does not decide what is reported

An earlier version of this section said decoding stops at an entry's first failure and that
uniqueness of `id` is checked last. Neither is the rule: a skipped entry reports **every** field that
failed, and a duplicate is a fault like any other that accumulates with the rest, because an `id`
or `name` is reserved only by an entry that loads. Both decoders and the fixtures behave that way.
The rules are in the catalog format area spec:
[CAT-018 to CAT-022](../areas/catalog-format.md#skip-records) (every failure, sorted `field`,
structural suppression, reservation, paths) and [CAT-016](../areas/catalog-format.md#skip-records)
(the id on a skip record).

## Presentation expectations

Behaviour, not pixels. Nothing here constrains layout, spacing, or colour; each platform
follows its own idiom (Principle III). What is fixed is what a person can perceive and do.

### Assistive technology structure

| Element | Exposed as |
|---|---|
| A catalog card | **One** element reading `"<name>. <descriptor>. Ingredients: <list>."` |
| The recipe name on detail | A **heading**, carrying the name and nothing else |
| The descriptor on detail | A separate element, never folded into the heading |
| One ingredient | One element, measure first: `"2 oz Gin"`, or just `"Lime wheel"` |
| One step | One element reading `"Step <n>. <text>"` |
| The source line | One element reading `"Source, <name>, <edition>, <collection>"`, absent parts and their commas left out. Last on detail, and absent from cards. A recipe with no source has no such element. With a `url` the same element is a link with an action; without one it has none |
| The loading state | One labelled element, so the wait is announced rather than read as an empty screen. Its placeholders are hidden |
| Purely decorative imagery | Hidden from assistive technology |

The heading rule is there because merging the descriptor into the heading element puts it in
the Headings rotor, where a reader skimming for a drink name hears a sentence of prose. The
step rule is there because a visible numeral read as its own element announces `"1."` before
the instruction, twice per step.

**Nothing a screen reader stops on may be unlabelled** (SC-007). This includes nodes a
component publishes on its own behalf: a progress indicator that reports its own progress
semantics is a stop, and sits beside the label rather than under it unless the container
replaces its descendants' semantics outright.

### Announcement copy is shared

The empty and error states each announce one sentence, and the wording
MUST be identical on both platforms. Copy is the most easily divergent thing in the app and
the least likely to be noticed: it drifted once already, when the two platforms shipped
different empty-state wording and neither was wrong on its own terms.

Empty is a calm statement of fact and announces politely. The error is assertive and is
prefixed so it is never mistaken for an empty catalog.

### Content that outgrows the viewport stays reachable

Every full-screen state MUST allow content taller than the viewport to be reached — at the
largest system text size, and in a short landscape window. A centred message is the usual
offender: it looks finished at the default text size and clips at the largest, with nothing
to scroll.

The loading state is exempt. Its placeholders hold no text that could be clipped.

This is the operable half of FR-014. The legible half — that text is not visually truncated
— is asserted only where the test tooling does real text layout; see *Required test
coverage*.

### Selection is idempotent

Selecting the recipe that is already selected MUST NOT produce a second navigation. Where a
platform's navigation is driven by a value, this holds by construction. Where it is driven
by an imperative push, it MUST be guarded, or a double-tap leaves a reader two steps deep in
a screen they entered once.

## Required test coverage

Each platform's state-layer suite MUST cover every row of the table above, plus:

- **Count assertion on the shipped catalog** — decodes its own `catalog.json` and asserts the
  expected recipe count. This is what converts FR-019's partial loading from a silent data-loss
  risk into a build failure, and it is the reason partial loading is safe (research R2, R5).
- **Selection** — selecting a recipe, selecting a different one, and clearing selection.
- **Invariant** — a skipped recipe can never become the selection, because it is not in the
  loaded set.
- **Idempotent selection** — selecting an already-selected recipe produces no second
  navigation.
- **Diagnostics** — both channels fire: a skipped entry is reported once, and a catalog-level
  failure is reported once. See [`diagnostics.md`](./diagnostics.md).

Fixture coverage is itself enforced: `make verify-expectations` fails if a fixture named
above is absent from either platform's state-layer suite. Covering a fixture only in the
decoder or repository suite does not satisfy this section — the obligation is about the state
each fixture produces.

### Pantry coverage (002)

The pantry's fourteen store-level expectations are a shared expectation on the same terms as
the fixtures above: P1–P14 in the pantry area spec,
[`../areas/pantry.md`](../areas/pantry.md#the-pantry-store) (moved there from 002's `pantry.md` by #117)
MUST each be covered by a store-level test on **both** platforms, and `make verify-expectations`
fails when one is not.

**The rows are not copied here, deliberately.** The area spec states each row with the reasoning
that produced it — why P5 and P6 exist, why P11 and P12 are split between the store and the
state layer — and a second copy would drift from the first. This feature has already produced
five divergences that each began as a detail two documents agreed on until one changed. So the
authority stays in one place and this section names the obligation; the gate reads the row ids
from the area spec and asserts each appears in both store suites.

What the gate checks is that a row is *named* in each suite, not that the assertion inside is
correct. That is the same guarantee the fixture check gives, and it has the same limit: it
catches a row silently dropped, not a test that names a row and proves nothing.

### Presentation coverage, and its limit

Assistive-technology structure and reachability MUST be asserted, not photographed. A
snapshot baseline records whatever the first run produced and calls it correct, so it cannot
fail on a defect present from the first commit — which is what every accessibility finding on
US1/US2 was.

One honest gap: **visual truncation is not asserted on Android.** The JVM test environment
does no real text layout, so every text node reports overflow regardless (a probe laid out
`"Hi"` two pixels wide at the default text size). Measuring it needs rendering that this
project does not currently run. Until then, Android asserts reachability and relies on the
committed screenshots (constitution v2.0.0) for legibility. iOS asserts parts of its
accessibility semantics in hosted tests that read the accessibility tree of the real views; they
do not cover every screen, and they do not assert layout.

Recording this rather than quietly asserting a weaker thing: the gap is the reason the
screenshots still matter, and whoever removes them should have to read this first.

## Error report cases

`fixtures/reports/error-report-cases.json` is a table of what each diagnostics channel reports
([the contract](../029-error-reporting/contracts/error-reports.md)), not a catalog document. Both platforms' error report
tests run every case by its `id`. `make verify-expectations` reads only the files directly in `fixtures/`, so the folder
is left out of it.

Each case has a `channel`, the channel's `input`, and the `report` it makes: a `name` and `details`, or `null` for none.

| `channel` | `input` |
|---|---|
| `recipe-skipped`, `ingredient-skipped` | `index`, `entryId`, `field` (a list), `reason` |
| `alternatives-dropped` | `index`, `entryId`, `field`, `count` |
| `catalog-failed` | `catalog`: the text of the catalog file, which the test loads to get the failure, or `null` for a file that can't be read |
| `drawings-failed` | `cause`, as in the report's name |
| `pantry-store-failed`, `preferences-store-failed` | `operation`, and a made-up `error` |
| `orphaned-pantry` | `count` |

`entryId` and `reason` are there to be left out: neither may appear anywhere in a report. In `details`, `index`, `count` and
`version` are numbers, and the rest are text.
