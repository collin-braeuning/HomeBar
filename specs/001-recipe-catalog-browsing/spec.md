# Feature Specification: Recipe Catalog Browsing

> **Record of feature 001.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `001-recipe-catalog-browsing`

**Created**: 2026-12-16

**Status**: Draft

**Input**: User description: "Recipe catalog browsing — the first product slice and the project's reference slice (Constitution Principle VI). A user opens HomeBar and sees the bundled cocktail catalog as a scrollable list of cards. Selecting a card opens recipe detail. No pantry, no matching tiers, no authoring — catalog is read-only in this slice."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Browse the catalog (Priority: P1)

A person opens HomeBar for the first time, with no account and no setup, and immediately
sees what cocktails the app knows about. They scroll through a list of cards, each naming
a drink, describing it in a phrase, and listing what goes into it.

**Why this priority**: This is the entire value of the slice standing alone. A person who
only ever scrolls the list has still learned what the app contains and can decide whether
it is worth their time. It is also the only story that must exist before any other can.

**Independent Test**: Install the app on a device with no network connection, open it, and
scroll from the first entry to the last. Every entry displays a name, a descriptor, and its
principal ingredients.

**Acceptance Scenarios**:

1. **Given** a freshly installed app and no network connection, **When** the person opens
   it, **Then** the full catalog is listed without any loading failure or empty screen.
2. **Given** the catalog is displayed, **When** the person scrolls to the end, **Then**
   every entry has rendered a name, a descriptor, and its principal ingredients.
3. **Given** the catalog is displayed, **When** the person increases the system text size
   to its maximum, **Then** all card content remains legible and no text is clipped.

---

### User Story 2 - Read a full recipe (Priority: P2)

Having found a drink that interests them, the person selects it and reads how to make it:
every ingredient with its measure, and the preparation steps in order.

**Why this priority**: Browsing without being able to read a recipe is a catalogue, not a
bar tool. This is what makes the list actionable, but it depends on Story 1 existing first.

**Independent Test**: From the list, select any entry and confirm the full ingredient list
with measures and the ordered preparation steps are shown, then return to the list.

**Acceptance Scenarios**:

1. **Given** the catalog list, **When** the person selects an entry, **Then** that drink's
   full recipe is displayed with every ingredient, its measure, and ordered steps.
2. **Given** a recipe is displayed on a narrow screen, **When** the person goes back,
   **Then** the list reappears at the scroll position they left it at.
3. **Given** a recipe is displayed, **When** the person uses a screen reader, **Then**
   the drink name, each ingredient with its measure, and each step are announced in order.

---

### User Story 3 - Review recipes without losing the list (Priority: P3)

On a screen wide enough for two panes — an unfolded foldable, a tablet, or a landscape
device — the person sees the list and the selected recipe at the same time, and can move
between drinks without the list disappearing.

**Why this priority**: It is a genuine comfort improvement rather than a prerequisite, and
the app is complete without it on a phone-sized screen. It is also the slice's proof that
layout responds to the space available.

**Independent Test**: Open the app on a wide display, select an entry, and confirm the list
remains visible beside the recipe; select a second entry and confirm the recipe pane
changes while the list stays put.

**Acceptance Scenarios**:

1. **Given** a display wide enough for two panes, **When** the catalog opens, **Then** the
   list and a recipe pane are shown side by side.
2. **Given** two panes are shown and no recipe has been chosen, **When** the person looks
   at the recipe pane, **Then** it invites them to choose a drink rather than showing blank
   space or an arbitrary recipe.
3. **Given** two panes are shown with a recipe displayed, **When** the person selects a
   different entry, **Then** the recipe pane updates and the list keeps its scroll position.
4. **Given** a foldable device with a hinge dividing the display, **When** the catalog is
   shown, **Then** no text or interactive element is rendered beneath the hinge.
5. **Given** a display showing two panes, **When** the display becomes narrow (the device
   folds, or the window is resized), **Then** the layout becomes a single pane without
   losing the person's current selection.

---

### Edge Cases

- **The catalog is empty.** The app must say so plainly rather than showing a blank list.
- **The catalog cannot be read or understood.** The app must show a clear, non-fatal error
  rather than crashing or showing an empty list that looks like a legitimate empty catalog.
  These two states must be visually and semantically distinct.
- **A single recipe is malformed while the rest are valid.** The malformed entry is skipped
  and the rest of the catalog is presented. One drink with a bad field must never cost a
  person access to the other twenty-three, and must never produce a full-screen error.

  **PARTLY RESOLVED(CATALOG_DECODE_OBSERVABILITY)** by
  [`contracts/diagnostics.md`](../contracts/diagnostics.md), which settles all four points
  below and adds the catalog-level channel this list did not anticipate (FR-021). What is
  settled is *what* is recorded and that a test can observe it. What is **not** settled is
  where it goes in production: both platforms write to a device log no one can read from a
  shipped build. See `TODO(REMOTE_DIAGNOSTICS)`. Retained for the record, because the four
  questions are the right ones to ask of any later diagnostic channel:
  - *What is recorded* — the entry's identifier if it was readable, its position in the
    catalog, the field that failed, and the reason. An entry too broken to identify must
    still be recorded by position.
  - *Where it goes* — the platform diagnostic channel on each side, named explicitly, so
    both platforms are observable in the same way without sharing an abstraction.
  - *How it is verified* — a state-layer test on each platform that feeds in a catalog with
    one bad entry and asserts both that the good entries loaded and that the skip was
    reported. A skip that no test can observe is a silent failure with extra steps.
  - *Whether a person is told* — the current assumption is no, because a bundled catalog is
    the developer's defect and not the person's problem. Revisit if user-authored recipes in
    v2 make this a condition people can cause themselves.

  Silent data loss is prevented independently of this mechanism: the per-platform decode test
  asserts the expected recipe count (FR-013), so a skipped entry fails the build even if its
  diagnostic goes unread.
- **A recipe has no preparation steps, or an ingredient has no measure** (a garnish, a rinse).
  The recipe must still render without blank rows or placeholder artifacts.
- **The person is on the recipe pane when the device folds.** Selection must survive the
  layout change.
- **Very long drink names or ingredient lists.** Content must wrap rather than truncate
  silently, at every supported text size.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: System MUST display the complete bundled cocktail catalog as a scrollable list
  when the app opens.
- **FR-002**: Each list entry MUST show the drink's name, a short descriptor, and its
  principal ingredients.
- **FR-003**: Users MUST be able to select any list entry to view that drink's full recipe.
- **FR-004**: Recipe detail MUST show every ingredient with its measure, and the preparation
  steps in their intended order.
- **FR-005**: System MUST operate fully with no network connection at any point. No feature
  in this slice may depend on a remote service.
- **FR-006**: System MUST present a distinct empty state when the catalog contains no entries.
- **FR-007**: System MUST present a distinct, non-fatal error state when the catalog as a
  whole cannot be located or read, and MUST NOT present that condition as an empty catalog.
  This covers only catalog-level failure; individual unreadable entries are governed by
  FR-019.
- **FR-008**: On a display wide enough for two panes, System MUST show the list and the
  selected recipe simultaneously.
- **FR-009**: On a narrow display, System MUST show the list and recipe one at a time, and
  MUST restore the person's prior scroll position when they return to the list.
- **FR-010**: System MUST NOT render content beneath a hinge division or other hardware
  occlusion.
- **FR-011**: System MUST preserve the person's current selection across a change in
  available display width or device posture.
- **FR-012**: When two panes are shown and no drink has been selected, System MUST display a
  prompt to choose one rather than blank space or an arbitrarily chosen recipe.
- **FR-013**: Catalog content MUST be identical on both platforms, and any divergence between
  them MUST fail an automated check before a change can merge.
- **FR-014**: All catalog and recipe content MUST remain legible and operable at the largest
  system text size the platform supports.
- **FR-015**: Every list entry and every recipe MUST expose a meaningful description to
  assistive technology, including each ingredient with its measure and each ordered step.
- **FR-016**: Each recipe record MUST carry a stable unique identifier, a last-modified
  timestamp, a deletion marker, and an owner reference, so that later synchronisation does
  not require a data migration.
- **FR-017**: The catalog MUST carry a format version identifier, so a later format change
  can be detected rather than silently misread.
- **FR-018**: The catalog MUST be read-only in this slice. No capability to add, edit, or
  remove a recipe may be present in the interface.
- **FR-019**: System MUST skip any individual catalog entry it cannot interpret and present
  every remaining entry. A malformed entry MUST NOT prevent the catalog from loading and
  MUST NOT surface as an error state to the person using the app.
- **FR-020**: System MUST record every skipped entry through a diagnostic mechanism.
  Skipping MUST NOT be silent and MUST be observable from an automated test on both
  platforms. The channels, their payloads, their ordering, and their privacy annotations are
  settled by [`contracts/diagnostics.md`](../contracts/diagnostics.md). **Delivery is
  device-local only** — see `TODO(REMOTE_DIAGNOSTICS)` there; this requirement is satisfied
  for test observability, not for production observability.
- **FR-021**: System MUST record a catalog-level failure through the same diagnostic
  mechanism, on a channel distinct from skipped entries. A catalog that cannot be read at all
  MUST NOT be shown to a person and left unrecorded. FR-020 governs one dropped entry; this
  governs the whole file being unusable, and the two MUST NOT share a channel, because one
  leaves a usable app and the other does not.
- **FR-022**: When a specific recipe cannot be shown — because it is not in the catalog, was
  skipped, or the catalog could not be read — System MUST say so distinctly from a
  catalog-level failure. Wording that blames the catalog MUST NOT be reused for a single
  missing recipe, since the catalog may have loaded completely and only that one recipe be
  absent. Whether every platform can reach this condition depends on its navigation model;
  see *States only one platform can reach* in
  [`contracts/expectations.md`](../contracts/expectations.md).

### Key Entities

- **Catalog**: The complete set of drinks shipped with a given app version. Carries a format
  version. Has no identity of its own beyond the app version that contains it.
- **Recipe**: A single cocktail. Carries a stable unique identifier, a display name, a short
  descriptor, an ordered list of ingredient entries, an ordered list of preparation steps, a
  last-modified timestamp, a deletion marker, and an owner reference.
- **Ingredient Entry**: One line of a recipe — what goes in, and how much. The measure may be
  absent (a garnish, a rinse). Belongs to exactly one recipe and carries its position in the
  list.
- **Preparation Step**: One instruction, carrying its position in the sequence. Belongs to
  exactly one recipe.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A person with no account, no setup, and no network connection sees the full
  catalog within 1 second of opening the app.
- **SC-002**: A person asked to find a named drink and read its full recipe completes the
  task in under 15 seconds on first use, without instruction.
- **SC-003**: 100% of catalog entries render their name, descriptor, ingredients with
  measures, and ordered steps with no clipped or truncated text, at every system text size
  the platform supports.
- **SC-004**: The two platforms' catalogs are provably identical; any divergence is detected
  automatically and blocks a merge, with zero reliance on a person noticing.
- **SC-005**: On a display wide enough for two panes, a person reviews a recipe and returns
  attention to the list in zero navigation steps.
- **SC-006**: Changing display width or folding the device never loses the person's selection
  or scroll position, in 100% of tested transitions.
- **SC-007**: A person using a screen reader can reach every drink in the catalog and hear
  its complete recipe, with no element announced as unlabelled.
- **SC-008**: Both the empty state and the error state are reachable and visually distinct in
  automated verification, so neither can regress unnoticed.
- **SC-009**: A catalog containing one unreadable entry still presents every other entry, on
  both platforms, with no error shown to the person and the skip recorded where an automated
  test can assert it.

## Assumptions

- **Catalog size**: Approximately 24 hand-authored classic cocktails. Large enough to make
  scrolling and layout real, small enough that authoring does not dominate the work. The
  catalog is authored for this project rather than imported, keeping provenance clean.
  *[Note, 2026-12-24: issue #50 proposes replacing the catalog with the IBA Official Cocktails,
  imported from a published dataset. 009 (`specs/009-recipe-source/`) adds a `source` on every
  recipe so provenance is stated per recipe rather than assumed here.]*
- **No search, filter, or sort.** With roughly 24 entries, scrolling is sufficient. Adding
  search here would expand the slice without testing anything the slice exists to test.
  *[Note, 2026-12-24: 010 (`specs/010-iba-catalog/`) grows the catalog to the 90 IBA Official
  Cocktails. Search stays out of scope there too (010 A18).]*
- **No images.** Recipes are text-only in this slice. Sourcing and licensing drink
  photography is a separate concern with its own legal footprint, and the adaptive layout
  work is fully exercised by text.
- **Catalog ships inside the app**, delivered per app version, as established by the
  constitution. There is no mechanism to update it without shipping a new build.
- **Ownership and deletion fields are present but inert.** Every bundled recipe is owned by
  the catalog itself and none are deleted; the fields exist so the schema does not change
  when authoring and sync arrive in later milestones.
- **Platform-specific implementation is deliberately absent from this document.** The
  constitution already mandates the architectures, the adaptive layout APIs, and the testing
  obligations for each platform. Those belong in `plan.md`, not in a specification that
  should remain readable as a statement of user-facing intent.

## Dependencies

- `.specify/memory/constitution.md` v2.0.0 governs this feature. Principle III (platform
  native with contract parity), Principle IV (offline-first, sync-ready data), Principle V
  (behaviour tested at the state layer), Principle VI (reference slice convention), and
  Principle VII (ship narrow and finished) all bind directly.
- This feature is designated the project's **reference slice** under Principle VI. Patterns
  it establishes will be copied by every later feature, which raises the bar for its
  structure beyond what its size suggests.
- Merge gate 6 requires current screenshots of every touched screen, at both compact and
  expanded window sizes, on both platforms, committed under `docs/screenshots/`. Producing
  them is part of this feature's work. (Gate 6 previously mandated automated snapshot
  coverage; constitution v2.0.0 removed that requirement — see its Sync Impact Report.)
- The Android dependency-injection mechanism (`TODO(ANDROID_DI_MECHANISM)` in the
  constitution) remains deliberately open. Planning resolved it as "not yet": the catalog
  repository is injected through its constructor, which already satisfies the constitution's
  requirement that every presenter dependency be test-overridable. See `research.md` for the
  trigger condition that would reopen it.
- **CATALOG_DECODE_OBSERVABILITY is partly resolved** by
  [`contracts/diagnostics.md`](../contracts/diagnostics.md). Partial catalog loading (FR-019)
  is only safe if skipped entries are recorded somewhere a test can see; both channels are now
  contracted, injectable, and asserted on both platforms. They are **not** readable in
  production — delivery is device-local, deferred to v3 as `TODO(REMOTE_DIAGNOSTICS)`. The
  distinction matters: partial loading is safe today because the catalog is bundled and CI
  gates it, not because anyone could see a field report.
- **TODO(REMOTE_DIAGNOSTICS)** is open. Remote delivery and crash reporting land at v3 with
  accounts; v2 is defined as having no backend. `TODO(ANDROID_DI_MECHANISM)` also stays open,
  and is no longer coupled to observability — diagnostics is constructor-injected on Android
  without a container.

## Out of Scope

- The pantry, ingredient matching, and the three availability tiers
- User authoring, editing, and sharing of recipes
- Any backend, account, or synchronisation
- Server Driven UI
- Search, filtering, sorting, and favourites
- Drink photography or any image assets
