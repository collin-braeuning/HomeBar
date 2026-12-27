# Feature Specification: Retire the Stale Recipe JSON Schema

> **Record of feature 013.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `013-retire-recipes-schema` (stacked on #94; spec and implementation on the same branch)

**Created**: 2026-12-25

**Status**: Implemented

**Input**: GitHub issue #86: "`specs/contracts/recipes.schema.json` requires `schemaVersion` 1 and the
old text `measure` on each ingredient line. The catalog on `main` is at format 3, and #49 moves it to
4, so the schema rejects the catalog we ship. 008 noticed this and left it alone (decision A30). No
build check uses the file, but the comment on Android's `Recipe` class points to it as the wire
format. To decide: bring it up to the current format and check the catalog against it in the build,
or delete it and point to the written format contracts. Recommendation: delete it."

## Clarifications

### Session 2026-12-25

Run overnight with nobody to answer. Every answer is the recommended one. ★ marks a call Collin should
review (what the repo promises, or how the constitution is read); the rest are implementation calls
with their reason in [decisions.md](./decisions.md).

**Run 1**

- Q: Delete the schema, or bring it up to the current format and check the catalog against it in the
  build? → A: ★ Delete it (issue recommendation, A1). The written format contracts plus
  `scripts/verify-references.py` already define and enforce the format; a third description has to be
  kept in step by hand and has already drifted two versions. FR-001.
- Q: Does deleting a file under `specs/contracts/` have to bump the catalog's `schemaVersion` (the
  constitution's *Contract changes* rule)? → A: ★ No (A2). No decoder, fixture, script or build step
  reads the file, so no decoded shape changes; a bump would force both decoders and every fixture to
  move for nothing and would collide with #87 and #55. FR-004.
- Q: Does Principle III ("the domain schema" under `specs/contracts/`) need amending before the file
  can go? → A: ★ No, it is not a blocker (A3). The written catalog format contracts are the domain
  schema in substance, and they already live in feature folders (002, 008, 009). A PATCH wording
  clarification is proposed in decisions.md for the next constitution PR, not made here. FR-007.
- Q: Where does the Android `Recipe` comment point instead? → A: To the written catalog format
  contract for the version the decoder supports, by name, as iOS's `CatalogDecoder` comment does (A4,
  changed by the second analysis). FR-002.
- Q: What happens to mentions in finished work (001 tasks T001 and T005, 001 plan's file tree, 008
  research R8 and decision A30)? → A: Completed tasks and research stay as written (they record what
  was true then). 001 plan's file tree and 008's A30 get a short "retired by 013" note (A5). FR-006.

**Run 2**

- Q: Put a pointer file (for example `specs/contracts/catalog-format.md`) where the schema was, so
  something about the format still lives under `specs/contracts/`? → A: No (A6). It would be one more
  thing to update at every bump; the comment names the contract instead.
  Listed as the fallback if Collin prefers the constitution text to stay literally true (A3).
- Q: Is the `v1-document.json` fixture affected? → A: No (A7). It tests that a version 1 catalog is
  refused, which has nothing to do with the schema file. FR-004.
- Q: Does the README paragraph on parity change? → A: Yes, it names "the catalog format contracts and
  the shared fixtures" instead of "the domain schema" (A8). FR-003.
- Q: When is it built? → A: On this same branch, stacked on #94, whose stack already holds #84 and
  format 5 (A9). Nothing on #87, #88 or #55 touches the lines this changes, so later order does not matter.
- Q: One PR or parts? → A: One PR (A10). About six lines across five files, all documentation or
  comments.

No material ambiguity left after run 2.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - One description of the catalog format (Priority: P1)

A contributor, or an agent, wants to know what the bundled catalog looks like on the wire. They find
the written catalog format contract for the current version and nothing that contradicts it.

**Why this priority**: It is the whole item. Today the file called the wire format describes format 1
and would reject the shipped catalog, which misleads anyone who trusts it.

**Independent Test**: Search the repository for `recipes.schema.json` and follow the Android `Recipe`
comment; every current pointer leads to a written format contract that matches the shipped catalog.

**Acceptance Scenarios**:

1. **Given** the change is built, **When** a contributor searches for `recipes.schema.json`, **Then**
   the file does not exist and only historical records and this feature's folder mention it.
2. **Given** the change is built, **When** a contributor reads the comment on Android's `Recipe` class,
   **Then** it sends them to the written catalog format contract for the supported version.
3. **Given** the change is built, **When** every `make verify-*` check and both platforms' tests run,
   **Then** they give the same results as before.

### Edge Cases

- **The format is bumped again**: the feature that does it updates the comment on both platforms, as
  010 did on iOS.
- **Collin picks "update and enforce" instead**: this spec is replaced by the alternative in
  decisions.md A1 (a v4 schema, a build check, a Python dependency, and a fourth place to edit at every
  format change).

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: `specs/contracts/recipes.schema.json` MUST be deleted.
- **FR-002**: No code comment, README or current plan MUST describe `recipes.schema.json` as the
  catalog's wire format. Android's `Recipe` comment MUST point to the written catalog format contract
  for the version the decoder supports.
- **FR-003**: The README's parity paragraph MUST name the catalog format contracts and shared fixtures
  instead of "the domain schema".
- **FR-004**: The catalog's `schemaVersion`, both decoders, both catalog copies and every fixture MUST
  be unchanged.
- **FR-005**: Every existing verify check and test MUST pass unchanged. No new check is added.
- **FR-006**: Completed tasks and research in 001 and 008 MUST stay as written; 001's plan file tree
  and 008's decision A30 MUST each carry a short note that 013 retired the file.
- **FR-007**: The constitution MUST NOT be edited by this feature. Any wording change is proposed in
  decisions.md only.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: `git grep -n recipes.schema` finds no hit outside `specs/001-recipe-catalog-browsing/`
  (plan note, completed tasks), `specs/008-recipe-options/` (research R8, decisions),
  `specs/012-ci-path-filters/decisions.md` (related items) and `specs/013-retire-recipes-schema/`.
- **SC-002**: `make test` gives the same pass/fail result before and after on each machine.
- **SC-003**: The diff touches no file under `ios/HomeBar/Resources/`, `android/app/src/main/assets/`
  or `specs/contracts/fixtures/`.

## Assumptions

- Built on the stack that holds formats 4 and 5 (#84, #50); the delete does not depend on them.
- The written catalog format contracts (002 v2, 008 v3, 009 v4, 010 v5, and any later one) remain the
  authority, enforced by `scripts/verify-references.py` and both decoders' fixture tests.

## Out of Scope

- Writing a JSON Schema for format 4 or adding a schema check to the build (that is the alternative to
  ★ A1).
- Moving the written format contracts into `specs/contracts/`.
- Editing the constitution.
