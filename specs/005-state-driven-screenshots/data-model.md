# Data Model: State-Driven Screenshots

**Feature**: [spec.md](spec.md) | **Contract**: [contracts/scenarios.md](contracts/scenarios.md)

No persisted user data changes. Everything here is either a file in the repository or a value that
lives only inside a render or a debug launch. Constitution Principle IV's sync-ready fields do not
apply: none of these is a user-owned record.

## Scenario (contract file)

Defined by [contracts/scenarios.md](contracts/scenarios.md). Summary:

| Field | Type | Notes |
|---|---|---|
| `id` | string | `screen` or `screen-variant`; unique; the launch argument's value |
| `screen` | `recipe-list` \| `recipe-detail` \| `ingredient-list` | what the image documents |
| `variant` | string? | kebab-case state name |
| `destination` | `recipes` \| `ingredients` | top-level destination at start |
| `catalog` | `"bundled"` \| `{ fixture }` \| `"pending"` | default `"bundled"` |
| `pantry` | string? | key into `pantries` |
| `filters` | `{ query, categories, ownedOnly }`? | ingredients destination only |
| `openRecipe` | uuid? | recipes destination only; required for `recipe-detail` |
| `sizes` | non-empty subset of `compact`, `expanded` | default both |

**Validation** (the contract check, FR-008): schema version is 1; no unknown keys; ids unique and
equal to `screen[-variant]`; derived file names unique; `pantry` names a key of `pantries`;
`fixture` names a file at the top level of `specs/contracts/fixtures/`; `filters` only with the
ingredients destination; `openRecipe` only with the recipes destination and present for
`recipe-detail`; for `bundled` scenarios, every owned id and `openRecipe` exists in the bundled
catalog; every category in `filters` is one of 002's eight. Not checked, on purpose: whether a
scenario's filters leave anything visible. `ownedOnly` with no `pantry` and a `query` nothing
contains are valid, and are how the `ingredient-list-bar-empty` and `ingredient-list-search-empty` scenarios draw 002's
"Your bar is empty" and "No matches".

## Window size (contract file)

`sizes.<class>.<platform>`: width, height, and the platform's scale (iOS `scale`, Android
`density`), plus iOS `horizontalSizeClass`. Read once per render; immutable.

## Scenario inputs (in-process, per platform)

The loader's output. Never written to disk, never visible to release builds.

| Input | iOS | Android |
|---|---|---|
| Catalog source | `CatalogClient` override: bundled, fixture file, or never-returning | `CatalogSource`: assets, fixture directory, or never-completing |
| Pantry | in-memory `PantryClient` seeded with live records for the current owner | in-memory `PantryRepository` seeded likewise |
| Start destination | `RootFeature.State.destination` | `rememberRootState(start)` |
| Open recipe | `CatalogFeature.State.pendingSelectionID` | `CatalogPresenter` initial recipe id |
| Filters | `IngredientsFeature.State` filter input fields | `IngredientsPresenter` initial criteria |

Derived values (filtered rows, narrowed indication, detail content, empty and error states) are
computed by the reducer or presenter. The loader MUST NOT set them.

## Rendered image (file)

`docs/screenshots/<platform>_<width><unit>_<screen>-<size>[-<variant>].png`. PNG, drawn at the size's
scale or density. One per scenario × size × platform. Identified as rendered by the device field
pattern `^[0-9]+(pt|dp)$`.

## Provenance manifest (file)

`docs/screenshots/manifest.json`, written only by `scripts/pull-screenshots.py`:

```json
{
  "commit": "<40-hex sha the images were rendered from>",
  "run": "<GitHub Actions run URL>",
  "scenarioSchemaVersion": 1,
  "platforms": {
    "ios": {
      "xcode": "27.1",
      "simulator": "iPhone 18 Pro",
      "runtime": "iOS 27.1",
      "files": ["ios_402pt_recipe-list-compact.png", "…"]
    },
    "android": {
      "robolectricSdk": 35,
      "roborazzi": "<version>",
      "files": ["android_411dp_recipe-list-compact.png", "…"]
    }
  }
}
```

The pull script refuses to write a manifest whose commit is not the branch's `HEAD` at pull time
(spec FR-010). Device captures are not listed; their provenance stays in the README's capture
record.

## Lifecycle of a rendered image

```text
scenario added ──render (CI)──▶ artifact ──pull──▶ committed ──scenario changed──▶ re-rendered, replaced
                                                     │
                                                     └──scenario removed──▶ deleted on next pull
```
