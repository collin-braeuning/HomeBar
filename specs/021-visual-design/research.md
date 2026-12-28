# Research: A New Look for Every Screen (021)

Checked on 2026-12-27 against the code on `main`, the area specs and the design files.

## R1. How the shades are worked out

**Decision**: fixed lightness and a chroma limit for each shade, in CIELAB, keeping the drink's hue. The
full rule is [contracts/shades.md](./contracts/shades.md).

**Rationale**: contrast depends on lightness, so fixing the lightness makes every color pass. A trial on
4,186 colors (the 90 drinks and an even grid of the whole color range) had no failure against either
platform's starting neutrals. The closest pair was 5.47 to 1 where 4.5 is needed. It is about 60 lines per
app with no dependency.

**Alternatives**: mixing the color with white and black (a pale or a dark drink fails, because the result
keeps its lightness); Material's color utilities (a dependency, and nothing equal on iOS); storing the shades
(O15 decided against it).

## R2. Where the looks are kept

**Decision**: `specs/data/iba/looks.json`, read by `scripts/convert-iba-catalog.py`, which writes `look` into
both catalog copies.

**Rationale**: `catalog.json` is generated, and `make verify-conversion` fails if anyone edits it by hand.
The script already stops when a recipe's data is missing, so it checks FR-003 and FR-004 as well. That
check never reads this feature folder.

**Alternatives**: editing the catalog directly (the next conversion would undo it).

## R3. How the drawings are built

**Decision**: one drawing view per app, with each glass and garnish as vector paths in code: `Path` in
SwiftUI, `Path` on a Compose canvas. The shapes come from the design's SVG, on its 120 by 150 grid.

**Rationale**: the drink, ice and stem colors change with the recipe, and any glass can carry any garnish. The
view draws a glass and a garnish and places one on the other by the glass's values
([look.md](./contracts/look.md#how-they-fit-together)), so 24 drawings cover all 143 pairs. SwiftUI has no reader for SVG path text, so its paths are written
as moves, lines and curves. Compose uses the same numbers.

**Alternatives**: image assets in tintable layers (up to four files a glass on each platform, stacked and
tinted at run time); one shape file that both apps read (a drawing format of our own, close to what the
constitution prohibits as a shared renderer).

## R4. Colors, type and sizes

**Decision**: one `Theme` folder on iOS and the existing `theme` package on Android. A token is added in the
phase that first uses it.

- **iOS**: colors are Swift values with a light and a dark side. The root tint is `ink`, and the
  `AccentColor` asset goes. Type uses `@ScaledMetric` or the named text style, so it grows with Dynamic Type.
- **Android**: `HomeBarTheme` builds a fixed light and dark `ColorScheme` from the neutral tokens in place
  of the dynamic ones. The other colors come from a composition local beside it.

| Material role | Token |
|---|---|
| `background`, `surface` | `page` |
| `surfaceContainer` and its variants | `panel` |
| `primary`, `secondary` | `ink` |
| `onPrimary`, `onSecondary` | `onInk` |
| `onBackground`, `onSurface` | `ink` |
| `onSurfaceVariant` | `quietInk` |
| `outline` | `ring` |
| `secondaryContainer`, `outlineVariant` | `placeholder`, made opaque on `page` |
| `onSecondaryContainer` | `ink` |
| `error` | `warning.mark` |

**Rationale**: every Android color already comes from `MaterialTheme.colorScheme`, so phase 1 restyles all
screens from one file. Every role is set, because an unset one falls back to Material's purple.

## R5. Dark screenshots

**Decision**: a scenario gains an optional `appearance`, `light` (the default) or `dark`. Three scenarios are
added: `recipe-list-matched-dark`, `recipe-detail-matched-dark` and `ingredient-list-marked-dark`, each at
both sizes. That is 25 scenarios and 40 images per platform. The scenario file goes to version 5.

**Rationale**: both renderers fix the appearance in one place today. iOS sets `overrideUserInterfaceStyle`
to `.light` on the window and the host. Android calls `HomeBarTheme`, which follows the `night` resource
qualifier. The file name comes from `variant`, so `matched-dark` needs no new naming rule.

## R6. Columns

**Decision**: one pure function per app takes the width, the fold and whether the text size is an
accessibility one, and returns the columns on each side. The grid then uses that fixed count.

**Rationale**: SwiftUI's `.adaptive` and Compose's `GridCells.Adaptive` take only a minimum width, which can't
give two columns from 296 and three from 736. `fold-cases.json` already covers folds on both platforms. It
gains the cases with no fold and the accessibility cases, and its expected columns change.
`MessagePlacementTest` on Android and `MessagePlacementTests` on iOS read the same file for widths, which
don't change.

## R7. Placeholders that match

**Decision**: a placeholder is the real tile or card laid out with bars in place of its text, not a
separate view with fixed sizes.

**Rationale**: SC-005 allows one pixel. Sharing the layout keeps the two in step at every text size.

## R8. Clear filters on Android (#202)

**Decision**: the message takes only the space it needs, and the message and its button scroll together.

**Rationale**: the message fills the screen today, which pushes the button out of it.

## Still to check on a device

- Whether iOS 27's glass bars keep `ink` readable over a drink's header (phase 3).
- Whether SwiftUI's search field can be shown but not used while loading (phase 4). If it can't, FR-018 is
  raised with Collin instead of being settled in code.
