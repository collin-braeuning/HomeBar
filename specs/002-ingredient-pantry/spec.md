# Feature Specification: Ingredient Catalog & Pantry

**Feature Branch**: `002-ingredient-pantry`

**Created**: 2026-12-16

**Status**: US1 merged; US2 and US3 in review on `002-us2-us3-pantry-filtering` (PR #17)

**Input**: User description: "Add an ingredients list as well. This is setup so that we can
eventually create a 'bar' which is the cocktails that our ingredients can make. I will
eventually want to add filtering to both screens, but for now we can just do the one on the
ingredients screen."

## Clarifications

### Session 2026-12-16

- **Q: Does the ingredient catalog contain exactly the ingredients bundled recipes reference,
  or a wider curated set?** → A wider curated set. The catalog may contain ingredients no
  current recipe uses. The integrity gate (FR-021) is therefore **one-way containment** — every
  recipe reference MUST resolve — and not two-way equality. A person can own a bottle the app
  cannot yet build a drink from; that is an accepted state, not an error, and the eventual bar
  simply never counts it toward a match.
- **Q: What happens when a person taps an ingredient row?** → The row *is* the ownership
  control. There is no ingredient detail view in this feature, so it adds exactly one screen and
  does not inherit 001's list-detail, two-pane-selection, or detail-screenshot obligations. On a
  wide display the list reflows into multiple columns rather than growing a detail pane
  (FR-027). An ingredient detail view, and the "which cocktails use this" reverse lookup it
  would naturally contain, are deferred.
- **Q: Which category values make up the closed set?** → Eight: spirit, liqueur, mixer, juice,
  syrup, bitters, garnish, other. Juice and syrup are separated from mixer deliberately —
  lime juice and simple syrup appear in most recipes, and leaving both as "mixer" would make the
  category filter narrow almost nothing.
- **Q: What goes in the owner reference before accounts exist?** → A locally generated owner
  identifier, created once on first launch and stamped on every pantry record thereafter
  (FR-019a). Not null, and not a shared sentinel: when v3 brings accounts, claiming a device's
  pantry becomes an ownership remap rather than a data migration, and two devices' pantries stay
  distinguishable from each other.

### Session 2026-12-17

- **Q: The catalog names preparations of the same thing separately — `Lime juice`, `Lime wedge`,
  `Lime wheel`. Does each stay its own ingredient?** → **Garnish forms collapse into the base
  item; juice does not.** `Lime wedge` and `Lime wheel` become the ingredient `Lime`, while
  `Lime juice` stays its own ingredient, because bottled juice is a genuinely separate purchase
  from a bag of limes. The same rule applies to `Lemon peel`/`Lemon twist` → `Lemon`,
  `Orange peel`/`Orange slice` → `Orange`, `Mint leaves`/`Mint sprig` → `Mint`,
  `Sugar cube`/`Sugar rim` → `Sugar`, and `Salt rim` → `Salt`. Eleven names become six
  ingredients. The reason is the pantry: a person who owns limes should not have to tick three
  boxes, and the eventual bar must not call a drink unmakeable for want of a wheel they could
  cut in five seconds.
- **Q: Where does the preparation go, once it is no longer part of the name?** → **On the recipe
  line, as a new `preparation` field** (FR-005a). It could not go into `measure`: the recipe
  screen renders a line as measure-then-name, so `Orange` with a measure of `1 peel` would read
  "1 peel Orange". FR-008 forbids any visible change to the recipe screens, and a line of
  `[measure] [name] [preparation]` reproduces every current string exactly — `Orange peel`,
  `1 Sugar cube`, `8 Mint leaves`, `60 ml Bourbon`. The requirement therefore chose the design;
  it was not a free decision. It is also the right model independently: whether the lime arrives
  as a wheel or a wedge is a fact about the drink, not about the lime.

### Session 2026-12-18

- **Q: When someone sets a search term or filter on the ingredients destination, switches to
  the recipes destination, and comes back, is the narrowing still applied?** → **Yes. Filter
  criteria survive a destination switch**, on the same terms as scroll position and recipe
  selection (FR-025). The two platforms had diverged here — one kept the criteria in state that
  outlives the screen, the other only for as long as the screen was shown — and the requirement
  was silent, so neither behaviour could be called the defect.
  Making it explicit resolves that: `research.md` R10 already stated the rule as "what must
  survive a switch is each destination's state", and Principle III makes behaviour parity a
  contract rather than a coincidence. FR-016's non-persistence rule is unchanged — surviving a
  switch within a session is not persisting across launches.
- **Q: Does a row a person has not marked announce that it is not owned, or is the absence of
  the word the signal?** → **It announces it.** An unowned row reads `<name>, <category>, not
  owned`, matching the owned row's `<name>, <category>, owned`. Exposing the state by omitting a
  word is not exposing it: a sighted person sees an unfilled control, while a screen reader user
  hears only a name and a category and must infer the rest from the action label. FR-026 and
  SC-009 both say the state is exposed and heard, so the shorter label was the defect, not the
  requirement. The cost is accepted — two more words on most of the catalog's rows — because the
  alternative asks the listener to reason from a silence.
- **Q: FR-010 requires three distinct states, SC-008 names four, and `copy.md` writes five
  messages. Which count does the build have to prove?** → **Five distinguishable presentations,
  all five proven.** FR-010 now enumerates all five and SC-008 requires each to be reachable and
  distinct in automated verification. The gap mattered because SC-008 is what obliges a state to
  have a test: `Your bar is empty` fell outside the four it named, so it could have been replaced
  by `No matches` without a single assertion failing, while US3 Acceptance Scenario 6 demands the
  two stay distinct. Whether a platform models the empty bar as its own state or as a branch of
  "nothing matched" is left to implementation — `data-model.md` calls it a message rather than a
  state, which remains accurate — but the presentation MUST be distinct and MUST be asserted.
- **Q: SC-002 and SC-004 promise human stopwatch times that nothing in the project measures.
  How are they discharged?** → **Restated as structural proxies an automated test can assert.**
  Both were unfalsifiable as written: they named a person and a clock, appeared in no task, and
  were referenced nowhere outside this document, so merge gate 4 could be signed off with them
  neither met nor flagged. The replacement states the property that made the original time
  plausible — marking costs one activation and no confirmation, and search narrows per keystroke
  with no submission — which is checkable on both platforms and regresses loudly. What is
  deliberately given up is the human-time claim itself: a proxy can prove the interaction is
  cheap, not that someone was fast. A real usability pass is the only instrument for the latter,
  and it is not scheduled.

### Session 2026-12-20

- **Q: FR-018's durability is knowingly not met when the on-disk store cannot be opened, and PR
  #17 decided to log that case only. Is the person told?** → **Yes, by feature 007** (issue #22).
  FR-018 and SC-003 now name the exception and require the notice; `contracts/pantry.md` says what
  is shown for an unopenable store and for a failed write, and `contracts/copy.md` holds the
  strings. The durability promise is otherwise unchanged. Amended as a separate, deliberate spec
  change under the owner's instruction to spec #22, not as a side effect of implementing 002.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - See what the app knows about (Priority: P1)

A person who has been browsing cocktails wants to know what the app considers an ingredient.
They move to a second place in the app and see every ingredient it knows — bourbon, Campari,
lime juice, orange peel — each named the same way everywhere it appears, and each identified
as the kind of thing it is: a spirit, a liqueur, a mixer, a bitters, a garnish.

**Why this priority**: This is the foundation the other two stories stand on, and it is the
first time the app states that "Bourbon" is one thing rather than a word that happens to
appear in four recipes. A person who only ever reads this list has still learned the app's
vocabulary, which is what makes the eventual bar comprehensible.

**Independent Test**: Install the app with no network connection, move to the ingredients
destination, and scroll from the first entry to the last. Every entry shows a name and a
category, and every ingredient named in any recipe appears exactly once.

**Acceptance Scenarios**:

1. **Given** a freshly installed app and no network connection, **When** the person opens the
   ingredients destination, **Then** the full ingredient catalog is listed without any loading
   failure or empty screen.
2. **Given** the ingredient list is displayed, **When** the person scrolls to the end, **Then**
   every entry has rendered a name and a category, and no name appears twice.
3. **Given** a recipe that names an ingredient, **When** the person finds that ingredient in
   the ingredient list, **Then** the name shown in the list is the same name shown on the
   recipe.
4. **Given** the ingredient list is displayed, **When** the person increases the system text
   size to its maximum, **Then** all entry content remains legible and no text is clipped.

---

### User Story 2 - Record what is actually on my shelf (Priority: P2)

The person goes down the list marking what they own. They own bourbon, Angostura, and limes;
they do not own Chartreuse. They close the app, reopen it a day later, and their marks are
still there.

**Why this priority**: This is the half of the feature the bar is actually made of. Without
it the eventual "what can I make right now" question has no input. It is ranked below Story 1
because marking presupposes a list to mark, but it is the story that carries the structural
work — it is the first user-owned data this project has ever written.

**Independent Test**: Mark several ingredients as owned and several not, force-quit the app,
reopen it, and confirm every mark survived exactly as left. Then unmark one, force-quit,
reopen, and confirm it is still unmarked.

**Acceptance Scenarios**:

1. **Given** the ingredient list with nothing marked, **When** the person marks an ingredient
   as owned, **Then** that entry shows as owned immediately, without a confirmation step.
2. **Given** an ingredient marked as owned, **When** the person unmarks it, **Then** it shows
   as not owned immediately.
3. **Given** several ingredients marked, **When** the person force-quits and reopens the app,
   **Then** every mark is exactly as they left it.
4. **Given** an ingredient that was marked, then unmarked, **When** the person marks it again,
   **Then** it shows as owned and the app holds one record of it, not two.
5. **Given** the person is marking ingredients, **When** they have no network connection at
   any point, **Then** every mark is recorded and retained.
6. **Given** the ingredient list, **When** the person uses a screen reader, **Then** each entry
   announces its name, its category, and whether it is owned, and the control that changes
   that announces what it will do.

---

### User Story 3 - Find one ingredient in a long list (Priority: P3)

The list is long enough that scrolling it to find "orgeat" is tedious. The person types part
of a name and the list narrows as they type. They can also ask to see only spirits, or only
the things they already own, or both at once.

**Why this priority**: It is a comfort improvement over a list that is already complete and
usable, which is what makes it independently cuttable. It is also where the two halves of
this feature meet — filtering by what is owned is only possible because Story 2 exists — and
the pattern established here is the one the recipe screen will reuse when filtering is added
there.

**Independent Test**: Type a partial ingredient name and confirm the list narrows to matching
entries as each character is entered; clear the text and confirm the full list returns. Select
a category and confirm only that category's entries remain. Combine both and confirm the
result is the intersection.

**Acceptance Scenarios**:

1. **Given** the full ingredient list, **When** the person types part of an ingredient's name,
   **Then** only entries whose name contains that text remain, and the list updates as each
   character is typed.
2. **Given** a search term is entered, **When** the person clears it, **Then** the full list
   returns, subject to any category or ownership filter still applied.
3. **Given** the full ingredient list, **When** the person restricts to one or more categories,
   **Then** only entries in those categories remain.
4. **Given** a search term and a category restriction are both active, **When** the person
   looks at the list, **Then** it shows only entries satisfying both, never either alone.
5. **Given** filters are active, **When** no ingredient satisfies them, **Then** the app says
   that nothing matched the filters and offers a way to clear them — and does not present
   this as an empty or broken catalog.
6. **Given** filters are active, **When** the person restricts to what they own and they own
   nothing, **Then** the app says their bar is empty, distinctly from "nothing matched".
7. **Given** filters are active, **When** the display width or device posture changes, **Then**
   the filters and the search term survive the change unaltered.
8. **Given** filters are active, **When** the person uses a screen reader, **Then** the number
   of entries currently shown and the fact that a filter is narrowing the list are announced.

---

### Edge Cases

- **The ingredient catalog is empty.** The app must say so plainly, distinctly from a filter
  matching nothing, distinctly from an empty pantry under the owned filter, and distinctly from a
  catalog that could not be read. One message per presentation (FR-010); collapsing any two is a
  defect (precedent: 001 FR-006 / FR-007).
- **The catalog cannot be read or understood.** Same non-fatal, clearly-worded error treatment
  as the recipe catalog, on the same terms as 001 FR-007.
- **A single ingredient entry is malformed while the rest are valid.** The malformed entry is
  skipped, every other entry loads, and the skip is recorded where a test can see it — the
  rule already established for recipes by 001 FR-019 and FR-020, applied to the new entity.
- **A recipe references an ingredient the catalog does not contain.** This is the failure mode
  the whole reference scheme introduces, and it cannot be allowed to pass quietly. The recipe
  is treated as malformed and skipped, exactly as 001 FR-019 treats any other invalid recipe,
  and the skip names the dangling reference. Rendering the recipe with a gap where an
  ingredient should be was rejected: a cocktail missing a line is a wrong recipe presented as
  a right one, which is worse than a recipe that is absent. A build-time gate (FR-021) means a
  person should never encounter this, so the runtime behaviour exists to make the gate's
  failure loud rather than to be relied upon.
- **The person marks an ingredient, then the app is updated and that ingredient no longer
  exists in the catalog.** The mark must not crash the list, must not render as a nameless
  row, and must not silently vanish without being recorded. See FR-018.
- **The person marks an ingredient twice in rapid succession**, or taps the control while the
  previous write is still in flight. The end state must match the last action taken, and the
  app must hold one record for that ingredient, not two.
- **The person owns an ingredient no recipe uses.** Permitted by FR-029. It must list, filter,
  and mark exactly like any other ingredient, and must never be flagged as unusable, unmatched,
  or in need of attention. The eventual bar simply never counts it toward a drink.
- **Every ingredient is marked as owned.** The owned filter then shows the whole catalog, which
  is correct and must not be mistaken for "no filter applied".
- **Search text that matches nothing**, matches everything, is only whitespace, or contains
  punctuation or diacritics that the catalog spells differently. Matching rules are contracted
  rather than left to each platform's default string comparison — see FR-012.
- **Very long ingredient names**, at the largest supported text size, beside an ownership
  control. Content must wrap rather than truncate silently, and the control must remain
  reachable.
- **A hinge divides the display while the list is filtered.** No content beneath the hinge, and
  no loss of filter state (001 FR-010, FR-011).

## Requirements *(mandatory)*

### Functional Requirements

#### The ingredient catalog

- **FR-001**: System MUST ship a curated ingredient catalog inside the app binary, read-only
  and versioned, alongside the recipe catalog and on the same terms — no network, no runtime
  migration, no writes.
- **FR-002**: Each ingredient MUST carry a stable unique identifier that does not change across
  app versions, a canonical display name, and exactly one category.
- **FR-003**: System MUST display the full ingredient catalog as a scrollable list, showing
  each ingredient's name and category.
- **FR-004**: Every ingredient MUST appear exactly once in the list. The same bottle named two
  ways in two recipes is one ingredient, not two, and so are two preparations of the same
  physical item: a lime wedge and a lime wheel are both `Lime`. A preparation that is a separate
  purchase is **not** the same item — `Lime juice` is its own ingredient, because a person may
  own a bottle of it and no limes, or the reverse.
- **FR-005**: Each recipe's ingredient lines MUST reference an ingredient by its identifier and
  carry the measure for that recipe. The measure belongs to the recipe, not the ingredient —
  60 ml of bourbon is a fact about an Old Fashioned, not about bourbon.
- **FR-005a**: Each recipe's ingredient lines MUST be able to carry a preparation — `peel`,
  `wedge`, `cube`, `rim` — which is optional and belongs to the line for the same reason the
  measure does. A line MUST render as its measure, then the ingredient's canonical name, then
  its preparation, each omitted when absent, so that a line reads as it reads today.
- **FR-006**: The ingredient name shown anywhere in the app MUST be the canonical name from the
  ingredient catalog, so that the same ingredient is never displayed under two spellings.
- **FR-007**: The combined catalog format MUST carry an incremented format version identifier,
  and a reader MUST refuse a version it does not know rather than attempt a partial read.
- **FR-008**: Recipe detail and the recipe list MUST present exactly what they presented before
  this feature — every ingredient, its measure, its order, and absent measures rendered as
  absent. This change to how ingredients are stored MUST NOT be visible on the recipe screens.
- **FR-009**: The ingredient catalog MUST be read-only in this feature. No capability to add,
  rename, recategorise, or remove an ingredient may be present in the interface.
- **FR-010**: System MUST present five distinguishable presentations of the ingredient list,
  with the wording fixed in [`contracts/copy.md`](./contracts/copy.md), none of which MAY be
  collapsed into another: a populated list; an ingredient catalog containing no entries; a
  catalog that cannot be located or read; a filter that currently matches nothing; and the owned
  filter active while the person owns nothing at all. The last two are separate because one says
  the app is hiding ingredients it has and the other says the person has marked none — a reader
  told "no matches" when their bar is simply empty has been told to adjust a filter that is not
  the problem. Whether a platform models the fifth as its own state or as a branch of the fourth
  is an implementation choice; its presentation MUST be distinct either way.

#### Filtering the ingredient list

- **FR-011**: Users MUST be able to narrow the ingredient list by typing part of an ingredient
  name, with results updating as they type rather than on submission.
- **FR-012**: Name matching MUST ignore letter case, leading and trailing whitespace, and
  diacritics, and MUST match anywhere in the name rather than only at its start. These rules
  MUST be identical on both platforms and MUST be verified by shared fixtures rather than left
  to each platform's default string comparison.
- **FR-013**: Users MUST be able to restrict the list to one or more categories, and to clear
  that restriction.
- **FR-014**: Users MUST be able to restrict the list to ingredients they own, and to clear
  that restriction.
- **FR-015**: When more than one filter is active, System MUST show only the ingredients
  satisfying all of them, and MUST make visible that the list is being narrowed, including to
  assistive technology.
- **FR-016**: Filter state MUST survive a change in display width, a change in device posture,
  and a move to another top-level destination and back (FR-025). It MUST NOT be persisted across
  app launches — a new session starts with the whole list. Surviving a switch within a running
  session and persisting across launches are different claims, and only the first is required.

#### The pantry

- **FR-017**: Users MUST be able to mark any catalog ingredient as owned and to unmark it, from
  the ingredient list, with the change taking effect immediately and without confirmation.
- **FR-018**: Pantry marks MUST survive app termination, device restart, and app update. A mark
  for an ingredient no longer present in the catalog MUST NOT crash or corrupt the list, MUST
  NOT render as an entry with no name, and MUST be recorded through the diagnostic mechanism
  rather than discarded silently. **One exception:** when the on-disk store cannot be opened, the
  session runs on a temporary store and marks made in it do not survive termination
  ([`contracts/pantry.md`](./contracts/pantry.md#when-the-store-fails)). That case MUST be
  reported on the diagnostics channel and the person MUST be told, on the ingredient list, for the
  rest of the session ([007 FR-001](../007-pantry-store-failure-notice/spec.md)). It is never
  absorbed silently.
- **FR-019**: Every pantry record MUST carry a stable unique identifier, a last-modified
  timestamp, a soft-deletion marker, and an owner reference, from the first record written.
  Unmarking an ingredient MUST set the deletion marker rather than erase the record, so that a
  later device can learn the ingredient was removed rather than merely never added.
- **FR-019a**: System MUST generate a stable owner identifier once, on first launch, and stamp
  it on every pantry record it writes. The identifier MUST survive app termination and update,
  MUST NOT be null, and MUST NOT be a value shared across installations — two devices MUST be
  distinguishable by it, so that a later account can claim one device's pantry without a data
  migration and without merging two devices' records into one.
- **FR-020**: At most one undeleted pantry record MUST exist per ingredient per owner.
  Re-marking a previously unmarked ingredient MUST revive its existing record rather than
  create a second one.

#### Parity, integrity, and navigation

- **FR-021**: An automated check MUST fail the build if any recipe references an ingredient
  identifier the ingredient catalog does not contain. A dangling reference MUST NOT be
  discoverable only by a person opening the app.
- **FR-022**: Ingredient catalog content MUST be identical on both platforms, and any
  divergence MUST fail an automated check before a change can merge, on the same terms as the
  recipe catalog.
- **FR-023**: System MUST skip any individual ingredient entry it cannot interpret, present
  every remaining entry, and record the skip where an automated test can assert it, on a
  channel distinct from recipe skips.
- **FR-024**: The stored shape change MUST ship with a versioned, tested migration path, and
  both platforms MUST apply it in this milestone.
- **FR-025**: The ingredients list MUST be reachable as a top-level destination alongside the
  recipe catalog, using each platform's own idiom for top-level navigation. Moving between
  destinations MUST preserve each destination's own state: each list's scroll position, the
  recipe selection, and the ingredient list's filter criteria and search term (FR-016). Holding
  that state only while a destination is on screen does not satisfy this — it MUST survive the
  destination not being shown, however each platform chooses to keep it.
- **FR-026**: All ingredient list content and controls MUST remain legible and operable at the
  largest system text size the platform supports, and every entry MUST expose its name, its
  category, and its ownership state to assistive technology. Ownership MUST be stated in **both**
  states, owned and not owned, with the wording fixed in
  [`contracts/copy.md`](./contracts/copy.md). The absence of the word does not satisfy this: a
  state a listener can only infer from what was not said is not exposed.
- **FR-027**: On a display wider than a phone, the ingredient list MUST use the available width
  by reflowing into multiple columns rather than presenting one narrow column centred in empty
  space. The number of columns MUST follow from the width available, never from device identity
  or a hardcoded dimension, and content MUST NOT render beneath a hinge division or hardware
  occlusion. Because FR-030 removes detail navigation, this destination MUST NOT adopt a
  list-detail arrangement.
- **FR-028**: System MUST operate fully with no network connection at any point. No part of
  this feature may depend on a remote service.
- **FR-029**: The ingredient catalog MAY contain ingredients that no bundled recipe references.
  Such an ingredient MUST be listed, filterable, and markable as owned on the same terms as any
  other, and owning one MUST NOT be presented as an error or an incomplete state. FR-021's
  integrity gate is therefore one-way: it MUST fail on a reference that does not resolve, and
  MUST NOT fail on an ingredient that nothing references.
- **FR-030**: An ingredient row MUST have exactly one interaction: marking it owned or not
  owned. Selecting a row MUST NOT navigate anywhere, and this feature MUST NOT add an ingredient
  detail view. The whole row MUST be the control, so the target is large enough to use without
  precision and so assistive technology announces one action rather than two.

### Key Entities

- **Ingredient**: One thing that goes in a drink, named once for the whole app. Carries a
  stable unique identifier, a canonical display name, and a category. Belongs to the bundled,
  read-only catalog tier; it is not user data and never carries ownership or deletion state of
  its own.
- **Ingredient Category**: The kind of thing an ingredient is — the axis the category filter
  sorts on. A closed set of eight values, fixed by the catalog format: spirit, liqueur, mixer,
  juice, syrup, bitters, garnish, other. Adding a ninth is a format change. Juice and syrup are
  deliberately separate from mixer because together they account for a large share of the
  catalog, and folding them in would leave the category filter narrowing almost nothing.
- **Recipe Ingredient Line**: One line of a recipe — which ingredient, how much, and where in
  the order. References exactly one Ingredient and belongs to exactly one Recipe. Replaces the
  free-text ingredient name established in 001.
- **Pantry Record**: The record that a person owns an ingredient. Carries its own stable unique
  identifier, a reference to exactly one Ingredient, a last-modified timestamp, a soft-deletion
  marker, and an owner reference. Belongs to the user-data tier — written locally first, never
  bundled.
- **Local Owner**: The identity that owns this device's pantry before accounts exist. A single
  identifier generated once on first launch and never changed, distinct per installation. It has
  no profile, no name, and no user-visible presence; it exists so that every pantry record is
  attributable from the first write (FR-019a).
- **Filter Criteria**: The current narrowing of the ingredient list — a search term, a set of
  categories, and whether to restrict to owned ingredients. Transient session state; never
  persisted.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Reaching the full ingredient list requires no account, no setup step, and no
  network call: the catalog is read from the app binary, and nothing on the path to first paint
  waits on a remote service or a permission prompt. Proven automatically on both platforms, and
  observed in the offline launch walk. The time this is expected to take — well under a second —
  is a consequence of that structure rather than an independently asserted number, for the reason
  recorded for SC-002 and SC-004.
- **SC-001a**: No schema migration runs on the path to first paint. This is **not** satisfied by
  the pantry having no migration today. Both platforms open the pantry store synchronously while
  reaching first paint — on iOS `PantryClient.liveValue` is resolved inside the reducer, and the
  Room database is reached the same way — so the first schema version that needs a migration puts
  one on that path without any requirement changing. Discharging this means either that the store
  open is off the first-paint path, or that migrations are proven not to run there; a reading of
  today's code showing no migration exists is evidence of the schema's age, not of this criterion.
  **Owed at the first pantry schema version 2, not before**, and deliberately recorded now because
  the cost of noticing it later is a user-visible regression in a release that changed no
  requirement.
- **SC-002**: Recording ownership costs one activation per ingredient and nothing else: marking
  or unmarking is a single activation of the row, with no confirmation step, no edit mode to
  enter or leave, and no navigation away from the list. Marking ten ingredients therefore takes
  ten activations, proven automatically on both platforms.
- **SC-003**: 100% of pantry marks survive force-quit, device restart, and app update, with no
  mark lost and no duplicate record created, in every session whose on-disk store opened. In a
  session that could not open it (FR-018's one exception), marks are lost at termination and the
  person has been told so (007 SC-002). Force-quit is asserted at the store layer on both
  platforms (`pantry.md` P8); device restart and app update cannot be driven by a test and are
  walked in `quickstart.md`, which is what makes all three claims checkable rather than only the
  one a test can reach.
- **SC-004**: Any ingredient in the catalog is reachable by typing characters from its own name:
  search narrows on each character entered, with no submission step, and every catalog name is
  matched by every substring of its normalised form. Proven automatically against the whole
  shipped catalog, at any catalog size this feature ships.
- **SC-005**: Every ingredient referenced by any bundled recipe resolves to exactly one
  ingredient catalog entry, proven automatically; zero dangling references and zero duplicate
  names can reach the default branch. Ingredients that no recipe references are permitted and do
  not fail the check (FR-029).
- **SC-006**: The two platforms' ingredient catalogs are provably identical, and both produce
  identical results for every shared name-matching and filter fixture, with zero reliance on a
  person noticing a difference.
- **SC-007**: The recipe list and recipe detail screens show identical content before and after
  the stored shape change, proven by the existing fixture suite passing unchanged in substance
  on both platforms.
- **SC-008**: All five distinguishable presentations — populated, empty catalog, unreadable
  catalog, filter matching nothing, and owned filter with an empty pantry — are reachable and
  distinct in automated verification on both platforms, so none can regress unnoticed and none
  can be silently served by another's copy.
- **SC-009**: A person using a screen reader can reach every ingredient, hear its name,
  category, and ownership state, change that state, and hear how many entries a filter has left
  showing, with no element announced as unlabelled.
- **SC-010**: Changing display width, folding the device, or moving to the other top-level
  destination and back never loses a filter, a search term, or a scroll position, in 100% of
  tested transitions, on both platforms.
- **SC-011**: An ingredient catalog containing one unreadable entry still presents every other
  entry, on both platforms, with no error shown to the person and the skip recorded where an
  automated test can assert it.

## Assumptions

- **Catalog size**: Roughly 60 to 80 ingredients — the distinct set the existing ~24 recipes
  draw on, plus the common bottles a home bar holds that those recipes happen not to use
  (FR-029). Large enough that search and category filtering earn their place, small enough to
  author by hand with clean provenance. The superset is bounded by judgment rather than by a
  rule, so it is a number to defend in review rather than a target to fill.
- **Binary ownership.** A person either has an ingredient or does not. No quantities, no
  "running low", no bottle sizes, no expiry. This was decided deliberately: the match engine
  this feature exists to enable resolves presence, not volume, so a quantity would be recorded
  and never read.
- **No user-authored ingredients.** A person cannot add an ingredient the catalog does not
  contain. Authoring arrives with recipe authoring in v2, and sharing its data path is the
  reason to wait rather than build a second one now.
- **The pantry is local and per-device.** Two devices owned by the same person hold two
  unrelated pantries until v3 brings accounts. The record shape in FR-019 is what makes that a
  deferral rather than a rewrite.
- **Filtering is added to the ingredients screen only.** The recipe screens are unchanged in
  this feature, by explicit instruction. The filtering pattern established here is expected to
  be reused there, which is a reason to get it right rather than a reason to do it twice.
- **No images.** Ingredients are text-only, for the same reasons 001 gave for recipes.
- **Names are matched with one transliteration, not a general one.** `ß` is expanded to `ss`, so
  `weiss` finds `Weißbier` — identically on both platforms. Other non-decomposable letters —
  `ø`, `ł`, `æ` — are not expanded, so `rodgrod` does not find `Rødgrød`. Both platforms behave
  identically either way, so this is a limitation rather than a parity defect; it is tracked as
  `TODO(ASCII_NAME_REACHABILITY)` rather than scheduled, because no ingredient in the shipped
  catalog has such a name. It becomes real if one is authored, or when v2 lets people name their
  own ingredients.
- **No ingredient substitutions or equivalence.** Rye is not bourbon, and the app will not
  claim it is. Substitution is a product judgment with its own design problem and is not
  required by the match engine's three tiers.
- **Platform-specific implementation is deliberately absent from this document.** The
  constitution already fixes the architectures, the adaptive APIs, the persistence choices, and
  the testing obligations on each platform. Those belong in `plan.md`.

## Dependencies

- `.specify/memory/constitution.md` v3.0.0 governs this feature. Principle III (contract
  parity), Principle IV (offline-first, sync-ready data — binding for the first time, since
  this is the first user-owned data in the project), Principle V (behaviour tested at the state
  layer), Principle VI (reference slice convention), and Principle VII (ship narrow and
  finished) all bind directly.
- **This feature changes a contract.** Moving recipe ingredient lines from free text to
  identifier references alters `specs/contracts/`. Under the
  constitution's contract-change rule this MUST bump the format version, update both platforms'
  decoders and fixtures in the same milestone, and include a migration for every persisted
  shape it affects. It is not a change that can land on one platform first.
- **Feature 001 is the reference slice** under Principle VI. This feature MUST follow its file
  layout, naming, test structure, and dependency wiring, or justify each deviation here and in
  `plan.md`. Where this feature establishes a pattern 001 lacks — persistence, filtering — and
  that pattern is better, the reference slice MUST be updated to match rather than left stale.
- **The diagnostics contract** at `specs/contracts/diagnostics.md`
  is extended, not replaced: ingredient skips (FR-023) and orphaned pantry marks (FR-018) need
  channels distinct from the recipe channels, for the same reason FR-020 and FR-021 of 001
  needed separating. `TODO(REMOTE_DIAGNOSTICS)` remains open and is not reopened here.
- **The behaviour-parity contract** at
  `specs/contracts/expectations.md` is the precedent this feature's
  name-matching and filter fixtures follow. Its own history is the argument: parity of data was
  contracted, parity of behaviour was not, and four defects followed.
- **Merge gate 6** requires current screenshots of every touched screen at both compact and
  expanded window sizes on both platforms. This feature adds at least one screen and changes
  the app's top-level navigation, so existing recipe screenshots are invalidated and MUST be
  retaken.
- **`TODO(ANDROID_DI_MECHANISM)`** was resolved as "not yet" during 001's planning, on the
  grounds that constructor injection sufficed. This feature adds a persistent store to both a
  presenter and a repository, which is the kind of growth that reopens the question. Planning
  MUST revisit it rather than inherit the earlier answer.
- **The first persistent store on both platforms.** SwiftData and Room have been deferred
  through 001 as unnecessary; FR-017 and FR-018 require them. This is new infrastructure, not
  an extension of existing infrastructure, and the plan MUST treat it as such.

## Out of Scope

- **The bar itself** — matching a pantry against recipes, the three availability tiers, and the
  "what can I make right now" and "what am I one ingredient away from" questions. This feature
  builds the inputs that question needs and deliberately stops there.
- An ingredient detail view, and the "which cocktails use this ingredient" reverse lookup it
  would naturally contain (FR-030). The reverse lookup needs no match engine and is expected to
  arrive with the bar.
- Filtering, searching, or sorting the recipe screens
- Ingredient quantities, bottle sizes, stock levels, and expiry
- User-authored or user-edited ingredients, and ingredient substitution or equivalence
- Shopping lists and "ingredients to buy"
- Any backend, account, or synchronisation; the pantry is local until v3
- Server Driven UI
- Ingredient imagery or any image assets
