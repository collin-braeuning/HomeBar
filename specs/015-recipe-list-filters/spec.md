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

Collin asked for the full flow overnight (2026-12-25) and was asleep, so each answer below marked
★ is a product call made on his behalf, recorded in [decisions.md](./decisions.md) for him to
confirm or overturn. Unmarked answers are implementation-level calls, each with its reason in
decisions.md.

### Session 2026-12-25, run 1 (what the issue left open)

- **Q: Which filters, given "favorites, certain types of liquors, ingredients etc."?** → ★ Three
  kinds of filter (favorites, kept from 008; spirit; ingredients) and a text search. Not a filter
  by ingredient category, by match group or by owned ingredients, and no sorting (A1). FR-001,
  Out of Scope.
- **Q: What is a "type of liquor"?** → ★ A broad kind of spirit (Gin, Rum, Whiskey...), which the
  catalog states on each spirit ingredient in a new `family` field, so the list of choices comes
  from the data and grows with #50's catalog without a code change. Not one choice per spirit
  ingredient: today's 19 spirits would be 19 choices (27 after #50), with four kinds of rum
  among them (A2). FR-002, FR-003.
- **Q: Which kinds does the shipped catalog use?** → ★ Absinthe, Brandy (Cognac, Pisco), Cachaça,
  Gin, Rum (white, aged, dark, overproof), Tequila and mezcal, Vodka (incl. citron), Whiskey
  (bourbon, rye, Irish, both Scotches). Cachaça stays its own kind; no shipped recipe uses it, so it
  doesn't show as a choice yet (A3, research R2). FR-002.
- **Q: How do filters combine?** → ★ A recipe is listed only if it passes every kind of filter
  that is on. Within the spirit filter, any chosen kind will do (a drink has one base spirit, so
  "all" would almost always be empty). Within the ingredient filter, the recipe must use every
  chosen ingredient ("lime and mint" means drinks with both) (A4). FR-004, FR-006, FR-009.
- **Q: Does this add text search?** → ★ Yes, matching a recipe's name or the name of any of its
  ingredients, with the ingredient list's rules (002: ignores case and accents, matches anywhere
  in the name). It reuses 002's normalisation exactly, so it is small, and #50's 90 drinks make
  it worth having. It is its own user story and can be cut (A5). US3, FR-008.

### Session 2026-12-25, run 2 (state, feedback and the rest of the screen)

- **Q: Are filters remembered between launches?** → ★ No. Every filter and the search text are
  screen state: off and empty at launch, kept while the person opens a recipe and comes back or
  visits the Ingredients tab, as 008 decided for the favorites filter (A6). FR-012.
- **Q: Do filters change match results or "Worth buying next"?** → ★ No. Groups and suggestions
  are worked out over the whole catalog, as 008 FR-018 says for favorites; filters only narrow
  what is listed (A7). FR-011.
- **Q: How does the person see that the list is narrowed, and undo it?** → ★ A line above the
  recipes, "Showing <n> of <total> recipes", with a "Clear filters" control that turns every
  filter off and empties the search, as the ingredient list does. It shows for the favorites
  filter too, which changes 008's favorites screens slightly (A8). FR-013, FR-014.
- **Q: What does an empty result say?** → ★ If the favorites filter is on and the person has no
  favorites at all, 008's "No favorites yet" note, whatever else is on. Otherwise "No matches",
  worded like the ingredient list's, with Clear filters (A9). FR-015, `contracts/copy.md`.
- **Q: What happens to a recipe that is open when a filter hides it?** → ★ 008's rule (O7),
  extended to every filter and to typing: beside the list, the detail closes; as a screen of its
  own, it stays open. Clearing filters never reopens it (A10). FR-016.

### Session 2026-12-25, run 3 (data rules)

- **Q: Do optional lines count when matching a spirit or an ingredient?** → ★ Yes. A recipe "uses"
  every ingredient on any of its lines; the Mai Tai's optional mint lists it under Mint (A11).
  FR-004, FR-006.
- **Q: Which ingredients can be picked?** → ★ Every ingredient that at least one loaded recipe
  uses, grouped by 002's categories and ordered by name as the ingredient list orders them.
  Ingredients no recipe uses are left out, so no choice can only ever lead to "No matches". No
  counts beside them, and the choices don't shrink as other filters narrow the list (A12). FR-005.
- **Q: Does picking an ingredient apply at once, or on a Done/Apply button?** → ★ At once; the
  list behind changes as the person picks, and Done only closes the choices (A12). FR-007.
- **Q: A spirit with no `family`, or a malformed one?** → It is a kind of its own, named after the
  ingredient; a malformed value means none and is never a fault, like 008's `optional` (A20, A21).
  The shipped catalog gives every spirit a kind, and a build check keeps it so (A22). FR-002,
  FR-003, `contracts/catalog-family.md`.
- **Q: When are two kinds the same?** → When their names are equal after 002's normalisation; the
  kind is shown with the spelling of the first ingredient that names it, in catalog order (A20).
  FR-003.
- **Q: Does the ingredient picker's own search text survive closing it?** → No; it is empty each
  time the choices open. The chosen ingredients stay (A30). FR-007.

### Session 2026-12-25, run 4 (controls, accessibility, layout)

- **Q: Where do the controls go?** → ★ Each platform's usual place, as the ingredient list already
  does: on iOS, a search field in the navigation bar and three toolbar controls (the Favorites
  toggle, a Spirit menu, an Ingredients button that opens the ingredient choices as a sheet); on
  Android, a search field, a row with the Favorites and Ingredients chips, and a row of kind
  chips under a "Spirit" label, above the list, the ingredient choices in a bottom sheet. The
  Android Favorites chip moves from the top bar into that row (A13). FR-017, research R5.
- **Q: How are the controls spoken?** → Each by its name, with its state in words: a kind or an
  ingredient is selected or not; the Spirit and Ingredients controls say "<n> selected" or "None
  selected". The narrowing line is announced when its count changes, and "No matches" when it
  appears (A31). FR-017.
- **Q: At the largest text size?** → The controls must not push the list out of reach: on Android
  the header above the list keeps 002's cap of 40% of the height and scrolls inside it; iOS uses
  the system bar and menus (A13). FR-018.
- **Q: Wide windows and foldables?** → The controls belong to the list, so where #7's two panes
  show they stay with the list pane. The ingredient choices' rows never sit beneath a hinge: when
  a separating vertical fold crosses the sheet, its rows keep to the leading side (A27). FR-019.
- **Q: How do screenshots show the new states?** → Five new named scenarios, which need a new
  `recipeFilters` scenario key and so a `scenarios.json` version bump (A25). FR-021.

### Session 2026-12-25, run 5

- No questions left that would change the data, the tests or what a person sees. Coverage: scope,
  data, flows, empty states, accessibility, layout and versioning are Clear. Performance is
  covered by SC-005 (a set lookup or a substring test per recipe; 90 recipes at most after #50).
  No network, security or privacy surface: the feature reads only the bundled catalog and the
  existing favorites.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Show me drinks by spirit (Priority: P1)

A person who feels like a whiskey drink, or has just bought a bottle of gin, narrows the recipe
list to drinks made with that kind of spirit. The kinds are broad ("Rum", "Whiskey"), so a
person who wants a rum drink doesn't have to know whether a Mai Tai calls for aged or white rum.

**Why this priority**: "Certain types of liquors" is the part of the issue the app can't do at
all today, and it is the most common way people choose a cocktail. It also brings the filter
controls, the count of what is showing, the way back to the whole list and the empty state that
the other two stories reuse.

**Independent Test**: With the `home-shelf` pantry, choose Whiskey. The list shows the Old
Fashioned, Manhattan, Whiskey Sour, Sazerac, Boulevardier, Paper Plane and Penicillin, still in
their match groups, with "Showing 7 of 24 recipes". Add Gin: the seven gin drinks join them
("Showing 14 of 24 recipes"). Clear filters: all 24 are back and the line is gone.

**Acceptance Scenarios**:

1. **Given** the shipped catalog, **When** the person opens the spirit choices, **Then** they see
   Absinthe, Brandy, Gin, Rum, Tequila and mezcal, Vodka and Whiskey, in that order, and not
   Cachaça, which no recipe uses.
2. **Given** Whiskey chosen, **When** the list shows, **Then** it lists exactly the recipes with a
   line naming a whiskey, inside 004's groups and order, with empty groups hidden.
3. **Given** Whiskey and Gin chosen, **When** the list shows, **Then** it lists recipes with either.
4. **Given** Absinthe chosen, **When** the list shows, **Then** the Sazerac is listed, though its
   absinthe is only a rinse beside rye.
5. **Given** Whiskey chosen, **When** the person also turns on the favorites filter, **Then** only
   favorites with a whiskey are listed.
6. **Given** any filter on, **When** the list shows, **Then** it reads "Showing <n> of 24 recipes"
   with a Clear filters control; pressing it turns every filter off and empties the search.
7. **Given** filters that leave nothing to list and at least one favorite (or the favorites filter
   off), **When** the list shows, **Then** it says "No matches" with Clear filters, and "Worth
   buying next" and any pantry notice still show above it.
8. **Given** Whiskey chosen, **When** the person opens a recipe and comes back, or visits
   Ingredients and comes back, **Then** Whiskey is still chosen; **When** the app is closed and
   reopened, **Then** no filter is on.

---

### User Story 2 - Show me drinks with these ingredients (Priority: P2)

A person picks one or more ingredients (an open bottle of Campari, the lime and mint they bought
for something else) and sees the drinks that use them.

**Why this priority**: The issue asks for it by name. It needs a way to pick from every
ingredient the recipes use (47 today, more after #50), which is a larger control than the spirit
choices, so it comes second and reuses US1's count, clear control and empty state.

**Independent Test**: Choose Lime juice and Simple syrup. The list shows the Daiquiri, Mojito and
Gimlet, with "Showing 3 of 24 recipes". Remove Simple syrup: the eight drinks with lime juice show.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person opens the ingredient choices, **Then** they see
   the 47 ingredients the shipped recipes use, in sections by category (Spirit, Liqueur, Mixer,
   Juice, Syrup, Bitters, Garnish, Other; empty sections hidden), each section in name order.
2. **Given** the ingredient choices open, **When** the person types `lim`, **Then** only Lime and
   Lime juice are shown, and anything already chosen stays chosen.
3. **Given** Mint chosen, **When** the list shows, **Then** it lists the Mojito and the Mai Tai,
   whose mint is an optional garnish.
4. **Given** Lime juice and Mint chosen, **When** the list shows, **Then** it lists only the Mojito
   and the Mai Tai, which use both.
5. **Given** the ingredient choices open over the list, **When** the person chooses or removes an
   ingredient, **Then** the list behind changes at once.
6. **Given** ingredients chosen, **When** the choices are closed and opened again, **Then** the
   same ingredients are chosen and the choices' search field is empty.

---

### User Story 3 - Find a drink by typing (Priority: P3)

A person types part of a drink's name ("negr") or of an ingredient ("campari") and the list
narrows as they type.

**Why this priority**: 001 left search out because 24 drinks fit on a few screens; #50 grows the
catalog to 90. It is the quickest way to a drink whose name the person knows, but the spirit and
ingredient filters already answer "what can I make with X", so it is last and can be cut.

**Independent Test**: Type `rye`. The list shows the Manhattan and the Sazerac with "Showing 2 of
24 recipes". Clear the text: all 24 are back.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person types `NEGR`, **Then** the Negroni is listed;
   case and accents are ignored as in the ingredient list's search.
2. **Given** the text `campari`, **When** the list shows, **Then** the Negroni and the Boulevardier
   are listed, because Campari is one of their ingredients.
3. **Given** the text `gin`, **When** the list shows, **Then** drinks with ginger beer or ginger
   syrup are listed beside the gin drinks, because search matches anywhere in a name.
4. **Given** search text and Whiskey chosen, **When** the list shows, **Then** only recipes
   satisfying both are listed.
5. **Given** only spaces typed, **When** the list shows, **Then** nothing is hidden and no
   narrowing line shows.

---

### Edge Cases

- **A spirit the catalog gives no kind** (only possible in a catalog that skips the build check):
  it is a kind of its own, named after itself, and only its own recipes are listed under it.
- **Two spellings of one kind** (`Rum`, `rum `): one choice, shown with the first spelling.
- **The pantry hasn't been read yet** (004's ungrouped list): filters narrow the ungrouped list in
  catalog order; the count and empty state behave the same.
- **Favorites filter on and the person has no favorites at all**: 008's "No favorites yet" note,
  whatever else is chosen, because adding a favorite is the way out.
- **Favorites filter on, favorites exist, but none of the chosen kind**: "No matches".
- **Filters hide the recipe whose detail is open**: beside the list, the detail closes; as a screen
  of its own, it stays open and the recipe is missing from the list on the way back. Folding or
  resizing afterwards never clears a selection by itself (001 FR-011).
- **Typing while a recipe is open beside the list**: each keystroke that hides it closes it, as
  any other filter change does.
- **A recipe with two spirits of different kinds** (the Sazerac's rye and absinthe): listed under
  either kind.
- **The ingredient choices' search matches nothing**: the choices say no ingredient matches that
  search; the recipe list behind is unchanged.
- **The catalog is loading, empty or unreadable**: no filter controls show, as with the favorites
  filter today, and nothing changes in those states.
- **A favorite that the person removes while the favorites filter and another filter are on**:
  it leaves the list as 008 says; the count changes and is announced.

## Requirements *(mandatory)*

### Functional Requirements

**Catalog data**

- **FR-001**: The recipe list MUST offer three kinds of filter, favorites (008), spirit and
  ingredients, and a text search (US3). Nothing else.
- **FR-002**: An ingredient in the bundled catalog MAY carry a `family`, the name of its kind of
  spirit, as `contracts/catalog-family.md` defines, in a catalog format version bump applied to
  both platforms' copies, decoders and fixtures in one change. A missing, `null`, blank or
  non-string `family` MUST mean none and MUST NOT skip the ingredient. The shipped catalog MUST
  give every `spirit` ingredient the family in research R2, and a build-time check MUST fail if a
  shipped spirit has none.

**Spirit filter (US1)**

- **FR-003**: The spirit choices MUST be the families of `spirit` ingredients that at least one
  line of a loaded recipe names. A spirit with no family MUST be a family of its own, named after
  the ingredient. Families MUST be equal exactly when their names are equal after 002's
  normalisation (`002 contracts/filtering.md`); a family MUST be shown with the name as written
  on the first ingredient, in catalog order, that carries it; choices MUST be ordered by
  normalised name. No family or display name may be written into either app's code.
- **FR-004**: With one or more families chosen, a recipe MUST pass the spirit filter when any of
  its lines, optional or not, names a `spirit` ingredient whose family is chosen. With none
  chosen, every recipe passes.

**Ingredient filter (US2)**

- **FR-005**: The ingredient choices MUST list every ingredient that at least one line of a loaded
  recipe names, in sections by category in 002's category order, each section ordered by
  normalised name, with empty sections hidden. A search field in the choices MUST narrow them by
  002's matching (substring of the normalised name); a narrowed-out choice MUST stay chosen.
- **FR-006**: With one or more ingredients chosen, a recipe MUST pass the ingredient filter when,
  for every chosen ingredient, at least one of its lines (optional or not) names it. With none
  chosen, every recipe passes.
- **FR-007**: Choosing or removing an ingredient MUST change the recipe list at once. Whether the
  choices are open, and their search text, MUST be screen state; the search text MUST be empty
  each time they open; closing them MUST keep what is chosen.

**Search (US3)**

- **FR-008**: A recipe MUST pass the search when the normalised search text is contained in its
  normalised name or in the normalised name of an ingredient on any of its lines (002's
  normalisation and containment rule). Text that normalises to empty MUST hide nothing and MUST
  NOT count as a filter being on.

**How filters combine and show**

- **FR-009**: A recipe MUST be listed only if it passes every filter that is on: the search, the
  favorites filter (008 FR-016), the spirit filter and the ingredient filter. With none on, every
  loaded recipe is listed.
- **FR-010**: Filters MUST narrow 004's groups without reordering them, hiding empty groups,
  headers included (004 FR-011, FR-012). Before the pantry has been read they MUST narrow the
  ungrouped list in catalog order (004 FR-015).
- **FR-011**: Filters MUST NOT change match results or next-bottle suggestions, which stay
  computed over the whole catalog (extends 008 FR-018). "Worth buying next", the empty-pantry note
  and the pantry notices MUST show as they do with no filter.
- **FR-012**: Every filter MUST be off and the search empty when the app starts. Filters MUST NOT
  be saved. They MUST be kept when the person opens a recipe and returns, and when they switch to
  the Ingredients destination and back, for as long as the app runs.
- **FR-013**: While any filter is on (favorites included) or the search is not empty after
  normalisation, the list MUST show `Showing <n> of <total> recipes`, where `<n>` is the number
  of recipes listed and `<total>` the number loaded, with a `Clear filters` control
  (`contracts/copy.md`). The line MUST be announced to assistive technology when it first shows
  and whenever `<n>` changes while it shows; it MUST NOT show or be announced with nothing on.
- **FR-014**: `Clear filters` MUST turn off the favorites filter, remove every chosen family and
  ingredient, and empty the search, in one action.
- **FR-015**: When nothing is listed: if the favorites filter is on and no loaded recipe is a
  favorite, the list MUST show 008's empty favorites note (008 FR-017), unchanged; otherwise it
  MUST show the `No matches` empty state in `contracts/copy.md`, with `Clear filters`, announced
  when it appears. Either stands where the recipes would be, below anything FR-011 keeps.
- **FR-016**: When a change to any filter or the search stops listing the selected recipe, the
  selection MUST clear if the detail is beside the list and MUST stay if the detail is a screen of
  its own (extends 008 FR-016 and O7). Clearing filters MUST NOT restore a cleared selection. A
  change of window size or posture MUST NOT clear a selection (001 FR-011).

**Accessibility, layout and parity**

- **FR-017**: Every control MUST have an accessible name and expose its state in words, strings
  in `contracts/copy.md`: each family and each ingredient choice is selected or not; the
  Ingredients control, and a Spirit control that holds the family choices behind it (iOS's menu),
  say `<n> selected` or `None selected` (where the family choices are on screen themselves, as
  Android's chips are, each speaks its own state and the `Spirit` label groups them); the search
  fields are named by their placeholder; the ingredient choices can be closed by a `Done` control as well as by the
  platform's dismiss gesture.
- **FR-018**: At the largest text size each platform supports, every control MUST stay operable
  and the recipes MUST stay reachable; on Android the area above the list MUST take at most 40% of
  the height and scroll inside it (as 002's ingredient list does).
- **FR-019**: The controls MUST belong to the recipe list, at compact and expanded widths; where
  the list and the detail show side by side (#7), they stay with the list. No row of the
  ingredient choices may render beneath a hinge division or a hardware occlusion: when a
  separating vertical fold crosses them, they keep to the leading side of it.
- **FR-020**: Both platforms MUST pass every case of the shared fixture
  `specs/contracts/fixtures/recipe-filter-cases.json` (`contracts/recipe-filtering.md`), including
  a run with the process locale forced to Turkish, and a build-time check MUST fail if a case has
  no test on either platform.
- **FR-021**: The new states MUST have named screenshot scenarios (`contracts/scenarios-v4.md`):
  `recipe-list-spirit` and `recipe-list-ingredient-picker` at both sizes, and
  `recipe-list-ingredients`, `recipe-list-search` and `recipe-list-filters-empty` at compact.
  Every existing `recipe-list` scenario MUST be re-rendered, because the controls change.

### Key Entities

- **Family (kind of spirit)**: a name on a catalog ingredient (`family`), compared after
  normalisation. Derived from the catalog; never stored by the app.
- **Spirit choice**: one family that a loaded recipe's spirit uses, with its shown name and the
  ingredient ids in it.
- **Ingredient choice**: one ingredient that a loaded recipe uses, in its category's section.
- **Recipe filter criteria**: search text, chosen families, chosen ingredient ids. Screen state,
  beside 008's favorites filter flag, which keeps its place.
- **Ingredient picker state**: open or closed, and its own search text. Screen state.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: From the whole list, a person can narrow to one kind of spirit in two taps or fewer
  (one on Android), and get back to the whole list in one.
- **SC-002**: Both platforms list the same recipes, in the same order, for every case of the
  shared fixture, in the default locale and in Turkish.
- **SC-003**: A kind of spirit or an ingredient added to the catalog appears as a choice with no
  code change, proven by a fixture case whose family no code names.
- **SC-004**: Every state FR-021 names has committed screenshots on both platforms, at the sizes it
  lists.
- **SC-005**: With a 90-recipe catalog, the list reflects a filter change within the same frame;
  the state layer narrows the list in one pass over the recipes, with no work proportional to
  anything larger.
- **SC-006**: With VoiceOver and TalkBack, every filter control, every choice and the narrowing
  line are announced in words, with their state.

## Assumptions

- Copy is English only, so family names are written once in the catalog, in English.
- The bundled catalog is the only source of recipes. User-authored recipes (#64) will need their
  ingredients to carry a family the same way.
- Favorites, their store and the favorites filter's place in state are 008's and don't change,
  except that the filter now also shows the narrowing line (A8) and, on Android, sits in the new
  chip row (A13).
- Recipe names, counts and orders in the scenarios above are those of today's 24-recipe catalog.
  If #50's 90-drink catalog is on `main` first, the rules stand and the quickstart recomputes the
  examples.
- #7's two panes are not on `main`; until they are, no layout puts the detail beside the list, so
  FR-016's "beside" half has nothing to act on.

## Dependencies

- **Catalog format version**: `main` is at v3; #84 (PR #87) moves it to v4 and #50 (PR #55) may
  move it again. The `family` field takes the next version after whatever `main` has when this
  feature's catalog part is built (`contracts/catalog-family.md`). If #50 is built first, its
  converter writes the families; if this is built first, #50 inherits the field.
- **`scenarios.json` version**: at 3 on `main`. Any other feature that adds a scenario key first
  (#82's quantity, #7) takes 4, and this one takes the next.
- **#7 (PR #24)**: the side-by-side half of FR-016 needs it.

## Out of Scope

- Filtering by ingredient category, by match group ("can make now"), or by what the person owns;
  004's groups already put what they can make first.
- Sorting the list, or ranking search results.
- Counts beside choices, or choices that shrink as other filters narrow the list.
- Remembering filters between launches, or saved filter sets.
- Searching descriptors or steps.
- Families for liqueurs (amaro, vermouth); the format allows a family on any ingredient, but only
  spirits' families are offered.
- Either-or lines ("bourbon or rye", 010 A3): a recipe is listed by the ingredient its line names.
