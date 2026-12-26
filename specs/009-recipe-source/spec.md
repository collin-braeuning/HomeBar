# Feature Specification: Recipe Source

> **Record of feature 009.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `009-recipe-source`, based on `main` (008 merged through #71 to #76)

**Created**: 2026-12-24

**Status**: Draft (spec and plan only; no platform code yet)

**Input**: Issue #49. Collin, 2026-12-23: "Lets also create a new item that will redo our
cocktails / ingredients. I want the cocktail list to include only IBA cocktails ... I think this
will also require a "source" field in the spec so that it is easy to see where a cocktail comes
from. Those can be 2 separate work items for easier review." This spec is the first of those two
items; the IBA catalog is issue #50. Then "Start the spec" (2026-12-24), which asked for the full
flow on #49 with the issue's recommendations used wherever a question was still open.

**Builds on**: `001-recipe-catalog-browsing` (recipe detail), `002-ingredient-pantry` (catalog
format v2, failure semantics), `008-recipe-options` (catalog format v3; this feature makes it v4
by adding one field).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there.

## Clarifications

Collin asked for the full flow with the issue's recommendations used where a question was open
("Start the spec", 2026-12-24), so each answer below marked ★ is a product call made on his
behalf, recorded in [decisions.md](./decisions.md) for him to confirm or overturn. Unmarked
answers are implementation-level calls.

### Session 2026-12-24, run 1 (the questions issue #49 left open)

- Q: Does `source` join 008's format version 3, or get its own version? → A: ★ Its own
  version, **4**. The answer was to join v3 only if 008's format code hadn't reached `main`
  first; it had (#72), so adding a required field is a new version (decision A1).
- Q: Is `source` required on every catalog recipe? → A: No, it is
  optional (O6, 2026-12-25; the first answer was yes). A recipe without one loads and shows no
  source line. A `source` that is present but malformed still skips the recipe (A2).
- Q: Where does a person see it? → A: ★ On recipe detail only, not on the list row or card (A3).
- Q: Does the source line link to a website? → A: Only when the catalog gives the source
  a `url` (O7, 2026-12-25; the first answer was no). Then the whole line opens it in the browser.
  The app itself fetches nothing (A4).
- Q: Where does the IBA category ("The Unforgettables", "Contemporary Classics", "New Era Drinks")
  go? → A: Nowhere: #50 leaves the IBA's groups out (010 O9, 2026-12-25). `collection` stays as an
  optional field of the format that nothing shipped uses (A5).

### Session 2026-12-24, run 2 (what the shipped catalog says)

- Q: The issue planned to give the 22 shipped IBA drinks an IBA source now. Is that right? →
  A: ★ No. Research R1 found that 21 of the 24 shipped recipes are on the IBA list (Gin and Tonic,
  Gimlet and Tom Collins aren't), and only 7 of those 21 use the IBA's amounts; the
  Old Fashioned is 60 ml bourbon here and 45 ml in the IBA recipe. Saying "IBA" on a recipe that
  isn't the IBA's would be wrong. Every shipped recipe gets the HomeBar source until #50 replaces
  them with the IBA's recipes (A6).
- Q: What is the HomeBar source called? → A: ★ `HomeBar`, with no edition and no collection (A7).
- Q: What exactly does the line say, and where on the screen? → A: ★ The last element of recipe
  detail, after the steps (after the ingredients when there are no steps), in secondary text:
  `Source: IBA Official Cocktails (2023) · The Unforgettables`. Edition in brackets and collection
  after a middle dot, each left out when absent, so the shipped catalog reads `Source: HomeBar`
  (A8, `contracts/copy.md`).
- Q: How is it read aloud? → A: As one element, with the middle dot and brackets turned into
  commas: "Source, IBA Official Cocktails, 2023, The Unforgettables" (A9).

### Session 2026-12-24, run 3 (format and failures)

- Q: Is the source written on each recipe, or declared once at the top of the document and
  referenced, as ingredients are? → A: On each recipe, as an object (A10). See research R2 for
  why a top-level list was rejected.
- Q: Is `edition` a year? → A: Free text, so "2023" and "2024 revision" both fit; the gate checks
  only that it is consistent (A11).
- Q: What happens to a recipe whose `source` is broken? → A: The recipe is skipped and recorded
  on the existing recipe channel with field paths `source`, `source.name`, `source.edition` or
  `source.collection`. No new channel (A12, `contracts/catalog-format-v4.md`).
- Q: Can two recipes spell the same source differently? → A: Not in a shipped catalog. The build
  gate fails when two recipes share a source `name` but differ in `edition`, when a `name`
  differs from another only by case or spacing, or when `source` has an unknown key. The app
  itself doesn't check across recipes, and ignores unknown keys as it does elsewhere (A13).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See where a recipe comes from (Priority: P1)

A person opens a recipe and, at the end of it, sees where the recipe comes from: for the
catalog that ships with this feature, `Source: HomeBar`; once #50 lands, `Source: IBA Official
Cocktails (2023)`.

**Why this priority**: It is the whole feature, and #50 needs it before the catalog can say
which drinks are IBA drinks.

**Independent Test**: Open any recipe on each platform; the last element reads its source. Load
a fixture recipe with every source field present and one with only a name; both lines read as
`contracts/copy.md` says.

**Acceptance Scenarios**:

1. **Given** the shipped catalog, **When** a person opens the Old Fashioned on iOS or Android,
   **Then** the last element of the detail reads `Source: HomeBar`.
2. **Given** a recipe whose source has a name, an edition and a collection, **When** it is
   opened, **Then** the line reads `Source: <name> (<edition>) · <collection>`.
3. **Given** a recipe with no steps, **When** it is opened, **Then** the source line comes
   straight after the ingredients.
4. **Given** VoiceOver or TalkBack, **When** focus reaches the source line, **Then** it is one
   element read as "Source, <name>, <edition>, <collection>", with absent parts and their commas
   left out, and no symbol read aloud.
5. **Given** a recipe whose source has a `url`, **When** its line is tapped anywhere, **Then** that
   address opens in the device's browser. The line looks like a link by more than color, and
   assistive technology reads it as one element with the same words, announced as a link.
6. **Given** a recipe whose source has no `url`, **When** its line is tapped, **Then** nothing
   happens; it is plain text.
7. **Given** the two-pane layout, **When** a recipe is selected, **Then** the detail pane shows
   the same line.

### User Story 2 - A source is either right or absent (Priority: P1)

Whoever edits the catalog can leave a recipe's source out, so credits can be withdrawn by editing
the catalog alone, with no app code or format change. They cannot ship a broken source, or spell
one source two ways, without the build failing; and a recipe with a broken source that reaches a
device is dropped and logged rather than shown with a blank line.

**Why this priority**: The line is only trustworthy if what it says is well formed and the same
source always reads the same. Leaving it out has to be safe, in case a credit must be removed.

**Independent Test**: Run both platforms' catalog tests against the new fixture; run the
reference gate against a catalog with an inconsistent edition.

**Acceptance Scenarios**:

1. **Given** a recipe whose `source` is absent or `null`, **When** the catalog loads, **Then**
   the recipe loads with no source, nothing is recorded, and its detail screen has no source line,
   no empty element and no extra space where the line would be.
2. **Given** a recipe whose `source.name` is blank, **When** the catalog loads, **Then** it is
   skipped with `source.name`.
3. **Given** a recipe whose `edition` or `collection` is present but blank or not a string,
   **When** the catalog loads, **Then** it is skipped with `source.edition` or
   `source.collection`.
4. **Given** two recipes naming the same source with different editions, **When** the build
   runs, **Then** `scripts/verify-references.py` fails and names both recipes.

### Edge Cases

- A long source or collection name wraps; it is never truncated (Dynamic Type and font scale up
  to the largest accessibility size).
- `source` that is present, not `null` and not an object (a string, an array) reports `source` and nothing
  nested, by v2's "how far down to look" rule.
- No app can open the link, or the device is offline: HomeBar doesn't crash or show an error. The
  browser reports being offline.
- An unknown key inside `source` (a typo such as `colection`) is ignored at runtime, as unknown
  keys are everywhere else in the format, but fails the build gate, so it can't ship (FR-004).
- A collection with no edition reads `Source: <name> · <collection>`.
- The source line is not part of matching, filtering, favorites or units: none of them change
  when it changes.

## Requirements *(mandatory)*

### Functional Requirements

**Catalog format**

- **FR-001**: A catalog recipe MAY carry a `source` object, defined in
  `contracts/catalog-format-v4.md`; absent or `null` means it has none. This is catalog format version 4: both platforms' decoders
  read 4 and refuse 1, 2 and 3, and decoders, fixtures and both shipped catalog copies change
  together (decision A1).
- **FR-002**: `source.name` MUST be a non-blank string. `source.edition` and `source.collection`
  are optional; when present they MUST be non-blank strings; absent or `null` means none.
  `source.url` is optional in the same way; when present it MUST be an `https://` address as
  `contracts/catalog-format-v4.md` defines.
- **FR-003**: A recipe whose `source` breaks FR-001 or FR-002 MUST be skipped and recorded on the
  recipe channel with every failing field path, sorted, accumulating with the recipe's other
  faults, as v2's failure semantics require. The rest of the catalog loads.
- **FR-004**: `scripts/verify-references.py` MUST fail the build when, in either catalog copy, a
  recipe's `source` is present but is not an object or has a blank `source.name`, two recipes name the same source with
  different editions, two source names differ only by case or whitespace, `source.url` is
  present but malformed, or a `source` object has a key other than `name`, `edition`, `collection`
  and `url`.
- **FR-005**: Every recipe in both shipped catalog copies MUST carry `"source": { "name":
  "HomeBar" }`, with no `url` (decision A6).

**Display**

- **FR-006**: When a recipe has a source, recipe detail MUST show it as the last element, after the steps, or after
  the ingredients when there are no steps, on both platforms, in the format in
  `contracts/copy.md`. When it has none, detail MUST show nothing in its place.
- **FR-007**: The source line MUST be one accessibility element, read in the spoken form in
  `contracts/copy.md`, with no symbol read aloud.
- **FR-008**: The source MUST NOT appear on recipe list rows or cards.
- **FR-009**: When the source has a `url`, the whole line MUST be one tappable element that opens
  it in the device's browser, at least 44 pt (iOS) or 48 dp (Android) tall, marked as a link by an
  underline as well as color. The tap MUST be an action or event handled by the state layer
  (constitution II), and the app MUST NOT load the address itself. With no `url`, the line MUST NOT
  be tappable.

### Key Entities

- **Recipe source**: name (required); edition (optional free text, e.g. a list's year);
  collection (optional, a named group within the source);
  url (optional, a web page for the source or the recipe). An optional part of each bundled recipe; not stored anywhere else.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of shipped recipes show a source line on both platforms, checked by the
  catalog tests over the whole shipped catalog.
- **SC-002**: Both platforms pass every case of the new source fixture with identical skip
  records.
- **SC-003**: A catalog with one source spelled two ways cannot pass `make test`.
- **SC-004**: With VoiceOver and TalkBack, the source line is read as one element with no symbol
  read aloud, on both platforms.
- **SC-005**: Nothing else on any screen changes: the list, matching, units and favorites behave
  exactly as before, checked by the existing tests passing unchanged apart from fixtures gaining
  `source`.

## Assumptions

- The app's copy is English only, so `Source:` and the separators are English.
- The bundled catalog is the only source of recipes. When user-authored recipes arrive they will
  need a source of their own; that is their spec's concern.
- "Easy to see where a cocktail comes from" is met by a line on detail; a filter or sort by
  source is not needed yet.
- The IBA list's edition is "2023", the date of the snapshot in rasmusab/iba-cocktails; #50
  confirms the name and edition when it sets them.

## Dependencies

- **008** (`008-recipe-options`): merged to `main` through #71 to #76. This feature changes the v3
  format it defined and the fixtures it rewrote.
- **Issue #50** (IBA catalog): depends on this feature; it sets the IBA source on every drink.
- **PR #18** (recipe card): unaffected, because the source isn't on the card.

## Out of Scope

- Showing the source on list rows or cards; a badge.
- Loading a source's web page inside the app, previewing it, or checking that it still exists.
- Filtering, sorting or grouping recipes by source.
- A licence or acknowledgements screen (issue #50 raises it for the IBA data).
- User-authored recipes and their source.
