# Contract: Display Units

**unitContractVersion**: 1 | **Spec**: [../spec.md](../spec.md) (US2, FR-008 to FR-013) |
**Research**: [R3](../research.md#r3--conversion-arithmetic-both-platforms-can-agree-on-exactly)

> **Amended by 010.** [010's measures-iba.md](../../010-iba-catalog/contracts/measures-iba.md)
> widens line amounts (half ml, quarter spoons, ranges) and units, and moves this contract to
> `unitContractVersion` 2 with added cases only.

The arithmetic and wording both platforms implement when a recipe is shown in `ml`, `oz` or
`parts`. Normative: where this document and an implementation disagree, the implementation is
wrong. The shared fixture `specs/contracts/fixtures/units/unit-cases.json` is its executable
form, and both platforms MUST reproduce every case exactly, displayed and spoken text included.

Changing anything below that alters a fixture result bumps `unitContractVersion` and updates the
fixture and both platforms in the same milestone.

## Inputs

- `lines`: one recipe's decoded v3 lines, in catalog order.
- `unit`: `ml`, `oz` or `parts`.

## Definitions

- A **volume line** has `unit: ml`. Only volume lines convert.
- `base` = the smallest `amount` among the recipe's volume lines, optional lines included. Defined
  only when there is at least one volume line.
- `div` is integer division of non-negative integers.

## Per line

```
measureText(line, unit):
  no amount                     → none
  count (amount, no unit)       → "<amount>"
  dash                          → "1 dash" if amount = 1, else "<amount> dashes"
  ml line, unit = ml            → "<amount> ml"
  ml line, unit = oz            → ounces(q),  q = max(1, (amount × 8 + 30) div 60)
  ml line, unit = parts         → parts(h),   h = (amount × 4 + base) div (2 × base)
```

`q` counts quarter ounces (round half up of `amount × 4 ÷ 30`, never below one quarter). `h`
counts half parts (round half up of `amount × 2 ÷ base`); since `amount ≥ base`, `h ≥ 2`.

### Displayed text

```
ounces(q):  w = q div 4, f = q mod 4
            (w > 0 ? "<w>" : "") + ["", "¼", "½", "¾"][f] + " oz"
parts(h):   w = h div 2, f = h mod 2
            "<w>" + (f = 1 ? "½" : "") + (h = 2 ? " part" : " parts")
```

The fractions are the single characters U+00BC `¼`, U+00BD `½`, U+00BE `¾`, written straight after
the whole number with no space: `1½ oz`, `¾ oz`, `2 oz`, `1 part`, `1½ parts`, `3 parts`.

### Spoken text

Assistive technology reads every measure from this table, never from the displayed glyphs.

| Measure | Spoken |
|---|---|
| `<n> ml` | `<n> milliliters` (`1 milliliter` when n = 1) |
| `¼ oz`, `½ oz`, `¾ oz` | `a quarter of an ounce`, `half an ounce`, `three quarters of an ounce` |
| `<w> oz` | `1 ounce`, `<w> ounces` |
| `<w>¼ oz`, `<w>½ oz`, `<w>¾ oz` | `<w> and a quarter ounces`, `<w> and a half ounces`, `<w> and three quarters ounces` |
| `1 part`, `<w> parts` | as displayed |
| `<w>½ parts` | `<w> and a half parts` |
| dashes, counts | as displayed |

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
- In `ml`, every line's displayed text equals its v2 `measure` string (`catalog-format-v3.md`).
- Non-volume lines render identically in all three units.
- `base` is per recipe even though the unit is shared: parts in one recipe never depend on another.
- Changing the unit changes nothing outside the measure text.

## Fixture format

```json
{
  "unitContractVersion": 1,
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

`scripts/verify-unit-coverage.py` (new, modelled on `verify-match-coverage.py`) fails when a case
id is not named in each platform's unit test suite.
