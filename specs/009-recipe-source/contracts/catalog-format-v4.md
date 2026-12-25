# Contract: Catalog Format, Version 4

**Status**: Proposed | **Supersedes**: version 3, defined by [008's catalog-format-v3.md](../../008-recipe-options/contracts/catalog-format-v3.md) |
**Spec**: [../spec.md](../spec.md) | **Research**: [R2](../research.md#r2--inline-object-or-a-top-level-list-of-sources),
[R4](../research.md#r4--format-version-and-the-constitution)

> **To be superseded by version 5.** [010's measures-iba.md](../../010-iba-catalog/contracts/measures-iba.md)
> widens a line's `amount` and `unit`. The source rules below carry over unchanged.

Every rule here MUST hold on **both** platforms (Principle III). Everything in v3 that this
document does not change still holds. It adds one field to a recipe and nothing else.

**Version.** `schemaVersion` is 4. A reader decodes 4 and refuses every other version, 1, 2 and 3
included, before reading either array (decision A1). `scenarios.json` has a `schemaVersion` of its
own, also 3 today; it is a different format and does not change.

## A recipe's source

```jsonc
{
  "id": "6aa052e5-d35d-5d5e-8e77-8abaa15963e9",
  "name": "Old Fashioned",
  "source": { "name": "HomeBar" },
  // ... v3 fields unchanged
}
```

```jsonc
"source": {
  "name": "IBA Official Cocktails",
  "edition": "2023",
  "collection": "The Unforgettables",
  "url": "https://iba-world.com/cocktails/all-cocktails/"
}
```

| Key | Required | Rule |
|---|---|---|
| `source` | no | Absent or `null` means the recipe has no source. Otherwise a JSON object |
| `source.name` | yes, inside `source` | A string that is not empty or whitespace-only. Shown as written |
| `source.edition` | no | Absent or `null` means none. Otherwise a non-blank string. Free text, e.g. a year |
| `source.collection` | no | Absent or `null` means none. Otherwise a non-blank string. A named group within the source |
| `source.url` | no | Absent or `null` means none. Otherwise a string that is a *web address*, below |

**A web address** is a string that this pattern matches as a whole, case-sensitively:

```text
https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)+([/?#]([A-Za-z0-9._~:/?#@!$&'()*+,;=-]|%[0-9A-Fa-f]{2})*)?
```

A pattern rather than each platform's URL parser, because the parsers disagree about what they
accept. It allows `https` only, needs a dotted host, and allows no port, user name, space or
unescaped non-ASCII character. Each platform's decoder test asserts these cases:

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

Other keys inside `source` are ignored by the decoder, as unknown keys are everywhere else in the
format, and fail the build gate (below). "Blank" is v2's definition: empty or whitespace-only.

## Failure semantics additions

All are recipe-level faults: the recipe is skipped and recorded on the recipe channel, the rest
load. They accumulate and sort with the recipe's other faults (v2 *Reporting every failure*).

| Failure | contributes to `field` | Asserted by |
|---|---|---|
| Recipe `source` present, not `null`, and not an object | `source` | `source-fields.json` |
| `source.name` absent, not a string, or blank | `source.name` | `source-fields.json` |
| `source.edition` present, not `null`, and not a non-blank string | `source.edition` | `source-fields.json` |
| `source.collection` present, not `null`, and not a non-blank string | `source.collection` | `source-fields.json` |
| `source.url` present, not `null`, and not a web address | `source.url` | `source-fields.json` |

A `source` that is not an object reports `source` and nothing nested, by v2's *How far down to
look*: there is nothing inside to examine, but the recipe's sibling fields are still checked.

`scripts/verify-rule-coverage.py` reads this table once its path list includes this file (task).

## Build-time gate additions (`scripts/verify-references.py`)

In either catalog copy, the gate MUST fail, naming the recipes involved, when:

- a recipe's `source` is present and not `null`, but is not an object or has a missing or blank
  `source.name` (the runtime rule, caught before shipping);
- two recipes have source names that are equal after trimming, lower-casing and collapsing each run
  of whitespace to one space, but not equal as written (`HomeBar` and `Homebar`);
- two recipes have the same source name and different `edition` values, counting absent as a
  value (one says `2023`, another says nothing);
- a `source.url` is present, not `null`, and not a web address;
- a `source` object has a key other than `name`, `edition`, `collection` and `url`.

One source may have different addresses on different recipes, so each can link to its own page.

Collections are not checked against a list: nothing shipped uses one, and a misspelt collection is a display mistake, not a wrong answer.

## Rendering

Display and spoken text are in [copy.md](./copy.md). They are built from `name`, `edition` and
`collection`; `url` never changes the words, only whether the line is a link.
A recipe with no source shows no line at all.

## Fixtures

Under `specs/contracts/fixtures/`, each row covered by a state-layer test on each platform
(`scripts/verify-expectations.py`).

### Changed

Every fixture at version 3 moves to version 4, and every recipe in it gains `"source": { "name": "HomeBar" }`
(or another valid source), so each still asserts exactly what it asserted. `valid-minimal.json`
gives its two recipes different shapes: one `{ "name": "HomeBar" }`, one with all three fields,
so the happy path decodes both.

### New

| Fixture | Asserts |
|---|---|
| `source-fields.json` | Eight recipes. The first loads, with name, edition, collection and url. The second loads, with name and `"edition": null`. The third has no `source` key and loads with no source. The others carry, in order: `"source": "IBA"`; `"source": { "name": "  " }`; `"source": { "name": "IBA", "edition": "", "collection": 3 }`; `"source": { "name": "IBA", "colection": "X" }` with a blank recipe `name`; `"source": { "name": "IBA", "url": "http://iba-world.com" }`. Expected `field` lists: `["source"]`; `["source.name"]`; `["source.collection", "source.edition"]`; `["name"]` (the unknown key is ignored, the sibling fault is still reported); `["source.url"]`. Three recipes load |
| `v3-document.json` | A well-formed version 3 document, with no `source`. Refused: the error state, not a read of its recipes |

## The shipped catalog

Both copies move to `"schemaVersion": 4` and carry `"source": { "name": "HomeBar" }` on every recipe
(decision A6). A small script makes both changes, in the same pull request as the decoder change,
and the two copies stay byte-identical (`make verify-catalog`).
