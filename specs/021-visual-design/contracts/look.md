# Contract: a drink's look

What a recipe says about how its drink is drawn. The bundled catalog is the first to use it. A person's
own recipes (017) can use the same three fields, so its editor would offer these same lists.

This is the record of 021's design. How a glass and a garnish are drawn and fit together now is in the
[drawings area](../../areas/drawings.md) (DRW-005 to DRW-008 and DRW-011), and their values in `specs/data/drawings.json`.
A look can also say its ice ([CAT-069](../../areas/catalog-format.md#looks)).

## Fields

| Field | Required | Value |
|---|---|---|
| `glass` | Yes | One of the glasses below |
| `garnish` | No | One of the garnishes below. Absent means none |
| `color` | Yes | The color of the drink in the glass: `#` and six hex digits |

```json
"look": { "glass": "rocks", "garnish": "orange", "color": "#RRGGBB" }
```

A recipe with no `look` shows the default look: a cocktail glass, no garnish and one neutral color that
both apps share.

## Glasses

`cocktail`, `martini`, `rocks`, `highball`, `flute`, `wine`, `goblet`, `mug`, `julep`, `hurricane`, `tiki`

A shipped drink has the glass its steps name, or the nearest one here. The list also covers the drinks on
the IBA's current list that HomeBar doesn't ship.

## Garnishes

A garnish is here only if it shows from the side: it sticks out of the glass or sits on its rim. One that
floats, sinks or is grated on top, such as nutmeg, coffee beans or bitters, isn't drawn. The recipe's
ingredients and steps still name it.

| Value | Drawn as |
|---|---|
| `lemon-peel`, `orange-peel` | A curl. For a recipe that says peel, zest or twist |
| `lemon`, `lime`, `orange` | A slice. For a slice, half slice or wedge |
| `cherry` | A cherry |
| `orange-cherry` | An orange slice and a cherry |
| `pineapple` | A pineapple wedge |
| `berry` | Berries |
| `mint` | Mint leaves |
| `celery` | A celery stalk |
| `salt-rim`, `sugar-rim` | A coated rim |

A drink with several garnishes shows one entry. A drink whose garnish isn't here has none.

Adding a glass or a garnish is a change to the catalog format, because an app that doesn't know the value
can't draw it. A person picks from these lists and can't add to them. Changing a drink's color is only a catalog edit.

## How they fit together

A drawing is the glass with the garnish in front of or behind it. There are 11 glass drawings and 13
garnishes, and no drawing or code for any one pair.

- **A glass** brings its shape and its placement values: its rim, and where each kind of garnish sits.
- **A garnish** brings one shape. Lemon, lime and orange share a slice and a curl, in their own colors.
  `orange-cherry` is the slice and the cherry together. A salt or sugar rim is a band as wide as the glass's rim.
- **A new glass** needs a shape and its placement values, and then takes every garnish. **A new garnish** needs a
  shape and its place on each glass.

The values to start from are under `placement` in
[drawings.json](../design/starting-values/drawings.json), and
[sheets/garnishes.html](../design/sheets/garnishes.html) shows every pair they make.

## Shades

A recipe stores one color. Each app works the rest out from it, by one rule both share:

| Shade | Used for |
|---|---|
| `card` | The card, and a missing ingredient's row |
| `header` | The recipe header, the shape behind the drawing on a card, and an owned ingredient's row |
| `text`, `quietText` | Text on either of those |
| `strong` | The near-miss text, the match status, checks, the filled heart and the selected outline |
| `ice`, `stem` | The drawing's ice and stem |

- The first five have a value for light and one for dark. The liquid, `ice` and `stem` are the same in both.
- The shades of any color, black, white and grey included, meet the contrast in
  [design.md](./design.md#contrast). That is what lets a person pick any color later.
- Both platforms get the same shades from the same color. A shared fixture lists colors and their shades.
- The glass is white in light. In dark it is opaque: white at 46% mixed over the dark `header` shade, so a
  garnish behind the glass doesn't show through. Each sRGB channel is `header + 0.46 × (255 − header)`,
  rounded to the nearest whole value: a header of `#000000` gives `#757575`, and `#402010` gives `#98877E`.
  The same color is used wherever the drawing sits, and for every part of the drawing painted as glass.
- A garnish has its own colors, whatever the drink.

The rule and its fixture are in [shades.md](./shades.md). [sheets/rules.html](../design/sheets/rules.html) shows
what the shades aim for.
