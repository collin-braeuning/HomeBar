# HomeBar recipe filter sheet: finished design

For issue #150, from `specs/015-recipe-list-filters/design-brief.md`. Colors are hex values. Sizes are points on iOS and dp on Android, at the default text size.

## What Collin decided

- The sheet is "Color tiles": liquors as colored tiles, with the Show button at the bottom.
- The ingredient list is the one from "Pills": colored tiles, two to a row, in one A to Z list.
- No "Match any" or "Match all". Nothing chosen already means every drink.
- No row above the Show button that lists what is chosen.
- A chosen tile is a slightly darker version of its own color, not black. This replaces the brief's "filled with the text color" for liquors. The Filter button and the Favorites switch have no color of their own, so they still fill with the text color.
- Tequila and Mezcal are two liquors, not one. The liquors will probably come from the catalog's own categories, so the grid takes any number of them.

**For the spec:** the kinds table needs Tequila (Tequila blanco, Tequila reposado: 6 drinks) and Mezcal (Mezcal: 2 drinks) in place of Tequila and mezcal (8). That makes ten kinds. No drink uses both.

## The six questions

1. **Ingredient layout:** two to a row on a phone, one at accessibility text sizes. Long names wrap to two lines and the row grows. None of the 134 needs a third.
2. **Grouping:** one A to Z list, with no category headings.
3. **Liquors:** small color tiles with a bottle, four to a row on a phone.
4. **Gin twice:** the liquor tile has a bottle and the ingredient tile has a ring. Both have their own heading. Spoken, the tile is "Gin, liquor" and the ingredient is "Gin, ingredient".
5. **Either or both:** the sheet doesn't say. The number in the Show button goes up with another liquor and down with another ingredient.
6. **Hidden choices:** the sheet doesn't list them. A choice scrolled away or hidden by the search still counts in the Show button's number, and Clear all is there for starting over.

## Files

`images/iphone-ipad/` and `images/android/` hold every screen at twice its size. Names ending in `-dark` are the dark version.

| Screen in the brief | Image |
|---|---|
| 1. List, no filters | `list-off` |
| 2. List, filters on | `list-on`, and `list-none` for no matches |
| 3. Sheet just opened | `open` |
| 4. Whiskey, Gin and Lemon juice | `chosen` |
| 5. Scrolled to the ingredients | `scrolled` |
| 6. Search | `search`, `search-none` |
| 7. Very large text | `large-top`, `large-list` (iOS at its largest size, Android at a font scale of 2) |
| 8. Wide | `ipad-list`, `ipad-sheet`, `duo-list`, `duo-sheet`, `duo-sheet-folded`, `tablet-list`, `tablet-sheet`, `fold-list`, `fold-sheet` |
| States | `states` (light and dark side by side) |

The iPhone images use Inter in place of SF Pro, so letter widths differ slightly. Build with SF Pro. The status bar, keyboard and the recipe beside the list are only there for context.

## Recipe list

| Part | iOS | Android |
|---|---|---|
| Filter button, off | Glass capsule, 44 tall, where Favorites was. Lines icon and "Filter", 17/22 semibold | Tonal, 40 tall in a 48 target, corner 20. 14/20, 600 |
| Filter button, on | Filled with the text color, plus the count in a 26 circle | The same, corner 12, count in a 22 circle |
| Search field | 44 tall, under the title | 56 tall, under the title row |
| Count line | 50 tall, 15/20, pinned under the search field | 50 tall, 14/20, pinned under the search field |

- The count is every liquor and every ingredient chosen, plus one for Favorites. Search text isn't in it.
- Spoken: "Filter, 3 on".
- On the iPad and the foldables the list's title moves to the leading edge, because "Filter 3" is wider than "Favorites" was.

## Sheet on a phone

Top to bottom, with 16 at each side:

| Part | iOS | Android |
|---|---|---|
| Sheet | Native sheet, large | Material 3 bottom sheet, fully expanded, corner 28, drag handle |
| Top row | Cancel, "Filters", Clear all. Buttons 44 tall, 17/22 | The same as text buttons, 48 tall, 14/20. Title 18/24, 700 |
| Favorites | 52 tall, corner 20, panel color, 17/22 semibold | 56 tall, corner 20, 16/24, 700 |
| Gap | 20 | 20 |
| Headings | 20/25 bold, 10 above the tiles | 18/24, 700, 11 above the tiles |
| Liquor tile | 86.5 by 76, corner 20, 8 apart. Bottle square 28. Name 15/18 semibold | 88.75 by 80, corner 20, 8 apart. Scalloped bottle 35. Name 14/18, 700 |
| Gap | 24 | 24 |
| Ingredient search | 44 tall. Pinned under the top row once the list scrolls | 56 tall. The same |
| Ingredient tile | 181 by 56 or taller, corner 20, 8 apart. Name 16/20 semibold, 14 in. Ring 24, 12 from the edge | 185.5 by 56 or taller, the same. Name 16/22, 700 |
| Show button | 50 tall, corner 25, 17/22 bold | 56 tall, corner 28, 16/24, 700 |

- With nothing chosen, "Clear all" is quiet.
- With the keyboard up, the Show button sits on top of it.
- Nothing found: "No matches" and "No ingredients match the current search." The second line is new copy, close to the Ingredients screen's.

## Columns

Both grids go by the width they are given, never by the device.

- **Liquors:** as many as fit at 84 or wider with 8 between, and five at most. That is four on a phone and five on the iPad.
- **Ingredients:** as many as fit at 170 or wider with 8 between. That is two on a phone and three on the iPad.
- **Accessibility text sizes:** ingredients one to a row. Liquors one to a row on iOS and two on Android. If a name doesn't fit beside its ring, the ring goes above it. If one word is still wider than the tile, as "Worcestershire" is at the largest iOS size, the name shrinks until it fits.

## Tablets and foldables

| | Layout |
|---|---|
| iPad | A centered sheet, 704 by 1008 on the 13-inch, 24 inside. The same order as the phone |
| iPhone Duo open, Android foldable open, Android tablet | Two sides. Favorites and Liquors on the leading side. Ingredients, their search and the Show button on the trailing side |

- Use two sides when the sheet is 800 or wider, or when a hinge crosses it.
- The space between the sides is 24. Where a hinge crosses, it is the hinge, as in SHL-026. Nothing sits across it: the title is on the leading side there.
- The Android tablet's sheet is 960 wide and centered. Material's own limit is 640, so this one has to be set.
- On the iPhone Duo the sheet's content stays clear of the time and camera at the trailing edge.

## Colors

The page, panel, field, text, quiet text and ring colors are the brief's table. One more grey is needed:

| | iOS light | iOS dark | Android light | Android dark |
|---|---|---|---|---|
| Line above the Show button | #E3E3E8 | #2C2C31 | #E3E3E8 | #2C2C31 |

Tiles take the app's own shades of a color (CAT-066):

| Tile | Unselected | Selected |
|---|---|---|
| Liquor | `header` shade, text color on it | The new `selected` shade, text color on it, and a check filled with the text color at the top trailing corner |
| Ingredient | `card` shade and an empty ring | `header` shade and a ring filled with the text color, with a check |

`selected` is one more shade worked out by the CAT-066 rule: lightness 76 with a chroma limit of 50 in light, and 38 with 50 in dark. In dark, where a tile starts out dark, the chosen one is a step lighter, as chosen ingredients already are.

The bottle sits on the liquor's own color. On a chosen tile in light it sits on the unselected tile's color, because its own would disappear into the tile.

| Liquor | Color | Tile, light | Chosen, light | Tile, dark | Chosen, dark | Drinks |
|---|---|---|---|---|---|---|
| Absinthe | #C3E455 | #D7E3A0 | #B0C565 | #354307 | #4B6101 | 6 |
| Brandy | #FF9E74 | #FFD4C2 | #FFA67F | #652E16 | #93411D | 16 |
| Cachaça | #4DC3E6 | #A4E7FF | #55C9EC | #024454 | #016278 | 2 |
| Dark rum | #EB8E68 | #FFD4C3 | #FFA681 | #652D17 | #924221 | 11 |
| Gin | #45C1DE | #9AE9FF | #51CAE7 | #024451 | #016274 | 27 |
| Light rum | #5BBDEB | #B4E3FF | #66C6F5 | #01435A | #046180 | 15 |
| Mezcal | #90A8EA | #D3DCFF | #A2BAFD | #193D72 | #3A5993 | 2 |
| Tequila | #F7D06A | #F7DA9A | #DAB85D | #4C3C01 | #6E5700 | 6 |
| Vodka | #78B4FA | #CADEFF | #8CBFFE | #02406B | #005D98 | 14 |
| Whiskey | #FFA24A | #FFD5B4 | #F7AB68 | #5C340B | #874A07 | 14 |

Each liquor borrows one ingredient's color: its namesake, White rum for Light rum, Tequila reposado for Tequila, and Bourbon for Whiskey.

**Pressed:** the text color at 10% over the fill, or 16% of the opposite color over a control filled with the text color. On Android that is Material's ripple at those strengths. Nothing changes size.

## Checked

- Text contrast is 4.71:1 or better, and checks, rings and icons 3.26:1 or better, in both apps, light and dark, pressed too, for all 134 ingredient colors.
- Every button is at least 44 by 44 on iOS and 48 by 48 on Android.
- The counts are from the catalog on this branch: 105 recipes, 134 ingredients, 19 drinks for Whiskey or Gin with Lemon juice, 8 ingredients for "rum".
- Not checked: nothing has been built or run on a device.

## Worth knowing before building

- **Dark iPhone:** the list and the sheet are both #000000 in the brief's table, so the sheet's top edge doesn't show on a phone. The rule is kept here. Apple's own sheets use a dark grey there.
- **A chosen ingredient looks like an owned one:** it is the same ring and fill as the Ingredients screen. The sheet has no category line or icon on its tiles, which is the only difference.
