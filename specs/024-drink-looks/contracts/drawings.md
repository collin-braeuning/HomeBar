# Contract: placing the pieces of a drawing

How both apps put a look together, and what that needs from the drawings file of #247. All numbers are on the 120 by
150 grid.

## What 024 changes in the drawings file

[025's contract](../../025-shared-drawings/contracts/drawings-file.md) is the file's format. 024 changes the source,
`specs/data/drawings.json`, and runs `make drawings`. Each of the three pull requests changes
what the file means, so each takes the next `drawingsVersion` (DRW-002): 2, 3, then 4. The third does because each
glass loses its `behind` list, which both apps read.

1. A glass's shapes hold no ice, so ice can be left out. The flute's bubbles stay with the glass, still painted in the
   ice color.
2. Each glass can hold: whether it can be seen through, its rim, a list of places for each kind of ice, three points
   and a radius for slices, its celery as drawn, and a right, middle and left place for each other garnish.
3. Each garnish shape is drawn once, around its own point, with colors by role, so a peel or slice takes its fruit's.
4. A fruit is a name with a peel, a rind and a flesh color.
5. A check that every glass has a place for every kind of ice and every garnish.

Pull request 2 keeps today's positions, today's pineapple and each glass's list of what is behind it, so that nothing
changes. The order and positions below are what pull request 3 ends with.

## Order, from back to front

1. Slices, pineapple and passion fruit half, the last in the list first
2. Celery, on a glass that can't be seen through
3. Ice above the rim
4. The glass, with its drink
5. Ice inside a glass that can be seen through
6. The other garnishes by shape, whatever the list's order: rims, mint, celery, peel, berries, cherry

## Where each garnish goes

1. **At the edge**: `slice`, `pineapple` and `passion-fruit` take the glass's three slice points, in the list's order.
   The first is level with the rim, 6 in from its right end (FR-023).
2. **On the rim**: a salt or sugar rim covers it and takes no place.
3. **In front**: the others, in the list's order, each take the first free place they try. If anything is at the edge,
   the right place is taken.

| Shape | Tries |
|---|---|
| `peel`, `cherry`, `mint`, `berry` | right, left, middle |
| `celery` | middle |

A garnish alone sits where it does today, except where the spec moves it. A cherry's and mint's places on the rocks,
highball, wine, goblet, mug and hurricane glasses are lower, so that they sit in the drink (FR-025), and on the rocks
glass the cherry's left place is 9 further left than today's `cherryBesideSlice`.

The final shapes, places, sizes and colors are in [drink-drawings.json](../design/drink-drawings.json), and
[its README](../design/README.md) says what each key is. It is a record of the design: the apps read only the drawings
file. After pull request 3, change the drawings file, not this one.

## Limits a test checks

- Every garnish touches its glass and reaches its rim.
- Nothing passes the grid's left side or bottom. The top gives way by 5 and the right side by 12.
- Of what the glass leaves visible of each garnish, the other garnishes and the ice leave clear at least 40% in every
  shipped drink, and at least an eighth in any other accepted list on any glass, with each of the four kinds of ice.
- A celery stalk's foot is on the bottom of the glass's inside, or in the martini glass where it is first as wide as the
  stalk. Its top is above the rim.

## The shared cases

`specs/contracts/fixtures/garnish-cases.json` lists a glass and a list of garnishes, with each piece's place (`edge 1`
to `edge 3`, `right`, `middle`, `left` or `rim`) and layer (`behind` or `front`), in drawing order. Both apps must
match every case. Pull request 2 adds it with the places, and pull request 3 adds the layers.

It has each garnish alone, each pair of shapes that compete for a place, three slices, three peels,
celery on the tiki mug, and every list a shipped drink has.
