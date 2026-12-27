# Feature Specification: Screen Reader Parity

**Feature Branch**: `181-screen-reader-parity-spec`

**Created**: 2026-12-27

**Status**: Draft

**Input**: Issue #168: announcements, the category label and spoken ingredients differ between iOS and
Android.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [app-shell](../areas/app-shell.md) | SHL-029, SHL-032, SHL-034, SHL-035 | Closes the SHL-034 difference; the rule gains when an announcement is made | none |
| [pantry](../areas/pantry.md) | PAN-012, PAN-014 to PAN-017, PAN-019, PAN-031, PAN-033 | Changes PAN-018 (when it is announced, and its order after the narrowing text) and PAN-029 (the label's text, and that it may be spoken only). Closes both differences | none |
| [recipes](../areas/recipes.md) | REC-002, REC-003, REC-019 | Changes REC-020 (how the list is joined). Closes its difference | none |

One string changes: the category control's label, from `Categories` to `Filter by category`, on both
platforms. No string is added, and every announcement is already in the areas' Copy sections.

## Clarifications

### Session 2026-12-27

- Q: How are the spoken ingredients on a card joined: commas only, or commas and "and"? → A: However
  the system joins a list on each platform (Collin). iOS already does this, so Android changes.
- Q: Is Android's category label spoken only, or also visible? → A: Spoken only (Collin).
- Q: Does `Categories` tell a person the chips are filters? → A: No. The label becomes
  `Filter by category` on both platforms (Collin).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Hear that a list is empty or broken (Priority: P1)

A person using VoiceOver opens a list that has nothing to show, or that couldn't be read. They hear
so when the message appears, without searching the screen for it, as a TalkBack user does today.

**Why this priority**: Without it, a VoiceOver user can't tell an empty list from one that is still
loading, or that their filters have hidden everything.

**Independent Test**: With VoiceOver on, bring up each message on both lists and listen, without
touching the screen.

**Acceptance Scenarios**:

1. **Given** the recipe list or the ingredient list, **When** its empty message appears, **Then** its
   announcement is spoken after anything already being said.
2. **Given** either list, **When** its error message appears, **Then** its announcement is spoken at
   once, beginning `Error. `.
3. **Given** a loaded ingredient list, **When** a filter leaves nothing to show, **Then** the narrowing
   text is spoken, and then the nothing-matched or empty-bar message.
4. **Given** a nothing-matched message on screen, **When** the person types another letter and still
   nothing matches, **Then** the message is not spoken again.

---

### User Story 2 - Know what the category chips are (Priority: P2)

A person using a screen reader reaches the category control and hears `Filter by category`, so `Spirit`
or `Mixer` is understood as a filter. Today TalkBack says nothing for the group, and VoiceOver says only
`Categories`.

**Why this priority**: The controls work today, but nothing says what they are for.

**Independent Test**: With TalkBack on, move from the search field to the chips and listen. With
VoiceOver on, move to the category menu and listen.

**Acceptance Scenarios**:

1. **Given** the ingredient list on Android, **When** TalkBack reaches the category chips, **Then**
   `Filter by category` is exposed for the group, before its first chip.
2. **Given** the same screen, **When** a person looks at it, **Then** it looks as it did before.
3. **Given** the `Owned only` chip, **When** TalkBack reaches it, **Then** it isn't part of the
   `Filter by category` group.
4. **Given** the ingredient list on iOS, **When** VoiceOver reaches the category menu, **Then** its label
   is `Filter by category`.

---

### User Story 3 - Hear a card's ingredients as a sentence (Priority: P3)

A person using TalkBack hears a card's ingredients joined the way their device joins any list, as a
VoiceOver user does today.

**Why this priority**: The ingredients are already read in full. Only the joining differs.

**Independent Test**: Read the label of a card with one, two and three ingredients on each platform.

**Acceptance Scenarios**:

1. **Given** a device set to US English and a recipe of three lines, **When** its card is read,
   **Then** the list is `A, B, and C`.
2. **Given** the same device, **When** the recipe has two lines or one, **Then** the list is `A and B`
   or `A`.
3. **Given** a device set to UK English, **When** a card with three lines is read, **Then** the list is
   `A, B and C`.

### Edge Cases

- **The message changes while on screen** (nothing matched becomes an empty bar): the new one is
  announced.
- **Leaving for the other destination and coming back**: the message appears again, so it is announced
  again.
- **Folding, rotating or resizing** with a message on screen: nothing is announced again.
- **A device set to a language the app isn't translated into**: the joining word stays English, like
  the rest of the label.
- **No screen reader running**: nothing changes.

## Requirements *(mandatory)*

### Functional Requirements

**Announcements**

- **FR-001**: On both platforms, the recipe list's empty message, and the ingredient list's
  empty-catalog, nothing-matched and empty-bar messages, MUST be announced politely when they appear:
  after current speech, never cutting it off.
- **FR-002**: On both platforms, the recipe list's and the ingredient list's error messages MUST be
  announced assertively when they appear.
- **FR-003**: What is announced MUST be the message's announcement string from its area's Copy section.
- **FR-004**: A message MUST be announced once each time it appears or is replaced by a different one,
  and not again while the same message stays on screen, including through a change of width or posture.
- **FR-005**: When one change causes both the narrowing text (PAN-033) and a nothing-matched or
  empty-bar message, iOS MUST announce both, the narrowing text first.

**Category label**

- **FR-006**: On Android, the category chips MUST be exposed to assistive technology as a group labelled
  `Filter by category`. The `Owned only` chip MUST be outside it.
- **FR-007**: On Android the label MUST NOT be drawn. On both platforms the ingredient list's appearance
  MUST NOT change.
- **FR-010**: On iOS, the category menu's label MUST be `Filter by category`.

**Spoken ingredients**

- **FR-008**: The spoken lines in a card's label MUST be joined by the system's own "and" list format,
  in the app's language and the device's region. The platforms agree wherever their systems do.
- **FR-009**: The rest of the card's label MUST NOT change, including the near-miss text (REC-019).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A VoiceOver user hears each of the six empty, nothing-visible and error messages without
  touching the screen.
- **SC-002**: The "Differences from the code" rows for SHL-034, PAN-018, PAN-029 and REC-020 are gone.
- **SC-003**: For one, two and three ingredients in US English, a card's label is the same on both
  platforms.
- **SC-004**: No committed screenshot changes.

## Assumptions

- Android's announcements already meet FR-001 to FR-004 and don't change.
- iOS's card label already meets its rule and doesn't change.
- iOS's toolbar draws the category menu as an icon, so its new label is heard and not seen.
- #14 will restyle these messages and keep their announcements. Whichever lands second checks the other.

## Out of Scope

- The ingredient row's action label (PAN-008) and every other recorded difference.
- The recipe list's pantry notices and favorites note, which both platforms already announce.
- Any new or translated copy.
