# Data Model: Load the Catalog Once, Report Problems Where It Loads (006)

No stored data changes. Nothing is persisted, migrated or synced, and the catalog's wire format
(`specs/002-ingredient-pantry/contracts/catalog-format-v2.md`) and its decoded types
(`CatalogLoadResult`, `SkipRecord`, `IngredientSkipRecord`, `CatalogError` /
`CatalogLoadResult.Failed`) are unchanged. What this feature adds is one in-memory holder per
process with a small lifecycle.

## Shared load

One per process. iOS: the live value of the `sharedCatalog` dependency. Android: the
`SharedCatalog` held by `HomeBarGraph`, which `HomeBarApplication` builds once per process.

| Field | Meaning |
|---|---|
| decoder | The pure catalog read: `CatalogClient.load` (iOS), `CatalogRepository.load` (Android). Unchanged. |
| diagnostics | The three existing catalog channels (`specs/contracts/diagnostics.md`). Unchanged. |
| in-flight | The read in progress, if any. Every asker awaits this one read. |
| kept | The outcome once the read has finished: a loaded result or a catalog failure. Never cleared within the process. |

### Lifecycle

```text
          first asker                     read finishes
 Idle ─────────────────▶ Reading ──────────────────────────▶ Kept(outcome)
                           │  ▲                               │
   later askers wait here ─┘  └─ an asker that goes away      │ every later asker
                                 does not cancel the read     ▼ gets `kept`, no read
```

Transition rules (each is an obligation in `contracts/shared-catalog.md` and is tested):

1. **Idle → Reading** happens on the first request from any reader. Nothing reads at launch.
2. **Reading → Kept** reports, in this order, every ingredient skip, then every recipe skip, or
   the one catalog failure; *then* stores the outcome; *then* returns it to every waiting asker.
   Reporting before returning is what keeps the log ahead of any error state on screen.
3. **Kept** is terminal for the process. A failure is kept exactly like a success.
4. There is no transition out of **Reading** other than to **Kept**. Cancelling an asker does not
   cancel the read.

### Synchronous view of `kept`

`current` (Android property) / `current()` (iOS closure) returns the kept outcome, or nothing if
the read has not finished. Readers use it to start in their final state when the read is already
done (spec FR-006). It never starts a read.

## Readers

Each reader keeps its own state exactly as today; only where its catalog result comes from
changes.

| Reader | Platform | Its catalog-derived state | Today's source | After 006 |
|---|---|---|---|---|
| `CatalogFeature` | iOS | `status`, `ingredients`, selection guards | own `catalog.load()` + reporting | `sharedCatalog`; no reporting |
| `IngredientsFeature` | iOS | `status` (and, on PR #17, the derived visible list) | own `catalog.load()` | `sharedCatalog` |
| `CatalogPresenter` | Android | `CatalogScreen.State` | own `repository.load()` + reporting, retained | `SharedCatalog`; no reporting; not retained |
| `RecipeDetailPresenter` | Android | `Resolution` → `RecipeDetailScreen.State` | own `repository.load()`, retained | `SharedCatalog`; not retained |
| `IngredientsPresenter` | Android | `IngredientsScreen.State` | own `repository.load()`, retained | `SharedCatalog`; not retained (filter criteria stay retained on PR #17) |

iOS recipe detail reads `CatalogFeature.State` and is not a separate reader.

## Unchanged invariants this feature must keep

- `.empty` and `.failed` stay distinct in every reader (001 FR-007, 002 FR-010).
- Selection is refused for any id not in the loaded set (001 data-model, Selection).
- `CatalogFeature.State.hasStartedLoading` and `IngredientsFeature.State.hasStartedLoading` keep
  their meaning ("this feature has asked for the catalog"); a second `.onAppear` still does
  nothing.
- The debug launch seed (`pendingSelectionID` on iOS, `debugStartRecipeId` on Android) is applied
  when the recipe list first receives a loaded outcome, whether that arrives through the effect
  or synchronously from `current`.
