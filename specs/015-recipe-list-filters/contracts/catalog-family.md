# Contract: Catalog Ingredient `family`

**Status**: Proposed | **Amends**: the catalog format on `main` when this part is built (v3 today;
v4 once #84 / PR #87 merges; see [research R3](../research.md#r3--the-format-change-and-the-constitution)) |
**Spec**: [../spec.md](../spec.md) FR-002, FR-003

Every rule here MUST hold on **both** platforms (Principle III). Everything in the format it amends
still holds. It adds one optional field to an ingredient entry and nothing else.

## Version

`schemaVersion` becomes **N + 1**, where N is the version on `main` when this part's first commit is
made (task T005 writes the number into this file, both catalog copies, both decoders and every
catalog fixture in one change). A reader decodes N + 1 and refuses every other version, N included,
before reading either array, as each earlier version did. `scenarios.json` has its own
`schemaVersion` and moves separately ([scenarios-v4.md](./scenarios-v4.md)).

If #50 (PR #55) is building its own format version at the same time, the two fields can share one
bump: whichever part is built second adds its field to the other's version instead of taking a new
one, provided neither has merged.

## An ingredient's family

```jsonc
{ "id": "4fbae725-76a6-445e-bdc1-9a0db7955b12", "name": "Bourbon", "category": "spirit", "family": "Whiskey" }
{ "id": "c7b8362a-a185-4520-ba01-aa5d6cee84f5", "name": "Orange", "category": "garnish" }
```

| Key | Required | Rule |
|---|---|---|
| `family` | no | A JSON string that is not empty or whitespace-only after trimming: the ingredient's kind of spirit, shown as written (trimmed). Absent, `null`, blank, or any other JSON type (`7`, `true`, `[]`, `{}`) means **no family**. Never a fault: the ingredient loads and nothing is recorded on the ingredient skip channel |

Allowed on any category. Only `spirit` ingredients' families are offered as choices (spec FR-003);
a family on a liqueur is carried and ignored, so a later feature can use it without a format change.

## How families are compared and shown

These are display rules, stated here because both decoders' tests and the shared filter fixture
depend on them:

- The **key** of an ingredient's family is `normalizeIngredientName(family ?? name)`
  (002 `contracts/filtering.md`). A spirit with no family is its own family, keyed by its name.
- Two families are the same exactly when their keys are equal (`Rum` and ` rum` are one family).
- A family is **shown** with the trimmed `family` (or `name`) of the first ingredient in the
  catalog's `ingredients` array that has its key.

## Shipped data

The shipped catalog gives every `spirit` ingredient a family, as research R2's table says. Both
copies stay byte-identical (`make verify-catalog`). `scripts/verify-references.py` fails the build
if a shipped `spirit` has no family (absent, `null`, blank or not a string), naming each by id and
name. Fixtures under `specs/contracts/fixtures/` are not held to that check, so they can carry the
cases below.

## Fixtures

| File | Change |
|---|---|
| Every catalog fixture | `schemaVersion` to N + 1. `unknown-schema-version.json`'s sentinel stays a value no reader knows; the newly refused N gets its own fixture, as v2 and v3 did (`v<N>-document.json`, **Error**) |
| `valid-minimal.json` | One spirit gains `"family": "Whiskey"` and one stays without, so a decoder test pins both |
| `family-fields.json` (new) | Five spirits whose `family` is `"Rum"`, `"  Rum  "`, `null`, `7` and `""`, and one liqueur with `"family": "Amaro"`. All six load; no ingredient or recipe is skipped; decoded families are `Rum`, `Rum`, none, none, none, `Amaro` |

`specs/contracts/expectations.md` gains a row for each new file with its expected outcome, and both
platforms' catalog decoder suites gain a test per row (`make verify-expectations`).
