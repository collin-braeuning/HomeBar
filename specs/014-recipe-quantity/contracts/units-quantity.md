# Contract amendment: Display Units with a Quantity

**Status**: Proposed | **Amends**: [008's units.md](../../008-recipe-options/contracts/units.md)
(`unitContractVersion` 1 → 2, or → 3 if #50's amendment has merged first; decisions A11) |
**Spec**: [../spec.md](../spec.md) (FR-002 to FR-009) | **Research**: [R1](../research.md#r1--what-multiplying-the-shown-amount-means-in-integers)

This is the change to 008's measure arithmetic that the quantity needs, written as a proposal.
Implementation task T003 folds it into 008's `units.md` (the one normative units contract both
platforms implement), bumps `unitContractVersion` there, and replaces this file's body with a
pointer, so the arithmetic is never stated in two places that can drift. Everything in 008's
`units.md` that this document doesn't change still holds.

## Inputs (amended)

- `lines`: one recipe's decoded lines, in catalog order (unchanged).
- `unit`: `ml`, `oz` or `parts` (unchanged).
- `n`: the quantity, a whole number from 1 to 4. **New.** Recipe cards always pass 1. The
  formatter itself accepts any `n ≥ 1`; the 1-to-4 bound belongs to screen state (spec FR-005).

## Per line (amended)

`q` and `h` are 008's rounded quarter ounces and half parts, unchanged. The quantity multiplies the
amount **as shown**, which is the rounded value (Collin, 2026-12-24):

```
measureText(line, unit, n):
  no amount                     → none                          (unchanged at every n)
  count (amount, no unit)       → "<amount × n>"
  dash                          → "1 dash" if amount × n = 1, else "<amount × n> dashes"
  ml line, unit = ml            → "<amount × n> ml"
  ml line, unit = oz            → ounces(q × n),  q = max(1, (amount × 8 + 30) div 60)
  ml line, unit = parts         → parts(h × n),   h = (amount × 4 + base) div (2 × base)
```

`ounces()` and `parts()` are 008's functions, unchanged; they already handle any whole number of
quarters or halves (`ounces(12)` = `3 oz`, `parts(9)` = `4½ parts`, `parts(2)` = `1 part`). With
`n = 1` every result equals 008's, so no existing case changes.

Worked examples, all from the shipped catalog:

| Line | n | ml | oz | parts (base) |
|---|---|---|---|---|
| Daiquiri rum 60 ml | 2 | `120 ml` | `4 oz` (q 8 × 2) | `6 parts` (20; h 6 × 2) |
| Daiquiri lime 25 ml | 2 | `50 ml` | `1½ oz` (q 3 × 2) | `3 parts` (h 3 × 2) |
| Daiquiri lime 25 ml | 4 | `100 ml` | `3 oz` (q 3 × 4; exact 100 ml would be 3¼) | `6 parts` |
| Daiquiri syrup 20 ml | 3 | `60 ml` | `2¼ oz` (q 3 × 3) | `3 parts` (h 2 × 3) |
| Martini vermouth 10 ml | 4 | `40 ml` | `1 oz` (q 1 × 4) | `4 parts` (10) |
| Old Fashioned bitters 2 dash | 2 | `4 dashes` | same | same |
| Mojito mint 8 (count) | 2 | `16` | same | same |

### Spoken text (amended)

008's spoken table applies unchanged to the multiplied value: `3 ounces`, `1 and a half ounces`,
`2 and a quarter ounces`, `6 parts`, `4 and a half parts`, `120 milliliters`, `4 dashes`, `16`.

## Line text: count nouns (new)

008's line text is `[measure] [name] [preparation]`, space-joined, each omitted when absent. That
stays. One rule is added for count lines:

```
pluralizes(line, n) = line is a count (amount, no unit)
                      and line.amount = 1
                      and line has no amountMax          (#50's ranges; absent before #50)
                      and n > 1
```

When `pluralizes` holds, the **last word** of the line text is made plural: the last word of
`preparation` if there is one, otherwise the last word of the ingredient's name. Plural of a word
`w` (ASCII only, case kept):

```
w ends in a consonant followed by "y"  → w without the "y" + "ies"   (Cherry → Cherries)
w ends in "s", "x", "z", "ch" or "sh"  → w + "es"                    (Peach → Peaches)
otherwise                              → w + "s"                     (cube → cubes, white → whites)
```

Vowels are `a e i o u`, compared without case. The spoken line uses the same words. Shipped
lines this affects: the Old Fashioned's and Sazerac's `1 Sugar cube` and the Whiskey Sour's
`1 Egg white`. No other wording changes: lines written with an amount above 1 were written plural
by the catalog (`8 Mint leaves`), and `1 dash` already becomes `2 dashes` through 008's dash rule.

The rule is deliberately small. It is right for every count noun in the shipped catalog and for
the regular English nouns a catalog is likely to add; an irregular one (`leaf`) would need the
alternative in decisions A3 (a plural written in the catalog).

## Per recipe (amended)

```
hasVolume(lines) = any line is a volume line          (unchanged: shows the unit control)
hasAmount(lines) = any line has an amount             (new: shows the quantity control)
```

`hasVolume` implies `hasAmount`. A recipe can have `hasAmount` without `hasVolume` (dashes or
counts only); then the quantity shows and the unit control doesn't.

## Properties every implementation has (added)

- Pure, as before, now in `(lines, unit, n)`.
- `n = 1` reproduces 008 exactly, for every line in every unit.
- For every line with an amount, the number shown at `n` is the number shown at 1 times `n`
  (quarters for oz, halves for parts). Nothing is re-rounded.
- Lines with no amount read the same at every `n`.
- The quantity never changes `base`, `hasVolume` or `hasAmount`.

## Fixture changes (`specs/contracts/fixtures/units/unit-cases.json`)

- `unitContractVersion` moves with the contract (A11).
- A case MAY carry `"quantity"`; absent means 1. Every existing case keeps its expected output.
- Every case's `expected` gains `"hasAmount"` (true or false).
- A line MAY carry `"name"` and `"preparation"`; an expected line MAY carry `"line"` and
  `"lineSpoken"`, the whole line text. When present, both suites assert the whole line through the
  same function the screens use. Only the plural cases need them.

### New cases

| id | lines | unit | n | expected |
|---|---|---|---|---|
| `quantity-daiquiri-oz-2` | 60 / 25 / 20 ml | oz | 2 | `4 oz` / `1½ oz` / `1½ oz`; spoken `4 ounces`, `1 and a half ounces` |
| `quantity-shown-quarter-times-4` | 25 ml | oz | 4 | `3 oz`, spoken `3 ounces` (not `3¼ oz`) |
| `quantity-oz-minimum-times-4` | 3 ml | oz | 4 | `1 oz` |
| `quantity-daiquiri-parts-2` | 60 / 25 / 20 ml | parts | 2 | `6 parts` / `3 parts` / `2 parts` |
| `quantity-half-part-times-3` | 30 / 20 ml | parts | 3 | `4½ parts` / `3 parts`; spoken `4 and a half parts` |
| `quantity-single-line-parts-2` | 60 ml | parts | 2 | `2 parts` (never `1 part`) |
| `quantity-ml-times-3` | 60 / 1 ml | ml | 3 | `180 ml` / `3 ml`, spoken `180 milliliters` / `3 milliliters` |
| `quantity-dash-and-count-2` | 1 dash, 2 dash, 8 (count), none | oz | 2 | `2 dashes`, `4 dashes`, `16`, none; `hasVolume` false, `hasAmount` true |
| `quantity-no-amounts` | none, none | oz | 3 | none, none; `hasVolume` false, `hasAmount` false |
| `quantity-plural-preparation` | 1 count, name `Sugar`, preparation `cube` | oz | 2 | line `2 Sugar cubes` |
| `quantity-plural-name` | 1 count, name `Egg white` | oz | 2 | line `2 Egg whites` |
| `quantity-plural-y-and-es` | 1 count `Cherry`; 1 count `Peach` | oz | 3 | lines `3 Cherries`, `3 Peaches` |
| `quantity-no-plural-at-1` | 1 count, `Sugar` `cube` | oz | 1 | line `1 Sugar cube` |
| `quantity-no-plural-when-written-plural` | 8 count, `Mint` `leaves` | oz | 2 | line `16 Mint leaves` |

`scripts/verify-unit-coverage.py` needs no change: it already fails when any case id is missing
from either platform's formatter suite, and checks the version against 008's `units.md`.

## If #50 (IBA measures) lands first

#50's `measures-iba.md` amends the same contract (half millilitres, spoon units, ranges, amount-less
units). Under a quantity:

| #50 shape | At quantity `n` |
|---|---|
| half ml (`22.5 ml`) | `h2 × n` half millilitres: `22.5 ml` × 3 = `67.5 ml`; oz `q × n`, parts `h × n` from #50's formulas |
| barspoon / teaspoon / tablespoon (quarters) | `amountQuarters × n`: `½ barspoon` × 3 = `1½ barspoons`; #50's singular/plural rule on the result |
| dash, drop, shot, count with an amount | `amount × n` |
| a range (`amountMax`) | both ends × `n`: `2–3 dashes` × 2 = `4–6 dashes`; `6–8` × 2 = `12–16` |
| `A few dashes of`, `A few drops of`, `A splash of`, `A pinch of`, `Top with` | unchanged at every `n` (no amount, A8) |
| `hasAmount` | true for any line with an `amount`, whatever its unit |

The version then goes to 3, and this feature's cases are added beside #50's.
