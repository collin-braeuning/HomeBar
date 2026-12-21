---

description: "Task list for feature 003, platform-native UI components"
---

# Tasks: Platform-Native UI Components

**Input**: Design documents from `/specs/003-platform-ui-components/`

**Prerequisites**: [plan.md](./plan.md), [spec.md](./spec.md), [research.md](./research.md),
[data-model.md](./data-model.md), [contracts/components.md](./contracts/components.md),
[contracts/tokens.md](./contracts/tokens.md)

**Tests**: Required. FR-014 asks for semantics and non-colour-cue assertions on both platforms,
and FR-010/SC-005 for a contrast check. Every pre-existing test must pass **unchanged** (FR-002,
SC-002): never edit a file under `ios/HomeBarTests/` or `android/app/src/test/` that already
exists; only add new ones.

**Organization**: by user story (US1 recipe card P1, US2 ingredient row P2, US3 state message P3),
each finished on both platforms before the next.

## Format: `[ID] [P?] [Story] [machine] Description`

- **[P]**: can run in parallel (different files, no dependency on an unfinished task)
- **[Story]**: US1, US2, US3
- **Machine**: **[cloud]** code or doc edit, runnable anywhere · **[Mac]** needs Xcode / simulator ·
  **[PC]** needs the Android SDK / emulator. Code for both platforms can be written in the cloud;
  only building, testing, previews and screenshots need the machine.

**Commit discipline (gate 7)**: no commit here may touch `spec.md`, `plan.md`, `research.md`,
`data-model.md`, `quickstart.md` or `contracts/`. If implementation shows the spec is wrong, stop,
ask, and amend the spec in its own commit first, with a `Gate-7: spec-correction` trailer and a
`Reason:` line if it lands after code. Ticking boxes in this file is exempt.

---

## Phase 1: Setup

**Purpose**: a measured baseline and two facts the plan could not check from the cloud.

- [ ] T001 [cloud] [Mac] [PC] Record the baseline on `003-ui-components` after this plan PR has merged into it: run `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy` (cloud), `make ios-test` and `make ios-test-turkish` (Mac), `make android-test` (PC). Write the pass counts per suite into PR #18's description under "Baseline". SC-002 is checked against these.
- [ ] T002 [PC] Before changing anything, run the Android app, open Ingredients, turn on "Owned only" with nothing owned, and note whether the `Clear filters` button under "Your bar is empty" is visible and tappable (contracts/components.md, "Android layout note"). Repeat with a search for `zzz`. Record the result in PR #18's description: if it is not visible, this feature fixes it (US3 puts the action inside the scroll container).
- [ ] T003 [P] [cloud] Confirm the Android icon names in research R10 exist in `androidx.compose.material:material-icons-core:1.7.8` (`Icons.AutoMirrored.Outlined.List`, `Icons.Outlined.Warning`, `Icons.Outlined.Search`, `Icons.Outlined.CheckCircle`, `Icons.Filled.CheckCircle`) by reading the artifact's API listing. If one is missing, choose the nearest **core** icon, note it in `decisions.md`, and do not add `material-icons-extended` (FR-015).

---

## Phase 2: Foundational (blocks every story)

**Purpose**: the token files, the iOS press style and the contrast tests. Contrast tests come first
so the two known iOS failures (research R5, contracts/tokens.md last section) are visible before
any component is built.

- [ ] T004 [cloud] Create `ios/HomeBar/Sources/DesignSystem/HomeBarTokens.swift`: `enum HomeBarTokens` with nested `Spacing`, `Radius` (or `Shape`), `Stroke`, `Press`, `TextRole`, `ColorRole`, holding exactly the names and starting values in `contracts/tokens.md`. Colours are `Color(uiColor:)` of UIKit semantic colours and `Color.accentColor`. `ColorRole.secondaryText` is `Color(uiColor: UIColor { traits in UIColor.secondaryLabel.resolvedColor(with: traits.modifyingTraits { $0.accessibilityContrast = .high }) })`; `ColorRole.messageIconError` is `Color(uiColor: .systemRed)`. Also expose each colour as a `UIColor` (e.g. `ColorRole.uiColor(_:)` or parallel static `UIColor`s) so T006 can resolve them per trait collection. Add `ownedFillOpacity = 0.15`.
- [ ] T005 [cloud] Create `ios/HomeBar/Sources/DesignSystem/PressFeedbackStyle.swift`: a `ButtonStyle` with a nested `struct Presentation: Equatable { let opacity: Double; let scale: CGFloat; static func make(isPressed: Bool, reduceMotion: Bool) -> Presentation }` returning `Press.opacity`/1 and `Press.scale`/1 (scale only when `isPressed && !reduceMotion`). `makeBody` reads `@Environment(\.accessibilityReduceMotion)`, applies `.opacity` and `.scaleEffect` from the presentation, and `.animation(reduceMotion ? nil : .snappy, value: configuration.isPressed)`.
- [ ] T006 [P] [cloud] Create `ios/HomeBarTests/TokenContrastTests.swift` (Swift Testing, `@MainActor struct TokenContrastTests`): a WCAG 2.x contrast helper (relative luminance from sRGB components of `resolvedColor(with:)`, compositing a translucent foreground or fill over its background first), and one `@Test` per pair in `contracts/tokens.md` "Contrast pairs", each evaluated for four `UITraitCollection`s: light, dark, light + `accessibilityContrast = .high`, dark + `.high`. Thresholds 4.5 for text, 3.0 for indicators and strokes. Do not lower a threshold to make a test pass.
- [ ] T007 [P] [cloud] Create `android/app/src/main/kotlin/com/homebar/theme/HomeBarTokens.kt`: `object HomeBarTokens` with dp spacing (`inset`, `tight`, `group`, `line`, `listGap`, `message`, `messageInset`), `selectedStroke = 2.dp`, `messageIconSize = 48.dp`; shape accessors `@Composable fun cardShape() = MaterialTheme.shapes.large`, `rowShape() = MaterialTheme.shapes.medium`; text-role accessors over `MaterialTheme.typography` per contracts/tokens.md; and every colour role as a **pure function of a `ColorScheme`** (`fun cardContainer(s: ColorScheme) = s.surfaceContainerLow`, …) plus `@Composable` shorthands that pass `MaterialTheme.colorScheme`. Add `fun contrastPairs(s: ColorScheme): List<ContrastPair>` (data class with name, foreground, background, minimum) listing the table in contracts/tokens.md, so the test and the tokens cannot drift.
- [ ] T008 [P] [cloud] Create `android/app/src/test/kotlin/com/homebar/theme/TokenContrastTest.kt` (plain JUnit4, no Robolectric): for `lightColorScheme()` and `darkColorScheme()`, assert every `HomeBarTokens.contrastPairs(scheme)` entry meets its minimum, using `androidx.compose.ui.graphics.luminance()` and `compositeOver` for translucent foregrounds. Failure message names the pair and the scheme.
- [ ] T009 [Mac] Run `make ios-project` (XcodeGen picks up the new `DesignSystem/` files), then `make ios-test`. T006 must pass; if a pair other than the two already handled fails, stop and ask before changing a visible colour (contracts/tokens.md). Then compare `cardShape`'s radius with a system `List { }.listStyle(.insetGrouped)` row in a scratch preview (not committed) and set the token to match (research R2). Commit the regenerated `ios/HomeBar.xcodeproj/project.pbxproj` with the token change.
- [ ] T010 [PC] Run `make android-test`. T008 must pass.

**Checkpoint**: tokens exist on both platforms and their contrast is asserted.

---

## Phase 3: User Story 1 — Recipe cards that feel native (P1) 🎯 MVP

**Goal**: every recipe in the list is one `RecipeCard`, grouped/inset on iOS and tonal/elevated on
Android, with pressed and selected states; labels unchanged.

**Independent test**: render the catalog with the shipped catalog on each platform; every card
shows the same name, descriptor and lines as before, reads the same, and `grep` finds one card
definition per platform (quickstart §2).

- [ ] T011 [US1] [cloud] Create `ios/HomeBar/Sources/DesignSystem/RecipeCard.swift`: `struct RecipeCard: View` with inputs from contracts/components.md (`name`, `descriptor`, `status: String? = nil`, `lines: [String]`, `accessibilityLabel`, `isSelected = false`, `action`), and `struct Presentation: Equatable` with `static func make(accessibilityLabel:isSelected:hasStatus:)` returning label, `traits` (`[.isButton]`, plus `.isSelected` only when selected), `strokeWidth` (0 or `Stroke.selected`), `showsStatus`. Body: `Button(action:)` styled with `PressFeedbackStyle`, label = `VStack(alignment: .leading, spacing: Spacing.group)` of [name (`TextRole.cardTitle`) + descriptor (`cardDescriptor`, `secondaryText`) in a `VStack(spacing: Spacing.tight)`], optional status (`cardStatus`), `Divider()` tinted `ColorRole.divider`, then the lines (`cardLine`, `VStack(spacing: Spacing.line)`). `.frame(maxWidth: .infinity, alignment: .leading)`, `.padding(Spacing.inset)`, background `cardContainer` in `cardShape`, `.overlay(cardShape.strokeBorder(ColorRole.selectedStroke, lineWidth: presentation.strokeWidth))`, `.contentShape(cardShape)`. Accessibility: `.accessibilityElement(children: .ignore)`, `.accessibilityLabel(presentation.accessibilityLabel)`, `.accessibilityAddTraits(presentation.traits)`. No `lineLimit`, no fixed height, no `.left`/`.right`.
- [ ] T012 [US1] [cloud] Edit `ios/HomeBar/Sources/Catalog/CatalogListView.swift`: in the `.loaded` case replace `Button { … } label: { RecipeCardView(…) }.buttonStyle(.plain)` with `RecipeCard(name: recipe.name, descriptor: recipe.descriptor, lines: recipe.ingredients.map { $0.displayText(in: store.ingredients) }, accessibilityLabel: recipe.accessibilityLabel(in: store.ingredients), isSelected: store.selectedRecipeID == recipe.id) { store.send(.select(recipe.id)) }`; use `HomeBarTokens.Spacing.listGap` for the `LazyVStack` spacing; add `.background(HomeBarTokens.ColorRole.screenBackground)` to the `ScrollView`. Delete `struct RecipeCardView`. **Keep** the `RecipeIngredientLine.displayText(in:)` and `Recipe.accessibilityLabel(in:)` extensions in this file unchanged (tests call them).
- [ ] T013 [P] [US1] [cloud] Create `ios/HomeBarTests/RecipeCardTests.swift`: assert `RecipeCard.Presentation.make(…)` — label passed through unchanged; resting has no `.isSelected` and stroke 0; selected has `.isSelected` and stroke `Stroke.selected` (non-colour cue, FR-005); `showsStatus` false when status is nil. Assert `PressFeedbackStyle.Presentation.make` — pressed dims; scale is 1 when `reduceMotion` is true (FR-011). Also one test that the label `Recipe.accessibilityLabel(in:)` produces for a fixture recipe is what the card receives in `CatalogListView` (call the same expression).
- [ ] T014 [US1] [cloud] Create `android/app/src/main/kotlin/com/homebar/ui/components/RecipeCard.kt`: `@Composable fun RecipeCard(name: String, descriptor: String, lines: List<String>, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier, status: String? = null, isSelected: Boolean = false)` and `internal data class RecipeCardAppearance(val strokeWidth: Dp, val selectedSemantics: Boolean, val showsStatus: Boolean)` with `companion fun of(isSelected, hasStatus)`. Use `Card(onClick = onClick, shape = HomeBarTokens.cardShape(), colors = CardDefaults.elevatedCardColors(containerColor = if (isSelected) cardContainerSelected else cardContainer), elevation = CardDefaults.elevatedCardElevation(), border = if (isSelected) BorderStroke(HomeBarTokens.selectedStroke, selectedStroke) else null)` — the elevated look from `Card`'s parameters, because `ElevatedCard` has no `border` parameter. Semantics exactly as today: `modifier.fillMaxWidth().clearAndSetSemantics { this.contentDescription = contentDescription; role = Role.Button; onClick { onClick(); true }; if (appearance.selectedSemantics) selected = true }` — **never** set `selected = false` (research R9). Content: `Column(Modifier.padding(inset), verticalArrangement = spacedBy(group))` with title block (`spacedBy(tight)`), optional status, `HorizontalDivider(color = divider)`, lines (`spacedBy(line)`). No `maxLines`, no `height`.
- [ ] T015 [US1] [cloud] Edit `android/app/src/main/kotlin/com/homebar/catalog/CatalogUi.kt`: delete the private `RecipeCard`; in `CatalogList` call `com.homebar.ui.components.RecipeCard(name = recipe.name, descriptor = recipe.descriptor, lines = lines, contentDescription = stringResource(R.string.catalog_card_description, recipe.name, recipe.descriptor, lines.joinToString(", ")), onClick = { onSelect(recipe.id) }, isSelected = recipe.id == selectedRecipeId)` with `lines = recipe.ingredients.map { it.displayText(ingredientNames) }`; thread `state.selectedRecipeId` into `CatalogList`; use `HomeBarTokens.listGap` for the list spacing. **Keep** both `displayText` functions unchanged in this file.
- [ ] T016 [P] [US1] [cloud] Create `android/app/src/test/kotlin/com/homebar/ui/components/RecipeCardTest.kt` (Robolectric, `@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")`, `createComposeRule` from `junit4.v2` as `AccessibilityGateTest` does): one node with the given content description; `Role.Button`; one `OnClick`; no children; no `SemanticsProperties.Selected` when not selected; `Selected == true` when selected; `RecipeCardAppearance.of(true, false).strokeWidth == HomeBarTokens.selectedStroke` and `of(false, false).strokeWidth == 0.dp`; touch bounds ≥ 48dp in both dimensions.
- [ ] T017 [US1] [Mac] `make ios-project && make ios-test`. All pre-existing tests pass unchanged; T013 passes. Check the card preview at the largest text size (no truncation).
- [ ] T018 [US1] [PC] `make android-test`. All pre-existing tests (including `AccessibilityGateTest`) pass unchanged; T016 passes. If Robolectric does not report `Selected` or touch bounds as expected (research R4), note it in PR #18 and confirm on the emulator with TalkBack instead.

**Checkpoint**: US1 complete on both platforms.

---

## Phase 4: User Story 2 — An ingredient row that shows ownership at a glance (P2)

**Goal**: every ingredient is one `IngredientRow`; owned has a filled indicator and tonal fill;
name above category; semantics identical to 002's.

**Independent test**: render the ingredient list with owned and unowned rows; the two differ by
indicator shape and fill; `AccessibilityGateTest`'s four row tests pass unchanged.

- [ ] T019 [US2] [cloud] Create `ios/HomeBar/Sources/DesignSystem/IngredientRow.swift`: `struct IngredientRow: View` (inputs `name`, `category`, `isOwned`, `accessibilityLabel`, `actionLabel`, `onToggle`) with `struct Presentation: Equatable` (`make(isOwned:accessibilityLabel:actionLabel:)` → label, hint = actionLabel, `symbolName` = `checkmark.circle.fill` / `circle`, `showsOwnedFill`). Body: `Button(action: onToggle)` with `PressFeedbackStyle`; `HStack(alignment: .firstTextBaseline, spacing: Spacing.group)` of [`VStack(alignment: .leading, spacing: Spacing.tight)` name (`rowName`) over category (`rowCategory`, `secondaryText`)], `Spacer(minLength: Spacing.group)`, `Image(systemName:)` `.imageScale(.large)` tinted `indicatorOwned`/`indicatorNotOwned`, `.accessibilityHidden(true)`. Padding `inset`; background `rowContainer`, with `ColorRole.accent.opacity(ownedFillOpacity)` layered on top when owned, in `rowShape`; `.contentShape(rowShape)`; `.frame(minHeight: minTouch)`. Accessibility exactly as today: `.accessibilityElement(children: .ignore)`, `.accessibilityLabel(label)`, `.accessibilityHint(hint)`, `.accessibilityAddTraits(.isButton)`.
- [ ] T020 [US2] [cloud] Edit `ios/HomeBar/Sources/Ingredients/IngredientsView.swift`: `row(_:)` returns `IngredientRow(name: ingredient.name, category: ingredient.category.displayName, isOwned: owned, accessibilityLabel: ingredient.accessibilityLabel(owned: owned), actionLabel: owned ? Copy.RowAction.markNotOwned : Copy.RowAction.markOwned, onToggle: { store.send(.toggleOwned(ingredient.id)) })`. Add `.background(HomeBarTokens.ColorRole.screenBackground)` behind the grid's `ScrollView` (the row's grouped surface is white in light mode; contracts/tokens.md). Delete `struct IngredientRowView`. Do not touch the grid layout, fold or banner code.
- [ ] T021 [P] [US2] [cloud] Create `ios/HomeBarTests/IngredientRowTests.swift`: Presentation for owned vs not owned — symbol names differ (shape cue, FR-005); label and hint passed through unchanged; `showsOwnedFill` true only when owned. Plus: `Ingredient.accessibilityLabel(owned:)` output for a fixture equals what `IngredientsView` passes (same expression).
- [ ] T022 [US2] [cloud] Create `android/app/src/main/kotlin/com/homebar/ui/components/IngredientRow.kt`: move `IngredientRow` here from `ingredients/IngredientsUi.kt` as `@Composable internal fun IngredientRow(name: String, category: String, isOwned: Boolean, contentDescription: String, actionLabel: String, onToggle: () -> Unit, modifier: Modifier = Modifier)` plus `internal data class IngredientRowAppearance(val icon: ImageVector, val ownedFill: Boolean)` with `of(isOwned)`. Keep the modifier chain from research R7 **in this order**: `modifier.fillMaxWidth().clip(rowShape).clickable(onClickLabel = actionLabel, role = Role.Button, onClick = onToggle).semantics(mergeDescendants = true) { this.contentDescription = contentDescription }`, container `Surface(color = if owned rowContainerOwned else rowContainer, contentColor = …, shape = rowShape)` (not a clickable `Card`). Inner: `Row(Modifier.padding(inset).clearAndSetSemantics {}, horizontalArrangement = spacedBy(group), verticalAlignment = Alignment.Top)` with `Column(Modifier.weight(1f), spacedBy(tight))` name (`rowName`) over category (`rowCategory`), then the `Icon(appearance.icon, contentDescription = null, tint = …)`, top-aligned (offset or `Modifier.alignBy(FirstBaseline)` pairing so it sits on the name's first line). `Modifier.sizeIn(minHeight = 48.dp)` on the row surface.
- [ ] T023 [US2] [cloud] Edit `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsUi.kt`: delete the old `IngredientRow`; at both call sites in `IngredientGrid` call the component with `name = ingredient.name`, `category = ingredient.category.displayName()`, `contentDescription = stringResource(if (owned) R.string.ingredient_row_description_owned else R.string.ingredient_row_description, ingredient.name, category)`, `actionLabel = stringResource(if (owned) R.string.ingredient_action_mark_not_owned else R.string.ingredient_action_mark_owned)`; keep the fold-column `Modifier.padding(end = …)` at the second call site. A small private wrapper `IngredientCell(ingredient, isOwned, onToggle, modifier)` in this file avoids duplicating the string lookups. Remove now-unused imports (warnings are errors). Do not touch `foldGridPlan`, `foldCells`, `FoldColumns`, `INGREDIENT_GRID_*`.
- [ ] T024 [P] [US2] [cloud] Create `android/app/src/test/kotlin/com/homebar/ui/components/IngredientRowTest.kt` (Robolectric, same config): one node with the description, zero children, one click labelled with `actionLabel`, no long-click; `IngredientRowAppearance.of(true).icon != of(false).icon` (FR-005); touch bounds ≥ 48dp; in `LayoutDirection.Rtl` (wrap in `CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl)`), the row still exposes the same single node (mirroring does not split it).
- [ ] T025 [US2] [Mac] `make ios-project && make ios-test`; check the row preview at the largest text size: name wraps, category stays beneath, indicator on the first line.
- [ ] T026 [US2] [PC] `make android-test`; the four ingredient-row cases in `AccessibilityGateTest` pass unchanged.

**Checkpoint**: US1 and US2 complete on both platforms.

---

## Phase 5: User Story 3 — One look for the full-screen messages (P3)

**Goal**: all seven full-screen messages (six on iOS) are one `StateMessage`; Android gains icons;
copy and announcements unchanged.

**Independent test**: render each message in FR-016 on each platform; same copy and announcement;
error differs from empty by icon and the `Error. ` prefix.

- [ ] T027 [US3] [cloud] Create `ios/HomeBar/Sources/DesignSystem/StateMessage.swift`: `struct StateMessage: View` with `enum Variant { case empty, error, noMatches, emptyBar }`, inputs `variant`, `systemImage`, `heading`, `body`, `announcement`, `action: (label: String, perform: () -> Void)? = nil`, and `struct Presentation: Equatable` (`make(variant:hasAction:)` → `semantics: .combine | .contain`, `addsStaticText: Bool` (error only), `iconRole`). Paint `ColorRole.messageBackground` behind the message. Move the `CenteredMessage` scroll technique here (GeometryReader → ScrollView → `VStack(spacing: Spacing.message)` with `.frame(maxWidth: .infinity, minHeight: proxy.size.height)`, `.multilineTextAlignment(.center)`, `.padding(Spacing.messageInset)`). Icon `.font(.largeTitle)`, `.accessibilityHidden(true)`, tint `messageIcon`/`messageIconError`; heading `messageHeading`; body `messageBody` in `secondaryText`; the action as `Button(label, action:)` `.buttonStyle(.bordered)` `.controlSize(.large)` (≥44pt, FR-009) inside the VStack. Semantics: `.combine` variants get `.accessibilityElement(children: .combine)` + label; `.contain` variants get `.accessibilityElement(children: .contain)` + label; error adds `.isStaticText`. `assertionFailure` if an action is passed with `.empty`/`.error`.
- [ ] T028 [US3] [cloud] Edit `ios/HomeBar/Sources/Catalog/CatalogStateViews.swift`: delete the private `CenteredMessage`; `CatalogEmptyView.body` = `StateMessage(variant: .empty, systemImage: "wineglass", heading: "No recipes yet", body: "The catalog is empty. Recipes will appear here once some are added.", announcement: "No recipes yet. The catalog is empty.")`; `CatalogErrorView.body` = `.error`, `"exclamationmark.triangle"`, and its three strings exactly as today. Keep the string literals in this file (verify-copy reads `ios/HomeBar/Sources`). Keep the `#Preview`s.
- [ ] T029 [US3] [cloud] Edit `ios/HomeBar/Sources/Ingredients/IngredientsStateViews.swift`: delete the private `CenteredMessage`; `IngredientsEmptyView` → `.empty`, `"list.bullet"`, `Copy.EmptyCatalog.*`; `IngredientsErrorView` → `.error`, `"exclamationmark.triangle"`, `Copy.Unreadable.*`; `IngredientsNothingVisibleView` → `.emptyBar` (`"wineglass"`, `Copy.EmptyPantry.*`) or `.noMatches` (`"magnifyingglass"`, `Copy.NoMatches.*`) with `action: (Copy.Controls.clearFilters, clear)`.
- [ ] T030 [P] [US3] [cloud] Create `ios/HomeBarTests/StateMessageTests.swift`: Presentation per variant — empty/error combine, noMatches/emptyBar contain; static-text trait only for error; error's icon role differs from empty's (FR-005). Plus: the announcement strings `Copy.EmptyPantry.announcement`, `Copy.NoMatches.announcement`, `Copy.EmptyCatalog.announcement`, `Copy.Unreadable.announcement` are what the wrappers pass (construct each wrapper's `StateMessage` arguments through a small internal factory per wrapper so the test can read them, e.g. `IngredientsErrorView.message`).
- [ ] T031 [US3] [cloud] Create `android/app/src/main/kotlin/com/homebar/ui/components/StateMessage.kt`: `enum class StateMessageVariant { EMPTY, ERROR, NO_MATCHES, EMPTY_BAR }`; `@Composable internal fun StateMessage(variant, icon: ImageVector, title: String, body: String, announcement: String, modifier: Modifier = Modifier, action: StateMessageAction? = null)` with `data class StateMessageAction(val label: String, val onClick: () -> Unit)`; `internal data class StateMessageAppearance(val liveRegion: LiveRegionMode, val error: Boolean)` with `of(variant)` (ERROR → Assertive, else Polite). Layout: `Column(modifier.fillMaxSize().semantics(mergeDescendants = true) { contentDescription = announcement; liveRegion = appearance.liveRegion }.verticalScroll(rememberScrollState()).padding(messageInset), verticalArrangement = spacedBy(message, Alignment.CenterVertically), horizontalAlignment = CenterHorizontally)`: `Icon(icon, null, Modifier.size(messageIconSize), tint = if error messageIconError else messageIcon)`, title (`messageHeading`, `error` colour when error), body (`messageBody`, `onSurfaceVariant`), then `action?.let { FilledTonalButton(onClick = it.onClick) { Text(it.label) } }` **inside** the scrolling column. `require(action == null || variant in setOf(NO_MATCHES, EMPTY_BAR))`.
- [ ] T032 [US3] [cloud] Edit `android/app/src/main/kotlin/com/homebar/catalog/CatalogStateUi.kt`: delete the private `StateMessage`; `CatalogEmpty` → `StateMessage(EMPTY, Icons.AutoMirrored.Outlined.List, …catalog_empty_*)`; `CatalogError` → `ERROR`, `Icons.Outlined.Warning`, `catalog_error_*`; `RecipeUnavailable` → `ERROR`, `Icons.Outlined.Warning`, `recipe_unavailable_*`. Keep `CatalogLoading` exactly as is. Keep the previews.
- [ ] T033 [US3] [cloud] Edit `android/app/src/main/kotlin/com/homebar/ingredients/IngredientsStateUi.kt`: delete `IngredientsStateMessage`; `IngredientsEmpty` → `EMPTY`, `Icons.AutoMirrored.Outlined.List`; `IngredientsError` → `ERROR`, `Icons.Outlined.Warning`; `IngredientsNothingVisible(title, body, announcement, onClear)` keeps its signature and calls `StateMessage(variant = if (title == R.string.ingredients_bar_empty_title) EMPTY_BAR else NO_MATCHES, icon = if EMPTY_BAR Icons.Outlined.CheckCircle else Icons.Outlined.Search, …, action = StateMessageAction(stringResource(R.string.ingredient_clear_filters), onClear))` (or add a `variant` parameter and pass it from `IngredientsUi.kt`'s two call sites — preferred, clearer). Keep `IngredientsLoading` exactly as is.
- [ ] T034 [P] [US3] [cloud] Create `android/app/src/test/kotlin/com/homebar/ui/components/StateMessageTest.kt` (Robolectric, same config): for each variant, one node with the announcement as content description and the expected `LiveRegion`; something scrolls vertically; for NO_MATCHES/EMPTY_BAR the `Clear filters` button is present with a click action and is displayed (`assertIsDisplayed`), at the largest font scale too (`Density(fontScale = 2f)` via `LocalDensity`); `StateMessageAppearance.of(ERROR).error` and the icon passed differ from EMPTY's (FR-005).
- [ ] T035 [US3] [Mac] `make ios-project && make ios-test && make ios-test-turkish`; previews of every message at the largest text size scroll rather than clip.
- [ ] T036 [US3] [PC] `make android-test` (this compiles the R10 icons; see T003). `AccessibilityGateTest`'s empty, error, unavailable and scroll cases pass unchanged.

**Checkpoint**: all three stories complete on both platforms.

---

## Phase 6: Polish & Cross-Cutting

- [ ] T037 [P] [cloud] Create `ios/HomeBar/Sources/DesignSystem/ComponentCatalog.swift`: `#Preview`s only — each component in every state (card resting/selected/with status; row owned/not owned; each message variant), at default and `.dynamicTypeSize(.accessibility5)`, in light and `.preferredColorScheme(.dark)`, and one `.environment(\.layoutDirection, .rightToLeft)` set (FR-013, FR-012). Long-text fixtures (a long recipe name, a three-line ingredient name).
- [ ] T038 [P] [cloud] Create `android/app/src/main/kotlin/com/homebar/ui/components/ComponentCatalogPreviews.kt`: private `@Preview`s with the same coverage, using `fontScale = 2f`, `uiMode = Configuration.UI_MODE_NIGHT_YES`, and an RTL wrapper (`CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl)`), each inside `HomeBarTheme`.
- [ ] T039 [Mac] [PC] Review the previews: nothing truncated or clipped at the largest size (SC-004); selected card and owned row identifiable, including with the canvas in greyscale if available; RTL mirrors. Then SC-006: change `cardShape` once, see every card preview change, revert (no commit).
- [ ] T040 [P] [cloud] Edit `docs/reference-slice.md`: add a "### Added by feature 003 — Shared components" section naming `ios/HomeBar/Sources/DesignSystem/` and `android/app/src/main/kotlin/com/homebar/ui/components/` + `theme/HomeBarTokens.kt`, the rule that components take display-ready values and read only tokens, the `Presentation`/`…Appearance` test pattern, and the contrast tests.
- [ ] T041 [cloud] Run every check in quickstart §2 (one definition each, no leftover surfaces, no posture/window APIs in components, no dependency change); every one must match the expected output.
- [ ] T042 [cloud] `make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy` and `python3 scripts/verify-commit-order.py origin/main` (or the PR's base). All pass; `git diff --stat <baseline> -- ios/HomeBarTests android/app/src/test` shows only added files.
- [ ] T043 [Mac] Full `make ios-test` and `make ios-test-turkish`; compare counts with T001 (pre-existing tests identical, new ones added).
- [ ] T044 [PC] Full `make android-test`; compare counts with T001.
- [ ] T045 [PC] With Settings → Accessibility → Remove animations on, press a card and a row on the emulator; record whether the ripple/elevation animates (research R6). If it does, stop and ask before adding a no-animation indication.
- [ ] T046 Merge gate 6, eight images (research R11). **If 005 (PR #21) has merged** [cloud]: push, wait for CI to render the head commit, run `make screenshots-pull`, commit. **Otherwise** [Mac]: recapture `ios_iphone-18-pro_recipe-list-compact.png`, `ios_iphone-18-pro_ingredient-list-compact.png`, `ios_ipad-pro-13-m5_recipe-list-expanded.png`, `ios_ipad-pro-13-m5_ingredient-list-expanded.png` with `-startDestination`; [PC]: recapture the four `android_phone-emulator-{411,1333}dp_{recipe,ingredient}-list-{compact,expanded}.png`. Mark two or three ingredients owned before the ingredient-list captures so the owned treatment is visible (SC-003).
- [ ] T047 [Mac] Retake the six iPhone Duo images of the recipe list and ingredient list (`ios_iphone-duo_{recipe,ingredient}-list-{open,partially-open,closed}.png`) with `make ios-screenshots-duo` if PR #16 has merged, else by hand in Device Hub. Partially Open is checked only for "not broken".
- [ ] T048 [cloud] Update `docs/screenshots/README.md`: capture record (date, commit, devices or CI run), and a line that recipe detail was not retaken because 003 does not change it (Android's recipe-unavailable state is not among the committed images).
- [ ] T049 [Mac] [PC] Walk quickstart §5 on both platforms (VoiceOver/TalkBack, largest text, dark, increased contrast, Reduce Motion) and §6 greyscale on the committed images. Note anything that differs from the spec and stop if it does.
- [ ] T050 [cloud] Tick this file's boxes, update `specs/003-platform-ui-components/checklists/requirements.md` if needed, and update PR #18's description (Before/After, what changed, the product calls still open in `decisions.md`, what was verified on which machine). Merge with a merge commit, not a squash (gate 7).

---

## Dependencies & Execution Order

### Phase dependencies

- **Setup (Phase 1)**: needs #17 merged, #18 retargeted, this plan merged into `003-ui-components`.
- **Foundational (Phase 2)**: needs Setup. Blocks every story (all components read tokens).
- **US1 → US2 → US3**: each needs only Phase 2; the order is priority, not dependency. US2 and US3
  touch different files from US1 and from each other and could run in parallel.
- **Polish (Phase 6)**: needs all three stories. T046–T048 need the code final.

### Cross-feature dependencies (research R12)

- **#7 / 001 US3** (`001-us3-two-pane`): recommended first. If it lands first, the card goes into
  its list pane unchanged and the selected state becomes visible; T046's expanded recipe-list
  image then shows two panes. If 003 lands first, #7 must use `StateMessage` for its "choose a
  drink" placeholder (FR-016).
- **004** (PR #15): if 004's UI is built first, T012/T015 pass 004's status text as `status`. Expect
  a conflict in `CatalogListView.swift` / `CatalogUi.kt` for whichever merges second.
- **005** (PR #21): decides T046's path.
- **#16**: decides T047's path.

### Machine hand-offs

Cloud writes T004–T008, T011–T016, T019–T024, T027–T034, T037–T038, T040–T042, T048, T050. The Mac
runs T009, T017, T025, T035, T039, T043, T046 (device path), T047, T049. The PC runs T002, T010,
T018, T026, T036, T039, T044, T045, T046 (device path), T049. Each [Mac]/[PC] checkpoint is a
natural place to push and hand over.

## Parallel Example: User Story 1

```text
T011 iOS RecipeCard.swift        ┐ different platforms, no shared files
T014 Android RecipeCard.kt       ┘
T013 iOS RecipeCardTests.swift   ┐ after T011 / T014 respectively
T016 Android RecipeCardTest.kt   ┘
```

## Implementation Strategy

### MVP first

Phases 1–3 give a reviewable result on their own: the recipe list, the first screen anyone sees,
in each platform's idiom, with tokens and contrast asserted. Stop there if time runs out; US2 and
US3 do not depend on it, and nothing is half-done (Principle VII).

### Incremental delivery

Each story ends with a Mac and a PC checkpoint. Push at each, so the other machine starts from a
green branch.
