# Feature Specification: Color Each Ingredient Like the Real Thing

**Feature Branch**: `273-ingredient-colors`

**Created**: 2026-12-30

**Status**: Draft

**Input**: Issue #273: every juice is lime green, so lemon juice looks like lime.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [catalog-format](../areas/catalog-format.md) | CAT-007, CAT-011, CAT-018, CAT-066 to CAT-068 | CAT-005, CAT-006 and CAT-045 (a new format version), CAT-022 (the field names a fault reports), CAT-028 (an ingredient's keys), CAT-052 (what `ingredient-map.json` holds), CAT-057 (what the build check accepts), the skip-reporting table | CAT-071 (an ingredient's color) |
| [pantry](../areas/pantry.md) | PAN-008, PAN-009 | PAN-066 (the tile's color), PAN-067 (which shades it takes) | PAN-076 (the picture's color, the shape's edge, and the contrast of ingredient colors) |
| [recipes](../areas/recipes.md) | REC-077 | REC-076 (a suggestion's color) | none |
| [app-shell](../areas/app-shell.md) | SHL-057 | SHL-056 (where the ingredient pairs are listed) | none |

No app string changes, and nothing assistive technology reads changes.

## Clarifications

### Session 2026-12-30

- Q: Which ingredients get a color of their own? → A: Ideally every one, not only the juices (Collin).

The rest answer #273's "To decide" with a recommendation. Collin reviews them with this spec.

- Q: Do the category colors go altogether? → A: Yes. Collin was leaning that way. The category's picture and name
  stay, so a category can still be told at a glance.
- Q: Where are the colors kept? → A: In the catalog, one for each ingredient, as a drink's look has its color.
- Q: What do clear ingredients look like? → A: They share one pale, icy blue, because water and glass look that way
  against white. 20 ingredients have it, gin, vodka and soda water among them.
- Q: How do owned and not-owned tiles differ? → A: As now, by a lighter fill and the mark. Their fills are the shades
  a drink's recipe already uses for an owned and a not-owned ingredient, so both screens agree.
- Q: A clear or pale ingredient's icon nearly disappears on its tile. What fixes it? → A: A thin edge inside every
  icon, on every ingredient (approved on #273, from [the design](./design/icon-edge.html)).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - An ingredient looks like itself (Priority: P1)

A person scans the ingredient list and finds lemon juice by its pale yellow, Campari by its red and coffee liqueur by
its dark brown.

**Why this priority**: it is the reason for the feature.

**Independent Test**: compare the list with [the mockup](#design), in light and dark.

**Acceptance Scenarios**:

1. **Given** the ingredient list, **When** a person looks at lemon juice, lime juice and orange juice, **Then** each has
   its own color.
2. **Given** an ingredient, **When** the person marks it owned, **Then** its fill gets stronger in the same color and
   its ring becomes a check.
3. **Given** a dark ingredient such as cola, or a pale one such as egg white, **When** it is shown in light or dark,
   **Then** its picture and words are easy to read.

### User Story 2 - "Worth buying next" matches (Priority: P2)

**Why this priority**: it shows the same ingredients on the other screen.

**Independent Test**: with a bar that gives three suggestions, compare each with its tile.

**Acceptance Scenarios**:

1. **Given** a suggestion, **When** it is shown as a tile or a row, **Then** it is in its ingredient's color with its
   category's picture.

### Edge Cases

- An ingredient with no color in the catalog is grey. That is not a fault, and no shipped ingredient is like that.
- An ingredient with a bad color is a fault like a bad category: it is skipped, and so are recipes that use it.
- A dark ingredient's shape can be close to its tile's color in dark, and a clear one's in light. Its edge (FR-012)
  keeps it visible, and the picture on it still stands out.

## Requirements *(mandatory)*

### Functional Requirements

**The catalog**

- **FR-001**: An ingredient MUST be able to hold one color: `#` and six hex digits, upper or lower case.
- **FR-002**: An ingredient with no `color` key MUST be shown in `#ABABB0`, the default look's color. A `null`, a value
  that isn't a string, or a malformed one MUST be a fault that skips the ingredient and reports `color`.
- **FR-003**: Every shipped ingredient MUST have a color, as in [colors.json](./design/colors.json). The build
  MUST fail and name an ingredient without one.
- **FR-004**: A lemon, a lime and an orange MUST have the same color as their slice's rind in a drink's drawing.
- **FR-005**: Clear ingredients MUST share one color.

**The apps**

- **FR-006**: An ingredient's tile MUST be filled with its color's `header` shade when owned and its `card` shade when
  not (CAT-066). Its size, words and mark don't change.
- **FR-007**: The shape behind a category's picture MUST be the ingredient's own color. The picture MUST be near-black
  or white, whichever stands out more on it.
- **FR-012**: That shape MUST have an edge 1.5 wide, drawn inside its outline, on every ingredient, in light and dark.
  The edge's color is the picture's color mixed 30% into the ingredient's: each sRGB channel is
  `color + 0.3 × (picture − color)`, rounded. A picture with no shape behind it has no edge.
- **FR-008**: A "Worth buying next" suggestion MUST be filled with its ingredient's `card` shade. Where its picture has
  no shape behind it, the picture is near-black in light and the `strong` shade in dark.
- **FR-009**: Both apps MUST have no color for a category. The category's picture and name stay everywhere they are.
- **FR-010**: Text MUST have at least 4.5 to 1 contrast, and a picture, ring or check at least 3 to 1, for every shipped
  ingredient in light and dark (SHL-056).
- **FR-011**: Updating the app MUST keep the person's marks, favorites and settings.

### Key Entities

- **Ingredient**: its id, name and category, and now its color.

## Design

The 132 colors are in [colors.json](./design/colors.json). The design agent reviewed them, and
[its README](./design/README.md) says why five changed. The sheets show all 132
([light](./design/ingredient-colors.html), [dark](./design/ingredient-colors-dark.html)), the screens
([light](./design/ingredient-screens.html), [dark](./design/ingredient-screens-dark.html)) and the icons with and
without the edge ([light](./design/icon-edge.html), [dark](./design/icon-edge-dark.html)). They show colors and the
edge only; the app's font and sizes stay as they are, and the drinks on them are today's.

Measured for all 132 on 2026-12-30:

| Pair | Needed | Lowest |
|---|---|---|
| Name on a tile | 4.5 | 9.0 (Absinthe, owned, dark, Android) |
| Category name on a tile | 4.5 | 8.2 (Dry white wine, owned, light) |
| Ring on a not-owned tile | 3 | 4.0 (Sugar, light) |
| Picture on its shape | 3 | 4.3 (Aged rum) |
| Picture with no shape, in dark | 3 | 9.1 (Cognac) |
| Edge on its tile | None: the picture is what must be seen | 1.65 (Egg white, owned, light) |

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every shipped ingredient has a color, and none shows the default.
- **SC-002**: The eight juices have eight different colors.
- **SC-003**: Every pair in the table above that needs a contrast meets what it needs, in light and dark.
- **SC-004**: All 132 ingredients and 105 recipes load on both platforms, with none skipped.
- **SC-005**: A new ingredient's color takes one line in one file and no app code.

## Delivery

| Slice | Covers | What a person sees |
|---|---|---|
| 1. A color for each ingredient in the catalog | FR-001 to FR-005 | Nothing changes |
| 2. The ingredient tiles and suggestions | FR-006 to FR-010 and FR-012 | The new colors |

FR-011 holds for both.

## Assumptions

- The colors are of the ingredient itself, not its bottle: green Chartreuse is green, and Peychaud's bitters is red.
  Where brands differ, the color is the usual one.
- Many spirits are close browns and golds. That is what they look like, and their names tell them apart.
- 025's drawings file and 024's format versions come first. If this is built earlier, it takes the next free version.

## Out of Scope

- New pictures for ingredients, and changes to the category pictures.
- The colors of drinks.
- A color for an ingredient a person adds, which can't be done yet.
