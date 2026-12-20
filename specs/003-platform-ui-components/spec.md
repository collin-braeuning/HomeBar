# Feature Specification: Platform-Native UI Components

**Feature Branch**: `003-ui-components`

**Created**: 2026-12-17

**Status**: Draft

**Input**: User description: "The UI is rather boring. Turn UI elements such as the recipe cards into actual components with a style that fits each platform."

## Clarifications

### Session 2026-12-17

These were resolved without the owner present, by the defaults recorded under Assumptions. They
are listed here so the owner can overturn any of them before planning.

- Q: Which elements are in scope? → A: The **recipe card** (catalog list), the **ingredient row** (ingredient list) and the **state message** (the full-screen messages; the full list is FR-016, from the 2026-12-20 session). Search and filter controls are out of scope; they are standard platform controls already.
- Q: Does "style" include colour and typography changes app-wide? → A: No. This feature defines the three components and the tokens they consume. App-wide theming is a separate decision.
- Q: May a component change what information is shown? → A: No. Content, copy, ordering and accessibility labels are fixed by 001 and 002 and are asserted unchanged (FR-002).

### Session 2026-12-20

Run overnight without the owner. Each answer is the recommended option; those that change what a
person sees or what the spec promises are marked **(product call)** and are listed in
`decisions.md` for the owner to confirm or overturn.

- Q: Which full-screen messages must use the state-message component? → A: Every one that ships: on both platforms the recipe catalog empty and unreadable, the ingredient catalog empty and unreadable, no matches, and empty bar; on Android also the recipe-unavailable message (iOS does not have that state yet, issue #8). Loading indicators are not state messages. 001's "choose a drink" placeholder (001 FR-012) uses the component when it is built. **(product call)**
- Q: Android's state messages have no icon today; does the component's icon apply there too? → A: Yes. Every state message shows one decorative icon on both platforms, hidden from assistive technology, chosen from that platform's own icon set as the app already ships it. An error shows a warning icon on both platforms. iOS keeps the symbols it shows today. **(product call)**
- Q: What, other than colour, marks the selected recipe card, and does a screen reader hear it? → A: The selected card carries a visible outline stroke in addition to any change of fill, and exposes the platform's own "selected" accessibility state, so VoiceOver and TalkBack say "selected" after the unchanged label. No card is selected while the list is visible today, so nothing a person hears today changes. **(product call)**
- Q: How is FR-014's semantics assertion made on iOS, where the standard toolkit cannot read a rendered view's accessibility tree in a unit test? → A: Each component derives its label, hint, traits and state treatment from one plain value built from its inputs, and the view takes every such attribute from that value. iOS tests assert the value; Android tests assert the live semantics tree, as the existing accessibility gate does.
- Q: How is the contrast requirement measured when Android's colours come from the wallpaper? → A: Components use only the platform's paired colour roles (a foreground role over the background it is designed for). A test per platform computes each pair's contrast ratio: on iOS in light, dark and increased-contrast appearances; on Android in the baseline Material light and dark schemes. Wallpaper-derived schemes rely on Material's tonal pairing and are not enumerated.
- Q: Does the iOS recipe list become a system grouped list, or stay a scrolling stack of cards? → A: It stays a scrolling stack of cards over the grouped background, each card styled as an inset grouped surface. A system list would change separators, row insets and scroll restoration (002 research R10) and would pre-empt the container decision 001 US3 (issue #7) owns.
- Q: Beyond the indicator's shape, how does an owned ingredient row look, and how are name and category laid out? → A: An owned row has a filled indicator (an empty one when not owned) and a tonal fill on the row; name sits above category on both platforms, and the indicator aligns with the name's first line. Android today puts category beside the name; it moves beneath. **(product call)**
- Q: Feature 004 (match tiers, PR #15) adds a status line naming missing ingredients to each recipe row; how does the card relate to it? → A: The card has one optional status line beneath the descriptor, empty in this feature. Whichever of 003 and 004 is implemented second puts 004's status text there; if 004 is already built when 003 is implemented, FR-002's "unchanged content" includes 004's status text and labels.
- Q: Which committed screenshots must 003 refresh? → A: The two screens it touches, recipe list and ingredient list, at both sizes on both platforms (eight merge gate 6 images), plus the six iPhone Duo posture images of those two screens, which would otherwise no longer match the screen they show. Recipe detail is untouched except Android's recipe-unavailable state, which no committed image shows. If 005 (state-driven screenshots) has merged, the eight come from its rendered scenarios; otherwise they are device captures.
- Q: What does a pressed card or row look like, and how does reduce-motion apply? → A: Each platform's standard press feedback: on iOS the surface dims while held, and also scales down slightly unless the system reduces motion; on Android the Material ripple and pressed elevation, which follow the system's animation setting. No custom animation is added.
- Q: At an expanded window, should 003 cap the recipe card's width while the recipe list is still one column? → A: No. Width is the containing layout's decision (FR-007); 001 US3 (issue #7) replaces the one-column list at expanded widths. Until then the card fills the column, as today, and the expanded screenshot shows that honestly.
- Q: What makes the card's ingredient summary "grouped"? → A: The same lines, in the same order and wording, set apart from the name and descriptor as one block by spacing and a platform-styled divider. No bullets, counts or glyphs are added.
- Q (raised by analysis after planning): may the owned row's tonal fill on iOS be a translucent tint of the accent colour, which is not itself a paired system role? → A: Yes, provided the pairs drawn on it are measured after compositing, like any other pair (FR-010). iOS has no tonal container role; Android uses `secondaryContainer`.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Recipe cards that feel native (Priority: P1)

A person browsing the cocktail catalog sees each recipe as a card with visible structure — a clear
title, a secondary descriptor, a grouped ingredient summary, and an obvious pressed and selected
appearance — that looks like it belongs on their phone: grouped and inset on iOS, tonal and
elevated on Android. Everything the card says is exactly what the plain list said before.

**Why this priority**: The recipe list is the first screen and the one a reviewer sees first. It is
also where the "boring" complaint bites hardest, and it is the element named in the request.

**Independent Test**: Render the catalog with the shipped catalog on each platform. Every card
shows the same name, descriptor and ingredient summary as before, reads the same to a screen
reader, and is one component defined once.

**Acceptance Scenarios**:

1. **Given** the loaded catalog, **When** the list is shown, **Then** every recipe appears as an instance of one recipe-card component and no recipe-list row is built any other way.
2. **Given** a recipe card, **When** a screen reader reaches it, **Then** it announces exactly the label 001 FR-015 required, as one element with one action.
3. **Given** a person presses a card, **When** the press is held, **Then** the card shows a pressed state distinct from its resting state, and releasing it opens the recipe as before.
4. **Given** two panes are shown (001 US3, when built) and a recipe is selected, **When** the list is shown, **Then** the selected card carries an outline stroke the others do not, and a screen reader announces it as selected after its unchanged label.
5. **Given** the largest system text size, **When** a card is shown, **Then** no text is truncated and the card grows to fit.
6. **Given** feature 004 is built, **When** a recipe has a tier status, **Then** the card shows it on its status line beneath the descriptor with 004's text and label unchanged; **Given** 004 is not built, **Then** the status line is absent and takes no space.

---

### User Story 2 - An ingredient row that shows ownership at a glance (Priority: P2)

A person marking what they own sees each ingredient as a row component whose owned and not-owned
states are unmistakable, in the platform's own idiom for a selectable item — not only a check
glyph but a change of treatment that survives greyscale and large text.

**Why this priority**: Ownership is the product's central data, and the row is the only control on
the ingredients screen. It depends on the same tokens as the card, so it follows it.

**Independent Test**: Render the ingredient list with a mix of owned and unowned ingredients on
each platform. The two states differ by more than colour, each row's label and single action match
002 FR-026/FR-030, and the row is one component defined once.

**Acceptance Scenarios**:

1. **Given** owned and unowned ingredients, **When** the list is shown, **Then** each row is an instance of one ingredient-row component, and the owned state differs from the unowned by the indicator's shape (filled versus empty) as well as by a tonal fill.
2. **Given** a row, **When** a screen reader reaches it, **Then** it announces name, category, owned state and its one action exactly as 002 specifies.
3. **Given** the fold or a width change, **When** the grid re-lays out, **Then** the row component is unchanged: adaptation is the grid's job, not the row's.
4. **Given** a row's hit area, **When** measured, **Then** it is at least the platform's minimum touch target in both dimensions.

---

### User Story 3 - One look for the full-screen messages (Priority: P3)

When the app has nothing to show — an empty catalog, an unreadable catalog, no matches, an empty
bar, or (Android) a recipe that cannot be shown — the message is a single state-message component
with an icon, heading, body and, where there is something to do, one action. The messages are
visibly one family, and each remains distinguishable from the others.

**Why this priority**: These states are shipped, tested and correct; unifying them is polish that
removes near-duplicate message views on both platforms, so it is last.

**Independent Test**: Render each state message listed in FR-016 on each platform. All use the state-message component, their copy is byte-identical to `copy.md` (the recipe-unavailable strings as recorded in its known-defect section), and an error is distinguishable from an empty state without relying on colour.

**Acceptance Scenarios**:

1. **Given** each state message in FR-016, **When** shown, **Then** it is an instance of the state-message component with the copy `copy.md` fixes.
2. **Given** an error state, **When** compared with an empty state, **Then** they differ in more than colour: a warning icon, and the spoken `Error. ` prefix the copy already carries.
3. **Given** the largest text size, **When** a state message is shown, **Then** it scrolls rather than clips.

---

### Edge Cases

- A recipe with a very long name or a very long ingredient summary: the card wraps and grows; it never truncates and never overlaps its neighbour (001 FR-014).
- An ingredient name that wraps to three lines at the largest text size: the row keeps its hit area, the category stays beneath the name, and the owned indicator stays aligned to the name's first line.
- Dark mode and increased-contrast settings: every component keeps its states distinguishable and its text legible (see FR-010).
- Reduce-motion: a pressed or selected change does not animate when the system asks for less motion.
- A card shown in a grid column the fold has narrowed to the minimum cell width (280): content wraps, nothing is clipped.
- An expanded window before 001 US3 exists: the card fills the one-column list, as today; 003 does not cap its width (FR-007).
- Right-to-left layout: components mirror; nothing is positioned by absolute side.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Each of recipe card, ingredient row and state message MUST be one named component per platform, defined in exactly one place and used by every screen that shows that element. No second ad hoc implementation of any of them may remain.
- **FR-002**: A component MUST NOT change what is shown. Content, order, copy, accessibility labels, actions and announcements stay exactly as 001 and 002 fixed them, and every existing test and contract check (`verify-copy` included) MUST pass unchanged. Two additions are not changes, because nothing shows them today: the selected card's "selected" accessibility state (FR-005), and decorative icons, which are hidden from assistive technology (FR-017).
- **FR-003**: Each platform MUST style its components with that platform's own idioms and MUST NOT share chrome (Principle III): iOS uses grouped, inset, system-material styling with SF Symbols; Android uses Material 3 tonal surfaces, elevation, shapes and Material icons. A visual treatment that is the same on both platforms because one was copied from the other is a defect.
- **FR-004**: Each component MUST define its states explicitly and render each distinguishably: recipe card — resting, pressed, selected; ingredient row — not owned, owned, pressed; state message — empty, error, no matches, empty bar.
- **FR-005**: No component's states MAY be distinguished by colour alone. Selected, owned and error each differ by at least one of shape, weight, icon or text. The selected recipe card carries an outline stroke and exposes the platform's "selected" accessibility state; the owned row's indicator differs in shape; an error shows a warning icon and its copy's `Error. ` prefix.
- **FR-006**: A component MUST consume its colours, shapes, spacing and type roles from a single token definition per platform, not from literals in the component. Changing a token MUST change every instance.
- **FR-007**: Components MUST adapt to the window they are given and MUST NOT branch on device identity, model name or hard-coded dimensions. They MUST NOT read fold geometry: fold and column decisions remain the containing layout's, so a component is correct in any column width at or above the grid's minimum.
- **FR-008**: A component MUST wrap and grow with text size. No fixed height, no line limit, no truncation (001 FR-014).
- **FR-009**: A component's interactive area MUST be at least the platform's minimum touch target (44 points on iOS, 48 density-independent pixels on Android) in both dimensions.
- **FR-010**: Text and state indicators MUST meet a 4.5:1 contrast ratio (3:1 for large text and non-text indicators) in light, dark and increased-contrast appearances. Components MUST take colours only from the platform's paired roles (a foreground role over the background it is designed for), or from a translucent tint of the accent colour whose composited pairs are measured like any other. Compliance is measured per token pair: on iOS in light, dark and increased-contrast appearances; on Android in the baseline Material light and dark schemes, since the running app's scheme is derived from the wallpaper.
- **FR-011**: A press, selection or ownership change MUST NOT animate when the system reduces motion. Components use only each platform's standard press feedback (iOS: dim while held, plus a slight scale only when motion is not reduced; Android: Material ripple and pressed elevation, which follow the system animation setting) and add no custom animation.
- **FR-012**: Components MUST mirror in a right-to-left layout.
- **FR-013**: Every component MUST have a preview or catalogue entry showing all of its states at normal and at largest text size, so its appearance can be reviewed without navigating the app. This is how merge gate 6 sees states the running app rarely reaches.
- **FR-014**: Components MUST be exercised by assertions, not only by screenshots: a test per platform MUST assert each component's semantics (label, role, action) and its states' distinguishability by something other than colour (FR-005). On Android the assertion reads the rendered semantics tree. On iOS, whose standard toolkit cannot read a rendered view's accessibility tree in a unit test, each component derives every semantic and state attribute from one plain value built from its inputs, the view takes them only from that value, and the test asserts the value.
- **FR-015**: The change MUST add no dependency and no capability beyond the platform's standard UI toolkit and its own icon set.
- **FR-016**: The state-message component MUST be used for every full-screen message: on both platforms the recipe catalog empty and unreadable messages, the ingredient catalog empty and unreadable messages, no matches, and empty bar; on Android also recipe unavailable. Loading indicators are not state messages and are out of scope. 001's two-pane "choose a drink" placeholder (001 FR-012) MUST use the component when it is built.
- **FR-017**: Every state message MUST show exactly one decorative icon, hidden from assistive technology, from the platform's own icon set as the app already ships it. Error variants show a warning icon on both platforms. iOS keeps the symbols it shows today.
- **FR-018**: The recipe card MUST have one optional status line beneath the descriptor, absent (taking no space) when empty. This feature leaves it empty; feature 004's per-row tier status fills it. The ingredient summary follows as one block, set apart from the name and descriptor by spacing and a platform-styled divider, with its lines unchanged and nothing added to them.
- **FR-019**: The ingredient row MUST place the category beneath the name on both platforms, with the owned indicator at the trailing edge aligned to the name's first line. An owned row MUST show a filled indicator and a tonal fill; a row not owned, an empty indicator and the resting surface.

### Key Entities

- **Recipe card**: presents one recipe — name, descriptor, ingredient summary — and is the entry to its detail. States: resting, pressed, selected.
- **Ingredient row**: presents one ingredient — name, category — and is the control for its ownership. States: not owned, owned, pressed.
- **State message**: presents a full-screen condition — icon, heading, body, optional action. Variants: empty, error, no matches, empty bar. Instances: the seven messages in FR-016 (six on iOS).
- **Design tokens**: the named colour roles, shape, spacing and type roles the components consume. One definition per platform; not shared across platforms.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of recipe-list entries, ingredient-list rows and full-screen messages on both platforms are instances of the three components; a search of the sources finds no other implementation of any of them.
- **SC-002**: Every existing state-layer, semantics and contract test passes with no change to an assertion, and `verify-copy` reports no difference.
- **SC-003**: In a side-by-side review of the screenshots, a reviewer can tell which platform each is from without reading any label, and can identify the selected card and the owned row in every shot, including in a greyscale rendering.
- **SC-004**: At the largest text size, 0 elements are clipped or truncated across all component states on both platforms.
- **SC-005**: Every token pair the three components use passes the 4.5:1 / 3:1 contrast thresholds in light and dark appearances on both platforms, and in the increased-contrast appearance on iOS, as computed by a test (FR-010).
- **SC-006**: A single token change (for example the corner shape) alters every instance of the affected components, demonstrated by changing it in one place and observing every preview.

## Assumptions

- **Scope** is the three components in Clarifications. "Elements such as the recipe cards" was read as "the repeated ones that carry content": the card, the ingredient row and the state message. Further components (filter bar, detail header) can follow once these tokens exist.
- **Style direction**: iOS follows the system's grouped/inset material look; Android follows Material 3 tonal surfaces. The brief said "Material 3 expressive-style" for Android; this spec treats that as a direction for shape and motion richness bounded by FR-005 and FR-011, not as a dependency on any specific toolkit release.
- **Tokens are per platform**, never shared (Principle III forbids shared chrome). Only *behavioural* parity is contractual.
- **Selected state** only has a visible effect once 001's two-pane layout (issue #7) exists; the component supports it now, wired to the selection the state layer already holds, so that story does not have to touch it.
- **No new copy**: components add no user-facing strings. Any new string would be a contract change to `copy.md`.
- **Screenshots** are required by merge gate 6 for every touched screen at compact and expanded sizes on both platforms: the recipe list and ingredient list, eight images, plus the six iPhone Duo posture images of those two screens. If 005 (state-driven screenshots, PR #21) has merged, the eight are rendered by its scenarios in CI and pulled into the branch; otherwise they are device captures on the Mac (iOS) and the PC (Android). The Duo images are device captures either way. A selected-card image exists only once 001 US3 (issue #7) is built.
- **iOS list container**: the recipe list stays a scrolling stack of cards; whether a two-pane list becomes a system list is 001 US3's decision, and the card works in either.

## Dependencies

- 001's recipe list and detail, and 002's ingredient list, state messages and copy contract, as they stand on `002-us2-us3-pantry-filtering`.
- Issue #7 (adaptive two-pane layout) for the selected state to be visible; not a blocker.
- Feature 004 (match tiers, PR #15) fills the card's status line (FR-018); neither feature blocks the other.

## Out of Scope

- Any change to information architecture, navigation, behaviour, copy or contracts.
- App-wide theming, dynamic colour, a custom typeface, or a brand identity.
- Search and filter controls, the detail screens (except Android's recipe-unavailable message, which FR-016 brings in), and the top-level navigation chrome.
- Illustration, photography or per-recipe imagery.
- Animation beyond the platform's standard press feedback.
