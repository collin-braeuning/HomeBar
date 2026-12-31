# Research: Ice and Several Garnishes in a Drink's Drawing

## R1. How a look says its garnishes

- **Decision**: the key stays `garnish` and holds a list. Each item is an object with a `shape`, and a `fruit` for a
  peel or a slice: `{"shape": "peel", "fruit": "lemon"}`, `{"shape": "cherry"}`.
- **Rationale**: a new key, such as `garnishes`, would leave an old `garnish` ignored as unknown (CAT-004), so a
  half-converted drink would lose its garnish quietly. With the same key, an old string is a fault. One form for
  every item means one way to read it and one form of path when it is wrong.
- **Alternatives**: plain strings for garnishes with no fruit, which is shorter but gives two forms to read;
  `lemon-peel` style names, which need a new value for every fruit.

## R2. Two format versions, not three

- **Finding**: adding a value to the garnish list is a format change (CAT-062), so drawing the passion fruit half in
  pull request 3, as the spec first had it, would mean a version of its own.
- **Decision**: ice is format 7. The list, the fruits and `passion-fruit` are format 8 together. The spec's Delivery
  table now says so.
- **Alternatives**: one version for everything, which would make pull requests 1 and 2 one large one.

## R3. How ice is drawn

- **Finding**: the cubes in rocks, highball and mug are the same rounded square at different sizes and turns. The
  julep's ice is a mound drawn before the cup. The flute's bubbles only borrow the ice color.
- **Decision**: two shapes, a cube and a mound. Each glass lists where they go for each kind:
  - `cubes`: the cube, two or three times. Rocks, highball and mug keep today's values.
  - `large`: the same cube once, bigger.
  - `crushed`: the mound above the rim, drawn behind the glass, and in a glass that can be seen through also small
    cubes in the drink. The julep keeps today's mound and nothing else.
  - The tiki mug and julep cup can't be seen through, so their cubes and large cube are drawn behind the glass and
    show above the rim.
- **Rationale**: every drink that keeps its ice stays the same to the pixel (FR-017), and a new kind is a list of
  places, not a new glass.

- **Values**: `glasses.*.ice` in [the design](./design/drink-drawings.json), already in place. The mound is the
  julep's, narrower on every other glass so that a garnish at the end of the rim shows.

## R4. What is in front and behind

- **Decision**: a fixed rule for each shape, on every glass. `slice`, `pineapple` and `passion-fruit` are behind the
  glass. Every other garnish is in front, except celery on a glass that can't be seen through, which is behind.
  From back to front: slices (the last in the list first), the mound, the glass, ice inside it, then the other
  garnishes by shape: rims, mint, celery, peel, berries, cherry.
- **Rationale**: FR-021, FR-022 and FR-025 fix the layer by shape, so each glass's `behindGlass` list goes away. Among
  the ones in front, the larger go behind the smaller, whatever the list's order, because a mint sprig over a cherry
  hides it and a cherry over mint doesn't.

## R5. What moves when two garnishes want one place

- **Decision**: the rim has three places for garnishes in front: right, middle and left. Each shape has an order it
  tries them in, and takes the first that is free, in the list's order:

  | Shape | Tries |
  |---|---|
  | `peel`, `cherry`, `mint`, `berry` | right, left, middle |
  | `celery` | middle |

  A slice, pineapple or passion fruit half at the edge counts as taking the right place. So any slices in the list
  are placed before the garnishes in front. A rim takes no place.
- **Rationale**: it is one rule for any pair (FR-010). It puts the Old Fashioned's cherry beside its slice
  without a special case. The left place is further left than today's `cherryBesideSlice`: 27 across, not 37, on
  the rocks glass. With at most three garnishes there is always a free place, and the middle is always free for
  celery, since the others take it last.
- **Consequence**: when a slice is in the list, it keeps the edge even if a cherry is listed first, because a slice
  has only one place it can go (FR-023). So the Mojito's mint moves left for its lime slice. FR-011 says so.
- **Alternatives**: a list of positions for each pair, which FR-010 rules out.

## R6. The fan

- **Decision**: each glass lists three points for slices: the edge, then two toward the middle. The tiki mug starts
  from the mockup's. The final points are `places.edge` in [the design](./design/drink-drawings.json).
- **Measured** (2026-12-30): every accepted list of shapes on every glass, 9,108 in all, with crushed ice, drawn from
  the design's file. The design agent and a separate check here got the same numbers. Nothing passes the limits in R7.
- **Other ice**: analyze measured the same lists with every kind of ice. No ice and cubes keep every garnish above an
  eighth. The large cube left as little as 8% on the julep cup and tiki mug, so it is now 42 wide on both, 4 lower on
  the julep cup and 1 lower on the tiki mug. The least with it is 14%.

  | | Least of any garnish that shows |
  |---|---|
  | The shipped drinks | 47%, the Sherry Cobbler's lemon. Next is the IBA Tiki at 53% |
  | Any accepted list | 13%, a passion fruit half behind a pineapple slice and berries, on a flute |

- **Limits**: 40% for the shipped drinks and an eighth for the rest. They stand in for "recognizable" (FR-011), so a
  test can fail. Collin looks at the sheet in pull request 3 as well.
- **Alternatives**: refuse the crowded lists, which would need a rule for each pair on each glass (FR-010).

## R7. Room at the side

- **Finding**: centered 6 in from the rim's end, a round slice reaches 130 on the rocks and martini glasses, 128 on
  the cocktail and 124 on the goblet, on a grid 120 wide.
- **Decision**: a drawing may pass its right side by up to 12 units, as a leaf may pass its top by 5 (021, A26). The
  pineapple is sized to stay within it. The layout doesn't move, so no drink shifts on its card.
- **What has room for 12 units**:

  | Where | Room | Needs |
  |---|---|---|
  | iOS card, phone and beside a recipe | 8.5 and 6.4 pt | 7.5 and 5.7 pt |
  | iOS header, phone and beside the list | 16 pt | 15 and 14.2 pt |
  | iOS header, wide | 16 pt | 24 pt: **8 pt more at the trailing side** |
  | Android card | 19 dp | 5.4 dp |
  | Android header | at least 30 dp | at most 16 dp |

  iOS's canvas clips, so it also grows by 12 units at the right, as it already does at the top.
- **Alternatives**: narrower glasses, which would change every drink in them; smaller slices, which FR-023 limits.

## R8. Fruit colors

- **Finding**: the orange peel (`#FF9F1C`) isn't the color of the orange slice's rind (`#FF8A1C`). Lemon uses one
  color for both.
- **Decision**: a fruit has three colors: peel, rind and flesh. Lemon, lime and orange keep today's, so nothing
  changes (FR-017). A lime's peel is its rind color. Grapefruit is `#F2776B`, `#F59C76` and `#E64E5E`.
- Every fixed color is in `colors` and `fruits` in [the design](./design/drink-drawings.json). Two
  gain a color for dark: the passion fruit's skin (`#5B2A5E`, and `#9A5C9E`) and the berries (`#8E2456`, and `#C2407F`).
  On the Bramble's dark header the berries go from 1.3 to 1 to 2.2 to 1, and keep 2 to 1 against its ice.
- A pineapple slice and a passion fruit half are one shape each, scaled by the glass's radius for it
  (`from.pineappleRadius` and `from.passionFruitRadius`). The turns of the seeds don't scale.

## R9. Celery

- **Decision**: each glass gives the stalk's foot, on the bottom of its inside, and its lean. The length comes from
  those and the rim, so the leaves always stand above it. In a bowl, the foot is at the bowl's lowest point.
- **Values**: `sized.celery` and `places.celery` in [the design](./design/drink-drawings.json), used as drawn. They
  take the place of 025's rule for celery, because the leaves are smaller on the narrow and shallow glasses.

## R10. Other places that draw a look

- The prompt beside the recipe list draws three drinks with looks written in code: an orange peel, a lemon peel and
  the Old Fashioned's `orange-cherry`. They move to the new form in pull request 2 and change with FR-023 and FR-025
  in pull request 3, so the images of an empty recipe pane change too.
- Previews and tests on both platforms name garnishes in code. The compiler finds them.

## R11. Android's heart and header

- **Finding**: the card has its own heart, `CardHeart`, only because of the box. The recipe screen's `FavoriteButton`
  is already an outline that fills with the drink's strong shade, in a 48 dp target.
- **Decision**: the card uses `FavoriteButton`, and `CardHeart` and its two sizes go. The one-pane header becomes a
  plain rectangle, and its corner size goes.
- The heart is `strong` on `card`, a pair the contrast tests already cover at 4.5 to 1.
