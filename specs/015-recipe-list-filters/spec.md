# Feature Specification: Recipe List Filters — Spirit, Ingredients and Search

**Feature Branch**: `015-recipe-list-filters` (spec and plan only, into `main`)

**Created**: 2026-12-25

**Status**: Draft (spec and plan only; no app code yet)

**Input**: Issue #62, Collin: "Allow users to filter by categories like favorites, certain types of
liquors, ingredients etc..." Specified overnight on 2026-12-25 with the full flow; nobody was
available to answer questions, so every open question was answered with the recommended choice
and recorded (see Clarifications and [decisions.md](./decisions.md)).

**Builds on**: `001-recipe-catalog-browsing` (the recipe list and selection; its "no search at 24
entries" note), `002-ingredient-pantry` (the ingredient list's search and category filter: its
normalisation, its conjunction rule and its copy), `004-match-tiers` (the four match groups, their
order and "Worth buying next"), `005-state-driven-screenshots` (named scenarios), and
`008-recipe-options` (favorites and the favorites filter, FR-016 to FR-018).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there.

## Clarifications

_To be filled by `/speckit-clarify`._

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Show me drinks by spirit (Priority: P1)

A person who feels like a whiskey drink, or has just bought a bottle of gin, narrows the recipe
list to drinks made with that kind of spirit. The kinds are broad ("Rum", "Whiskey"), so a
person who wants a rum drink doesn't have to know whether a Mai Tai calls for aged or white rum.

**Why this priority**: "Certain types of liquors" is the part of the issue the app can't do at
all today, and it is the most common way people choose a cocktail. It also brings the filter
controls, the count of what is showing, the way back to the whole list and the empty state that
the other two stories reuse.

**Independent Test**: Choose Whiskey. The list shows the Old Fashioned, Manhattan, Whiskey Sour,
Sazerac, Boulevardier, Paper Plane and Penicillin, still in their match groups, with "Showing 7 of
24 recipes". Add Gin: the gin drinks join them. Clear filters: all 24 are back.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person opens the spirit choices, **Then** they see one
   choice per kind of spirit that at least one recipe uses, named and ordered as the catalog
   data says, and no kind that no recipe uses.
2. **Given** one kind chosen, **When** the list shows, **Then** it lists exactly the recipes with
   a line naming a spirit of that kind, inside the same match groups and order as before, with
   empty groups hidden.
3. **Given** two kinds chosen, **When** the list shows, **Then** it lists recipes with either.
4. **Given** a kind chosen, **When** the person also turns on the favorites filter, **Then** only
   favorites of that kind are listed.
5. **Given** any filter on, **When** the list shows, **Then** it says how many of the recipes are
   showing and offers one control that clears every filter.
6. **Given** filters that leave nothing to list, **When** the list shows, **Then** it says that no
   recipe matches and offers to clear the filters, instead of an empty screen.
7. **Given** a kind chosen, **When** the app is closed and reopened, **Then** no filter is on.

---

### User Story 2 - Show me drinks with these ingredients (Priority: P2)

A person picks one or more ingredients (an open bottle of Campari, the lime and mint they bought
for something else) and sees the drinks that use them.

**Why this priority**: The issue asks for it by name. It needs a way to pick from every
ingredient the recipes use (47 today, more after #50), which is a larger control than the spirit
choices, so it comes second and reuses US1's count, clear control and empty state.

**Independent Test**: Choose Lime juice and Simple syrup. The list shows the Daiquiri, Mojito and
Gimlet, with "Showing 3 of 24 recipes". Remove Simple syrup: every drink with lime juice shows.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person opens the ingredient choices, **Then** they see
   every ingredient at least one recipe uses, grouped by ingredient category, and can narrow that
   list by typing.
2. **Given** one ingredient chosen, **When** the list shows, **Then** it lists exactly the recipes
   with a line naming that ingredient.
3. **Given** two ingredients chosen, **When** the list shows, **Then** it lists only recipes that
   use both.
4. **Given** the ingredient choices open, **When** the person chooses or removes an ingredient,
   **Then** the list behind them changes at once.
5. **Given** ingredients chosen, **When** the ingredient choices are closed and opened again,
   **Then** the same ingredients are still chosen.

---

### User Story 3 - Find a drink by typing (Priority: P3)

A person types part of a drink's name ("negr") or of an ingredient ("campari") and the list
narrows as they type.

**Why this priority**: 001 left search out because 24 drinks fit on a few screens; #50 grows the
catalog to 90. It is the quickest way to a drink whose name the person knows, but the spirit and
ingredient filters already answer "what can I make with X", so it is last and can be cut.

**Independent Test**: Type `rye`. The list shows the Manhattan and the Sazerac. Clear the text:
all 24 are back.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person types text contained in a recipe's name, **Then**
   that recipe is listed, ignoring case and accents, as the ingredient search does.
2. **Given** text contained in the name of one of a recipe's ingredients, **When** the list shows,
   **Then** that recipe is listed too.
3. **Given** search text and a spirit or ingredient filter, **When** the list shows, **Then** only
   recipes satisfying both are listed.
4. **Given** text that only spaces make up, **When** the list shows, **Then** nothing is hidden.

---

### Edge Cases

- **A spirit the catalog gives no kind**: it is a kind of its own, named after itself.
- **The pantry hasn't been read yet** (004's ungrouped list): filters narrow the ungrouped list in
  catalog order.
- **Favorites filter on and the person has no favorites at all**: 008's "No favorites yet" note,
  whatever else is chosen, because adding a favorite is the way out.
- **Filters hide the recipe whose detail is open**: as 008 says for favorites. Where the detail
  is beside the list, it closes; where it is a screen of its own, it stays open.
- **A recipe with two spirits of different kinds** (the Sazerac's rye and absinthe): listed under
  either kind.
- **An ingredient that only an optional line uses** (the Mai Tai's mint): choosing it lists the
  recipe.
- **Typing `gin`**: also lists drinks with ginger beer or ginger syrup, because search matches
  anywhere in a name, as the ingredient search does. The spirit filter is the exact way to find
  gin drinks.
- **The catalog is loading, empty or unreadable**: no filter controls show, as with the favorites
  filter today.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The recipe list MUST offer filtering by kind of spirit, by ingredient, and by
  favorites (008), and a text search.
- **FR-002**: Filters MUST narrow 004's groups without reordering them, hiding empty groups.
- **FR-003**: Filters MUST combine so that only recipes satisfying all of them are listed.
- **FR-004**: While any filter is on, the list MUST show how many recipes are showing out of how
  many, and a control that clears every filter.
- **FR-005**: When filters leave nothing to list, the list MUST say so and offer to clear them.
- **FR-006**: Filters MUST be off when the app starts.
- **FR-007**: Every control MUST be usable with VoiceOver and TalkBack, its state spoken in words.
- **FR-008**: Both platforms MUST produce the same list for the same filters, proven by a shared
  fixture.

### Key Entities

- **Spirit kind**: a named group of spirit ingredients, from the catalog.
- **Filter criteria**: the search text, the favorites filter, the chosen kinds and the chosen
  ingredients. Screen state only.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: From the whole list, a person can narrow to one kind of spirit in two taps or fewer,
  and get back to the whole list in one.
- **SC-002**: Both platforms list the same recipes, in the same order, for every case of the shared
  fixture.
- **SC-003**: Every filter state the spec names has committed screenshots on both platforms.

## Assumptions

- Copy is English only.
- The bundled catalog is the only source of recipes.

## Out of Scope

- Sorting the list.
