# Feature Specification: IBA Catalog

> **Record of feature 010.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `010-iba-catalog`, stacked on `009-recipe-source` (PR #53)

**Created**: 2026-12-24

**Status**: Built on both platforms; VoiceOver and TalkBack passes still to do

**Input**: Issue #50. Collin, 2026-12-23: "Lets also create a new item that will redo our
cocktails / ingredients. I want the cocktail list to include only IBA cocktails, a list of which
can be found here: https://github.com/rasmusab/iba-cocktails." Then, 2026-12-24: "Does #50 not
have a plan? I asked in this chat for it to be specd out", which asked for the full flow on #50
with the issue's recommendations used wherever a question was still open.

**Builds on**: `002-ingredient-pantry` (ingredient identity, orphaned pantry marks),
`004-match-tiers` (matching), `008-recipe-options` (optional lines, structured
measures, units), `009-recipe-source` (catalog format 4: the optional `source` and its link).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there.

## Clarifications

Collin asked for the full flow using the issue's recommendations where a question was open
(2026-12-24), so each answer below marked ★ is a product call made on his behalf, recorded in
[decisions.md](./decisions.md) for him to confirm or overturn.

### Session 2026-12-24, run 1 (the questions issue #50 left open)

- Q: Which catalog format? → A: ★ Format 4 (008's lines with 009's `source`), widened by this
  feature's measures. A format change takes a new version, so the catalog becomes **format 5**
  (A1, updated 2026-12-25; the first answer was written against format 3).
- Q: Use the 2023 snapshot as it is, or check it against the IBA site first? → A: ★ The repo's
  `iba-web` snapshot (March 2023), recorded as edition `2023`. A check against the IBA's current
  list is a later item, not this one (A2).
- Q: How do either-or lines ("Bourbon or Rye Whiskey") work? → A: ★ Not modelled in this feature.
  The line names the first choice, and the recipe's steps mention the other ("bourbon or rye").
  Proper either-or matching needs a format and match-engine change of its own (A3), tracked as #96.
- Q: Copy the IBA's method paragraphs, or write HomeBar's own steps? → A: ★ HomeBar's own short
  numbered steps, written from the IBA method (A4).
- Q: Garnish as recipe lines or a note? → A: ★ Lines, marked optional, as garnishes work today;
  the IBA's prose is split by hand into the table in research R4 (A5).

### Session 2026-12-24, run 2 (catalog content)

- Q: How far are ingredient names collapsed? → A: ★ One ingredient per thing someone would buy
  separately; generic where brands are interchangeable (Kahlúa → Coffee liqueur), brand where the drink
  depends on it (Campari, Aperol, Chartreuse, Grand Marnier, Cointreau, Pernod).
  Existing ids are kept wherever the thing is the same. Full mapping in research R3 (A6).
- Q: Keep Gin and Tonic, Gimlet and Tom Collins as extras? → A: ★ No; they aren't IBA cocktails
  and leave the catalog (A7).
- Q: The IBA's spelling of names, or common spelling? → A: ★ Common spelling where the IBA's is a
  typo or shouting (Kir, Mai Tai, Long Island Iced Tea, Vieux Carré, Piña Colada); the IBA's name
  where it is a real name (Dry Martini, Spritz, Dark 'n' Stormy). Nine renames, listed in
  research R5 (A8).
- Q: Who writes descriptors for about 70 new drinks? → A: ★ Written by hand in the implementation,
  one short phrase each in the current style; the 21 drinks that stay keep theirs (A9).
- Q: What happens to the 8 current ingredients no IBA recipe uses (Tonic water, Demerara syrup,
  Elderflower liqueur, Honey-ginger syrup, Coffee beans, Cucumber, Grapefruit, Olive)? → A: ★ They
  leave the catalog. Someone who marked one keeps the mark, hidden, by 002 FR-018 (A10).

### Session 2026-12-24, run 3 (measures the format can't yet hold)

- Q: 28 lines use half millilitres (22.5, 7.5, 12.5, 52.5 ml). Round, or support halves? → A: ★
  Support halves in ml, shown as `22.5 ml`. 22.5 ml is the IBA's ¾ oz, so it converts exactly
  (A11, `contracts/measures-iba.md`).
- Q: The IBA uses bar spoons, teaspoons, tablespoons, drops, a shot, a splash, a pinch and "top
  up". Convert them to ml, or keep them? → A: ★ Keep them as written, as format 4 keeps dashes. Only ml
  converts to oz and parts (A12).
- Q: "Few dashes", "few drops", "6/8 mint leaves", "2-3 slices"? → A: ★ "A few" gets a number:
  2 dashes, 3 drops (`2 dashes Angostura bitters`; Collin, 2026-12-25, O10). A
  range becomes its lower number (`6 Mint leaves`, O11).
- Q: "Plain water" and "water" lines? → A: ★ Dropped as ingredients; the step says when to add
  water. Nobody stocks water, and as an ingredient it would make three drinks never ready (A14).
- Q: Lines the IBA marks "(optional)"? → A: Marked optional with 008's flag (6 lines) (A15).

### Session 2026-12-24, run 4 (licence, ids and what else moves)

- Q: How is the dataset's MIT licence met? → A: ★ The copyright and permission notice ship in the
  repo and inside both apps as a bundled notices file, beside the catalog. No acknowledgements
  screen in this feature (A16).
- Q: Recipe and ingredient ids for new entries? → A: Deterministic UUIDv5 from the name, so the
  conversion can be rerun and give the same ids; ids of the 21 recipes and 68 ingredients that
  carry over are kept, so pantry marks and screenshot scenarios keep working (A17).
- Q: Does the bigger catalog (90 drinks, 118 ingredients) need search? → A: ★ Not in this
  feature. 004's groups and 002's ingredient filter still apply; search is its own item if the
  list feels long (A18).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Browse the IBA Official Cocktails (Priority: P1)

A person opens the recipe list and sees the 90 IBA Official Cocktails. Each recipe uses the IBA's
ingredients and amounts, and ends with `Source: IBA Official Cocktails (2023)`.

**Why this priority**: It is what Collin asked for.

**Independent Test**: Count the recipes on each platform; open the Old Fashioned and compare it
with the IBA's recipe.

**Acceptance Scenarios**:

1. **Given** the app, **When** the recipe list loads, **Then** it holds exactly the 90 drinks in
   research R5, under the names in its "Shown as" column, and no Gin and Tonic, Gimlet or Tom
   Collins.
2. **Given** the Old Fashioned, **When** it is opened, **Then** it reads `45 ml Bourbon`,
   `1 Sugar cube`, `2 dashes Angostura bitters`, then its garnishes (Orange slice, Cocktail
   cherry, both `(Optional)`), steps that mention rye as an alternative, and `Source: IBA
   Official Cocktails (2023)`.
3. **Given** the Last Word in oz, **When** it is shown, **Then** each of its four 22.5 ml lines
   reads `¾ oz`, and in parts `1 part`.
4. **Given** the Tuxedo, **When** it is opened, **Then** its spoon lines read `½ barspoon
   Maraschino liqueur` and `¼ barspoon Absinthe`, in every unit.
5. **Given** the Mojito, **When** it is opened, **Then** the soda line reads `Top with Soda water`
   and stays so in oz and parts.

### User Story 2 - Keep what I've already marked (Priority: P1)

Someone who marked ingredients before the update finds the same ingredients still marked, and
drinks they could make before are still matched on the same ingredients where the IBA recipe uses
them.

**Why this priority**: An app update must not discard what a person recorded (002).

**Independent Test**: With a pantry built on today's catalog (the screenshot pantry
`home-shelf`), load the new catalog; every mark on an ingredient that carries over shows; marks
on dropped ingredients are hidden and logged, not deleted.

**Acceptance Scenarios**:

1. **Given** Bourbon, Sugar and Angostura bitters marked, **When** the new catalog loads, **Then**
   they are still marked and the Old Fashioned is Ready.
2. **Given** Tonic water marked, **When** the new catalog loads, **Then** Tonic water is not in the
   ingredient list, the mark still exists in the store, and one orphaned mark is reported.
3. **Given** a person owns Triple sec and not Cointreau, **When** drinks are matched, **Then** a drink
   that lists Triple sec counts it as owned, and one that lists Cointreau still misses Cointreau (A25).

### User Story 3 - The data stays honest and licensed (Priority: P2)

The catalog says where its recipes come from, credits the dataset as its licence requires, and can
be regenerated from the dataset by a script that checks itself.

**Why this priority**: Shipping someone's data without its notice, or a hand-edited catalog
nobody can reproduce, is a problem that grows with every later change.

**Independent Test**: Run the conversion script twice; the output is byte-identical and matches
both shipped copies. Open the bundled notices file in each app bundle.

**Acceptance Scenarios**:

1. **Given** the committed data files in `specs/010-iba-catalog/data/`, **When** the
   conversion script runs, **Then** it writes a catalog identical to both shipped copies, and fails
   if any IBA ingredient name has no mapping.
2. **Given** each app bundle, **When** it is inspected, **Then** it contains the MIT notice for
   rasmusab/iba-cocktails and the line saying HomeBar is not affiliated with the IBA.
3. **Given** every shipped recipe, **When** its source is read, **Then** it is `IBA Official
   Cocktails`, edition `2023`, with no collection, and the link to the IBA's
   cocktail list.

### Edge Cases

- A drink with the same ingredient as a required line and as an optional garnish (Mint Julep,
  Mojito, Southside, Old Cuban: muddled mint and a mint sprig) shows both lines; the required line decides
  matching (008: a required line wins).
- An ingredient name with combining accents in the dataset (`Bénédictine`, `Crème de Cassis`) is
  matched after Unicode NFC normalisation, so it maps like its precomposed spelling.
- Units with no number (`top`, `splash`, `pinch`) have nothing to
  convert and read the same in ml, oz and parts.
- A recipe whose only liquid lines are not ml (none in the IBA list) shows no unit control (008
  A18).
- Spoken half amounts read as words: `22.5 ml` → "22 and a half milliliters".

## Requirements *(mandatory)*

### Functional Requirements

**Catalog content**

- **FR-001**: Both shipped catalog copies MUST contain exactly the 90 recipes of the dataset's
  `iba-web/iba-cocktails-web.json`, named as research R5 says, and no others.
- **FR-002**: Every recipe's ingredient lines MUST be the dataset's lines mapped through
  `data/ingredient-map.json` (dropped lines removed), followed by its garnish lines from
  `data/garnish-lines.json`, in that order.
- **FR-003**: Amounts and units MUST be the dataset's, encoded as `contracts/measures-iba.md` says.
  No amount is rounded or converted when the catalog is written. The dataset's "few" MUST become
  2 for dashes and 3 for drops (O10), and a range MUST become its lower number (O11).
- **FR-004**: Lines the dataset marks "(optional)", and garnish lines the table marks optional,
  MUST carry `"optional": true`; every other line is required.
- **FR-005**: The ingredient list MUST be the 118 ingredients in research R3, with the 68 that
  carry over keeping their ids, names and categories, and the 50 new ones taking the ids in
  `data/ingredient-map.json`.
- **FR-006**: The 21 recipes that replace a current recipe MUST keep its id (research R5).
- **FR-007**: Although 009 makes `source` optional, every recipe here MUST carry `"source": { "name": "IBA Official Cocktails", "edition":
  "2023", "url": "https://iba-world.com/cocktails/all-cocktails/" }`,
  so its source line opens the IBA's cocktail list (009 FR-009). Every recipe has the same address.
  The IBA's three groups MUST NOT appear in the catalog, the data files or the apps, and the
  catalog MUST list recipes A to Z by name, not in the dataset's grouped order. A to Z ignores case
  and accents: names compare by code point after NFD, removing combining marks, and case folding, so
  Piña Colada comes before Pisco Sour.
- **FR-008**: Every recipe MUST have a descriptor and steps written for HomeBar (not copied from
  the dataset's method), following research R6's rules; a recipe with an either-or line,
  wherever it falls, MUST name the alternative in its steps when that is a different HomeBar
  ingredient: Old Fashioned and Boulevardier (rye), New York Sour (bourbon), Old Cuban (Prosecco),
  Suffering Bastard (brandy).

**Format and units**

- **FR-009**: The catalog format MUST accept half-millilitre amounts, quarter amounts for spoon
  units, the units `drop`, `barspoon`, `teaspoon`, `tablespoon`, `shot`, `splash`, `pinch` and
  and `top`, as defined in
  `contracts/measures-iba.md`. This is catalog format version 5: both platforms' decoders read 5
  and refuse 1 to 4, and decoders, fixtures and both shipped catalog copies change together (A1).
- **FR-010**: Display and spoken text for every new shape MUST follow `contracts/measures-iba.md`
  on both platforms, with every case in the shared unit fixture.
- **FR-011**: Only `ml` lines convert to oz and parts, using 008's arithmetic on half-millilitre
  integers so halves convert exactly.

**Licence and reproducibility**

- **FR-012**: The dataset's MIT copyright and permission notice MUST be in the repository and
  bundled with both apps. The three copies MUST be byte-identical.
- **FR-013**: The shipped catalog MUST be produced by a committed conversion script from the
  committed data files alone, without the network, and the script MUST be deterministic and fail on any unmapped
  ingredient, unknown unit or quantity it can't encode.

- **FR-016**: `README.md` and the bundled notices MUST say: "HomeBar is not affiliated with or
  endorsed by the International Bartenders Association."
- **FR-017**: HomeBar MUST NOT use the IBA's photos, videos or logo, or copy its method, garnish
  or other descriptive text, in the apps or the repository. The IBA's name appears only as a
  factual credit. Only ingredients, amounts and drink names are used. No descriptor or step may share
  8 or more consecutive words with the dataset's `method` or `garnish` text.

**What doesn't change**

- **FR-014**: Saved pantry marks MUST NOT be migrated or deleted; marks on dropped ingredients
  become orphans under 002 FR-018. A favorite for a recipe that leaves (Gin and Tonic, Gimlet, Tom
  Collins) is kept and ignored, under 008 FR-022.
- **FR-015**: Screenshot scenarios that name a recipe or ingredient id MUST still resolve (Old
  Fashioned, Dry Martini, Daiquiri, Negroni, and the `home-shelf` pantry's ingredients all carry over).

### Key Entities

- **Ingredient map entry**: a dataset ingredient name → a HomeBar ingredient (or dropped), with
  an optional preparation and a note.
- **Garnish line**: a drink → an ingredient, a preparation, and whether it is optional.
- **Recipe entry**: an IBA name → display name, id, and the current recipe it
  replaces if any.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 90 recipes and 118 ingredients load on both platforms with zero skipped entries.
- **SC-002**: Rerunning the conversion produces a byte-identical catalog.
- **SC-003**: 100% of pantry marks on the 68 carried-over ingredients survive the update,
  checked by a store test with a pantry covering all 68.
- **SC-004**: Every new measure shape passes the shared unit fixture on both platforms, displayed
  and spoken.
- **SC-005**: 004's re-match budget (under 16 ms) holds on the 90-recipe catalog on the reference
  devices.
- **SC-006**: Each recipe can be checked against the IBA's own recipe line by line: same
  ingredients (as mapped), same amounts, same units, except the numbers O10 and O11 give to "few"
  and ranges.

## Assumptions

- The rasmusab/iba-cocktails `iba-web` snapshot (2023-03-05) is the IBA list Collin means.
- The app's copy is English only; decimal points and fraction glyphs are English.
- Ingredient lists and amounts are facts; the dataset's method paragraphs are the IBA's prose, so
  HomeBar writes its own steps.
- Brand names that are the product (Campari, Aperol, Chartreuse, Tabasco, Galliano, Drambuie,
  Lillet Blanc, Grand Marnier, Fernet-Branca, Amaro Nonino) stay as brands.

## Dependencies

- **009** (`009-recipe-source`): #53 (spec; this branch is stacked on it), #87 (format 4) and #88
  (the source line and its link). All three must be on this feature's base before its code starts.
- **008** (`008-recipe-options`): merged to `main` through #71 to #76, with its constitution
  amendment. Its optional flag, units and formatter are what this feature extends.

## Out of Scope

- Either-or ingredients in matching (#96; A3).
- Checking the dataset against the IBA site's current list (A2).
- An acknowledgements screen (A16), search (A18), images.
- User-authored recipes.
