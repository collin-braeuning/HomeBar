# Contract: Screen Copy — Recipe Options (008)

Every new string, written once. Inherits 002's and 004's tone: empty is a calm statement of fact.
`scripts/verify-copy.py` checks every string here on both platforms once this file is added to
its list (task), which happens in the first implementation commit, not in the spec commits.

Measure text and its spoken forms are in [units.md](./units.md), not here, because they are
computed and covered by the unit fixture.

## Recipe detail

| Element | String |
|---|---|
| Unit control, accessible name | `Units` |
| Unit option labels | `ml`, `oz`, `parts` |
| Unit option labels, spoken | `Milliliters`, `Ounces`, `Parts` |
| Favorite button, not a favorite (accessible label) | `Add to favorites` |
| Favorite button, a favorite (accessible label) | `Remove from favorites` |

The favorite button is an icon (heart outline / filled heart) with no visible text. Its selected
state is also exposed as a state (iOS `.isSelected` trait, Android `stateDescription`
`Favorite` / `Not a favorite`), so it isn't told by the icon alone.

## Recipe list

| Element | String |
|---|---|
| Row favorite button, not a favorite | `Add <name> to favorites` |
| Row favorite button, a favorite | `Remove <name> from favorites` |
| Favorites filter, visible label | `Favorites` |
| Favorites filter, state on (spoken) | `Showing favorites only` |
| Favorites filter, state off (spoken) | `Showing all recipes` |
| Empty favorites, title | `No favorites yet` |
| Empty favorites, body | `Tap the heart on a recipe to add it here.` |

`<name>` is the recipe's catalog name. The row label names the recipe because a list of
identical "Add to favorites" buttons gives a screen-reader user no way to tell them apart.

## Unchanged

004's `(Optional)` label and its spoken `Optional` are reused as they are for every line the
catalog marks optional, including the two rims.
