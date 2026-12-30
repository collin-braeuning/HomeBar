# Feature Specification: A Count Above 1 Is Plural

**Feature Branch**: `263-plural-counts`

**Created**: 2026-12-29

**Status**: Draft

**Input**: Issue #263, found while planning [022](../022-iba-2026-drinks/spec.md): the Three Dots and a Dash's
three cherries would read `3 Cocktail cherry`.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [units](../areas/units.md) | UNT-010, UNT-022, UNT-024, UNT-027 to UNT-030 | UNT-023 (a count above 1 can also be made plural); `unitContractVersion` 3 becomes 4 | UNT-031 (the approved plurals) |

## Clarifications

### Session 2026-12-29

- Q: How does a recipe's count above 1 read when its ingredient has a singular name? → A: Its last word is made
  plural, unless it already ends in "s" (Collin).
- Q: Should the catalog hold each plural instead, in case a word doesn't follow the rule? → A: Not yet. The rule
  stays, and a test lists every plural it makes from the shipped catalog, so a new one is read by a person before
  it ships (Collin).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Read a count that sounds right (Priority: P1)

A person opens a drink that takes three cherries and reads `3 Cocktail cherries`.

**Why this priority**: It is the feature.

**Independent Test**: Show a count of 3 of `Cocktail cherry`, for one drink and for two.

**Acceptance Scenarios**:

1. **Given** a count of 3 of `Cocktail cherry`, **When** one drink is shown, **Then** the line reads `3 Cocktail
   cherries`. For two drinks it reads `6 Cocktail cherries`.
2. **Given** a count of 6 of `Mint`, `leaves`, **Then** the line reads `6 Mint leaves`, as it does today.
3. **Given** a count of 1 of `Sugar`, `cube`, **Then** it reads `1 Sugar cube` for one drink and `2 Sugar cubes`
   for two, as it does today.
4. **Given** VoiceOver or TalkBack is on, **Then** the line is spoken with the same plural.

### Edge Cases

- **A name and a preparation**: only the last word of the line changes, so a count of 2 of `Lime`, `wedge` reads
  `2 Lime wedges`.
- **A word that is already plural**: every plural in the catalog ends in "s" (`leaves`, `sprigs`, `beans`), and
  stays as written.
- **A singular word that ends in "s"**, such as `glass`, stays as written above 1. No ingredient or preparation
  that is counted ends that way.
- **Lines that aren't counts**: dashes, drops, spoons, shots and volumes don't change. `2 dashes Angostura
  bitters` has its plural in the unit.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: On a line that is a count whose catalog amount is above 1, the last word MUST be made plural by
  UNT-024's rule, at every quantity, unless it already ends in "s" in either case.
- **FR-002**: A count whose catalog amount is 1 MUST read as it does today: singular for one drink, and plural
  by UNT-024 for more, an ending in "s" included.
- **FR-003**: No other line's words may change, and no number may change.
- **FR-004**: The displayed and the spoken line MUST have the same plural, on cards and on the recipe screen.
- **FR-005**: The shared unit fixture MUST have cases for FR-001's plural by name and by preparation, for one
  drink and for more, for a word that already ends in "s" in either case, and for FR-002's count of 1 of a word
  that ends in "s". Both platforms MUST pass them.
- **FR-006**: One shared list MUST hold every plural the rule makes from the shipped catalog. Both platforms'
  tests MUST fail when the catalog makes a plural that isn't on it, or when it holds one the catalog no longer
  makes. Today it is `Egg whites`, `Limes` and `Sugar cubes`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every line of the 90 drinks reads exactly as before, at each quantity from 1 to 4 and in each unit.
- **SC-002**: A count of 3 of `Cocktail cherry` reads the same on both platforms, shown and spoken.

## Assumptions

- The catalog is in English, and the rule stays as small as UNT-024 is.
- Nothing on screen changes until 022 adds a drink that needs it, so no screenshot changes.

## Out of Scope

- Irregular plurals (`leaf`). FR-006 finds one before it ships. A plural written in the catalog could go in with
  the next format version (#256 or #96).
- The two apps' difference on a final `y` after a digit, a hyphen or an accented letter (Differences from the
  code, UNT-024). No line reaches it.
- The drinks of 022.
