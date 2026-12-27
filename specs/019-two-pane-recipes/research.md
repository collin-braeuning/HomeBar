# Research: The Recipe List Beside a Recipe (019)

Checked on 2026-12-26 against the iOS 27.3 SDK (Xcode 27.3), Apple's documentation, and the published
sources of `androidx.compose.material3.adaptive` 1.3.0. The iOS container was tried in a throwaway
app ([R7](#r7-the-ios-trial)); what still needs a device is under [To prove](#to-prove-on-a-device).

## R1. The iOS container

**Decision**: `NavigationSplitView` with two columns. The trial passed (R7).

**Rationale**

- `ArrangementView`, which PR #24 planned and the constitution names, takes a primary and a secondary
  view and nothing else. It has no selection, no collapse to a pushed screen and no navigation bars.
- Limited to a horizontal split, it shows only the primary view when the area is taller than wide. An
  iPad in portrait would lose the recipe. Allowed both axes, it would stack the list above the recipe.
- Apple says to keep navigation outside arrangement views, and describes `NavigationSplitView` as the
  view where "selections in leading columns control presentations in subsequent columns". On an iPhone
  Duo it expands on the inner display and collapses to one pane on the outer one.
- Apple's design guidance says standard split views "adapt to reserved regions automatically, adjusting
  width and margins to adapt to the fold".

**Alternatives**: `ArrangementView` around our own compact navigation (rebuilds what the split view does
and still fails in portrait); an `HStack` with our own widths (the hand-rolled layout Principle III
prohibits).

**Consequence**: Principle III and the iOS stack section need amending, in a pull request of their own
(#174, PR #175).

Sources: [ArrangementView](https://developer.apple.com/documentation/swiftui/arrangementview),
[NavigationSplitView](https://developer.apple.com/documentation/swiftui/navigationsplitview),
[Designing for iPhone Duo](https://developer.apple.com/design/human-interface-guidelines/designing-for-iphone-duo),
[Preparing your app for iPhone Duo](https://developer.apple.com/documentation/technologyoverviews/preparing-your-app-for-iphone-duo).

## R2. Who places the boundary at a hinge

**Decision**: the container, on both platforms. We measure the result instead of calculating it. This
replaces PR #24's `CatalogPaneSplit`.

**Rationale**: both containers already do it, and a second calculation could disagree with them. Apple's
documentation also says not to use `onHingeChange` for layout, so it isn't used.

**Still ours**: the full-screen messages, which no container places. A pure function on each platform
returns the side and width from the content width and the fold, tested against the existing
`fold-cases.json` (`leftWidth`, `rightWidth`, `gutter`). No fixture changes.

## R3. The Android container

**Decision**: `ListDetailPaneScaffold` from `adaptive-layout`, which Compose BOM 2026.12.00 already
manages at 1.3.0, with `calculatePaneScaffoldDirectiveWithTwoPanesOnMediumWidth`. The scaffold value is
computed from our selection; the library's navigator, which keeps its own back stack, is not used.

Three settings differ from the defaults, each found in the 1.3.0 source:

| Setting | Default | Ours | Why |
|---|---|---|---|
| `excludedBounds` | Every separating vertical hinge | The fold from `rememberFoldBounds()`, or none | SHL-023 counts only a separating, fully occluding, vertical fold |
| `horizontalPartitionSpacerSize` | 24 dp | 0 at such a fold | The second pane starts at the later of the hinge's end and its start plus the spacer, so a narrow hinge would leave a wider gap than it needs |
| `shouldAutoFocusCurrentDestination` | true | false | It moves focus when the current pane changes, which a fold can cause (FR-021) |

The library calls the medium-width variant "dense" and advises against it without a strong reason. Ours
is decision A2: common foldables report medium width when unfolded. Check 600 dp by eye.

## R4. How the state layer knows two panes show

**Decision**: the view reports it as an action or event, and it is stored as `showsTwoPanes`.

**Rationale**: FR-011 and FR-021 change the selection or move focus only with two panes, and Principle V
wants both tested at the state layer. iOS reports the horizontal size class, which is what collapses the
split view; Android reports whether the directive allows two partitions.

**Alternative**: decide in the view. Rejected: views may not change state themselves (Principle II).

## R5. The recipe on Android

**Decision**: `CatalogPresenter` owns the open recipe, as `CatalogFeature` does on iOS. `RecipeDetailScreen`
leaves the Circuit graph, and its presenter's work becomes part of the catalog state.

**Rationale**: a selection limited to loaded recipes makes both `Loading` and `Unavailable` impossible, so
keeping the separate presenter would keep two unreachable states. It also leaves one owner for the
selection and quantity.

**Saved state**: `selectedId` becomes `rememberSaveable`; the quantity is `rememberRetained`, so it
survives a fold and a visit to Ingredients but not the process (FR-007).

**Cost**: `RecipeDetailPresenterTest` moves to the catalog presenter's suite.

## R6. The screen reader's focus

**Decision**: selecting a different recipe with two panes sets a one-time request in state. The recipe's
name takes focus and reports back, which clears it. iOS uses `AccessibilityFocusState`; Android requests
focus on the name.

**Rationale**: the state layer can be tested for exactly when a request is made. Whether VoiceOver and
TalkBack follow it is checked by hand.

## R7. The iOS trial

A throwaway app, not kept, with `NavigationSplitView` inside a `TabView`, run on 2026-12-26 in the iOS 27.3
simulators. It used balanced style, both columns visible, no sidebar button, and a compact column that
follows the selection. Horizontal positions in points, once each layout had settled:

| Device and pose | List | Recipe | Active hinge |
|---|---|---|---|
| iPhone Duo, flat | 0 to 320 | 320 to 867 | none |
| iPhone Duo, partly open, vertical hinge | 0 to 455.7 | 495.7 to 867 | 455.5 to 495.5 |
| iPhone Duo, closed, recipe selected | hidden | 0 to 382 | none |
| iPhone Duo, closed, nothing selected | 0 to 382 | hidden | none |
| iPhone Duo, turned, partly open | 0 to 250.3 | 250.3 to 669 | horizontal, across both |
| iPad mini, portrait | 0 to 308 | 308 to 756 | none |
| iPad mini, landscape | 0 to 320 | 320 to 1158 | none |

- The columns sit at the hinge's edges to within one pixel (0.2 points), so checks allow one pixel.
- Closing and reopening kept the selection, and the system never cleared it by itself.
- A horizontal hinge crosses both panes. SHL-023 doesn't count one as a boundary, so this is unchanged.
- With both panes showing, no settled pose put a vertical hinge across the recipe, which points to
  FR-017 removing REC-054 on iOS. T-4 still decides it.

Not tried: tapping the back button, VoiceOver, and anything with the real recipe screen.

## To prove on a device

| # | Question | Where | If it fails |
|---|---|---|---|
| T-2 | Does the Android scaffold keep both panes clear of a fold beside the navigation rail? | PC, foldable emulator | Set the width through the scaffold's pane expansion |
| T-3 | Does TalkBack follow the focus request? | PC | Try the semantics focus action |
| T-4 | Can an active hinge still cross a recipe (FR-017)? | Both, once built | Keep REC-054 and record the state |
