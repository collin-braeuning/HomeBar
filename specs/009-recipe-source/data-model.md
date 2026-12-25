# Data Model: Recipe Source (009)

Only the bundled catalog changes. No user data, no store, no migration.

## Bundled catalog

### Recipe (changed)

| Field | Type | Rule |
|---|---|---|
| `source` | RecipeSource? | Optional; absent or `null` means none. Wire rules in [contracts/catalog-format-v4.md](./contracts/catalog-format-v4.md) |
| every other field | | Unchanged from 008's v3 |

### RecipeSource (new)

| Field | Type | Rule |
|---|---|---|
| `name` | String | Required, non-blank |
| `edition` | String? | Optional, non-blank when present |
| `collection` | String? | Optional, non-blank when present |
| `url` | URL? (iOS), String? (Android) | Optional, a web address as the contract defines |

A value type on both platforms (iOS `struct RecipeSource: Equatable, Sendable`, Android
`data class RecipeSource`), a property of `Recipe`. Not stored, not compared by any engine.

## Derived state (never stored)

### Recipe detail

The detail state already holds the selected `Recipe`, so the source is available without a new
state field. The two display strings (visible and spoken) are computed by a pure formatter per
platform:

- iOS: `RecipeSource.displayText` and `RecipeSource.spokenText` (in `Recipe.swift`).
- Android: `RecipeSource.displayText(label)` and `RecipeSource.spokenText(label)` (in
  `Recipe.kt`), taking the label from `strings.xml` so the formatter stays a plain function.

One new action or event, `sourceTapped` / `SourceTapped`, sent only by a line with a `url`. The
state layer looks the address up from the recipe in state and opens it through an injected opener
(iOS `@Dependency(\.openURL)`, Android a function passed to the presenter), so tests record what
would open. No state changes.

### Diagnostics

No new channel. Source faults are recipe faults and go through the existing *Entry skipped*
channel with their field paths (`specs/contracts/diagnostics.md` unchanged).
