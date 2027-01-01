# Recipe list and recipe screen

**Area**: `recipes` · **Rule prefix**: `REC`
**Covers**: The recipe list and its cards, its filters and the filter sheet, and the notes about the pantry; the recipe screen with its lines, controls, columns and source line; selection; and the recipe preferences store that keeps favorites and the chosen unit.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the recipe list and the recipe screen do now. It is the source of truth
for this part of the app (constitution, Principle I): where a feature folder and this document
disagree, this document is current. The feature folders it names are the record of each change and
explain why a rule is what it is.

## Scope

In this area:

- The recipe list: its loading, empty and error states, its order before and after the pantry has
  been read, group headers, the "Worth buying next" section, the cards and what each says and
  speaks, the heart on each card, the filters, their sheet and what the list says when they leave nothing, the notes about the
  pantry, and where the list sits when its groups arrive.
- Selection: which recipe is open and how the person gets there and back.
- Two panes: when the list and a recipe show side by side, the prompt, the selected card, the hinge
  between them, and where a screen reader goes.
- The recipe screen: name, descriptor, match status, ingredient lines with ownership and the
  `(Optional)` label, the unit control, the quantity control, the favorite, steps, the source line
  and its link, one or two columns and the hinge split, and the reading order for VoiceOver and
  TalkBack.
- The recipe preferences store: favorites and the chosen unit, their records, the expectation rows
  F1 to F7, U1 to U7 and B1 to B8, and what the screens show when a save fails.

Owned elsewhere (this area links to them and does not restate them):

- How an amount is written, spoken, converted to oz or parts, multiplied by the quantity and made
  plural; which lines are volume lines (`hasVolume`) and which have an amount (`hasAmount`); the
  line text `[measure] [name] [preparation]`: [units](./units.md).
- Which lines are required or optional, how a recipe's tier and group are computed, the order
  inside each group, unlock scores and which bottles are suggested next:
  [matching](./matching.md).
- The catalog document: recipe fields, the `source` object and its `url` pattern, what the shipped
  catalog contains (every recipe's source, the A to Z order, steps that state no amounts), skipped
  entries and catalog-level failure: [catalog-format](./catalog-format.md).
- The two destinations, the one shared catalog load per process, how a hinge or occlusion is read,
  the minimum column width, diagnostics, and the user-data rules every store follows (identity,
  owner, timestamps, soft delete): [app-shell](./app-shell.md).
- The ingredient list and the pantry store whose owned set the recipe screens read:
  [pantry](./pantry.md).
- Screenshot scenarios for these screens and the checks that read this document:
  [screenshots-and-ci](./screenshots-and-ci.md).

## Rules

### Recipe list: loading, empty and error

- **REC-001** Until the shared catalog read has finished, the recipe list shows its loading
  state, exposed to assistive technology with the label `Loading recipes`. Once the read has
  finished, the list, entered or re-entered, shows its loaded, empty or error state at once and
  never its loading state again in that process. The list never reads the catalog or reports a
  catalog problem itself ([app-shell](./app-shell.md)). *(changed in 006)*
- **REC-002** A valid catalog with no recipes shows the empty state, with the empty heading and
  body in [Copy](#copy); it announces its announcement politely. It is never shown as the error
  state. *(changed in 001)*
- **REC-003** A catalog that cannot be read shows the error state, with the error heading and body
  in [Copy](#copy); it announces its announcement assertively, beginning `Error. `, so it is never
  heard as an empty catalog. A failed read is kept for the process: the list never retries it, and
  the error state has no retry control. *(changed in 006)*
- **REC-004** A recipe the catalog read skipped is absent from the list, and the person sees no
  error, notice or gap for it; every other recipe is listed. *(changed in 001)*
- **REC-005** Every full-screen state of the list (empty and error) can be scrolled when its
  content is taller than the window, at the largest text size and in a short landscape window. The
  loading state is exempt. *(changed in 001)*
- **REC-006** The search field and the Filter button are offered only while the list is in its loaded state.
  *(changed in 015)*
- **REC-067** Where a hinge that counts as a boundary ([SHL-023](./app-shell.md)) crosses the list's
  empty or error state, the whole state is laid out on one side of it: the wider side, or
  the leading side when they are equal. With no such hinge it has the full width. Both platforms
  choose the same side and width for every case in `fold-cases.json`. *(changed in 021)*
- **REC-087** The loading state shows placeholders for the buy suggestions and the cards, in the place the
  loaded list will have: its width with one pane, its column with two, clear of a hinge as the list is
  (REC-071). They are plain shapes that don't move or shimmer. The state is one element to assistive
  technology, its label (REC-001), and no placeholder is a stop. *(changed in 021)*
- **REC-086** The empty and error states, the notes for a list the filters leave empty (REC-025) and the
  prompt beside the list (REC-069) each show one drawing above their heading: a glass, a cracked glass with
  a warning mark ([SHL-057](./app-shell.md)), a heart for no favorites, a magnifying glass for no matches
  ([PAN-071](./pantry.md)) and three drinks. The drawing is decoration, so assistive
  technology skips it, and it is there at every text size. The three drinks take their colors as any
  drink does (CAT-066), and the prompt's pane has the panel color. *(changed in 015)*

### Recipe list: order, groups and notes

- **REC-007** Until the owned set has been read once, the list shows every listed recipe in
  catalog order, with no group headers and no near-miss text. It never shows every recipe as
  `Not yet` while the pantry loads. *(changed in 004)*
- **REC-008** Once the owned set has been read, the list shows the recipes in the four groups the
  match engine returns, in this order and with these headers: `Ready to make`,
  `One ingredient away`, `Two ingredients away`, `Not yet`. Each group lists its recipes in the
  engine's order, never re-sorted by the screen ([matching](./matching.md)). A group with no
  recipe to list is hidden, header included. *(changed in 004)*
- **REC-009** Each group header is exposed to assistive technology as a heading, in words.
  *(changed in 004)*
- **REC-010** Top to bottom, the loaded list shows: the pantry notice (REC-013, REC-014) when there
  is one; the empty pantry note (REC-012) when it applies; the "Worth buying next" section
  (REC-011) when the engine suggests anything; the groups, or the ungrouped recipes; and the note for
  nothing listed (REC-025) when it applies. *(changed in 015)*
- **REC-011** When the engine suggests next bottles, the list shows them above the groups under the
  heading `Worth buying next`: up to three suggestions in the engine's order, each one element
  giving the ingredient's catalog name and `Finishes 1 drink` or `Finishes <n> drinks` for the recipes it
  would make ready. With no suggestion the section, heading included, is hidden. The favorites
  filter never changes it. Two bottles can finish the same drink, when a line accepts either; the
  engine suggests only one of them ([matching](./matching.md), MAT-031). *(changed in 028)*
- **REC-076** The suggestions sit side by side when the list's content width (the list's width less
  16 at each edge) is at least 340, and stack as rows below that. Side by side, each is a third of
  that width less the gaps, however many there are, so one or two leave the rest empty. They also
  stack at an accessibility text size (REC-077). Each suggestion is filled
  with the `card` shade of its ingredient's color ([CAT-066](./catalog-format.md)) and shows its
  category's picture, colored as [PAN-076](./pantry.md) says. Where the picture has no shape behind it,
  it is near-black in light and the color's `strong` shade in dark. The picture is decoration, so
  assistive technology skips it. *(changed in 026)*
- **REC-012** When the owned set has been read and is empty, the list shows the note
  `Mark what you own on the Ingredients screen to see what you can make.` above the groups. Every
  recipe is still listed. *(changed in 004)*
- **REC-013** When the first read of the owned set fails, the list stays ungrouped (REC-007) and
  shows the notice `Couldn't read your bar, so drinks aren't grouped right now.`, announced
  assertively with its `Error. ` announcement. The notice carries a warning mark
  ([SHL-057](./app-shell.md)). The catalog stays usable. The next successful read groups the list
  and clears the notice. *(changed in 021)*
- **REC-014** When a later read of the owned set fails, the list keeps the groups from the last
  owned set it read and shows the notice
  `Couldn't refresh your bar, so these groups may be out of date.`, announced assertively with
  its `Error. ` announcement. The notice carries a warning mark ([SHL-057](./app-shell.md)). The
  next successful read updates the groups and clears the notice. *(changed in 021)*
- **REC-015** When the person marks or unmarks an ingredient anywhere in the app, the groups
  recompute at once, with no reload or restart. A selected recipe stays selected even if it moves
  to another group. *(changed in 004)*
- **REC-016** When something arrives above what the list is showing (the groups replacing the
  ungrouped list, a pantry notice, the recipes a filter brings back, or on Android the search field when the
  window becomes a short one, REC-096), a list that was at the top stays
  at the top, so what arrived is on screen. A list the person has scrolled keeps its place, except as
  REC-095 says. *(changed in 015)*
- **REC-017** When the person comes back to the list from a recipe, the list is at the scroll
  position they left it at. *(changed in 001)*
- **REC-079** On Android the recipe list has, in every state, the title `Recipes` (the destination's
  label, [app-shell](./app-shell.md#copy)) at the start of the bar that holds the Filter button,
  a heading to assistive technology. iOS's list has it as its navigation title, small where the
  system makes it so above the search field. Android's ingredient list has no title. *(changed in 015)*

### Recipe cards

- **REC-018** Each card shows the drawing of the recipe's look, its glass with its ice and every
  garnish
  ([CAT-061 to CAT-064, CAT-069 and CAT-070](./catalog-format.md)), and the recipe's name, its descriptor, the near-miss text when the card
  is in `One ingredient away` or `Two ingredients away`, and then every ingredient line of the
  recipe in catalog order, each on its own line, written in the person's chosen unit at a quantity
  of 1 ([units](./units.md)). A card's line names only the line's own ingredient, not the others it accepts
  (`1½ oz Bourbon`); the recipe screen names them all (REC-034). The drawing is decoration, so assistive technology skips it
  (REC-020). A card shows and speaks no brand (REC-089). It shows no source line, no ownership marks, no `(Optional)` label, no
  unit control and no quantity. *(changed in 028)*
- **REC-074** A card's background and text are its drink's shades, worked out from the look's color
  ([CAT-066 to CAT-068](./catalog-format.md)), in light and in dark. *(changed in 021)*
- **REC-075** Nothing about a card's size, layout or color strength depends on whether the drink can
  be made. Only its group and its near-miss text show that. *(changed in 021)*
- **REC-019** The near-miss text names what is missing by catalog name, in the engine's missing
  order, each need by its first choice alone: `Needs <name>` for one, `Needs <name> and <name2>` for two
  (`Needs Bourbon`, though a Rye whiskey would do). Cards in `Ready to make` and `Not yet`, and every card while the list is
  ungrouped, name nothing. *(changed in 028)*
- **REC-020** A card is one element to assistive technology, reading
  `<name>. <descriptor>. Ingredients: <list>.`, where `<list>` is the spoken text of each line
  ([units](./units.md)), naming what the card shows (REC-018), in catalog order, joined by the system's "and" list format, in the app's
  language and the device's region (US English `A, B, and C`, UK English `A, B and C`); on a
  near-miss card the label continues with a space and the near-miss text and a full stop
  (`... Needs Campari.`). Activating it opens the recipe. *(changed in 028)*
- **REC-021** Card text wraps at every text size up to the largest the platform supports; nothing
  is truncated and nothing has a fixed height. *(changed in 001)*
- **REC-077** At an accessibility text size (iOS's accessibility sizes, Android's font scale of 1.5
  or more) neither a card nor the recipe's header has a drawing, their words take the full width, and the "Worth buying next"
  suggestions stack one above another. *(changed in 021)*
- **REC-022** Every card carries a heart, drawn on the card but reachable by assistive technology
  as an element separate from the card, at least 44 by 44 points (iOS) or 48 by 48 dp (Android).
  Its label names the recipe: `Add <name> to favorites` or `Remove <name> from favorites`. Its
  state is also exposed as a state, not by the icon alone (iOS the selected trait; Android the
  state description `Favorite` or `Not a favorite`). Tapping it changes the favorite (REC-038) and
  does not open the recipe. *(changed in 008)*
- **REC-088** A card's heart is an outline in the drink's text shade. For a favorite it is filled in the
  drink's strong shade, with nothing behind it. *(changed in 024)*

### Filters

A drink **uses** an ingredient when any of its lines, optional or not, has it among its choices
([MAT-005](./matching.md)).

- **REC-023** The list offers the Filter button, labelled `Filter`, its state spoken as `None on` or
  `<n> on`, where `<n>` counts each chosen liquor and ingredient and one for Favorites, and not the list's
  search (REC-096). With any filter on
  it is filled with the text color and shows that number. Every filter is off when the app starts and is
  never saved. They last through opening a recipe, a visit to Ingredients, and a change of window or
  posture, as an open sheet does with its unapplied choices. *(changed in 015)*
- **REC-024** The list shows a drink only if it passes every filter that is on: Favorites, when the drink is
  a favorite; the liquors, when it uses a spirit of at least one chosen liquor
  ([CAT-076](./catalog-format.md)); and the ingredients, when it uses every chosen one, each checked by
  itself, so two that share a line both count. It must pass the search (REC-096) as well. Filters only narrow: the groups, their order and the order
  within them stay as they are, an empty group is hidden with its header, and the ungrouped list is narrowed
  the same way, in catalog order. Filters never change match results, near-miss text, the recipe screen's
  status line or the next-bottle suggestions, which are computed over the whole catalog. *(changed in 015)*
- **REC-025** With nothing to list, the list shows where the recipes would be, and announces: with the
  Favorites filter on and no loaded recipe a favorite, `No favorites yet` /
  `Tap the heart on a recipe to add it here.`; otherwise `No matches` /
  `No recipes match the current search and filters. Try clearing one.` with `Clear filters`. The pantry
  notice, the empty pantry note and "Worth buying next" stay above it. A saved favorite for a recipe the
  catalog does not contain counts as no favorite here. *(changed in 015)*
- **REC-026** When a change takes the open recipe off the list, it closes only if it shows beside the list:
  the selection clears, and turning the filter off does not bring it back. Pressing "Show" (REC-092) can be
  such a change, and so can typing in the search, or unfavoriting the open recipe while Favorites is on. A recipe the filters had
  already hidden stays open. With one pane the recipe always stays open, and is not in the list when the
  person goes back. *(changed in 015)*
- **REC-090** The Filter button opens one sheet: `Filters`, with `Cancel` and `Clear all`; a `Favorites`
  toggle; `Liquors`, the liquors of the ingredients loaded recipes use, by name
  ([PAN-022 to PAN-025](./pantry.md)), as small tiles each with a bottle and its name, up to five to a row;
  and `Ingredients`, one list by name of every ingredient a loaded recipe uses except those always owned
  ([CAT-074](./catalog-format.md)). Choices have no counts, and one choice does not shorten another. No
  liquor's name or color is written into either app. A tile is the pale card shade of its color, the
  stronger header shade when chosen, and always has a check mark when chosen
  ([PAN-067](./pantry.md), SHL-057). Each reads `<name>, liquor` or `<name>, ingredient`, with the
  platform's selected state. Ingredients have [PAN-065](./pantry.md)'s columns. Each section's heading says how
  its choices combine (REC-024), in the secondary text color after its name: `· any of these` for `Liquors`,
  `· all of these` for `Ingredients`. It is one heading to assistive technology, read `Liquors, any of these` or
  `Ingredients, all of these`. *(added in 015)*
- **REC-091** The sheet has a search field of its own over the ingredients, `Search ingredients`, comparing
  names by PAN-022 to PAN-025. It narrows only the ingredients, and a chosen one it hides stays chosen. When
  nothing matches, the section says `No matches` / `No ingredients match the current search.`, with no
  drawing. It is empty each time the sheet opens, and stays in reach while the ingredients scroll.
  While the person types in it, the sheet scrolls it to the top, so the keyboard doesn't cover what it finds.
  *(added in 015)*
- **REC-092** The sheet opens with the filters that are on, and its changes do not reach the list until the
  person presses the button that stays at its bottom, `Show <n> drinks` or `Show 1 drink`, where `<n>` is
  how many drinks the list will then hold, with its search counted. The number changes with every choice and with a favorite that
  changes meanwhile, is announced, and the button works at 0. Pressing it applies the choices and closes the
  sheet. `Cancel`, and the platform's own ways of dismissing a sheet, close it and drop them. `Clear all`
  turns Favorites off and removes every chosen liquor and ingredient, leaves the sheet open with its own
  search, and does not touch the list's. One exception, on Android: with the keyboard up and less than 240 of height left, the button and
  the top row step aside until it is hidden. *(added in 015)*
- **REC-093** Where the sheet's content is at least 800 wide, or a hinge that counts
  ([SHL-023](./app-shell.md)) crosses it and leaves 280 on each side, `Favorites` and `Liquors` are on the
  leading side and `Ingredients`, its search and the "Show" button on the trailing one. Otherwise they are
  in one column, on the wider side of such a hinge. On two sides, the "Ingredients" heading is level with
  the top row beside it. Nothing in the sheet lies under such a hinge or behind a cutout. A crease that runs
  across the screen splits nothing (SHL-023): the sheet scrolls over it, as the app's other screens do. Both
  platforms give every case in `filter-sheet-cases.json` the same sides and columns. *(added in 015)*
- **REC-094** While any filter is on, or the search has text that counts, `Showing <n> of <total> recipes` is
  announced when the count changes. It is only spoken: the list shows no count. `Clear filters`, under
  "No matches" (REC-025), turns every filter off and empties the search in one action. *(added in 015)*
- **REC-095** When the person presses "Show" with changed choices, changes the search or presses
  `Clear filters`, the list starts at its top. *(added in 015)*
- **REC-096** The list has a search field, `Search recipes`, under its title. It lists a drink only if the
  drink's name contains the text, compared by [PAN-022 to PAN-025](./pantry.md); ingredients, brands,
  descriptors and steps are not searched, and text that normalises to empty is no search. It and the sheet's
  search (REC-091) are separate: text in one never appears in or changes the other. It is empty when the app
  starts, is never saved and lasts as the filters do (REC-023). On Android, in a window under 480 dp tall, the
  field scrolls with the list. *(added in 015)*

### Selection

- **REC-027** Selecting a card opens that recipe: beside the list with two panes (REC-068), or as a
  screen of its own above the list with one. *(changed in 019)*
- **REC-028** Nothing is selected on a new launch. The selection is never saved as the person's data,
  though Android restores it with the rest of its state ([SHL-006](./app-shell.md)). Only a recipe that
  loaded can be selected: an id that was skipped or is unknown, or any id when the catalog can't be
  read, leaves nothing selected. *(changed in 019)*
- **REC-029** Selecting the recipe that is already selected causes no second navigation, so a
  double tap never leaves the person two screens deep. *(changed in 001)*
- **REC-030** With one pane, going back from the recipe returns to the list and clears the selection.
  With two there is no way back from the recipe, because the list is already showing, and Android's
  system back leaves the selection alone. *(changed in 019)*

### Two panes

- **REC-068** Where there is room for two panes, the loaded list and the selected recipe show side by
  side, list first. Each platform's own list-and-detail container decides, from the window's width and
  never from the device: iOS at regular width, Android from medium width (600 dp). A fold alone never
  gives two panes. With one pane the list or the recipe shows. The list's loading, empty and error
  states always show alone, with no recipe pane and no prompt. *(changed in 019)*
- **REC-069** With two panes and nothing selected, the recipe pane shows the prompt in [Copy](#copy). It
  is not an error, is not announced by itself, is one element to assistive technology, and can be
  scrolled when it doesn't fit. *(changed in 019)*
- **REC-070** With two panes, the selected recipe's card is marked by an outline and exposed as
  selected to assistive technology, never by colour alone. With one pane no card is marked.
  *(changed in 019)*
- **REC-071** With two panes and a hinge that counts as a boundary ([SHL-023](./app-shell.md)), the
  container puts one pane on each side of it, equal or not, and nothing in either pane is drawn between
  its reported edges, allowing one device pixel for rounding. Without one, the platform's own widths
  apply. *(changed in 019)*
- **REC-078** On iOS with two panes, the recipe list's column has the app's own page color
  ([SHL-055](./app-shell.md)), white in light and black in dark, and no system sidebar material.
  *(changed in 021)*
- **REC-072** The selection is kept through any change of width or posture and a visit to Ingredients.
  Going from two panes to one shows the selected recipe, or the list when nothing is selected; going
  from one to two shows the list beside the same recipe. *(changed in 019)*
- **REC-073** With two panes, a different recipe starts at its top, and VoiceOver and TalkBack reach the
  whole list pane before the recipe pane. When a person using one of them selects a different recipe,
  its focus moves to that recipe's name. Selecting the same recipe, a change of layout, returning from
  Ingredients, a restore or a debug start recipe does not move it. When the recipe closes because it
  left the list (REC-026), focus stays where it was, or moves to the prompt if it was in the recipe.
  *(changed in 019)*

### Recipe screen: content and reading order

- **REC-031** The recipe screen shows, in this order: the name; the descriptor; the match status
  line, once the owned set has been read; the `Ingredients` heading, then the controls row
  (REC-049) and every ingredient line in catalog order; the `Steps` heading and the steps, both left
  out when the recipe has no steps; and last, the source line when the recipe has a source
  (REC-056). VoiceOver and TalkBack reach them in that order (in two columns, see REC-055).
  *(changed in 014)*
- **REC-080** The name, the descriptor and the match status sit in a header filled with the drink's
  header shade, their text in its text shades ([CAT-066 to CAT-068](./catalog-format.md)). Everything
  after them sits on the plain page. The header scrolls with the content. With one pane it ends in a
  straight edge across the screen. With two panes it fills the recipe's pane only, on Android as a panel
  with every corner round, and selecting another drink changes the header, lines, controls and step
  numbers together. *(changed in 024)*
- **REC-081** The match status is a pill in the drink's strong shade. With one pane it sits across the
  header's bottom edge; beside the list it is inside the header. When its text wraps, and at an
  accessibility text size, it is a box inside the header with a card's corners. While there is no status
  line (REC-033) there is no pill, and no space is kept for one. *(changed in 021)*
- **REC-082** The header shows the drawing of the recipe's look at its trailing side. It is decoration, so
  assistive technology skips it. Before any scrolling it is under neither the way back nor the heart,
  whatever the garnish. At an accessibility text size there is no drawing and the words take the full
  width (REC-077). *(changed in 021)*
- **REC-083** The way back, where there is one, and the heart stay on screen, and readable over whatever is
  beneath them, while the recipe scrolls. *(changed in 021)*
- **REC-032** The name is a heading to assistive technology carrying the name and nothing else; the
  descriptor is a separate element, never folded into the heading. *(changed in 001)*
- **REC-033** The status line states the recipe's group in words: `You can make this`,
  `You need one more ingredient`, `You need two more ingredients` or
  `You need three or more ingredients`. While the owned set is unread there is no status line.
  *(changed in 004)*
- **REC-034** Each ingredient line shows its line text ([units](./units.md)) and, after it,
  `(Optional)` when the catalog marks that line optional ([matching](./matching.md)), whether or not
  the pantry has been read. Only marked lines carry the label: the same ingredient on a required
  line elsewhere in the recipe has none. Once the owned set has been read, each line is also marked
  owned or not owned; while it is unread, no line shows or speaks anything about ownership. A line with
  choices is owned when any one of them is, as [matching](./matching.md) MAT-005 settles it, and says
  nothing about which. A line with a brand shows it under its text (REC-089). *(changed in 028)*
- **REC-035** Each ingredient line is one element to assistive technology, reading its spoken line
  text ([units](./units.md)), then `, <brand> suggested` when it has one (REC-089), then `, Optional` when it is optional, then `, In your bar` or
  `, Not in your bar` once the owned set has been read (`2 ounces Gin, In your bar`). Ownership is
  never told by colour or icon alone. *(changed in 028)*
- **REC-089** A line that names a brand shows `<brand> suggested` under its text on the recipe screen,
  smaller than the line and in the quiet ink, which meets [app-shell](./app-shell.md) SHL-056 on owned
  and not-owned rows. When more than one of its choices names a brand, they join as names do
  (`A or B suggested`, [units](./units.md) UNT-022). It wraps at every text size, is part of the line's
  one element for assistive technology, and changes nothing about matching. Cards show and speak no
  brand. *(added in 028)*
- **REC-084** Every ingredient line is a row of the same shape, corners, text and spacing, the
  measure first and the ownership mark at the trailing end. The names of the lines with a measure
  start at the same place, after a column as wide as the recipe's widest measure, and a line with no
  measure starts at the leading edge. At an accessibility text size the measure is above the name
  instead. Once the owned set has been read, an owned row has the drink's header shade and a
  filled check, and a row not owned has its card shade and an empty ring. Until then every row has
  the card shade and no mark. A row is not a button. *(changed in #253)*
- **REC-036** A line with no measure, and a recipe with no steps, render with no blank row, empty
  slot, dash, placeholder or the word `null`. *(changed in 001)*
- **REC-037** Each step is one element reading `Step <n>. <text>`, numbered from 1 in catalog order;
  the visible numeral is not read on its own. Steps read the same at every quantity, which is why
  the catalog's steps name an ingredient without its amount
  ([CAT-060](./catalog-format.md#the-shipped-catalog)). *(changed in 014)*
- **REC-038** The recipe screen's top bar carries a heart labelled `Add to favorites` or
  `Remove from favorites`, with its state also exposed as a state (iOS the selected trait; Android
  the state description `Favorite` or `Not a favorite`). A tap on this heart or on the recipe's
  card heart changes the favorite in state at once, before the write completes, and both hearts and
  the filter show the change in the same frame. *(changed in 008)*
- **REC-039** All recipe screen text wraps at every text size up to the largest the platform
  supports, nothing has a fixed height, and the screen scrolls. *(changed in 014)*
- **REC-040** Once the shared catalog read has finished, opening a recipe shows it with no loading
  state and no second read. A selection restored on Android before the read has finished shows the
  list's loading state (REC-001), then the recipe. *(changed in 019)*

- **REC-085** The unit control, the quantity control and the numbers of the steps are in the drink's
  shades. Both controls are on the card shade. The chosen unit is marked by a fill of the strong shade
  and is also exposed as selected (REC-041). On iOS the fill slides to the unit chosen, or moves at
  once when the person has asked for less motion. *(changed in #244)*

### Unit control

- **REC-041** The recipe screen offers a unit control with three options, labelled `ml`, `oz` and
  `parts` and spoken `Milliliters`, `Ounces` and `Parts`, only when the recipe has at least one
  volume line ([units](./units.md)); otherwise it is hidden. The control is named `Units` and is
  announced with its selected option. *(changed in 008)*
- **REC-042** The chosen unit is one setting of the person, not of a recipe: choosing it on one
  recipe's screen changes every recipe's screen and every card at once, and the next recipe opened
  shows it with that option selected. Until the person first chooses, everything shows `oz`. Cards
  have no unit control of their own. *(changed in 008)*
- **REC-043** The unit control is only as wide as its three options need, capped at the width
  available; it never stretches across the screen. Its labels grow with the text size.
  *(changed in 014)*

### Quantity control

- **REC-044** The recipe screen offers a quantity from 1 to 4 whenever at least one of the recipe's
  lines has an amount ([units](./units.md)), whether or not the unit control shows, and hides it
  when no line has one. The decrease button is unavailable at 1 and the increase button at 4; no
  other value can be reached. *(changed in 014)*
- **REC-045** The quantity is 1 each time a recipe is opened: from the list, by selecting a different
  recipe beside it, after going back, or after the app was closed. It is never saved. While the same
  recipe stays open it keeps its value through a unit change, a favorite tap, a pantry change, a
  rotation, a fold or unfold, a change between one pane and two, a window resize and the app going to
  the background; selecting the recipe that is already open keeps it too. *(changed in 019)*
- **REC-046** The quantity changes only the measure text of the ingredient lines on the recipe
  screen, multiplied as [units](./units.md) defines. Cards, the unit, favorites, the status line,
  `(Optional)`, ownership marks, steps and the next-bottle suggestions do not change with it.
  *(changed in 014)*
- **REC-047** The quantity control draws a minus button, the number in ASCII digits and a plus
  button; the buttons are icons with no visible text. The number is not read on its own. The
  control is named `Quantity` with the value `1 drink` or `<n> drinks`; each button is named
  `Decrease quantity` or `Increase quantity` and reports the current value, so activating it
  announces the new one; a button at its limit is announced as unavailable by the platform's own
  state. *(changed in 014)*
- **REC-048** Each quantity button is at least 44 by 44 points (iOS) or 48 by 48 dp (Android).
  *(changed in 014)*

### Controls row

- **REC-049** The unit control and the quantity control sit in one row at the top of the
  ingredients section, before the lines, unit control first. When there is neither, the row and
  its spacing are left out. *(changed in 014)*
- **REC-050** When both controls fit on one line at the current text size and section width, the
  quantity sits after the unit control on that line; when they don't, the quantity moves onto its
  own line below the unit control. With only one of the two, it stands alone at the leading edge.
  Neither is ever cut off. *(changed in 014)*

### One column or two, and the hinge

- **REC-051** Whether the recipe screen is one column or two is decided from the width of the
  recipe area (its pane with two panes, otherwise the whole window) and the reported hinge only, never
  from device identity, model name, a hardcoded screen size or the text size, exactly as the shared
  fixture `detail-layout-cases.json` says on both platforms. The content width is the area width less
  16 on each side. *(changed in 019)*
- **REC-052** With no hinge that applies, an area at least 600 points (iOS) or dp (Android) wide
  shows two columns of equal width with a gap of 24 between them; a narrower area shows one column
  in the order of REC-031. *(changed in 014)*
- **REC-053** In two columns, the ingredients section (its heading, the controls row and the lines)
  is the leading column and the steps section (its heading and the steps) the trailing one. The
  name, descriptor and status line sit above both columns and the source line below both, full
  width except at a hinge (REC-054). A recipe with no steps keeps the ingredients in the leading
  column at the same width, leaves the trailing column empty and shows no `Steps` heading.
  *(changed in 014)*
- **REC-054** Where an active, fully occluding vertical hinge or hardware region crosses the
  content and leaves at least 280 on each side, the columns split at its reported edges: the
  leading column ends at its leading edge, the trailing column starts at its trailing edge, and
  nothing is drawn beneath it. The lines above and below the columns then wrap within the leading
  column's width, and the header ends where that column does, so none of it crosses the hinge. A hinge that leaves a side narrower than 280 is
  ignored and the width rule decides (a recorded limit; no shipping device produces it). A
  horizontal hinge, or a fold the platform does not report as active (an iPhone Duo opened flat),
  is not a boundary. With two panes the hinge falls between them (REC-071), so the one time this has
  been seen to apply is for a moment while an iPhone Duo folds closed. How each platform reads a hinge
  is [app-shell](./app-shell.md)'s. *(changed in 021)*
- **REC-055** In every split the leading, gap or hinge, and trailing widths add up to the content
  width exactly. Each column is its own accessibility container, so VoiceOver and TalkBack read the
  whole leading column, controls and every ingredient, before the first step, never across by
  visual row. *(changed in 014)*

### Source line

- **REC-056** When the recipe has a source, the recipe screen shows the source line as its last
  element: after the steps, or after the ingredients when there are no steps, and below both
  columns. It is in secondary text and reads as [Copy](#copy) gives it, built from the source's
  `name`, `edition` and `collection`; field text is shown exactly as the catalog has it. A recipe
  with no source has no source line, no empty element and no space where it would be. A source never
  appears on a card or anywhere in the list. *(changed in 009)*
- **REC-057** The source line is one element to assistive technology, read in its spoken form, with
  no symbol read aloud. *(changed in 009)*
- **REC-058** When the source has a `url`, the whole line is one tappable element at least 44 points
  (iOS) or 48 dp (Android) tall, underlined as well as coloured, and announced as a link (iOS the
  link trait; Android the click label `open link`). A tap is an action handled by the state layer
  that hands the address to the device's browser; the app never loads it itself, and with no app to
  open it, or offline, nothing breaks and no error is shown. A `url` never changes the line's words.
  Without a `url` the line is plain text in the secondary style and is not tappable.
  *(changed in 009)*

### Recipe preferences store

- **REC-060** Favorites and the chosen unit are user data kept on the device, per owner, in a store
  of their own, separate from the pantry store, at schema version 1. Each platform exposes it to its
  state layer through one injectable boundary whose surface is plain values
  (`RecipePreferencesClient` on iOS, `RecipePreferencesRepository` on Android), and a state-layer
  test can substitute an in-memory one. The boundary offers these operations *(changed in 008)*:

| Operation | Effect |
|---|---|
| Read favorites | The recipe ids with an undeleted favorite record for the current owner. Order is not part of the contract |
| Set favorite (recipe, `true`/`false`) | Applies the favorite transitions below. Sets a desired state; never toggles. Idempotent |
| Read unit | The current owner's display unit, or none if they have never chosen. None shows `oz` |
| Set unit (unit) | Applies the unit transitions below. Idempotent |
| Observe | Emits favorites and the unit on every change, so screens reflect a write without re-reading. Where two state holders show the same recipe at once, the boundary emits the desired state as soon as a set is called and keeps emitting it if the write then fails, so both agree in the same frame (FR-014) |

- **REC-061** A favorite record has a stable UUID `id` kept across unfavorite and re-favorite, a
  `recipeId`, an owner reference that is never null, an `updatedAt` advanced only by a write that
  changes something, and a soft-delete marker `deletedAt` (null means a favorite). There is one per
  owner and recipe. A unit preference record has a stable UUID `id`, an owner reference, the unit
  stored as `"ml"`, `"oz"` or `"parts"`, an `updatedAt` advanced only when the unit changes, and a
  `deletedAt`. There is one per owner; a stored value the app does not know reads as no unit and is
  left as it is. Both carry these fields from their first write ([app-shell](./app-shell.md)).
  *(changed in 008)*
- **REC-062** The store behaves exactly as these rows say, on both platforms, and every row is
  covered by a store-level test on each platform *(changed in 008)*:

| # | Given | When | Then |
|---|---|---|---|
| F1 | An empty store | Read favorites | Empty. Not an error, not null |
| F2 | An empty store | Set favorite R true | One record: new id, `recipeId` R, owner = current, `deletedAt` null, `updatedAt` set |
| F3 | R is a favorite | Set favorite R false | Same record id. `deletedAt` set, `updatedAt` advanced. Record count unchanged |
| F4 | R was favorited then unfavorited | Set favorite R true | Same record id revived: `deletedAt` null, `updatedAt` advanced. Still exactly one record for R |
| F5 | R is a favorite | Set favorite R true | No write. `updatedAt` unchanged |
| F6 | R is not a favorite (soft-deleted) | Set favorite R false | No write. `updatedAt` unchanged |
| F7 | R favorite, S soft-deleted, T never touched | Read favorites | `{R}` only |

| # | Given | When | Then |
|---|---|---|---|
| U1 | An empty store | Read unit | None. Every recipe shows `oz` |
| U2 | No unit record | Set unit `ml` | One record: new id, `unit` ml, owner = current, `deletedAt` null, `updatedAt` set |
| U3 | The unit is `oz` | Set unit `parts` | Same record id, `unit` parts, `updatedAt` advanced. Still exactly one unit record for the owner |
| U4 | The unit is `oz` | Set unit `oz` | No write. `updatedAt` unchanged |
| U5 | No unit record | Set unit `oz` | One record with `unit` oz. Choosing the default is still a choice, and keeping it means a later change of default can't override it |
| U6 | A record whose stored `unit` is not `ml`, `oz` or `parts` | Read unit | None (shows `oz`). The record is not rewritten or deleted |
| U7 | The owner's unit record is soft-deleted (`deletedAt` set) | Read unit, then set unit `oz` | The read gives none (shows `oz`). The set revives the same record id: `unit` oz, `deletedAt` null, `updatedAt` advanced. Still exactly one unit record for the owner, as F4 for favorites |

| # | Given | When | Then |
|---|---|---|---|
| B1 | Several favorites and a unit set | Close the store and reopen it | Identical favorites and unit (FR-015, SC-004) |
| B2 | A store written at schema version 1 | Open it with the current app | Reads successfully. The round-trip that makes a future migration's absence fail loudly (002 R9) |
| B3 | Records owned by a different owner id | Read for the current owner | Invisible. Not deleted, not adopted |
| B4 | A favorite record whose `recipeId` the catalog does not contain | Read for display | Not shown, **not** deleted (FR-022) |
| B5 | Set favorite R true twice without awaiting | Both complete | One record for R, a favorite |
| B6 | Set favorite R true then false without awaiting | Both complete | One record for R, soft-deleted. Order preserved |
| B7 | Set unit `oz` then `parts` without awaiting | Both complete | One unit record, `parts` |
| B8 | Any write | Inspect the record | `ownerId` non-null and equal to the injected owner identity |

- **REC-063** The state layer applies a change to state at once and keeps only the latest write in
  flight, per recipe for favorites and overall for the unit, so the last action wins. How a
  superseded write is handled is each platform's own (iOS cancels it; Android runs every write in
  order); both end with the last choice saved. A superseded write is not a failure and is not
  reported. *(changed in 008)*
- **REC-064** When the store fails, the catalog, the pantry and matching keep working, no notice is
  shown to the person, and each failure is reported on the `Recipe preferences store failed`
  diagnostics channel with no user data ([diagnostics](../contracts/diagnostics.md)). Nothing in
  the store needs or waits for a network connection *(changed in 011)*:

| Failure | Behaviour |
|---|---|
| The store can't be opened | Report once on the "Recipe preferences store failed" channel (`specs/contracts/diagnostics.md`) and use an in-memory store for the rest of the session. Recipes show `oz` and no favorites until the person sets some; those don't survive the session |
| A read or observe fails | Report; state keeps what it last had (`oz` and no favorites if nothing was read) |
| A write fails | Report once; the choice stays on screen until the app closes or the person changes it, as below. It is not retried by itself |

- **REC-065** A unit or favorite whose save failed stays on screen everywhere it is shown (the
  recipe screen, every card, the hearts and the favorites filter) until the person changes it or the
  app's process ends. Rotating, folding or recreating a screen is not the app closing. An older saved
  value never replaces it, whether something else is saved, the store emits again or preferences are
  read again; everything else shows what the store holds. A choice made while saved preferences
  cannot be read still shows, over `oz` and no favorites, and stays on top of what a later read
  brings. The person's next choice for the same thing is saved as usual, and once it is saved the
  screens follow the store again; returning to the value already saved is an ordinary choice that
  leaves nothing unsaved. After the app is closed and reopened, the last saved value shows. A choice
  counts as saved when it is stored on the device. Both platforms behave the same, for the unit and
  for favorites. Where each platform keeps the choice (the state layer on iOS, the repository on
  Android) is tested there, not by store-level rows *(changed in 011)*:

| Case | When | Then |
|---|---|---|
| Kept | Something else is saved, or the store emits again | The choice still shows; everything else shows what the store holds |
| Set again | The same thing is set again and that write succeeds | The new choice shows and is saved |
| Relaunched | The app is closed and reopened | The last saved value shows |

- **REC-066** A saved favorite for a recipe id the catalog does not contain is ignored for display
  and is never deleted, so it shows again if the recipe returns. *(changed in 008)*

### Removed

- **REC-059** (removed in 019) A recipe-unavailable state for a recipe that could not be shown, with its
  own copy. Only Android had it. Only a recipe that loaded can be selected (REC-028), so nothing
  reaches it.

## Copy

Every string the recipe list and the recipe screen show or speak. Empty is a calm statement of
fact; an error is assertive and its announcement begins `Error. `. One string per row; a row whose
string holds `<name>`, `<name2>`, `<n>` or a `%1$s` is a template whose shape is the contract, and
each platform interpolates it in its own way. Measure text and its spoken forms are computed, not
listed here ([units](./units.md)). Each string below was checked on 2026-12-26 to exist verbatim in
the iOS sources and in Android's `res/values/strings.xml` (a template by its literal words).

### Recipe list: loading, empty and error

From 001, gated since 002 *(changed in 002)*.

| Element | String |
|---|---|
| Recipes loading | `Loading recipes` |
| Recipe catalog empty, heading | `No recipes yet` |
| Recipe catalog empty, body | `The catalog is empty. Recipes will appear here once some are added.` |
| Recipe catalog empty, announcement | `No recipes yet. The catalog is empty.` |
| Recipe catalog unreadable, heading | `Couldn't load recipes` |
| Recipe catalog unreadable, body | `Something went wrong reading the recipe catalog. Try closing and reopening the app.` |
| Recipe catalog unreadable, announcement | `Error. Couldn't load recipes. Something went wrong reading the catalog.` |

### Recipe list: group headers

*(changed in 004)*

| Element | String |
|---|---|
| Ready header | `Ready to make` |
| One away header | `One ingredient away` |
| Two away header | `Two ingredients away` |
| Not yet header | `Not yet` |

### Recipe list: row status (near-miss groups)

*(changed in 004)*

| Element | String |
|---|---|
| One missing | `Needs <name>` |
| Two missing | `Needs <name> and <name2>` |
| A line's brand, on the recipe screen (`<name>` is the brand) | `<name> suggested` |

`<name>` and `<name2>` are catalog names, each need's first choice, in the engine's missing order.

### Recipe list: cards

From 001, written here since 018; the label grew a near-miss sentence in 004 (REC-020)
*(changed in 004)*.

| Element | String |
|---|---|
| Card, accessible label | `<name>. <descriptor>. Ingredients: <list>.` |

### Recipe list: empty pantry note

*(changed in 004)*

| Element | String |
|---|---|
| Body | `Mark what you own on the Ingredients screen to see what you can make.` |

### Recipe list: pantry cannot be read

*(changed in 004)*

| Element | String |
|---|---|
| Body | `Couldn't read your bar, so drinks aren't grouped right now.` |
| Announcement | `Error. Couldn't read your bar, so drinks aren't grouped right now.` |

### Recipe list: pantry cannot be refreshed

Shown above the groups when a read fails after the owned set has already been read (REC-014)
*(changed in 004)*.

| Element | String |
|---|---|
| Body | `Couldn't refresh your bar, so these groups may be out of date.` |
| Announcement | `Error. Couldn't refresh your bar, so these groups may be out of date.` |

### Recipe list: next bottle

*(changed in 004)*

| Element | String |
|---|---|
| Header | `Worth buying next` |
| Row, one drink | `Finishes 1 drink` |
| Row, many drinks | `Finishes %1$s drinks` |

### Recipe list: favorites

*(changed in 015)*

| Element | String |
|---|---|
| Row favorite button, not a favorite | `Add <name> to favorites` |
| Row favorite button, a favorite | `Remove <name> from favorites` |
| Empty favorites, title | `No favorites yet` |
| Empty favorites, body | `Tap the heart on a recipe to add it here.` |

`<name>` is the recipe's catalog name. The row label names the recipe because a list of identical
"Add to favorites" buttons gives a screen-reader user no way to tell them apart.

### Recipe pane: nothing selected

*(changed in 019)*

| Element | String |
|---|---|
| Prompt, heading | `Choose a drink` |
| Prompt, body | `Pick a recipe from the list to see how to make it.` |
| Prompt, announcement | `Choose a drink. Pick a recipe from the list to see how to make it.` |

### Recipe screen: headings and steps

From 001, written here since 018 *(changed in 001)*.

| Element | String |
|---|---|
| Ingredients heading | `Ingredients` |
| Steps heading | `Steps` |
| One step, accessible label | `Step <n>. <text>` |

### Recipe screen: match status and lines

*(changed in 004)*

| Element | String |
|---|---|
| Line owned (accessibility) | `In your bar` |
| Line not owned (accessibility) | `Not in your bar` |
| Optional line label, shown | `(Optional)` |
| Optional line label, spoken | `Optional` |
| Status, ready | `You can make this` |
| Status, one away | `You need one more ingredient` |
| Status, two away | `You need two more ingredients` |
| Status, not yet | `You need three or more ingredients` |

### Recipe screen: units

*(changed in 008)*

| Element | String |
|---|---|
| Unit control, accessible name | `Units` |
| Unit option label, ml | `ml` |
| Unit option label, oz | `oz` |
| Unit option label, parts | `parts` |
| Unit option ml, spoken | `Milliliters` |
| Unit option oz, spoken | `Ounces` |
| Unit option parts, spoken | `Parts` |

### Recipe screen: favorite

*(changed in 008)*

| Element | String |
|---|---|
| Favorite button, not a favorite (accessible label) | `Add to favorites` |
| Favorite button, a favorite (accessible label) | `Remove from favorites` |

The favorite button is an icon (heart outline / filled heart) with no visible text. Its selected
state is also exposed as a state (iOS `.isSelected` trait, Android `stateDescription`
`Favorite` / `Not a favorite`), so it isn't told by the icon alone. Those two strings exist only on
Android, so they are outside the table and covered by an Android test.

### Recipe screen: quantity

*(changed in 014)*

| Element | String |
|---|---|
| Quantity control, accessible name | `Quantity` |
| Decrease button, accessible name | `Decrease quantity` |
| Increase button, accessible name | `Increase quantity` |
| Quantity value, spoken, one | `1 drink` |
| Quantity value, spoken, more than one | `<n> drinks` |

`<n>` is the quantity in ASCII digits, never a locale-aware formatter. Between the two icon buttons
only the number, `1` to `4`, is drawn.

### Recipe screen: source line

The last element of the recipe screen (REC-056). Built from the recipe's `source`; each part in
square brackets is left out, with its punctuation, when the field is absent. A recipe with no
`source` has no line *(changed in 009)*.

```text
Visible:  Source: <name>[ (<edition>)][ · <collection>]
Spoken:   Source, <name>[, <edition>][, <collection>]
```

Written as a block rather than a table row on purpose: these are formats a formatter produces,
asserted by the cases below, not literal strings to find in the source.

The separator is U+00B7 MIDDLE DOT with one space either side. Field text is shown exactly as the
catalog has it: no trimming beyond what the decoder already refuses, no case change.

| `source` | Visible | Spoken |
|---|---|---|
| `{ "name": "HomeBar" }` | `Source: HomeBar` | `Source, HomeBar` |
| `{ "name": "IBA Official Cocktails", "edition": "2023" }` | `Source: IBA Official Cocktails (2023)` | `Source, IBA Official Cocktails, 2023` |
| `{ "name": "IBA Official Cocktails", "collection": "New Era Drinks" }` | `Source: IBA Official Cocktails · New Era Drinks` | `Source, IBA Official Cocktails, New Era Drinks` |
| all three | `Source: IBA Official Cocktails (2023) · The Unforgettables` | `Source, IBA Official Cocktails, 2023, The Unforgettables` |

These four rows are the cases each platform's formatter test asserts.

A `url` never changes these words. It makes the whole line a link: iOS adds the link trait, which
VoiceOver announces. Android announces it as a link too, or, if Compose offers no way to do that for
the whole line, uses the click label `open link`, so TalkBack says "double tap to open link".
Android uses the click label today.

| Key | String |
|---|---|
| iOS `Copy.Source.label`, Android `recipe_detail_source_label` | `Source` |

The visible `: ` and spoken `, ` after the label, the brackets and the middle dot are formatting,
written in the one formatter per platform, not translated strings. The app is English only.

### Recipe list: filters

*(changed in 015)*

| Element | String |
|---|---|
| Search field | `Search recipes` |
| Filter button | `Filter` |
| Filter button's state, nothing on (spoken) | `None on` |
| Filter button's state (spoken) | `<n> on` |
| Count, announced only | `Showing <n> of <total> recipes` |
| Nothing found, title | `No matches` |
| Nothing found, body | `No recipes match the current search and filters. Try clearing one.` |
| Nothing found, button | `Clear filters` |
| Nothing found, announced | `No matches. No recipes match the current search and filters.` |

### Filter sheet

*(changed in 015)*

| Element | String |
|---|---|
| Title | `Filters` |
| Closes, dropping changes | `Cancel` |
| Turns everything off | `Clear all` |
| Favorites toggle | `Favorites` |
| First section | `Liquors` |
| After its name | `· any of these` |
| First section, spoken | `Liquors, any of these` |
| Second section | `Ingredients` |
| After its name | `· all of these` |
| Second section, spoken | `Ingredients, all of these` |
| Search field | `Search ingredients` |
| A liquor, spoken | `<name>, liquor` |
| An ingredient, spoken | `<name>, ingredient` |
| Ingredient search finds nothing, title | `No matches` |
| Ingredient search finds nothing, body | `No ingredients match the current search.` |
| Button | `Show <n> drinks` |
| Button, one drink | `Show 1 drink` |

### Strings only one platform has

Platform chrome, not shared copy (constitution, Principle III), so they are outside the tables:
Android's back arrow on the recipe screen is labelled `Back to recipes` (iOS uses the system back
button); Android's heart state descriptions `Favorite` and `Not a favorite` (above); Android's
source link click label `open link` (above).

## Contract versions

None that a script reads. The recipe preferences store's schema is at version 1 (REC-060); the
unit contract the screens use is [units](./units.md)'s and the match contract
[matching](./matching.md)'s.

## Shared fixtures

| Fixture | Rules it asserts here |
|---|---|
| `specs/contracts/fixtures/recipe-filter-cases.json` | REC-024, REC-025, REC-090, REC-096: what each filter and the search list, the message when nothing passes, and what the sheet offers, on both platforms, also with a Turkish locale (excluded from `verify-expectations`, not a catalog document) |
| `specs/contracts/fixtures/filter-sheet-cases.json` | REC-093: the sheet's sides and columns (excluded from `verify-expectations` as a layout table) |
| `specs/contracts/fixtures/detail-layout-cases.json` | REC-051 to REC-055: every one-or-two-column decision, the hinge split, the no-steps cases and the width sum, on both platforms (excluded from `verify-expectations` as a layout table) |
| `specs/contracts/fixtures/valid-minimal.json` | REC-036 (a line with no measure, written absent and as `null`; a recipe with no steps), REC-034 (a line marked optional), REC-056 (a name-only and a full source) |
| `specs/contracts/fixtures/empty-catalog.json` | REC-002 |
| `specs/contracts/fixtures/not-json.json`, `unknown-schema-version.json`, `v1-document.json`, `v2-document.json`, `v3-document.json`, `v4-document.json`, `v5-document.json`, `v6-document.json`, `v7-document.json` | REC-003 (the list's error state) |
| `specs/contracts/fixtures/one-malformed-entry.json`, `line-fields-v3.json`, `line-fields-iba.json` | REC-004 (skipped recipes absent, no error shown) |
| `specs/contracts/fixtures/source-fields.json` | REC-056 (a recipe with no `source` loads and has no line; a `null` edition reads as none) |
| `specs/contracts/fixtures/match/match-cases.json` | REC-008, REC-011, REC-019 through the groups, order, missing names and next bottles the screens show ([matching](./matching.md) owns the cases) |
| `specs/contracts/fixtures/units/unit-cases.json` | REC-018, REC-035, REC-041, REC-044, REC-046 through the line text, spoken text, `hasVolume` and `hasAmount` ([units](./units.md) owns the cases) |
| `specs/contracts/screenshots/scenarios.json` | The scenarios `recipe-list`, `recipe-list-matched`, `recipe-list-favorites`, `recipe-list-favorites-empty`, `recipe-list-empty`, `recipe-list-failed`, `recipe-list-loading`, `recipe-detail`, `recipe-detail-matched`, `recipe-detail-ml`, `recipe-detail-parts` and `recipe-detail-quantity` show this area's states ([screenshots-and-ci](./screenshots-and-ci.md)) |

## Differences from the code

None found on 2026-12-27. The area's rules were compared with both platforms' code on 2026-12-26,
and how each joins a card's spoken lines (REC-020) again on 2026-12-27.

## Not built yet

- **029 crash and error reports** (#314, `specs/029-error-reporting/`): an About button in the list's
  title row, in every state of the list. Would touch REC-006.
- **003 platform UI components** (PRs #18 and #27, branches `003-ui-components` and
  `003-ui-components-plan`): the recipe card as one named component per platform with resting,
  pressed and selected states, tokens and contrast rules. It would touch REC-018 to REC-022 in look
  and states, and must leave content, copy and labels unchanged.
- **016 sign-in** (PR #92, branch `016-sign-in`): when a person signs in, the local owner's favorite
  and unit records move to the account's user id, and later records are owned by it. It would touch
  REC-060 to REC-062 (owner reference, B3, B8).
- **017 custom cocktails** (PR #93, branch `017-custom-cocktails`): user-authored recipes in the list
  and on the recipe screen with a `Yours` label and filter, Edit on their screen, lines whose
  ingredient the catalog lacks, and recipes with no steps in practice. It would touch REC-008,
  REC-018, REC-023 to REC-026, REC-031, REC-053 and REC-056.

007 (PR #26, pantry save-failure notice) shows its notices on the ingredient list only and changes
nothing in this area.

## History

| Change | What it changed here | Record |
|---|---|---|
| 015 | A Filter button and sheet with Favorites, liquors and ingredients in place of the Favorites button, a search by drink name, a spoken count and "No matches" (REC-006, REC-010, REC-016, REC-023 to REC-026, REC-079, REC-086, REC-090 to REC-096 and Copy) | [specs/015-recipe-list-filters](../015-recipe-list-filters/) |
| 028 | A brand under its line on the recipe screen (REC-018, REC-034, REC-035, REC-089 and Copy) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | Cards name only a line's own ingredient, in their lines and near-miss text (REC-018 to REC-020 and Copy) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 028 | A line's choices: near-miss text, the owned mark, one suggestion for twin bottles (REC-011, REC-019, REC-034 and Copy) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 026 | A "Worth buying next" suggestion takes its ingredient's own color (REC-076) | [specs/026-ingredient-colors](../026-ingredient-colors/) |
| 024 | A card's favorite heart is filled in the drink's strong shade with nothing behind it (REC-088); with one pane the header ends in a straight edge (REC-080); a drawing has the drink's ice and every garnish (REC-018) | [specs/024-drink-looks](../024-drink-looks/) |
| #244 | iOS: the chosen unit is filled with the drink's strong shade, both controls have the same background, and the fill slides (REC-085) | Issue #244 |
| #253 | An owned ingredient's row is in the drink's header shade (REC-084) | Issue #253 |
| 021 | Cards show their drink's drawing and shades, one ingredient to a line, with nothing but group and near-miss text showing whether a drink can be made (REC-018, REC-074, REC-075); "Worth buying next" in category colors, side by side from a content width of 340 (REC-011, REC-076); the title on Android's list (REC-079); a warning mark on the pantry notices (REC-013, REC-014); what gives way at accessibility text sizes (REC-077); iOS's list column in the page color beside a recipe (REC-078); the recipe screen's header in the drink's color, with its drawing and the match status as a pill, and the lines, controls and step numbers in its shades (REC-054, REC-077, REC-080 to REC-085); a drawing on each full-screen message, the no-favorites note and the prompt beside the list (REC-086); placeholders in the list's place while it loads (REC-067, REC-087) | [specs/021-visual-design](../021-visual-design/) |
| 020 | A card's spoken lines are joined by the system's "and" list format on both platforms; Android joined them with commas only (REC-020) | [specs/020-screen-reader-parity](../020-screen-reader-parity/) |
| 019 | The list beside the selected recipe on a wide window (REC-068 to REC-073), with the prompt, the marked card and the hinge between the panes; the favorites filter closes a recipe it takes off the list beside it; the list's loading, empty and error states stay on one side of a hinge (REC-067); the recipe-unavailable state and its copy removed (closes #7 and #8) | [specs/019-two-pane-recipes](../019-two-pane-recipes/) |
| 014 | Quantity control (1 to 4, reset on open, never saved) and what it multiplies; the unit control only as wide as its options; the controls row; two columns at a recipe area of 600 and the hinge split; ingredients read before steps; steps unchanged by the quantity | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 011 | A unit or favorite whose save failed stays on screen until the app closes or the person changes it, and is never replaced by an older saved value | [specs/011-keep-unsaved-choice](../011-keep-unsaved-choice/) |
| 010 | Every shipped recipe's source line now reads `Source: IBA Official Cocktails (2023)` and links to the IBA's cocktail list; 90 recipes listed A to Z (content owned by catalog-format) | [specs/010-iba-catalog](../010-iba-catalog/) |
| 009 | The source line, its spoken form and its optional link; never on cards | [specs/009-recipe-source](../009-recipe-source/) |
| 008 | `(Optional)` from the catalog's mark; the unit control and one unit for the person, oz by default, cards in the chosen unit; hearts on cards and the recipe screen; the favorites filter and its empty note; the recipe preferences store and its rows F1 to F7, U1 to U7, B1 to B8; the list staying at the top when the filter brings recipes back | [specs/008-recipe-options](../008-recipe-options/) |
| #60 | Android: a recipe list at the top stays there when its groups or a pantry notice arrive | Pull request #60 (issue #59), commits 1238df0 and cee46af |
| 006 | One shared catalog read: no loading state once it has finished, a failed read kept for the process, Android's recipe screen unavailable when the catalog failed | [specs/006-shared-catalog-load](../006-shared-catalog-load/) |
| 004 | Match groups and their headers, near-miss text, "Worth buying next", the pantry notes, the status line, ownership marks and the `(Optional)` label | [specs/004-match-tiers](../004-match-tiers/) |
| 002 | The recipe list's loading, empty and error copy gated; the recipe-unavailable copy recorded as a known parity defect | [specs/002-ingredient-pantry/contracts/copy.md](../002-ingredient-pantry/contracts/copy.md) |
| 001 | The recipe list of cards, the recipe screen, selection, empty and error states, the recipe-unavailable state, accessibility structure | [specs/001-recipe-catalog-browsing](../001-recipe-catalog-browsing/) |
