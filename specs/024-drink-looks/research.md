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
  | `celery` | middle, left, right |

  A slice, pineapple or passion fruit half at the edge counts as taking the right place. So any slices in the list
  are placed before the garnishes in front. A rim takes no place.
- **Rationale**: it is one rule for any pair (FR-010). It gives the Old Fashioned the cherry position it has today,
  `cherryBesideSlice`, without a special case. With at most three garnishes there is always a free place.
- **Consequence**: when a slice is in the list, it keeps the edge even if a cherry is listed first, because a slice
  has only one place it can go (FR-023). So the Mojito's mint moves left for its lime slice. FR-011 says so.
- **Alternatives**: a list of positions for each pair, which FR-010 rules out.

## R6. The fan

- **Decision**: each glass lists three points for slices: the edge, then two toward the middle. The tiki mug starts
  from the mockup's: (90, 36), (65, 24) and (40, 28), with a radius of 22.
- **Trial** (2026-12-30): every accepted list of shapes on every glass, 9,108 in all, with crushed ice, drawn from
  today's shapes and measured. It gave [places.json](./design/places.json), the places to start from. Nothing passes
  the limits in R7.

  | | Least of any garnish that shows |
  |---|---|
  | The shipped drinks | About half (the Bloody Mary's lemon and the Tiki's slices) |
  | Any two garnishes | 23%, celery with a passion fruit half on a flute |
  | Any three | 15%, a cherry, mint and celery in a julep cup |

  96% of all lists show at least a third of every garnish. The rest are mostly three large garnishes on a flute, a
  wine glass or a julep cup, and no shipped drink is one of them.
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
  changes (FR-017). A lime's peel is its rind color. Grapefruit starts from `#F2916B`, `#F6A77F` and `#F0705F`.
- The passion fruit half starts from the mockup's colors: skin `#5B2A5E`, pith `#F3E3D3`, pulp `#F5B52E` and seeds
  `#33241F`. The pineapple's are rind `#6E7B2E` and `#B9802A`, flesh `#FFD23F`, lines `#DDA21A` and core `#FFF0A8`.
  All can be tuned when they are seen in the app.

## R9. Celery

- **Decision**: each glass gives the stalk's foot, on the bottom of its inside, and its lean. The length comes from
  those and the rim, so the leaves always stand above it. In a bowl, the foot is at the bowl's lowest point.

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
