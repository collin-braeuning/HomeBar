# Units and measures

**Area**: `units` · **Rule prefix**: `UNT`
**Covers**: How a recipe line's amount is shown and spoken: the display units `ml`, `oz` and `parts`, conversion and rounding, the IBA measures, count nouns and their plurals, multiplying by the quantity, the per-recipe outputs, and the shared unit fixture with `unitContractVersion`.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the app does now and is the source of truth for this area (constitution,
Principle I). Where it and an implementation disagree, the implementation is wrong unless the
disagreement is recorded under "Differences from the code" for the owner to decide. The feature
folders it names ([008](../008-recipe-options/), [010](../010-iba-catalog/),
[014](../014-recipe-quantity/)) explain why each rule is as it is; they are the record of one change
each, not a description of current behaviour.

## Scope

In scope: the measure text of one recipe line in each display unit, at each quantity; the words
assistive technology reads for it; the whole line's text (`[measure] [name] [preparation]`) and the
plural of a count noun; which recipes show the unit and quantity controls; the purity and
locale rules both formatters follow; the shared unit fixture, its format, its coverage check and its
version.

Neighbouring topics and where they live:

- Which `amount` and `unit` combinations a catalog line may hold, how amounts are decoded and
  validated, and the faults a bad line produces: [catalog-format](./catalog-format.md).
- The unit control and the quantity control on the recipe screen (placement, copy, accessible
  names), which unit a person has chosen, the default unit, how the choice is saved and what
  happens when it can't be, the quantity's 1 to 4 bound and when it resets, recipe cards following
  the chosen unit, and the order in which a line's spoken text, `Optional` and its ownership are
  announced: [recipes](./recipes.md).
- Why a recipe's steps state no amounts, and the few that say "per drink":
  [CAT-060](./catalog-format.md#the-shipped-catalog).
- The `make verify-unit-coverage` gate's place in `make test` and in the tests workflow:
  [screenshots-and-ci](./screenshots-and-ci.md).

Terms. A **line unit** is the catalog's `unit` on a line (`ml`, `dash`, `drop`, `barspoon`,
`teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`, `g`, or none). A **display unit** is the
person's reading choice (`ml`, `oz`, `parts`). A **volume line** is a line whose line unit is `ml`.
A **count** is a line with an amount and no line unit. A line with neither has **no measure**.

## Rules

### Display units and what converts

- **UNT-001** There are three display units. In `ml` a volume line shows the catalog's amount in
  millilitres. In `oz` it shows ounces at 1 oz = 30 ml (the bar convention, not 29.57 ml). In
  `parts` it shows its amount relative to the smallest volume line in the same recipe. The display
  unit is not in the catalog: the catalog holds one amount per line, in that line's own line unit,
  and the app converts. *(changed in 008)*
- **UNT-002** Only volume lines convert. A line in any other line unit (`dash`, `drop`,
  `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`, `g`), a count, and a line with
  no measure read the same in `ml`, `oz` and `parts`. Spoons, shots and grams are never converted to
  millilitres. *(changed in 028)*
- **UNT-003** The formatter's inputs are one recipe's decoded lines in catalog order, a display
  unit, and a quantity `n`, a whole number of 1 or more. Recipe cards always render at `n` = 1.
  Recipe detail renders at its quantity, 1 to 4; that bound, and when the quantity resets, belong to
  [recipes](./recipes.md). *(changed in 014)*

### Amounts and arithmetic

- **UNT-004** After decoding, an amount is held as a whole number of quarters (`amount × 4`),
  never as floating point. A volume line's amount is a multiple of 0.5, so its size in half
  millilitres, `h2 = amount × 2`, is an integer. Which amounts each line unit allows is
  [catalog-format](./catalog-format.md)'s; this area relies on it (whole amounts for `dash`, `drop`,
  `shot` and counts; quarter amounts for spoons; half amounts for `ml`; no amount for `splash`,
  `pinch` and `top`). *(changed in 010)*
- **UNT-005** Every conversion is integer arithmetic on non-negative integers, with `div` meaning
  integer division. No platform rounding function is used, because Swift's `rounded()`, Kotlin's
  `round()` and `Math.round` disagree on ties and integer division does not
  ([008 A24](../008-recipe-options/decisions.md), moved to half millilitres by
  [010 A20](../010-iba-catalog/decisions.md)). *(changed in 010)*
- **UNT-006** A recipe's `base` is the smallest amount among its volume lines, optional lines
  included, wherever that line is listed; `base2 = 2 × base`, its size in half millilitres. `base`
  exists only when the recipe has at least one volume line. It is per recipe: the parts of one
  recipe never depend on another, even though the display unit is shared. *(changed in 010)*
- **UNT-007** In `oz`, a volume line is `q = max(1, (h2 × 4 + 30) div 60)` quarter ounces: its
  amount × 4 ÷ 30 rounded half up to the nearest quarter ounce, and never less than one quarter
  (3 ml and 1 ml both read `¼ oz`, never `0 oz`). With amounts in half millilitres an ounce tie
  cannot occur. *(changed in 010)*
- **UNT-008** In `parts`, a volume line is `h = (h2 × 4 + base2) div (2 × base2)` half parts: its
  amount × 2 ÷ `base` rounded half up to the nearest half part. A tie rounds up (25 ml over a 20 ml
  base is exactly 1¼ and reads `1½ parts`). Since every amount is at least `base`, `h` is at least
  2: the smallest line reads `1 part`, and so does a lone volume line, at quantity 1.
  *(changed in 010)*
- **UNT-009** The quantity multiplies the amount as shown: the integer a line is drawn from (`h2`
  in `ml`, the rounded `q` in `oz`, the rounded `h` in `parts`, the quarters of a spoon, the number
  of dashes, drops, shots or a count) is multiplied by `n`, and nothing is rounded again. The
  millilitres before rounding are never multiplied. So 25 ml in `oz` at quantity 4 reads `3 oz`
  (four times `¾ oz`), not the `3¼ oz` that 100 ml would read; 3 ml in `oz` at quantity 4 reads
  `1 oz`; `1½ parts` at quantity 3 reads `4½ parts`. Parts keep the nearest-half rounding before
  multiplying; no whole-number rounding of parts exists. *(changed in 014)*
- **UNT-010** A line with no amount reads the same at every quantity. For a line with an amount,
  the number shown at `n` is the number shown at 1 times `n`. The quantity never changes `base`,
  `hasVolume` or `hasAmount`. *(changed in 014)*

### Displayed measure text

- **UNT-011** A line's measure text is, by line unit and display unit: *(changed in 028)*

  ```
  measureText(line, unit, n):
    splash                         → "A splash of"
    pinch                          → "A pinch of"
    top                            → "Top with"
    no amount                      → none
    count (amount, no unit)        → "<amount × n>"
    g                              → "<amount × n> g"
    dash, drop, shot               → "1 <unit>" if amount × n = 1, else "<amount × n> <units>"
    barspoon, teaspoon, tablespoon → spoons(q × n),   q = amount × 4
    ml line, unit = ml             → millilitres(h2 × n)
    ml line, unit = oz             → ounces(q × n),   q = max(1, (h2 × 4 + 30) div 60)
    ml line, unit = parts          → parts(h × n),    h = (h2 × 4 + base2) div (2 × base2)
  ```

- **UNT-012** The displayed forms are: *(changed in 028)*

  ```
  millilitres(h2): w = h2 div 2, f = h2 mod 2
                   "<w>" + (f = 1 ? ".5" : "") + " ml"
  ounces(q):       w = q div 4, f = q mod 4
                   (w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f] + " oz"
  spoons(q):       w = q div 4, f = q mod 4
                   (w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f] + (q > 4 ? " <units>" : " <unit>")
  parts(h):        w = h div 2, f = h mod 2
                   "<w>" + (f = 1 ? "½" : "") + (h = 2 ? " part" : " parts")
  grams(n):        "<n> g"
  ```

- **UNT-013** The fractions are the single characters U+00BC `¼`, U+00BD `½` and U+00BE `¾`,
  written straight after the whole number with no space, and with no whole number when it is 0:
  `1½ oz`, `¾ oz`, `2 oz`, `½ barspoon`, `1½ barspoons`, `1 part`, `1½ parts`, `3 parts`. A half
  millilitre shows one decimal place with a full stop (`22.5 ml`, `7.5 ml`, `0.5 ml`); a whole
  number of millilitres shows none (`45 ml`), so 22.5 ml at quantity 2 reads `45 ml` and at
  quantity 3 reads `67.5 ml`. *(changed in 010)*
- **UNT-014** Unit words: `ml`, `oz` and `g` have one displayed form. The plurals of the other line units are
  `dashes`, `drops`, `shots`, `barspoons`, `teaspoons` and `tablespoons`. A dash, drop or shot line
  is singular only when its shown number is exactly 1 (`1 dash`, `2 dashes`, `1 drop` at quantity 2
  is `2 drops`). A spoon line is singular when its shown amount is at most one spoon (`¼ barspoon`,
  `¾ barspoon`, `1 barspoon`; `¼ barspoon` at quantity 4 reads `1 barspoon`) and plural above it
  (`1½ barspoons`, `2 teaspoons`). Parts are singular only at exactly one part (`1 part`, but
  `1½ parts`). *(changed in 028)*
- **UNT-015** `splash`, `pinch` and `top` read `A splash of`, `A pinch of` and `Top with` in
  every display unit and at every quantity (`Top with Soda water`, `A pinch of Salt`). A line with
  no unit and no amount has no measure, and its line text starts with the ingredient's name
  (`Orange slice`). *(changed in 010)*
- **UNT-016** In `ml`, a line of a shape catalog format 2 could hold reads as format 2's measure
  string did: whole millilitres as `<n> ml` (`60 ml`), dashes as `1 dash` or `<n> dashes`, a count
  as its number (`8`), and no measure as nothing. *(changed in 008)*
- **UNT-017** The formatter is pure: the same lines, display unit and quantity always give the same
  text. It reads no locale, clock or I/O. Numbers are written in ASCII digits with no grouping
  separator and never through a locale-aware number formatter, because the copy is English only and
  a device in any region renders the same string. *(changed in 014)*
- **UNT-018** Changing the display unit changes nothing but the measure text of volume lines.
  *(changed in 008)*

### Spoken measure

- **UNT-019** Assistive technology reads every measure from the table in UNT-020, in words, never
  from the displayed glyphs and never as `ml` or `oz` letters. The table applies to the multiplied
  amount (`3 ounces`, `4 and a half parts`). It applies on recipe detail and on the list's cards
  alike. *(changed in 014)*
- **UNT-020** The spoken measure table (`<w>` is the whole number; `<unit>` and `<units>` are a
  spoon's singular and plural words from UNT-014): *(changed in 028)*

  | Measure | Spoken |
  |---|---|
  | `<n> ml` | `<n> milliliters` (`1 milliliter` when n = 1) |
  | `0.5 ml` | `half a milliliter` |
  | `<w>.5 ml` | `<w> and a half milliliters` |
  | `¼ oz`, `½ oz`, `¾ oz` | `a quarter of an ounce`, `half an ounce`, `three quarters of an ounce` |
  | `<w> oz` | `1 ounce`, `<w> ounces` |
  | `<w>¼ oz`, `<w>½ oz`, `<w>¾ oz` | `<w> and a quarter ounces`, `<w> and a half ounces`, `<w> and three quarters ounces` |
  | `1 part`, `<w> parts` | as displayed |
  | `<w>½ parts` | `<w> and a half parts` |
  | `¼ <unit>`, `½ <unit>`, `¾ <unit>` (spoons) | `a quarter of a <unit>`, `half a <unit>`, `three quarters of a <unit>` |
  | `<w> <unit>` (spoons) | as displayed |
  | `<w>¼`, `<w>½`, `<w>¾ <units>` (spoons) | `<w> and a quarter <units>`, `<w> and a half <units>`, `<w> and three quarters <units>` |
  | `<n> g` | `<n> grams` (`1 gram` when n = 1) |
  | dashes, drops, shots, counts | as displayed |
  | `A splash of`, `A pinch of`, `Top with` | as displayed |

- **UNT-021** A line's spoken text is its line text (UNT-022) with the spoken measure in place of
  the displayed one, and the same words otherwise, a plural from UNT-023 included
  (`2 Sugar cubes`), and naming the same choices. What is announced after it (`Optional`, owned or not) and in what order is
  [recipes](./recipes.md)'. *(changed in 028)*

### Line text and count nouns

- **UNT-022** A line's text is `[measure] [names] [preparation]`, space-joined, each part left out
  when absent, so it never shows an empty slot, a dash or `null`. The names are the line's choices
  (CAT-072), each by its resolved catalog ingredient's name, in order: `A`, `A or B`, `A, B or C`.
  The recipe screen names every choice; a card names only the line's own ingredient
  ([recipes](./recipes.md), REC-018). Both build line text through the same function on each platform.
  *(changed in 028)*
- **UNT-023** A line that is a count has a word made plural: the last word of the preparation when there
  is one (`2 Lemon or Lime wedges`), otherwise the last word of every choice's name
  (`2 Lemons or Limes`; on a card, `2 Lemons`). When the catalog
  amount is 1, that happens only when `n` is greater than 1 (`1 Sugar cube`, `2 Sugar cubes`,
  `2 Egg whites`). When the catalog amount is above 1, it happens at every `n`, unless the word
  already ends in "s", in either case (`3 Cocktail cherries`, and `6 Mint leaves` as the catalog
  writes it). No other line's words change: dashes, drops, shots and spoons take their plural from
  UNT-014. The shipped catalog has six counts of 1: `1 Sugar cube` in the Champagne Cocktail,
  the Old Fashioned and the Sazerac, the Pisco Sour's `1 Egg white`, the Caipirinha's `1 Lime` and
  IBA Tiki's `1 Fresh ginger slice`. *(changed in 028)*
- **UNT-024** The plural of a word `w` (ASCII only; the word's own letters keep their case):
  *(changed in 014)*

  ```
  w ends in a consonant followed by "y"  → w without the "y" + "ies"   (Cherry → Cherries)
  w ends in "s", "x", "z", "ch" or "sh"  → w + "es"                    (Peach → Peaches)
  otherwise                              → w + "s"                     (cube → cubes, white → whites)
  ```

  Vowels are `a`, `e`, `i`, `o` and `u`, compared without case; a consonant is any other ASCII
  letter. The rule is deliberately small and right for every count noun in the shipped catalog; an
  irregular noun (`leaf`) would need a plural written in the catalog
  ([014 A3](../014-recipe-quantity/decisions.md)).

### Per-recipe outputs

- **UNT-025** `hasVolume` is true when any line of the recipe is a volume line. `hasAmount` is
  true when any line has an amount (a volume, a spoon, dashes, drops, a shot, grams or a count); `splash`,
  `pinch`, `top` and lines with no measure have none. `hasVolume` implies `hasAmount`.
  *(changed in 028)*
- **UNT-026** The unit control is shown only when `hasVolume` is true, because with no volume line
  every display unit renders identically. The quantity control is shown only when `hasAmount` is
  true, independently of the unit control, so a recipe with dashes or counts but no volume shows
  the quantity control alone, and a recipe with no amounts shows neither. Every shipped recipe has
  a volume line. Where the controls sit and what they say: [recipes](./recipes.md).
  *(changed in 014)*

### The shared fixture and its version

- **UNT-027** Both platforms reproduce every case of
  `specs/contracts/fixtures/units/unit-cases.json` exactly: `hasVolume`, `hasAmount`, and each
  line's displayed and spoken measure text; and, for a case whose lines name an ingredient, the
  whole line's displayed and spoken text, produced through the same function the screens use
  (UNT-022). *(changed in 014)*
- **UNT-028** The fixture format: *(changed in 014)*

  ```json
  {
    "unitContractVersion": 5,
    "cases": [
      {
        "id": "kebab-case-unique",
        "description": "what this case proves",
        "lines": [ { "amount": 60, "unit": "ml" }, { "amount": 2, "unit": "dash" }, { "amount": 1 }, {} ],
        "unit": "oz",
        "quantity": 1,
        "expected": {
          "hasVolume": true,
          "hasAmount": true,
          "lines": [
            { "text": "2 oz", "spoken": "2 ounces" },
            { "text": "2 dashes", "spoken": "2 dashes" },
            { "text": "1", "spoken": "1" },
            { "text": null, "spoken": null }
          ]
        }
      }
    ]
  }
  ```

  Each case is one recipe in one display unit, so a point that needs several units has a case for
  each. A line carries only `amount` and `unit`, because nothing else affects a measure, except in
  the plural cases, where it also carries `name` and may carry `preparation`, and its expected line
  also carries `line` and `lineSpoken`. `quantity` is optional and absent means 1. Every case
  carries `description`, `hasVolume` and `hasAmount`, and one expected line per input line; a line
  with no measure expects `null` text and spoken text. Case ids are unique.
- **UNT-029** `scripts/verify-unit-coverage.py` (`make verify-unit-coverage`) fails when a
  fixture case id is missing from either platform's unit suite
  (`ios/HomeBarTests/MeasureFormatterTests.swift`,
  `android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`), when two cases share an
  id, or when the fixture's `unitContractVersion` differs from the contract's. Each suite runs one
  test per case id. It reads `unitContractVersion` from this area spec's Contract versions.
  *(changed in 018)*
- **UNT-030** A change to these rules that alters any fixture result, and a change that adds
  fixture cases, moves `unitContractVersion` to the next number and updates the fixture and both
  platforms' suites in the same change (constitution, Contract changes). 010 and 014 each added
  cases only, changed no existing result, and still took a new version. *(changed in 010)*
- **UNT-031** `specs/contracts/fixtures/units/shipped-plurals.json` lists, A to Z, every plural
  UNT-023 makes from the shipped catalog: the name and preparation of each count line whose words
  change at 1 or 2 drinks, as changed. Both platforms' shipped-catalog tests fail unless the plurals
  they make are exactly that list. A plural is added only after someone has read it.
  *(changed in 023)*

### Removed

None.

## Copy

None. This area has no screens.

## Contract versions

**unitContractVersion**: 5

## Shared fixtures

`specs/contracts/fixtures/units/unit-cases.json`, 74 cases, at version 5, read directly from
`specs/` by both suites (there is no copy). Its cases assert these rules (UNT-026's control
visibility through `hasVolume` and `hasAmount`):

| Cases | Rules | What they prove |
|---|---|---|
| `ml-matches-v2-strings` | UNT-016, UNT-020 | ml (`1 milliliter` singular), dash 1 and 2, a count and a line with no measure read as format 2 did |
| `daiquiri-oz`, `daiquiri-parts` | UNT-007, UNT-008 | 60 / 25 / 20 ml read `2 oz`, `¾ oz`, `¾ oz`, and `3 parts`, `1½ parts`, `1 part` (the parts tie rounds up) |
| `equal-parts-oz`, `equal-parts-parts` | UNT-007, UNT-008 | 22 ml × 4 read `¾ oz` and `1 part` each |
| `oz-minimum-quarter` | UNT-007 | 3 ml and 1 ml read `¼ oz` |
| `oz-whole-and-fraction`, `oz-half-and-whole` | UNT-012, UNT-020 | 40, 45, 50, 100, 15 and 30 ml in oz, displayed and spoken, singular `1 ounce` |
| `parts-large-top-up-whole`, `parts-large-top-up-half`, `single-volume-line`, `optional-volume-line-counts-for-base` | UNT-006, UNT-008 | the base is the smallest line wherever it is listed; a lone line is `1 part` |
| `non-volume-lines-unchanged-ml`, `-oz`, `-parts`, `no-volume-lines` | UNT-002, UNT-025 | only the volume's text differs between units; no volume means `hasVolume` false |
| `ml-half-22-5-ml`, `-oz`, `-parts`; `ml-half-7-5-*`; `ml-half-12-5-*`; `ml-half-52-5-base-22-5-*`; `ml-half-only` | UNT-004, UNT-007, UNT-008, UNT-013, UNT-020 | half millilitres display, convert and are spoken (`half a milliliter`, `22 and a half milliliters`) |
| `drop-one`, `drop-six`, `barspoon-half`, `barspoon-quarter`, `barspoon-three-quarters`, `barspoon-one-and-a-half`, `teaspoon-two`, `tablespoon-one`, `shot-one` | UNT-011, UNT-014, UNT-020 | the non-volume units, singular and plural, spoken in words |
| `splash`, `pinch`, `top` | UNT-015, UNT-025 | the amount-less units, with `hasAmount` false |
| `grams-170`, `grams-170-times-3`, `gram-one`, `gram-one-times-3`, `grams-outside-base` | UNT-002, UNT-006, UNT-009, UNT-012, UNT-020 | grams are the same in every display unit, multiply, are spoken in words and aren't part of `base` |
| `iba-non-volume-unchanged-oz`, `iba-non-volume-unchanged-parts` | UNT-002 | all of the above beside a 60 ml line: only the volume converts |
| `quantity-volumes-oz-2`, `quantity-shown-quarter-times-4`, `quantity-oz-minimum-times-4`, `quantity-volumes-parts-2`, `quantity-half-part-times-3`, `quantity-single-line-parts-2`, `quantity-ml-times-3`, `quantity-half-ml-times-2`, `quantity-half-ml-times-3` | UNT-009, UNT-010, UNT-013 | the shown amount is what is multiplied, in every display unit |
| `quantity-dash-and-count-2`, `quantity-spoon-half-times-3`, `quantity-spoon-quarters-times-4`, `quantity-drop-and-shot-2`, `quantity-words-unchanged`, `quantity-no-amounts` | UNT-010, UNT-014, UNT-015, UNT-025 | non-volume amounts multiply and take their plural; amount-less lines don't change; `hasAmount` |
| `quantity-plural-preparation`, `quantity-plural-name`, `quantity-plural-y-and-es`, `quantity-no-plural-at-1`, `quantity-no-plural-when-written-plural` | UNT-021, UNT-022, UNT-023, UNT-024 | the count-noun plural on whole lines, displayed and spoken |
| `count-above-1-plural-name`, `count-above-1-plural-name-times-2`, `count-above-1-plural-preparation`, `count-above-1-plural-preparation-times-2`, `count-above-1-ends-in-s`, `count-of-1-ends-in-s` | UNT-021, UNT-022, UNT-023, UNT-024 | a count above 1 is plural at every quantity unless its last word ends in "s"; a count of 1 of a word that ends in "s" still takes `es` |

Both suites also check, over every line of the shipped catalog in every display unit, that a line
with no amount reads the same at quantities 1 and 4 and that a line with an amount shows four times
its number at 4 (UNT-010). Those checks read the shipped catalog, not a fixture. Recipe-level
examples (the Last Word's `22.5 ml`, `¾ oz` and `1 part`, the Tuxedo's spoons and the Mojito's
`Top with` in every unit) are asserted in both platforms' shipped-catalog tests.

`specs/contracts/fixtures/units/choice-names.json`, read directly by both platforms' suites, holds how a
line's choices are joined (UNT-022), whole lines with choices and their count plurals (UNT-023) as the
recipe screen and as a card read them, and
near-miss text with and without a choice ([recipes](./recipes.md), REC-019). It has no version of its own.

`specs/contracts/fixtures/units/shipped-plurals.json`, read directly by both platforms'
shipped-catalog tests, holds the approved plurals (UNT-031).

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| UNT-024 | A final `y` becomes `ies` only after a consonant, an ASCII letter other than a, e, i, o, u | Requires the character before the `y` to be an ASCII letter that is not a vowel; a digit, a hyphen or a non-ASCII letter such as `é` before the `y` takes `s` (`MeasureFormatter.plural`, `ios/HomeBar/Sources/Units/MeasureFormatter.swift`) | Treats any character other than a, e, i, o, u before the final `y` as a consonant, so a digit, a hyphen or `é` before it gives `ies` (`MeasureFormatter.plural`, `android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt`) | 2026-12-26. No shipped line reaches it (the only plural of a word ending in `y` is `Cocktail cherry`, after an `r`) and no fixture case covers it |

Otherwise compared on both platforms: the formatter's arithmetic and every branch of the measure,
display and spoken tables, unit words and plurals, `base`, `hasVolume`, `hasAmount`, the quantity
multiplication, line text and the plural rule, which controls each recipe shows, the card at
quantity 1, the absence of locale-aware formatting, and both fixture suites (69 cases each on that date,
`make verify-unit-coverage` passes).

## Not built yet

- **017 custom cocktails** (PR #93, branch `017-custom-cocktails`): adds an
  amount-entry contract with its own fixture (`specs/contracts/fixtures/authoring/amount-cases.json`,
  `amountContractVersion` 1) that stores an ounce entry as millilitres and formats it back with
  UNT-007's ounce rule, and extends `verify-unit-coverage.py` to name those cases. Custom cocktails
  would be rendered by this area's formatter. Would touch UNT-007, UNT-029 and UNT-030.
- **By-hand screen reader checks**: 008's VoiceOver and TalkBack pass (008 T056) and 014's (014
  T040) are still pending. UNT-019 to UNT-021 are asserted by the fixture and the accessibility
  harnesses, not yet heard on a device.

No other open spec (001 user story 3, 003, 007, 015, 016) changes how an amount is shown or spoken.

## History

| Change | What it changed here | Record |
|---|---|---|
| 028 | Cards name only a line's own ingredient (UNT-021 to UNT-023); `choice-names.json` | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | A line's choices in its text and its count plural (UNT-021 to UNT-023); `choice-names.json` | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | Grams, shown and spoken, the same in every display unit (UNT-002, UNT-011, UNT-012, UNT-014, UNT-020, UNT-025); 5 cases; `unitContractVersion` 5 | [specs/028-recipe-lines](../028-recipe-lines/) |
| 022 | The shipped counts of 1 gain IBA Tiki's ginger slice (UNT-023) | [specs/022-iba-2026-drinks](../022-iba-2026-drinks/) |
| 023 | A count above 1 is plural unless it ends in "s" (UNT-023); the approved plurals (UNT-031); 6 cases; `unitContractVersion` 4 | [specs/023-plural-counts](../023-plural-counts/) |
| 018 | `verify-unit-coverage` reads the version from this area (UNT-029) | [specs/018-living-specs](../018-living-specs/) |
| 014 | The quantity `n` multiplying the shown amount; the count-noun plural and whole-line text in the fixture; `hasAmount` and the quantity control's visibility; 20 cases; `unitContractVersion` 3 | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 010 | Half millilitres; quarter-amount spoons; the `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch` and `top` measures and their spoken forms; conversion on half millilitres; 27 cases; `unitContractVersion` 2 | [specs/010-iba-catalog](../010-iba-catalog/) |
| 008 | The display units `ml`, `oz` and `parts`; 1 oz = 30 ml to the nearest quarter; parts to the nearest half; the spoken measure table; `hasVolume`; the shared fixture (16 cases) and `verify-unit-coverage.py`; `unitContractVersion` 1 | [specs/008-recipe-options](../008-recipe-options/) |
