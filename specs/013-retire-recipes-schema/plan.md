# Implementation Plan: Retire the Stale Recipe JSON Schema

**Branch**: `013-retire-recipes-schema` (from `main`) | **Date**: 2026-12-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/013-retire-recipes-schema/spec.md`

## Summary

Delete `specs/contracts/recipes.schema.json`, which still describes catalog format 1 and is read by
nothing. Repoint the one code comment that calls it the wire format, reword the README's parity line,
and leave short notes in 001's plan and 008's decision A30. No decoder, catalog, fixture or check
changes. Built on this branch after #87 merges.

## Technical Context

**Language/Version**: Kotlin (one KDoc line); Markdown

**Primary Dependencies**: None. No new dependency

**Storage**: Unchanged

**Testing**: The existing `make verify-*` checks and both platforms' tests, unchanged; `make lint-android` for the KDoc line

**Target Platform**: Repository documentation; no app behaviour changes

**Project Type**: Two native mobile apps with shared specs

**Performance Goals**: N/A

**Constraints**: Catalog `schemaVersion`, catalog copies and fixtures must not change (FR-004)

**Scale/Scope**: One file deleted, four files with one- or two-line edits

## Constitution Check

| Clause | Result |
|---|---|
| I. Spec-driven | Pass. This spec precedes the change; 001 and 008 get notes so they stay accurate (merge gate 4). |
| II. Unidirectional state | N/A. No state changes. |
| III. Contract parity, "the domain schema" under `specs/contracts/` | Pass with a note. The domain schema is the written catalog format contracts, which both decoders already follow and which already live in feature folders. A PATCH wording clarification is proposed in [decisions.md](./decisions.md) A3, not made here. |
| III. Both platforms decode the same contract files | Pass. Neither platform decodes the schema file; both decode the catalog and fixtures, which are unchanged. |
| IV. Offline-first | N/A. |
| V. State-layer tests | Pass. No transition changes, so no new test; existing suites must give the same result. |
| VI. Reference slice | N/A. |
| VII. Narrow and finished | Pass. Both platforms are unaffected; one small PR. |
| *Contract changes* (bump `schemaVersion`) | Deviation from the literal text, justified: deleting a file no decoder reads changes no decoded shape, so no version bumps (★ A2, research R3). A clarification of the rule is proposed with A3. |
| Merge gate 6 (screenshots) | N/A. No screen changes. |

Checked again after design: no change.

## Project Structure

### Documentation (this feature)

```text
specs/013-retire-recipes-schema/
├── spec.md
├── decisions.md
├── plan.md
├── research.md
├── quickstart.md
├── checklists/requirements.md
└── tasks.md
```

No `data-model.md` or `contracts/`: nothing about the data or any contract changes.

### Files changed when built

```text
specs/contracts/recipes.schema.json                         # deleted
android/app/src/main/kotlin/com/homebar/catalog/Recipe.kt  # KDoc line 5 repointed
README.md                                                   # parity paragraph, line ~116
specs/001-recipe-catalog-browsing/plan.md                   # file tree note, line ~79
specs/008-recipe-options/decisions.md                       # A30 row and the closing note, "retired by 013"
specs/013-retire-recipes-schema/spec.md                     # status
```

**Structure Decision**: Delete rather than replace (★ A1, research R2). The Android comment names the
format contract by pattern, `specs/*/contracts/catalog-format-v<N>.md` for `SUPPORTED_SCHEMA_VERSION`,
so it survives later bumps (A4).

## If Collin picks "update and enforce" instead

Replace T001–T003 with: rewrite the schema for format 4 (and again for #55's measures if they land as a
new version); add `scripts/verify-catalog-schema.py` plus a `verify-catalog-schema` target in the
`Makefile`, wired into `make test` and the `verify` job in `.github/workflows/tests.yml`; pick a
validator (a pinned `jsonschema` installed on the CI runner and each machine, or a hand-written checker);
add a line to the *Contract changes* checklist of every future format spec to edit the schema too.
Best built after #55 settles the format, so the schema is written once. The Android comment stays as it
is. See decisions.md A1.
