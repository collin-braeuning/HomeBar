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

## Required test coverage

Each platform's state-layer suite MUST cover every row of the table above, plus:

- **Count assertion on the shipped catalog** — decodes its own `recipes.json` and asserts the
  expected recipe count. This is what converts FR-019's partial loading from a silent data-loss
  risk into a build failure, and it is the reason partial loading is safe (research R2, R5).
- **Selection** — selecting a recipe, selecting a different one, and clearing selection.
- **Invariant** — a skipped recipe can never become the selection, because it is not in the
  loaded set.
