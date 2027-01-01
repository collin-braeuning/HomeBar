# Research: Recipe List Filters

### R1. The catalog lists its liquors, and a spirit names one

**Decision**: Format 11 has a top-level `liquors` list of `{name, color}`, and an ingredient gains an optional `liquor`
holding one of those names.
**Why**: A tile needs a color, and no ingredient's color is right by rule: Whiskey would take Blended Scotch's, the first
by name. One list holds each name and color once, so a new liquor is a data change.
**Not chosen**: a `family` text on each ingredient (the 2026-12-25 draft), which has no place for a color and needs a rule
for two spellings. Colors in app code, which FR-003 forbids.

### R2. A mistake in a liquor never costs a drink

**Decision**: A bad `liquors` entry is left out, and an ingredient whose `liquor` is missing, malformed or not in the list
has none. Nothing is skipped or reported. `make verify-references` fails for any of these in the shipped catalog.
**Why**: It is only used for filtering. Skipping an ingredient would take its drinks with it.

### R3. What is on, and what the sheet is changing, are two values

**Decision**: The list's state holds `filter` (Favorites, liquors, ingredients), `search` (text) and `sheet`, which is
absent when closed. An open sheet holds its own copy of `filter` and its own ingredient search. "Show" copies it back,
and Cancel drops it.
**Why**: "Cancel changes nothing" is then true by construction, and so are the two searches staying separate. The sheet
showing is state, as Principle II asks.
**Not chosen**: applying at once and undoing on Cancel, which would change the list behind the sheet.

### R4. One function decides what is listed

**Decision**: Each app has one pure function: a drink, a filter, a search and the favorites in, listed or not out. The
list, the spoken count, the "Show" number, "No matches" and closing the open recipe all use it. It works on each drink
when asked, with nothing stored beside it.
**Why**: The "Show" number can't differ from the list (SC-007). 105 drinks of about 6 lines need no index.

### R5. Liquor tiles take the ingredient tile's colors

**Decision**: Tile fills, text, ring and check come from the `card` and `header` shades, as PAN-067 and PAN-076 have them.
The design's extra `selected` shade isn't added.
**Why**: Collin's decision. The contrast of these pairs is already tested for every ingredient color, and each liquor
borrows one of those.

### R6. Columns

**Decision**: Ingredients use the Ingredients screen's column rule as it is (PAN-065): two on a phone, one at accessibility
sizes. Liquors have as many as fit at 84 wide with 8 between, and five at most. At accessibility sizes they use the
ingredient columns.
**Why**: One rule fewer to write and test. The design has three ingredient columns on the iPad where PAN-065 gives two;
it is a guide, and two reads as the Ingredients screen does.

### R7. Two sides

**Decision**: The sheet has two sides when a hinge that counts (SHL-023) leaves at least 280 on each side, or when its
content is at least 800 wide. A hinge that leaves less puts everything on the wider side. It is one pure function per
app, with shared cases.
**Why**: It is the design's rule, with the minimum the recipe screen already uses (SHL-027).
**To check while building**: a sheet has a window of its own on Android and an inset frame on iPad, so the hinge has to
be moved into the sheet's coordinates first.
**Found on Android** (T003, 2026-12-31, Robolectric at SDK 35 with Material 3 1.5.0, not yet on the emulator): the
sheet's content is in another window than the activity's. Its `positionOnScreen()` gives where it is (0, 48 dp on a
411 by 891 screen, below the drag handle; 160, 48 dp on a 1280 by 800 one), so the fold in the sheet's coordinates is
the reported bounds, plus the activity window's `getLocationOnScreen`, minus that. A mark placed this way landed on the
middle of the screen at 411, 852 and 1280 wide. Robolectric puts both windows at 0, 0, so split screen is untried.
**Found on iOS** (2026-12-31): nothing has to be moved. `reservedRegions`, read by a `GeometryReader` inside the sheet,
answers in the sheet's own coordinates. On a half-open iPhone Duo in landscape the system puts the sheet on the leading
half, 459.5 wide, with the hinge at 447.5 to 487.5 of it, so the content stops at the hinge. A 13-inch iPad's default
sheet is 580 wide, which never has two sides, so the sheet asks for `.presentationSizing(.page)`, which is 928.

### R8. Each platform's own sheet

**Decision**: iOS `.sheet` at the large size, driven by state. Android `ModalBottomSheet` opened fully, skipping the
half-open position. A swipe down, a tap outside and Android's back all send Cancel.
On Android the sheet may be up to 960 wide, because Material stops at 640 and two sides need 800.

### R9. The list's search

**Decision**: iOS `.searchable` on the list's column. Android the Ingredients screen's search field, moved into `ui/` so
both screens share it. The count line is the Ingredients screen's too, pinned inside the scrolling list on iOS, because
outside it the large title jumps (#36).
**Changed on 2027-01-01**: the recipe list no longer shows the count line, and only announces the count (FR-016). The
Ingredients screen keeps its line.

### R10. Screenshots of the sheet

**Decision**: iOS draws the whole window, which holds the sheet. Android draws only the root, which doesn't, so a
scenario with the sheet open captures the screen instead (`captureScreenRoboImage`).
**To check first**: both, with one trial render, before the scenarios are written.
**Found on Android** (T003): `captureScreenRoboImage` shows the sheet over the dimmed screen, and with
`sheetMaxWidth = 960.dp` it is 960 wide on a 1280 screen. `rememberModalBottomSheetState` is deprecated, which fails the
build: `rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))` opens it fully with
no half-open position.
**Found on iOS** (2026-12-31): `drawHierarchy` on the window includes an open sheet, at both sizes. A sheet presented
before the renderer attaches the root view again is lost, so the renderer opens it afterwards. A sheet takes its traits
from the window, so the renderer sets them there too.

### R11. Scenario file version 6

**Decision**: `favoritesOnly` goes, and `recipeFilter` comes: `favoritesOnly`, `liquors` by name, `ingredients` by id and
`search`. `filterSheet` opens the sheet, with an optional `query`.
**Why**: Favorites is now one of the filters, so it belongs with them.

### R12. What the design doc decides, and what it doesn't

The [design](https://github.com/collin-braeuning/HomeBar/blob/d4ade7b0/specs/015-recipe-list-filters/design/README.md) is
a guide (Collin). Taken from it: the order, sizes and corners, the pinned ingredient search, the Filter button with its
count, two sides on wide sheets. Not taken: the liquors' colors (R5), its column counts (R6), and its tables of data,
which the catalog replaces. Its images stay on the branch `150-filter-sheet-design`, which must not be deleted.

## The Android sheet on the emulator (pull request 3)

Tried on 2026-12-31 on `Medium_Phone_API_37.0`, upright and turned, and on `HomeBar_Fold_143` partly open.

- **R7 holds on the foldable.** The AVD's hinge is at x 800 to 860 px of 2208. The sheet's leading side ended at 798 px
  and its trailing side started at 859 px, so nothing was under it. Placing the fold by the window's position on the
  screen worked.
- **The keyboard covered what the sheet's search found.** In one column the search sits far down, and only the field
  showed above "Show". The list now scrolls to the "Ingredients" heading while the person types.
- **A turned phone leaves about 80 dp above the keyboard.** The search field was squashed until its text could not be
  read. In less than 240 dp with the keyboard up, the top row and "Show" now step aside, and the search scrolls with
  its results. There is still no room for a result until the keyboard is hidden.
- **Font scale 2.0**: liquors and ingredients go one to a row; "Cancel", "Filters", "Clear all" and "Show" stay whole.
- **TalkBack**: the tiles read `<name>, liquor` or `<name>, ingredient` with their chosen state. Read from the
  accessibility tree, not by listening.
