# Feature Specification: Recipe Options — Optional Items, Units and Favorites

> **Record of feature 008.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `48-recipe-options` (PR #58, into `main`), carrying the spec commits of
`008-recipe-options` (PR #51)

**Created**: 2026-12-23

**Status**: Implemented on both platforms in PR #58; the VoiceOver and TalkBack pass (T056) is pending

**Input**: Issue #48, widened by Collin on 2026-12-23: "Update issue #48, I want to extend this
into a bigger spec change. In addition to allowing items to be marked "optional" I want to have
each cocktail work with either "ml", "oz", or "parts". A cocktail can also be marked as a
"favorite"." Then "Run spec flow" (2026-12-23), which asked for the full flow with the
issue's recommendations used wherever a question was still open.

**Builds on**: `002-ingredient-pantry` (catalog format v2, the pantry store and its record
rules), `004-match-tiers` (the match engine, its fixture and the `(Optional)` label), and
`006-shared-catalog-load` (one catalog read per process).

**Amended by**: `014-recipe-quantity` (quantity on recipe detail; `contracts/units.md`).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there.

## Clarifications

Collin asked for the full flow with the issue's recommendations used wherever a question was
open ("Run spec flow", 2026-12-23), so each answer below marked ★ is a product call made on his
behalf, recorded in [decisions.md](./decisions.md) for him to confirm or overturn. Unmarked
answers are implementation-level calls, each with its reason in decisions.md.

### Session 2026-12-23, run 1 (the questions issue #48 left open)

- **Q: Does "each cocktail works in ml, oz or parts" mean a person can switch any cocktail between
  the three, or that each recipe is authored in one fixed unit?** → ★ A person can switch any
  cocktail. The catalog keeps one source amount, in ml, and the app converts (A1). US2, FR-008.
- **Q: Is the chosen unit remembered per cocktail, or is it one app-wide setting?** → One
  setting for the person, across every recipe; oz until they first choose (O11). First answered as
  per cocktail, then settled by Collin in run 7 (O9, replacing A4). FR-012.
- **Q: What does 1 oz equal, and how are ounces rounded?** → ★ 30 ml, the bar convention, rounded
  half up to the nearest quarter ounce, written with fractions (`¾ oz`, `1½ oz`), never below
  `¼ oz` (A3). The exact 29.57 ml gives amounts nobody pours, and the catalog's 25 ml and 50 ml
  steps land on the US `¾ oz` and `1¾ oz`. FR-009, `contracts/units.md`.
- **Q: How are parts worked out?** → ★ Each volume line divided by the smallest volume line in the
  same recipe, rounded half up to the nearest half part (A5). Equal-parts drinks read `1 part`
  each; the Daiquiri's 60 / 25 / 20 ml reads `3 parts`, `1½ parts`, `1 part`. FR-009.
- **Q: Are the Margarita's salt rim and the Sidecar's sugar rim optional?** → ★ Yes (A7). Plenty
  of people skip the rim, and a missing box of salt shouldn't move a Margarita out of Ready.
  FR-006.

### Session 2026-12-23, run 2 (favorites)

- **Q: Where can a person favorite a cocktail?** → ★ On the recipe detail and on its row in the
  recipe list, so it is one tap from either (A8). FR-014.
- **Q: How does the list show favorites, given 004 groups recipes by what you can make?** → ★ A
  favorites filter that narrows the existing groups, not a new group, so the makeable grouping
  stays the main view (A9). FR-016.
- **Q: Do favorites sort first within a group when the filter is off?** → ★ No; 004's order is
  unchanged (A10). Out of Scope.
- **Q: Is the favorites filter remembered between launches?** → ★ No. It is screen state, off at
  launch (A11). Someone who opens the app to a short list and can't find the Martini has no clue
  why; a filter that resets can't cause that. FR-016.
- **Q: What does a person see if favorites or units can't be saved or read?** → ★ Nothing new:
  recipes fall back to oz and no favorites, and the failure is logged (A12). A choice that can't be
  saved stays on screen until the app closes (O12, replacing a control that returned to where it was). A notice like 007's pantry notice can follow if this ever happens in practice.
  FR-023, Edge Cases.

### Session 2026-12-23, run 3 (catalog format)

- **Q: How is an `optional` value that isn't true or false handled?** → The line is required
  and the recipe loads (Collin, O10; replaces A13, which skipped the recipe). Only `true` makes a
  line optional; missing, `null`, `false` and malformed all mean required. FR-002.
- **Q: Does the measure stay a free-text string that the apps parse, or become structured?** →
  Structured: a whole-number `amount` and a `unit` of `ml` or `dash`, no unit meaning a count
  (A14). Parsing `"60 ml"` on two platforms is a parity hazard the format can remove, and every
  shipped measure already fits. FR-003.
- **Q: Must amounts be whole numbers?** → Yes, positive integers (A15). Every shipped amount is
  one, and integer arithmetic is what lets FR-009 rule out rounding-mode differences between
  Swift and Kotlin. A half measure would reopen this (decisions.md says how).
- **Q: Does any switch remain for "garnishes are optional"?** → No. The line's flag replaces
  `garnishesOptional` entirely; the two fixture cases that used the strict setting are rewritten
  as catalog data (A16). FR-005, FR-007.
- **Q: Does the constitution's "every ingredient present" need changing?** → ★ Yes, to "every
  required ingredient present", in a separate amendment PR that merges before this feature's
  code (A2). 004 already reads it that way in its clarifications; the amendment makes the text
  say so. Dependencies.

### Session 2026-12-23, run 4 (remaining gaps)

- **Q: When a recipe has an optional line with a volume, does it count when finding the smallest
  line for parts?** → Yes. Every `ml` line counts, optional or not (A17), so a line's parts never
  depend on whether the person owns it. No shipped optional line has a volume.
- **Q: What happens to the unit control on a recipe with no volume lines?** → Hidden (A18). Every
  shipped recipe has one; the rule exists so there is no undefined case. FR-008.
- **Q: How is `ml` spoken?** → `milliliters`, and `dash`/`dashes` and counts as written (A19).
  Today a screen reader reads `ml` letter by letter on some voices; the spoken table in
  `contracts/units.md` fixes it for every unit at once. FR-013.
- **Q: Does the favorites filter change next-bottle suggestions?** → No (A20). Suggestions answer
  "what should I buy", which shouldn't depend on what is on screen. FR-018.
- **Q: With the filter on, what happens when the selected recipe stops being a favorite?** → It leaves the list. Where list and detail show side by side, its detail closes; where the
  detail is a screen of its own (a phone), it stays open, so an accidental tap can be undone
  (A21, O7). US3 scenarios 6 and 7.

### Session 2026-12-23, run 5

- No questions left that would change the data model, the tests or what a person sees. Coverage
  at the time (run 6 found two more):
  scope, data, flows, failure, accessibility and versioning are Clear; performance is covered by
  004 SC-002 (the filter adds a set lookup per row).

### Session 2026-12-23, run 6 (answered by Collin after a second analyze)

- **Q: Recipe cards in the list also show measures. Do they follow the chosen unit?** →
  Yes. The control that changes the unit is on the recipe detail only (O6). FR-008, FR-012.
- **Q: On a phone, does unfavoriting from the detail with the filter on close the detail?** → No.
  It stays open, and the recipe is gone from the list on the way back (O7). FR-016.

### Session 2026-12-23, run 7 (Collin)

- **Q: Does the unit belong to a recipe or to the person?** → To the person. Changing it on one
  recipe's detail changes it for every recipe, so nobody has to switch each cocktail away from the
  default (O9). US2, FR-008, FR-012.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The catalog says which ingredients are optional (Priority: P1)

A person looks at a recipe and sees exactly which lines they can leave out, and a drink missing
only those lines counts as ready to make. Whether a line is optional is written on the line in
the catalog, so the same ingredient can be optional in one drink and essential in another (mint
is a garnish on a Mai Tai and the point of a Mojito).

**Why this priority**: It replaces a rule the app infers today (a garnish with no measure is
optional) with a fact the catalog states. The inferred rule breaks silently: giving a garnish a
measure makes it required, and the Margarita's salt rim can't be made optional at all. Units
and favorites don't depend on it, but they share its catalog format change.

**Independent Test**: With a pantry holding tequila, triple sec and lime juice but no salt, the
Margarita is in Ready, and its detail shows Salt (rim) marked `(Optional)` and not in the bar.

**Acceptance Scenarios**:

1. **Given** a recipe line marked optional in the catalog and not owned, **When** the recipe list
   shows, **Then** that line does not stop the recipe being Ready.
2. **Given** a recipe line not marked optional, whatever its ingredient's category or measure,
   **When** the person lacks it, **Then** it counts as missing, exactly as in 004.
3. **Given** a recipe's detail is open, **When** it shows, **Then** every optional line carries
   004's `(Optional)` label, and only those lines do, whether or not the pantry has been read.
4. **Given** the shipped catalog, **When** matching runs, **Then** every line optional under
   004's rule is still optional, and the Margarita's salt rim and the Sidecar's sugar rim are
   now optional too.

---

### User Story 2 - Read a cocktail in ml, oz or parts (Priority: P2)

A person opens a recipe and switches its measures between millilitres, ounces and parts. The
choice is a setting of theirs, not of that recipe: every other recipe shows the same unit from
then on, until they change it again.

**Why this priority**: The catalog is written in ml, in UK-style 25 ml and 50 ml steps. People
in the US pour in ounces, and many mix by ratio when they scale a drink up. It changes how every
measured line reads, so it comes after the change to what the lines mean (US1).

**Independent Test**: Open the Daiquiri and see `2 oz`, `¾ oz`, `¾ oz`. Choose ml and see `60 ml`,
`25 ml`, `20 ml`. Close and reopen the app; the Daiquiri still shows ml, and so do the Negroni and
every card in the list.

**Acceptance Scenarios**:

1. **Given** a person who has never chosen a unit, **When** any recipe's detail opens, **Then** it
   shows oz: every volume line shows its amount in ounces, rounded to the nearest quarter ounce and
   written with fractions.
2. **Given** a recipe showing oz, **When** the person chooses ml, **Then** every line reads exactly
   as it did before this feature.
3. **Given** a recipe showing oz, **When** the person chooses parts, **Then** every volume line
   shows its amount relative to the smallest volume line in that recipe, rounded to the nearest
   half part.
4. **Given** any unit, **When** a line's measure is not a volume (dashes, a count such as one
   sugar cube or eight mint leaves) or the line has no measure, **Then** that line reads the
   same in every unit.
5. **Given** the person chose ml on one recipe, **When** they open a different recipe, **Then**
   that recipe shows ml too, with ml selected in its control.
6. **Given** the person chose a unit, **When** the app is closed and reopened, **Then** every
   recipe opens in that unit.
7. **Given** a screen reader, **When** a converted line is read, **Then** the amount and unit are
   spoken in words (`three quarters of an ounce`, `1 and a half parts`), never as a glyph.
8. **Given** the person chose a unit, **When** the recipe list shows, **Then** every card shows its
   measures in that unit.

---

### User Story 3 - Keep favorite cocktails (Priority: P3)

A person marks the drinks they actually make as favorites, from the recipe or straight from the
list, and can narrow the recipe list to just their favorites.

**Why this priority**: 001 left favourites out of scope. It is useful on its own but is the
furthest from the catalog work, and it adds a new kind of saved data, so it comes last and can
be cut without touching US1 or US2.

**Independent Test**: Favorite the Negroni from its row and the Daiquiri from its detail, turn on
the favorites filter, and see only those two, each still in its match group. Restart the app;
both are still favorites and the filter is off.

**Acceptance Scenarios**:

1. **Given** a recipe that is not a favorite, **When** the person taps its favorite control on
   the recipe detail or on its row in the list, **Then** it becomes a favorite and both controls
   show it at once.
2. **Given** a favorite, **When** the person taps either control, **Then** it stops being a
   favorite.
3. **Given** favorites exist, **When** the person turns on the favorites filter, **Then** the list
   shows only favorites, still grouped and ordered as 004 says, with empty groups hidden.
4. **Given** no favorites, **When** the person turns on the favorites filter, **Then** the list
   shows a calm note saying there are no favorites yet and how to add one.
5. **Given** favorites, **When** the app is closed and reopened, **Then** the same recipes are
   favorites and the filter is off.
6. **Given** the filter is on and list and detail show side by side, **When** the person
   unfavorites the selected recipe, **Then** the recipe leaves the list and its detail closes.
7. **Given** the filter is on and the detail is a screen of its own, **When** the person
   unfavorites the recipe from its detail, **Then** the detail stays open with its control showing
   not a favorite, and the recipe is not in the list when they go back.

---

### Edge Cases

- **A recipe whose every line is optional**: Ready for everyone (004 kept this case; it still has
  no shipped example).
- **The same ingredient on two lines, one optional and one not**: required, as 004 FR-005 already
  says for optional-missing.
- **`optional` present but not true or false** in the catalog: the line is required and the recipe
  loads (contract `catalog-format-v3.md`). The catalog check in CI still refuses to ship one.
- **`"optional": false` written out**: valid, and means required, the same as leaving it out.
- **A volume line so small it rounds to nothing in oz**: shown as `¼ oz`, never `0 oz`. No shipped
  line is under 10 ml.
- **A recipe with one volume line** in parts: that line is `1 part`.
- **A recipe with no volume lines** (only dashes, counts or unmeasured lines): the unit control is
  hidden, because switching would change nothing. No shipped recipe is like this.
- **A tie when rounding** (the Daiquiri's 25 ml is exactly 1¼ parts): rounds up, to `1½ parts`, on
  both platforms. The contract fixes the arithmetic so neither platform's rounding mode decides.
- **A saved favorite for a recipe the catalog no longer has**: ignored, not shown, and
  not deleted, like 002's orphaned pantry records.
- **Favorites or units can't be read** (the store fails): the catalog stays usable; recipes show
  oz, nothing shows as a favorite, and the failure is logged. A choice that can't be
  saved stays on screen until the app closes; the next launch shows what was last saved. No notice is shown in this feature.
- **The pantry has not been read yet**: recipe detail shows no ownership, but still marks each
  optional line `(Optional)` and speaks it, because the catalog states it.
- **The pantry has not been read yet** (004's ungrouped list): the favorites filter still applies
  to the ungrouped list.
- **Favorites filter on, two-pane layout, selected recipe not a favorite**: turning the filter on
  closes the detail. Folding or resizing afterwards never clears a selection by itself (001
  FR-011).
- **The same ingredient on two lines, only one marked optional**: only the marked line carries the
  `(Optional)` label.

## Requirements *(mandatory)*

### Functional Requirements

**Catalog format (shared by US1 and US2)**

- **FR-001**: The bundled catalog MUST move to format version 3, defined in
  `contracts/catalog-format-v3.md`, in one change to both platforms' copies, decoders and
  fixtures. A reader MUST refuse versions 1 and 2, as v2 refused v1.
- **FR-002**: A recipe line MAY carry `optional`. Only the boolean `true` means optional. Absent, `null`,
  `false` or any malformed value MUST mean required, and MUST NOT skip the recipe.
- **FR-003**: A recipe line's measure MUST be structured: a positive whole-number `amount` and,
  when the amount is a volume or a dash, a `unit` of `ml` or `dash`. An amount with no unit is a
  count. A line with neither has no measure. Free-text `measure` MUST NOT appear in v3.
- **FR-004**: In ml, every line MUST read exactly as it does in v2 today (`60 ml Bourbon`,
  `2 dashes Angostura bitters`, `1 Sugar cube`, `Orange peel`), so the default view of every
  recipe is unchanged.

**Optional items (US1)**

- **FR-005**: A line MUST be optional exactly when the catalog marks it optional. 004's
  `garnishesOptional` policy and its inferred rule MUST be removed on both platforms, with one
  place per platform still answering "is this line optional" for both the engine and the label.
- **FR-006**: The shipped catalog MUST mark optional the 17 lines that are optional under 004's
  rule today, plus the Margarita's salt rim and the Sidecar's sugar rim (19 lines). Every other
  line stays required, including the Sazerac's absinthe rinse and the Penicillin's Islay float.
- **FR-007**: The match engine's contract MUST move to `matchContractVersion` 2, with the shared
  fixture reworked so no case depends on the removed policy and at least one case proves that a
  marked line with a measure is optional and an unmarked garnish without one is required.

**Units (US2)**

- **FR-008**: Recipe detail MUST offer a choice of three units, `ml`, `oz` and `parts`, on both
  platforms, shown only when the recipe has at least one volume line. A choice MUST apply to every recipe at once, on
  detail and on the list's cards. Cards have no unit control of their own.
- **FR-009**: Conversion and rounding MUST follow `contracts/units.md` exactly on both platforms:
  1 oz = 30 ml, rounded half up to the nearest quarter ounce with a minimum of a quarter; parts
  relative to the recipe's smallest volume line, rounded half up to the nearest half part. The
  arithmetic MUST be done in whole numbers so no floating-point or rounding-mode difference can
  split the platforms.
- **FR-010**: Only `ml` lines convert. `dash` lines, counts and unmeasured lines MUST read the
  same in every unit.
- **FR-011**: Both platforms MUST pass every case of a shared unit fixture, for displayed text
  and spoken text.
- **FR-012**: The chosen unit MUST be one setting per owner, saved durably and shared by every recipe.
  Until the person chooses, every recipe MUST show oz (O11).
- **FR-013**: Converted lines MUST be exposed to assistive technology in words, using the spoken
  forms in `contracts/units.md`, on recipe detail and on the list's cards. The unit control MUST be announced
  with its selected value.

**Favorites (US3)**

- **FR-014**: A person MUST be able to mark and unmark a recipe as a favorite from its detail and
  from its row in the recipe list. Both controls MUST reflect a change at once, with the change
  applied to state before the write completes.
- **FR-015**: Favorites MUST be saved durably and per owner, and survive relaunch.
- **FR-016**: The recipe list MUST offer a favorites filter. When it is on, only favorites are
  listed, inside 004's groups and order, with empty groups hidden. It MUST be off at launch and
  MUST NOT be saved. When it hides the selected recipe, the detail MUST close if it is beside the
  list and MUST stay open if it is a screen of its own.
- **FR-017**: With the filter on and no favorites, the list MUST show the empty note in
  `contracts/copy.md` instead of an empty list, and MUST announce it to assistive technology
  when it appears, on both platforms.
- **FR-018**: The favorites filter MUST NOT change match results or next-bottle suggestions; it
  only narrows what the list shows.
- **FR-019**: Favorite state MUST be exposed to assistive technology in words on both controls
  and on the filter, strings in `contracts/copy.md`. The row's control MUST be reachable as an
  element separate from the card it is drawn on.

**Saved data (US2 and US3)**

- **FR-020**: The chosen unit and favorites are user data. Every record MUST carry a stable UUID,
  an `updatedAt` timestamp, a soft-delete marker and an owner reference from its first write
  (constitution Principle IV), and the store MUST behave as `contracts/recipe-preferences.md`
  says, on both platforms, behind one injectable boundary per platform.
- **FR-021**: A write that changes nothing MUST NOT write or advance `updatedAt`.
- **FR-022**: A favorite record for a recipe id the catalog does not contain MUST be ignored for display and
  MUST NOT be deleted.
- **FR-023**: If the preference store cannot be read or written, the catalog, the pantry and
  matching MUST keep working; recipes show oz and no favorites; the failure is logged on its own
  diagnostics channel. A choice whose save fails MUST stay on screen until the app closes or the
  person changes it, and MUST NOT be replaced by an older saved value (O12).

### Key Entities

- **Recipe line (v3)**: ingredient id; optional amount (positive whole number); optional unit
  (`ml` or `dash`); optional preparation; optional `optional` flag.
- **Display unit**: one of `ml`, `oz`, `parts`. Not stored in the catalog.
- **Favorite record**: one per owner and recipe. Its soft-delete marker says the recipe is not a
  favorite.
- **Unit preference record**: one per owner, holding the chosen display unit.
- **Favorites filter**: on or off, held in screen state only.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: In ml, every line of all 24 shipped recipes renders identically before and after
  the change, checked by a script over the whole catalog.
- **SC-002**: Both platforms pass every case of the shared match fixture (contract version 2) and
  the shared unit fixture with identical output.
- **SC-003**: A person can switch the unit, or favorite a recipe, in one tap from the place they
  are looking, and the change shows within the same frame.
- **SC-004**: The unit and favorites set before a restart are all still in place after it, on both
  platforms, asserted by store-level tests rather than assumed.
- **SC-005**: Making a line optional or required is a one-line change to the catalog, with no
  change to either engine.
- **SC-006**: With VoiceOver and TalkBack, every converted amount, favorite control and the
  filter is announced in words with no glyph read aloud.

## Assumptions

- The app's copy is English only, so fraction glyphs and spoken forms are English.
- "Each cocktail works with ml, oz or parts" means a person can switch any cocktail between the
  three, not that each recipe is authored in one fixed unit (★ decision A1).
- 1 oz is the bar convention of 30 ml, not the exact 29.57 ml (★ A3).
- Favorites and the chosen unit are kept on the device for the current owner, like the pantry. Sync is a
  later milestone; the record shapes are ready for it.
- The bundled catalog is the only source of recipes. There are no user-authored recipes yet.

## Dependencies

- **PR #54** (`52-lint-setup`): this branch is stacked on it, so new code meets its lint rules from
  the start. PR #31 (`004-match-ui`), whose policy, fixture and label code US1 rewrites, is on
  `main`.
- **PR #24** (`001-us3-two-pane`): the side-by-side half of FR-016's selection rule needs it. Until
  it is on this branch no layout shows list and detail together, so nothing closes the detail.
- **Constitution wording**: the constitution defines ready as "every ingredient present". 004's
  clarification already reads an optional line as not required; a small amendment PR changes
  the wording to "every required ingredient" (★ A2) before this feature's code merges.
- **PR #18** (`003-ui-components`, recipe card): US3's favorite control on a list row has to sit
  on whichever row or card is on `main` when it is built.

## Out of Scope

- A different unit for one recipe than for the rest, or a first unit picked from the device's
  region.
- Units other than ml, oz and parts (cl, barspoons, cups), and scaling a recipe
  beyond the quantity of 1 to 4 that `014-recipe-quantity` adds.
- Sorting favorites first, favorite counts, or sharing favorites.
- Saving the favorites filter between launches.
- A user-visible notice when preferences can't be saved (007 covers the pantry's notice).
- Sync of favorites and the chosen unit.
