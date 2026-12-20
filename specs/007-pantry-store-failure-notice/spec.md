# Feature Specification: Pantry Store Failure Notice

**Feature Branch**: `007-pantry-store-failure-notice`

**Created**: 2026-12-20

**Status**: Draft. Stacked on `002-us2-us3-pantry-filtering` (PR #17), which is where the pantry
store and its failure handling exist. Tracks issue #22.

**Input**: Issue #22, "Tell people when their pantry marks can't be saved". Follow-up from the
review of PR #17: "When the pantry store fails (the on-disk store can't be opened, or a write
fails), both platforms now report it on the 'Pantry store failed' diagnostics channel and keep the
list usable. Nobody using the app is told. If the on-disk store can't be opened, marks made in that
session are lost at the next launch without any notice. Decided on #17: log only for now. This
issue tracks whether to show the person a message, which would need: new copy in
`contracts/copy.md` (what it says, and whether it persists or dismisses); a notice on both
platforms, with matching behaviour; a spec change, since FR-018's durability is knowingly not met
in that case."

## Clarifications

### Session 2026-12-20

Decisions in this session were made by the agent writing the spec, overnight, under the owner's
standing split: implementation-level calls are the agent's and are recorded here with their
reasons; product calls (what people see, what the spec promises) would go to the owner, but he was
away, so the agent picked its recommended answer, kept going, and marked each **PRODUCT CALL** for
his review. Every decision is listed in [`decisions.md`](decisions.md). The clarify pass was run
four times; the fourth found nothing worth asking.

*Clarify run 1*

- **Q: Which store failures should the person be told about?** → **Two of the four: the on-disk
  store failing to open, and a single write failing.** A read or an observation that fails gets no
  notice. **PRODUCT CALL.** Reason: those two are the cases where something the person did is, or
  will be, undone without their knowing — the open failure throws away every mark made this
  session at the next launch, and a failed write reverts the row they just tapped. A failed read
  or observation undoes nothing: the list keeps the last owned set it had (`pantry.md`, "When the
  store fails"), and if the store is truly broken the next write fails and is told about then.
  Telling the person about a failure they cannot act on and that cost them nothing is noise
  (Principle VII: narrow).
- **Q: How long does the notice about an unopenable store stay on screen?** → **For the rest of
  the session, and it cannot be dismissed** (FR-002). **PRODUCT CALL.** Reason: the condition it
  describes stays true until the app is closed, and every mark made while it is true is affected.
  A notice the person could dismiss would let them go on marking ingredients after forgetting that
  none of it will be kept, which is the silent loss the issue exists to end. The failure is rare
  (a full disk, a corrupt file), so the cost of a permanent line of screen space is paid almost
  never.
- **Q: How long does the notice about a failed write stay on screen?** → **Ten seconds from the
  failure, or until the person marks or unmarks any ingredient, whichever comes first; a newer
  failure replaces it and restarts the ten seconds** (FR-005). **PRODUCT CALL.** Reason: the
  notice explains one event that has already happened — the row went back — so it should not
  outstay it. The next tap makes it stale either way: if it succeeds, a message saying a change
  failed is wrong, and if it fails, a new notice says so. Ten seconds matches the long duration
  of a platform transient message and leaves room for the announcement to finish at slow speech
  rates. No dismiss control is added; the notice takes no space the list needs and goes by itself.
- **Q: Does the failed-write notice name the ingredient?** → **Yes** (copy.md, `<name>`).
  **PRODUCT CALL.** Reason: the reverted row may be off screen, filtered out (unmarking under
  *Owned only* removes the row, and the revert brings it back), or simply not the one the person
  is looking at by the time the write fails. For a screen reader user the name is the only way to
  know which row changed back without hunting for it.
- **Q: Where are the notices shown?** → **On the ingredients destination only, and only while the
  ingredient catalog is loaded** (FR-001). Not on the recipe destination, and not over the
  loading, empty-catalog or unreadable-catalog presentations. **PRODUCT CALL.** Reason: marks are
  made only on the ingredient list (002 FR-017, FR-030); with no list there is nothing to mark,
  and a second error on top of "Couldn't load ingredients" would compete with the one that
  matters. Both notices DO show over the *No matches* and *Your bar is empty* presentations,
  because those are loaded states in which marking is one filter change away.

*Clarify run 2*

- **Q: What do the notices say?** → **The strings now in 002's `contracts/copy.md`, section
  "Pantry store notices (007)"** (FR-003, FR-006). **PRODUCT CALL** (the wording). The store
  notice: heading `Your bar can't be saved`, body `Something went wrong opening your saved
  ingredients. Marks you make now will be lost when the app closes. Try closing and reopening the
  app.` The write notice: `Couldn't save your change to <name>. Try again.` Both announcements
  carry the `Error. ` prefix. Reason: the copy inherits 002's tone rule ("the error is assertive
  and prefixed, so a screen reader user never mistakes a failure for an empty catalog. Neither
  blames the reader"), reuses "bar" for the pantry as `Your bar is empty` does, and reuses the
  existing remedy sentence `Try closing and reopening the app.` word for word. The body says the
  consequence the person can act on (marks made now will not be kept), not the cause, which they
  cannot.
- **Q: Does the notice interrupt the person, or sit beside the list?** → **It sits beside the
  list and blocks nothing** (FR-010). No alert, no sheet, no confirmation. **PRODUCT CALL.**
  Reason: 002 chose to keep the list usable on an in-memory store precisely so a broken disk does
  not stop someone browsing their ingredients; an alert they must dismiss before continuing undoes
  that, and a failed write is not worth stopping anyone over.
- **Q: How does the pantry spec's durability promise change?** → **002 FR-018 and SC-003 keep
  the promise and name the one exception, with the obligation to tell the person attached to it**
  (FR-013). **PRODUCT CALL** (what the spec promises). Reason: the durability promise is the
  pantry's reason to exist and is met on every path except an unopenable store; weakening it in
  general to cover one rare case would be the wrong trade. What changes is that the exception is
  no longer silent. `pantry.md`'s "What the person sees" column is updated to say what is now shown.
- **Q: Is the new copy gated by `verify-copy` from the first commit?** → **No: it is recorded
  under the `verify-copy: not-yet-met` marker until the implementation lands, and the
  implementation's first commit, a spec-content commit before any platform code, removes the
  marker.** Implementation-level. Reason: this pull request carries no platform code yet, so a
  gated string would fail `verify-copy` on every run until it did; the marker exists for exactly
  "contract but not yet met on both platforms" and keeps the strings visible on every passing run
  instead of absent. Removing it before the code keeps merge gate 7's order (spec content before
  platform code), and only the branch head has to pass.
- **Q: How does the state layer learn that the store could not be opened, given the failure
  happens inside the store's own setup?** → **The pantry boundary gains one read-only query,
  *durability*, answering `persistent` or `sessionOnly`** (FR-009; `contracts/store-failure-notice.md`).
  Implementation-level. Reason: the owner's standing note forbids tying the UI to the data layer
  to fix a data issue, and Principle II forbids a view reading the store. Today the open failure
  is caught and absorbed inside `PantryClient.liveValue` (iOS) and `FallbackPantryRepository`
  (Android), where only diagnostics hear about it. A plain value on the existing boundary lets the
  reducer and presenter hold the fact as state, and lets a test substitute it without a broken
  disk. A query rather than a stream, because the answer is settled once, at the first use of the
  store, and never changes for the life of the process.

*Clarify run 3*

- **Q: Does the session notice say that marks saved before are safe?** → **No.** **PRODUCT
  CALL.** Reason: when the store cannot be opened, the app does not know whether the file is
  intact (a full disk) or damaged (a corrupt file). Promising earlier marks are safe could be
  false. "Something went wrong opening your saved ingredients" says they exist and could not be
  reached, without a promise.
- **Q: Is the notice announced again when the person returns to the ingredients destination
  while it is showing?** → **Not required.** Each notice MUST be announced when it begins to show
  (FR-008); returning to a destination where it already shows is not a new appearance. A platform
  whose live-region mechanism repeats it on return is not in breach. Implementation-level. Reason:
  the notice is in the reading order, so a screen reader user meets it again on their own; forcing
  a repeat on one platform or suppressing one on the other would add a mechanism to fix a
  non-problem. Recorded so neither behaviour is filed as a parity defect.
- **Q: Can both notices show at once?** → **Yes.** A write can fail while the store is
  session-only; the two say different things and neither replaces the other. Implementation-level.
- **Q: Should either notice offer a retry action?** → **No.** **PRODUCT CALL.** Reason: the
  retry for a failed write is tapping the row again, which the notice tells the person to do; a
  retry for an unopenable store is reopening the app, which no button inside it can do.
  Principle VII.
- **Q: If the person leaves the ingredients destination while a write notice is showing, does the
  ten-second limit keep counting?** → **Yes. The notice expires ten seconds after the failure
  wherever the person is; on returning sooner it shows for the time remaining.** Width and
  posture changes do not reset or clear it either. Implementation-level. Reason: a notice whose
  lifetime restarts on every return could show indefinitely, and one cleared by leaving would
  differ between iOS (whose state outlives the screen) and Android (whose presenter state is
  retained across a destination switch) unless both were built to match. Counting from the failure
  is the one rule both can state as a value in state.

*Clarify run 4*

- No critical ambiguities remained. Coverage: functional scope, data (one boundary value, two
  state values), user flows, error and accessibility behaviour, copy, timing, parity and the spec
  change are all Clear. Deferred to planning (not spec-level): where each notice sits in each
  platform's chrome, and how the ten seconds are timed testably on each platform.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Know when my marks won't be kept (Priority: P1)

The person opens the ingredient list and starts marking what they own. Something is wrong with the
app's saved pantry — the disk is full, or the file is damaged — so the app is running on a
temporary store. Today their earlier marks look gone and the new ones vanish the next time they
open the app, with no word of it. With this feature a line at the top of the list tells them that
their bar can't be saved right now, that marks made now will be lost when the app closes, and that
reopening the app may fix it. They can still browse, search and mark; they just know not to rely
on it.

**Why this priority**: This is the case the issue was opened for, and the only one where the
person loses data they never learn about. It is also the one place 002 knowingly does not meet its
own durability requirement (002 FR-018), so it is the half of the feature that turns a silent
exception into a stated one.

**Independent Test**: Force the on-disk store to fail to open (the debug option in
`quickstart.md`, or a substituted store in a state-layer test), open the ingredients destination,
and confirm the notice shows with the contracted copy, is announced, cannot be dismissed, stays
through filtering, marking and a destination switch, and does not show over the loading, empty or
unreadable catalog. With a store that opens, confirm it never shows.

**Acceptance Scenarios**:

1. **Given** the on-disk store could not be opened and the app is running on a temporary store,
   **When** the person opens the ingredients destination and the catalog loads, **Then** the
   store notice shows, with the heading and body in `contracts/copy.md`, above or beside the list
   without covering it.
2. **Given** the store notice has just appeared, **When** a screen reader is running, **Then** the
   notice's announcement, beginning `Error. `, is spoken.
3. **Given** the store notice is showing, **When** the person searches, filters, marks or unmarks
   ingredients, changes the window width or posture, or leaves the destination and returns,
   **Then** the notice is still showing and the list still works.
4. **Given** the store notice is showing, **When** the person looks for a way to close it,
   **Then** there is none: it stays until the app is closed.
5. **Given** the on-disk store opened normally, **When** the person uses the ingredient list,
   **Then** the store notice never appears.
6. **Given** the store could not be opened, **When** the ingredient catalog is still loading, is
   empty, or cannot be read, **Then** the store notice is not shown; only that presentation is.

---

### User Story 2 - Know when one change didn't save (Priority: P2)

The person taps Campari to mark it owned. The save fails, and the row goes back to not owned.
Today it just flips back, which looks like a missed tap or a glitch. With this feature a short
message says the change to Campari couldn't be saved and to try again. It goes away on its own
after a few seconds, or as soon as they tap any row.

**Why this priority**: A failed write already reverts correctly and loses nothing the person
believes they kept — they can see the row is unmarked — so the harm is confusion, not loss. It is
independently valuable and independently cuttable, which is why it ranks below Story 1.

**Independent Test**: Substitute a store whose writes fail (state-layer test, or the debug option
in `quickstart.md`), tap a row, and confirm the row reverts as 002 specifies, the notice names
that ingredient and is announced, and it clears after ten seconds or on the next tap. Confirm a
successful tap, and a tap superseded by a second tap, show nothing.

**Acceptance Scenarios**:

1. **Given** a write to the store fails, **When** the ingredient returns to the store's state as
   002 specifies, **Then** the write notice shows, naming that ingredient, with the copy in
   `contracts/copy.md`.
2. **Given** the write notice has just appeared, **When** a screen reader is running, **Then** its
   announcement, beginning `Error. ` and naming the ingredient, is spoken.
3. **Given** the write notice is showing, **When** ten seconds pass since the failure, **Then** it
   disappears.
4. **Given** the write notice is showing, **When** the person marks or unmarks any ingredient,
   **Then** it disappears at once.
5. **Given** the write notice is showing for one ingredient, **When** a write for another
   ingredient fails, **Then** the notice names the second ingredient and its ten seconds start
   again.
6. **Given** the person taps a row twice quickly so the first write is superseded, **When** the
   first write is cancelled, **Then** no notice is shown for it.
7. **Given** a write succeeds, **When** the row settles, **Then** no notice is shown.

---

### Edge Cases

- **A write fails while the store notice is showing.** Both notices show; neither replaces the
  other.
- **The person leaves the destination while a write notice is showing.** Its ten seconds keep
  counting from the failure. Returning within them shows it for the time remaining; returning
  after shows nothing.
- **A read or the observation fails.** No notice. The list keeps the last owned set (002
  `pantry.md`); the failure is reported on the diagnostics channel as before.
- **The failed write was an unmark under *Owned only*.** The row disappeared on the tap and
  reappears on the revert; the notice names it, which is how the person learns why it came back.
- **The catalog has not loaded when the store's state is learned.** The store notice waits for
  the loaded list rather than appearing over the loading indicator; it appears when the list does.
- **The ingredient that failed is no longer in the catalog.** Not reachable: a row can only be
  tapped if the catalog lists it. No orphan handling is needed.
- **Largest text size, a hinge, a narrow window.** The notices wrap rather than truncate, stay
  clear of a hinge or occlusion on the same terms as the rest of the screen (002 FR-026, FR-027),
  and do not push the list out of reach.

## Requirements *(mandatory)*

### Functional Requirements

#### The store notice (User Story 1)

- **FR-001**: When the pantry store could not be opened and the session is running on a temporary
  store, System MUST show the store notice on the ingredients destination whenever its catalog is
  loaded, including when a filter leaves nothing visible. It MUST NOT show while the catalog is
  loading, is empty, or cannot be read, and MUST NOT show on any other destination.
- **FR-002**: The store notice MUST stay for the rest of the session: it MUST survive filtering,
  marking, width and posture changes, and leaving and returning to the destination, and MUST
  offer no way to dismiss it.
- **FR-003**: The store notice MUST use the heading, body and announcement fixed in 002's
  [`contracts/copy.md`](../002-ingredient-pantry/contracts/copy.md#pantry-store-notices-007),
  verbatim, on both platforms.
- **FR-004**: When the on-disk store opened normally, the store notice MUST NOT be shown at any
  point in the session.

#### The write notice (User Story 2)

- **FR-005**: When a write to the pantry store fails, System MUST show the write notice naming the
  ingredient whose write failed. It MUST disappear ten seconds after the failure, or at once when
  the person marks or unmarks any ingredient, whichever is first. A later failure MUST replace it,
  name its own ingredient, and restart the ten seconds. The ten seconds count from the failure
  regardless of which destination is showing, and are not reset by width or posture changes.
- **FR-006**: The write notice MUST use the message and announcement fixed in
  [`contracts/copy.md`](../002-ingredient-pantry/contracts/copy.md#pantry-store-notices-007), with
  the ingredient's canonical name in place of `<name>`.
- **FR-007**: A write that is cancelled because a later tap superseded it is not a failure and
  MUST NOT produce a write notice. A successful write MUST NOT produce one. A failed read or a
  failed observation MUST NOT produce any notice.

#### Both notices

- **FR-008**: Each notice MUST be announced to assistive technology, with its contracted
  announcement, when it begins to show. A notice already showing when the person returns to the
  destination is not required to be announced again, and is not in breach if it is.
- **FR-009**: Whether each notice shows MUST be decided by the state layer, from state it holds:
  the store's own report of its durability (for the store notice) and the failure of a write it
  issued (for the write notice). No view MAY query the pantry store, and the store MUST NOT reach
  into presentation. The state layer's state MUST be assertable by a state-layer test with a
  substituted store on both platforms.
- **FR-010**: Neither notice MAY block the list. Both appear beside the list's content without a
  dialog, sheet, or confirmation, and every control on the screen stays operable while they show.
  Both notices MAY show at once.
- **FR-011**: The failure MUST still be reported on the *Pantry store failed* diagnostics channel,
  once, before the state that shows its notice exists (002 `pantry.md`, "Diagnostics" and "When
  the store fails"). This feature adds no diagnostics channel and changes no reported value.
- **FR-012**: Both notices MUST remain legible and operable at the largest system text size, wrap
  rather than truncate, MUST NOT render beneath a hinge division or hardware occlusion, and MUST
  NOT reduce the ingredient list to an unusable sliver of the window (002 FR-026, FR-027).
- **FR-013**: 002 FR-018 and SC-003 MUST be amended to name the unopenable store as the one case
  in which marks do not survive termination, and to require that the person is told so by this
  feature's store notice. 002 `contracts/pantry.md`, "When the store fails", MUST state what the
  person is now shown for an unopenable store and a failed write.
- **FR-014**: Copy, timing, placement rules and announcement behaviour MUST be identical on both
  platforms (Principle III). Chrome differs by platform idiom.

### Key Entities

- **Store durability**: Whether marks written now will survive the app closing — *persistent*
  when the on-disk store opened, *sessionOnly* when the session fell back to a temporary store.
  Settled at the first use of the store and unchanged for the life of the process. Reported by the
  pantry store through its boundary as a plain value.
- **Store notice**: Shown while durability is *sessionOnly* and the ingredient catalog is loaded.
  Has no lifetime of its own beyond the session.
- **Write notice**: The ingredient whose write most recently failed, and when that failure
  happened. At most one exists. Cleared ten seconds after the failure, by any mark or unmark, or
  replaced by a newer failure.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every row of [`contracts/store-failure-notice.md`](contracts/store-failure-notice.md)
  — the durability rows at the store level and the notice rows at the state layer — is asserted by
  an automated test on both platforms, so neither notice can stop appearing, or start appearing
  when it should not, without a test failing.
- **SC-002**: In 100% of sessions that fall back to a temporary store, the person is shown the
  store notice on the ingredient list before they can mark anything there. Proven by the
  durability rows (a failed open reports *sessionOnly*) together with the notice rows (a
  *sessionOnly* store with a loaded catalog shows the notice).
- **SC-003**: Every string the notices use is present verbatim on both platforms, proven by
  `verify-copy`, with **zero** 007 strings left under the `not-yet-met` marker at merge.
- **SC-004**: A person using VoiceOver or TalkBack hears each notice's announcement when it
  appears, walked on both platforms in `quickstart.md`.
- **SC-005**: The ingredient list with the store notice showing has committed screenshots at
  compact and expanded window sizes on both platforms (merge gate 6).

## Assumptions

- **The failure is rare.** A full disk or a damaged file. The design spends screen space and
  words on it accordingly — a permanent line is acceptable because it is almost never seen.
- **No recovery inside the app.** The app does not retry opening the store mid-session, migrate a
  damaged file, or offer to reset it. Reopening the app retries the open; anything more is a
  separate feature.
- **The temporary store is the existing one.** 002's fallback behaviour is unchanged: the list
  runs on an in-memory store and marks made then are dropped at the next launch. This feature only
  tells the person.
- **Earlier marks are not promised.** The app cannot tell a full disk from a corrupt file, so the
  copy does not say whether marks saved before are safe.
- **One destination.** Marks are made only on the ingredient list, so the notices live there.
- **Platform-specific placement is a plan matter.** This spec fixes behaviour and copy; where each
  notice sits in each platform's chrome is in `plan.md`.

## Dependencies

- **002-ingredient-pantry, on `002-us2-us3-pantry-filtering` (PR #17).** The pantry store, its
  fallback to an in-memory store, the write-revert behaviour and the *Pantry store failed* channel
  exist only there. This feature is stacked on it and cannot merge first.
- **This feature amends 002's spec and contracts** (FR-013): FR-018, SC-003, `pantry.md`'s "When
  the store fails" and "The boundary", and `copy.md` gains a section. These are deliberate spec
  changes made under explicit instruction (the owner's overnight request to spec issue #22), not a
  side effect of implementation.
- **Constitution v3.0.0.** Principle II (state decides, views render), Principle III (copy and
  behaviour parity), Principle V (every state transition tested on both platforms), Principle VII
  (narrow, finished: error states and accessibility on both platforms) bind directly.
- **Merge gate 6.** The ingredient list is a touched screen. Its existing screenshots stay
  current (nothing changes when the store is healthy); the store-notice state adds a pair per
  platform.

## Out of Scope

- Retrying the store open during a session, repairing or resetting a damaged store, or exporting
  marks before they are lost.
- Any notice for a failed read or observation.
- A dismiss control on either notice, and a retry button on either.
- Notices on the recipe destination.
- Remote reporting of store failures (`TODO(REMOTE_DIAGNOSTICS)` stays open, unchanged).
- Fixing iOS's unreported read and observe failures (noted in `decisions.md`; a 002 matter).
