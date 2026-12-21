# Contract: The Three Components

What each component takes, what states it has, what a screen reader gets from it, and how each
state is told apart without colour. This is the behavioural contract both platforms implement.
Chrome is not part of it: how a state *looks* is each platform's own (FR-003), within
[tokens.md](./tokens.md).

Names are given per platform. Parameter names may follow each language's conventions; the
parameters themselves, their meaning and their defaults are the contract.

## Rules every component follows

1. Defined once (FR-001). The feature screens call it; they do not restyle it.
2. Takes display-ready values, never a feature model (research R1). Every string it shows or
   speaks is passed in by the caller and is today's string (FR-002).
3. Holds no state the state layer owns (Principle II). The only interaction state is the
   platform's own pressed state, held by the system's button machinery.
4. Reads every colour, shape, spacing, stroke and text role from the platform's token file
   (FR-006). No literal in a component.
5. No fixed height, no line limit, no truncation (FR-008). Wraps and grows.
6. Never reads window size, posture or fold geometry (FR-007). The container decides width.
7. Uses only leading/trailing (start/end) placement, so it mirrors in right-to-left (FR-012).
8. Interactive area at least 44pt (iOS) / 48dp (Android) in both dimensions (FR-009).
9. Derives its semantics and state treatment from one plain value (`Presentation` on iOS,
   `…Appearance` on Android) that tests assert (FR-014, research R3/R4).

---

## Recipe card

| | iOS | Android |
|---|---|---|
| Type | `struct RecipeCard: View` in `ios/HomeBar/Sources/DesignSystem/RecipeCard.swift` | `@Composable fun RecipeCard(…)` in `android/app/src/main/kotlin/com/homebar/ui/components/RecipeCard.kt` |
| Replaces | `RecipeCardView` in `Catalog/CatalogListView.swift` | private `RecipeCard` in `catalog/CatalogUi.kt` |

**Inputs**

| Input | Type | Meaning |
|---|---|---|
| name | String | Recipe name, shown as the title |
| descriptor | String | Secondary line |
| status | String? (default nil) | 004's tier status; nil in this feature, and then takes no space (FR-018) |
| lines | [String] | Ingredient lines, already formatted by `displayText`, in recipe order |
| accessibilityLabel | String | The 001 FR-015 label, composed by the caller as today |
| isSelected | Bool (default false) | True only for the recipe the state layer holds as selected |
| action | () -> Void | Opens the recipe (iOS: the caller wraps nothing; the card is the button) |

**Layout order** (top to bottom, leading-aligned): name; descriptor; status (if any); divider;
ingredient lines. Nothing added to the lines (FR-018).

**States**

| State | Non-colour cue (FR-005) | Accessibility |
|---|---|---|
| Resting | — | One element. Label = `accessibilityLabel`. Role button, one action. |
| Pressed | iOS: surface opacity drops; scale 0.98 unless reduce motion. Android: ripple, pressed elevation. | Unchanged |
| Selected | Outline stroke of `Stroke.selected` width on the card shape | Unchanged label, **plus** the platform's selected state: iOS `.isSelected` trait; Android `selected = true`. Set **only** when selected (research R9). |

**Semantics today, which must not change** (FR-002):
- iOS: `.accessibilityElement(children: .ignore)` + `.accessibilityLabel(label)`, inside a
  `Button` (button trait, one activate action).
- Android: `clearAndSetSemantics { contentDescription = label; role = Role.Button; onClick { … } }`
  on the card. `AccessibilityGateTest` covers the loaded catalog.

---

## Ingredient row

| | iOS | Android |
|---|---|---|
| Type | `struct IngredientRow: View` in `DesignSystem/IngredientRow.swift` | `@Composable internal fun IngredientRow(…)` in `ui/components/IngredientRow.kt` |
| Replaces | `IngredientRowView` in `Ingredients/IngredientsView.swift` | `IngredientRow` in `ingredients/IngredientsUi.kt` |

**Inputs**

| Input | Type | Meaning |
|---|---|---|
| name | String | Ingredient name |
| category | String | Sentence-case category name, as displayed today |
| isOwned | Bool | Ownership |
| accessibilityLabel | String | `"<name>, <category>"` or `"<name>, <category>, owned"`, composed by the caller as today |
| actionLabel | String | `Mark as owned` / `Mark as not owned` (copy.md), chosen by the caller |
| onToggle | () -> Void | The row's one action |

**Layout**: name above category; the indicator at the trailing edge, aligned to the name's first
line (FR-019). The grid around it is unchanged and is not the row's business (US2 scenario 3).

**States**

| State | Non-colour cue (FR-005) | Accessibility |
|---|---|---|
| Not owned | Empty indicator (iOS `circle`; Android `Icons.Outlined.CheckCircle`) | One element, label as above, one action labelled `actionLabel` |
| Owned | Filled indicator (iOS `checkmark.circle.fill`; Android `Icons.Filled.CheckCircle`) and tonal fill | Same structure; the label carries `, owned` (already today) |
| Pressed | As the card | Unchanged |

**Semantics today, which must not change** (FR-002, 002 FR-026/FR-030):
- iOS: `Button` + `.accessibilityElement(children: .ignore)` + label + `.accessibilityHint(actionLabel)` + `.isButton` trait.
- Android: `clickable(onClickLabel = actionLabel, role = Role.Button)` then
  `semantics(mergeDescendants = true) { contentDescription = label }`, children cleared. No
  long-click. Asserted by `AccessibilityGateTest` (four row tests).

---

## State message

| | iOS | Android |
|---|---|---|
| Type | `struct StateMessage: View` in `DesignSystem/StateMessage.swift` | `@Composable internal fun StateMessage(…)` in `ui/components/StateMessage.kt` |
| Replaces | both private `CenteredMessage`s and the body of every `…EmptyView`/`…ErrorView`/`IngredientsNothingVisibleView` | private `StateMessage` in `catalog/CatalogStateUi.kt`, private `IngredientsStateMessage` in `ingredients/IngredientsStateUi.kt` |

The existing named wrappers stay (`CatalogEmptyView`, `CatalogErrorView`, `IngredientsEmptyView`,
`IngredientsErrorView`, `IngredientsNothingVisibleView`; `CatalogEmpty`, `CatalogError`,
`RecipeUnavailable`, `IngredientsEmpty`, `IngredientsError`, `IngredientsNothingVisible`) and
become one-call shims, so call sites and the strings `verify-copy` looks for stay where they are.

**Inputs**

| Input | Type | Meaning |
|---|---|---|
| variant | `empty` · `error` · `noMatches` · `emptyBar` | Picks the icon and the semantics mode |
| icon | platform symbol | Decorative; hidden from assistive technology (FR-017). Table in research R10 |
| heading | String | copy.md heading |
| body | String | copy.md body |
| announcement | String | copy.md announcement, the one label read for the message |
| action | (label: String, perform: () -> Void)? | Only no matches and empty bar have one (`Clear filters`) |

**Layout**: icon, heading, body, action, centred, in a vertical scroll container whose content is
at least the viewport's height, so it centres when it fits and scrolls when it does not (FR-008;
the existing `CenteredMessage` technique on iOS, `verticalScroll` on Android). The action sits
**inside** the scroll container.

**Variants and semantics** (unchanged from today on each platform):

| Variant | Instances | iOS semantics | Android semantics |
|---|---|---|---|
| empty | recipe catalog empty, ingredient catalog empty | `.combine`, label = announcement | `mergeDescendants`, contentDescription = announcement, live region polite |
| error | recipe catalog unreadable, ingredient catalog unreadable, recipe unavailable (Android) | `.combine`, label = announcement, `.isStaticText` trait | as empty, live region **assertive** |
| noMatches | no matches | `.contain`, label = announcement; the action is its own element | `mergeDescendants`, contentDescription = announcement, polite; the action keeps its own click |
| emptyBar | empty bar | as noMatches | as noMatches |

Error versus empty differs without colour by the warning icon and the copy's `Error. ` prefix
(FR-005, US3 scenario 2).

**Android layout note**: today `IngredientsNothingVisible` puts a `fillMaxSize` scrolling message
in a `Column` and the `Clear filters` button after it, which can leave the button with no height.
Moving the action inside the scroll container (above) removes that arrangement. Whether the button
was actually unreachable is **unverified**; check it on the PC before the change (task T002) and
say so in the PR.

---

## What is out of this contract

Loading indicators (FR-016), the search and filter controls, the recipe detail screen apart from
Android's recipe-unavailable message, the top-level navigation, and 001 US3's panes.
