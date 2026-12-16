# Decode Expectations

Every fixture in `fixtures/` MUST produce the outcome below on **both** platforms. A fixture
that passes on one platform and fails on the other is a release blocker, not a known issue
(Constitution Principle III).

These are the catalog analogue of the shared match fixtures the constitution requires. They
exist so that "both platforms decode identically" is a test result rather than a claim.

| Fixture | Recipes loaded | Skips | Resulting state |
|---|---|---|---|
| `valid-minimal.json` | 2 | none | Loaded |
| `empty-catalog.json` | 0 | none | **Empty** — not an error |
| `one-malformed-entry.json` | 2 | 1 | Loaded (FR-019) |
| `unknown-schema-version.json` | — | — | **Error** (FR-017) |
| `not-json.json` | — | — | **Error** (FR-007) |

## Per-fixture detail

### `valid-minimal.json`

Exercises the two shapes that trip naive decoders:

- **A null measure.** `Lime wheel` has `"measure": null`. It MUST render as a bare ingredient
  name — never an empty row, a dash, or the string "null".
- **An empty `steps` array.** The Negroni is built in the glass. An empty step list is valid
  and MUST NOT be confused with a malformed recipe.

### `empty-catalog.json`

The distinction this protects: a valid document containing no drinks is the **empty state**.
Collapsing it into the error state is a defect, and vice versa (FR-006, FR-007).

### `one-malformed-entry.json`

Entry at index 1 has `"ingredients": []`, violating `minItems: 1`.

Required outcome: Daiquiri and Negroni both load. The person sees no error. Exactly one
`SkipRecord` is produced, and a test can assert on it:

| Field | Expected |
|---|---|
| `index` | `1` |
| `recipeId` | `"2c9e6679-7425-40de-944b-e07fc1f90ae7"` |
| `field` | `"ingredients"` |
| `reason` | non-empty; wording is not asserted |

`index` is asserted rather than `recipeId` alone, because an entry too corrupt to yield an id
must still be reportable by position.

### `unknown-schema-version.json`

`schemaVersion: 99`. The reader MUST refuse the document outright rather than decode the
`recipes` array it can technically parse. Skipping version checking is how a future format
change becomes silent data corruption instead of a clean failure.

### `not-json.json`

Truncated mid-document. Produces the error state, never the empty state.

## Skip reporting

The fixtures above pin one `field` value. That was not enough: two independent
implementations of this contract agreed on every fixture and still disagreed on what a
`SkipRecord` says, because the rules below were unwritten. They are part of the contract.

### `field` names a path, not a field

`field` identifies the smallest thing that failed, using array indices where the failure is
inside a collection:

| Failure | `field` |
|---|---|
| Entry is not an object | `recipe` |
| `id` unreadable, or duplicating an earlier entry | `id` |
| `ingredients` missing, not an array, or empty | `ingredients` |
| Ingredient at index *n* is not an object | `ingredients[n]` |
| Ingredient *n*'s `name` invalid | `ingredients[n].name` |
| Ingredient *n*'s `measure` missing, empty, or not a string | `ingredients[n].measure` |
| `steps` missing or not an array | `steps` |
| Step at index *n* empty or not a string | `steps[n]` |
| `name`, `descriptor`, `updatedAt`, `deletedAt`, `ownerId` | the key's own name |

A bare `ingredients` for a fault inside one entry is wrong: it sends a reader looking through
every line instead of at the one that failed.

Note that `measure` is **required as a key** on every ingredient. `null` is how a garnish
says "no measure"; an absent key is malformed, because it cannot be told apart from a field
an authoring tool dropped.

`reason` stays free text. Its wording is never asserted, so the specific cause belongs there
rather than encoded into `field`.

### Validation order is fixed

Decoding stops at an entry's first failure, so when an entry breaks several rules the order
of the checks decides which one is reported. Implementations MUST check in this order:

1. The entry is an object
2. `id` is well-formed
3. `name`
4. `descriptor`
5. `ingredients` — the array, then each entry in index order
6. `steps` — the array, then each step in index order
7. `updatedAt`
8. `deletedAt`
9. `ownerId`

**Uniqueness of `id` is checked last**, after the entry has otherwise decoded, and reports
`field = "id"`. An entry that fails any rule above is skipped before it can collide, so a
malformed entry never consumes an id and never masks a genuine duplicate later in the array.

`recipeId` on the `SkipRecord` is populated whenever `id` was readable, even when the entry
was skipped for an unrelated field.

## Required test coverage

Each platform's state-layer suite MUST cover every row of the table above, plus:

- **Count assertion on the shipped catalog** — decodes its own `recipes.json` and asserts the
  expected recipe count. This is what converts FR-019's partial loading from a silent data-loss
  risk into a build failure, and it is the reason partial loading is safe (research R2, R5).
- **Selection** — selecting a recipe, selecting a different one, and clearing selection.
- **Invariant** — a skipped recipe can never become the selection, because it is not in the
  loaded set.
