# Implementation Plan: Ingredient Catalog & Pantry

**Branch**: `002-ingredient-pantry`, continued on `002-us2-us3-pantry-filtering` (US2/US3) | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/002-ingredient-pantry/spec.md`

## Summary

Add a second top-level destination listing every ingredient the app knows, filterable by name,
category, and ownership, with each row toggling whether the person owns that ingredient. To make
ownership mean anything, ingredients stop being free text inside recipes and become first-class
records with stable ids that recipe lines reference — a catalog format bump from 1 to 2, applied
to both platforms in this milestone. To make ownership persist, the project stands up its first
user-data store on each platform, with sync-ready record shape from the first write.

Three pieces of work, in dependency order: the contract bump (nothing else compiles without it),
the pantry store (the structural half), and filtering (the cuttable half). Each platform
implements all three natively with no shared code; parity is enforced by a byte-for-byte catalog
diff, a referential-integrity gate, and shared fixtures covering both decode results and filter
results.

## Technical Context

**Language/Version**: Swift 6 (language mode 6, `SWIFT_STRICT_CONCURRENCY: complete`) · Kotlin
2.4.21 (`allWarningsAsErrors`)

**Primary Dependencies**: The Composable Architecture 1.27.0, SwiftData (system framework) on
iOS · Circuit 0.40.0, Compose BOM 2026.12.00, `material3-adaptive` 1.3.0, `androidx.window`
1.5.1, Room 2.8.5 + KSP (version pinned at implementation against Kotlin 2.4.21) on Android

**Storage**: Two tiers, kept separate as Principle IV requires. Read-only bundled
`catalog.json` at `schemaVersion: 2` for ingredients and recipes. SwiftData (iOS) and Room
(Android) for pantry records only — the first user-owned data in the project. The local owner
identifier lives outside both, in `UserDefaults` / `SharedPreferences` (research R6).

**Testing**: Swift Testing + TCA `TestStore` (iOS) · JUnit4 + Circuit `presenterTestOf` +
Turbine (Android), plus Robolectric for the existing semantics assertions. New: an in-memory
`PantryClient` double on iOS and an in-memory `PantryRepository` fake on Android, so no state
test touches a real store; plus a store-level test on each platform that round-trips a
version-1 store (research R9).

**Target Platform**: iOS 27.1+ · Android API 31+, compiled against 37.2

**Project Type**: Two independent native mobile apps sharing a specification, not a codebase

**Performance Goals**: Ingredient list visible within 1 second of launch, from bundle, offline
(SC-001). Filter results within one frame of a keystroke, with no debounce (research R8).

**Constraints**: Fully offline. Layout responds to window size and posture only. No content
beneath a hinge division or hardware occlusion. Pantry writes must be durable across
termination, restart, and update, with no duplicate record per ingredient per owner.

**Scale/Scope**: ~24 recipes · ~60–80 ingredients · 8 categories · 3 screens total (recipe list,
recipe detail, ingredient list) · 2 top-level destinations · 1 new persistent store per platform

## Constitution Check

*GATE: re-evaluated against constitution v3.0.0 on 2026-12-18. The original evaluation was
against v2.0.0; v3.0.0 is a MAJOR amendment that redefined Principle I and added merge gate 7,
so the rows below are not a version-number refresh.*

| Principle | Status | Note |
|---|---|---|
| I — Spec-Governed Development | **PASS** | v3.0.0 redefined this: a spec need no longer be *merged* before implementation, but MUST be complete, committed before the code, and carried in the same pull request. This feature satisfies the new form — spec and clarifications are committed ahead of each platform commit, and the contract relocation in R2 is its own deliberate commit. Three spec corrections landed after code; each declares itself under gate 7 with a reason. |
| II — Unidirectional State Flow | **PASS** | Pantry writes are effects owned by the state layer. SwiftData's `@Query` is prohibited here by this principle, not merely avoided (research R4). |
| III — Platform-Native With Contract Parity | **PASS, with new obligations** | Format v2, the filter normalisation sequence, and the referential-integrity gate are all new contract surface. Filter parity is contracted *behaviourally*, which is the lesson 001 learned the hard way. |
| IV — Offline-First, Sync-Ready Data | **PASS** | First feature where this principle actually binds. Pantry records carry UUID, `updatedAt`, soft delete, and a non-null owner from the first write (FR-019, FR-019a). Catalog tier stays read-only and unsynced. |
| V — Behavior Tested At The State Layer | **PASS** | Every new transition tested on both platforms. Persistence is behind an injectable boundary on both sides, so no state test opens a database. |
| VI — Reference Slice Convention | **PASS, with a required update** | This feature establishes three patterns 001 lacks: persistence, filtering, and multi-branch state composition. Principle VI requires the reference slice be *updated* to match, not merely cited. Scheduled as explicit tasks. |
| VII — Ship Narrow And Finished | **PASS, under protest, recorded** | The feature is larger than any prior slice. See Complexity Tracking. |
| Merge gate 7 (v3.0.0) | **PASS, with three declared corrections** | Enforced by `scripts/verify-commit-order.py`, which CI runs and which reports every declared correction rather than passing it silently. The three are `be9f190` (un-deferring US2/US3), `328c65f` (SharedPreferences and the `catalog.json` name), and `7affd9a` (the 2026-12-18 clarification round). **This PR MUST merge with a merge commit**: the gate reads history, and a squash destroys the evidence it checks. |

**Contract-change rule.** The constitution requires a contract change to bump `schemaVersion`,
update both platforms' decoders and fixtures in the same milestone, and include a migration for
any persisted shape affected. All three are satisfied: version 2, both decoders in this
feature, and — per research R9 — no user-data migration is owed because this feature creates the
store, so the obligation is discharged as explicit store versioning plus a round-trip test.

**Merge gate 6.** This feature adds a screen and changes top-level navigation, which invalidates
every existing screenshot under `docs/screenshots/` rather than merely adding to it. All three
screens must be recaptured at compact and expanded sizes on both platforms — twelve screenshots
(three screens × two window sizes × two platforms), not two.

**Inherited deviation, resolved.** The constitution places shared contracts at
`specs/contracts/`; 001 placed them under its own feature directory. This feature inherits the
contradiction and resolves it (research R2) in a standalone commit landed before any feature
work, because the material is now shared by two features. Confirmed by the owner on 2026-12-16;
Phase 0 of `tasks.md` is unconditional.

## Project Structure

### Documentation (this feature)

```text
specs/002-ingredient-pantry/
├── plan.md              # This file
├── research.md          # Phase 0 output — ten decisions, two marked unverified
├── data-model.md        # Phase 1 output
├── quickstart.md        # Phase 1 output
├── checklists/
│   └── requirements.md  # Spec quality checklist (passed after one clarify round)
├── contracts/
│   ├── catalog-format-v2.md   # The wire format and what changed from v1
│   ├── copy.md                # Every user-facing string, gated by verify-copy.py
│   ├── filtering.md           # Normalisation sequence + filter fixtures
│   ├── layout.md              # Hinge and occlusion geometry; grid column rules
│   └── pantry.md              # Persistence behaviour both platforms must exhibit
└── tasks.md             # Phase 2 output (/speckit-tasks — not created by /speckit-plan)
```

Per research R2, the shared catalog contracts and fixtures move to `specs/contracts/` in a
preparatory commit, which is where the constitution says they belong. The three documents above
are written against that destination.

### Source Code (repository root)

```text
ios/
├── HomeBar/
│   ├── Resources/
│   │   └── catalog.json                  # replaces recipes.json, schemaVersion 2
│   └── Sources/
│       ├── App/
│       │   ├── HomeBarApp.swift           # hosts the two destinations
│       │   ├── RootFeature.swift          # NEW — owns both destination stores (FR-025)
│       │   └── RootView.swift             # NEW — TabView chrome
│       ├── Catalog/                       # existing reference slice, amended for v2
│       │   ├── Recipe.swift               # ingredient lines become references
│       │   ├── CatalogClient.swift        # decodes v2, resolves references
│       │   └── …
│       ├── Ingredients/                   # NEW slice, copying Catalog's structure
│       │   ├── Ingredient.swift
│       │   ├── IngredientCategory.swift
│       │   ├── IngredientFilter.swift     # the normalisation sequence (R3)
│       │   ├── IngredientsFeature.swift   # reducer: list + filter + toggle
│       │   ├── IngredientsView.swift      # adaptive LazyVGrid (R7)
│       │   └── IngredientsStateViews.swift
│       └── Pantry/                        # NEW — persistence, isolated
│           ├── PantryClient.swift         # @Dependency boundary; Sendable values only
│           ├── PantryRecord.swift         # @Model, visible only inside the actor
│           ├── PantryStore.swift          # @ModelActor
│           └── OwnerIdentityClient.swift  # local owner UUID (R6)
└── HomeBarTests/
    ├── IngredientsFeatureTests.swift      # NEW
    ├── IngredientFilterTests.swift        # NEW — the shared filter fixtures
    ├── PantryStoreTests.swift             # NEW — round-trip, soft delete, revival
    └── …                                  # existing suites, amended for v2

android/app/src/
├── main/
│   ├── assets/
│   │   └── catalog.json                   # byte-identical to the iOS copy
│   └── kotlin/com/homebar/
│       ├── HomeBarApplication.kt          # NEW — the six constructions (R5)
│       ├── MainActivity.kt                # hosts NavigationSuiteScaffold
│       ├── catalog/                       # existing slice, amended for v2
│       ├── ingredients/                   # NEW slice
│       │   ├── Ingredient.kt
│       │   ├── IngredientCategory.kt
│       │   ├── IngredientFilter.kt
│       │   ├── IngredientsPresenter.kt
│       │   ├── IngredientsScreen.kt
│       │   ├── IngredientsUi.kt
│       │   └── IngredientsStateUi.kt
│       └── pantry/                        # NEW
│           ├── PantryRepository.kt        # the injectable boundary
│           ├── PantryDao.kt
│           ├── PantryEntity.kt
│           ├── PantryDatabase.kt          # schema version 1, explicitly declared
│           └── OwnerIdentity.kt
└── test/kotlin/com/homebar/
    ├── ingredients/IngredientsPresenterTest.kt   # NEW
    ├── ingredients/IngredientFilterTest.kt       # NEW — same fixtures as iOS
    ├── pantry/PantryRepositoryTest.kt            # NEW
    └── …                                          # existing suites, amended for v2

scripts/
├── verify-catalog.sh or Makefile target   # unchanged in intent, new filename
├── verify-expectations.py                 # path update + new fixture rows
└── verify-references.py                   # NEW — FR-021 referential integrity gate
```

**Structure Decision**: Both platforms gain one feature slice (`Ingredients/`, `ingredients/`)
copied from the existing catalog slice per Principle VI, plus one infrastructure directory
(`Pantry/`, `pantry/`) that is new in kind rather than copied. Persistence is deliberately *not*
placed inside the ingredients slice: the pantry is a data tier the eventual bar feature will also
read, and burying it in the screen that happens to write it first would guarantee a move later.

## Complexity Tracking

> Principle VII requires complexity be justified rather than waived.

| Violation | Why Needed | Simpler Alternative Rejected Because |
|-----------|------------|-------------------------------------|
| **Slice size** — contract bump + first persistence tier + filtering + new navigation, in one feature | All four were requested together, and three of them are genuinely coupled: ownership is meaningless without ingredient identity, filtering by ownership is impossible without the pantry, and a second destination is required to show any of it | Splitting into "ingredient catalog" then "pantry" was the recommended path and was **declined by the owner after the trade was stated**. Recorded here, not re-litigated. The mitigation is that Story 3 (filtering) is independently cuttable, and Principle VII names it as the first thing to go if the milestone runs short |
| **Contract bump touching a merged feature** | Ingredient identity cannot be added without changing how recipe lines are stored, and 001's recipes are the only recipes | Deriving ingredients from existing free text was offered and declined in clarification; it leaves matching as string equality, which is the defect the bar feature would then be built on |
| **Three new verification gates** (`verify-references`, filter fixtures, store round-trip) | FR-021, FR-012, and R9 each state an invariant a person cannot check by looking | Manual review. The repository's own history is the counterargument: 001 shipped a state-layer coverage hole that a reviewer caught, which is why `verify-expectations.py` exists |
| **Pantry as its own directory rather than inside the ingredients slice** | The bar feature will read the pantry without going through the ingredients screen | Co-locating it with its first writer guarantees a refactor in the next feature |
| **Reference slice must be edited, not just copied** | This feature introduces persistence, filtering, and multi-branch composition, none of which 001 demonstrates | Leaving 001 as the exemplar makes it stale, which Principle VI defines as a defect |

### Scope risk, stated plainly

This plan carries more structural novelty than 001 did, and 001 was the feature that took the
longest. The honest risk is Principle VII's named failure mode: two platforms at sixty percent.
The three-stage dependency order above exists to make partial completion *legible* rather than
to prevent it — after stage 1 the app is exactly as capable as it is today on a v2 format, and
after stage 2 it is complete without filtering. Those are both shippable states. The state to
avoid is a filter built on a pantry that does not yet persist on one of the two platforms.

## Post-implementation record

Written after the US1 slice landed, as T092 and T094 require. This section records what the
implementation actually showed, including where it contradicts the plan above.

### R5 — the dependency-injection trigger (T094)

**Not met. Manual DI stands.** R5 said to revisit Koin/Hilt/Metro when wiring grew to the point
of needing construction-order comments. `HomeBarApplication.kt` is 29 lines and carries no
ordering comments; `HomeBarGraph.kt` gained one field this feature (`debugStartRecipeId`) and
still reads top to bottom. Adding a DI framework now would buy nothing a reader cannot already
follow. The next revisit should start from that: the trigger is construction order becoming
hard to state, not the graph merely gaining fields.

One caveat for whoever revisits — the pantry (US2) is the feature that introduces persistence,
and persistence is the first thing here that will need a scope and a lifetime rather than a
single eagerly-built instance. R5's condition is more likely to be met by that work than by
anything in this slice.

### Principle VI — the reference slice (T092)

Two findings, one of them a defect that predates this feature.

**The marker never existed.** Principle VI requires exactly one exemplar slice per platform
"marked as such in the repository". No such mark was present anywhere — not in the source
trees, not in docs. 001 established the slice and cited the principle; 002's plan row above
says "PASS, with a required update", which was not true, because there was nothing to update.
For two features every new slice was told to copy an exemplar that was never identified.
Created now at `docs/reference-slice.md`.

**Two of the three promised patterns do not exist.** The table above committed this feature to
teaching persistence, derived filter state, and multi-branch composition. Only multi-branch
composition was built; persistence belongs to US2 and derived filter state to US3, both
deferred. The marker records that honestly rather than describing a slice the code does not
contain — a marker claiming patterns that are absent would be exactly the stale exemplar
Principle VI calls a defect.
