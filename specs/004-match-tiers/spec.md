# Feature Specification: Match Tiers & the "Almost Make" List

> **Record of feature 004.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `004-match-ui` (PR #31), which also contains the engine work from `003-match-tiers` (PR #15), named before this feature was renumbered to 004

**Created**: 2026-12-18

**Status**: Implemented on both platforms; device checks and screenshots remain (tasks.md, Phase 6)

> **Amended by 008** (`specs/008-recipe-options/`, issue #48): a line is optional because the
> catalog marks it, not by the garnish rule this feature first shipped. FR-006, SC-005 and the rim
> assumption below say so; the clarifications keep the original answers as history.

**Input**: User description: "We also could use some work on figuring out the matching
algorithm, as well as the list of cocktails a user could almost make if they had 1/2 more
ingredients." Later: "No amendment needed for the 2 away bit."

**Builds on**: `002-ingredient-pantry` (the ingredient catalog, catalog format v2, the pantry
and its owned set), which has merged. Renumbered from 003 to
004 on 2026-12-18 because the UI components feature also took 003 (Collin's choice).

## Clarifications

### Session 2026-12-18

- **Q: The constitution allows exactly three tiers (ready, missing-one, unavailable). Does a
  list of drinks two ingredients away need a fourth tier, and so an amendment?** → No amendment
  (Collin, 2026-12-18). The three contract tiers are unchanged and remain the only tiers. Every
  non-ready result already carries the full list of what is missing, so "two away" is a
  *presentation group* inside the unavailable tier: the unavailable results whose missing list
  has exactly two entries. It is not a tier, the engine does not return it as one, and the
  boundary between missing-one and unavailable is exactly where the constitution puts it.
- **Q: Do substitutes count, e.g. any bourbon for "whiskey", or rye for bourbon?** → No.
  Already decided by 002's Assumptions: "No ingredient substitutions or equivalence. Rye is not
  bourbon, and the app will not claim it is." Matching is by exact ingredient id. FR-016 keeps
  the engine shaped so a later substitution feature changes data, not the algorithm.
- **Q: Do staples (ice, water, sugar) block a drink?** → Answerable from the catalog. Ice and
  water are not catalog ingredients, so no recipe line can require them and they never block.
  Sugar is a catalog ingredient (category `syrup`) and is required where a recipe lists it; a
  person marks it owned like anything else. There is no implicit-staples list.
- **Q: Do garnishes block a drink?** → No: "Garnish being optional makes sense" (Collin,
  2026-12-18). A line is **optional** when its ingredient's category is `garnish` *and* the line
  has no measure; everything else is required. The rule sits behind one named setting so it can
  be flipped without touching the algorithm. See FR-006 and research R1 for why the obvious rule
  ("garnish category is optional") is wrong — it would make a Mojito ready without its mint.
  This also settles how "every ingredient present" in the constitution's matching semantics is
  read here: an optional garnish line is not a required ingredient. *(Since 008 the catalog marks
  each optional line and there is no setting; FR-006.)*

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See what I can make right now (Priority: P1)

A person who has marked what they own opens the recipe list and sees the drinks grouped by how
close they are: the ones they can make now first, then the ones one ingredient away, then two
away, then the rest. A recipe's detail says which of its ingredients they have and which they
don't.

**Why this priority**: This is the "bar" 002 was built toward, and the constitution's v1 scope
(Principle VII) names "catalog with match tiers". Without it the pantry records data nobody
uses.

**Independent Test**: With a pantry containing gin, Campari and sweet vermouth, the Negroni
appears under Ready, the Boulevardier appears under One away naming Bourbon, and a recipe
needing three things the person lacks appears under Not yet.

**Acceptance Scenarios**:

1. **Given** the person owns every required ingredient of a recipe, **When** the recipe list
   shows, **Then** the recipe is in the Ready group.
2. **Given** the person lacks exactly one required ingredient of a recipe, **When** the list
   shows, **Then** the recipe is in the One away group and its row names the missing
   ingredient.
3. **Given** the person lacks exactly two required ingredients, **When** the list shows,
   **Then** the recipe is in the Two away group and its row names both.
4. **Given** the person lacks three or more, **When** the list shows, **Then** the recipe is in
   the Not yet group and its row names nothing.
5. **Given** a recipe's detail is open, **When** it shows, **Then** every ingredient line says
   whether it is owned, and the detail states the recipe's group in words.
6. **Given** the person marks or unmarks an ingredient anywhere in the app, **When** they return
   to the recipe list, **Then** every group reflects the change with no reload or restart.

---

### User Story 2 - See what I could almost make, best first (Priority: P2)

A person looks at the One away and Two away groups and sees the drinks where one bottle gets
them the most first, with the missing ingredients named.

**Why this priority**: Listing near misses is useful; ordering them so the most rewarding
purchase rises to the top is what makes the list worth reading. It depends on US1's grouping.

**Independent Test**: Run the shared fixture `specs/contracts/fixtures/match/match-cases.json`
case `one-away-ordered-by-unlock-score`: both Campari drinks lead One away because Campari
finishes two drinks, ahead of the Gimlet whose missing syrup finishes one.

**Acceptance Scenarios**:

1. **Given** two One away recipes missing different ingredients, **When** one missing ingredient
   would finish more recipes than the other, **Then** the recipe missing it is listed first.
2. **Given** two near-miss recipes with equal scores, **When** they are listed, **Then** they
   are ordered by their missing ingredient names, then by catalog order.
3. **Given** the same pantry and catalog, **When** the list is computed on iOS and on Android,
   **Then** the order is identical.

---

### User Story 3 - Know which bottle to buy next (Priority: P3, cuttable)

A person sees up to three suggested ingredients, each with how many drinks it would finish.

**Why this priority**: It answers "what should I buy?" directly, but it is a new surface. The
engine computes it in this feature so both platforms agree on it; whether it ships in v1's UI
is a scope call under Principle VII. Cutting the UI leaves US1 and US2 intact.

**Independent Test**: Fixture case `next-bottles-capped-at-three` suggests Campari, Tonic water,
Simple syrup, in that order, and leaves Angostura bitters off.

**Acceptance Scenarios**:

1. **Given** no unowned ingredient would finish any recipe, **When** suggestions are computed,
   **Then** there are none and the surface is hidden.
2. **Given** four or more ingredients would each finish a recipe, **When** suggestions are
   computed, **Then** exactly three are shown, ranked per FR-013.

---

### Edge Cases

- **Empty pantry**: every recipe is still listed. Nothing is Ready. Drinks needing one or two
  ingredients appear in their near-miss groups. A note points the person to the ingredients
  screen (copy in `contracts/copy.md`).
- **Everything owned**: every recipe is Ready, in catalog order; the near-miss groups and
  suggestions are hidden.
- **Pantry not read yet**: the list shows recipes in catalog order with no groups and no
  badges. It never shows a flash of "Not yet" for everything while the pantry loads.
- **Pantry cannot be read**: the list shows recipes ungrouped, as in the previous case, plus a
  non-fatal notice. The catalog stays usable. Copy in `contracts/copy.md`.
- **A later pantry read fails** after the owned set has been read: the groups already showing
  stay, with a notice that they may be out of date. The next successful read updates the groups
  and clears the notice.
- **Owned ids the engine cannot use**: an owned ingredient id that the catalog does not contain
  (an orphaned pantry record, 002 FR-024) or that no recipe uses changes no result.
- **A recipe lists the same ingredient twice**: it is needed once and named once.
- **A recipe whose every line is optional**: it is Ready for everyone. No shipped recipe is like
  this; the rule exists so the engine has no undefined case.
- **Skipped recipes** (002/001 decoder skips): never matched, never listed.
- **Pantry changes while the list is open**: groups recompute immediately; the selected recipe
  stays selected even if it moves group, and on a two-pane layout its detail stays open.
- **A garnish the person lacks**, under the default setting: the recipe can be Ready, and its
  detail still lists the garnish as not owned and marks it optional.

## Requirements *(mandatory)*

### Functional Requirements

**The engine** (one pure function per platform, contract in `contracts/match-engine.md`)

- **FR-001**: Each platform MUST provide one pure match function taking the decoded catalog,
  the owned ingredient id set and the match policy, returning a result for every decoded recipe.
  It MUST do no I/O and hold no state.
- **FR-002**: A recipe's **required set** MUST be the distinct ingredient ids of its required
  lines. A duplicated line counts once.
- **FR-003**: A recipe's **missing list** MUST be its required set minus the owned set, sorted by
  normalised ingredient name (002 `filtering.md` normalisation), then by id.
- **FR-004**: The tier MUST be `ready` when the missing list is empty, `missingOne` when it has
  exactly one entry, and `unavailable` otherwise. No other tier exists (constitution, Matching
  semantics).
- **FR-005**: Each result MUST also carry its **optional-missing list**: optional lines'
  ingredient ids not owned, excluding any id that is also required, sorted as FR-003. It never
  affects the tier.
- **FR-006**: A line MUST be optional exactly when the catalog marks it optional (008 FR-005,
  `catalog-format-v3.md`). A missing or malformed mark means required. Its ingredient's category and its measure MUST NOT decide it. Each
  platform MUST answer the question in one place that the engine and the recipe detail both ask.
- **FR-007**: Owned ids that the catalog does not contain, or that no recipe requires, MUST NOT
  change any result.

**Grouping and order**

- **FR-008**: Results MUST be presented in four groups, in this order: **Ready** (tier
  `ready`), **One away** (tier `missingOne`), **Two away** (tier `unavailable` with exactly two
  missing), **Not yet** (tier `unavailable` with three or more). Two away and Not yet are
  presentation groups within one tier, not tiers.
- **FR-009**: Ready and Not yet MUST keep catalog order (001's ordering rule).
- **FR-010**: One away and Two away MUST be ordered by **unlock score** descending, where a
  recipe's score is the number of non-ready recipes whose missing set is a subset of this
  recipe's missing set (itself included). Ties MUST break by the missing list's normalised names
  compared element by element, then by catalog order.
- **FR-011**: The engine MUST return the groups already ordered. Platforms MUST NOT re-sort.
- **FR-012**: Groups with no recipes MUST be hidden, header included.

**Next bottle** (US3)

- **FR-013**: The engine MUST return up to three **next-bottle** suggestions. A candidate is an
  unowned ingredient that some recipe requires and whose purchase alone would make at least one
  recipe ready. Rank by recipes made ready, descending; then by the number of recipes whose
  missing list contains it ("closer"), descending; then by normalised name, then id.

**State and UI**

- **FR-014**: Match results MUST be derived state, recomputed from the catalog and the owned set
  whenever either changes. They MUST NOT be stored (Principle II).
- **FR-015**: Until the owned set has been read once, the recipe list MUST show recipes
  ungrouped in catalog order with no tier badges. If the read fails, the same, plus the
  non-fatal notice in `contracts/copy.md`. If a later read fails, the list MUST keep the groups
  from the last owned set read and show the out-of-date notice in `contracts/copy.md` instead.
  A successful read MUST clear either notice.
- **FR-016**: The engine MUST evaluate a line as satisfied when any id in its acceptable set is
  owned, where in this feature the acceptable set is exactly the line's own ingredient id. This
  keeps a later substitution feature a data change.
- **FR-017**: A near-miss row MUST name its missing ingredients by catalog name. The recipe
  detail MUST mark each line owned or not, and mark optional lines as optional.
- **FR-018**: Group headers and per-row tier status MUST be exposed to assistive technology in
  words, not colour or icon alone; strings in `contracts/copy.md`, identical on both platforms.
- **FR-019**: Both platforms MUST pass every case in
  `specs/contracts/fixtures/match/match-cases.json`, for groups, order, missing lists,
  optional-missing lists, unlock scores and next-bottle suggestions, under each case's policy.

### Key Entities

- **Optional line**: a recipe line whose catalog entry carries `"optional": true`.
- **Match result**: recipe id, tier, missing ingredient ids (ordered), optional-missing ids
  (ordered), unlock score (near-miss groups only). Derived, never stored.
- **Match groups**: the four ordered lists of FR-008.
- **Next-bottle suggestion**: ingredient id, recipes made ready, recipes brought closer.
- **Owned set**: 002's — the ingredient ids with an undeleted pantry record.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Both platforms pass every case of the shared match fixture with identical output.
- **SC-002**: With the shipped catalog (24 recipes), recomputing matches after a pantry change
  takes under 16 ms on each platform's minimum supported OS version, so groups update within one
  frame. The minimum is set by the dependencies and platform APIs the app uses, not by a device.
- **SC-003**: A person with a pantry can name every drink they can make, and the one ingredient
  that would add the most drinks, without opening any recipe.
- **SC-004**: No result changes when a pantry contains orphaned or unreferenced ingredient ids.
- **SC-005**: Making a line optional or required is a one-line change to the catalog, with no change
  to either engine or to the fixture.

## Assumptions

- Matching is by exact ingredient id; there is no equivalence or substitution (002).
- Garnish forms are already collapsed to their base ingredient by catalog format v2 (Lime
  wedge/wheel → Lime), so owning Lime satisfies every lime garnish.
- Rims (Salt on the Margarita, Sugar on the Sidecar) are optional because the catalog marks those
  lines (008 FR-006), whatever category their ingredients have.
- The catalog is small (24 recipes, 76 ingredients) and bundled; the engine needs no indexing.

## Dependencies

- **002 US2 (pantry marking and the owned set)**, merged. The state and UI work needs it; the
  engine, its fixture and its gate do not.
- 002's `normalizeIngredientName` is reused for every name-based ordering.

## Out of Scope

- Substitutions and ingredient equivalence.
- Shopping lists, quantities, running low.
- Recipe search and filtering, and restyled recipe cards (separate, already-specced work).
- Any change to the catalog format. The `optional` field FR-006 reads is defined by 008.
