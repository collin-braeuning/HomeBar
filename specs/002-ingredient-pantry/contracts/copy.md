# Contract: Screen Copy

Every string on the ingredient screens, written once.

`specs/contracts/expectations.md` already requires that announcement copy be identical on both
platforms, and records why: copy "drifted once already, when the two platforms shipped different
empty-state wording and neither was wrong on its own terms." It did not say what the words are.
Requiring agreement without stating the thing to agree on is how that drift happened, and two
implementations of this feature's decoder have already diverged five ways on details the
contracts left to inference.

So the strings are here, verbatim, and `scripts/verify-copy.py` fails the build when either
platform's source does not contain one exactly.

## Tone, inherited from 001

Empty is a calm statement of fact. The error is assertive and prefixed, so a screen reader user
never mistakes a failure for an empty catalog. Neither blames the reader.

## The four empty-ish states

FR-010 requires five presentations to stay distinct: the populated list and the four below — an
empty catalog, a catalog that cannot be read, a filter matching nothing, and the owned filter
over an empty pantry. The last is also required by `filtering.md`'s `owned-only-empty` case,
which calls for a message "distinct from 'nothing matched'". SC-008 requires every one of them to
be reachable and asserted in automated verification on both platforms, so none can be quietly
served by another's copy.

### Empty ingredient catalog

| Element | String |
|---|---|
| Heading | `No ingredients yet` |
| Body | `The ingredient list is empty. Ingredients will appear here once the catalog includes some.` |
| Announcement | `No ingredients yet. The ingredient list is empty.` |

### Ingredient catalog cannot be read

| Element | String |
|---|---|
| Heading | `Couldn't load ingredients` |
| Body | `Something went wrong reading the ingredient catalog. Try closing and reopening the app.` |
| Announcement | `Error. Couldn't load ingredients. Something went wrong reading the catalog.` |

The `Error. ` prefix is load-bearing and is not decoration: it is what stops a failure being
heard as an empty catalog when only the first phrase is read. It matches 001's recipe error.

### Filter matches nothing (US3)

| Element | String |
|---|---|
| Heading | `No matches` |
| Body | `No ingredients match the current search and filters. Try clearing one.` |
| Announcement | `No matches. No ingredients match the current search and filters.` |

Distinct from the empty catalog on purpose. "No ingredients yet" says the app knows of none;
"No matches" says the app knows of plenty and is hiding them. Collapsing the two tells a reader
their catalog is empty when it is not, which is FR-010's whole concern.

### Owned filter active, pantry empty (US2/US3)

| Element | String |
|---|---|
| Heading | `Your bar is empty` |
| Body | `Mark ingredients you own and they'll appear here.` |
| Announcement | `Your bar is empty. Mark ingredients you own and they'll appear here.` |

Distinct again: nothing is hidden by a search term, and the catalog is not empty. The reader has
simply not marked anything yet, and the body says what to do about it rather than restating the
problem.

## Controls and announcements (US2/US3)

Literal strings are gated by `verify-copy`. Templates (`<name>`, `<category>`, `<n>`, `<total>`)
are not, because each platform interpolates differently; their *shape* is the contract.

| Element | String |
|---|---|
| Search field placeholder | `Search ingredients` |
| Category control label | `Categories` |
| Owned-only control label | `Owned only` |
| Clear-filters control | `Clear filters` |
| Row action when not owned | `Mark as owned` |
| Row action when owned | `Mark as not owned` |
| Row label when owned | `<name>, <category>, owned` |
| Row label when not owned | `<name>, <category>, not owned` |
| Narrowing announcement | `Showing <n> of <total> ingredients` |

Both row labels name the ownership state. The unowned row carries `not owned` rather than
leaving the word out, because FR-026 requires the state to be exposed and an omission is only
legible to someone who already knows what a filled row sounds like. The action label is not a
substitute: it says what a tap would do, not what is true now.

The narrowing announcement is made whenever any criterion is active and the visible count changes
(FR-015, SC-009); it is not made when nothing is active. The row action is the row's one
accessible action, exposed as the platform's click action label (FR-026, FR-030): VoiceOver
announces it as a button's action, TalkBack as the click label.

## Navigation destinations

| Element | String |
|---|---|
| Recipes destination | `Recipes` |
| Ingredients destination | `Ingredients` |

Both platforms chose these words independently and agreed, which is not a reason to leave them
unwritten — the five divergences earlier in this feature all began as details two readers happened
to agree on until one of them changed.

<!-- verify-copy: not-yet-met -->
## Pantry store notices (007)

**Contract, not yet met on either platform.** Feature 007 ([spec](../../007-pantry-store-failure-notice/spec.md))
adds two notices to the ingredient list for when the pantry store fails. Their strings are fixed
here, in the one file `verify-copy` reads, so the screens never grow a second source of copy. They
sit under the `not-yet-met` marker only because 007's spec arrives before its code: the
implementation's first commit, a spec-content commit before any platform code, removes the marker
and these rows become gated like every other. A 007 string still under the marker at merge fails
007 SC-003.

Tone is the error tone above: assertive, `Error. `-prefixed when spoken, and never blaming the
reader. Neither notice says *why* the store failed, because the person cannot act on the cause.

### Store notice: the on-disk store could not be opened

| Element | String |
|---|---|
| Heading | `Your bar can't be saved` |
| Body | `Something went wrong opening your saved ingredients. Marks you make now will be lost when the app closes. Try closing and reopening the app.` |
| Announcement | `Error. Your bar can't be saved. Marks you make now will be lost when the app closes.` |

"Your bar" is the pantry, as in `Your bar is empty`. The body states the consequence (marks made
now will not be kept) and the one remedy available, reusing the remedy sentence of the unreadable
catalog verbatim. It deliberately makes no promise about marks saved before, because the app
cannot tell a full disk from a damaged file.

### Write notice: one change could not be saved

| Element | String |
|---|---|
| Message | `Couldn't save your change to <name>. Try again.` |
| Announcement | `Error. Couldn't save your change to <name>. Try again.` |

`<name>` is the ingredient's canonical name. These are templates, so `verify-copy` checks their
literal fragments (`Couldn't save your change to`, `. Try again.`, `Error. Couldn't save your
change to`) rather than the whole string. "Your change" rather than "marking" or "unmarking",
because the same words must fit a failed mark and a failed unmark.

## Row copy

| Element | Rule |
|---|---|
| An ingredient row | One accessibility element reading `"<name>, <category>, owned"` or `"<name>, <category>, not owned"` — see FR-026 |
| Category names | Rendered in sentence case: `Spirit`, `Liqueur`, `Mixer`, `Juice`, `Syrup`, `Bitters`, `Garnish`, `Other` |

The wire format's category values are lowercase (`spirit`); the displayed form is capitalised.
The mapping is presentation, not data, and MUST NOT be done by writing capitalised values into
`catalog.json`.

## Inherited from 001, now gated

These shipped with 001 and were under no gate. They are listed here because the state they
describe is the one `expectations.md` says drifted once already, and because both platforms
happen to agree on them today — which is the condition under which copy drifts, not evidence
against it.

| Element | String |
|---|---|
| Recipes loading | `Loading recipes` |
| Ingredients loading | `Loading ingredients` |
| Recipe catalog empty, heading | `No recipes yet` |
| Recipe catalog empty, body | `The catalog is empty. Recipes will appear here once some are added.` |
| Recipe catalog empty, announcement | `No recipes yet. The catalog is empty.` |
| Recipe catalog unreadable, heading | `Couldn't load recipes` |
| Recipe catalog unreadable, body | `Something went wrong reading the recipe catalog. Try closing and reopening the app.` |
| Recipe catalog unreadable, announcement | `Error. Couldn't load recipes. Something went wrong reading the catalog.` |

<!-- verify-copy: not-yet-met -->
## Known parity defect: the recipe-unavailable state (001)

**iOS does not implement this state at all.** Android has it — `RecipeDetailScreen.State.Unavailable`,
three strings, and two assertions in `AccessibilityGateTest`. iOS has no such case, no copy, and
no test.

`specs/contracts/expectations.md` requires the recipe-unavailable announcement to be worded
identically on both platforms. A state one platform does not have cannot satisfy that, so this is
a live violation of a merged contract, not a gap in this feature.

The three strings, from Android, recorded so that whoever closes this does not invent new ones:

| Element | String |
|---|---|
| Heading | `Recipe unavailable` |
| Body | `This recipe couldn't be shown. It may have been removed from the catalog.` |
| Announcement | `Recipe unavailable. This recipe couldn't be shown.` |

They are **not** in the gated tables above, because gating them would fail the build on 001's
debt rather than on anything this feature did. That exclusion is deliberate, is the kind that
quietly becomes permanent, and is why it is written here under a heading rather than left as an
absence. Closing it is tracked with the rest of 001's unfinished US3 work.

## What is deliberately not here

Recipe-screen copy, which 001 owns and this feature does not change. Diagnostic `reason` text,
which `expectations.md` declares free and unasserted. Any string that appears on one platform
only — there are none, and a proposal to add one is a contract change.
