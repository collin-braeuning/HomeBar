# Feature Specification: The Recipe List Beside a Recipe

**Feature Branch**: `142-two-pane-spec`

**Created**: 2026-12-26

**Status**: Draft

**Input**: Issue #7 (part 1, #142): on a wide window or an unfolded foldable, show the recipe list
and the selected recipe side by side, clear of the hinge. Issue #8: retire the recipe-unavailable
state, which nobody can reach once this is built.

**Replaces**: User Story 3 of [001](../001-recipe-catalog-browsing/spec.md), which was specified but
never built, and draft PR #24, which refreshed it before the area specs existed. PR #24's decisions
are carried over or changed in [decisions.md](./decisions.md).

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [recipes](../areas/recipes.md) | REC-001 to REC-005, REC-015 to REC-017, REC-024, REC-029, REC-031, REC-042, REC-052, REC-053, REC-055 | Changes REC-026, REC-027, REC-028, REC-030, REC-040, REC-045, REC-051. Removes REC-059, its three strings and its "Differences from the code" row. May remove REC-054 (FR-017) | Two panes; the prompt and its copy; the selected card; the pane boundary at a hinge |
| [app-shell](../areas/app-shell.md) | SHL-004, SHL-005, SHL-015, SHL-018, SHL-021 to SHL-024, SHL-026, SHL-028, SHL-029, SHL-032 to SHL-035 | Changes SHL-006 (what Android restores), SHL-010 (where the start recipe opens), SHL-012, SHL-017 and SHL-034 (their mentions of Android's separate recipe screen and the unavailable state). Closes the recipe-list half of the SHL-025 difference | none |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | The scenario and gate 6 rules | none | Every recipe image retaken |

[`expectations.md`](../contracts/expectations.md) also changes: "States only one platform can reach"
goes, and "Announcement copy is shared" stops naming the recipe-unavailable state.

## Clarifications

### Session 2026-12-26

- Q: Are the defaults carried from PR #24 or added here (A2 to A9 in [decisions.md](./decisions.md)) right, including removing Android's recipe-unavailable screen? → A: Yes, all of them (Collin).
- Q: When a screen reader user selects a drink with both panes showing, does the screen reader stay on the card or jump to the recipe? → A: It jumps to the recipe's name each time a different drink is selected, and never because of a fold or a return from Ingredients (Collin).
- Q: Does the app calculate the pane widths at a hinge, or does each platform's container place them? → A: The container places them, and we check that nothing overlaps the hinge (plan review, Collin). FR-013, FR-015.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Compare drinks without going back and forth (Priority: P1)

A person on a tablet or an unfolded foldable sees the recipe list and a recipe at the same time.
They tap one drink after another, and the recipe changes while the list stays where it is.

**Why this priority**: This is the feature. Today a wide window shows one stretched column.

**Independent Test**: On a wide window, open the app, select two recipes in turn, and see each one
beside a list that hasn't moved.

**Acceptance Scenarios**:

1. **Given** a wide window and nothing selected, **When** the list has loaded, **Then** the list is
   shown beside a prompt to choose a drink, and no recipe is chosen for the person.
2. **Given** both panes showing, **When** the person selects a card, **Then** that recipe replaces the
   prompt, the list keeps its scroll position, and the card is marked as selected. With a screen reader
   on, focus moves to the recipe's name.
3. **Given** a recipe beside the list at a quantity of 3, **When** the person selects another card,
   **Then** the new recipe shows at a quantity of 1.
4. **Given** a recipe beside the list, **When** the person selects its card again, **Then** nothing
   changes, its quantity included.
5. **Given** a wide window, **When** the catalog is loading, empty or can't be read, **Then** that
   state is shown alone, with no recipe pane and no prompt.
6. **Given** a phone in portrait, **When** the person selects a card, **Then** the recipe opens as a
   screen of its own and going back returns to the list, as today.

---

### User Story 2 - Fold, unfold or resize without losing your place (Priority: P1)

A person folds the device, unfolds it, rotates it or resizes the window. The recipe they were reading
is still there.

**Why this priority**: Losing the recipe on a fold makes two panes worse than one.

**Independent Test**: Select a recipe, set its quantity to 2, change between one pane and two in both
directions, and see the same recipe at 2 each time.

**Acceptance Scenarios**:

1. **Given** both panes and a recipe selected, **When** the window becomes narrow, **Then** the recipe
   fills the window, and going back returns to the list.
2. **Given** both panes and nothing selected, **When** the window becomes narrow, **Then** the list
   fills the window and the prompt is gone.
3. **Given** a recipe filling a narrow window, **When** the window becomes wide, **Then** the list
   appears beside that same recipe.
4. **Given** a recipe selected, **When** the person goes to Ingredients and back, **Then** the recipe
   is still selected, in one pane or two.
5. **Given** a recipe selected on Android, **When** the system ends the app in the background and
   later restores it, **Then** the recipe is still selected.

---

### User Story 3 - Nothing under the hinge (Priority: P1)

A person holds a foldable partly open. The list is on one side of the hinge and the recipe on the
other.

**Why this priority**: The constitution forbids content under a hinge (SHL-025), and the recipe list
breaks that rule today.

**Independent Test**: With an active hinge, compare each pane's frame with the hinge's reported edges and see
that neither crosses them.

**Acceptance Scenarios**:

1. **Given** both panes and an active vertical hinge crossing them, **When** the list and a recipe are
   shown, **Then** the list is wholly before the hinge, the recipe wholly after it, and nothing is drawn
   between its edges.
2. **Given** a hinge that isn't centred, **Then** the panes are unequal and still clear it.
3. **Given** an active vertical hinge, **When** the recipe list is loading, empty or can't be read,
   **Then** the message sits wholly on one side of the hinge.
4. **Given** a device opened flat that reports no active hinge, **Then** the platform's usual pane
   widths apply.

---

### User Story 4 - The favorites filter and the open recipe agree (Priority: P2)

A person has a recipe open beside the list and turns on the favorites filter.

**Why this priority**: 008 decided this case and left it waiting for two panes.

**Independent Test**: Open a recipe that isn't a favorite beside the list, turn the filter on, and see
the prompt.

**Acceptance Scenarios**:

1. **Given** a recipe beside the list that isn't a favorite, **When** the filter is turned on, **Then**
   the recipe closes and the prompt shows.
2. **Given** the filter on and a favorite open beside the list, **When** the person unfavorites it,
   **Then** it leaves the list and closes.
3. **Given** a recipe closed by the filter, **When** the filter is turned off, **Then** nothing is
   selected.
4. **Given** a recipe filling a narrow window, **When** it stops being listed, **Then** it stays open.

### Edge Cases

- **The window widens while one pane shows a recipe the filter hides**: the recipe stays open beside
  the list. Only a change to the filter or to a favorite closes a recipe, never a change of layout.
- **Marking an ingredient moves the open recipe to another group**: it stays open (REC-015).
- **The filter is on with nothing to list**: the favorites note shows in the list pane and the
  prompt in the recipe pane.
- **A recipe pane narrower than 600 inside a wide window**: the recipe uses one column. The pane's
  width decides, not the window's.
- **Android back with both panes showing**: it does what it does from the list. It never clears the
  selection.
- **Android restores a selection before the catalog has loaded**: the loading state shows alone, then
  the list with that recipe. If the recipe is no longer in the catalog, nothing is selected.
- **A debug start recipe**: it opens as a tap would, beside the list on a wide window.
- **Partly open (Collin, 2026-12-18)**: each platform may arrange the panes its own way, as long as
  nothing is under the hinge, nothing is clipped and the selection is kept.

## Requirements *(mandatory)*

### Functional Requirements

**Two panes**

- **FR-001**: On a window wide enough for two panes, the app MUST show the recipe list and the
  selected recipe side by side, list first. Each platform's own list-and-detail container decides what
  is wide enough, from the window and posture, never from the device's identity. A phone in portrait
  MUST show one pane; a tablet and an unfolded foldable MUST show two.
- **FR-002**: With one pane, the app MUST show the list or the recipe as it does today.
- **FR-003**: While the catalog is loading, empty or unreadable, that state MUST be shown alone, with
  no recipe pane and no prompt.
- **FR-004**: With two panes and nothing selected, the recipe pane MUST show the prompt under
  [Copy](#copy). It is not an error, isn't announced by itself, and can be scrolled when it doesn't fit.
- **FR-005**: With two panes, the selected recipe's card MUST be marked as selected, both visibly and
  to assistive technology, and never by colour alone. With one pane no card is marked.
- **FR-006**: With two panes, the recipe MUST NOT offer a way back, and assistive technology MUST reach
  the whole list pane before the recipe pane.
- **FR-021**: With two panes, when a person using a screen reader selects a different recipe, focus
  MUST move to that recipe's name. Selecting the same recipe, a change of layout, returning from
  Ingredients, a restore or a debug start recipe MUST NOT move it to the recipe. When a recipe closes
  because it is no longer listed (FR-011), focus stays where it is; if it was in the recipe, it moves to
  the prompt that replaces it.

**Selection**

- **FR-007**: The selection MUST survive any change of width or posture and a visit to Ingredients. On
  Android it MUST also survive the system ending and restoring the app, at a quantity of 1 as today.
  A new launch starts with nothing selected.
- **FR-008**: Going from two panes to one MUST leave the selected recipe showing, or the list when
  nothing is selected. Going from one to two MUST show the list beside the same recipe.
- **FR-009**: Only a recipe that loaded can be selected. A restored or requested id that didn't load
  MUST leave nothing selected.
- **FR-010**: Selecting a different recipe MUST set the quantity to 1 and show the
  recipe from its top. Selecting the same recipe, or changing the layout, MUST keep the quantity.
- **FR-011**: With two panes, when turning on the favorites filter or unfavoriting a recipe stops the
  selected recipe being listed, the selection MUST clear, and turning the filter off MUST NOT restore
  it. With one pane the recipe MUST stay open.
- **FR-012**: On Android, system back MUST clear the selection only when one pane is showing a recipe.

**The hinge**

- **FR-013**: When two panes show and a hinge that counts as a boundary (SHL-023) crosses them, each
  platform's container MUST place one pane on each side of it, and no part of either pane may be drawn
  between the hinge's reported edges, allowing one device pixel for rounding. Without one, the
  platform's default widths apply.
- **FR-014**: The recipe list's loading, empty and error states MUST be laid out wholly on one side of
  such a hinge: the wider side, or the leading side when they are equal.
- **FR-015**: Both platforms MUST choose the same side and width for those states in every case of one
  shared fixture.
- **FR-016**: One column or two inside a recipe MUST be decided from the recipe pane's width.
- **FR-017**: Once both platforms are built, the work MUST check whether an active hinge can still
  cross a recipe. If it can't on either platform, REC-054 and everything that exists only for it MUST
  be removed. If it can on one, the rule stays on both and the state that needs it is recorded.

**Retiring the recipe-unavailable state (#8)**

- **FR-018**: The recipe-unavailable state, its three strings and its tests MUST be removed from
  Android, and its rule and copy from the specs. iOS gains nothing.
- **FR-019**: Tests on both platforms MUST show that an unknown id, a skipped recipe and an unreadable
  catalog each leave nothing selected.
- **FR-020**: The copy check MUST pass with no string reported as not yet met.

### Copy

| Element | String |
|---|---|
| Prompt, heading | `Choose a drink` |
| Prompt, body | `Pick a recipe from the list to see how to make it.` |
| Prompt, announcement | `Choose a drink. Pick a recipe from the list to see how to make it.` |

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: On a wide window, a person goes from one recipe to another in one tap, with no step back.
- **SC-002**: The selected recipe and its quantity are kept in 100% of tested changes between one pane
  and two, on both platforms.
- **SC-003**: With an active hinge, no pane or full-screen recipe message overlaps it by more than one
  device pixel, measured on an
  iPhone Duo and an Android foldable, and no committed screenshot shows recipe content under one.
- **SC-004**: The copy check reports zero strings as not yet met.
- **SC-005**: With VoiceOver or TalkBack, a person can reach every card and the whole recipe on a wide
  window, lands on the recipe's name after selecting a card, can tell which card is selected, and meets no unlabelled element.
- **SC-006**: On a phone in portrait, no recipe screenshot changes.

## Assumptions

- The two platforms may disagree on some in-between windows, such as a phone in landscape.
- Scroll position stays with each platform's own list and isn't stored by the app (Collin, 2026-12-18).
- A hinge that leaves one side very narrow still splits the panes, because the alternative is content
  under it. No shipping device has one.
- The filters in the 015 draft will follow FR-011 when they are built.

## Out of Scope

- The ingredient list, including its full-screen messages, which still cross the hinge. Their part of
  the SHL-025 difference stays recorded.
- A control to close the recipe while both panes show.
- A new look for the recipe card (#14), beyond marking it as selected.
- Changing how the platforms join spoken ingredients (REC-020, #168).
