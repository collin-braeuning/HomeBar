# Research: Platform-Native UI Components

**Phase 0 output** | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

Twelve questions had to be settled before this feature could be planned. None needs a new
dependency (FR-015); most are about where the components live, how they are tested without a
view-inspection library, and how this feature lands beside three others that touch the same
screens (#7, 004, 005). Each is decision, rationale and rejected alternatives. Findings that
could not be checked from the cloud are marked **unverified**, with the machine that settles
them.

Line references are to `003-ui-components` at `02bfe35`, which carries 002's filtering branch
(`002-us2-us3-pantry-filtering`, PR #17) underneath it.

---

## R1 — Where the components live, and what they take

**Decision**: One shared folder per platform, outside any feature slice:

- iOS: `ios/HomeBar/Sources/DesignSystem/` — `HomeBarTokens.swift`, `PressFeedbackStyle.swift`,
  `RecipeCard.swift`, `IngredientRow.swift`, `StateMessage.swift`, `ComponentCatalog.swift`.
- Android: tokens in `android/app/src/main/kotlin/com/homebar/theme/HomeBarTokens.kt` (beside
  `HomeBarTheme.kt`); components in `android/app/src/main/kotlin/com/homebar/ui/components/` —
  `RecipeCard.kt`, `IngredientRow.kt`, `StateMessage.kt`, `ComponentCatalogPreviews.kt`.

Components take **display-ready values** (strings, a flag, a callback), never feature models:
the recipe card takes a name, descriptor, optional status, the already-formatted ingredient
lines and the already-composed accessibility label. The feature screens keep composing those
values exactly as today (`RecipeIngredientLine.displayText`, `Recipe.accessibilityLabel(in:)`,
`R.string.catalog_card_description`, `Ingredient.accessibilityLabel(owned:)`,
`R.string.ingredient_row_description*`).

**Rationale**: FR-001 needs one definition used by two features (catalog, ingredients), so the
definition cannot sit inside either slice. Keeping label composition in the features is what
makes FR-002 cheap to prove: the code that produces every string a test asserts does not move,
and existing tests call it directly (iOS `CatalogClientTests.swift` and
`IngredientsFeatureTests.swift`; Android `CatalogPresenterTest`, `CatalogRepositoryTest` and
`RecipeDetailPresenterTest`, all through `displayText`). A component that took a `Recipe` would drag the catalog model into a shared
layer and make 004's status line a model change.

**Alternatives rejected**:
- *Components inside each feature folder.* Two features would need the state message; one would
  import the other's UI.
- *A separate Swift package or Gradle module.* A module boundary for six files is complexity
  Principle VII asks to justify; nothing here needs it.

**Reference slice (Principle VI)**: the slices copy feature structure; a shared component layer
is a new pattern, not a deviation inside a slice. It is recorded in `docs/reference-slice.md`
under a new "Shared components" heading (task T040), so the exemplar keeps describing the
codebase. No constitution change is needed: Principle VI already says to update the reference
slice when a new pattern arrives.

---

## R2 — Tokens: shape and values per platform

**Decision**: A token is a name in one file per platform; components read only tokens.

- iOS `enum HomeBarTokens` with nested `Spacing`, `Radius`, `Stroke`, `TextRole`
  (`Font.TextStyle` + weight) and `ColorRole` (semantic system colours). Colours are
  `Color(uiColor:)` of UIKit's grouped semantic colours (`.systemGroupedBackground`,
  `.secondarySystemGroupedBackground`, `.label`, `.secondaryLabel`, `.separator`) and the accent
  colour, so dark mode and increased contrast come from the system.
- Android `object HomeBarTokens` with dp spacing and stroke values, `Shape` accessors over
  `MaterialTheme.shapes`, typography over `MaterialTheme.typography`, and colours as **functions
  of a `ColorScheme`** (`fun cardContainer(scheme: ColorScheme): Color`), plus `@Composable`
  shorthands that pass `MaterialTheme.colorScheme`. The function form is what lets a plain JVM
  test check contrast against any scheme (R5).

The concrete names and each platform's mapping are in [contracts/tokens.md](./contracts/tokens.md).

**Rationale**: FR-006 and SC-006 — one edit changes every instance. Colour roles rather than
literal colours keep Android's dynamic colour (already in `HomeBarTheme.kt`) and iOS's
appearance handling intact, which is what "no app-wide theming" (Collin's default 2) requires.

**Alternatives rejected**:
- *A `CompositionLocal` of tokens on Android.* Lets previews swap tokens, but nothing needs that
  yet and it is one more mechanism to explain. An `object` is enough for SC-006.
- *One token file shared by both platforms (JSON, codegen).* Principle III forbids shared chrome;
  only behaviour is contract.
- *Pinning the iOS card radius to a literal from a design reference.* iOS 27's inset-grouped
  radius is not documented as a constant. Start at 16pt continuous and match it by eye against a
  system `List(.insetGrouped)` row in the same build (task T009, Mac). **Unverified.**

---

## R3 — Asserting semantics on iOS without a view-inspection library

**Decision**: Each iOS component has a nested `Presentation` value (a plain `struct`, `Equatable`)
built by a static function from the component's inputs: accessibility label, hint, traits, and
every state-distinguishing attribute (SF Symbol name, font weight, stroke width, whether the tonal
fill is on, pressed opacity and scale). The view reads every such attribute from the value and
from nothing else. Swift Testing asserts the value (`ios/HomeBarTests/RecipeCardTests.swift`,
`IngredientRowTests.swift`, `StateMessageTests.swift`).

**Rationale**: Clarified 2026-12-20 (FR-014). The repo's iOS tests are Swift Testing with
`TestStore`; there is no ViewInspector, and FR-015 forbids adding one. XCUITest could read the
real accessibility tree, but Principle V says UI automation must not be a merge gate, and it
would need a simulator for an assertion that belongs in the unit suite. The cost, stated: the
test proves the value is right, not that the view applied it. The rule "the view takes these only
from the value" is enforced by review and by the previews.

**Alternatives rejected**: ViewInspector (dependency); XCUITest (gate-ineligible, slow);
`UIHostingController` + walking `accessibilityElements` (undocumented structure, breaks between
SDKs).

---

## R4 — Asserting semantics on Android

**Decision**: Robolectric Compose tests read the live semantics tree, as
`AccessibilityGateTest` already does, with the same `@Config(sdk = [35], qualifiers =
"w411dp-h891dp-xxhdpi")`. New files under `android/app/src/test/kotlin/com/homebar/ui/components/`.
State treatment that has no semantics (icon shape, fill) is asserted through a small pure
`…Appearance` value per component, mirroring R3, because a decorative icon is deliberately
cleared from the tree.

**Rationale**: Symmetric intent with iOS, asymmetric mechanism, which is how the constitution
asks parity to work. `AccessibilityGateTest` stays untouched (FR-002, SC-002).

**Unverified**: that Robolectric reports `SemanticsProperties.Selected` and touch bounds for a
`clearAndSetSemantics` node as on device (task T018, PC).

---

## R5 — Measuring contrast (FR-010, SC-005)

**Decision**: One test per platform computes the WCAG 2.x contrast ratio of every token pair the
components draw (foreground over the background it sits on), compositing translucent fills over
their surface first.

- iOS `ios/HomeBarTests/TokenContrastTests.swift`: resolve each `UIColor` with
  `resolvedColor(with:)` for four trait collections — light, dark, light + `.high` contrast,
  dark + `.high` contrast. Text pairs need 4.5:1; indicator glyphs and strokes 3:1.
- Android `android/app/src/test/kotlin/com/homebar/theme/TokenContrastTest.kt`: plain JVM, over
  `lightColorScheme()` and `darkColorScheme()` using `Color.luminance()` and `compositeOver`.

**Rationale**: Clarified 2026-12-20. The running Android scheme comes from the wallpaper
(`dynamicLightColorScheme`), so no test can enumerate it; Material's tonal pairing (on-colour
roles over their container) is designed to hold, and the baseline schemes are the documented
reference. iOS semantic colours resolve deterministically per trait.

**Finding while planning**: two colours iOS ships today fail FR-010 in light mode:
`.secondaryLabel` over white is 3.4:1 (needs 4.5:1) and the `.orange` error icon over white is
2.2:1 (needs 3:1). Both pass in dark mode and with increased contrast. The token contract
therefore uses the system's increased-contrast secondary label in every appearance (6.0:1) and
system red for the error icon (3.55:1). Both are product calls, with the alternative (amend
FR-010 instead) recorded in [contracts/tokens.md](./contracts/tokens.md). Android's baseline
`onSurfaceVariant` over `surface` passes comfortably; the measurements are planning arithmetic,
and the tests (T006, T008) are what settle them.

---

## R6 — Press feedback and reduce motion (FR-004, FR-011)

**Decision**:
- iOS: one `ButtonStyle`, `PressFeedbackStyle`, used by the card and the row. While
  `configuration.isPressed`, the surface takes `HomeBarTokens.Press.opacity` (0.7 to start) and,
  only when `accessibilityReduceMotion` is false, `HomeBarTokens.Press.scale` (0.98). The change
  is wrapped in `.animation(reduceMotion ? nil : .snappy, value: isPressed)`.
- Android: the Material components' own feedback — the clickable `Card`'s ripple and the
  pressed elevation of `CardDefaults.elevatedCardElevation()` for the card (a `Card` with elevated
  colours and elevation, because `ElevatedCard` takes no border for the selected state); `Modifier.clickable`'s ripple for the row (kept, see R7). No
  custom animation.

**Rationale**: Clarified 2026-12-20. Using the platform's feedback is FR-003; the iOS scale is the
only motion this feature adds, so it is the only one that needs a guard.

**Unverified**: whether Compose's ripple and elevation animations stop when Android's "Remove
animations" is on (they follow the animator duration scale on recent Compose releases, but this
build has not been checked). Task T045 on the PC checks it; if they still animate, the fix is a
`LocalIndication` without animation when the scale is 0, recorded as a spec-compatible change.

---

## R7 — Keeping Android's row semantics byte-identical

**Decision**: The new `IngredientRow` keeps today's modifier chain exactly, in this order:
`.fillMaxWidth()`, `.clickable(onClickLabel = action, role = Role.Button, onClick = onToggle)`,
`.semantics(mergeDescendants = true) { contentDescription = description }`, with the inner
content under `.clearAndSetSemantics {}`. It adds `.clip(shape)` **before** `clickable` so the
ripple follows the rounded shape, and switches the container from `Card` to `Surface` with the
token colour (a `Card` with `onClick` would not take `onClickLabel`).

**Rationale**: `AccessibilityGateTest` asserts one node with that content description, zero
children, exactly one click action labelled "Mark as owned"/"Mark as not owned", and no
long-click. Those are 002's FR-026/FR-030, and FR-002 says they must pass unchanged. Clipping does
not touch semantics.

---

## R8 — The owned row's treatment (FR-019)

**Decision**: Owned → filled indicator (`checkmark.circle.fill` on iOS, `Icons.Filled.CheckCircle`
on Android) in the accent/primary colour, plus a tonal fill (iOS: accent at
`HomeBarTokens.ColorRole.ownedFillOpacity` over the grouped surface; Android:
`secondaryContainer` with `onSecondaryContainer` text). Not owned → empty indicator (`circle`;
`Icons.Outlined.CheckCircle`, as today) on the resting surface. Name above category on both; the
indicator top-aligned to the name's first line (`HStack(alignment: .firstTextBaseline)` on iOS;
a `Row` with `Alignment.Top` and the icon offset to the first line's centre on Android).

**Rationale**: Product call 2026-12-20. The indicator's shape already satisfies FR-005 on both
platforms; the fill is what makes ownership readable "at a glance" across a grid. Android today
lays category beside the name (`IngredientsUi.kt`, the `Row` in `IngredientRow`), which pushes the
icon to the vertical centre of a wrapped name — the edge case the spec names.

---

## R9 — Selected card: wiring now, visible later (FR-005, US1 scenario 4)

**Decision**: Pass `isSelected` from the selection the state layer already holds: iOS
`store.selectedRecipeID == recipe.id` (`CatalogFeature.State.selectedRecipeID`); Android
`recipe.id == state.selectedRecipeId` (`CatalogScreen.State.Loaded.selectedRecipeId`). The selected
treatment is a `HomeBarTokens.Stroke.selected` outline in the accent/primary colour plus a tonal
fill change (Android `secondaryContainer`). The selected accessibility state is set **only when
selected**: iOS `.accessibilityAddTraits(.isSelected)` conditionally; Android `selected = true`
inside the card's `clearAndSetSemantics` block only when selected.

**Rationale**: Product call 2026-12-20. In single-pane navigation the list is never visible while a
recipe is selected (selection pushes detail; back deselects), so nothing changes today and #7 needs
no card work. Setting `selected = false` on Android would make TalkBack say "not selected" on every
card, a change to every announcement that FR-002 forbids; hence "only when selected".

---

## R10 — Icons for the state messages (FR-017)

**Decision**: iOS keeps today's SF Symbols. Android adds icons from `material-icons-core`, which the
app already depends on (BOM-pinned 1.7.8):

| Message | iOS (unchanged) | Android (new) |
|---|---|---|
| Recipe catalog empty | `wineglass` | `Icons.AutoMirrored.Outlined.List` |
| Recipe catalog unreadable | `exclamationmark.triangle` | `Icons.Outlined.Warning` |
| Ingredient catalog empty | `list.bullet` | `Icons.AutoMirrored.Outlined.List` |
| Ingredient catalog unreadable | `exclamationmark.triangle` | `Icons.Outlined.Warning` |
| No matches | `magnifyingglass` | `Icons.Outlined.Search` |
| Empty bar | `wineglass` | `Icons.Outlined.CheckCircle` |
| Recipe unavailable (Android only) | — | `Icons.Outlined.Warning` |

**Rationale**: Product call 2026-12-20. `material-icons-extended` has a glass icon but is a new
dependency (FR-015). The empty bar uses the not-owned indicator's own glyph, which points at the
action the body asks for. **Unverified**: that every name above exists in 1.7.8 core (tasks T003 and T036
compile them on the PC; if one is missing, pick the nearest core icon and record it).

---

## R11 — Screenshots under either approach (merge gate 6)

**Decision**: 003 refreshes the recipe list and ingredient list at both sizes on both platforms
(8 images) and the six iPhone Duo posture images of those two screens.

- **If 005 (PR #21) has merged first**: the eight come from 005's scenarios, rendered in CI on the
  branch's head commit and pulled with `make screenshots-pull` from any session with `gh`,
  including the cloud. 005's first scenario set already includes the ingredient list with a sample
  pantry, so the owned-row treatment is evidenced, and the lists' empty and failed scenarios show
  the state message at compact size. No new scenario is required; a selected-card scenario becomes
  possible only once #7 exists (a scenario's `openRecipe` at expanded width).
- **If 005 has not merged**: device captures, as 002 did: the Mac takes the four iOS images
  (iPhone 18 Pro, iPad Pro 13-inch (M5)) with `-startDestination`, the PC the four Android images
  (411dp emulator, and 1333dp via `adb shell wm size 2000x1200 && adb shell wm density 240`).
- **Either way** the six Duo images are device captures on the Mac (`make ios-screenshots-duo` if
  PR #16 has merged, else by hand in Device Hub), and `docs/screenshots/README.md`'s capture record
  names the commit.

**Rationale**: Clarified 2026-12-20. Gate 6 says a screenshot that no longer matches its screen is a
failing gate, which is why the Duo images are included even though they are not among the twelve.
Component-state sheets are not committed: 005's FR-004 forbids hand-built state, and FR-013's
previews are for review in the IDE, not gate evidence.

---

## R12 — Order against #17, #18, #7, 004 and 005

**Decision**:
1. #17 (filtering) merges to `main`; #18 is retargeted to `main`.
2. This planning PR merges into `003-ui-components`. Implementation then continues **on
   `003-ui-components`**, so PR #18 becomes the feature's one spec-plus-code PR (constitution
   v3.0.0), with every spec commit already ahead of the first code commit.
3. **#7 first is recommended** (as #7's plan suggests): the card is then designed and screenshotted
   in the narrower list pane, and the selected state is visible on the first try. 003 does not
   depend on it: if 003 goes first, #7 hosts the card unchanged and its "choose a drink"
   placeholder uses `StateMessage` (FR-016).
4. 004 (PR #15) and 003 touch the same row. Whichever is implemented second puts 004's status text
   on the card's status line (FR-018). Expect a textual conflict in `CatalogListView.swift` /
   `CatalogUi.kt` for whichever merges second; resolve by keeping 004's status argument and 003's
   component call.
5. 005 (PR #21) decides how screenshots are produced (R11). If 005 lands during implementation,
   switch to its render, because its pull refuses images not rendered on the head commit.

**Conflicts to expect**: `CatalogListView.swift`, `CatalogUi.kt` (with #7 and 004);
`IngredientsView.swift`, `IngredientsUi.kt` (with 005's Android presenter seam, A21 in 005's
decisions, which does not touch the row); `docs/screenshots/README.md` (with 005 and #16).
