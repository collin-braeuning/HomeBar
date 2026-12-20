# Research: Recipe Catalog Browsing

**Phase 0 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

All `NEEDS CLARIFICATION` items from Technical Context are resolved below.

---

## R1 — Android dependency-injection mechanism

Resolves `TODO(ANDROID_DI_MECHANISM)` (constitution) and the spec's Dependencies entry.

**Decision**: No DI library. The catalog repository is passed through the presenter's
constructor and assembled by hand in `MainActivity`, exactly as `GreetingProvider` is today.
`TODO(ANDROID_DI_MECHANISM)` stays open with an explicit trigger rather than being closed.

**Reopen when either is true**: the hand-assembled graph exceeds roughly five nodes, or a
dependency needs a lifetime narrower than the application and wider than a single presenter.

**Rationale**: The constitution requires that every presenter dependency be injectable and
test-overridable. Constructor injection satisfies that completely — `WelcomePresenter(greetings)`
already is dependency injection. A DI library solves a different problem: threading
dependencies through a deep graph, and scoping lifetimes. After this slice the graph is about
three nodes with one Activity, so there is nothing to relieve.

There is also an asymmetry that makes "add one for parity" the wrong instinct. TCA ships
`@Dependency` as part of the architecture, so iOS gets injection for free. Circuit
deliberately ships no DI solution. Adding a library on Android to mirror iOS would be
manufacturing symmetry that does not exist, which Principle III warns against.

**Alternatives considered**:

| Option | Why rejected |
|---|---|
| Koin 4.2.2 | Lightest real option and pairs cleanly with Circuit's builder, but still solves a problem this graph does not have. Reconsider first when the trigger fires. |
| Hilt 2.61 | Highest reviewer recognition, but its value is scoping to Activity and ViewModel lifecycles and Circuit presenters are neither. Ceremony a knowledgeable reviewer would see is not earning its keep. |
| Metro 1.6.1 / kotlin-inject | Compile-time, and Circuit ships a `kotlin-inject` sample, so strongest ecosystem fit. Least familiar to a general Android reviewer, and still unjustified at three nodes. |

---

## R2 — Catalog decode observability

Resolves `TODO(CATALOG_DECODE_OBSERVABILITY)` and FR-020.

**Decision**: Loading returns the valid recipes **and** a list of structured skip records in
one result. The state layer receives both. Reporting is performed by an injected diagnostics
dependency, substituted in tests — `DiagnosticsClient` on iOS (a TCA `@Dependency`),
`Diagnostics` on Android (a constructor parameter).

A skip record carries: position in the catalog, the recipe identifier when it was readable,
the field that failed, and the reason. Position is always present, so an entry too corrupt
to identify is still accounted for.

**Where it goes in production**: `Logger` (OSLog) on iOS, `android.util.Log` on Android.
Named per platform rather than hidden behind a shared abstraction, per Principle III.

**Whether the person is told**: No. A malformed bundled catalog is our defect, not theirs,
and FR-019 requires the app to carry on. Revisit at v2, when user-authored recipes make this
a condition a person can actually cause.

**Rationale**: Returning skips as data rather than firing a side effect during decode is what
makes FR-020 testable — a test asserts on a returned value instead of trying to capture a log.
The injected diagnostics dependency then satisfies the constitution's rule that no component
reach for a global.

**Why this is safe despite partial loading**: silent data loss is prevented independently. The
per-platform decode test asserts the expected recipe count (FR-013), so a skipped entry fails
the build even if its diagnostic is never read. Resilient at runtime, strict in CI.

**Alternatives considered**: logging directly from the decoder (untestable without capturing
a global log); throwing on the first bad entry (rejected by FR-019); silently filtering
(violates FR-020 and is the failure mode the count assertion exists to catch).

---

## R3 — Adaptive layout APIs

**Decision**: each platform uses its own native API with no shared abstraction, per
Principle III.

**iOS** — `ArrangementView` for the list-detail arrangement; `onHingeChange(isEnabled:_:)`
yielding a `DeviceHingeContext` for posture; `GeometryProxy.reservedRegions(kind:options:layoutDirectionBehavior:)`
to keep content clear of hinge divisions and hardware occlusions. Minimum deployment target is
already iOS 27.1, so `#available` branching is prohibited and unnecessary.

**Android** — `ListDetailPaneScaffold` from `androidx.compose.material3.adaptive` 1.3.0 (the
stable version pinned by Compose BOM 2026.12.00); `WindowSizeClass` for width; `androidx.window`
1.5.0 `FoldingFeature` for posture and hinge bounds.

*Corrected 2026-12-20 (US3 planning).* This section first said `androidx.window` 1.5.1. The
repository has shipped 1.5.0 since feature 002, whose ingredient grid already reads
`FoldingFeature` through it, and nothing User Story 3 needs is missing from 1.5.0:
`FoldingFeature`'s bounds, occlusion type and orientation have been stable API since 1.0. The
research was corrected rather than the dependency bumped, because a bump would buy nothing and
would touch the version catalog line that in-flight PR #17 also edits next to. Whether Compose
BOM 2026.12.00 manages the `androidx.compose.material3.adaptive` artifacts, or they need their own
version entry, was not re-verified in this pass (no network to the Maven repository); task T053
checks it against the build.

**Rationale**: these are the APIs the constitution already names. Verified current and
available against the installed toolchains rather than recalled.

**Alternative considered**: `material3-adaptive` 1.4.0-alpha03 — rejected, no required feature
is missing from stable, and an alpha dependency in a portfolio artifact invites a question
with no good answer.

---

## R4 — Visual verification

**Decision**: committed screenshots under `docs/screenshots/`, at compact and expanded widths,
on both platforms, surfaced in the README. No automated snapshot testing.

**Rationale**: this is a change of obligation, not a choice within one. Constitution v1.1.0
merge gate 6 required snapshot coverage run on an iPhone Duo simulator and an Android foldable
emulator. Research showed both mainstream Android tools — Roborazzi 1.82.0 and Google's Compose
Preview Screenshot Testing (still `0.0.1-alpha16`) — render on the JVM via Robolectric; nothing
in the ecosystem snapshots on an emulator. The gate mandated a practice its own ecosystem does
not support.

Constitution v2.0.0 removed the automated requirement outright rather than repairing its
mechanism. Recorded reference images churn on every spacing change, and the portfolio value of
adaptive layout is carried by images a reviewer will actually open. Reinstating visual
regression testing is one MINOR amendment away if regressions begin slipping through.

**Alternatives considered**: Roborazzi on JVM with an amended gate (viable, deferred);
instrumented tests on a foldable emulator (matches the old gate literally, but slow, flaky,
and this machine could not boot an emulator without first freeing disk space).

---

## R5 — Catalog parity enforcement

**Decision**: `make verify-catalog` compares the two resource copies byte for byte and fails
on any difference. Wired into `make test` and into CI once CI exists. Each platform
additionally decodes its own copy in a unit test and asserts the expected recipe count.

**Rationale**: the chosen delivery model (per-platform copies, no build-time copy step) trades
prevention for detection, so the detection must be mechanical and must run on every change.
The byte-for-byte diff catches divergence; the count assertion catches silent entry loss from
FR-019's partial loading. Neither alone is sufficient.

**Alternative considered**: a canonical file at the repository root copied into each bundle at
build time — prevention rather than detection, but rejected during specification because it
adds a build step to both toolchains.

---

## R6 — Android: who owns the list-detail navigation

Added 2026-12-20 for User Story 3.

**Decision**: `CatalogPresenter` owns the selection and nothing else drives the panes.
`CatalogUi.kt` computes the scaffold's value from that selection and the directive —
`calculateThreePaneScaffoldValue(directive.maxHorizontalPartitions, ListDetailPaneScaffoldDefaults.adaptStrategies(), destination)`,
where `destination` is the detail role when a recipe is selected and the list role otherwise —
and passes it to `ListDetailPaneScaffold`. The scaffold's own navigator
(`rememberListDetailPaneScaffoldNavigator`) is **not** used. Selecting no longer calls
`navigator.goTo(RecipeDetailScreen(...))`; the detail is a pane, not a pushed screen.

**Rationale**: the scaffold navigator keeps its own back stack of destinations, which is state the
state layer does not own — Principle II forbids exactly that, and it would give the selection two
sources of truth that can disagree after a fold. Driving the scaffold's value from the presenter's
selection makes the layout a function of window and state, which is also what iOS's
`ArrangementView` bound to the store's selection does. Back is wired the same way: a `BackHandler`
enabled only while one pane is showing a recipe emits `Deselect`; with two panes it is disabled,
so back falls through to the root (spec Clarifications).

**Detail hosting**: the recipe pane renders the existing `RecipeDetailScreen` through Circuit's
`CircuitContent`, mapping its pop to `Deselect`. `RecipeDetailPresenter`, its `Unavailable` state,
its copy and its tests stay unchanged. The alternative — rendering the detail straight from the
catalog's loaded state — saves one asset read per selection but deletes a presenter, a state and
their tests, which issue #8 is still deciding about. The extra read is the duplicate-load problem
issue #6 owns, and it is no worse than today, where opening detail reads the asset again. The
detail's back arrow is shown only while one pane is showing it.

**Selection storage**: `rememberSaveable`, not `remember`. With detail on the nav stack, the
stack carried the open recipe across a destination switch (002 FR-025) and process death. The
pane has no stack record, so the presenter's saved state takes over that job. A saved id not in the
loaded set reads as `null` (data-model.md). The Activity already handles size, layout and density
configuration changes itself, so a fold does not recreate it; saved state covers the changes it
does not handle (font scale, locale) and the destination switch.

**Alternatives considered**: the scaffold navigator with `NavigableListDetailPaneScaffold`
(rejected above, two sources of truth); keeping `goTo` on narrow windows and a pane on wide ones
(two navigation models switching under a fold, exactly where FR-011 says selection must hold).

## R7 — iOS: hosting the arrangement

Added 2026-12-20 for User Story 3.

**Decision**: a new `CatalogArrangementView` hosts `ArrangementView`, with `CatalogListView`'s list
as the leading content and the recipe (or the "choose a drink" prompt) as the detail. The
`NavigationStack` and `navigationDestination(item:)` in `CatalogListView` are removed; the
arrangement's selection is a binding over `store.selectedRecipe`, whose setter sends `.select` or
`.deselect`. `RootView`'s recipes tab hosts `CatalogArrangementView`. While the catalog is loading,
empty or failed, the state view is shown alone, outside the arrangement (FR-008).

Hinge geometry comes from `GeometryProxy.reservedRegions(kind:)` for both `.division` and
`.occlusion`, exactly as 002's ingredient grid reads it, fed to the pure pane-split decision
(R8). `onHingeChange` / `DeviceHingeContext` is used only if `ArrangementView` cannot place its
column boundary on the hinge from geometry alone; nothing in US3 depends on posture beyond the
geometry, and Partially Open promises no arrangement. This is the reading feature 002's audit
settled (finding A, closed 2026-12-18): Principle III's binding clause is "its own native adaptive
API rather than a hand-rolled abstraction over both", not "every API in the list".

**Not verified**: `ArrangementView`'s initializer and whether it exposes a column-width or
boundary control. iOS 27.1 is newer than this pass's references; read the SDK interface on the Mac
before writing T043, as 002 did for `reservedRegions` (which lives in SwiftUICore, not SwiftUI).

## R8 — The pane split reuses the fold decision and its fixture

Added 2026-12-20 for User Story 3.

**Decision**: the boundary between the panes is the fold decision's `leftWidth` / `gutter` /
`rightWidth` (002 `contracts/layout.md`). Each platform gets a small pure function for it —
`CatalogPaneSplit.swift`, `CatalogPaneSplit.kt` — asserted against every case in the existing
`specs/contracts/fixtures/fold-cases.json`, ignoring the column fields. No new fixture.

**Rationale**: a second fixture would restate the same geometry and could drift from the first;
the three widths and the sum invariant are already contract and already asserted on both
platforms for the grid. A new fixture would also need a `verify-expectations` exclusion (a script
change) before it could land. The functions are new files rather than refactors of
`IngredientGridPlan.swift` and `foldGridPlan`, so this work does not touch files open PRs #17 and
#18 are editing.

## R9 — Where the prompt's copy lives

Added 2026-12-20 for User Story 3.

**Decision**: in 002's `contracts/copy.md`, under a `not-yet-met` marker until the implementing
commits exist.

**Rationale**: `scripts/verify-copy.py` reads that one file, so copy anywhere else is ungated, and
the gate exists because copy drifted between the platforms once already. The marker keeps the build
green on a spec-only branch; removing it is the implementing pull request's first commit, before
any platform code, so gate 7's order holds. A known limit of the script, found while placing this
section: two marked sections must not be adjacent — a marker directly after a marked section is
swallowed into it and the second section is then enforced. This section therefore sits before
"Inherited from 001", away from the existing marked section.
