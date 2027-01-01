# Contract: Custom Cocktail Body (bodyVersion 1)

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) (FR-004, FR-011, FR-012, FR-020) |
**Research**: [R3](../research.md#r3--the-body-shape)

The lines and steps of one custom cocktail, as one JSON object stored in
`UserRecipeRecord.body`. Both platforms MUST encode and decode it identically, proven by
`specs/contracts/fixtures/user-recipes/body-cases.json`. It is written so a later share-by-file
format can carry it unchanged.

## Shape

```json
{
  "bodyVersion": 1,
  "lines": [
    { "ingredientId": "…", "ingredientName": "Gin", "amount": 45, "unit": "ml", "entryUnit": "oz" },
    { "ingredientId": "…", "ingredientName": "Angostura bitters", "amount": 2, "unit": "dash" },
    { "ingredientId": "…", "ingredientName": "Mint", "amount": 8, "preparation": "leaves" },
    { "ingredientId": "…", "ingredientName": "Orange", "preparation": "peel", "optional": true }
  ],
  "steps": ["Stir with ice.", "Strain over a big cube."]
}
```

| Key | Rule |
|---|---|
| `bodyVersion` | Integer `1`. Any other value: the body is refused (store row S13) |
| `lines` | Array of 1–20 line objects |
| `lines[].ingredientId` | Lower-case UUID string |
| `lines[].ingredientName` | Non-empty string, at most 100 characters |
| `lines[].amount` | Integer 1–10000, or absent. JSON `true`, `1.5`, `"45"` are faults |
| `lines[].unit` | `"ml"` or `"dash"`, or absent. Present only with `amount` |
| `lines[].entryUnit` | `"ml"` or `"oz"`. Present exactly when `unit` is `"ml"` |
| `lines[].preparation` | Non-empty string, at most 30 characters, or absent |
| `lines[].optional` | `true`, or absent. Only JSON `true` means optional (008 O10) |
| `steps` | Array of 0–30 non-empty strings of at most 300 characters |

Unknown keys are a fault (so a newer body is never half-read by an older app). Any fault refuses
the whole body: a custom cocktail is the person's own data and is never shown partly.

## Canonical encoding

So the two platforms write identical bytes (fixture `encode` cases):
- Keys in the order of the table above, at every level; absent values omitted, never `null`;
  `optional` written only when `true`.
- No whitespace outside strings. UTF-8. Non-ASCII characters written as themselves, not `\u`
  escapes; `"` and `\` escaped, control characters as `\u00XX` lower-case.
- Integers without a fraction or exponent.

## Fixture

`specs/contracts/fixtures/user-recipes/body-cases.json`, with `bodyContractVersion: 1` and cases of
two kinds: `decode` (input text → expected lines and steps, or `fault`) and `encode` (value →
exact text). At least: every key present; every optional key absent; each fault in the table;
an unknown key; `bodyVersion` 2; non-ASCII names and steps (`Crème de cassis`, `Piña`); a quote and
a backslash in a step. `scripts/verify-body-coverage.py` (new) fails when a case lacks a test on
either platform, as `verify-unit-coverage.py` does.
