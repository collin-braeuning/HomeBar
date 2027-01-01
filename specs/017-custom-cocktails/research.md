# Research: Custom Cocktails (017)

Each section records a decision, why, and what else was considered. Decision numbers (D…, A…)
refer to [decisions.md](./decisions.md).

## R1 — Build before sign-in: who owns a custom cocktail

**Decision**: Build local-first now (★ D1). A custom cocktail's owner reference is the device's
local owner id, the UUID the pantry and favorites already use (`OwnerIdentityClient` on iOS,
`PreferencesOwnerIdentity` on Android, 002 research R6). The store reads the owner from that
boundary on every write and never decides it itself.

**Why**:
- The constitution puts authoring in v2 ("no backend") and accounts in v3, and Principle IV
  requires the owner reference from the first commit precisely so that accounts can arrive later
  without a migration. 002 already established the pattern: a local owner that a v3 account
  "claims".
- #63's own direction (Collin: avoid hosting auth, even through Firebase) makes its shape and
  timing the least settled item on the board. Waiting would block the v2 milestone on a v3 item.
- What waiting would buy is nothing structural: the record shape is the same either way.

**The trade, stated plainly**: Collin wrote "#63 must be done first". Building first means that
until #63 lands, custom cocktails live on one device and are lost with it (as the pantry is
today), and #63's spec has to say what signing in does with them. Building after means v2 can't
be finished until v3's auth is.

**Works either way**: if #63 merges first, nothing here changes: the owner boundary returns
whichever owner #63 says is current, and records are written with it. If this merges first, #63
owns the claim (rewrite `ownerId` from the local id to the account id, or map one to the other),
which it already has to do for pantry and favorites. A note for #63 is in the summary.

**Alternatives**: wait for #63 (rejected above); write records with a null owner and fill it at
sign-in (forbidden by Principle IV and 002's P14: a null owner is a contract violation).

## R2 — Where custom cocktails are stored

**Decision**: A new store per platform, separate from the pantry and the recipe preferences:
SwiftData container `UserRecipes.store` (schema `UserRecipesSchemaV1`) and Room database
`user-recipes.db` (version 1). One row per cocktail. Its lines and steps are one JSON text column
in the shape of `contracts/user-recipe-body.md` (A1, A2).

**Why a new store**: same reasons as 008 A22. Adding a table to an existing store is a schema
change with a migration on a store holding real data; a new store at version 1 migrates nothing,
and its B2 round-trip test is the thing that makes a later missing migration fail loudly. The
three stores share the owner identity, not a file.

**Why one row with a JSON body, not child tables for lines and steps**:
- A cocktail is edited and saved as a whole. Last-write-wins at the cocktail level is the right
  merge unit for v3; child rows would invite a per-line merge nobody wants (a line from one device
  and a line from another make a drink nobody wrote).
- Room needs a type converter or child tables for lists; SwiftData's composite `Codable`
  attributes store differently from Room. A JSON string is the same bytes on both platforms, so
  one shared fixture can prove both codecs agree (FR-004), and the future share file (Out of
  Scope) reuses the same shape.
- Searching inside the body is never needed: the list shows name, description and derived match.

**Alternatives**: put the records in the recipe-preferences store at schema version 2 (would show
off a real migration, but risks the favorites and unit data on a store that doesn't need to
change); separate line and step tables (rejected above).

## R3 — The body shape

**Decision**: `contracts/user-recipe-body.md`: `{ "bodyVersion": 1, "lines": [...], "steps":
[...] }`. A line is `ingredientId`, `ingredientName`, optional `amount` + `unit` exactly as catalog
v3 (`ml`, `dash`, or no unit for a count), `entryUnit` (`ml` or `oz`, volume lines only),
optional `preparation`, optional `optional`. Encoding is canonical (key order and number form
fixed) so the two platforms produce identical text.

**Why**:
- Reusing catalog v3's line fields means a decoded body line is a `RecipeIngredientLine` plus two
  fields, and 008's formatter, units fixture and #82's quantity work with no change.
- `ingredientName` is the name when saved. It is shown only when the id is no longer in the
  catalog (R6). Without it, #50 dropping eight ingredients would leave nameless lines.
- `entryUnit` lets the editor reopen a line exactly as typed (FR-023). Without it, someone reading
  in oz would see `25 ml` reopen as `0.75 oz` and save it back as `23 ml`.
- `bodyVersion` is separate from the store schema version: the body can gain a field (for example
  010's measures) without a Room or SwiftData migration, and a share file can name the version it
  carries. A reader refuses a body version it doesn't know and reports it, rather than guessing.

**Alternatives**: storing amounts as typed (oz quarters) and converting at display: would widen
008's units contract and its integer arithmetic for no visible gain (R4 shows ml storage is
exact for every oz entry).

## R4 — Amount entry and oz to ml

**Decision**: `contracts/amount-entry.md`. The amount field accepts digits with at most one
decimal separator (`.` or `,`, in every locale), a whole number and a fraction (`1 1/2`), or a
fraction glyph (`¼ ½ ¾`, alone or after a whole number). ml, dashes and counts need whole numbers;
oz needs a multiple of a quarter. oz is stored as
`ml = (15 × q + 1) div 2`, where `q` is the amount in quarter ounces (that is, `7.5 × q` rounded
half up).

**Why it is exact**: 008 shows ounces as `max(1, (8 × ml + 30) div 60)` quarters. For even `q`,
`ml = 7.5q` and `8ml + 30 = 60q + 30`, which divides to `q`. For odd `q`, `ml = 7.5q + 0.5` and
`8ml + 30 = 60q + 34`, which also divides to `q`. So every quarter-ounce amount reads back as
typed (SC-004), with integer arithmetic only, and no change to `units.md`.

**Why accept a comma everywhere**: the app's copy is English, but the Turkish-locale test run
exists because keyboards differ. A decimal pad in many locales types `,`. Treating both as the
separator is unambiguous because thousands separators are never valid here (10000 is the limit).

**Why a parse contract and fixture**: 008 found that parsing on two platforms is a parity hazard;
`Double("1,5")` and `"1,5".toDoubleOrNull()` disagree with each other and by locale. The contract
defines parsing on characters and integers only, so neither platform's number parser is used.

**Alternatives**: a stepper or wheel picker for oz (slow for 2 oz in quarter steps, poor with
screen readers); store half-millilitres as 010 proposes (only needed if 010 lands; see Related
items in decisions.md).

## R5 — Custom cocktails as recipes

**Decision**: A stored record maps to the existing `Recipe` value with `ownerId` set to its
owner (001 FR-016 reserved `nil` for the bundled catalog), `descriptor` = description (or empty),
`ingredients` = the body's lines, `steps` = the body's steps. Every screen and the match engine
take the merged list: catalog recipes first, then custom cocktails oldest created first (D15).
"Yours" is `ownerId != nil`.

**Why**: everything that already works on a `Recipe` (cards, detail, favorites, units, #82's
quantity, #62's filters, #7's selection) works on a custom cocktail with no special case, which is
what FR-019 needs. The engine is unchanged, so 004's shared fixture and `matchContractVersion`
don't move. 004's "catalog order" for Ready and Not yet becomes "input order", which is what both
engines already do.

**Where the merge happens**:
- iOS: `CatalogFeature.State` keeps the catalog's `status` and gains `userRecipes` and
  `userStore`; a computed merged list replaces every read of `.loaded(recipes)` that resolves an id
  (`select`, `selectedRecipe`, the favorite guard in `CatalogFeature+Preferences.swift`, `match`,
  and `apply(_:)`'s pending selection).
- Android: a new `ListedRecipes` value built from the `SharedCatalog` result and the
  `UserRecipesRepository` observation, used by `CatalogPresenter` and `RecipeDetailPresenter`
  (which today resolves the id against `loaded.recipes` only).

**Performance**: the engine is linear in lines; 100 custom cocktails of up to 20 lines adds at
most 2000 lines to the 99 the catalog has today (about 400 with #50). SC-006's 16 ms is measured
by hand with a 100-cocktail scenario (tasks T071, T072); timing assertions in CI would be flaky,
so the tests check correctness at 100 instead (A13).

## R6 — Lines whose ingredient left the catalog

**Decision**: When a line's `ingredientId` is not in the loaded catalog, the state layer adds a
display-only ingredient for it: same id, name = the saved `ingredientName` followed by the suffix
in `copy.md`, category `other`. It is passed to the engine and the detail's name lookup, never to
the ingredient list or the picker. The engine's next bottles are then filtered to catalog
ingredient ids (filtering removes entries and never reorders, so 004's order still holds) (A6,
★ D20).

**Why**: #50 drops eight ingredients and keeps every other id (010 FR-005, FR-014). A custom
cocktail using Tonic water would otherwise have a line with no name and an engine input naming an
unknown id. Treating it as missing is honest: the person can't mark it in their pantry (unless an
old pantry mark for it survives as an orphan, in which case it is owned and matches, which is also
honest). Suggesting it as a bottle to buy would be a dead end, so it is filtered out.

**What #50 is asked**: that a catalog ingredient id is never reused for a different thing, and
that dropping an ingredient is called out in its PR so custom cocktails are considered. A note
for #50 is in the summary.

## R7 — The editor's state

**Decision**:
- iOS: a new `RecipeEditorFeature` reducer, presented from `CatalogFeature` with
  `@Presents var editor: RecipeEditorFeature.State?` and a sheet. It owns the draft, validation,
  the picker's query, the discard confirmation and the save effect through `UserRecipesClient`.
  On success it sends a delegate action (`.saved(Recipe.ID)`) that `CatalogFeature` handles by
  dismissing and selecting the new id.
- Android: a new `RecipeEditorScreen(recipeId: String?)` Circuit screen and
  `RecipeEditorPresenter`, pushed with `navigator.goTo` from the list's New cocktail button or the
  detail's Edit. On success it pops and, for a new cocktail, goes to `RecipeDetailScreen(newId)`;
  the list updates through the repository's observation.
- Both: a pure `RecipeDraft` value, a pure validator (`RecipeDraftValidator`) whose cases are a
  shared fixture (`fixtures/authoring/draft-cases.json`), and "has changes" defined as
  `draft != original` after normalisation (trimmed name, steps split), so typing a space and
  deleting it asks nothing.

**Why**: Principle II (every change is an action, effects owned by the state layer) and
Principle V (every transition tested with `TestStore` / `presenterTestOf`). Validation as a pure
function with a fixture keeps the copy and the rules identical across platforms. A separate
editor feature keeps `CatalogFeature.swift` (199 lines) and `CatalogUi.kt` (391 lines) under
their lint limits.

**Alternatives**: editor inside `CatalogFeature` (too large, and the editor has its own
lifecycle); Android editor as a dialog over the list (loses back handling and state on rotation).

## R8 — Choosing an ingredient

**Decision**: Same behaviour, native controls (★ D7):
- iOS: tapping Add ingredient opens a sheet with a `List` of ingredients and `.searchable`,
  focused; rows show the name and the category's display name (002's
  `IngredientCategory+Display.swift`); tapping a row adds the line and closes the sheet.
- Android: Add ingredient adds an `ExposedDropdownMenuBox` with an editable text field
  (`MenuAnchorType.PrimaryEditable`); typing opens a drop-down of matches; choosing one fills the
  line. This is Material's "dropdown with typing search", the control Collin named.
- Both: matches use `normalizeIngredientName` and containment (002 `filtering.md`), ordered by
  normalised name then id, at most 50 shown (the whole list today is 76, 114 with #50), with the
  count announced (`12 ingredients`) on change and the empty copy when none match.

**Why native controls**: Principle III forbids shared chrome. A drop-down menu is unidiomatic on
iOS for a long list; a full-screen searchable picker is unidiomatic on Android when the field can
search in place.

## R9 — Photos

**Decision**:
- Picking: iOS `PhotosPicker` (PhotosUI, `matching: .images`), Android
  `ActivityResultContracts.PickVisualMedia(ImageOnly)` from `activity-compose`, which is already a
  dependency. Neither needs a permission or an Info.plist / manifest entry. No new library.
- Processing (off the main thread, in the state layer's effect): iOS ImageIO
  `CGImageSourceCreateThumbnailAtIndex` with `kCGImageSourceThumbnailMaxPixelSize` 1600 and
  `kCGImageSourceCreateThumbnailWithTransform`, then JPEG at quality 0.8; Android `ImageDecoder`
  (minSdk 31) with `setTargetSize` keeping the aspect ratio, then `Bitmap.compress(JPEG, 80)`.
  Re-encoding drops EXIF, including location (D23).
- Storage: `Application Support/UserRecipePhotos/<photoId>.jpg` and
  `filesDir/user-recipe-photos/<photoId>.jpg`. The record holds `photoId`; a new photo gets a new
  id, so a sync can tell a changed photo from an unchanged one by id alone. The old file is
  deleted after the record write succeeds; if the write fails, the new file is deleted instead.
  On store open, files with no live record are removed (a crash between write and delete leaves
  nothing behind).
- Behind the same boundary as the store (`UserRecipesClient.savePhoto` / `UserRecipesRepository`),
  so tests substitute it.

**Why library only**: the camera needs `NSCameraUsageDescription` and a UIKit wrapper on iOS, and
a `TakePicture` contract with a `FileProvider` on Android: two more pieces of plumbing per
platform for a second way to do the same thing. It is a clean later addition.

## R10 — When the store fails

**Decision**: Open failure: no in-memory fallback (★ D17). The list shows the catalog, the
store notice and no New cocktail button; one report on a new "User recipes store failed" channel
(operations `open`, `read`, `observe`, `write`, `photo`; error type only, never a name, id or
count). Read or observe failure: report, keep what was shown. Write failure: report, keep the
editor open with the error (★ D16).

**Why no fallback here when 002 and 008 have one**: a pantry mark or a favorite made in a session
that doesn't persist is a small loss the person can redo. A cocktail typed out over two minutes
that silently disappears at the end of the session is a real loss, and the person was never told.
Not offering New cocktail is the honest version.

## R11 — The `Yours` filter and #62

**Decision**: A `Yours` toggle beside the favorites toggle, built exactly as 008's (screen state,
off at launch, narrows each group, empty note, never changes matching) (★ D4). Combined with
favorites it is an AND. If #62's filters (spec 015) are on `main` when US1 is built, `Yours` is
added to 015's filter set instead and this spec's FR-018 is read through 015's model.

**Why**: with 24 recipes a custom cocktail is easy to find; with 90 (#50) it isn't, and sorting
custom cocktails first would break 004's tested order (008 A10 made the same call for favorites).

## R12 — The source line and #49

**Decision**: A custom cocktail's recipe screen ends with `Source: Your recipe`. If #85 (009's
source line) is on `main`, use its view with the text `Your recipe` (no edition or collection);
if not, US1 adds the line for custom cocktails only, in 009's position (last element, secondary
text) and spoken form (`Source, Your recipe`) (★ D3). No `source` field is stored: it follows
from ownership.

## R13 — Screenshots and scenarios

**Decision**: `scenarios.json` moves to the next `schemaVersion` (3 → 4 if nothing else bumped it
first) with a top-level `userRecipes` object (named sets of custom cocktails, like `pantries`), a
scenario key `userRecipes` naming one, `yoursOnly`, a new screen `recipe-editor`, and an `editor`
key (`new`, or a custom cocktail id, plus an optional `query` for the picker). New scenarios:

| id | Screen | Shows |
|---|---|---|
| `recipe-list-yours` | recipe-list | Custom cocktails in their groups, `Yours` labels, home-shelf pantry |
| `recipe-list-yours-empty` | recipe-list | `Yours` filter on, no custom cocktails |
| `recipe-list-yours-unavailable` | recipe-list | The store notice, no New cocktail (compact only) |
| `recipe-detail-yours` | recipe-detail | A custom cocktail with `Yours`, `Source: Your recipe` and an orphaned line |
| `recipe-detail-yours-photo` | recipe-detail | The same with a photo (US3; an original test photo bundled with the screenshot targets) |
| `recipe-editor-new` | recipe-editor | Empty editor |
| `recipe-editor-filled` | recipe-editor | A filled editor with a validation error showing |
| `recipe-editor-picker` | recipe-editor | The ingredient picker with `verm` typed |
| `recipe-editor-edit` | recipe-editor | An existing cocktail with an orphaned line flagged and Delete showing (US2) |

**Why**: adding keys and a screen is a version bump under 005's rule and 008 A32. #82 (014) and
#62 (015) may bump the same file; whichever merges second takes the next number and rebases its
readers (Related items).

## R14 — Accessibility and layout

**Decision** (`contracts/editor.md`):
- Every field has a visible label and the same accessible name; an error is attached to its field
  (on iOS the error text is read as part of the field's accessibility value; on Android through
  `semantics { error(...) }`) and the first one is announced on a failed save.
- Each line is one accessibility element with actions `Move up`, `Move down` (US2), `Remove`,
  and its fields reachable inside it.
- The editor is one column of at most 640 points / dp, centred in expanded windows, and laid out
  in the larger pane away from the hinge on a folded-open foldable (iOS `ReservedRegion`, Android
  `FoldingFeature`), never under it. On iOS it is a sheet (`.presentationSizing(.page)` on regular
  width); on Android a full-screen destination.
- Largest text sizes: fields stack vertically; the measure kind and amount wrap below the
  ingredient name.

## R15 — Lint and file sizes

`CatalogFeature.swift` (199 lines), `CatalogListView.swift` (155), `RecipeDetailView.swift` (232),
`CatalogUi.kt` (391), `RecipeDetailUi.kt` (317) and `CatalogPresenter.kt` (167) take only small
additions; the editor, picker, store and photo code go in new folders (`Sources/UserRecipes/`,
`Sources/Editor/`; `userrecipes/`, `editor/`), so SwiftLint's default limits (#54) aren't reached
(A14). New folders mean `make ios-project` on the Mac.
