# Research: Retire the Stale Recipe JSON Schema (013)

## R1 — Every reference, on `main` and on the open branches

Searched `main` (c468c2b) and `origin/84-catalog-format-v4` (#87), `origin/85-source-line` (#88),
`origin/009-recipe-source` (#53) and `origin/010-iba-catalog` (#55) for `recipes.schema`,
`schema.json`, `JSON Schema` and "domain schema". The hits are identical on all five refs; none of the
open branches adds, edits or removes a reference.

| File | Line | What it says | Action |
|---|---|---|---|
| `specs/contracts/recipes.schema.json` | whole file | JSON Schema 2020-12, `schemaVersion` const 1, text `measure` per line | Delete (T001) |
| `android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt` | 5 | "wire format is `recipes.schema.json`" | Repoint (T002) |
| `README.md` | 116 | "the domain schema and the shared match fixtures must produce identical results" | Reword (T003) |
| `specs/001-recipe-catalog-browsing/plan.md` | 79 | file tree: `recipes.schema.json # JSON Schema 2020-12, schemaVersion 1` | Note (T004) |
| `specs/001-recipe-catalog-browsing/tasks.md` | 26, 30 | completed T001 and T005 validated against the schema | Leave (history) |
| `specs/008-recipe-options/research.md` | 243 | R8 notes the schema is stale | Leave (history) |
| `specs/008-recipe-options/decisions.md` | 75, 118 | A30 leaves it alone | Note on A30 (T005) |
| `.specify/memory/constitution.md` | 234, 374 | "the domain schema" (Principle III, Technology) | Propose only (decisions A3) |

Nothing else reads the file: no `Makefile` target, no script under `scripts/`, no workflow in
`.github/workflows/`, no test on either platform. iOS's `Recipe.swift` already points only to 001's
`data-model.md`.

## R2 — Delete versus update and enforce

Supports ★ A1.

The format is described today by the written contracts (`specs/002-ingredient-pantry/contracts/catalog-format-v2.md`,
`specs/008-recipe-options/contracts/catalog-format-v3.md`, and on #87
`specs/009-recipe-source/contracts/catalog-format-v4.md`) and enforced by `scripts/verify-references.py`
(run by `make verify-references` and the `verify` job in `tests.yml`) and by each decoder's fixture
tests listed in `specs/contracts/expectations.md`.

**Update and enforce** would need: a rewritten schema for format 4 (top-level `ingredients`, lines with
`ingredientId`, `amount`, `unit`, `optional`, `preparation`, and `source`); a validator (Python's
standard library has none, so either a new `jsonschema` dependency on the CI runner and every machine,
or a hand-written checker that repeats `verify-references.py`); a `Makefile` target added to `make test`
and a step in `tests.yml`; and an edit to the schema in every later format change, starting with #55's
IBA measures. The schema can express shape but not the rules that matter most (references resolve,
unique names after normalisation), so `verify-references.py` stays either way.

**Delete** costs nothing to keep in step and loses nothing that is checked today. The one thing lost is
a machine-readable description, which nobody consumes.

## R3 — The *Contract changes* rule

Supports ★ A2.

"A change to anything under `specs/contracts/` MUST bump the contract's `schemaVersion`, update both
platforms' decoders and fixtures in the same milestone, and include a migration for any persisted shape
it affects." Read literally, deleting the file is "a change to anything under `specs/contracts/`". But
the only `schemaVersion` the file has is its own constant 1, which describes a format nobody ships, and
the catalog's `schemaVersion` is defined by the written contracts, not by this file. No decoder,
fixture or persisted shape changes. Bumping the catalog to 5 would refuse every current catalog and
fixture for no wire change, and would clash with #87 (moving to 4) and #55 (which may bump again).
008 set the precedent that the rule follows the decoded format: it wrote format 3 as prose in its own
folder and did not touch this file (008 A30).

## R4 — Constitution wording

Supports ★ A3.

Principle III: "Shared meaning lives in versioned, platform-agnostic contracts under `specs/contracts/`:
the domain schema, the bundled recipe dataset, and the match-engine fixtures." That sentence was
already loose before this feature: the format contracts have lived in feature folders since 002, and
the dataset lives in `ios/HomeBar/Resources/` and `android/app/src/main/assets/`. Deleting the JSON
file does not make it less true in substance, since "the domain schema" still exists as the written
contracts. A PATCH clarification is proposed in decisions.md; it is not a precondition.

## R5 — Sequencing and conflicts

Supports A9.

None of #87, #88, #53 or #55 edits `Recipe.kt` line 5, `README.md` line 116, `specs/001-recipe-catalog-browsing/plan.md`
line 79, `specs/008-recipe-options/decisions.md` row A30, or the schema file. #87 changes
`scripts/verify-references.py`, which this feature does not touch. So the delete merges cleanly in any
order; building it after #87 just follows the issue and lets the Android comment be checked against a
format-4 `CatalogRepository`.
