# Feature Specification: Recipe Quantity and a Recipe Screen That Fits a Tablet

> **Record of feature 014.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `014-recipe-quantity` (spec PR #94, stacked on `012-ci-path-filters`)

**Created**: 2026-12-25

**Status**: Built (PRs #110, #111 and #112). Checks by hand with VoiceOver and TalkBack remain (T040).

**Input**: Issue #82, "Recipe screen: quantity control (1 to 4) and a better tablet layout", from
the review of #75. The issue already carries Collin's answers of 2026-12-24 (parts are multiplied
too; quantity multiplies the amount shown; it starts at 1 and isn't saved; recipe cards don't
change; parts keep nearest-half rounding; whole-number parts were dropped). Run overnight on
2026-12-25 under Collin's board instruction to run the Spec Kit flow on every item without a plan.

**Amends**: `008-recipe-options`, which lists "scaling a recipe up or down" as out of scope, and
its `contracts/units.md` (the measure arithmetic) with the shared unit fixture
`specs/contracts/fixtures/units/unit-cases.json`. How and why the amendment is a new feature
folder rather than an edit to 008 is decision A10 in [decisions.md](./decisions.md). The contract
change is in 008's `units.md`, version 3; [contracts/units-quantity.md](./contracts/units-quantity.md)
points there.

**Builds on**: 001 (recipe detail), 004 (match status line, `(Optional)` label), 005 (screenshot
scenarios), 008 (units, unit control, spoken measure table), 002's `contracts/layout.md` (how a
layout reads a hinge).

**Decisions**: every call made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there and
below.

## Clarifications

Collin was asleep while this was written, so every answer below marked ★ is a product call made
for Collin, with the recommended option taken, recorded in [decisions.md](./decisions.md) to
confirm or overturn. Answers marked **(Collin)** were already decided on the issue.
Unmarked answers are implementation-level calls, each with its reason in decisions.md.

### Session 2026-12-25, run 1 (what quantity does)

- **Q: What does the quantity count?** → ★ Drinks. Setting 2 shows what goes into two of this
  cocktail; it is spoken as `2 drinks` (A1). The recipe's steps don't change. FR-001, FR-009.
- **Q: How is a converted amount multiplied, the exact millilitres or what is on screen?** → What
  is on screen (Collin): ¾ oz × 4 = `3 oz`, 1½ parts × 2 = `3 parts`. In arithmetic terms, the
  rounded quarter ounces or half parts are multiplied, never the millilitres before rounding.
  FR-003, 008's `contracts/units.md`.
- **Q: Do parts change at all, since the ratio stays the same?** → Yes (Collin): parts are
  multiplied, so the control always does something visible. They keep 008's rounding to the
  nearest half; whole-number parts were considered and dropped. FR-004.
- **Q: Is the quantity saved, like the unit?** → No (Collin). It starts at 1 each time a recipe is
  opened. FR-001.
- **Q: Does a card in the recipe list follow the quantity?** → No (Collin). FR-007.

### Session 2026-12-25, run 2 (edges of quantity)

- **Q: A count authored as 1 ("1 Sugar cube", "1 Egg white") multiplied to 2 reads "2 Sugar
  cube". Is the wording changed?** → ★ Yes. When a count written as 1 is shown as more than 1, the
  last word of the line is made plural by a small fixed rule, so it reads `2 Sugar cubes`,
  `2 Egg whites` (A3). Lines written with a number above 1 ("6 Mint leaves") are already plural.
  FR-006.
- **Q: When is the quantity control shown?** → Whenever the recipe has at least one line with an
  amount: a volume, a spoon, dashes, drops, a shot or a count. It is hidden only when no line has an amount, because then
  it would change nothing (A4). This is independent of the unit control, which still shows only
  for volume lines. FR-002.
- **Q: When does the quantity go back to 1?** → ★ Each time a recipe is opened: from the list,
  after going back, or when another recipe is picked where list and detail sit side by side.
  While the same recipe stays open it keeps its value through a unit change, a favorite tap, a
  rotation, a fold or unfold, a window resize and the app going to the background (A7). FR-001.
- **Q: What happens to lines that have no amount at any quantity?** → They read the same, as they
  do in every unit (`Orange slice`). So do `A splash of`, `A pinch of` and `Top with` (A8). FR-003.
- **Q: What do the control and its buttons say to VoiceOver and TalkBack?** → ★ The control is
  named `Quantity` and its value is `1 drink` / `<n> drinks`; the buttons are `Decrease quantity`
  and `Increase quantity`, each also reporting the current value so pressing one announces the new
  one, and a button at its limit is announced as unavailable. Only the number is drawn between the
  two buttons (A2). FR-009, `contracts/copy.md`.

### Session 2026-12-25, run 3 (the tablet layout)

- **Q: What decides that ingredients and steps sit side by side?** → ★ The width the recipe is
  given, not the device: two columns when the recipe area is at least 600 points (iOS) or dp
  (Android) wide, the breakpoint where both platforms' window size classes stop calling a window
  compact; one column below it (A5). A phone turned sideways is wide enough, so it gets two
  columns too. Where #7 later puts the list beside the recipe, the recipe area is narrower than
  the window, which is why the width of the recipe area, not the window's class, decides (A13).
  FR-012.
- **Q: How does a hinge change it?** → Where a fully occluding vertical hinge (or other hardware
  region taller than wide) crosses the recipe, the columns split at its reported edges: ingredients
  before it, steps after it, nothing drawn beneath it. The split comes from the reported geometry,
  never from the middle of the screen, exactly as 002's `contracts/layout.md` requires (A14).
  FR-015.
- **Q: On a wide screen, what does a recipe with no steps show?** → ★ Only its ingredients, in the
  same leading column they would have beside steps, so lines still don't stretch across a tablet;
  the trailing column is left empty (A6). FR-014.
- **Q: Where do the title, the match status and #85's source line go in two columns?** → The name,
  descriptor and status line stay above both columns, full width; the source line stays last, below both columns (A15). FR-012.
- **Q: Where does the quantity sit relative to the unit control, and when do they stack?** → ★ On
  one line at the top of the ingredients, unit control first, quantity after it. When the two
  don't fit on one line (large text, a narrow column), the quantity moves onto its own line below
  the unit control (A9). FR-011.

### Session 2026-12-25, run 4

- **Q: In two columns, in what order does a screen reader go?** → Every ingredient (and the two
  controls) before the first step, never row by row across the columns (A16). FR-016.
- **Q: Does the two-column decision change with text size?** → No. Each column is at least 272
  wide at the breakpoint, close to the 280 minimum the ingredient grid uses, nothing has a fixed
  height, and text wraps (A17). FR-012.
- **Q: Does quantity change the "Optional" label, ownership marks, the match status, favorites,
  next-bottle suggestions or anything outside the ingredient lines?** → No. It changes only the
  measure text of ingredient lines on the recipe detail. FR-007.

### Session 2026-12-25, after the IBA catalog

- **Q: Three drinks name an amount in a step that isn't on an ingredient line (Canchanchara's and
  Mint Julep's water, Zombie's ice). What happens at quantity 2?** → ★ Steps don't change with the
  quantity (A1), so those three steps say the amount is **per drink** (A28). FR-019.
- **Q: Should a step state an amount at all?** → No (Collin, 2026-12-26). The amount belongs on the
  ingredient line, which follows the quantity, and the step names the ingredient: "Add the Angostura
  bitters", not "a dash of" (O8). The water and ice above aren't ingredients yet, so their steps keep
  "per drink" until #164 lists them (O9). FR-019.

### Session 2026-12-25, run 5

- No questions left that would change what a person sees, the contracts or the tests. Coverage:
  scope, behaviour, layout, accessibility, versioning and screenshots are Clear. Performance needs
  nothing new (a multiplication per line).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Make two, three or four of a cocktail (Priority: P1)

A person making drinks for friends opens a recipe and sets the quantity to the number of drinks.
Every amount on the recipe is multiplied, in whatever unit they read it in, and they pour from
what they see.

**Why this priority**: It is the new capability in the issue, and the only part that changes the
shared units contract. The layout work (US2) is presentation and can ship after it.

**Independent Test**: Open the Daiquiri in oz and set the quantity to 2: `4 oz`, `1½ oz`,
`4 barspoons`. Switch to ml: `120 ml`, `40 ml`, `4 barspoons`. Switch to parts: `6 parts`,
`2 parts`, `4 barspoons`. Go back and reopen the Daiquiri: the quantity is 1 again and the unit is
still parts.

**Acceptance Scenarios**:

1. **Given** any recipe opens, **When** its detail shows, **Then** the quantity is 1 and every line
   reads exactly as it does today.
2. **Given** a recipe in oz at quantity 1 showing `¾ oz`, **When** the person sets quantity 4,
   **Then** that line reads `3 oz`.
3. **Given** a recipe in parts showing `1½ parts`, **When** the person sets quantity 2, **Then**
   that line reads `3 parts`; the smallest line that read `1 part` reads `2 parts`.
4. **Given** a recipe in ml showing `60 ml`, **When** the person sets quantity 3, **Then** it reads
   `180 ml`.
5. **Given** lines with dashes and counts (`2 dashes Angostura bitters`, `6 Mint leaves`), **When**
   the quantity is 2, **Then** they read `4 dashes Angostura bitters` and `12 Mint leaves`.
6. **Given** a count written as 1 (`1 Sugar cube`, `1 Egg white`), **When** the quantity is 2 or
   more, **Then** it reads `2 Sugar cubes`, `2 Egg whites`.
7. **Given** a line with no amount (`Orange slice`, `Top with Soda water`), **When** the quantity changes, **Then** it
   reads the same.
8. **Given** the quantity is 1, **When** the person looks at the decrease button, **Then** it is
   unavailable; **given** 4, the increase button is unavailable.
9. **Given** a quantity of 3, **When** the person changes the unit, favorites the recipe, rotates,
   folds or resizes, **Then** the quantity is still 3.
10. **Given** a quantity of 3, **When** the person goes back and opens the same or another recipe,
    **Then** it shows quantity 1.
11. **Given** any quantity on the detail, **When** the person goes back to the list, **Then** every
    card reads as it did, in the chosen unit at quantity 1.
12. **Given** VoiceOver or TalkBack, **When** the control is reached, **Then** it is read as
    `Quantity, 2 drinks`, its buttons as `Decrease quantity` and `Increase quantity`, and each
    converted line is spoken in words at its multiplied value (`3 ounces`, `4 and a half parts`).
13. **Given** a recipe with dashes or counts but no volume line, **When** its detail shows,
    **Then** the quantity control shows on its own and the unit control does not.

---

### User Story 2 - A recipe screen that fits a tablet (Priority: P2)

On a tablet, an unfolded foldable or a phone turned sideways, the unit control is only as wide as
its three options, the quantity sits beside it, and the ingredients and steps sit side by side
instead of one long stretched column. On a foldable, the hinge falls between the two columns.

**Why this priority**: It fixes how the screen looks where it is widest, which the review of #75
flagged, but changes no behaviour or data, so it can follow US1.

**Independent Test**: On the iPad (1032 pt) and the Android expanded window (1333 dp), open the
Dry Martini: name and status line across the top, ingredients with the unit control and quantity on
the left, the three steps on the right, and the unit control no wider than its options. A recipe with no
steps (built in a test; every shipped one has steps) shows only its ingredients, in the left column. On the iPhone Duo open, the
hinge runs between the columns. On a phone held upright, everything is in one column as today.

**Acceptance Scenarios**:

1. **Given** any width, **When** a recipe's detail shows, **Then** the unit control is as wide as
   its options need and no wider (it never stretches across the screen), capped at the space
   available.
2. **Given** a recipe with both controls, **When** they fit on one line, **Then** the quantity sits
   after the unit control on the same line; **when** they don't, **Then** the quantity is on its own
   line below, and neither is cut off.
3. **Given** a recipe area at least 600 wide and a recipe with steps, **When** its detail shows,
   **Then** the ingredients (with the controls) are in a leading column and the steps in a trailing
   one, with the name, descriptor and status line above both.
4. **Given** a recipe area at least 600 wide and a recipe with no steps, **When** its detail shows,
   **Then** only the ingredients show, in the leading column, and no "Steps" heading appears.
5. **Given** a recipe area narrower than 600 and no hinge crossing it, **When** its detail shows,
   **Then** it is one column in today's order: ingredients, then steps.
6. **Given** an active vertical hinge crossing the recipe, **When** its detail shows, **Then** the
   ingredients end before the hinge's reported leading edge, the steps start after its trailing
   edge, and nothing is drawn beneath it, the name, descriptor, match status and source included.
7. **Given** two columns, **When** a screen reader moves through the screen, **Then** it reads every
   ingredient and both controls before the first step.
8. **Given** two columns and a recipe with a source, **When** the detail shows, **Then** the
   source line is last, below both columns.

---

### Edge Cases

- **Quantity at 4 with the smallest volume**: 3 ml is `¼ oz` at 1 and `1 oz` at 4, because the
  shown quarter is what is multiplied.
- **A recipe with one volume line in parts**: `1 part` at 1, `2 parts` at 2, `4 parts` at 4.
- **A recipe whose lines have no amounts at all**: no quantity control and no unit control. No
  shipped recipe is like this.
- **A recipe with dashes or counts but no volume**: quantity only. No shipped recipe is like this;
  it is asserted at the state layer.
- **"1 dash" × 2**: `2 dashes` (008's dash wording already pluralizes).
- **A count written as 1 whose last word ends in consonant + y** (a future "1 Cherry"): `2
  Cherries`. Ends in s, x, z, ch or sh: `es` (`2 Peaches`). Anything else: `s`.
- **Spoons and half millilitres**: `½ barspoon` × 3 is `1½ barspoons`, `¼ barspoon` × 4 is
  `1 barspoon`, `22.5 ml` × 2 is `45 ml`.
- **Quantity and the unit control on a recipe with no volume**: the unit control stays hidden; the
  quantity sits alone where the controls go.
- **Two columns and a hinge in the same window**: the hinge decides the split; the 600 rule does
  not move it.
- **A hinge that crosses the recipe leaving either side under 280 wide**: not produced by any
  shipping device. The hinge is then ignored and the width rule decides, which can draw beneath it;
  recorded as 002's `layout.md` records the same limit.
- **A horizontal hinge** (tabletop posture): does not split columns; the layout follows the width
  rule and the safe area keeps content clear, as on the ingredient list.
- **The app is killed while a quantity is showing**: the next launch opens at quantity 1 (nothing
  is saved).
- **The recipe-unavailable state** (#8): no controls, as today.

## Requirements *(mandatory)*

### Functional Requirements

**Quantity (US1)**

- **FR-001**: Recipe detail MUST offer a quantity from 1 to 4 on both platforms. It MUST be 1 each
  time a recipe is opened, MUST NOT be saved, and MUST keep its value while the same recipe stays
  open, through a unit change, a favorite tap, a rotation, a fold, a window resize and the app
  going to the background.
- **FR-002**: The quantity control MUST be shown when at least one of the recipe's lines has an
  amount (any unit that takes one, or a count) and hidden otherwise, independently of the unit control,
  which keeps 008's rule (shown only with a volume line).
- **FR-003**: The quantity MUST multiply the amount shown on every line with an amount, in every
  unit, as 008's `contracts/units.md` defines: millilitres, rounded quarter ounces, rounded half
  parts, spoons, dashes, drops, shots and counts. Lines with no amount MUST read the same at every quantity. The
  arithmetic MUST be in whole numbers on both platforms.
- **FR-004**: Parts MUST keep 008's rounding to the nearest half part, applied before multiplying.
  No other rounding is introduced.
- **FR-005**: The decrease button MUST be unavailable at 1 and the increase button at 4; no other
  value is reachable.
- **FR-006**: A count line written in the catalog with an amount of 1 and shown as more than 1 MUST
  make its last word plural by the rule in 008's `contracts/units.md`. No other line's wording
  changes.
- **FR-007**: The quantity MUST change only the measure text of the ingredient lines on recipe
  detail. Cards in the recipe list, the unit, favorites, the match status, `(Optional)` and
  ownership marks, and next-bottle suggestions MUST NOT change.
- **FR-008**: Both platforms MUST pass every case of the shared unit fixture, including its
  quantity and plural cases, for displayed and spoken text.
- **FR-009**: The quantity control MUST be exposed to assistive technology with the name, value and
  button names in `contracts/copy.md`; each button MUST report the current value, and a button at
  its limit MUST be announced as unavailable. Converted lines MUST be spoken in words at their
  multiplied value, from 008's spoken table.

**Layout (US2)**

- **FR-010**: The unit control MUST be only as wide as its three options need, capped at the width
  available, on both platforms.
- **FR-011**: The quantity control MUST sit after the unit control on one line when both fit, and
  on its own line below it when they don't. Neither control may be cut off at any text size.
- **FR-012**: When the recipe area is at least 600 points (iOS) or dp (Android) wide and the
  recipe has steps, ingredients (headed by the controls) MUST be in a leading column and steps in a
  trailing column, with the name, descriptor and match status above both and any later full-width
  line (the source line) below both, all full width except at a hinge (FR-015). Narrower, it MUST be one column in today's order. The
  decision MUST come from the recipe area's width and the reported hinge, never from device
  identity, model name or a hardcoded screen size, and MUST NOT change with text size.
- **FR-013**: The column split decision MUST pass a shared fixture of layout cases on both
  platforms (`contracts/detail-layout.md`).
- **FR-014**: When the recipe has no steps, a two-column width MUST show only the ingredients, in
  the leading column, with no "Steps" heading.
- **FR-015**: Where an active, fully occluding vertical hinge or hardware region crosses the recipe
  area, the columns MUST split at its reported edges with nothing beneath it, on both platforms,
  using each platform's own hinge API. The lines above and below the columns MUST then stay within the
  leading column's width.
- **FR-016**: In either layout, a screen reader MUST reach every ingredient and both controls
  before the first step.

**Records and evidence**

- **FR-017**: 008's spec MUST stop listing scaling as out of scope (pointing to this feature), and
  008's `units.md` MUST carry the quantity rules at the next `unitContractVersion`, with the shared
  unit fixture updated in the same change, on both platforms (constitution, Contract changes).
- **FR-018**: Committed screenshots MUST show the new detail at compact and expanded sizes on both
  platforms: every recipe-detail scenario re-rendered, one new scenario at quantity 2, and the
  iPhone Duo recipe-detail posture images retaken (merge gate 6).

- **FR-019**: A step MUST NOT state how much of an ingredient to use; it names the ingredient, and
  the amount is on the ingredient line. Garnish cuts ("half slice"), ratios in a mix and "fill with
  ice" are not amounts in this sense. Until #164 lists measured water and ice as ingredients, four
  steps are exceptions: the Canchanchara's and the Mint Julep's water and the Zombie's ice MUST say
  the amount is per drink, and the Old Fashioned keeps its unmeasured "splash of water".

### Key Entities

- **Quantity**: a whole number from 1 to 4, held in the recipe detail's screen state. Not stored,
  not synced, not in the catalog.
- **Detail layout**: one column, or two columns (with or without a hinge gutter), decided from the
  recipe area's width, the reported hinge and whether the recipe has steps.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: At quantity 1, every line of all 90 shipped recipes reads identically before and
  after this feature, in all three units, checked by the unit fixture and a whole-catalog test on
  both platforms.
- **SC-002**: Both platforms pass every case of the shared unit fixture (including quantity 2, 3
  and 4 cases) and the detail layout fixture with identical results.
- **SC-003**: Changing the quantity takes one tap and the new amounts show within the same frame.
- **SC-004**: On every expanded recipe-detail screenshot (five per platform), the unit control is no wider than its options and
  ingredients and steps are side by side; on the iPhone Duo partially open posture, no text is
  beneath the hinge. Opened flat, the crease is not a boundary (002 `layout.md`).
- **SC-005**: With VoiceOver and TalkBack, the quantity, both buttons and every multiplied amount
  are announced in words, with no glyph read aloud, and ingredients are read before steps.

## Assumptions

- The copy is English only (008), so the plural rule and the spoken words are English.
- "Quantity" means servings of the cocktail as written; the steps (shake, strain) are not
  rewritten for a batch.
- 600 is the compact/medium breakpoint of Material's window size classes; iPad and iPhone in
  landscape reach it, phones held upright don't.
- The bundled catalog is the only source of recipes.

## Dependencies

- **008 on `main`** (merged): the formatter, the unit control, the spoken table and the unit
  fixture this amends.
- **009** (source line, on `main`): the last line of the same screen; it goes below both columns
  (FR-012).
- **#7 / PR #24** (two-pane list and detail, draft, last updated Dec 20 before 008 merged): makes
  the recipe area narrower than the window at expanded sizes. FR-012's width rule already reads the
  recipe area, so nothing here changes when it lands; its screenshots will show the columns inside
  the pane.
- **010** (IBA catalog, PRs #55 and #102 to #105, this stack's base): half ml, spoons, drops, shots,
  splash, pinch and "top with", at `unitContractVersion` 2. This feature takes 3 (A11).
- **#14 / PRs #18, #27** (components and the "beautify" plan): restyles may touch the detail
  screen's colours; they don't change structure here.

## Out of Scope

- Quantities above 4 (Collin, issue #82).
- Showing the recipe list next to the recipe on a tablet (#7).
- Saving the quantity, or a quantity on recipe cards.
- Rewriting steps for a batch ("shake in two batches"), or glass and ice guidance.
- Whole-number parts (considered and dropped, Collin 2026-12-24).
- A plural form stored in the catalog (the alternative to A3; see decisions.md).
