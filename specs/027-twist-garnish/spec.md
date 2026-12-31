# Feature Specification: Say "Twist", Not "Zest", for a Peel Garnish

**Feature Branch**: `274-twist-garnish`

**Created**: 2026-12-31

**Status**: Draft

**Input**: Issue #274: 19 drinks say "zest" for a garnish that is a strip of peel. Decided by Collin, 2026-12-30.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [catalog-format](../areas/catalog-format.md) | CAT-045, CAT-050, CAT-052, CAT-053, CAT-060 | CAT-040 (its example preparations say `twist`, not `zest`), CAT-048 (the garnish table says "twist" where the IBA says "zest"), CAT-051 (the `updatedAt` value it states) | none |
| [units](../areas/units.md) | UNT-022 (a line's text) | none | none |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The recipe says what to cut (Priority: P1)

A person making a Sazerac reads "Lemon twist" and cuts a strip of peel, instead of grating zest over the drink.

**Why this priority**: It is the whole change. At home, "zest" usually means grated peel, and the drawing already
shows a strip.

**Independent Test**: Open each of the 19 drinks and compare its garnish lines and garnish step with the table
below.

**Acceptance Scenarios**:

1. **Given** a drink in the table, **When** its card or recipe is shown, **Then** its garnish lines and its step
   read as the table says.
2. **Given** Brandy Crusta, Dry Martini, French Martini, Horse's Neck or Mai Tai, **Then** it still says "peel".

### Edge Cases

- **Two peels**: the Boulevardier has two lines, and both change.
- **A garnish that isn't a twist**: the Americano's "Orange slice" stays.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The garnish lines and the garnish step of the 19 drinks below MUST read exactly as the table says.
  Nothing else in those drinks changes.
- **FR-002**: No shipped line or step may say "zest".
- **FR-003**: The drinks that say "peel" (Brandy Crusta, Dry Martini, French Martini, Horse's Neck and Mai Tai) and
  those that already say "twist" (Cosmopolitan, Mimosa and Rabo de Galo) MUST stay as they are.
- **FR-004**: No drawing, matching result, ingredient or app string changes.
- **FR-005**: The change MUST be made in the catalog's source files, and both apps' catalogs generated from them,
  with the catalog's `updatedAt` moved on, as CAT-051 asks.
- **FR-006**: The catalog-format area MUST say that these garnish lines don't use the IBA's word.

### The new wording

Each row lists all of the drink's garnish lines, in the catalog's order, as the app shows them. All are optional, as today.

| Drink | Garnish lines | Step |
|---|---|---|
| Americano | Orange slice, Lemon twist | Garnish with a half slice of orange and a lemon twist. |
| Bee's Knees | Lemon twist | Garnish with a lemon twist. |
| Boulevardier | Orange twist, Lemon twist | Garnish with an orange twist and, if you like, a lemon twist too. |
| Cardinale | Lemon twist | Garnish with a lemon twist. |
| Casino | Lemon twist, Cocktail cherry | Garnish with a lemon twist and a cocktail cherry. |
| Champagne Cocktail | Orange twist, Cocktail cherry | Garnish with an orange twist and a cocktail cherry. |
| Corpse Reviver #2 | Orange twist | Garnish with an orange twist. |
| Hanky Panky | Orange twist | Garnish with an orange twist. |
| Martinez | Lemon twist | Garnish with a lemon twist. |
| New York Sour | Lemon twist, Cocktail cherry | Garnish with a lemon twist and a cocktail cherry. |
| Planter's Punch | Orange twist | Garnish with an orange twist. |
| Remember the Maine | Lemon twist | Garnish with a lemon twist. |
| Rusty Nail | Lemon twist | Garnish with a lemon twist. |
| Sazerac | Lemon twist | Garnish with a lemon twist. |
| Sea Breeze | Orange twist, Cocktail cherry | Garnish with an orange twist and a cocktail cherry. |
| Tuxedo | Cocktail cherry, Lemon twist | Garnish with a cocktail cherry and a lemon twist. |
| Ve.N.To | Lemon twist, White grapes | Garnish with a lemon twist and white grapes. |
| Vesper | Lemon twist | Garnish with a lemon twist. |
| Vieux Carré | Orange twist, Cocktail cherry | Garnish with an orange twist and a cocktail cherry. |

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 19 drinks read as the table says on both platforms, with 20 garnish lines changed between them.
- **SC-002**: None of the 105 drinks says "zest" anywhere.
- **SC-003**: The other 86 drinks read as before, and all 105 are drawn as before.

## Assumptions

- The catalog format doesn't change, because `preparation` is free text (CAT-040).
- The older feature folders that say "zest" are records and stay as they are.
- Screenshots that show a changed line are retaken on both platforms, once, at the end.

## Out of Scope

- How a twist is cut, expressed or drawn.
- The wording of the drinks that say "peel".
