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
| `filtersApplied` | `"initially"` \| `"afterLoad"` | version 2 only (FR-018); default `"initially"`; only with `filters` |
| `openRecipe` | uuid? | recipes destination only; required for `recipe-detail` |
| `sizes` | non-empty subset of `compact`, `expanded` | default both |

**Validation** (the contract check, FR-008): schema version is 2; no unknown keys; ids unique and
equal to `screen[-variant]`; derived file names unique; `pantry` names a key of `pantries`;
`fixture` names a file at the top level of `specs/contracts/fixtures/`; `filters` only with the
ingredients destination; `openRecipe` only with the recipes destination and present for
`recipe-detail`; for `bundled` scenarios, every owned id and `openRecipe` exists in the bundled
catalog; every category in `filters` is one of 002's eight; `filtersApplied` is `"initially"` or
`"afterLoad"`, only with `filters` that set at least one criterion, and not with a `pending`
catalog. Not checked, on purpose: whether a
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
| After-load deliveries (FR-018) | `LoadedScenario.afterLoadActions: [IngredientsFeature.Action]` | `ScenarioInputs.afterLoadEvents: List<IngredientsScreen.Event>` |

For an `afterLoad` scenario the filter row is empty (no filter in the starting state) and the
after-load row holds the criteria as the controls' own actions or events, in contract order
(contracts/scenarios.md, Applying a scenario, step 6). For every other scenario the after-load
row is empty. The renderer, the loader tests and, later, the debug launch all deliver the row the
same way: once the first layout is done, one at a time, settling after each.

Derived values (filtered rows, narrowed indication, detail content, empty and error states) are
computed by the reducer or presenter. The loader MUST NOT set them.

## Rendered image (file)

`docs/screenshots/<platform>_<width><unit>_<screen>-<size>[-<variant>].png`. PNG, drawn at the size's
scale or density. One per scenario × size × platform. Identified as rendered by the device field
pattern `^[0-9]+(pt|dp)$`.

## Provenance manifest (file)

`docs/screenshots/manifest.json`, written only by `scripts/copy-screenshots.py`. Each platform
has its own entry because the two are rendered on different machines and may be refreshed in
different commits; a refresh rewrites only its own platform's entry.

```json
{
  "scenarioSchemaVersion": 2,
  "platforms": {
    "ios": {
      "commit": "<40-hex sha HEAD was at when the render was copied>",
      "uncommittedChanges": false,
      "host": "macOS 26.2 arm64",
      "xcode": "27.1",
      "simulator": "iPhone 18 Pro",
      "runtime": "iOS 27.1",
      "files": ["ios_402pt_recipe-list-compact.png", "…"]
    },
    "android": {
      "commit": "<40-hex sha>",
      "uncommittedChanges": false,
      "host": "Windows 11 AMD64",
      "robolectricSdk": 35,
      "roborazzi": "<version>",
      "files": ["android_411dp_recipe-list-compact.png", "…"]
    }
  }
}
```

`uncommittedChanges` is true when the working tree had changes outside `docs/screenshots/` at
copy time, so the commit alone does not reproduce the images. Toolchain fields come from the
renderer's own `manifest-<platform>.json`. Device captures are not listed; their provenance stays
in the README's capture record.

## Lifecycle of a rendered image

```text
scenario added ──render (local)──▶ .build/screenshots ──copy──▶ committed ──scenario changed──▶ re-rendered, replaced
                                                                   │
                                                                   └──scenario removed──▶ deleted on next copy
```
