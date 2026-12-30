# Research: Color Each Ingredient Like the Real Thing

## R1. Where the color is kept

- **Decision**: an optional `color` on each ingredient in the catalog, from `specs/data/iba/ingredient-map.json`.
- **Rationale**: it is a fact about the ingredient, as `look.color` is about a drink. A new ingredient then needs no app
  code, and both apps get the same value.
- **Consequence**: a new format version (CAT-007). 024 takes 7 and 8, so this is 9.
- **Alternatives**: a table by id in each app, which is written twice; the drawings file, which is about drinks and has
  no ingredients.

## R2. Shades

- **Decision**: use the shades both apps already work out for a drink (CAT-066): `header` for owned, `card` for not
  owned and for a suggestion, and `strong` for a picture with no shape in dark.
- **Rationale**: the recipe screen already shows owned and not-owned ingredients in `header` and `card` (REC-084). No
  new shade means no new rule, fixture or number. Every pair passes (spec, *Design*).
- **Effect**: today's hand-picked fills are close to these. Owned tiles get a little more vivid, and not-owned tiles in
  dark get darker, from a lightness of about 20 to 9.
- **Alternatives**: new shades tuned to today's fills. They would add four numbers to keep in step for a small
  difference.

## R3. The picture on its shape

- **Decision**: the shape is the true color. The picture is `#17171B` or white, whichever has more contrast.
- **Rationale**: today's picture is always near-black, which can't be seen on coffee or cassis. Of near-black and white,
  one always has more than 4 to 1 on any color.
- **Alternatives**: limit how dark a shape can be. Coffee would turn tan, which is what the feature sets out to fix.

## R4. No color, or a bad one

- **Decision**: absent means the grey `#ABABB0`; anything else that isn't a color is a fault.
- **Rationale**: it is how a missing look and a bad `look.color` already work (CAT-063, CAT-064).

## R5. Lemon, lime and orange

- **Decision**: `make verify-drawings` also compares these three with the slices' rind colors in
  `specs/data/drawings.json`.
- **Rationale**: a lemon on the list and on a glass should match, and a check is cheaper than sharing one value between
  two files. Their juices are paler and have colors of their own.
