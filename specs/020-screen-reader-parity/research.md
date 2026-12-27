# Research: Screen Reader Parity (020)

Checked on 2026-12-27 against the iOS SDK in the installed Xcode and the code on `145-ios-two-panes`.

## R1. Polite and assertive on iOS

**Decision**: post `AccessibilityNotification.Announcement` with the attributed string's announcement
priority: `.low` for polite, `.high` for assertive.

**Rationale**: `.low` is queued and spoken when other speech has finished, which is what a polite live
region does. `.high` interrupts other speech and can't be interrupted, which is assertive. The default
priority interrupts but can be cut off, so it is neither.

**Alternatives**: the default priority, as the favorites note uses (an empty message would cut off the
screen title); moving VoiceOver's focus to the message (steals focus while the person types a search).

## R2. When iOS posts

**Decision**: one view modifier that posts from `.task(id:)`, keyed by the announcement, applied to the
four message views.

**Rationale**: the task runs when the view appears, again when the message is replaced by a different
one, and again on a return from the other destination. A redraw, a resize or another letter typed changes
neither the view's identity nor the key, so nothing repeats. That is FR-004.

**Alternatives**: `.onAppear` misses a nothing-matched message turning into an empty bar. Posting from
the reducer would make both reducers describe speech for something their views already show.

## R3. The narrowing text and the message together

**Decision**: leave the narrowing text where it is, posted from `onChange` at the default priority, and
send both through one poster held in the environment.

**Rationale**: `onChange` runs in the update that changes the state and the task runs after it, so the
narrowing text is posted first, and the `.low` message waits for it to finish. The shared poster is what
lets a test record the order. If the test shows the order isn't stable, `IngredientsView` posts both from
one place instead.

## R4. Joining the list on Android

**Decision**: `android.icu.text.ListFormatter`, for English in the device's region.

**Rationale**: it formats from the same CLDR patterns as iOS's list format, so US English gives
`A, B, and C` and UK English `A, B and C` on both. The app is only in English, and iOS already uses the
app's language with the device's region. Passing the device's own locale on Android would put a German
"und" in an English sentence.

**Alternatives**: `joinToString` (today's difference); a fixed `, and ` in `strings.xml` (Collin chose
the system's format).

## R5. The category label

**Decision**: the label is `Filter by category` on both platforms. On Android, put the eight category
chips in a row of their own inside the scrolling row, with the label as its content description and
marked as a traversal group. `Owned only` stays outside it. On iOS, the menu's existing label changes.

**Rationale**: TalkBack reaches the group's label before its chips, and each chip stays its own control
with its own selected state. The same spacing on both rows keeps the layout as it is. A chip is spoken as
a checkbox, so `Categories` alone never says that choosing one filters the list. The string already
exists on both platforms, unused on Android, so only its text changes.

**Alternatives**: keeping `Categories` (doesn't say what the chips do); naming the filter on each chip
(repeats it eight times); merging the chips
into the group (makes them one control).
