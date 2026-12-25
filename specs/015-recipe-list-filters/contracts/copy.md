# Contract: Screen Copy — Recipe List Filters (015)

Every new string, written once. Tone is 002's: empty is a calm statement of fact, and a narrowed
list says what it is hiding. Where 002 already wrote a string for the same idea, it is reused
verbatim, so the two lists speak the same way. `scripts/verify-copy.py` checks every literal here on
both platforms once this file is added to its `COPY_FILES` (task T012). Templates (`<n>`,
`<total>`) are not gated, because each platform interpolates differently; their shape is the
contract. One string per row, because `verify-copy.py` skips a row holding more than one.

## Recipe list controls

| Element | String |
|---|---|
| Search field placeholder and accessible name | `Search recipes` |
| Spirit control label (iOS menu, Android row label) | `Spirit` |
| Ingredients control label (iOS toolbar button, Android chip) | `Ingredients` |
| Ingredients control, or iOS Spirit menu, state with nothing chosen (spoken) | `None selected` |
| Ingredients control, or iOS Spirit menu, state with some chosen (spoken) | `<n> selected` |
| Narrowing line, shown and announced | `Showing <n> of <total> recipes` |
| Clear control (reused from 002) | `Clear filters` |

Android shows the family chips themselves under the `Spirit` label, so each chip speaks its own
selected state and the label carries no count (research R5).

A family choice is labelled with the family's name from the catalog and an ingredient choice with
the ingredient's name; their selected state is the platform's own (iOS `Toggle` in a menu and the
`.isSelected` trait on a picker row; Android `FilterChip` selection and a `Checkbox` row), so no
string is added for it.

`Ingredients` is also 002's destination name. It is the same word for the same thing.

## Filters leave nothing to list

| Element | String |
|---|---|
| Heading (reused from 002) | `No matches` |
| Body | `No recipes match the current search and filters. Try clearing one.` |
| Announcement | `No matches. No recipes match the current search and filters.` |

Shown with a `Clear filters` control. 008's "No favorites yet" note is unchanged and takes
precedence when the favorites filter is on and the person has no favorites (spec FR-015).

## Ingredient choices (sheet)

| Element | String |
|---|---|
| Title | `Choose ingredients` |
| Search field placeholder (reused from 002) | `Search ingredients` |
| Close control | `Done` |
| Search matches nothing | `No ingredients match that search.` |

Section headers are 002's category names (`Spirit`, `Liqueur`, `Mixer`, `Juice`, `Syrup`, `Bitters`,
`Garnish`, `Other`), already gated by 002's `copy.md`.

## Unchanged

008's `Favorites` label, its spoken `Showing favorites only` / `Showing all recipes`, and its empty
favorites note. 004's group headers and "Worth buying next".
