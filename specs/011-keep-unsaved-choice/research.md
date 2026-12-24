# Research: Keep a Choice That Can't Be Saved (011)

## R1 - Where the unsaved choice is kept

**Decision**: In the tracking each platform already has for choices in flight. iOS keeps a set of
unsaved choices in `CatalogFeature.State`. Android keeps the change in the repository's `pending` map.

**Rationale**: Both already stop an older value from overwriting a newer choice. A failed choice
needs the same protection for longer. On Android the list and detail are separate presenters, so only
the repository can keep them in agreement (008 A29).

**Alternatives considered**:
- *Stop reverting and do nothing else.* Rejected: the next save of anything else makes the store emit
  its old value, and the control flips back later, which is harder to understand than flipping at once.
- *Write failed choices to a second file.* Rejected: if the device can't save, that is likely to fail too.

## R2 - What iOS no longer needs

**Decision**: Replace `unitBeforeWrite` and `favoriteBeforeWrite` with one set, `unsaved`, and remove
the `preferencesWriteFailed` action.

**Rationale**: The old fields held the value to go back to. Nothing goes back now, so only *which*
choices are unsaved matters. A failure changes no state, so it needs no action. It is still logged.

## R3 - Android when saved preferences can't be read

**Decision**: Show pending choices over empty preferences until a read succeeds, without treating the
store as read.

**Rationale**: `publish()` shows nothing until something has been read, so a choice made while reads
fail would not appear (spec Edge Cases). Marking the store as read would hide the person's saved
favorites for the rest of the session.

Nothing repeats a failed read by itself, as in 008: saved favorites appear at the next save that works, or
the next screen that observes.

## R4 - The database after a failed save

**Decision**: No change. iOS already rolls the context back when a save fails, and a Room statement
that fails changes nothing.

**Rationale**: FR-005 depends on it: a failed choice must not reach the disk with a later save.

## R5 - Retrying

**Decision**: None. The next choice is the next attempt.

**Rationale**: Out of scope by the owner's plan (#79). On a local store, a second attempt straight
away is likely to fail the same way.

## R6 - Fit with a later backend

**Decision**: "Saved" means stored on the device. A sync step reads saved records and is separate.

**Rationale**: Principle IV already says user data is written locally first. Keeping network results
out of these two code paths means that adding sync changes neither.
