# Feature Specification: Keep a Choice That Can't Be Saved

> **Record of feature 011.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `79-keep-unsaved-choice` (stacked on `70-favorites`)

**Created**: 2026-12-24

**Status**: Implemented on both platforms

**Input**: GitHub issue #79, from the owner's review of feature 008: "we likely don't want a control
to just flip 'randomly' and not tell the user why", and "we should build every feature with the
assumption we will migrate to a backend later". When a unit or favorite can't be saved, the
person's choice stays on screen instead of flipping back, and the failure is logged.

## Clarifications

### Session 2026-12-24

The owner settled the first four while reviewing 008, before this spec was written. Choices the agent
made are in [decisions.md](./decisions.md).

- Q: What does a control show when its save fails? → A: The person's choice. It never flips back by
  itself (O1). FR-001.
- Q: Does this cover hearts as well as the unit? → A: Yes, the same rule for both (O2). FR-008.
- Q: Is the person told that a choice wasn't saved? → A: Not in this feature (O3). Out of Scope.
- Q: What should this assume about a backend? → A: That one is coming. Choices save on the device
  first, and sync is separate (O4). FR-007.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The unit stays where the person put it (Priority: P1)

A person changes the unit on a recipe. The app can't save the change. The recipe, its control and
every card in the list keep showing the unit the person chose.

**Why this priority**: The unit changes how every recipe reads, so a control that flips back by
itself is the most visible form of the problem.

**Independent Test**: Make unit saves fail, choose parts, and see parts on the control, the recipe
and the cards from then on.

**Acceptance Scenarios**:

1. **Given** recipes show oz and saving fails, **When** the person chooses parts, **Then** the
   control, the recipe and every card show parts and keep showing it.
2. **Given** a choice of parts that couldn't be saved, **When** the person marks a favorite and that
   is saved, **Then** recipes still show parts.
3. **Given** a choice of parts that couldn't be saved, **When** the person chooses ml and that is
   saved, **Then** recipes show ml, and still do after the app is closed and reopened.
4. **Given** ml was saved and a later choice of parts couldn't be, **When** the app is closed and
   reopened, **Then** recipes show ml.

---

### User Story 2 - A heart stays where the person put it (Priority: P2)

A person taps a heart. The app can't save it. The heart stays as they left it, on the card and on
recipe detail, and the favorites filter treats the recipe the same way.

**Why this priority**: The same problem with a smaller effect: one recipe instead of all of them.

**Independent Test**: Make favorite saves fail, tap a heart, and see it stay filled on both screens.

**Acceptance Scenarios**:

1. **Given** saving fails, **When** the person favorites the Negroni, **Then** its heart stays filled
   on the card and on its detail, and the Negroni is listed when the favorites filter is on.
2. **Given** a saved favorite and saving fails, **When** the person unfavorites it, **Then** the heart
   stays empty and the recipe is not listed under the filter.
3. **Given** two hearts tapped, one save failing and one succeeding, **When** both finish, **Then**
   both hearts stay filled and only the failed one is missing after the app is reopened.

### Edge Cases

- **Quick taps, last save fails**: the last choice stays on screen. An earlier choice never comes back.
- **The person returns to the value that is already saved**: it is an ordinary choice. The screen and
  the saved value agree again, and nothing more is logged.
- **Saved preferences can't be read either**: the choice still shows. Everything else shows as if
  nothing were saved (oz, no favorites) until a read succeeds. The choice then stays on top of what
  was read.
- **The storage can't be opened at all**: unchanged from 008. Choices last until the app closes.
- **No network**: no effect. Nothing in this feature uses the network.
- **Android recreates the screen** (rotation, folding, returning from the background): the choice is
  still shown, because the app has not closed.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: When saving a unit or a favorite fails, the app MUST keep showing the person's choice,
  everywhere that choice is shown, until the person changes it or the app closes.
- **FR-002**: An older saved value MUST NOT replace a choice that hasn't been saved, including when
  something else is saved or preferences are read again.
- **FR-003**: Everything other than the unsaved choice MUST keep showing what is saved.
- **FR-004**: After a failed save, the person's next choice for the same thing MUST be saved as usual.
  Once it is saved, the app MUST follow the saved value again.
- **FR-005**: After the app is closed and reopened, it MUST show the last value that was saved.
- **FR-006**: Each failed save MUST be logged once, with no user data, as 008 already requires.
- **FR-007**: A choice MUST count as saved when it is stored on the device. Saving MUST NOT need or
  wait for a network connection.
- **FR-008**: Behavior MUST be the same on both platforms, for the unit and for favorites.

### Key Entities

- **Unsaved choice**: the unit, or one recipe's favorite, as the person last set it, when the device
  does not hold it. It exists only while the app is open and is never written anywhere.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: With every save failing, no unit or heart changes on screen without the person
  changing it, in 100% of the acceptance scenarios on both platforms.
- **SC-002**: After any mix of failed and successful saves, reopening the app shows the last saved
  value for every unit and favorite.
- **SC-003**: Each failed save produces exactly one log entry.
- **SC-004**: With no network connection, choosing a unit and marking a favorite work exactly as they
  do with one.

## Assumptions

- "The app closes" means its process ends.
- Failed saves are rare, because they are writes to the device's own storage.
- When a backend arrives (constitution, v3), a separate sync step sends what is saved on the device.
  A failed sync is not a failed save and never changes what a control shows. Sync itself is specified
  then.
- This amends 008 (FR-023, A12, `contracts/recipe-preferences.md`), which stays the home of the
  preferences contract. It depends on 008 being merged first.

## Out of Scope

- A "couldn't save" notice. The cost: a favorite that didn't save is missing at the next launch with
  no explanation.
- Automatic retries, network code, and any change to what is stored.
- The pantry. Its behavior on a failed save is 002's and 007's.
- New screenshots: no screen looks different.
