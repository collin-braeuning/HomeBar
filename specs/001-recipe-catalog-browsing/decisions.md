# Decisions: Recipe Catalog Browsing — User Story 3, two panes (001)

Every decision made while specifying and planning 001's User Story 3 (issue #7) on 2026-12-20, in
one place for review. US1 and US2 shipped in PR #2 and their decisions live in `research.md`
R1–R5. **Owner** means Collin decided it. **Agent** means an implementation-level call under the
agreed split; each has its reason, and any of them can be overturned. Agent calls marked ★ change
what users see or what the spec promises, so they are the ones worth checking first. Where to find
the full reasoning is in the last column.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Build the two-pane list-detail layout (option 1: `ArrangementView` / `ListDetailPaneScaffold`) rather than drop US3 from 001. (2026-12-18) | spec Clarifications, issue #7 |
| O2 | Partially Open is low priority, "as long as it isn't completely broken": nothing under the hinge, nothing clipped, selection kept; people are generally fully closed or fully open. (2026-12-18) | spec Clarifications, US3 scenario 8, 002 `contracts/layout.md` |
| O3 | Scroll position is left to each platform's navigation; no stored scroll state. (2026-12-18) | spec FR-009, SC-006 |
| O4 | Don't tie the UI and data layers together to fix data issues; duplicate catalog loading stays on issue #6. The iOS recipe-unavailable state stays on issue #8. (2026-12-18) | plan "Out of scope" |

## Agent decisions

### What the feature does

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | "Wide enough for two panes" is each native container's call: Android from the medium width class up (600dp+, `calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth`), iOS when the horizontal size class is regular. A landscape phone may show two panes on Android and one on iOS. | A shared threshold would be a hand-rolled rule over both containers, which Principle III prohibits. Medium rather than the default expanded (840dp+) because the spec names "an unfolded foldable" and common Android foldables report medium width unfolded. | spec Clarifications, FR-008, 002 `layout.md` *How many panes* |
| A2 ★ | Folding (two panes → one) with a recipe selected leaves **the recipe** on screen; back returns to the list. With nothing selected, the list. Unfolding shows both, same selection. | "Without losing the selection" reads most naturally as "still looking at it". It is also what both native containers do by default. | spec Clarifications, US3 scenarios 5–6, FR-011 |
| A3 ★ | The prompt reads **"Choose a drink"** / **"Pick a recipe from the list to see how to make it."**; announcement is the two joined. Calm, no `Error. ` prefix, not a live region. | Matches the tone rule in 002 `copy.md` (empty is calm, error is prefixed); the issue and the original task already used "Choose a drink". | 002 `contracts/copy.md`, FR-012 |
| A4 ★ | While loading, empty or unreadable, a wide display shows that state alone at full width — no recipe pane, no prompt. | The prompt invites a choice from a list; beside "No recipes yet" it invites a choice that doesn't exist. | spec Clarifications, US3 scenario 7, FR-008 |
| A5 ★ | Android: system back with two panes showing is not consumed by the catalog (it behaves as back from the list: home destination or exit). Back deselects only when one pane shows a recipe. | Nothing to go back to inside the catalog when both are visible; consuming back to clear the selection would make back do something invisible on iOS. | spec Clarifications, research R6 |
| A6 ★ | After US3 the recipe-unavailable state (FR-022) is reachable by browsing on **neither** platform. Android keeps the state, copy and tests as a defensive branch; whether iOS must build it or the contract retires it is left to issue #8. | Detail becomes a pane driven by a selection restricted to loaded recipes, so the "restored nav stack names a missing recipe" route that made it reachable on Android disappears. Recorded in `expectations.md` so the contract matches what will be built. **This changes the premise of issue #8.** | spec Clarifications, `contracts/expectations.md` |
| A7 ★ | No control to clear the selection while two panes show (no "close" button); the prompt is only the starting state. | The spec asks for none, and adding one is chrome the spec doesn't describe. Cheap to add later if wanted. | spec Clarifications |
| A8 | Selecting the recipe already showing is a no-op. | Prevents a double tap stacking two copies (the bug Android's `goTo` guard existed for). | spec Clarifications, data-model Selection |
| A9 | The debug start-recipe argument selects the recipe once loaded, like a tap: in the recipe pane on a wide window. | Keeps the screenshot tooling working with no new flag. | spec Clarifications, tasks T052 |
| A10 | The pane boundary is the reported fold: list `[0, minX)`, gutter, recipe `[maxX, width)`. With no fold, the container's default proportions. | Same geometry as 002's fold decision, never a centred assumption; no hardcoded pane widths. | 002 `layout.md` *Where the boundary goes*, FR-010 |
| A11 | **Question 1** — the pane-split rule **extends `specs/002-ingredient-pantry/contracts/layout.md`** instead of moving that contract to `specs/contracts/`. | Every in-flight branch (#15, #17, #18, #21) cites `contracts/layout.md` from code comments and tests (`IngredientsUi.kt`, `FoldSplitTest.kt`, `IngredientGridColumnsTest.kt`, `IngredientGridPlan.swift`, `IngredientsFeatureTests.swift`), from `scripts/verify-expectations.py`, `docs/screenshots/README.md` and `fold-cases.json`. A relocation must update every reference in one `Gate-7: relocation` commit and change nothing else, and #17 and #18 are rewriting several of those files — it would conflict in four open PRs. Recommend relocating `layout.md` and `copy.md` together (plus `verify-copy.py`'s path) as their own PR once those merge. | 002 `layout.md`, commit eebaca5 |
| A12 | **Question 3** — keep `androidx.window` **1.5.0** and correct research R3 (it said 1.5.1). | The repo has shipped 1.5.0 since 002 and reads `FoldingFeature` through it; nothing US3 needs is newer. A bump buys nothing and touches the line PR #17 edits next to. | research R3 |
| A13 | The prompt's copy lives in 002 `copy.md` (the file `verify-copy` reads) behind a `not-yet-met` marker; the implementation removes the marker in its first commit, before any code. | Copy anywhere else is ungated; the marker keeps this spec-only branch green; removing it first keeps gate 7's order. | research R9, tasks T061 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A14 | Android: `CatalogPresenter` owns the selection; `CatalogUi` computes the scaffold value from it. `rememberListDetailPaneScaffoldNavigator` is not used. Select stops calling `navigator.goTo(RecipeDetailScreen)`, and the `navigator` parameter goes. | The scaffold navigator keeps its own back stack — state the state layer doesn't own (Principle II), and a second source of truth that can disagree after a fold. | research R6, tasks T064, T048 |
| A15 | Android: the recipe pane hosts the existing `RecipeDetailScreen` via `CircuitContent`, pop mapped to `Deselect`. `RecipeDetailPresenter` and its tests stay. | Smallest change; keeps the `Unavailable` branch issue #8 is deciding about. Costs one asset read per selection, which is today's behaviour and issue #6's problem. | research R6, tasks T048 |
| A16 | Android: selection becomes `rememberSaveable`. | The nav stack used to carry an open recipe across a destination switch (002 FR-025) and process death; with no stack record, saved state takes that job. Size/layout/density changes already don't recreate the Activity. | research R6, data-model, tasks T064, T052 |
| A17 | Android: hinge geometry read from `currentWindowAdaptiveInfo().windowPosture.hingeList` (`HingeInfo`, built from `FoldingFeature`), in a new `CatalogPaneSplit.kt`. | Same geometry; avoids a second `WindowInfoTracker` collector and avoids editing `IngredientsUi.kt`, which #17 and #18 edit. | 002 `layout.md`, tasks T062 |
| A18 | Android: the recipe's back arrow shows only when it is the single visible pane, via a `CompositionLocal` defaulting to true. | A back arrow beside a visible list goes nowhere; the default keeps existing callers and tests unchanged. | tasks T065 |
| A19 | iOS: new `CatalogArrangementView` hosts `ArrangementView`, bound to `store.selectedRecipe`; `CatalogListView` loses its `NavigationStack` / `navigationDestination`; `RootView`'s recipes tab hosts the arrangement. | Selection stays in the reducer; the arrangement is a function of it. | research R7, tasks T043, T070, T071 |
| A20 | iOS: hinge geometry from `reservedRegions(.division)` and `(.occlusion)`; `onHingeChange` / `DeviceHingeContext` added only if `ArrangementView` needs posture to place its boundary. | Nothing in US3 depends on posture beyond geometry, and Partially Open promises no arrangement. Same reading 002's audit settled (finding A): the binding clause is "native API rather than a hand-rolled abstraction". | research R7, tasks T044, T045 |
| A21 | A pure split function per platform (`CatalogPaneSplit.swift` / `.kt`), asserted against the existing `fold-cases.json`. New files, not refactors of `IngredientGridPlan` / `foldGridPlan`. | No second fixture to drift; no `verify-expectations` change needed to land the spec; no edits to files open PRs touch. | research R8, tasks T062, T063, T068, T069 |
| A22 | `RootUi.kt` and `RootFeature.swift` unchanged. | The recipes destination keeps its root screen; only its rendering changes. Also avoids PR #17's edits to `RootUi.kt`. | plan "User Story 3" |
| A23 | Work on branch `001-us3-two-pane`, finishing 001 rather than opening a new feature number. | 001 already states the behaviour (US3, FR-008–FR-012); a new number would copy it. | plan |
| A24 | Suggested order: this before #14 / PR #18 (recipe card). Either order works. | #18 changes the card, this changes the container around it; the card can then be designed for the narrower list pane. | — |
| A25 | **Question 4** — T058 (constitution Principle VI) is not done and not committed; proposed below, recommended drop. | Constitution edits need Collin's explicit word and their own PR (Governance). | tasks T058 |
| A26 | Screenshots retaken under the existing names; Duo postures via `make ios-screenshots-duo` (PR #16) when merged; rendered by spec 005 if PR #21 lands first. | Gate 6; no second naming scheme. | quickstart §7, tasks T055 |

## Proposed constitution changes

**T058 — Principle VI naming the reference slice.** Recommendation: **make no change and drop
T058.** The task assumed Principle VI names the walking skeleton and needs the catalog slice put in
its place. It doesn't: Principle VI names no slice, and its "marked as such in the repository" is
satisfied by `docs/reference-slice.md`, created in 002. Naming the slice in the constitution would
add a second marker that can go stale, and any change would be a standalone amendment PR, not part
of this feature (Governance).

If you want it named anyway, a PATCH-level wording (v3.0.1) would be, after the first sentence of
Principle VI: *"The reference slice is the recipe catalog (`ios/HomeBar/Sources/Catalog/`,
`android/app/src/main/kotlin/com/homebar/catalog/`); `docs/reference-slice.md` is its mark and
lists the patterns it demonstrates."* — committed alone, with a Sync Impact Report entry.

US3 does change the reference slice (it gains the list-detail pattern), so `docs/reference-slice.md`
gets a section in the implementation (task T060). That needs no constitution change.

## Analyze findings not fixed

- `plan.md`'s Project Structure still names `recipes.json` and `recipes.schema.json` for US1/US2;
  002 renamed the catalog to `catalog.json`. Historical and outside US3. (`quickstart.md` was fixed.)
- `plan.md`'s first Constitution Check table is the v2.0.0-era one; US3 has its own v3.0.0 table.
- Spec 005 (PR #21) plans to replace `-startRecipe` / `-startDestination` with `-scenario` and make
  `debugStartRecipeId` a constructor parameter. Task T064 removes `CatalogPresenter`'s `navigator`
  parameter, so whichever merges second reconciles that constructor.
- `scripts/verify-copy.py` swallows a `not-yet-met` marker placed directly after another marked
  section; the new copy section was placed to avoid it. Worth a fix in the script some time.
- `README.md`'s Status still describes the walking skeleton (task T056 fixes it).

## Not verified yet

- Nothing was built or run: this pass had no Xcode, Swift toolchain or Android SDK. Every code task
  is planned, not tried.
- `ArrangementView`'s initializer, whether it has a column-width control, and whether it supplies
  navigation bars per column (T043, on the Mac). iOS 27.1 is newer than this pass's references.
- The material3-adaptive 1.3.0 call names in T048/T049 (`calculateThreePaneScaffoldValue`,
  `ThreePaneScaffoldDestinationItem`, `calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth`),
  and whether Compose BOM 2026.12.00 manages the `adaptive` / `adaptive-layout` artifacts (T053, on
  the PC). The Maven repository was unreachable from this session.
- Whether `ListDetailPaneScaffold` puts its partition on the hinge by itself (T050, PC screenshot).
- That `HingeInfo` carries `FoldingFeature`'s bounds, occlusion and orientation unchanged in 1.3.0.
- That Compose's `StateRestorationTester` drives a Circuit presenter under this module's
  Robolectric setup (T052).
- What the iPhone Duo reports through `reservedRegions` when Partially Open.
