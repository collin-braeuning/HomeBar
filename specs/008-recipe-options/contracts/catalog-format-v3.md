# Contract: Catalog Format, Version 3

**Status**: Accepted (implemented in PR #58) | **Supersedes**: version 2, defined by
[002's catalog-format-v2.md](../../002-ingredient-pantry/contracts/catalog-format-v2.md) |
**Spec**: [../spec.md](../spec.md) | **Research**: [R1](../research.md#r1--what-the-shipped-catalogs-measures-actually-are),
[R2](../research.md#r2--which-lines-are-optional-after-this-feature)

> **To be superseded by version 4.** [009's catalog-format-v4.md](../../009-recipe-source/contracts/catalog-format-v4.md)
> adds an optional `source` object to a recipe. The line rules below carry over unchanged.

> **Amended by 010.** [010's measures-iba.md](../../010-iba-catalog/contracts/measures-iba.md)
> makes catalog format 5: it widens `amount` (half ml, quarter spoons), adds eight units and
> `amountMax`.

Every rule here MUST hold on **both** platforms. One that holds on one and not the other is a
release blocker, not a known issue (Principle III).

Everything in v2 that this document does not change still holds: the top-level shape, the
ingredient entries, identifier comparison, the three failure levels, the cascade, reporting
every failure, sorted `field` lists, duplicates, and the build-time reference gate. This
document states only what changes.

## What changed, and why

Two changes, both on a recipe line.

1. **`optional`.** v2 had no way to say a line could be left out; 004 inferred it (a garnish with
   no measure). v3 states it on the line, because the same ingredient can be optional in one
   drink and essential in another, and because an inferred rule changes meaning silently when
   someone edits a measure.
2. **Structured measures.** v2's `measure` was free text (`"60 ml"`, `"2 dashes"`, `"1"`). 008
   converts volumes between ml, oz and parts, which needs a number and a unit. Parsing text on
   two platforms is a parity hazard; v3 stores the parts separately. Every shipped measure maps
   one-to-one (research R1).

## A line

```jsonc
{ "ingredientId": "4fbae725-76a6-445e-bdc1-9a0db7955b12", "amount": 60, "unit": "ml" }
{ "ingredientId": "60344cbd-2857-4d4b-ae7c-4e3397b55dc1", "amount": 2, "unit": "dash" }
{ "ingredientId": "a253e190-e39a-49b1-a4e1-5663f1ccbea2", "amount": 1, "preparation": "cube" }
{ "ingredientId": "c7b8362a-a185-4520-ba01-aa5d6cee84f5", "preparation": "peel", "optional": true }
```

| Key | Required | Rule |
|---|---|---|
| `ingredientId` | yes | Unchanged from v2 |
| `amount` | no | A JSON number that is a whole number from 1 to 10000. Absent or `null` means no measure |
| `unit` | no | `"ml"` or `"dash"`. Only allowed with an `amount`. Absent or `null` with an amount means a count |
| `preparation` | no | Unchanged from v2 |
| `optional` | no | `true` means optional. Anything else means required: `false`, absent, `null`, or a malformed value such as `"yes"` or `1`. Never a fault |
| `measure` | **must not appear** | The v2 key. Present at all is a fault, so a half-converted catalog can't load quietly |

"A whole number" means the decoded number has no fractional part: `60` and `60.0` are both 60
(JSON does not distinguish them, and neither platform's parser reliably does). `60.5`, `0`, `-1`,
`"60"` and `true` are faults for `amount`, and `1` is not `true` for `optional`. Each platform's plain casts accept
some of these (Swift reads `true` as 1 and `1` as true; kotlinx reads `"60"` as 60), so the
decoders check the JSON type first and the fixture carries each one. 10000 is a sanity bound well above any real measure.

## Version handling

| `schemaVersion` | Required behaviour |
|---|---|
| `3` | Decode normally |
| `1` or `2` | **Refuse the document.** Error state, not a partial read |
| Anything else, absent, or not an integer | **Refuse the document.** Error state |

As v2 argued for v1: no device holds an older file with a newer binary, so an upgrade path would
be dead code that hides authoring mistakes.

## Rendering a line

A line renders as `[measure] [name] [preparation]`, space-joined, each omitted when absent (v2's
rule). `[measure]` is now produced from `amount` and `unit` by the unit contract,
[units.md](./units.md), in the person's display unit. In `ml`, every shipped line renders exactly
as its v2 `measure` string did (spec FR-004, SC-001):

| v3 | ml text |
|---|---|
| `amount 60, unit ml` | `60 ml` |
| `amount 2, unit dash` | `2 dashes` |
| `amount 1, unit dash` | `1 dash` |
| `amount 8` | `8` |
| neither | (no measure) |

An optional line additionally carries 004's `(Optional)` label, unchanged.

## Failure semantics additions

All are recipe-level faults: the recipe is skipped and recorded, the rest load (v2 *Failure
semantics*). They accumulate with every other fault in the recipe and sort with them.

| Failure | contributes to `field` | Asserted by |
|---|---|---|
| Line's `amount` present and not a whole number from 1 to 10000 | `ingredients[<n>].amount` | `line-fields-v3.json` |
| Line's `unit` present and not `ml` or `dash` | `ingredients[<n>].unit` | `line-fields-v3.json` |
| Line's `unit` present with no `amount` | `ingredients[<n>].unit` | `line-fields-v3.json` |
| Line has a `measure` key | `ingredients[<n>].measure` | `line-fields-v3.json` |

The v2 row "Line's `measure` present but empty or whitespace" is replaced by the last row above.
`multiple-failures.json`'s **Three Faults** and **Index Order** recipes assert line faults at
`ingredients[<n>].measure` today; in v3 they use a bad `amount` instead and expect
`ingredients[<n>].amount`. The index-ordering point they make is unchanged.

A malformed `optional` is not in this table: the recipe loads and the line is required.
`scripts/verify-references.py` still refuses one in the shipped catalog, so a typo is caught in CI.

`scripts/verify-rule-coverage.py` reads this table once its path list includes this file (task).

## Fixtures

Under `specs/contracts/fixtures/`, read by both platforms' test suites, each row covered by a
state-layer test on each platform (`scripts/verify-expectations.py`).

### Rewritten from v2

The 12 fixtures at `schemaVersion` 2 move to 3: `absent-metadata-key`, `accumulation-edges`,
`dangling-reference`, `empty-catalog`, `empty-ingredients`, `malformed-ingredient`,
`mixed-case-ids`, `multiple-failures` (see above), `one-malformed-entry`,
`unknown-schema-version` (sentinel stays a value no reader knows, and MUST NOT be 2),
`unreferenced-ingredient`, `valid-minimal`. Each asserts what it asserted before; only line
shapes change. `valid-minimal.json` gains one optional line and one dash line, so the happy path
covers every line shape.

### New

| Fixture | Asserts |
|---|---|
| `v2-document.json` | A well-formed version 2 document. MUST produce the error state, not a read of its recipes |
| `line-fields-v3.json` | Five recipes, the first valid with one line of each shape (ml, dash, count, unmeasured, optional). The second carries `"optional": "yes"` on one line and `"optional": 1` on another, and loads with both lines required. The others carry, in order: `"amount": 0`, `2.5`, `true` and `"60"` on four lines; `"unit": "oz"` on one line and a `unit` with no `amount` on another; a leftover `"measure": "60 ml"`. Expected `field` lists: `["ingredients[0].amount", "ingredients[1].amount", "ingredients[2].amount", "ingredients[3].amount"]`; `["ingredients[0].unit", "ingredients[1].unit"]`; `["ingredients[0].measure"]`. Two recipes load |

`v1-document.json` stays and is still refused.

## The shipped catalog

Both copies (`ios/HomeBar/Resources/catalog.json`, `android/app/src/main/assets/catalog.json`)
move to v3 in one commit, produced by a one-off conversion script that also checks SC-001: it
renders every line from the v2 file and from the v3 file in ml and fails if any string differs.
The 19 lines in research R2 carry `"optional": true`; no line carries `"optional": false`.
