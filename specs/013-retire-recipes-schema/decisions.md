# Decisions: Retire the Stale Recipe JSON Schema (013)

**Owner** means Collin decided it. **Agent** means an implementation-level call that can be
overturned. ★ marks agent calls that change what the repo promises or how the constitution is read;
those are the ones to check first. Specified overnight on 2026-12-25 with nobody to answer, so every ★
call is the recommended answer and is **pending his review**.

## For Collin to review

| # | Call (recommended, taken) | Why | If you pick otherwise |
|---|---|---|---|
| A1 ★ | **Delete** `specs/contracts/recipes.schema.json` (the issue's recommendation). | It describes format 1 and would reject the shipped catalog. Nothing reads it. The written contracts plus `verify-references.py` and both decoders' fixture tests already define and enforce the format; a third description drifted two versions without anyone noticing. A schema can't express the rules that matter most (references resolve, names unique after normalisation), so `verify-references.py` stays either way. (research R2) | **Update and enforce**: rewrite it for format 4 (and again for #55's measures); add `scripts/verify-catalog-schema.py` and a `verify-catalog-schema` target in `make test` and the `verify` job of `tests.yml`; choose a validator (a pinned `jsonschema` package on the CI runner and every machine, since Python's standard library has none, or a hand-written checker that repeats `verify-references.py`); every later format spec edits the schema too. Best built after #55 settles the format. The Android comment would stay. Roughly a day instead of an hour. |
| A2 ★ | **No `schemaVersion` bump** for the deletion, despite the constitution's *Contract changes* rule ("a change to anything under `specs/contracts/` MUST bump the contract's `schemaVersion`"). | No decoder, fixture, script or persisted shape reads the file, so nothing decoded changes. The catalog's version belongs to the written contracts; a bump to 5 would refuse every current catalog and fixture for nothing and clash with #87 and #55. 008 already read the rule this way (A30). (research R3) | A literal reading would bump the catalog to the next version with no wire change: both decoders, every catalog fixture, `expectations.md`, and a new `vN-document.json` refusal fixture. Not recommended. |
| A3 ★ | **No constitution change needed to delete**; propose a PATCH clarification for the next constitution PR (text below). | Principle III's "the domain schema" is, in substance, the written catalog format contracts, which already live in feature folders (002, 008, 009); the sentence was already loose before this change (the dataset doesn't live under `specs/contracts/` either). (research R4) | If you want the text literally true now: either amend it first (its own PR, as with 4.0.1), or keep a one-paragraph pointer file `specs/contracts/catalog-format.md` naming the current contract (A6's alternative), updated at each bump. |

### Proposed constitution wording (PATCH, 4.0.1 → 4.0.2; propose only, not made here)

Principle III, second bullet. Now:

> Shared meaning lives in versioned, platform-agnostic contracts under `specs/contracts/`: the domain
> schema, the bundled recipe dataset, and the match-engine fixtures.

Proposed:

> Shared meaning lives in versioned, platform-agnostic contracts: the catalog format (the written
> contract for each version, in the feature folder that introduced it), the bundled recipe dataset,
> and the shared fixtures under `specs/contracts/`.

Technology section, "parity is carried by the domain schema and the match fixtures" → "parity is
carried by the catalog format contracts and the shared fixtures".

*Contract changes*, optional clarification: "A change to what a contract under `specs/contracts/`, or
a written format contract, means MUST bump that contract's version …". Removing a file no platform
decodes is not such a change.

## Second analysis, on top of the stack (speckit-analyze, 2026-12-25)

Run again before building. Collin asked for #86 to be built; the recommended option was taken for each.

| # | Severity | Finding | What was done |
|---|---|---|---|
| E1 | High | The new Android comment was to point to `catalog-format-v<N>.md` for the supported version. That is now 5, whose contract is 010's `measures-iba.md`, so the pointer would have led nowhere. | The comment names that file and the two it builds on, as iOS's does (A4). |
| E2 ★ | Critical by the constitution's wording | Deleting the file breaks the literal *Contract changes* rule: any change under `specs/contracts/` MUST bump `schemaVersion`. | Built without a bump (A2), because nothing decodes the file. The wording fix is still only proposed (A3). |
| E3 | Low | The build order and check baseline were written for `main` and format 4. | Updated for the stack. |
| E4 | Low | 012's decisions now mention the file, so SC-001's search would have failed. | Added to SC-001 and the quickstart. |

All 7 requirements have a task.

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A4 | Android's `Recipe` comment names 010's `measures-iba.md` and the two contracts it builds on. Changed by the second analysis (E1); it was a file name pattern. | No file matches the pattern for format 5. iOS's `CatalogDecoder` comment names the same three. | T002 |
| A5 | Completed tasks (001 T001, T005) and 008 research R8 stay as written; 001 plan's file tree and 008 A30 get a "retired by 013" note. | Finished records describe what was true then; the plan tree and the open decision are what a reader follows today. | T004, T005 |
| A6 | No replacement pointer file under `specs/contracts/`. | It would be one more thing to update at every bump; the comment names the contract. Fallback if Collin wants A3's text literally true. | spec Clarifications run 2 |
| A7 | `specs/contracts/fixtures/v1-document.json` stays. | It tests that a version 1 catalog is refused, unrelated to the schema file. | spec FR-004 |
| A8 | README's parity line says "the catalog format contracts and the shared fixtures". | "Domain schema" reads as the deleted file. Matches the proposed constitution wording. | T003 |
| A9 | Build on this branch, stacked on #94. | Its stack holds #84, which the issue asks to come first, and format 5. No open branch touches these lines (research R5), so later order doesn't matter. | tasks Dependencies |
| A10 | One PR, no parts. | About six lines across five files; all docs or comments. | tasks |
| A11 | No new build check (such as one that fails if `recipes.schema.json` reappears). | Nothing would re-add it by accident; a check for a deleted file is noise. | spec FR-005 |

## Related items

- **#84 / PR #87 (format 4)**: build after it merges (issue's ask). It edits `verify-references.py`
  and fixtures, which this doesn't touch. If #87 adds a new pointer to the schema (it doesn't today),
  T000 catches it.
- **#85 / PR #88 (source line)** and **#83 / PR #53 (spec 009)**: no shared lines. No action.
- **#50 / PR #55 (IBA catalog, 010)**: may move the format again (or join 4). It did: format 5 (E1). If Collin picks "update and enforce" (A1), wait for #55 so the schema is
  written once.
- **#61 / spec 012 (CI path filters)**: under its filters a change to `android/` and `specs/contracts/`
  may start the Android tests and the verify job; that's expected and cheap. No conflict.
- **Constitution**: the PATCH wording in A3 could ride with any later constitution PR (for example
  #48's amendment or #64/#63's milestone questions); it is not a blocker.
