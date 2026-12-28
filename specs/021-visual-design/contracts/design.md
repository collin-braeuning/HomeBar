# Contract: Layout 4, the design

What each piece of the design is, the states it has and how it adapts. Values live in
[tokens-ios.json](./tokens-ios.json) and [tokens-android.json](./tokens-android.json), and names below are
theirs. `drink.` names are the keys of a drink's `light` and `dark` in [looks.json](./looks.json), where every
drink has its own hex values. The two platforms share the meaning on this page and draw it their own way. Sizes are points on
iOS and dp on Android.

## Rules

- **Color**: the page is plain. Color belongs to a drink or to an ingredient category, and appears on that
  thing: its card, its header, its rows, its tile. Beyond those, only
  message drawings and the `warning` colors have any, and a warning always has its mark.
- **Ink**: a control that is on is filled with `ink`, with its label in `onInk`. That is the same rule for
  every filter on both platforms.
- **Type**: the platform's own typeface, SF Pro or Roboto. Each role in the token files names the system
  text style it scales with.
- **Space**: 16 at the screen's edges, 8 between tiles, 14 inside a card, 24 between two columns.
- **Corners**: one radius per component, the same in every state.
- **Drawings**: flat shapes, no gradients, shadows or textures. They are decoration, so assistive
  technology skips them.
- **Platform**: iOS uses its own glass bars, controls and symbols. Android uses Material 3's, with
  scalloped shapes behind its icons and a header with rounded bottom corners. Neither borrows the other's.

## Components

Each is defined once per platform, with a preview of every state in light and dark.

### Drink drawing

One of 9 glasses, filled with the drink's `art.liquid`, with one of 10 garnishes or none, all in
[looks.json](./looks.json). Used on the recipe card and in the recipe header.

### Recipe card

| Part | Token | Notes |
|---|---|---|
| Background | `drink.card` | iOS adds a side block in `drink.header` for the drawing; Android puts the drawing on a scalloped shape in `drink.header` |
| Name | `drink.text`, `cardTitle` | iPad and foldable list: `cardTitlePane` on iOS |
| Descriptor | `drink.quietText`, `cardDescriptor` | |
| Near-miss text | `drink.strong`, `cardNeeds` | Only when the drink is a near miss (REC-019) |
| Ingredients | `drink.text`, `cardLine` | One to a line, amount first |
| Heart | An outline in `drink.text`. A favorite is filled in `drink.strong`; Android also fills the button behind it | Its own 44 or 48 target (REC-022) |

| State | What changes |
|---|---|
| Default | |
| Selected, beside a recipe | A 3-wide outline in `drink.strong`, and the selected trait (REC-070) |
| Pressed | The platform's own press feedback |
| Accessibility text size | The drawing goes; the words take the full width |

### Buy suggestion

A tile in its category's `ingredient.suggestion` fill, with the category icon, the name in `neutral.ink`
and what it finishes in `neutral.controlInk`. Suggestions sit side by side. On an iPad's list, and at an
accessibility text size, they stack as rows.

### Notice

The hint to mark ingredients is a list icon and its text on `neutral.panel`. The two notices about a
bar that can't be read (REC-013, REC-014) are a warning mark and their text on `warning.fill`.

### Recipe header

The name, descriptor and match status in `drink.header`, with the drawing at large size on the trailing
side. The match status is a pill, `neutral.onInk` on `drink.strong`; on a phone it sits across the header's
bottom edge. On iOS the header is flat and runs to the top of the screen; on Android its bottom corners
are round. Beside a list it fills the recipe's pane only. It scrolls with the content, under the
platform's bar, which keeps the way back and the heart.

### Recipe ingredient row

| State | Fill | Mark |
|---|---|---|
| Owned | `drink.ownedRow` | Filled check in `drink.strong` |
| Not owned | `drink.card` | Empty ring in `neutral.ring` |
| Owned set not read | `drink.card` | None |

`(Optional)` is in `neutral.quietInk`. Rows are 4 apart. The row isn't a button.

### Recipe controls and steps

The unit and quantity controls are the platform's own, on `drink.card` with the choice marked in the
drink's colors. Each step has its number on a small shape of `drink.header`, a circle on iOS and a
scalloped one on Android.

### Ingredient tile

| State | Fill | Mark |
|---|---|---|
| Owned | `ingredient.owned` | Filled check in `neutral.ink` |
| Not owned | `ingredient.notOwned` | Empty ring in `neutral.ring` |

The category's icon sits on `ingredient.icon`: a rounded square on iOS, a scalloped shape on Android. The
name is in `neutral.ink`, the category in `neutral.categoryText`. The whole tile is the button. On an
iPhone it is 181 by 94, on the Android phone 185.5 by 102; a wrapped name makes its whole row taller.

### Filters and search

| Control | Off | On |
|---|---|---|
| Favorites | Glass on iOS, a tonal button on Android | Filled with `ink` |
| Category and owned only, iOS | An icon on glass | The icon in `onInk` on a circle of `ink` |
| Category and owned only, Android | An outlined chip | Filled with `ink`, with a check |
| Search | `neutral.field` | The same, with the clear button |

### Placeholder

`neutral.placeholder` shapes that match the component they stand for: same size, corners, position and
number per row, with bars as tall as the lines of text. Still, with no shimmer. The group is one element
with the screen's loading label.

### Message

One drawing on a round shape (a circle on iOS, a scalloped one on Android), a heading
(`messageHeading`), a body (`messageBody`) and, where the screen has one, its button. It is centered and scrolls when it is taller than the screen (SHL-032).

| Message | Drawing |
|---|---|
| Empty catalog | A glass for recipes, a bottle for ingredients |
| Error | A cracked glass with the warning mark |
| No matches | A magnifying glass, with `Clear filters` under the text |
| Empty bar | A nearly empty glass, with `Clear filters` under the text |
| No favorites | A heart |
| Choose a drink | Three drinks, in the recipe's pane |

## How it adapts

| Case | What happens |
|---|---|
| Phone | One column of cards, two of ingredients |
| Foldable, partly or fully open | The list beside the recipe. The hinge falls between them, or between two columns of tiles |
| Tablet | The list beside the recipe. Ingredients four across on a 13-inch iPad in portrait and on the 1333 dp Android tablet |
| Recipe pane 600 or wider | Ingredients and steps side by side (REC-052) |
| Accessibility text size | Card drawings go, the header's drawing moves below the text or goes, suggestions stack, half as many ingredients to a row |
| Less motion | No animation of our own exists to turn off |
| Dark | Every token has a dark value. No layout value changes |

## Contrast

The pairs FR-022's tests check. Ratios are the lowest over all 90 drinks or all 8 categories, on
either platform.

| Text or mark | Behind it | Needs | Light | Dark |
|---|---|---|---|---|
| `drink.text` | `drink.header` | 4.5 | 11.7 | 7.5 |
| `drink.quietText` | `drink.header` | 4.5 | 6.2 | 5.1 |
| `drink.quietText` | `drink.card` | 4.5 | 7.8 | 8.8 |
| `drink.strong` | `drink.card` | 4.5 | 4.8 | 8.0 |
| `neutral.onInk` | `drink.strong` | 4.5 | 5.4 | 8.3 |
| `drink.strong` (outline) | `neutral.page` | 3.0 | 5.4 | 8.5 |
| `neutral.ink` | `drink.ownedRow` | 4.5 | 12.9 | 9.5 |
| `neutral.quietInk` | `drink.ownedRow`, `drink.card` | 4.5 | 5.1 | 4.8 |
| `drink.strong` (check) | `drink.ownedRow` | 3.0 | 4.2 | 6.1 |
| `neutral.ring` | `drink.card` | 3.0 | 3.9 | 5.3 |
| `neutral.ink` | `ingredient.owned`, `ingredient.notOwned` | 4.5 | 11.5 | 5.6 |
| `neutral.categoryText` | `ingredient.owned`, `ingredient.notOwned` | 4.5 | 7.6 | 5.2 |
| `neutral.ring` | `ingredient.notOwned` | 3.0 | 3.8 | 3.9 |
| `neutral.quietInk` | `neutral.page` | 4.5 | 6.7 | 7.9 |
| `neutral.controlInk` | `ingredient.suggestion` | 4.5 | 7.7 | 6.0 |
| `neutral.onInk` | `neutral.ink` | 4.5 | 17.2 | 15.4 |
| `warning.text` | `warning.fill` | 4.5 | 15.4 | 14.5 |
| `warning.mark` | `warning.fill` | 3.0 | 4.8 | 8.0 |
