# Feature Specification: Platform-Native UI Components

**Feature Branch**: `003-ui-components`

**Created**: 2026-12-17

**Status**: Draft

**Input**: User description: "The UI is rather boring. Turn UI elements such as the recipe cards into actual components with a style that fits each platform."

## Clarifications

### Session 2026-12-17

These were resolved without the owner present, by the defaults recorded under Assumptions. They
are listed here so the owner can overturn any of them before planning.

- Q: Which elements are in scope? → A: The **recipe card** (catalog list), the **ingredient row** (ingredient list) and the **state message** (the four full-screen messages). Search and filter controls are out of scope; they are standard platform controls already.
- Q: Does "style" include colour and typography changes app-wide? → A: No. This feature defines the three components and the tokens they consume. App-wide theming is a separate decision.
- Q: May a component change what information is shown? → A: No. Content, copy, ordering and accessibility labels are fixed by 001 and 002 and are asserted unchanged (FR-002).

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
4. **Given** two panes are shown (001 US3, when built) and a recipe is selected, **When** the list is shown, **Then** the selected card is visibly distinguishable from the others without relying on colour alone.
5. **Given** the largest system text size, **When** a card is shown, **Then** no text is truncated and the card grows to fit.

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

1. **Given** owned and unowned ingredients, **When** the list is shown, **Then** each row is an instance of one ingredient-row component, and the owned state differs from the unowned by shape or weight as well as colour.
2. **Given** a row, **When** a screen reader reaches it, **Then** it announces name, category, owned state and its one action exactly as 002 specifies.
3. **Given** the fold or a width change, **When** the grid re-lays out, **Then** the row component is unchanged: adaptation is the grid's job, not the row's.
4. **Given** a row's hit area, **When** measured, **Then** it is at least the platform's minimum touch target in both dimensions.

---

### User Story 3 - One look for the four messages (Priority: P3)

When the app has nothing to show — an empty catalog, an unreadable catalog, no matches, an empty
bar — the message is a single state-message component with an icon, heading, body and, where there
is something to do, one action. The four are visibly one family, and each remains distinguishable
from the others.

**Why this priority**: These states are shipped, tested and correct; unifying them is polish that
removes four near-duplicate views, so it is last.

**Independent Test**: Render each of the four states on each platform. All four use the state-message component, their copy is byte-identical to `copy.md`, and an error is distinguishable from an empty state without relying on colour.

**Acceptance Scenarios**:

1. **Given** each of the four states, **When** shown, **Then** it is an instance of the state-message component with the copy `copy.md` fixes.
2. **Given** the error state, **When** compared with the empty state, **Then** they differ in more than colour (an icon and a spoken prefix, as today).
3. **Given** the largest text size, **When** a state message is shown, **Then** it scrolls rather than clips.

---

### Edge Cases

- A recipe with a very long name or a very long ingredient summary: the card wraps and grows; it never truncates and never overlaps its neighbour (001 FR-014).
- An ingredient name that wraps to three lines at the largest text size: the row keeps its hit area and its owned indicator stays aligned to the first line.
- Dark mode and increased-contrast settings: every component keeps its states distinguishable and its text legible (see FR-010).
- Reduce-motion: a pressed or selected change does not animate when the system asks for less motion.
- A card shown in a grid column the fold has narrowed to the minimum cell width (280): content wraps, nothing is clipped.
- Right-to-left layout: components mirror; nothing is positioned by absolute side.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Each of recipe card, ingredient row and state message MUST be one named component per platform, defined in exactly one place and used by every screen that shows that element. No second ad hoc implementation of any of them may remain.
- **FR-002**: A component MUST NOT change what is shown. Content, order, copy, accessibility labels, actions and announcements stay exactly as 001 and 002 fixed them, and every existing test and contract check (`verify-copy` included) MUST pass unchanged.
- **FR-003**: Each platform MUST style its components with that platform's own idioms and MUST NOT share chrome (Principle III): iOS uses grouped, inset, system-material styling with SF Symbols; Android uses Material 3 tonal surfaces, elevation, shapes and Material icons. A visual treatment that is the same on both platforms because one was copied from the other is a defect.
- **FR-004**: Each component MUST define its states explicitly and render each distinguishably: recipe card — resting, pressed, selected; ingredient row — not owned, owned, pressed; state message — empty, error, no matches, empty bar.
- **FR-005**: No component's states MAY be distinguished by colour alone. Selected, owned and error each differ by at least one of shape, weight, icon or text.
- **FR-006**: A component MUST consume its colours, shapes, spacing and type roles from a single token definition per platform, not from literals in the component. Changing a token MUST change every instance.
- **FR-007**: Components MUST adapt to the window they are given and MUST NOT branch on device identity, model name or hard-coded dimensions. They MUST NOT read fold geometry: fold and column decisions remain the containing layout's, so a component is correct in any column width at or above the grid's minimum.
- **FR-008**: A component MUST wrap and grow with text size. No fixed height, no line limit, no truncation (001 FR-014).
- **FR-009**: A component's interactive area MUST be at least the platform's minimum touch target (44 points on iOS, 48 density-independent pixels on Android) in both dimensions.
- **FR-010**: Text and state indicators MUST meet a 4.5:1 contrast ratio (3:1 for large text and non-text indicators) in light, dark and increased-contrast appearances.
- **FR-011**: A press, selection or ownership change MUST NOT animate when the system reduces motion.
- **FR-012**: Components MUST mirror in a right-to-left layout.
- **FR-013**: Every component MUST have a preview or catalogue entry showing all of its states at normal and at largest text size, so its appearance can be reviewed without navigating the app. This is how merge gate 6 sees states the running app rarely reaches.
- **FR-014**: Components MUST be exercised by assertions, not only by screenshots: a test per platform MUST assert each component's semantics (label, role, action) and its states' distinguishability by something other than colour (FR-005).
- **FR-015**: The change MUST add no dependency and no capability beyond the platform's standard UI toolkit and its own icon set.

### Key Entities

- **Recipe card**: presents one recipe — name, descriptor, ingredient summary — and is the entry to its detail. States: resting, pressed, selected.
- **Ingredient row**: presents one ingredient — name, category — and is the control for its ownership. States: not owned, owned, pressed.
- **State message**: presents a full-screen condition — icon, heading, body, optional action. Variants: empty catalog, unreadable catalog, no matches, empty bar.
- **Design tokens**: the named colour roles, shape, spacing and type roles the components consume. One definition per platform; not shared across platforms.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of recipe-list entries, ingredient-list rows and full-screen messages on both platforms are instances of the three components; a search of the sources finds no other implementation of any of them.
- **SC-002**: Every existing state-layer, semantics and contract test passes with no change to an assertion, and `verify-copy` reports no difference.
- **SC-003**: In a side-by-side review of the screenshots, a reviewer can tell which platform each is from without reading any label, and can identify the selected card and the owned row in every shot, including in a greyscale rendering.
- **SC-004**: At the largest text size, 0 elements are clipped or truncated across all component states on both platforms.
- **SC-005**: All three components pass the 4.5:1 / 3:1 contrast thresholds in light and dark appearances.
- **SC-006**: A single token change (for example the corner shape) alters every instance of the affected components, demonstrated by changing it in one place and observing every preview.

## Assumptions

- **Scope** is the three components in Clarifications. "Elements such as the recipe cards" was read as "the repeated ones that carry content": the card, the ingredient row and the state message. Further components (filter bar, detail header) can follow once these tokens exist.
- **Style direction**: iOS follows the system's grouped/inset material look; Android follows Material 3 tonal surfaces. The brief said "Material 3 expressive-style" for Android; this spec treats that as a direction for shape and motion richness bounded by FR-005 and FR-011, not as a dependency on any specific toolkit release.
- **Tokens are per platform**, never shared (Principle III forbids shared chrome). Only *behavioural* parity is contractual.
- **Selected state** only has a visible effect once 001's two-pane layout (issue #7) exists; the component supports it now so that story does not have to touch it.
- **No new copy**: components add no user-facing strings. Any new string would be a contract change to `copy.md`.
- **Screenshots** are required by merge gate 6 for every touched screen at compact and expanded sizes on both platforms. They need a device capture run and are therefore taken only with the owner present.

## Dependencies

- 001's recipe list and detail, and 002's ingredient list, state messages and copy contract, as they stand on `002-us2-us3-pantry-filtering`.
- Issue #7 (adaptive two-pane layout) for the selected state to be visible; not a blocker.

## Out of Scope

- Any change to information architecture, navigation, behaviour, copy or contracts.
- App-wide theming, dynamic colour, a custom typeface, or a brand identity.
- Search and filter controls, the detail screens, and the top-level navigation chrome.
- Illustration, photography or per-recipe imagery.
- Animation beyond the platform's standard press feedback.
