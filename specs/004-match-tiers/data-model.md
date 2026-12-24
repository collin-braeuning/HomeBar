# Data Model: Match Tiers & the "Almost Make" List

Nothing here is stored. Every entity is derived from the catalog (001/002) and the owned set
(002) and recomputed when either changes.

## Inputs (existing)

| Input | Source | Notes |
|---|---|---|
| Decoded catalog | 002 `catalog-format-v2.md` | Ingredients `{id, name, category}`; recipes with lines `{ingredientId, measure?, preparation?}`. Skipped entries are absent. |
| Owned set | 002 `pantry.md` | Ingredient ids with an undeleted pantry record. May contain ids the catalog lacks. |

## MatchPolicy

| Field | Type | Notes |
|---|---|---|
| `garnishesOptional` | Boolean | Shipped default lives in one named constant per platform (`MatchPolicy.default`, iOS; `MatchPolicy.DEFAULT`, Android). |

## MatchTier

`ready` · `missingOne` · `unavailable`. Exactly these (constitution).

## MatchGroup

`ready` · `oneAway` · `twoAway` · `notYet`, in that order. Presentation only.

| Group | Tier | Missing count |
|---|---|---|
| ready | ready | 0 |
| oneAway | missingOne | 1 |
| twoAway | unavailable | 2 |
| notYet | unavailable | ≥ 3 |

## MatchResult

| Field | Type | Rule |
|---|---|---|
| `recipeId` | id | |
| `tier` | MatchTier | FR-004 |
| `missing` | [ingredient id] | Required, not owned; distinct; ordered by normalised name, then id |
| `optionalMissing` | [ingredient id] | Optional, not owned, not also required; same order |
| `unlockScore` | Int | FR-010; meaningful for oneAway and twoAway, 0 otherwise |

## NextBottle

| Field | Type | Rule |
|---|---|---|
| `ingredientId` | id | Unowned, required by some recipe |
| `readyUnlocks` | Int ≥ 1 | Recipes whose missing list is exactly this ingredient |
| `recipesCloser` | Int ≥ 1 | Recipes whose missing list contains it |

## MatchOutcome

The engine's return value.

| Field | Type |
|---|---|
| `ready`, `oneAway`, `twoAway`, `notYet` | [MatchResult], each already ordered (FR-009, FR-010) |
| `nextBottles` | [NextBottle], at most 3, ordered (FR-013) |

## State additions (UI phase)

| Platform | Addition |
|---|---|
| iOS `CatalogFeature.State` | `owned: Set<UUID>?` (nil = not read), `pantryNotice: Bool` (the last read failed; `owned` decides which notice shows); `match: MatchOutcome?` as a computed property, never stored |
| Android `CatalogPresenter` | collect the owned set as `Set<String>?` with the same `pantryNotice`; derive `MatchOutcome?` with `remember(catalog, owned)` |
