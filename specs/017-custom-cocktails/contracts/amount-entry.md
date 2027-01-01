# Contract: Amount Entry

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) (FR-010, FR-011, FR-023, SC-004) |
**Research**: [R4](../research.md#r4--amount-entry-and-oz-to-ml)

How the editor turns what a person types into a stored amount, and a stored amount back into
text. Defined on characters and integers only: neither platform's number parser or locale is
used. Both platforms MUST pass every case of `specs/contracts/fixtures/authoring/amount-cases.json`
(`amountContractVersion: 1`).

## Measure kinds

| Kind | Typed | Stored `amount` / `unit` / `entryUnit` |
|---|---|---|
| `ml` | whole number 1–10000 | `n` / `ml` / `ml` |
| `oz` | quarter steps, ¼–330 | `(15 × q + 1) div 2` / `ml` / `oz`, where `q` = amount in quarters |
| `dashes` | whole number 1–100 | `n` / `dash` / — |
| `count` | whole number 1–100 | `n` / — / — |
| `none` | nothing (the field is hidden) | — / — / — |

## Parsing `parse(text, kind)`

1. Trim spaces (U+0020, U+00A0) at both ends. Empty → `missing`.
2. Accepted forms, after trimming (`d` = ASCII digits `0`–`9`):
   - `d+` — a whole number
   - `d+` `.` or `,` `d+` — a decimal (one separator, digits on both sides; `.5` and `5.` are
     `invalid`)
   - `d+ d+/d+` — a whole number, one or more spaces, a fraction (`1 1/2`)
   - `d+/d+` — a fraction (`3/4`)
   - optional `d+`, optional spaces, then one of `¼` `½` `¾` (`1½`, `1 ½`, `¾`)
   Anything else → `invalid`. Leading zeros are allowed (`01.5`).
3. The value is computed exactly as a fraction `p / r` of integers (a decimal `a.bc` is
   `abc / 100`; at most 4 digits after the separator, else `invalid`). A zero denominator →
   `invalid`.
4. By kind:
   - `ml`, `dashes`, `count`: the value must be a whole number (`r` divides `p`), else
     `notWhole`; then within the kind's range, else `outOfRange`.
   - `oz`: `q = 4p / r` must be a whole number, else `notQuarter`; then `1 ≤ q ≤ 1320`, else
     `outOfRange`.
5. Result: the stored triple from the table, or one of `missing`, `invalid`, `notWhole`,
   `notQuarter`, `outOfRange`. Each maps to copy in `copy.md`.

## Formatting for the editor `formatEntry(amount, unit, entryUnit)`

What a field shows when an existing cocktail is opened:
- `ml` entry: the amount as digits (`45`).
- `oz` entry: `q = max(1, (8 × amount + 30) div 60)` (008's oz rule), written as digits with a
  decimal point and no trailing zeros: `0.25`, `0.5`, `0.75`, `1`, `1.25` … (`.` always, as the
  field's canonical form; the person may type `,`).
- `dash` / count: digits.

Round trip: for every `q` from 1 to 1320, `parse(formatEntry(store(q)), oz)` gives back `q`, and
008's display shows `q` quarters (SC-004). Each platform's tests check the whole range, not
samples.

## Fixture

`amount-cases.json` cases: `{ "id", "kind", "text", "expect": { "amount", "unit", "entryUnit" } |
{ "error": "<code>" } }` and `{ "id", "format": { "amount", "unit", "entryUnit" }, "text" }`. At
least: each accepted form; `1,5` and `1.5` oz; `1 1/2`, `1½`, `1 ½`, `¾`; `0.3` oz (`notQuarter`);
`1.5` ml (`notWhole`); `0`, `10001` ml and `330.25` oz (`outOfRange`); `abc`, `1..5`, `1/0`, `.5`
(`invalid`); spaces and a no-break space around a value; full-width digits (`１`, `invalid`: only
ASCII digits). `scripts/verify-unit-coverage.py` is extended to name these cases too (one gate for
both measure fixtures).
