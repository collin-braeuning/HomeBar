# Research: Recipe Quantity and a Recipe Screen That Fits a Tablet (014)

Every question the plan had to answer before tasks could be written, grounded in the code on
`main` at c468c2b (008 merged), before the IBA catalog. Its recipe examples and counts are the old 24 drinks'; the
contracts and [decisions.md](./decisions.md), "Second analysis", carry the current ones. Each section ends with the decision and its number in
[decisions.md](./decisions.md).

## R1 — What "multiplying the shown amount" means in integers

008's formatter (`ios/HomeBar/Sources/Units/MeasureFormatter.swift`,
`android/app/src/main/kotlin/com/homebar/units/MeasureFormatter.kt`) already reduces every volume
to a whole number before drawing it: `q` quarter ounces (`max(1, (ml × 8 + 30) div 60)`) and `h`
half parts (`(ml × 4 + base) div (2 × base)`). Collin's rule (2026-12-24) is that the quantity
multiplies what is shown: ¾ oz × 4 = 3 oz, 1½ parts × 2 = 3 parts. So the quantity multiplies `q`
and `h`, then 008's unchanged `ounces()` and `parts()` draw the product. ml, dash and count amounts
are whole numbers already and are multiplied directly.

Consequences checked against the shipped catalog (24 recipes):

- No new rounding is introduced and no rounding-mode difference between Swift and Kotlin can
  appear: every step is `Int` multiplication (A24 of 008 still holds).
- The shown result can differ from converting the multiplied millilitres: the Daiquiri's 25 ml lime
  at ×4 shows `3 oz`, where 100 ml converted would be `3¼ oz`. That is exactly what "multiplies
  the amount shown" asks for, and it keeps the person's mental arithmetic (¾ × 4) right.
- Overflow: the largest amount allowed is 10000 ml; `10000 × 8 × 4` is far inside 32 bits.
- `n = 1` reproduces every existing fixture result, so SC-001 (nothing changes at 1) is a property
  of the arithmetic, not a separate rule.

**Decision**: the quantity is a fourth input to the pure formatter, multiplying the integer that is
already drawn; `contracts/units-quantity.md`. Recipe cards pass 1 (O5). Implementation shape: a
`quantity` parameter defaulting to 1 on `text` and `spoken` (A12).

## R2 — Count nouns ("2 Sugar cube")

The catalog writes count lines for their written amount: `1 Sugar cube` (Old Fashioned, Sazerac),
`1 Egg white` (Whiskey Sour), `8 Mint leaves` (Mojito). Multiplying the number alone gives
`2 Sugar cube` and `2 Egg white`. The issue names sugar cubes as something quantity multiplies, so
those lines will be the first thing anyone checks.

| Option | For | Against |
|---|---|---|
| Leave the words alone | Nothing to build | Visible bad English on three shipped lines at every quantity above 1 |
| A small plural rule on the last word, only for a count written as 1 | Fixes every shipped case; pure, fixture-tested on both platforms; no catalog change | English morphology in code; an irregular noun (`leaf`) would come out wrong |
| A plural written in the catalog (`"plural": "cubes"`) | Always right | A catalog format change, colliding with #84 (format 4) and #50 (rebuilt catalog) for three lines |
| Show counts as a multiplier (`2 × 1 Sugar cube`) | No grammar | Reads worse, and differs from how every other line multiplies |

The rule only fires when the catalog wrote 1 and the person asked for more, so it never touches a
line the catalog wrote as plural. Every count noun in the shipped catalog is regular, and #50's
count lines are either ranges (already plural) or nouns of the same kind (cubes, whites, slices).

**Decision** ★: the small rule (`contracts/units-quantity.md`, "Line text: count nouns"), with
fixture cases for each branch. If an irregular noun ever ships, the catalog-plural option is the
fix, and the rule's fixture cases say where (A3).

## R3 — How to amend 008, and the version collision with #50

008 is merged and describes the behaviour as built (merge gate 4). Its spec lists "scaling a recipe
up or down" as out of scope, and its `contracts/units.md` is the normative arithmetic, checked by
`scripts/verify-unit-coverage.py`, which reads `unitContractVersion` from
`specs/008-recipe-options/contracts/units.md` and requires every case id in
`specs/contracts/fixtures/units/unit-cases.json` to appear in both formatter suites
(`ios/HomeBarTests/MeasureFormatterTests.swift`,
`android/app/src/test/kotlin/com/homebar/units/MeasureFormatterTest.kt`).

Options:

1. **Edit 008 in place now** (spec, Out of Scope, `units.md`, version bump) in this spec PR. Main's
   008 would then describe a quantity no code has, the exact state 008's A33 avoided when it left
   004's contract alone until its first task; and the overnight brief forbids editing another
   feature's spec from this PR.
2. **A new 014 folder that owns the feature, with the contract change as a proposal**, folded into
   008's `units.md` and Out of Scope by the first implementation task (in the same PR as the code).
   One normative units contract stays, the script needs no new path, and 014 keeps its own stories,
   decisions and screenshots.
3. A permanent second units contract in 014 that 008's points to. Two documents state arithmetic
   both platforms must agree on; #50 already adds a third (`measures-iba.md`). That is how drift
   starts.

**Decision**: option 2 (A10). The precedent is 008's own handling of 004 (A33): notes and proposal
in the spec commits, the rewrite of the amended contract as the first task.

**Version.** #50 (spec 010, PR #55) proposes `unitContractVersion` 1 → 2 for its measures. Neither
has merged. Whichever merges second takes the next number (2 or 3), adds its fixture cases beside
the other's, and rebases nothing: the case lists are disjoint and existing cases keep their
results in both amendments. The `hasAmount` key this feature adds to every case is the only
mechanical conflict (A11, A23).

## R4 — The two-column decision

What is on `main`:

- Recipe detail is one `VStack` in a `ScrollView` on iOS (`RecipeDetailView.swift`) and one
  `Column` with `verticalScroll` on Android (`RecipeDetailUi.kt`), each with 16 of padding.
  Nothing reads width or a hinge.
- The ingredient list already makes a pure, fixture-tested layout decision from reported geometry:
  `IngredientGridPlan.make(width:folds:)` on iOS reads `proxy.reservedRegions(kind: .division)` and
  `.occlusion`; `foldGridPlan(...)` on Android reads `FoldingFeature` through a private
  `rememberFoldBounds()` in `IngredientsUi.kt`. Both assert `specs/contracts/fixtures/fold-cases.json`
  (`IngredientGridPlanTests.swift`, `FoldSplitTest.kt`).
- Android has `material3-adaptive-navigation-suite` (which brings Material 3 adaptive's
  `currentWindowAdaptiveInfo()`) and `androidx.window` 1.5.0. iOS reads size classes in the
  scenario renderer only.

**Window size class or the recipe area's width?** The constitution requires layouts to adapt to
"the window they are given" and never to device identity; the brief for this item asks for window
size classes. Both platforms' size classes put the compact/medium boundary at 600 (Material:
600 dp; iOS horizontal size class follows the window at roughly the same width on iPad split
views). Reading the *window's* class, though, breaks the moment #7 lands: the detail becomes a pane
beside the list, much narrower than the window, while the window's class stays expanded. So the
decision uses the size class **breakpoint**, 600, applied to the width the recipe area is actually
given (`GeometryReader` on iOS, `BoxWithConstraints` on Android). Today that width is the window's,
so the result is identical; after #7 it is still right. On Android, use
`androidx.window.core.layout.WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND` if the pinned
`androidx.window` 1.5.0 exposes it, so the number is the platform's own; otherwise a named
constant `600` with a comment. iOS has no such constant; a named constant with the same comment.

**Where the columns end.** Without a hinge, two equal columns with a 24 gap (the detail's section
spacing). With a qualifying hinge crossing the content, 002's rule exactly: split at the reported
`minX`/`maxX`, the gutter as wide as the hinge, the three widths summing to the content width, so
an asymmetric hinge is honoured. A side under 280 (002's minimum cell) makes the hinge not apply;
that never happens on shipping hardware and is recorded as 002 records its equivalent.

**Native APIs.** Constitution III names `ArrangementView` / `ListDetailPaneScaffold` for
list-detail arrangements; this is not one (it is two sections inside one screen), so those don't
apply, and #7 keeps them. What does apply is reading the hinge with each platform's own API
(`reservedRegions` and `FoldingFeature`), which this does, through a per-platform pure function, as
002 did. No shared abstraction.

**Steps absent.** 20 of the 24 shipped recipes have steps (16 of them three or more); 4 have
none (Old Fashioned, Negroni, Gin and Tonic, Dark and Stormy, all built in the glass). The issue says
"a recipe with no steps shows only its ingredients". Stretching those ingredients to the full width
would bring back the stretched look the issue is fixing, so they keep the leading column (A6 ★).

**Decision**: `contracts/detail-layout.md` and its fixture; A5, A6, A13, A14, A17.

## R5 — Where the quantity lives, and when it resets

**iOS.** Recipe detail has no reducer of its own: `CatalogListView` pushes `CatalogDetailView`, which
reads `CatalogFeature`'s store (`unit`, `favorites`, `selectedRecipeID`). Principle II forbids view
state the state layer doesn't own, so the quantity is `CatalogFeature.State.quantity: Int = 1`, with
actions `quantityDecreased` and `quantityIncreased` (clamped to 1...4; a press at a bound is a no-op,
so a stale tap can't escape the range). It resets to 1 wherever a recipe becomes the open one:
`.select(id)` when `id != selectedRecipeID`, `.deselect`, and `apply(_:)` (which clears the
selection). Fold, resize and rotation don't touch the reducer, so the value survives them; so do
`unitChosen` and `favoriteTapped`.

**Android.** `RecipeDetailPresenter` is created per `RecipeDetailScreen` (one per pushed recipe, in
`HomeBarGraph`). The quantity is `rememberRetained { mutableIntStateOf(screen.initialQuantity) }`
in `present()`: retained state survives configuration changes (rotation, fold, resize) and is
dropped when the screen is popped, so reopening starts at 1. `rememberSaveable` was rejected: it
would also survive process death, i.e. be "saved", which O4 rules out. Events `QuantityDecreased` /
`QuantityIncreased`, clamped in the presenter. `State.Loaded` gains `quantity`, plus derived
`showsQuantityControl = MeasureFormatter.hasAmount(...)`.

**With #7.** On iOS, picking a different recipe in the side-by-side list is `.select(otherID)`, so it
resets; tapping the already-selected one doesn't. On Android, `ListDetailPaneScaffold` shows a new
detail per selection, which is a new presenter, so it resets the same way. Neither needs a change
when #7 lands.

**Decision**: A7 ★ (when it resets), A18 (iOS ownership), A19 (Android retained state).

## R6 — The quantity control on each platform

The issue sketches `- 1 +`. Specs describe behaviour, not pixels (III), but the drawn number with
two buttons is also what each platform's idiom suggests for a small bounded count.

- **iOS.** SwiftUI's `Stepper` draws its value outside the `−|+` pair and its VoiceOver exposure has
  not been checked in this project; 008's A34 already found a SwiftUI control (segmented `Picker`)
  exposing the wrong spoken names under test. So: two `Button`s with SF Symbols `minus` and `plus`
  and the number between, each button `.accessibilityLabel` from `copy.md` and
  `.accessibilityValue` the spoken quantity, `.disabled` at its bound, the number
  `.accessibilityHidden(true)`, the group `.accessibilityElement(children: .contain)` labelled
  `Quantity`. Every element and string is then assertable with the existing accessibility-tree
  harness in `ios/HomeBarTests/MatchAccessibilityTests.swift`. Tap targets at least 44 pt, as the
  favorites tests already check for the hearts.
- **Android.** Material 3 has no stepper. Two `IconButton`s (`Icons.Filled.Remove`, `Icons.Filled.Add`
  from `material-icons-core`, already a dependency) and the number `Text` between, each button with
  `contentDescription` from `strings.xml` and `stateDescription` the spoken quantity, `enabled =
  false` at its bound; the number `clearAndSetSemantics {}`; the row `semantics { contentDescription =
  "Quantity"; isTraversalGroup = true }`. 48 dp targets (IconButton's default).

Both put the value on each button so that activating one makes the screen reader re-read the
focused button with its new value. That is the closest both platforms come to the same announced
behaviour without a hand-rolled adjustable element.

**Decision**: A2 ★ (copy), A20 (control construction).

## R7 — The unit control's width

- **iOS.** `UnitControl` (a `UIViewRepresentable` over `UISegmentedControl`, 008 A34/A37) sets
  `setContentHuggingPriority(.defaultLow, for: .horizontal)` and returns `proposal.width` from
  `sizeThatFits`, which is what stretches it. Returning `min(intrinsic.width, proposal.width)` and
  raising horizontal hugging makes it as wide as its segments. At accessibility sizes
  `apportionsSegmentWidthsByContent` stays on, and the cap keeps it inside the column; A37's note
  (`parts` cut at the largest size on the Duo's narrow layout) is unchanged.
- **Android.** `SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth() ...)` stretches it. Dropping
  `fillMaxWidth()` lets it size to its buttons; a `widthIn(max = maxWidth)` from the enclosing
  `BoxWithConstraints`/`FlowRow` keeps it inside the column.

The controls row then wraps the two controls (`ViewThatFits` / `FlowRow`, `detail-layout.md`).

## R8 — Screenshots

Merge gate 6 requires current screenshots of every touched screen at both sizes on both platforms.
Recipe detail changes at every size (controls row) and at expanded (columns). Today's committed
rendered images: `recipe-detail`, `-matched`, `-ml`, `-parts` × compact/expanded × iOS/Android (16
files under `docs/screenshots/`), plus three iPhone Duo captures (`ios_iphone-duo_recipe-detail-
closed/open/partially-open.png`) from `make ios-screenshots-duo`.

A quantity other than 1 can't be shown without a new scenario input, and adding a key to
`scenarios.json` is a `schemaVersion` bump under 005's rule (008 A32 precedent). One new scenario,
`recipe-detail-quantity`, Old Fashioned at 2 (`contracts/scenarios-quantity.md`), shows a volume, a
plural count, dashes and an unmeasured line, and its expanded image shows the no-steps leading
column. Recipe list images don't change (cards unchanged, FR-007).

Android has no iPhone Duo equivalent in the committed set; the Android expanded window (1333 dp) is
a flat emulator, so the hinge path on Android is evidenced by the fixture and, if Collin wants, a
manual capture on a foldable emulator (not required by gate 6).

**Decision**: A21 (scenario key and version), A22 (which images).

## R9 — Merge order with in-flight work

| Item | Touches | If it merges first | If this merges first |
|---|---|---|---|
| #85 / PR #88 source line | `RecipeDetailView.swift`, `RecipeDetailUi.kt`: one `Text` after the steps | This feature puts the source line below both columns (T031, T032) | #88 adds its line after the columns container, full width; its spec 009 FR text "last on the screen" still holds |
| #7 / PR #24 two-pane | Recipe list + detail containers, `ArrangementView` / `ListDetailPaneScaffold`; stale (Dec 20, pre-008) | Nothing changes: the column rule reads the pane's width | #7's screenshots show columns inside the pane at expanded; its plan should note the detail decides its own columns |
| #50 / PR #55 IBA measures | `units.md`, `unit-cases.json`, both formatters | This feature takes `unitContractVersion` 3 and applies the table in `units-quantity.md` "If #50 lands first" | #50 takes 3; its formatter work multiplies its new shapes as that table says |
| #14 / PRs #18, #27 components / beautify | Recipe card, ingredient row, state message; #27 plans detail-screen colours | No conflict expected: 003 leaves detail structure alone | Same |
| #62 / spec 015 list filters (tonight) | `scenarios.json` keys likely | Whichever adds keys second takes the next `schemaVersion` | Same |
| #8 iOS recipe-unavailable | iOS detail unavailable state | Controls never show there | Same |
