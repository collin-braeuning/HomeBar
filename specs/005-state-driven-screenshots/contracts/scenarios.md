# Contract: Screenshot Scenarios

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) | **Data model**: [../data-model.md](../data-model.md)

**File**: [`specs/contracts/screenshots/scenarios.json`](../../contracts/screenshots/scenarios.json)
| **schemaVersion**: 4 (2 added `filtersApplied`; 3 added the recipe preferences, 008; 4 added `quantity`, 014)

Every rule here MUST hold identically on both platforms. The file is read by each platform's
screenshot renderer and by each debug build's scenario launch; nothing else defines a scenario.

## Top level

| Key | Type | Rule |
|---|---|---|
| `schemaVersion` | integer | `4`. A reader MUST refuse any other value, `1` to `3` included, and fail the run, as catalog readers do (002 FR-017). |
| `note` | string | Free text. Ignored by readers. |
| `sizes` | object | Exactly the keys `compact` and `expanded`. See [Sizes](#sizes). |
| `pantries` | object | Named sets of owned ingredient ids. Keys are lowercase kebab-case. |
| `scenarios` | array | One or more [scenarios](#scenario). Order is not significant. |

Unknown keys at any level MUST fail the contract check (FR-008). They are refused rather than
ignored so that a misspelt key (`ownedonly`) cannot silently render the default.

## Sizes

Each size class carries one entry per platform. Values are the devices today's gate 6 shots were
taken on (spec FR-006), so the switch from captured to rendered changes how the image is made, not
what window it shows.

| Key | iOS | Android |
|---|---|---|
| `width`, `height` | points | dp |
| `scale` (iOS) | display scale the image is drawn at | — |
| `density` (Android) | — | Android density qualifier (`xxhdpi`, `hdpi`) the image is drawn at |
| `horizontalSizeClass` (iOS) | `compact` or `regular`, applied as a trait | — |
| `device` | the device these values come from; documentation only | same |

The rendered *device* field of a file name is `<width>pt` on iOS and `<width>dp` on Android.

## Scenario

| Key | Required | Type | Default | Rule |
|---|---|---|---|---|
| `id` | yes | string | — | Equals `screen`, or `screen` + `-` + `variant`. Unique. Used as the debug launch argument's value. |
| `screen` | yes | enum | — | `recipe-list`, `recipe-detail`, `ingredient-list`. The thing the image documents. |
| `variant` | no | string | none | Lowercase kebab-case. Distinguishes states of one screen. |
| `destination` | yes | enum | — | `recipes` or `ingredients`: the top-level destination selected at start. |
| `catalog` | no | see below | `"bundled"` | Where the state layer's catalog comes from. |
| `pantry` | no | string | none (nothing owned) | A key of `pantries`. |
| `filters` | no | object | none | Ingredient list filters; see below. Only valid with `destination: ingredients`. |
| `filtersApplied` | no | enum | `"initially"` | Version 2 (FR-018). `"initially"`: the filters are part of the starting state. `"afterLoad"`: they are delivered after the screen has settled with no filter; see [Applying a scenario](#applying-a-scenario). Only valid with `filters` that set at least one criterion away from its default (a non-empty `query`, a non-empty `categories`, or `ownedOnly: true`), and not with a `pending` catalog. |
| `openRecipe` | no | uuid | none | A recipe whose detail is open. Only valid with `destination: recipes`, and required when `screen` is `recipe-detail`. |
| `favorites` | no | array of recipe uuids | `[]` | Version 3 (008). The favorites in the in-memory preferences store. No duplicates. Only valid with `destination: recipes`. |
| `unit` | no | enum | none (nothing chosen) | Version 3 (008). `ml`, `oz` or `parts`: the unit saved in that store. Only valid with `destination: recipes`. |
| `favoritesOnly` | no | boolean | `false` | Version 3 (008). The favorites filter's starting state. Only valid with `destination: recipes`. |
| `quantity` | no | integer | `1` | Version 4 (014). The recipe detail's quantity when it opens, 1 to 4. Only valid with `openRecipe`. |
| `sizes` | no | array | `["compact", "expanded"]` | A non-empty subset of the size classes. |

### `catalog`

- `"bundled"`: the catalog the app ships (`catalog.json`, byte-identical on both platforms).
- `{ "fixture": "<file>" }`: a file in `specs/contracts/fixtures/` (top level only). Its outcome
  (loaded, empty, failed, with skips) is whatever `specs/contracts/expectations.md` contracts for
  that file. The scenario adds no expectations of its own.
- `"pending"`: a source whose load never completes. The state layer stays in its loading state for
  as long as the render waits.

### `filters`

| Key | Type | Default | Meaning |
|---|---|---|---|
| `query` | string | `""` | The search text, as typed. Normalised by the platform per 002 `contracts/filtering.md`. |
| `categories` | array of category values | `[]` | The selected category set. Empty means no category restriction. |
| `ownedOnly` | boolean | `false` | The owned-only filter. |

Any combination is valid, including one that leaves nothing visible: a `query` no ingredient
contains is 002's "No matches", and `ownedOnly: true` with no `pantry` is 002's "Your bar is
empty" (002 FR-010). The contract check MUST NOT reject either; which presentation results is the
state layer's to decide, not the scenario's.

## Applying a scenario

A platform applies a scenario by supplying its inputs to the state layer, never by writing the
resulting state (spec FR-004):

1. Substitute the catalog source dependency with the scenario's `catalog`.
2. Substitute the pantry dependency with an in-memory pantry holding exactly the scenario's owned
   ids, each as a live (not soft-deleted) record for the current owner. The device's stored pantry
   is neither read nor written (FR-015).
   *Version 3 (008).* Substitute the recipe preferences dependency the same way: an in-memory
   store holding exactly the scenario's `favorites` and `unit` for the current owner, supplied
   for every scenario, so the device's saved preferences are neither read nor written.
3. Start at `destination`.
4. Set the input fields the state layer already exposes for an initial selection (`openRecipe`, `quantity`,
   `favoritesOnly`) and for filters. `quantity` seeds only the detail the scenario opens: a recipe opened after
   going back starts at 1. Values the state layer derives from them (the filtered list, the narrowed
   banner, the detail content) are computed by the state layer, not supplied.
5. Let the state layer settle: the catalog load has finished (or, for `pending`, has started and
   not finished) and no effect is still in flight.
6. *Version 2 (FR-018).* When `filtersApplied` is `"afterLoad"`, step 4 sets no filters. After
   step 5, and after the screen has completed a layout pass, deliver each criterion that differs
   from its default as the action or event the screen's own control sends, settling as in step 5
   after each:

   | Order | Criterion | Delivered when | iOS (`IngredientsFeature.Action`) | Android (`IngredientsScreen.Event`) |
   |---|---|---|---|---|
   | 1 | `query` | non-empty | `queryChanged(query)`, once, with the whole text | `QueryChanged(query)`, once |
   | 2 | each of `categories` | listed | `categoryToggled(category)`, in contract order | `CategoryToggled(category)`, in contract order |
   | 3 | `ownedOnly` | `true` | `ownedOnlyChanged(true)` | `OwnedOnlyChanged(true)` |

   Render only after the last has settled. This is still an input to the state layer, not
   interface driving (FR-009). A layout pass is complete when the renderer's existing settle
   condition holds and the first frame has been laid out (iOS: the post-settle wait and the
   window's `layoutIfNeeded()`; Android: Compose idle with no "Loading" description). The debug
   launch (FR-014) applies the same steps once the app's first screen has appeared.

A reference the state layer cannot satisfy (an `openRecipe` or a favorite absent from the loaded
catalog, an
owned id the catalog does not contain) MUST fail the render with the scenario id, never fall back
to a default screen. The contract check (FR-008) catches these for `bundled` before any render.

## File names

`<platform>_<width><unit>_<screen>-<size>[-<variant>].png`, for example
`ios_402pt_recipe-detail-compact.png` and `android_411dp_ingredient-list-expanded-owned-only.png`.
The size class sits before the variant, matching the existing schema in
`docs/screenshots/README.md` (`ingredient-list-compact-category`).

A variant names what the image shows (FR-016): `marked`, not `owned`, for a pantry with no
filter, because "owned" beside an owned-only toggle reads as the filter being on.

A file in `docs/screenshots/` is a **rendered image** if its device field matches
`^[0-9]+(pt|dp)$`, and a **device capture** otherwise. Refreshing rendered images never touches
device captures (FR-013).

## Versioning

Adding a scenario or a pantry is not a version change: it uses only keys the readers already
understand. Renaming a scenario is not either: ids are values, not keys. Adding a key, a screen, a destination, a catalog kind, or changing a default is a
`schemaVersion` bump, applied to both platforms' readers in the same milestone (constitution,
Contract changes). `filtersApplied` (FR-018) is the first such bump, to version 2. The file, both
readers and the contract check move to version 2 together (tasks T048–T050); version 1 files
are then refused. Version 3 (008, task T050) adds `favorites`, `unit` and `favoritesOnly` the same
way; version 2 files are then refused. Version 4 (014, task T035) adds `quantity`; version 3 files are
then refused.
