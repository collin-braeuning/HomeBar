# Feature Specification: A New Look for Every Screen

**Feature Branch**: `146-visual-design-spec`

**Created**: 2026-12-28

**Status**: Draft

**Input**: Issue #14: the app has a solid data foundation, but the UI is unappealing. Give both apps one
design, native to each platform, in light and dark. Collin chose "Layout 4: Tinted header" on
2026-12-27 after comparing five layouts, and reviewed its screens before this was written.

**Replaces**: 003 platform UI components (closed drafts #18 and #27, never merged), which kept system colors and restyled three components. What carries over is
in [decisions.md](./decisions.md).

**Design**: [contracts/look.md](./contracts/look.md) defines a drink's look: its glass, garnish and color.
[contracts/design.md](./contracts/design.md) holds the components and how they behave. Neither fixes a
color, because colors will change. The values to start from are in
[design/starting-values/](./design/starting-values), and the screens they come from are in
[design/](./design/README.md) as HTML, 46 per platform, light and dark.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [recipes](../areas/recipes.md) | REC-002 to REC-005, REC-007 to REC-010, REC-012 to REC-017, REC-019 to REC-026, REC-031 to REC-058, REC-067 to REC-073 | Changes REC-001 (what loading looks like), REC-011 (suggestions are tiles, not always rows) and REC-018 (the card gains a drawing) | The drink's color and drawing on cards, on the recipe screen and in messages; what gives way at accessibility text sizes |
| [pantry](../areas/pantry.md) | PAN-001 to PAN-012, PAN-014 to PAN-036, PAN-041, PAN-043 to PAN-046 | Changes PAN-013 (loading), PAN-037 to PAN-040, PAN-042 and PAN-065 (columns and spacing) | Category color on every tile, fuller when owned |
| [catalog-format](../areas/catalog-format.md) | CAT-004, CAT-007, CAT-008, CAT-012, CAT-016 to CAT-022 | Changes CAT-005, CAT-006 and CAT-032 (the next format version), CAT-052 and CAT-053 (the looks join the data files and the checks) | An optional `look` on a recipe, and a build check that every shipped recipe has one |
| [app-shell](../areas/app-shell.md) | SHL-018, SHL-021 to SHL-026, SHL-029 to SHL-036 | Changes SHL-027 (280 stops being the ingredient tile's minimum and stays the recipe screen's) | Both platforms use the app's own fixed colors |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | SCI-001 to SCI-005, SCI-017 to SCI-023, SCI-025, SCI-026, SCI-028 to SCI-037 | Changes SCI-007, SCI-010, SCI-014, SCI-015, SCI-024 and SCI-027 (an `appearance` key, scenario file version 5, images that aren't always light) | Dark images; every image retaken |

No string is added, changed or removed, with one exception: `Clear text`, the label of the clear button in
Android's search field (FR-030).

## Clarifications

### Session 2026-12-27, while the design was reviewed

- Q: Must the app support light and dark? → A: Yes, so no design may be dark first (Collin).
- Q: Should a drink's color fill the page? → A: No. A colored header, with a light touch on the cards
  (Collin).
- Q: May size show whether a drink can be made? → A: No (Collin).
- Q: How are ingredients written on a card? → A: One to a line (Collin).
- Q: How many columns of ingredients does a phone show? → A: Two, on both platforms (Collin).
- Q: What does the iPad show? → A: The same tiles (Collin).
- Q: How do owned and not owned ingredients differ? → A: Same shape and corners, the category color on
  both, lighter when not owned, plus the check (Collin).
- Q: Where is `Owned only` among Android's filter chips? → A: First, before the categories, as the design draws
  it (Collin).
- Q: Does the search field have a clear button? → A: Yes, on both platforms, so that searching and filtering
  stay separate. iOS has the system's; Android gains one labelled `Clear text` (Collin).

### Session 2026-12-28, after the draft opened

- Q: Are a drink's colors names or values? → A: Hex values (Collin).
- Q: Does every drink's glass match the IBA's? → A: Every shipped drink has one, checked against its steps
  and, for the unclear ones, the IBA's own page. [decisions.md](./decisions.md#glasses-that-needed-a-choice)
  lists those that needed a choice.

### Session 2026-12-28, review of the draft

- Q: Does the spec fix the colors? → A: No. It defines how a drink's look is structured. Specific colors
  can change (Collin).
- Q: Are the glasses and garnishes part of the spec? → A: Yes. Creating a recipe (017) will likely need
  the same values (Collin).
- Q: How is the work divided? → A: In phases that each reach both platforms and leave the app looking
  finished, not by spec, iOS and Android (Collin). [plan.md](./plan.md#delivery) lists them.
- Q: While Android's ingredients load, do the search field and filter chips show? → A: Yes, but they can't
  be used yet, so the tiles don't move down when they arrive (O21).

### Session 2026-12-28, after the plan

- Q: Does Android stop using colors from the person's wallpaper? → A: Yes. It always uses HomeBar's own
  colors, with no setting to change that (Collin).
- Q: Can people search the ingredients while they load? → A: Whatever is easiest to build, because it is rare
  (Collin). So the iPhone's search keeps working, as it does today, and Android's search and chips show but
  are disabled.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Recognize a drink by its look (Priority: P1)

A person scrolls the recipe list. Each card carries its drink's color and a drawing of the drink in its
own glass, so the Negroni and the Dry Martini look different before a word is read.

**Why this priority**: The recipe list is the first screen, and today every card looks the same.

**Independent Test**: Open the recipe list with the shipped catalog on each platform and see all 90
drinks with the glass, garnish and color the catalog gives them, and the same words as before.

**Acceptance Scenarios**:

1. **Given** the shipped catalog, **When** the recipe list shows, **Then** every card shows its drink's
   color and a drawing with its glass and garnish.
2. **Given** a card, **When** a screen reader reaches it, **Then** it reads exactly what it reads today,
   and the drawing isn't a stop.
3. **Given** a drink the person can make and one they can't, **When** both cards are on screen, **Then**
   their size, layout and color strength follow the same rules.
4. **Given** the same drink on iOS and Android, **Then** it has the same glass, colors and garnish,
   and each platform draws its card its own way.
5. **Given** a recipe with no `look`, **Then** it shows the default look, with no gap and no error.

---

### User Story 2 - A recipe that opens in its own color (Priority: P1)

A person taps a drink. The recipe opens under a header in that drink's color, with the drawing large
beside the name. The ingredients and steps sit below on a plain page, easy to read.

**Why this priority**: The colored header is what Collin chose this layout for.

**Independent Test**: Open the Dry Martini and the Old Fashioned on a phone, a foldable and a tablet, in
light and dark, and compare each with its screen in `design/`.

**Acceptance Scenarios**:

1. **Given** a recipe, **When** it opens, **Then** the name, descriptor and match status sit in a header
   in the drink's color, and everything after them sits on the plain page.
2. **Given** a recipe with owned and missing ingredients, **Then** every ingredient row has the same
   shape, corners and text, an owned row has the fuller fill and a filled check, and a missing row has
   the lighter fill and an empty ring.
3. **Given** a recipe beside the list, **When** another drink is selected, **Then** the header, rows,
   controls and step numbers all change to that drink's color together.
4. **Given** the owned set hasn't been read, **Then** no row has a check, a ring or the owned fill.

---

### User Story 3 - See what's in the bar at a glance (Priority: P1)

A person opens Ingredients and sees two columns of tiles on a phone. Each tile carries its category's
color. The ones they own are fuller and have a check.

**Why this priority**: Marking ingredients is what makes every other screen useful, and two columns
show more of the list at once.

**Independent Test**: With some ingredients owned, open Ingredients on a phone, a foldable and a tablet
and pick out the owned ones, in color and in greyscale.

**Acceptance Scenarios**:

1. **Given** a phone in portrait at the default text size, **Then** ingredients show in two columns.
2. **Given** an owned and a not owned ingredient of one category, **Then** their tiles differ only in how
   full the category color is and in the check.
3. **Given** a tile, **When** the person taps anywhere on it, **Then** its fill and check change at once
   and nothing else on the screen moves.
4. **Given** an accessibility text size on a phone, **Then** the tiles are in one column and no name is
   cut off.

---

### User Story 4 - A calm screen while waiting, and when there is nothing to show (Priority: P2)

While the catalog loads, a person sees placeholders where the content will be. When a list is empty,
broken or filtered to nothing, the message has a small drawing in the same style.

**Why this priority**: These states are short or rare, but a spinner and plain text would look like a
different app.

**Independent Test**: Bring up the loading, empty, error, no-matches, empty-bar and no-favorites states
and compare each with its screen in `design/`.

**Acceptance Scenarios**:

1. **Given** the ingredients are loading, **When** they arrive, **Then** each tile replaces a placeholder
   of the same size in the same place.
2. **Given** a screen reader, **When** a list is loading, **Then** it hears the loading label once and
   can't land on a placeholder.
3. **Given** no matches or an empty bar, **Then** `Clear filters` shows under the message on both
   platforms ([#202](https://github.com/collin-braeuning/HomeBar/issues/202)).

---

### User Story 5 - The same app in the dark (Priority: P2)

A person with dark mode on sees the same layout with deep versions of the same colors.

**Why this priority**: Collin made light and dark a condition of the design.

**Independent Test**: Switch the system appearance with each screen open and see every color change and
nothing move.

**Acceptance Scenarios**:

1. **Given** any screen, **When** the system turns dark, **Then** its colors change and its text, order
   and layout don't.
2. **Given** either appearance, **Then** every text and state mark meets the contrast in FR-022.

### Edge Cases

- **A long name**: "Worcestershire sauce", the widest ingredient name, may not fit an iPhone tile on
  one line. It wraps, and its row of tiles grows to match.
- **A very narrow window**: under 296 of content width the ingredients are in one column.
- **A person's own recipe** (017, not built): it shows the default look until 017 lets a person choose one.
- **Increased contrast**: every color already meets FR-022, so no third palette is added.
- **A very dark, very pale or grey drink**: its shades still meet FR-022.
- **Greyscale**: the check and ring still tell owned from not owned.
- **Pantry can't be read**: the notice keeps its words and sits in the error color with a warning mark.
- **The favorites filter or a category is on**: its control is filled in ink, on both platforms.
- **A hinge**: the recipe header follows the pane or column it is in, so neither its text nor its drawing
  crosses one (SHL-025). On the ingredients, the title, the search, the filters and the full-screen messages
  stay clear of it too.

## Requirements *(mandatory)*

### Functional Requirements

**The drink's look**

- **FR-001**: The catalog format MUST gain an optional `look` on a recipe, with the fields and lists in
  [look.md](./contracts/look.md): a `glass`, an optional `garnish` and one `color`. This is a new format
  version, applied to both platforms together (CAT-007).
- **FR-002**: `color` MUST be a hex value, `#` and six digits, never a name. Both platforms MUST work out
  the same shades from it, and the shades of any color MUST meet the contrast in FR-022. Both MUST pass
  one shared fixture for this.
- **FR-003**: A `look` that isn't an object, lacks `glass` or `color`, has a glass or garnish outside its
  list, or has a color that isn't a hex value MUST skip the recipe with the fault's path, like any other
  recipe fault. An absent `look` or `garnish` isn't a fault.
- **FR-004**: Every shipped recipe MUST have a look. A build check MUST fail when one is missing or breaks
  FR-003. The check reads only the catalog, never this folder. It MUST also fail on a key in `looks.json`
  that a look doesn't have, so a misspelt one isn't dropped quietly.
- **FR-005**: A recipe with no `look` MUST show the default look in [look.md](./contracts/look.md).
- **FR-006**: The drink's drawing MUST show on its card and in its recipe's header, MUST show the look's
  glass and garnish, and MUST be hidden from assistive technology. It MUST be put together from one drawing
  per glass and one per garnish, placed by values that belong to the glass, so that any pair works. Nothing
  MAY be drawn or coded for one pair.

**Recipe list**

- **FR-007**: A card MUST use its drink's color for its background and text and keep the content, order
  and spoken label REC-018 to REC-020 give it, with each ingredient on its own line.
- **FR-008**: Nothing about a card's size, layout or color strength MAY depend on whether the drink can be
  made. Only its group and its near-miss text say so.
- **FR-009**: Each "Worth buying next" suggestion MUST show in its ingredient's category color with the
  category's icon.

**Recipe screen**

- **FR-010**: The name, descriptor and match status MUST sit in a header in the drink's color. Everything
  after them MUST sit on the plain page, in the order REC-031 gives.
- **FR-011**: The way back and the favorite MUST stay on screen while the recipe scrolls, where the
  platform's bar shows them today.
- **FR-012**: Every ingredient row MUST have the same shape, corners, text and spacing. Once the owned set
  has been read, an owned row has the fuller fill and a filled check, and a missing row the lighter fill
  and an empty ring. Until then every row has the lighter fill and no mark.
- **FR-013**: The unit control, the quantity control and the step numbers MUST use the drink's color. The
  quantity buttons MUST keep the size REC-048 gives them, though the screens draw them smaller.

**Ingredients**

- **FR-014**: Every ingredient tile MUST show its category's icon and color, its name and its category.
  Owned and not owned MUST share the same icon, text, size and corners, and differ only in the fill, which
  is lighter when not owned, and the check.
- **FR-015**: With no fold that splits columns, the tile count per row MUST be: one below 296 of content
  width; otherwise `max(2, floor((width + 8) / (240 + 8)))`. The space between tiles is 8, so 400
  gives 2, 600 gives 2, 900 gives 3, 1200 gives 4 and 1333 gives 5. At an
  accessibility text size (iOS's accessibility sizes, Android's font scale of 1.5 or more) it MUST be half
  that, rounded down and never under one.
- **FR-016**: Beside a fold that splits columns, each side MUST follow FR-015 with its own width, except
  that a side narrower than 240 has none. When neither side has a column, the fold is ignored and FR-015
  applies to the full width, as today (PAN-042). Both platforms MUST pass one shared fixture for FR-015 and this.
- **FR-029**: On Android, `Owned only` MUST be the first chip of the filter row, before the categories, and
  MUST stay outside the category group (PAN-029).
- **FR-030**: While the ingredient search field has any text, spaces included, it MUST offer a control that
  clears it, and with no text it MUST have none. It MUST empty the search term only, leaving the categories
  and `Owned only` as they are, and the field MUST keep focus, except that on iPad tapping the control MAY
  also close the search. Assistive technology MUST reach it: by the
  label `Clear text` on Android, and on iOS by the system search field's own button and label (PAN-070).

**Loading and messages**

- **FR-017**: While the catalog loads, each list MUST show placeholders in place of its spinner. An
  ingredient placeholder MUST have the size and position of the tile that replaces it, with bars as tall
  as the text they stand for. The loading labels don't change, and no placeholder is a stop for assistive
  technology.
- **FR-018**: While the ingredients load, the search field MUST show on both platforms, and on Android the
  filter chips too. On iOS it MUST accept text, which narrows the list when it arrives. On Android the search
  and the chips MUST be disabled until the catalog has loaded.
- **FR-019**: Every full-screen message and the prompt beside the list MUST show one decorative drawing
  above its heading, and keep its copy and announcement. An error's drawing MUST include a warning mark.
- **FR-020**: `Clear filters` MUST be visible and reachable under the no-matches and empty-bar messages on
  both platforms, at every text size.

**Color, text size and motion**

- **FR-021**: Both platforms MUST use the app's own colors in light and dark. Android stops taking its
  colors from the wallpaper, with no setting to bring them back, and iOS's copper accent goes.
- **FR-022**: In light and dark, text MUST have at least 4.5 to 1 contrast with what is behind it, and
  checks, rings, outlines and icons that carry meaning at least 3 to 1. A test on each platform MUST check
  every pair in [design.md](./contracts/design.md#contrast).
- **FR-023**: No state MAY be told by color alone.
- **FR-024**: A drink's shades MUST come from its look, and all other colors, garnish colors included,
  type, spacing and corners from one definition per platform. A component has no literal of its own.
- **FR-025**: At an accessibility text size the drawings MUST give way to the words: a card drops its
  drawing, the recipe header drops its drawing too, and the "Worth buying next"
  suggestions stack. Nothing is cut off.
- **FR-026**: Each platform MUST keep its own bars, controls, shapes and icons (constitution, Principle
  III). The two share the drinks' looks, not their chrome.
- **FR-027**: No animation is added beyond each platform's own press and selection feedback, and none runs
  when the system asks for less motion.

**Evidence**

- **FR-028**: The screenshot scenarios MUST be able to ask for dark, and MUST show the matched recipe list,
  the matched recipe and the marked ingredient list in dark at both sizes on both platforms.

### Key Entities

- **Look**: how a drink is drawn. A glass, a garnish or none, and a color. Belongs to a recipe.
- **Shades**: what each app works out from a look's color for the card, header, text, marks and rows, in
  light and in dark, and for the drawing's ice and stem. Never stored.
- **Category color**: one per ingredient category, with values for the icon, an owned tile and a not owned
  tile, in light and in dark.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All 90 drinks show their own look on both platforms, and none shows the default.
- **SC-002**: On the phone sizes the screenshots use, at the default text size, 10 whole ingredients show
  at once on iPhone and 12 on Android.
- **SC-003**: No spoken label, announcement or visible string changes, shown by the existing copy and
  accessibility tests passing as they are. The exceptions are `Clear text` on Android (FR-030) and the
  title `Recipes` on Android's recipe list (REC-079), which shows an existing string.
- **SC-004**: Every pair in the contrast table passes in light and dark on both platforms.
- **SC-005**: When the ingredients finish loading, no tile is more than one pixel from its placeholder.
- **SC-006**: At the largest text size, no text is cut off and every control can be used, on every screen.
- **SC-007**: In a greyscale copy of the marked ingredient list, a person can point to every owned
  ingredient.
- **SC-008**: Shown both apps with the text hidden, a person can say which is iOS and which is Android.

## Assumptions

- The screens in [design/](./design/README.md) show the intended look. Where a screen and this spec
  disagree, this spec wins, and the difference is raised in the pull request.
- The colors, sizes and corners in `design/starting-values/` are where the build starts. Changing one that
  still passes FR-022 needs no spec change.
- Once built, the catalog holds the drinks' looks and each app's token file holds everything else. The
  lasting rules in `contracts/` move into the area specs, the look into catalog-format, because this
  folder isn't kept up to date after it merges.
- 017 is a separate draft. It can add a look to a person's recipe with the fields in
  [look.md](./contracts/look.md). This feature doesn't change 017.
- Glasses follow each recipe's own steps, and garnishes its own ingredients. Where the steps offer two
  glasses, one was picked.
- Loading on a foldable or a tablet, and ingredients on a foldable, aren't drawn. They follow FR-015 to
  FR-017.
- The 015 draft also plans new catalog and scenario file versions. Whichever lands second takes the next
  number.
- The app stays English only. Layouts still use leading and trailing, never left and right.

## Out of Scope

- Any new screen, feature, string or change to what a tap does, except the clear button in Android's search
  field and its label `Clear text` (FR-030), and the title on Android's recipe list (REC-079).
- A typeface of the app's own, photographs, an app icon or a launch screen.
- A setting for color or appearance.
- Choosing a look for a person's own recipe, which 017 can add.
- A glass or garnish of a person's own. They would choose from the lists.
- The recipe list filters in the 015 draft, which will use these controls when they are built.
