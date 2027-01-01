# Data Model: Custom Cocktails (017)

Principle IV's three tiers stay apart: the bundled catalog (unchanged, read-only), user data (one
new record type in a new store, plus photo files beside it), and derived state (the merged recipe
list, the editor's draft, validation results; never stored).

## Bundled catalog

Unchanged. No catalog `schemaVersion` bump. The catalog's `Recipe` and `RecipeIngredientLine`
types are reused for custom cocktails (below).

## User data: new store, schema version 1

SwiftData container `UserRecipes.store` (`UserRecipesSchemaV1`, an empty
`UserRecipesMigrationPlan`); Room database `user-recipes.db` (`UserRecipesDatabase.VERSION = 1`).
Identifiers are lower-case UUID strings on Android and `UUID` on iOS; timestamps are UTC (`Date`
on iOS, epoch milliseconds on Android), as in the pantry and preferences stores.

### UserRecipeRecord

| Field | Type | Notes |
|---|---|---|
| `id` | UUID | Primary key. Kept across every edit and the delete (FR-025) |
| `ownerId` | UUID | Never null. The owner identity at the time of the first write (contract S10) |
| `name` | String | Trimmed, 1–60 characters |
| `descriptor` | String | Trimmed, 0–80 characters. Empty means none |
| `body` | String | Canonical JSON, [contracts/user-recipe-body.md](./contracts/user-recipe-body.md) |
| `photoId` | UUID? | `null` = no photo. A new id for each new photo (research R9) |
| `createdAt` | timestamp | Set once. Orders custom cocktails in the list (oldest first) |
| `updatedAt` | timestamp | Advanced only by a write that changes something (FR-005) |
| `deletedAt` | timestamp? | `null` = live. Set = deleted; the row is kept as a tombstone |

Index: `(ownerId, deletedAt)`.

Transitions:

```
none        --save(draft)--> new record: new id, createdAt = updatedAt = now, deletedAt null
live        --save(draft)--> same id; changed fields written, updatedAt = now     (no write if nothing changed)
live        --delete-------> deletedAt = now, updatedAt = now, photoId = null      (photo file removed after)
deleted     --save/delete--> refused (not found); nothing written
```

A deleted record is never revived: there is no undo (★ D18). Purging tombstones is v3's call, as
002 left it for pantry records.

### Photo file

Not a record: a JPEG at `UserRecipePhotos/<photoId>.jpg` (iOS, Application Support) or
`user-recipe-photos/<photoId>.jpg` (Android, `filesDir`). Long edge at most 1600 px, no metadata.
Exists only while a live record names its `photoId`; the store removes others when it opens.

## The body (inside `UserRecipeRecord.body`)

| Field | Type | Notes |
|---|---|---|
| `bodyVersion` | Int | `1` |
| `lines` | [BodyLine] | 1–20 |
| `steps` | [String] | 0–30, each trimmed, 1–300 characters |

### BodyLine

| Field | Type | Notes |
|---|---|---|
| `ingredientId` | UUID | A catalog ingredient id when saved |
| `ingredientName` | String | The catalog name when saved. Shown only if the id leaves the catalog |
| `amount` | Int? | As catalog v3: 1–10000. Absent = no measure |
| `unit` | `ml` / `dash` / absent | As catalog v3. Absent with an amount = a count |
| `entryUnit` | `ml` / `oz` / absent | Present exactly when `unit` is `ml`. Which unit the editor shows |
| `preparation` | String? | Trimmed, 1–30 characters |
| `optional` | Bool | Absent = `false` |

Decoded, a `BodyLine` becomes a `RecipeIngredientLine` (`ingredientId`, `amount`, `unit`,
`preparation`, `optional`); `ingredientName` and `entryUnit` stay on the custom-cocktail value for
the editor and for orphan display.

## Derived state (never stored)

### Custom cocktail as a `Recipe`

| `Recipe` field | From |
|---|---|
| `id` | record `id` |
| `name` | record `name` |
| `descriptor` | record `descriptor` (may be empty; the card hides an empty one) |
| `ingredients` | body lines as `RecipeIngredientLine` |
| `steps` | body steps |
| `updatedAt`, `deletedAt` | record |
| `ownerId` | record `ownerId` (never `nil`; that is what makes it "Yours") |

iOS adds `var isUserAuthored: Bool { ownerId != nil }` on `Recipe`; Android adds
`val isUserAuthored: Boolean get() = ownerId != null`.

### Listed recipes

`catalog.recipes + userRecipes.sortedBy(createdAt, then id)`. Every id lookup (select, detail,
favorite guard, match) resolves against this list. Display ingredients are the catalog's plus one
display-only ingredient per orphaned id (research R6).

### Recipe list state additions

| iOS `CatalogFeature.State` | Android `CatalogScreen.State.Loaded` | Meaning |
|---|---|---|
| `userRecipes: IdentifiedArrayOf<UserRecipe>` | (inside `recipes`) | Live custom cocktails |
| `userStore: UserStoreStatus` (`.opening`, `.open`, `.unavailable`) | `userStore: UserStoreStatus` | Whether New cocktail shows and the notice |
| `yoursOnly: Bool` | `yoursOnly: Boolean` | The `Yours` filter. Screen state, off at launch |
| `@Presents editor: RecipeEditorFeature.State?` | (its own screen) | The open editor |

`UserStoreStatus` is an enum, never a string (reference slice coding style).

### RecipeDraft (the editor)

| Field | Type | Notes |
|---|---|---|
| `recipeId` | UUID? | `nil` for a new cocktail |
| `name` | String | As typed |
| `descriptor` | String | As typed |
| `lines` | [DraftLine] | In display order |
| `stepsText` | String | The steps box, as typed |
| `photo` | `.unchanged` / `.none` / `.new(file)` | US3 |

`DraftLine`: a local id (for list identity and Move up/down), `ingredientId`, `ingredientName`,
`measureKind` (`ml`, `oz`, `dashes`, `count`, `none`), `amountText` (as typed), `preparation`,
`optional`.

`RecipeDraft.from(record)` fills `amountText` from the stored amount in the line's `entryUnit`
(`formatEntry` in `contracts/amount-entry.md`), so opening and saving with no edits produces the
same record and no write (FR-023).

### Validation result

A list of `DraftProblem` values (enum with associated data: `nameMissing`, `nameTooLong`,
`descriptorTooLong`, `noLines`, `tooManyLines`, `amountInvalid(lineIndex, kind)`,
`amountNotQuarter(lineIndex)`, `preparationTooLong(lineIndex)`, `ingredientNotInCatalog(lineIndex)`,
`tooManySteps`, `stepTooLong(stepIndex)`), in field order. Copy for each is in
[contracts/copy.md](./contracts/copy.md). Cases: `fixtures/authoring/draft-cases.json`.
