# Decisions: Platform-Native UI Components (003)

Every decision made while specifying and planning this feature, in one place for review. **Owner**
means Collin decided it. **Agent** means an implementation-level call under the agreed split; each
has its reason, and any of them can be overturned. Agent calls marked ★ change what people see or
hear, or what the spec promises, so they are the ones worth checking first. Where to find the full
reasoning is in the last column.

The spec (2026-12-17) and the clarify, plan, tasks and analyze passes (2026-12-20) were both run
without Collin present. Nothing here has been confirmed by him yet except the owner decisions.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Build 001's two-pane recipe layout (list beside detail) rather than drop it; planned on issue #7. This is what makes the selected card visible. (2026-12-18) | issue #7, spec Dependencies |
| O2 | Partially Open is low priority, "as long as it isn't completely broken". Applies to the Duo screenshots this feature retakes. (2026-12-18) | tasks T047 |
| O3 | Scroll position is left to each platform's navigation; no stored scroll state. The card list keeps today's behaviour. (2026-12-18) | plan Constitution Check (II) |
| O4 | Open the recipe-card spec PR (#18) stacked on filtering (#17). (2026-12-18) | PR #18 |

## Agent decisions

### Defaults from the spec (2026-12-17), still awaiting Collin

| # | Decision | Why | Where |
|---|---|---|---|
| D1 ★ | Scope is three components: recipe card, ingredient row, state message. Search and filter controls, the detail header and navigation chrome are out. | "Elements such as the recipe cards" read as the repeated ones that carry content. More can follow once tokens exist. | spec Clarifications 2026-12-17, Assumptions |
| D2 ★ | No app-wide theming: no new colours, typeface or brand. Components use per-platform tokens over system roles. | Theming is a separate decision with its own reviewer appeal. | spec Clarifications 2026-12-17, Out of Scope |
| D3 ★ | No content changes: copy, order, labels, actions and announcements stay as 001/002 fixed them; every existing test passes unchanged. | Keeps the change reviewable as pure presentation, and provable (FR-002, SC-002). | spec FR-002, SC-002 |
| D4 ★ | The selected-card state only shows once the two-pane layout (#7) exists. | No list is visible beside a selected recipe today. | spec Assumptions |
| D5 | "Material 3 expressive" is a direction for shape and motion, not a dependency on a specific library release. | FR-015: no new dependency. | spec Assumptions |

### Clarify (2026-12-20)

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | The state message covers every full-screen message that ships: recipe and ingredient catalog empty and unreadable, no matches, empty bar (both platforms), and Android's recipe-unavailable. Loading spinners are not state messages. 001's "choose a drink" placeholder uses it when built. | "The four" in the spec named kinds, but six messages ship on iOS and seven on Android; FR-001 forbids a second ad hoc implementation. | spec FR-016 |
| A2 ★ | Android's messages gain one decorative icon each from `material-icons-core` (list for empty catalogs, warning for errors, search for no matches, the not-owned check outline for the empty bar). iOS keeps its symbols. | The component's anatomy is icon, heading, body; the extended icon set (which has a glass) is a new dependency. | spec FR-017, research R10 |
| A3 ★ | The selected card has an outline stroke and announces "selected" (iOS `.isSelected`, Android `selected`) after its unchanged label. | FR-005 needs a non-colour cue; a screen-reader user needs the state too. Nothing announces differently today because no card is selected while visible. | spec FR-005, US1 scenario 4, research R9 |
| A4 | On iOS, semantics are asserted on a plain `Presentation` value the view reads from; Android asserts the live semantics tree. | No view-inspection library is allowed (FR-015); UI automation can't be a gate (Principle V). Cost: iOS proves the value, not that the view applied it. | spec FR-014, research R3 |
| A5 | Contrast is measured per token pair: iOS in light, dark and increased contrast; Android in the baseline Material light and dark schemes. | Android's running colours come from the wallpaper and can't be enumerated. | spec FR-010, SC-005, research R5 |
| A6 | The iOS recipe list stays a scrolling stack of cards, not a system `List`. | A list would change separators, insets and scroll restoration, and pre-empt #7's container decision. | spec Clarifications, research R12 |
| A7 ★ | An owned row gets a tonal fill as well as the filled indicator; name sits above category on both platforms with the indicator on the name's first line. Android today shows category beside the name. | "At a glance" across a grid; the spec's three-line-name edge case can't hold with category beside the name. | spec FR-019, research R8 |
| A8 | The card has an optional status line under the descriptor, empty in this feature, for 004's tier status. | 004 adds a per-row status; whichever lands second should not redesign the card. | spec FR-018, research R12 |
| A9 | Screenshots refreshed: recipe list and ingredient list, both sizes, both platforms (8), plus the six Duo images of those screens. | Gate 6 fails a screenshot that no longer matches its screen; the Duo images would. | spec Assumptions, research R11 |
| A10 | Press feedback is each platform's standard (iOS dim, plus slight scale only without Reduce Motion; Android ripple and elevation). No custom animation. | FR-003 and FR-011. | spec FR-011, research R6 |
| A11 | No card width cap at expanded sizes; width is the container's (#7's) decision. | FR-007. | spec Edge Cases |
| A12 ★ | The ingredient summary is "grouped" by spacing and a platform divider. No bullets or glyphs added. | Visible structure without new content (FR-002). | spec FR-018 |
| A13 | iOS's owned fill may be a translucent accent tint (iOS has no tonal container role), measured after compositing. FR-010's wording was widened to say so. | Raised by analysis; the alternative was a grey fill that reads as disabled. | spec FR-010, Clarifications |

### Plan (2026-12-20)

| # | Decision | Why | Where |
|---|---|---|---|
| A14 ★ | iOS secondary text in the three components uses the system's increased-contrast secondary label in every appearance (slightly darker grey in light mode). | Today's `.secondaryLabel` is 3.4:1 over white; FR-010 asks 4.5:1. The alternative is to amend FR-010 to accept the platform's standard secondary colour; that is yours to choose. | contracts/tokens.md (last section), research R5 |
| A15 ★ | iOS error icon changes from orange to system red. | Orange is 2.2:1 over white; FR-010 asks 3:1 for indicators. Red is 3.55:1 (3.2:1 on the grouped page). | contracts/tokens.md, research R5 |
| A16 ★ | iOS: the ingredient grid and the state messages sit on the grouped background, like the recipe list. In light mode the Ingredients page turns light grey instead of white. | A grouped surface is white in light mode; without the grouped page behind it, rows would not read as cards. Messages match so the page doesn't change colour when a list empties. | contracts/tokens.md |
| A17 ★ | Android's `Clear filters` becomes a filled tonal button inside the message's scroll area (was a text button after it); iOS keeps a bordered button at large control size. | 48dp/44pt targets (FR-009), and today's Android arrangement can leave the button with no height (to be checked first, T002). | contracts/components.md, tasks T002, T031 |
| A18 | Components live in `ios/HomeBar/Sources/DesignSystem/` and `android/.../ui/components/` (+ `theme/HomeBarTokens.kt`), and take display-ready values, not feature models. | Two features use them; label composition stays where tests already call it. | research R1 |
| A19 | Tokens: `enum HomeBarTokens` (iOS), `object HomeBarTokens` (Android) with colours as functions of a `ColorScheme`. | One edit changes every instance (SC-006); the function form makes a JVM contrast test possible. | research R2, contracts/tokens.md |
| A20 | Starting values: card radius 16pt (matched by eye to a system inset-grouped row on the Mac) / `shapes.large`; row 12pt / `shapes.medium`; selected stroke 2; press 0.7 opacity, 0.98 scale; owned tint 15%. | Something definite to start from; each is one line to change. | contracts/tokens.md |
| A21 | Android row keeps today's semantics chain exactly, adds a clip for the ripple, and uses `Surface` instead of `Card`. | `AccessibilityGateTest` must pass unchanged; a clickable `Card` can't take a click label. | research R7 |
| A22 | Android card is a `Card` with elevated colours and elevation, so it can take a border when selected. | `ElevatedCard` has no border parameter. | tasks T014 |
| A23 | The selected accessibility state is set only when selected, never `selected = false`. | Otherwise TalkBack would say "not selected" on every card, changing every announcement. | research R9 |
| A24 | Implementation continues on `003-ui-components`, so PR #18 becomes the feature's one spec-plus-code PR. #7 first is recommended, not required. | One PR per feature (constitution v3.0.0); #7 changes the container the card is designed for. | research R12, plan Order of work |
| A25 | No constitution change. The shared component layer is recorded in `docs/reference-slice.md`. | Principle VI already says to update the reference slice for a new pattern. | plan Constitution Check |

### Analyze (2026-12-20)

Run over spec, plan and tasks after they were written. Fixed in place: the owned-tint wording in
FR-010 (A13), the grouped background behind the iOS grid and messages (A16), the `ElevatedCard`
border (A22), and quickstart checks for FR-007 (no posture APIs in components) and FR-015 (no
dependency change). Left as is, recorded:

| Finding | Severity | Why not fixed |
|---|---|---|
| FR-009 (touch target) is asserted on Android but only reviewed in previews on iOS | Low | The `Presentation` value can't measure a laid-out frame; `minHeight` is set from a token. |
| FR-004's pressed state is not asserted on Android | Low | The ripple is the platform's own and has no semantics. |
| SC-003's selected-card check needs #7 | Low | By design (D4). |

## Proposed constitution changes

None.

## Not verified yet

- The two iOS contrast failures (A14, A15) are planning arithmetic from published colour values;
  `TokenContrastTests` (T006, Mac) settles them, and may find others.
- That every Android icon in research R10 exists in `material-icons-core` 1.7.8 (T003, compiled in T036 on the PC).
- That Robolectric reports `Selected` and touch bounds for the card's cleared semantics node (T018, PC).
- That Compose's ripple and pressed elevation stop animating with "Remove animations" on (T045, PC).
- Whether Android's `Clear filters` button is visible today in the empty-bar and no-matches messages (T002, PC).
- The iOS card radius that matches a system inset-grouped row on iOS 27 (T009, Mac).
- Nothing in this plan has been built or run; there is no platform code on this branch.
