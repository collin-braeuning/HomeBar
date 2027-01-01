# Feature Specification: Recipe List Filters

**Feature Branch**: `150-recipe-filters-spec`

**Created**: 2026-12-31 (replaces the draft of 2026-12-25 in PR #95, which was written for 24 recipes and lines with
one ingredient)

**Status**: Built, except what is open in Phase 8 of [tasks.md](./tasks.md)

**Input**: Issue #62, Collin: "Allow users to filter by categories like favorites, certain types of liquors,
ingredients etc..."

## Clarifications

### Session 2026-12-31

- Q: Does an ingredient filter count a line's swaps? → A: Yes, every choice of a line, not only its first (Collin, on
  #152). A drink can match by an ingredient its card doesn't name.
- Q: What is a "type of liquor"? → A: A broad kind of spirit, with light and dark rum separate (Collin).
- Q: Which drinks show when two ingredients are chosen? → A: Those using both. Two spirits show drinks with either
  (Collin).
- Q: Is there a search? → A: Yes, by drink name only (Collin).
- Q: Where are the choices? → A: One Filter button opens one sheet, with the spirits at the top and the ingredients below
  (Collin).
- Q: Where is Favorites? → A: A toggle in the sheet. Its button on the list goes away (Collin, on review).
- Q: Which sections does the sheet have? → A: "Liquors" first, then "Ingredients", each ingredient only a name and a
  checkbox, two to a row in one list by name (Collin, on review).
- Q: What does the sheet look like? → A: The [design](https://github.com/collin-braeuning/HomeBar/blob/d4ade7b0/specs/015-recipe-list-filters/design/README.md) is a general guide
  to layout and behavior. This spec and the catalog win wherever they differ (Collin, on review).
- Q: Which colors do the liquor tiles have? → A: Those of the Ingredients screen's tiles: pale when not chosen, stronger
  with a filled check when chosen. Not the design's own selected shade (Collin, on review).
- Q: Are Tequila and Mezcal one liquor? → A: No, two (Collin, on review).
- Q: Is the sheet's search the list's search? → A: No, they are fully separate. The sheet's finds ingredients, and the
  list's finds drink names (Collin, on review).
- Q: Is Gold rum dark? → A: Yes (Collin, on review).
- Q: What is the Favorites switch on iOS? → A: The system's, in its own green. Filled with dark's near-white text color,
  its white knob can't be seen, and a switch the app draws doesn't match the system's (Collin, on review).
- Q: The search field makes iOS's large `Recipes` title small. Is that fine? → A: Yes. The field still doesn't show while
  the list loads (Collin, on review).
- Q: How does the sheet close? → A: A full-width button at the bottom, "Show <n> drinks", with the number the filters
  would list. There is also Cancel, and Clear all, which removes every filter (Collin, on review).

### Session 2027-01-01

- Q: Does the list need the "Showing <n> of <total> recipes" line with `Clear filters`? → A: No, the Filter button and
  the sheet replace it (Collin, on his phone). The count is still announced, and "No matches" keeps `Clear filters`.
- Q: Liquors match any and ingredients match all. How does the sheet say so? → A: In each section's heading: "Liquors ·
  any of these" and "Ingredients · all of these". The logic stays as it is (Collin).
- Q: May the sheet scroll across a half-open iPhone Duo's crease when it runs across the screen? → A: Yes, as the app's
  other scrolling screens do (Collin, on #152).

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [recipes](../areas/recipes.md) | REC-007, REC-008, REC-011 to REC-015, REC-017, REC-018, REC-027 to REC-030, REC-068 to REC-073 | REC-006 (search and Filter instead of the Favorites button), REC-010 (what the list shows, in order), REC-016 (any filter), REC-023 to REC-026 (favorites becomes one of several filters, in the sheet), REC-079 (the title bar loses its Favorites button), REC-086 ("No matches" has a drawing) | Spirit and ingredient filters, the filter sheet, search, the spoken count, "No matches" |
| [catalog-format](../areas/catalog-format.md) | CAT-007, CAT-029, CAT-030, CAT-072, CAT-074 | CAT-005 and CAT-006 (the format version), CAT-028 (an ingredient's keys), CAT-045 (the shipped copies' format), CAT-051 (the content's date), CAT-052 (the inputs), CAT-057 (the checks) | An ingredient's kind of spirit |
| [matching](../areas/matching.md) | MAT-005 (a line's choices) | MAT-004 (names every filter, not only favorites) | none |
| [pantry](../areas/pantry.md) | PAN-003, PAN-022 to PAN-025, PAN-031 to PAN-033, PAN-065, PAN-067, PAN-068, PAN-070, PAN-076 | none | none |
| [app-shell](../areas/app-shell.md) | SHL-023, SHL-034 | SHL-004 (what survives a visit to Ingredients), SHL-057 (a chosen tile has a check) | none |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | SCI-001, SCI-017 | SCI-007, SCI-010, SCI-014 to SCI-017, SCI-024, SCI-026 (new scenarios and their input) | none |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Show me drinks by spirit (Priority: P1)

A person who feels like a whiskey drink opens Filter, taps Whiskey, then "Show 14 drinks", and sees only those.

**Before:** the only way to narrow 105 recipes is to favorites.

**After:** the list holds the 14 whiskey drinks, and they are still grouped by what they can make.

**Why this priority**: It is the part of the issue the app can't do at all, and it brings the button, the sheet, the
count and the way back that User Story 2 reuses.

**Independent Test**: Choose Whiskey, then also Gin, then clear all. The sheet's button reads "Show 14 drinks", "Show 41
drinks" and "Show 105 drinks", and pressing it lists that many.

**Acceptance Scenarios**:

1. **Given** the shipped catalog, **When** the person opens the filter sheet, **Then** it has a Favorites
   toggle first, then a "Liquors" section with the ten kinds in the [table](#kinds-of-spirit), in name order.
2. **Given** Whiskey chosen and shown, **Then** the list holds exactly the drinks with a line that accepts a whiskey, in
   their match groups and order, with empty groups hidden.
3. **Given** Whiskey and Gin chosen, **Then** drinks with either are listed.
4. **Given** Light rum chosen, **Then** the Canchanchara is listed, and the Dark 'n' Stormy is not.
5. **Given** Whiskey chosen and the Favorites toggle on, **Then** only favorites that take a whiskey are listed.
6. **Given** filters that nothing passes, **When** the person presses `Clear filters`, **Then** every filter is off, the search is
   empty and all recipes are listed.
7. **Given** filters that nothing passes, **Then** the list says "No matches" and offers `Clear filters`. "Worth buying
   next" and any pantry notice still show above it.
8. **Given** Whiskey chosen, **When** the person opens a recipe or visits Ingredients and comes back, **Then** it is
   still chosen. **When** the app is closed and opened again, **Then** no filter is on.
9. **Given** Whiskey showing, **When** the person opens the sheet, adds Gin and presses `Cancel`, **Then** the list
   still shows only whiskey drinks, and the sheet has only Whiskey chosen when it opens again.
10. **Given** choices in the sheet, **When** the person presses `Clear all`, **Then** the sheet stays open with nothing
    chosen and Favorites off. The list changes only when they press the "Show" button.

---

### User Story 2 - Show me drinks with these ingredients (Priority: P2)

A person with limes and mint to use up picks both and sees the drinks that use both.

**Why this priority**: The issue asks for it by name. It adds the sheet's longer list, and reuses the rest of User
Story 1.

**Independent Test**: Choose Lime juice and Mint. The list shows eight drinks, the Mojito among them.

**Acceptance Scenarios**:

1. **Given** the filter sheet, **Then** below "Liquors" an "Ingredients" section lists every ingredient that a recipe
   accepts, 134 of them, by name, each a name and a checkbox. Water and Cracked ice are not there.
2. **Given** Rye whiskey chosen, **Then** the Boulevardier is listed, because its line accepts Bourbon or Rye whiskey,
   though its card says only Bourbon.
3. **Given** Lime juice chosen, **When** the person also chooses Mint, **Then** only drinks with both are listed.
4. **Given** Mint chosen, **Then** drinks where it is only an optional garnish are listed too.
5. **Given** the sheet open, **When** the person types `lim` in its search, **Then** only ingredients with `lim` in their
   name show, anything already chosen stays chosen, and the liquors, the list's search and the "Show" number don't
   change.
6. **Given** the sheet open, **When** the person changes a choice, **Then** the number in the "Show" button changes at
   once, and the list doesn't change until they press it.

---

### User Story 3 - Find a drink by name (Priority: P3)

A person types `negr` and sees the Negroni.

**Why this priority**: It is the quickest way to a drink whose name they know, but the list is in name order until it is
grouped, and it can be left out without affecting the filters.

**Independent Test**: Type `sour`. The list shows the New York Sour, Pisco Sour, Trinidad Sour and Whiskey Sour.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person types `NEGR` or `pina`, **Then** the Negroni or the Piña Colada is
   listed. Case and accents don't matter.
2. **Given** the search `campari`, **Then** nothing matches, because no drink has that in its name.
3. **Given** the search `sour` and Whiskey chosen, **Then** only drinks that pass both are listed.
4. **Given** only spaces typed, **Then** nothing is hidden and no count is announced.

### Edge Cases

- **Two ingredients that share a line**: with Bourbon and Rye whiskey both chosen, the Old Fashioned is listed, because
  its line accepts each of them.
- **A drink with two kinds of spirit**, such as the Sazerac: listed under either.
- **A swap of another kind**: the Canchanchara asks for Cuban aguardiente and accepts White rum. Both are light rum.
- **The Favorites filter is on and the person has no favorites**: "No favorites yet", whatever else is on, because
  adding one is the way out. With favorites, but none passing the other filters: "No matches".
- **Nothing passes the choices**: the button says "Show 0 drinks" and still works. The list then says "No matches".
- **Text in the list's search when the sheet opens**: the number counts it, so it is always what the list will show.
- **The pantry hasn't been read**: the ungrouped list is narrowed in the same way, in catalog order.
- **A filter hides the open recipe**: beside the list it closes; as a screen of its own it stays open.
- **The sheet's search matches nothing**: the sheet says so, and the list behind it doesn't change.
- **A spirit with no kind**, possible only in a catalog that skipped the build check: it is under "Ingredients" but no
  liquor finds it.
- **The catalog is loading, empty or unreadable**: no filter control shows.

## Requirements *(mandatory)*

### Functional Requirements

**Kinds of spirit**

- **FR-001**: The catalog MUST be able to list kinds of spirit, each with a name and a color, and say which one an
  ingredient is, in one new format version for both apps. A missing or malformed kind MUST mean none and MUST NOT skip
  the ingredient.
- **FR-002**: Every shipped spirit MUST have the kind in the [table](#kinds-of-spirit). A build check MUST fail when one
  has none.
- **FR-003**: The kinds offered MUST be those that a loaded recipe's spirits have, in name order. No kind's name or color
  may be written into either app's code.

**What a filter lists**

- **FR-004**: A drink **uses** an ingredient when any of its lines, optional or not, has it among its choices (MAT-005):
  the line's own ingredient or any alternative.
- **FR-005**: With kinds chosen, a drink MUST be listed only if it uses a spirit of at least one of them.
- **FR-006**: With ingredients chosen, a drink MUST be listed only if it uses every one of them. Each is checked by
  itself, so two that share a line both count.
- **FR-007**: With text in the search, a drink MUST be listed only if its name contains that text, compared by PAN-022
  to PAN-025. Ingredients, brands, descriptors and steps are not searched. Text that normalises to empty is no filter.
- **FR-008**: A drink MUST be listed only if it passes the search, the Favorites filter, the spirits and the
  ingredients.
- **FR-009**: Filters MUST only narrow: groups, their order and the order within them stay as they are, and an empty
  group is hidden with its header. Match results, near-miss text and "Worth buying next" MUST NOT change.

**The button and the sheet**

- **FR-010**: While the list is loaded it MUST offer a search field and a Filter button, and no Favorites button. They
  belong to the list, also when a recipe shows beside it. The hearts on cards and the recipe screen stay.
  One exception, on Android: in a window under 480 dp tall the search field scrolls with the list.
- **FR-011**: The Filter button MUST open one sheet with a Favorites toggle first, then a "Liquors" section with the
  kinds of spirit, then an "Ingredients" section: one list by name, with no category headings.
  Each section's heading MUST say how its choices combine: any of them for liquors, all of them for ingredients. Liquors are
  small tiles, each with a bottle and its name, as many to a row as fit: four on most phones, three on a narrow one. On a
  phone ingredients are two to a row. Wider sheets fit more.
  At an accessibility text size ingredients are one to a row.
- **FR-026**: Liquors and ingredients MUST take the colors of the Ingredients screen's tiles: pale when not chosen, the
  stronger shade when chosen, always with a check mark as well. The Filter button and the Favorites toggle have no color
  of their own, so they fill with the text color when on. One exception: on iOS the toggle is the system's switch, in
  its own green.
- **FR-027**: Where the sheet is wide enough, or a hinge crosses it, Favorites and Liquors MUST be on one side and
  Ingredients with its search and the "Show" button on the other. Otherwise they are in one column.
  On two sides, the "Ingredients" heading is level with the top row beside it.
- **FR-012**: The ingredients offered MUST be every one that a loaded recipe uses, except those always owned (CAT-074).
  Choices have no counts, and other filters don't shorten them.
- **FR-013**: The "Ingredients" section MUST have a search field of its own that narrows only the ingredients, by name
  (PAN-022 to PAN-025), and says when nothing matches. It is empty each time the sheet opens. An ingredient it hides
  stays chosen. While the person types, the keyboard MUST NOT cover the field, and the sheet scrolls the field to the
  top to make room for what it finds. It and the list's search (FR-007) MUST be
  separate: text in one never appears in or changes the other.
- **FR-014**: The sheet MUST open with the filters that are on. Changes in it MUST NOT reach the list until the person
  presses the "Show" button. `Cancel`, or the platform's own way of dismissing a sheet, closes it and drops them.
- **FR-024**: A full-width button MUST stay in view at the bottom of the sheet, reading `Show <n> drinks`, or
  `Show 1 drink`. `<n>` is how many drinks the list will hold with the sheet's choices and the list's search. It changes
  with every choice, also for assistive technology. Pressing it applies the choices and closes the sheet, also at 0.
  One exception, on Android: with the keyboard up and less than 240 of height left, the button and the top row step
  aside until it is hidden.
- **FR-025**: `Clear all` in the sheet MUST turn off Favorites and remove every chosen spirit and ingredient, and leave
  the sheet open. Like any change there, it takes effect with the "Show" button and is dropped by `Cancel`. It leaves
  the list's search as it is.
- **FR-015**: The Filter button MUST show, by more than color, when any filter in its sheet is on, Favorites included,
  and MUST say how many are on to assistive technology.

**The count, and nothing found**

- **FR-016**: While any filter is on, Favorites included, or the search has text that counts, `Showing <n> of
  <total> recipes` MUST be announced when the count changes. The list shows no count. `Clear filters` (FR-017) turns all
  of them off in one action.
- **FR-017**: When nothing is listed, the list MUST show "No favorites yet" if the Favorites filter is on and no loaded
  recipe is a favorite. Otherwise it MUST show "No matches" with `Clear filters`, and the
  magnifying glass the ingredient list's "No matches" has (PAN-071). Either is announced when it appears,
  and stands where the recipes would be, below the pantry notes and "Worth buying next".

**How long filters last**

- **FR-018**: Every filter and the search MUST be off when the app starts, and MUST NOT be saved. They MUST last through
  opening a recipe, a visit to Ingredients, and a change of window or posture. An open sheet keeps its unapplied changes
  through a change of window or posture.
- **FR-028**: When the person presses "Show" with changed choices, changes the list's search or presses `Clear filters`,
  the list MUST start at its top, so that what was found is on screen.
- **FR-019**: When changing a filter or the search takes the open recipe off the list, it MUST close if it is beside the
  list and stay if it is a screen of its own. Turning the filter off MUST NOT bring it back. This is REC-026 for every
  filter, and removing the open recipe's heart while Favorites is on is such a change too.

**Both apps**

- **FR-020**: Every control and choice MUST have a name and a state in words for assistive technology, and stay usable
  at the largest text size, with the recipes still reachable.
- **FR-021**: No choice in the sheet may sit under a hinge that splits columns (SHL-023) or behind a hardware cutout. The
  sheet may scroll across a crease that runs across the screen.
- **FR-022**: Both apps MUST list the same drinks in the same order, proven by shared cases that include lines with
  choices, also with the device set to Turkish.
- **FR-023**: The filtered list, the sheet, a search and "No matches" MUST have screenshots on both platforms.

### Kinds of spirit

All 31 spirits in the catalog. Drinks can count under more than one kind.

| Kind | Ingredients | Drinks |
|---|---|---|
| Absinthe | Absinthe, Pernod | 6 |
| Brandy | Brandy, Calvados, Cognac, Grappa, Pisco | 16 |
| Cachaça | Cachaça | 2 |
| Dark rum | Aged rum, Blackstrap rum, Dark rum, Demerara rum, Gold rum, Jamaican rum, Overproof rum | 11 |
| Gin | Gin, Old Tom gin | 27 |
| Light rum | Cuban aguardiente, Rhum agricole, White rum | 15 |
| Mezcal | Mezcal | 2 |
| Tequila | Tequila blanco, Tequila reposado | 6 |
| Vodka | Vanilla vodka, Vodka, Vodka citron | 14 |
| Whiskey | Blended Scotch, Bourbon, Irish whiskey, Islay Scotch, Rye whiskey | 14 |

### Key Entities

- **Kind of spirit**: a name and a color in the catalog, such as Whiskey. The sheet calls them "Liquors".
- **Filters**: the search text, Favorites on or off, the chosen kinds and the chosen ingredients. Never saved.
- **Filter sheet**: open or closed, with its own search text.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: From the whole list, a person sees one kind of spirit, or their favorites, in three taps, and is back at
  the whole list in three more (Filter, `Clear all`, "Show").
- **SC-007**: For every shared case, the number in the "Show" button equals the number of drinks then listed.
- **SC-002**: Both apps give the same result for every shared case, in English and with the device set to Turkish.
- **SC-003**: Each kind lists the number of drinks in the table, on both platforms.
- **SC-004**: For each of the 73 lines with a choice, filtering by any one of its ingredients lists the drink.
- **SC-005**: A kind or ingredient added to the catalog becomes a choice with no change to either app's code.
- **SC-006**: With all 105 recipes, the list keeps up with typing and tapping, with no visible delay.

## Assumptions

- **Which rums are dark**: only white rum and the two cane-juice spirits, Rhum agricole and Cuban aguardiente, are
  light. Gold, aged, Jamaican and overproof rum go with dark, as the swaps already treat gold, aged and dark as near
  one another.
- **Spirits follow the swaps too**: #152 decided this for ingredients. With this table it changes no kind's drinks,
  because every swap stays within its kind.
- **Favorites gets the spoken count**: with only Favorites on, "Showing 3 of 105 recipes" is announced too.
- **A spirit can be in the sheet twice**: Gin is a kind at the top and an ingredient below. The kind includes Old Tom
  gin; the ingredient doesn't. The "Liquors" heading tells them apart.
- **Cancel drops changes**: it is the counterpart of the "Show" button, so leaving without showing changes nothing.
- **Custom cocktails (#64)** will go through the same filters. "Yours" becomes one more toggle beside
  Favorites.

## Dependencies

- The stack up to #305 (`256-brands`): catalog format 10 and lines with choices.

## Out of Scope

- Filtering by category, by match group or by what the person owns, and sorting.
- Leaving out an ingredient ("no egg white").
- Counts beside choices, and remembering filters between launches.
- Kinds of liqueur.
