# Contract: Design Tokens

The named values the three components read (FR-006). One definition per platform, never shared
(Principle III). The **names** are listed side by side so a reviewer can compare intent; the
**values** are each platform's own and are expected to differ.

Files:
- iOS: `ios/HomeBar/Sources/DesignSystem/HomeBarTokens.swift` (`enum HomeBarTokens`)
- Android: `android/app/src/main/kotlin/com/homebar/theme/HomeBarTokens.kt` (`object HomeBarTokens`)

A component that needs a value not listed here adds a token here first, in the same commit as the
component, rather than writing a literal.

Starting values are recorded so the first implementation has something definite. They are
implementation calls (decisions.md), not contract: changing one is a one-line edit that SC-006
says must change every instance, and needs no spec change.

## Spacing

| Token | Used for | iOS (pt) | Android (dp) |
|---|---|---|---|
| `inset` | Padding inside a card or row | 16 | 16 |
| `tight` | Between name and descriptor, name and category | 4 | 4 |
| `group` | Between the title block, status, divider and lines | 12 | 12 |
| `line` | Between ingredient lines | 4 | 2 |
| `listGap` | Between cards in the recipe list | 12 | 12 |
| `message` | Between icon, heading, body and action in a state message | 12 | 12 |
| `messageInset` | Padding around a state message | 16 | 24 |

`listGap` is read by the recipe list (the container), not the card. The ingredient grid keeps
its own `IngredientGridPlan.spacing` / `INGREDIENT_GRID_SPACING` (12), which is contract in
`specs/002-ingredient-pantry/contracts/layout.md` and is **not** a token: layout contracts stay
where they are.

## Shape and stroke

| Token | iOS | Android |
|---|---|---|
| `cardShape` | `RoundedRectangle(cornerRadius: 16, style: .continuous)` (match a system inset-grouped row; research R2) | `MaterialTheme.shapes.large` |
| `rowShape` | `RoundedRectangle(cornerRadius: 12, style: .continuous)` | `MaterialTheme.shapes.medium` |
| `Stroke.selected` | 2pt | 2dp |
| `Press.opacity` | 0.7 | — (Material ripple) |
| `Press.scale` | 0.98, only when motion is not reduced | — |
| `minTouch` | 44pt | 48dp (Material's `minimumInteractiveComponentSize`) |
| `messageIcon` | `.largeTitle` symbol size | 48dp |

## Text roles

| Token | iOS | Android |
|---|---|---|
| `cardTitle` | `.headline` | `typography.titleLarge` |
| `cardDescriptor` | `.subheadline`, secondary colour | `typography.bodyMedium`, `onSurfaceVariant` |
| `cardStatus` | `.subheadline.weight(.semibold)` | `typography.labelLarge` |
| `cardLine` | `.callout` | `typography.bodyMedium` |
| `rowName` | `.headline` | `typography.titleMedium` |
| `rowCategory` | `.subheadline`, secondary colour | `typography.bodyMedium`, `onSurfaceVariant` |
| `messageHeading` | `.title2.weight(.semibold)` | `typography.headlineSmall` |
| `messageBody` | `.body`, secondary colour | `typography.bodyMedium`, `onSurfaceVariant` |

These are today's text styles, carried into tokens unchanged, except `cardStatus` (new, unused
until 004).

## Colour roles

Every colour is a system role, so dark mode, increased contrast and Android's dynamic colour keep
working (FR-010). Android colours are functions of a `ColorScheme` so a JVM test can check them
(research R5).

| Token | iOS | Android |
|---|---|---|
| `screenBackground` | `.systemGroupedBackground`, behind the recipe list **and** the ingredient grid (a grouped surface is white in light mode and needs the grouped page behind it to read as a card) | `surface` (unchanged; the scaffold's) |
| `cardContainer` | `.secondarySystemGroupedBackground` | `surfaceContainerLow` (`ElevatedCard` default) |
| `cardContainerSelected` | `.secondarySystemGroupedBackground` (stroke carries the cue) | `secondaryContainer` |
| `onCard` / `onCardSelected` | `.label` | `onSurface` / `onSecondaryContainer` |
| `secondaryText` | `.secondaryLabel` **resolved with increased contrast in every appearance** (see below) | `onSurfaceVariant` |
| `divider` | `.separator` | `outlineVariant` |
| `selectedStroke` | accent colour | `primary` |
| `rowContainer` | `.secondarySystemGroupedBackground` | `surfaceContainerHighest` (`Card` default) |
| `rowContainerOwned` | accent at `ownedFillOpacity` (0.15 to start) over `rowContainer` | `secondaryContainer` |
| `onRowOwned` | `.label` | `onSecondaryContainer` |
| `indicatorOwned` | accent colour | `primary` |
| `indicatorNotOwned` | `.secondaryLabel` | `outline` |
| `messageBackground` | `.systemGroupedBackground` (same as `screenBackground`, so the page does not change colour when a list empties) | `surface` |
| `messageIcon` | `.secondaryLabel` | `onSurfaceVariant` |
| `messageIconError` | `.red` (system red; today `.orange`, see below) | `error` |
| `messageHeadingError` | `.label` (today's: iOS does not tint the heading) | `error` (today's) |

## Contrast pairs the tests check (FR-010, SC-005)

Each row is foreground over background. Text needs 4.5:1; indicators and strokes 3:1 (WCAG 1.4.11).
iOS: light, dark, light + increased contrast, dark + increased contrast. Android: baseline
`lightColorScheme()` and `darkColorScheme()`.

| Foreground | Background | Minimum |
|---|---|---|
| `onCard` | `cardContainer` | 4.5 |
| `secondaryText` | `cardContainer` | 4.5 |
| `onCardSelected` | `cardContainerSelected` | 4.5 |
| `selectedStroke` | `screenBackground` | 3.0 |
| `onCard` (row name) | `rowContainer` | 4.5 |
| `secondaryText` (row category) | `rowContainer` | 4.5 |
| `onRowOwned` | `rowContainerOwned` (composited) | 4.5 |
| `secondaryText` | `rowContainerOwned` (composited) | 4.5 |
| `indicatorOwned` | `rowContainerOwned` (composited) | 3.0 |
| `indicatorNotOwned` | `rowContainer` | 3.0 |
| `messageHeadingError` | `messageBackground` | 4.5 |
| `secondaryText` (message body) | `messageBackground` | 4.5 |
| `messageIconError` | `messageBackground` | 3.0 |

If a pair fails, the fix is a token, never the threshold: a threshold change is a spec change
(FR-010). Lowering `ownedFillOpacity` is an implementation call; any other colour change a person
would see needs Collin first (last section).

## Two iOS colours that fail FR-010 today (product calls)

Measured while planning (sRGB, WCAG 2.x relative luminance), with the colours iOS ships today:

| Pair | Light | Required |
|---|---|---|
| `.secondaryLabel` (#3C3C43 at 60%) over white | 3.4:1 | 4.5:1 |
| `.secondaryLabel` over the owned fill (accent at 15%) | 2.9:1 | 4.5:1 |
| `.orange` (#FF9500) error icon over white | 2.2:1 | 3:1 |

Both pass in dark mode and in increased contrast. The spec's FR-010 asks for every appearance, so
the tokens above change two colours, each a **product call** recorded in decisions.md:

- `secondaryText` uses the system's own increased-contrast secondary label (#3C3C43 at 80%) in
  every appearance: 6.0:1 over white, 5.6:1 over the grouped background, 5.0:1 over the owned fill. It is still the system role, so
  dark mode and increased contrast keep working; it is slightly darker grey in light mode. It
  applies to the three components only, not to the recipe detail screen.
- `messageIconError` uses system red: 3.55:1 over white, 3.2:1 over the grouped background it sits on.

The alternative, recorded so it can be chosen instead: keep `.secondaryLabel` and `.orange` and
amend FR-010 to accept the platform's standard secondary text colour in its standard contrast
mode. That is a spec change and needs Collin.

If any other pair fails when the test first runs, **stop and ask** before changing a colour a person
sees (constitution, Agent conduct); do not lower the threshold.
