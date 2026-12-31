# Feature Specification: One Drawings File for Both Apps

**Feature Branch**: `247-shared-drawings`

**Created**: 2026-12-30

**Status**: Draft

**Input**: Issue #247: keep the drink drawings in one file that both apps read, before #236 adds ice and garnishes.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| drawings (`DRW`, new) | none | none | DRW-001 to DRW-010 |
| [catalog-format](../areas/catalog-format.md) | CAT-061, CAT-064, CAT-066 to CAT-068 | CAT-062 (what each value is drawn as is in the new area, not in 021) | none |
| [app-shell](../areas/app-shell.md) | SHL-039, SHL-040 | SHL-016 (what the shared load reports), SHL-037, SHL-038 (one more diagnostic channel) | none |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | the list of `make verify-*` checks | the rule that lists the checks | none |

No app string changes, nothing assistive technology reads changes, and nothing should look different.

## Clarifications

### Session 2026-12-30

These answer #247's "To decide". Collin reviews them with this spec.

- Q: Does it need a change to the constitution? → A: No. Principle III prohibits shared code and names shared
  contracts and fixtures as the way to keep parity. This is data, as the catalog is.
- Q: What does an app show if the file can't be read? → A: Everything except the drawings. Their space stays, so
  nothing moves, and the failure is recorded once.
- Q: How are the salt and sugar rims and the celery, which depend on the glass's size, kept? → A: The script that
  makes the apps' copies works them out for each glass. So neither app has a rule for them.
- Q: Do the category icons and message drawings move too? → A: No. The message drawings use the glasses, so they
  read those from the file, but their own shapes stay in each app.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - A drawing is changed once (Priority: P1)

Collin corrects a shape, a position or a color in one file, and both apps draw it.

**Why this priority**: it is the reason for the feature, and #236 adds ice, fruits and positions right after it.

**Independent Test**: move the cherry on the rocks glass in the source, make the copies, and see it move in both
apps with no code changed.

**Acceptance Scenarios**:

1. **Given** a changed number in the source, **When** the copies are made, **Then** both apps draw the change.
2. **Given** a copy that was edited by hand, or a source changed without making the copies, **When** the checks run,
   **Then** they fail and say which file differs.
3. **Given** a glass or garnish the catalog allows that has no drawing, **When** the checks run, **Then** they fail
   and name it.

### User Story 2 - Every drink looks the same as before (Priority: P1)

A person who updates the app sees no difference.

**Why this priority**: moving the shapes must not change them.

**Independent Test**: compare every glass with every garnish, before and after, on both platforms in light and dark.

**Acceptance Scenarios**:

1. **Given** the 11 glasses with no garnish and with each of the 13, **When** they are drawn before and after,
   **Then** they match.
2. **Given** the message drawings that use a glass, **When** they are drawn before and after, **Then** they match.

### User Story 3 - Recipes show even if the drawings can't be read (Priority: P2)

**Why this priority**: it can only happen if the app is built wrong, but a picture must never hide a recipe.

**Independent Test**: start each app with a broken drawings file.

**Acceptance Scenarios**:

1. **Given** a drawings file that can't be read, **When** the recipe list and a recipe open, **Then** all their
   words, colors and controls are there, with an empty space where the drawing goes.
2. **Given** the same, **When** the app starts, **Then** the failure is recorded once, with its cause.

### Edge Cases

- A file with one bad shape is treated as unreadable. The checks refuse it before it ships, so there is no need to
  draw part of it.
- A leaf tip may still pass the top of the drawing by 5 units (021, A26).

## Requirements *(mandatory)*

### Functional Requirements

**The file**

- **FR-001**: The shapes, the colors that don't come from the drink, and where each garnish sits on each glass MUST be
  in one source file, edited by hand.
- **FR-002**: A script MUST make the file each app ships from that source. The two copies MUST be byte-identical, and
  making them twice MUST give the same bytes.
- **FR-003**: Shapes whose size depends on the glass (the slice, the peel, the salt and sugar rims and the celery)
  MUST be worked out by the script. Neither app may have a rule for one.
- **FR-004**: Each shape MUST be painted with a role (the glass, the drink, its ice or its stem) or a named color. A
  named color has one value, or one for light and one for dark, and is in the file once.
- **FR-005**: The file MUST carry a version. An app MUST refuse a version it doesn't know.

**The apps**

- **FR-006**: Both apps MUST draw every glass and garnish from the file, natively. No glass's or garnish's shape,
  position or fixed color stays in either app's code.
- **FR-007**: Every glass with every garnish, and every message drawing, MUST look as it does today.
- **FR-008**: If the file can't be read, each app MUST show everything else, keep the drawing's space empty, and
  record the failure once on a diagnostic channel of its own. The person sees no message.
- **FR-009**: The file MUST be read once, and the recipe list MUST scroll as it does now.

**The checks**

- **FR-010**: A `make verify-drawings` check, run by `make test` and by CI, MUST fail when: a copy differs from what
  the source gives; a glass or garnish in the catalog format has no drawing, or the file has one the format doesn't;
  a glass has no place for a garnish; or a shape names a color or a role that doesn't exist.

### Key Entities

- **Glass**: its shapes, its rim, a place for each garnish, and which garnishes are drawn behind it.
- **Garnish**: one or more shapes, each with the place it takes and the colors it is painted with.
- **Named color**: such as `lemon` or `cherry-stem`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A changed shape, position or color takes an edit to one file and no app code.
- **SC-002**: No screenshot changes.
- **SC-003**: All 154 pairs of glass and garnish, no garnish included, look the same before and after on each
  platform, in light and dark.
- **SC-004**: With a broken drawings file, all 105 recipes can still be read, marked as favorites and measured.

## Delivery

| Slice | Covers |
|---|---|
| 1. The file, its check and the glasses | FR-001, FR-002, FR-004 to FR-010, for glasses |
| 2. The garnishes | FR-001 to FR-010, for garnishes |

Each leaves both apps complete. 024's ice and garnishes come after both.

## Assumptions

- Today's code is right where it differs from 021's design files, because it is what people see.
- 024 changes positions, adds ice and replaces the garnish list. This feature only moves what is there, and keeps the
  file's shape ready for it.

## Out of Scope

- Any change to how a drink looks.
- The category icons, and the message drawings' own shapes.
- Ice as a choice, fruits, and places for several garnishes (024).
- Drink shades, which both apps work out by rule (CAT-066).
