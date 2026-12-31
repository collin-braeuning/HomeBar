# Contract: Layout 4, the design

What each piece of the design is, the states it has and how it adapts. It names colors and sizes but
doesn't fix them. The names are those in [tokens-ios.json](../design/starting-values/tokens-ios.json) and
[tokens-android.json](../design/starting-values/tokens-android.json), which hold the values to start from.
`drink.` names are the shades in [look.md](./look.md#shades). Sizes given here are points on iOS and dp on
Android. The two platforms share the meaning on this page and draw it their own way.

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

The look's glass, filled with its color, with its garnish if it has one ([look.md](./look.md)). Used on the
recipe card and in the recipe header. The shapes are in [sheets/drinks.html](../design/sheets/drinks.html).

### Category icon

Since 026 an ingredient has a color of its own and a category has none, so the `ingredient` colors here are
replaced by [PAN-066, PAN-067 and PAN-076](../../areas/pantry.md) and [REC-076](../../areas/recipes.md).

One drawing per ingredient category, the same on both platforms, because neither platform's own icon set
covers all eight. They are pictures, not controls. It is `neutral.categoryIcon`, which is
dark in both appearances. The shapes are in the
[ingredients screens](../design/screens/ios-ingredients.html). Every other icon is the platform's own.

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
and what it finishes in `neutral.controlInk`. Suggestions sit side by side when the list's content width
(without the 16 at each edge) is at least 340. Below that, as on an iPad's list and the Android
foldable's, and at an accessibility text size, they stack as rows. Side by side, one or two are as wide as
they would be among three, and the rest of the line is empty.

### Notice

The hint to mark ingredients is a list icon and its text on `neutral.panel`. The two notices about a
bar that can't be read (REC-013, REC-014) are a warning mark and their text on `warning.fill`.

### Recipe header

The card's heart and the header's bottom edge are now REC-088 and REC-080 in the
[recipes area spec](../../areas/recipes.md).

The name, descriptor and match status in `drink.header`, with the drawing at large size on the trailing
side. The match status is a pill, `neutral.onInk` on `drink.strong`. With one pane it sits across the header's
bottom edge; beside a list it is inside the header, and so is one whose text wraps. On iOS the header is flat
and runs to the top of the screen, beside a list too. On Android it runs to the top with round bottom corners;
beside a list it is a panel with every corner round, 8 in from the top and the trailing edge. Its drawing
there sits on a scalloped shape, `drink.stem` at 22% over `drink.header`. Beside a list the header fills the recipe's pane only. It scrolls with the content, under the
platform's bar, which keeps the way back and the heart. At rest, the drawing never sits under either button, whatever
the garnish: on a phone it starts below them.

### Recipe ingredient row

| State | Fill | Mark |
|---|---|---|
| Owned | `drink.header` | Filled check in `drink.strong` |
| Not owned | `drink.card` | Empty ring in `neutral.ring` |
| Owned set not read | `drink.card` | None |

`(Optional)` is in `neutral.quietInk`. Rows are 4 apart. The row isn't a button.

### Recipe controls and steps

The unit and quantity controls are on `drink.card`, the unit at the leading edge and the quantity at the
trailing edge of the same line. The chosen unit is `neutral.onInk` on `drink.strong`. On iOS the unit control is
drawn by the app, because the system's adds its own grey to `drink.card`, and the fill slides to the unit chosen
(#244). On Android the chosen unit has a check, in the same segment shape as when it isn't chosen, and a quantity button that can be used is on
`drink.header`. They stay under the `Ingredients` heading (REC-031), though the iOS foldable draws them beside it. Each quantity button is at least 44 by 44 on iOS and 48 by 48 on Android (REC-048), so both
controls are wider or taller than the screens draw them. Each step has its number on a small shape of `drink.header`, a circle on iOS and a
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
number per row. A bar is as tall as its text's font size, centered in the full height of that line. Still,
with no shimmer. The group is one element
with the screen's loading label.

### Message

One drawing on a round shape (a circle on iOS, a scalloped one on Android), a heading
(`messageHeading`), a body (`messageBody`) and, where the screen has one, its button. It is centered and scrolls when it is taller than the screen (SHL-032).

The `Choose a drink` pane is `neutral.panel`: the whole pane on iOS, a rounded panel inside it on Android.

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
| Foldable, partly or fully open | The list beside the recipe. The hinge falls between them, or between two columns of tiles. Partly open, the title, search and filters are clear of it (on Android the search and filters are on opposite sides; on iOS both are right of it), and a full-screen message is on one side (as REC-067 does) |
| Tablet | The list beside the recipe. Ingredients four across on a 13-inch iPad in portrait and on the 1333 dp Android tablet |
| Recipe pane 600 or wider | Ingredients and steps side by side (REC-052) |
| Accessibility text size | The drawings on cards and in the recipe header go, suggestions stack, half as many ingredients to a row |
| Less motion | The iOS unit control's fill moves at once instead of sliding. No other animation is our own |
| Dark | Every token has a dark value. No layout value changes |

## Contrast

The pairs FR-022's tests check, in light and dark, for all 8 categories, every shipped drink and the colors
in the shades fixture.

| Text or mark | Behind it | Needs |
|---|---|---|
| `drink.text` | `drink.header`, `drink.card` | 4.5 |
| `drink.quietText` | `drink.header` | 4.5 |
| `drink.quietText` | `drink.card` | 4.5 |
| `drink.strong` | `drink.card` | 4.5 |
| `neutral.onInk` | `drink.strong` | 4.5 |
| `drink.strong` (outline) | `neutral.page` | 3.0 |
| `neutral.ink` | `drink.header` | 4.5 |
| `neutral.quietInk` | `drink.header`, `drink.card` | 4.5 |
| `drink.strong` (check) | `drink.header` | 3.0 |
| `neutral.ring` | `drink.card` | 3.0 |
| `neutral.ink` | `ingredient.owned`, `ingredient.notOwned` | 4.5 |
| `neutral.categoryText` | `ingredient.owned`, `ingredient.notOwned` | 4.5 |
| `neutral.ring` | `ingredient.notOwned` | 3.0 |
| `neutral.ink` | `neutral.page`, `neutral.panel`, `ingredient.suggestion` | 4.5 |
| `neutral.quietInk` | `neutral.page`, `neutral.panel`, `neutral.field` | 4.5 |
| `neutral.controlInk` | `ingredient.suggestion` | 4.5 |
| `neutral.onInk` | `neutral.ink` | 4.5 |
| `warning.text` | `warning.fill` | 4.5 |
| `warning.mark` | `warning.fill` | 3.0 |
| `warning.mark` | `neutral.page` | 4.5 |
| `neutral.categoryIcon` | `ingredient.icon` | 3.0 |
