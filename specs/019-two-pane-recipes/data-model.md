# Data Model: The Recipe List Beside a Recipe (019)

Nothing is stored and no store changes. This is screen state only, held by `CatalogFeature` (iOS) and
`CatalogPresenter` (Android).

## State

| Field | Meaning | Lives until |
|---|---|---|
| Selected recipe | The id of a loaded recipe, or none | iOS: the app closes. Android: saved with the Activity |
| Quantity | 1 to 4, for the selected recipe | A different recipe is selected, or the process ends |
| Shows two panes (new) | What the view last reported | The view reports again |
| Focus request (new) | The recipe whose name should take focus, or none | The view reports that it did, the selection changes, or the window goes to one pane |

**Rules**: a selection is always an id in the loaded catalog, or it reads as none. A focus request is
always for the selected recipe. When a recipe closes while
it holds the screen reader's focus, the view moves focus to the prompt (FR-021); the state layer isn't
involved, because only the view knows where focus is.

## Transitions

| Event | One pane | Two panes |
|---|---|---|
| Select a different loaded recipe | Selected, quantity 1 | Same, and a focus request |
| Select the same recipe | Nothing | Nothing |
| Select an unknown or skipped id | Nothing | Nothing |
| Go back | Selection cleared | Not offered |
| Goes to one pane | Selection and quantity kept; a focus request not yet taken is dropped | n/a |
| Goes to two panes | n/a | Selection and quantity kept, no focus request |
| Filter turned on, selected recipe not a favorite | Kept | Selection cleared |
| Filter turned off | Kept | Kept; nothing restored |
| Selected recipe unfavorited with the filter on | Kept | Selection cleared |
| Selected recipe unfavorited with the filter off | Kept | Kept |
| Return from Ingredients | Kept, no focus request | Same |
| Android restores a saved id that loaded | Selected, quantity 1, no focus request | Same |
| Android restores a saved id that didn't load | Nothing selected | Same |
| Debug start recipe | Selected with its start quantity, no focus request | Same |
| Catalog fails or is empty | Nothing selected | Same |

## Where a full-screen message goes at a hinge

From the content width and a fold that counts (SHL-023):

| Case | Result |
|---|---|
| No fold, or it is outside the content | The full width |
| Leading side at least as wide as the trailing | The leading side |
| Trailing side wider | The trailing side |

## Removed on Android

`RecipeDetailScreen` with its `Loading` and `Unavailable` states, `RecipeUnavailable`, and the three
`recipe_unavailable_*` strings.
