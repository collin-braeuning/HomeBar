# Data Model: Keep a Choice That Can't Be Saved (011)

Nothing stored changes. `FavoriteRecord` and `UnitPreferenceRecord` stay as 008's
[data-model.md](../008-recipe-options/data-model.md) defines them, at schema version 1.

## Unsaved choice (in memory only)

| | iOS | Android |
|---|---|---|
| Kept in | `CatalogFeature.State.unsaved` | `RoomRecipePreferencesRepository.pending` |
| Identified by | the unit, or a recipe id | the same |
| Value | what `unit` and `favorites` show | the change itself |

At most one exists per unit or recipe.

## Transitions

| From | Event | To | Shown |
|---|---|---|---|
| Saved | The person chooses | Unsaved | The choice |
| Unsaved | The person chooses again | Unsaved (replaced) | The newer choice |
| Unsaved | Its save succeeds | Saved | The choice |
| Unsaved | Its save fails | Unsaved | The choice. Logged once |
| Unsaved | Saved values arrive | Unsaved | The choice. Everything else follows the store |
| Unsaved | The app closes | Gone | At the next launch, the last saved value |
