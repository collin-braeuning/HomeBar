# Contract: Copy

Every string is the same on both platforms. They move into the Copy section of [recipes](../../areas/recipes.md).

## The list

| Element | String |
|---|---|
| Search field | `Search recipes` |
| Filter button | `Filter` |
| Filter button's state, spoken, nothing on | `None on` |
| Filter button's state, spoken | `<n> on` |
| Count, announced only | `Showing <n> of <total> recipes` |
| Nothing found, heading | `No matches` |
| Nothing found, body | `No recipes match the current search and filters. Try clearing one.` |
| Nothing found, button | `Clear filters` |
| Nothing found, announced | `No matches. No recipes match the current search and filters.` |

"No favorites yet" and its body stay as they are. `Showing favorites only` and `Showing all recipes` go.

## The sheet

| Element | String |
|---|---|
| Title | `Filters` |
| Closes, dropping changes | `Cancel` |
| Turns everything off | `Clear all` |
| Toggle | `Favorites` |
| First section | `Liquors` |
| After its name | `· any of these` |
| First section, spoken | `Liquors, any of these` |
| Second section | `Ingredients` |
| After its name | `· all of these` |
| Second section, spoken | `Ingredients, all of these` |
| Search field | `Search ingredients` |
| A liquor, spoken | `<name>, liquor` |
| An ingredient, spoken | `<name>, ingredient` |
| Ingredient search finds nothing, heading, with no drawing | `No matches` |
| Ingredient search finds nothing, body | `No ingredients match the current search.` |
| Button | `Show <n> drinks` |
| Button, one | `Show 1 drink` |

Chosen or not is the platform's own selected state. After a choice, the button's new text is announced.
