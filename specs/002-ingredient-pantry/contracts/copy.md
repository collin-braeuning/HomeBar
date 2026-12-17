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

## The four states

FR-010 requires three of these to be distinct and never collapsed into each other: an empty
catalog, a catalog that cannot be read, and a filter matching nothing. The fourth — the owned
filter with an empty pantry — is required by `filtering.md`'s `owned-only-empty` case, which
calls for a message "distinct from 'nothing matched'".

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

## Navigation destinations

| Element | String |
|---|---|
| Recipes destination | `Recipes` |
| Ingredients destination | `Ingredients` |

Both platforms chose these words independently and agreed, which is not a reason to leave them
unwritten — the five divergences earlier in this feature all began as details two readers happened
to agree on until one of them changed.

## Row copy

| Element | Rule |
|---|---|
| An ingredient row | One accessibility element reading `"<name>, <category>"` — see FR-026 |
| Category names | Rendered in sentence case: `Spirit`, `Liqueur`, `Mixer`, `Juice`, `Syrup`, `Bitters`, `Garnish`, `Other` |

The wire format's category values are lowercase (`spirit`); the displayed form is capitalised.
The mapping is presentation, not data, and MUST NOT be done by writing capitalised values into
`catalog.json`.

## What is deliberately not here

Recipe-screen copy, which 001 owns and this feature does not change. Diagnostic `reason` text,
which `expectations.md` declares free and unasserted. Any string that appears on one platform
only — there are none, and a proposal to add one is a contract change.
