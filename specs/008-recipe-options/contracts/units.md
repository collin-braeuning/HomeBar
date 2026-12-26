# Contract: Display Units

**unitContractVersion**: 2 | **Spec**: [../spec.md](../spec.md) (US2, FR-008 to FR-013) |
**Research**: [R3](../research.md#r3--conversion-arithmetic-both-platforms-can-agree-on-exactly)

> **Amended by 010.** [010's measures-iba.md](../../010-iba-catalog/contracts/measures-iba.md)
> widened line amounts (half ml, quarter spoons) and units, and moved this contract to
> `unitContractVersion` 2 with added cases only. Its unit rules are included below. Which `amount`
> and `unit` combinations a catalog may hold stays defined there.

The arithmetic and wording both platforms implement when a recipe is shown in `ml`, `oz` or
`parts`. Normative: where this document and an implementation disagree, the implementation is
wrong. The shared fixture `specs/contracts/fixtures/units/unit-cases.json` is its executable
form, and both platforms MUST reproduce every case exactly, displayed and spoken text included.

Changing anything below that alters a fixture result bumps `unitContractVersion` and updates the
fixture and both platforms in the same milestone.

## Inputs

- `lines`: one recipe's decoded lines, in catalog order.
- `unit`: `ml`, `oz` or `parts`.

## Definitions

- A **volume line** has `unit: ml`. Only volume lines convert.
- `amount` is a multiple of 0.25, and of 0.5 on a volume line. It is held as whole quarters, never
  as floating point.
- `h2` = a volume line's `amount × 2`: its size in half millilitres, an integer.
- `base` = the smallest `amount` among the recipe's volume lines, optional lines included. Defined
  only when there is at least one volume line. `base2` = `2 × base`, an integer.
- `q` is a number of quarters: of an ounce, or of a spoon (`amount × 4`).
- `div` is integer division of non-negative integers.

## Per line

```
measureText(line, unit):
  splash                        → "A splash of"
  pinch                         → "A pinch of"
  top                           → "Top with"
  no amount                     → none
  count (amount, no unit)       → "<amount>"
  dash, drop, shot              → "1 <unit>" if amount = 1, else "<amount> <units>"
  barspoon, teaspoon, tablespoon → spoons(q), q = amount × 4
  ml line, unit = ml            → millilitres(h2)
  ml line, unit = oz            → ounces(q),  q = max(1, (h2 × 4 + 30) div 60)
  ml line, unit = parts         → parts(h),   h = (h2 × 4 + base2) div (2 × base2)
```

The plurals are `dashes`, `drops`, `shots`, `barspoons`, `teaspoons` and `tablespoons`.

For oz, `q` counts quarter ounces (round half up of `amount × 4 ÷ 30`, never below one quarter).
`h` counts half parts (round half up of `amount × 2 ÷ base`); since `amount ≥ base`, `h ≥ 2`.
For whole millilitres both give the results version 1 gave.

### Displayed text

```
millilitres(h2): w = h2 div 2, f = h2 mod 2
            "<w>" + (f = 1 ? ".5" : "") + " ml"
ounces(q):  w = q div 4, f = q mod 4
            (w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f] + " oz"
spoons(q):  w = q div 4, f = q mod 4
            (w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f] + (q > 4 ? " <units>" : " <unit>")
parts(h):   w = h div 2, f = h mod 2
            "<w>" + (f = 1 ? "½" : "") + (h = 2 ? " part" : " parts")
```

The fractions are the single characters U+00BC `¼`, U+00BD `½`, U+00BE `¾`, written straight after
the whole number with no space: `1½ oz`, `¾ oz`, `2 oz`, `½ barspoon`, `1½ barspoons`, `1 part`,
`1½ parts`, `3 parts`. A half millilitre is one decimal place with a full stop: `22.5 ml`.

### Spoken text

Assistive technology reads every measure from this table, never from the displayed glyphs.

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
| dashes, drops, shots, counts | as displayed |
| `A splash of`, `A pinch of`, `Top with` | as displayed |

The whole line is spoken as `[spoken measure] [name] [preparation]`, followed by 004's owned or
not-owned state and `Optional` where it applies, in 004's existing order. A card in the recipe
list shows and speaks its lines from the same tables, in the same unit.

## Per recipe

```
hasVolume(lines) = any line is a volume line
```

The unit control is shown only when `hasVolume` is true (spec FR-008). With no volume lines every
unit renders identically, so there is nothing to choose.

## Properties every implementation has

- Pure: same lines and unit, same text. No locale, no clock, no I/O. Number formatting MUST NOT
  use a locale-aware formatter (no grouping separators, ASCII digits), because the copy is
  English only and a device in another region must render the same string.
- In `ml`, a line of a shape version 2 had (whole ml, dash, count, no measure) displays as its v2
  `measure` string (`catalog-format-v3.md`).
- Non-volume lines render identically in all three units.
- `base` is per recipe even though the unit is shared: parts in one recipe never depend on another.
- Changing the unit changes nothing outside the measure text.

## Fixture format

```json
{
  "unitContractVersion": 2,
  "cases": [
    {
      "id": "kebab-case-unique",
      "description": "what this case proves",
      "lines": [ { "amount": 60, "unit": "ml" }, { "amount": 2, "unit": "dash" }, { "amount": 1 }, {} ],
      "unit": "oz",
      "expected": {
        "hasVolume": true,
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

Lines carry only `amount` and `unit`, because nothing else affects a measure.

### Cases

One recipe in one unit per case, so a point that needs several units has a case for each.

| id | Proves |
|---|---|
| `ml-matches-v2-strings` | ml (`1 milliliter` in the singular), dash (1 and 2), count and unmeasured lines render as v2 did |
| `daiquiri-oz` | 60 / 25 / 20 ml → `2 oz`, `¾ oz`, `¾ oz` |
| `daiquiri-parts` | 60 / 25 / 20 ml → `3 parts`, `1½ parts`, `1 part` (`parts-tie-rounds-up`: 25 over 20 is exactly 1¼ and rounds up) |
| `equal-parts-oz` | 22 ml × 4 → `¾ oz` each |
| `equal-parts-parts` | 22 ml × 4 → `1 part` each |
| `oz-minimum-quarter` | 3 ml and 1 ml → `¼ oz` (never `0 oz`) |
| `oz-whole-and-fraction` | 40, 45, 50, 100 ml → `1¼ oz`, `1½ oz`, `1¾ oz`, `3¼ oz` with their spoken forms |
| `oz-half-and-whole` | 15 and 30 ml → `½ oz`, `1 oz`, spoken `half an ounce`, `1 ounce` |
| `parts-large-top-up-whole` | 50 / 150 ml → `1 part`, `3 parts` |
| `parts-large-top-up-half` | 60 / 100 ml → `1 part`, `1½ parts` |
| `single-volume-line` | one 60 ml line → `1 part` |
| `non-volume-lines-unchanged-ml`, `-oz`, `-parts` | the same dash, count and unmeasured lines beside a 60 ml line: only the volume's text differs between the three |
| `no-volume-lines` | dashes and counts only → `hasVolume` false, text as written |
| `optional-volume-line-counts-for-base` | the smallest line is the base even when it is listed after others |
| `ml-half-22-5-ml`, `-oz`, `-parts` | a lone 22.5 ml → `22.5 ml`, `¾ oz`, `1 part` |
| `ml-half-7-5-ml`, `-oz`, `-parts` | a lone 7.5 ml → `7.5 ml`, `¼ oz`, `1 part` |
| `ml-half-52-5-base-22-5-ml`, `-oz`, `-parts` | 52.5 ml before a 22.5 ml base → `52.5 ml`, `1¾ oz`, `2½ parts` |
| `ml-half-12-5-ml`, `-oz`, `-parts` | a lone 12.5 ml → `12.5 ml`, `½ oz`, `1 part` |
| `ml-half-only` | 0.5 ml → `0.5 ml`, spoken `half a milliliter` |
| `drop-one`, `drop-six` | `1 drop`, `6 drops` |
| `barspoon-half`, `barspoon-quarter`, `barspoon-three-quarters` | `½`, `¼`, `¾ barspoon`, spoken in words |
| `barspoon-one-and-a-half` | `1½ barspoons`, plural |
| `teaspoon-two`, `tablespoon-one` | `2 teaspoons`, `1 tablespoon` |
| `shot-one` | `1 shot` |
| `splash`, `pinch`, `top` | `A splash of`, `A pinch of`, `Top with` |
| `iba-non-volume-unchanged-oz`, `-parts` | the lines of the twelve cases from `drop-one` to `top`, after a 60 ml line: only the volume converts |

`scripts/verify-unit-coverage.py` (new, modelled on `verify-match-coverage.py`) fails when a case
id is not named in each platform's unit test suite.
