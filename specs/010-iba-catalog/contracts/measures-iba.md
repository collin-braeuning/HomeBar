# Contract: Catalog Format, Version 5, and Units — IBA Measures

**Status**: Proposed | **Supersedes**: version 4, defined by [009's catalog-format-v4.md](../../009-recipe-source/contracts/catalog-format-v4.md),
which carries over [008's line rules](../../008-recipe-options/contracts/catalog-format-v3.md) | **Amends**: [008's units.md](../../008-recipe-options/contracts/units.md) (`unitContractVersion` 1 → 2) |
**Spec**: [../spec.md](../spec.md) | **Research**: [R2](../research.md#r2--measures-the-format-cant-hold-yet)

Every rule here MUST hold on **both** platforms (Principle III). Everything in version 4 and in 008's units
contract that this document doesn't change still holds, `source` and its `url` included.

**Version.** `schemaVersion` is 5. A reader decodes 5 and refuses every other version, 1 to 4
included, before reading either array (decision A1). `scenarios.json` has a `schemaVersion` of its
own; it is a different format and does not change.

## A line's measure

Version 4's line keys, which are 008's, keep their names: `amount`, `unit`, `preparation`,
`optional`. Version 5 widens what `amount` and `unit` may hold and adds `amountMax`.

| Key | Rule |
|---|---|
| `amount` | A JSON number, greater than 0 and at most 10000, that is a whole multiple of **0.25**. With `unit: "ml"` it MUST be a multiple of **0.5**. Absent or `null` means no number |
| `unit` | One of `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch`, `top`. Absent or `null` with an amount means a count |
| `amountMax` | Optional. Only with an `amount` and no unit or a non-`ml` unit. A whole number greater than `amount` |

Which combinations are valid:

| `unit` | `amount` | `amountMax` | Meaning |
|---|---|---|---|
| `ml` | required, multiple of 0.5 | not allowed | a volume; the only unit that converts |
| `dash`, `drop` | required, whole | allowed | a small count; the dataset's "few" is written as a number (O10) |
| `barspoon`, `teaspoon`, `tablespoon` | required, multiple of 0.25 | allowed | spoon measures |
| `shot` | required, whole | allowed | |
| `splash`, `pinch`, `top` | **must be absent** | not allowed | an amount the drink defines by taste or by the glass |
| none | whole | allowed | a count (`1 Sugar cube`, `6–8 Mint leaves`) |
| none | absent | not allowed | no measure (a garnish) |

"Multiple of 0.25" is checked exactly: a decoder multiplies by 4 and requires an integer
(`22.5 × 4 = 90`). JSON's `22.5` and `22.50` are the same number. `22.4`, `0`, `-1`, `"22.5"`
and `true` are faults. Both platforms MUST hold amounts as integer quarters internally
(`amountQuarters = amount × 4`), never as floating point past decoding.

## Failure semantics additions

Recipe-level faults, accumulated and sorted with the recipe's others (v2 to v4).

| Failure | contributes to `field` | Asserted by |
|---|---|---|
| `amount` present and not a positive multiple of 0.25 up to 10000 | `ingredients[<n>].amount` | `line-fields-iba.json` |
| `amount` on an `ml` line not a multiple of 0.5 | `ingredients[<n>].amount` | `line-fields-iba.json` |
| `amount` with a fractional part on a count, `dash`, `drop` or `shot` line | `ingredients[<n>].amount` | `line-fields-iba.json` |
| `unit` present and not in the list | `ingredients[<n>].unit` | `line-fields-iba.json` |
| `unit` is `ml`, `dash`, `drop`, `barspoon`, `teaspoon`, `tablespoon` or `shot` with no `amount` | `ingredients[<n>].unit` | `line-fields-iba.json` |
| `unit` is `splash`, `pinch` or `top` with an `amount` | `ingredients[<n>].amount` | `line-fields-iba.json` |
| `amountMax` present and not a whole number greater than `amount`, or with no `amount`, or on an `ml`, `splash`, `pinch` or `top` line | `ingredients[<n>].amountMax` | `line-fields-iba.json` |

When a line breaks more than one rule, each key is judged once, and both platforms report the same
fields:

- **`unit` first.** An unknown `unit` is a `unit` fault. The rules that depend on the unit are then
  skipped for `amount`, which is checked only as a positive multiple of 0.25 up to 10000. So `2.5`
  with `"oz"` reports `unit` alone, and `0.3` with `"oz"` reports both.
- **A bad `amount` is still an amount.** It is reported on its own path and never also as a `unit`
  with no amount, as in 008.
- **`amountMax` is judged on its own.** It is a fault wherever the table doesn't allow it, whatever
  `amount` is: `splash` with `amount` 1 and `amountMax` 2 reports both. It is compared with `amount`
  only when `amount` is valid, and skipped when `unit` is unknown.

008's rows "`unit` not `ml` or `dash`" and "`unit` with no `amount`" are replaced by the rows above.
Every fault in `line-fields-v3.json` is still a fault: `"unit": "oz"` isn't a catalog unit, its unit
with no amount is `ml`, and its `2.5` is a count. Only its version changes. What version 5 newly
accepts from version 4's faults: a half amount on `ml`.

## Rendering

A line renders as `[measure] [name] [preparation]` (v2 to v4). `[measure]` for the new shapes:

| Shape | ml / oz / parts display | Spoken |
|---|---|---|
| `ml`, half amount | ml: `22.5 ml`; oz and parts: converted (below) | `22 and a half milliliters` |
| `dash` 1 / n / range | `1 dash`, `3 dashes`, `2–3 dashes` | `1 dash`, `3 dashes`, `2 to 3 dashes` |
| `drop` 1 / n / range | `1 drop`, `6 drops`, `2–3 drops` | same words, `to` for the range |
| `barspoon` | `1 barspoon`, `2 barspoons`, `½ barspoon`, `¼ barspoon`, `1½ barspoons` | `1 barspoon`, `2 barspoons`, `half a barspoon`, `a quarter of a barspoon`, `1 and a half barspoons` |
| `teaspoon`, `tablespoon` | as barspoon (`1 teaspoon`, `2 teaspoons`, `½ teaspoon`) | as barspoon |
| `shot` | `1 shot`, `2 shots` | same |
| `splash` | `A splash of` | same |
| `pinch` | `A pinch of` | same |
| `top` | `Top with` | same |
| count range | `6–8` | `6 to 8` |

So: `2 dashes Angostura bitters`, `Top with Soda water`, `A pinch of Salt`, `6–8 Mint
leaves`, `½ barspoon Maraschino liqueur`.

Formatting rules:

- A quarter amount `q` (in quarters) shows as `w = q div 4` and `f = q mod 4`:
  `(w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f]`, the same glyphs as 008's ounces. Plural when
  the amount is greater than 1 (`1½ barspoons`), singular at or below 1 (`½ barspoon`).
- A half-millilitre amount shows with one decimal place and a full stop: `22.5 ml`, `7.5 ml`.
  A whole amount shows with none: `45 ml`. No locale formatting (English only, as 008).
- The range dash is U+2013 EN DASH with no spaces: `6–8`. Both ends are whole numbers.
- Spoken quarters: `¼` → `a quarter of a <unit>`, `½` → `half a <unit>`, `¾` → `three quarters of a
  <unit>`; with a whole part, `<w> and a quarter <units>`, `<w> and a half <units>`, `<w> and three
  quarters <units>`. Spoken half ml: `<w> and a half milliliters`.

## Units (amends units.md, `unitContractVersion` 2)

- **Volume lines are `ml` lines**, as before. Every other unit, every count, and every line with no
  amount renders the same in ml, oz and parts.
- Conversion works on **half millilitres**: `h2 = amount × 2` (an integer). In 008's formulas,
  replace `amount` with `h2` and `base` with `base2 = 2 × base`:
  - oz: `q = max(1, (h2 × 4 + 30) div 60)` quarter ounces. For whole ml this is 008's formula
    exactly (`h2 × 4 = amount × 8`), so every existing case keeps its result.
  - parts: `h = (h2 × 4 + base2) div (2 × base2)` half parts, which is 008's formula with both
    sides doubled, so existing results are unchanged.
- `base` is the smallest `ml` amount in the recipe, optional lines included, as before.
- `unitContractVersion` goes to 2 because the fixture gains cases; no existing case changes.

### New fixture cases (`fixtures/units/unit-cases.json`)

| Case id | Line | ml | oz | parts (base) | Spoken (ml) |
|---|---|---|---|---|---|
| `ml-half-22-5` | 22.5 ml | `22.5 ml` | `¾ oz` | `1 part` (22.5) | `22 and a half milliliters` |
| `ml-half-7-5` | 7.5 ml | `7.5 ml` | `¼ oz` | `1 part` (7.5) | `7 and a half milliliters` |
| `ml-half-52-5-base-22-5` | 52.5 ml | `52.5 ml` | `1¾ oz` | `2½ parts` (22.5) | `52 and a half milliliters` |
| `ml-half-12-5` | 12.5 ml | `12.5 ml` | `½ oz` | `1 part` (12.5) | `12 and a half milliliters` |
| `drop-one` | 1 drop | `1 drop` | same | same | `1 drop` |
| `drop-six` | 6 drop | `6 drops` | same | same | `6 drops` |
| `barspoon-half` | 0.5 barspoon | `½ barspoon` | same | same | `half a barspoon` |
| `barspoon-quarter` | 0.25 barspoon | `¼ barspoon` | same | same | `a quarter of a barspoon` |
| `barspoon-three-quarters` | 0.75 barspoon | `¾ barspoon` | same | same | `three quarters of a barspoon` |
| `barspoon-one-and-a-half` | 1.5 barspoon | `1½ barspoons` | same | same | `1 and a half barspoons` |
| `teaspoon-two` | 2 teaspoon | `2 teaspoons` | same | same | `2 teaspoons` |
| `tablespoon-one` | 1 tablespoon | `1 tablespoon` | same | same | `1 tablespoon` |
| `shot-one` | 1 shot | `1 shot` | same | same | `1 shot` |
| `splash` | splash | `A splash of` | same | same | `A splash of` |
| `pinch` | pinch | `A pinch of` | same | same | `A pinch of` |
| `top` | top | `Top with` | same | same | `Top with` |
| `count-range` | 6, amountMax 8 | `6–8` | same | same | `6 to 8` |

Arithmetic check, parts: 52.5 ml over base 22.5 ml: `h2 = 105`, `base2 = 45`,
`h = (420 + 45) div 90 = 5` → `2½ parts`. oz: `(105 × 4 + 30) div 60 = 450 div 60 = 7` → `1¾ oz`.
12.5 ml: `(25 × 4 + 30) div 60 = 2` → `½ oz`. 7.5 ml: `(15 × 4 + 30) div 60 = 1` → `¼ oz`.

## Fixtures

### Changed

The 13 fixtures at version 4 move to version 5 and otherwise stay as they are, so each still
asserts exactly what it asserted.

### New

| Fixture | Asserts |
|---|---|
| `line-fields-iba.json` | Ten recipes. The first loads, with one line of each new shape (half ml, drop, ½ barspoon, 2 teaspoons, 1 tablespoon, 1 shot, splash, pinch, top, a count range). The others carry, in order: `"amount": 22.25` with `unit: "ml"`; `"amount": 0.3` with `unit: "barspoon"`; `"amount": 1.5` with no unit; `"unit": "splash"` with `"amount": 1`; `"unit": "teaspoon"` with no amount; `"amountMax": 2` with `"amount": 3`; `"amountMax": 4` on an `ml` line; `"unit": "oz"` with `"amount": 2.5`; `"unit": "splash"` with `"amount": 1` and `"amountMax": 2`. Expected `field` lists: `["ingredients[0].amount"]` for the first four faults (the splash one reports `amount`), then `["ingredients[0].unit"]`, `["ingredients[0].amountMax"]`, `["ingredients[0].amountMax"]`, `["ingredients[0].unit"]`, `["ingredients[0].amount", "ingredients[0].amountMax"]`. One recipe loads |
| `v4-document.json` | A well-formed version 4 document with a full `source`. Refused: the error state, not a read of its recipes |

`valid-minimal.json` changes only its version; the happy path for new shapes is `line-fields-iba.json`'s first
recipe, and the shipped catalog itself (SC-001).
