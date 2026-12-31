# Drawings

**Area**: `drawings` · **Rule prefix**: `DRW`
**Covers**: The file both apps draw a drink's glass, ice and garnish from: where it comes from, its version, what a shape and a paint are, what a glass, its ice and a garnish hold, what an app does when it can't read the file, and `make verify-drawings`.
**Last checked against the code**: 2026-12-30, on both platforms

This document says what the app does now and is the source of truth for this area (constitution,
Principle I). The feature folders it names explain why a rule changed: [025](../025-shared-drawings/)
moved the glasses and garnishes into one file, and [021](../021-visual-design/) designed them.

## Scope

In: the drawings file, how each app reads it, and its check.

Elsewhere:

- Which glasses and garnishes a recipe can name, and the shades of a drink's color:
  [catalog-format](./catalog-format.md) (CAT-061 to CAT-068).
- Where a drink is shown: [recipes](./recipes.md) and [pantry](./pantry.md).
- The shared load that reports a failure: [app-shell](./app-shell.md#the-shared-catalog-load).

## Rules

### The file

- **DRW-001** The glasses' and garnishes' shapes, places and fixed colors are in one source,
  `specs/data/drawings.json`, edited by hand. `make drawings` makes the file each app ships from it, `ios/HomeBar/Resources/drawings.json` and
  `android/app/src/main/assets/drawings.json`. The two are byte-identical, and making them again
  gives the same bytes. No shape, place or fixed color of a glass or a garnish is in either app's
  code. *(changed in 025)*
- **DRW-002** The file has a `drawingsVersion`, now 4. An app MUST refuse a file with no version or
  one it doesn't know (DRW-009). A change to what the file means takes the next version, in both
  apps, in one pull request; a changed shape, place or color does not. *(changed in 024)*
- **DRW-003** Every number is on a grid 120 wide and 150 high, with (0, 0) at the top left. A shape is
  exactly one of these, and has a `paint` (DRW-004): *(changed in 025)*

  | Key | Value |
  |---|---|
  | `path` | SVG path data with the commands M, L, H, V, C, S, A and Z, in either case. It starts with a move, and an arc's two radii are the same |
  | `rect` | `[x, y, width, height]` |
  | `circle` | `[x, y, radius]` |

  It may also have:

  | Key | Means | If absent |
  |---|---|---|
  | `corner` | A rectangle's corner radius | Square corners |
  | `turn` | Degrees clockwise a rectangle is turned, about its own center or about `about` | Not turned |
  | `about` | The point `turn` goes around, `[x, y]` | The rectangle's center |
  | `stroke` | The shape is an outline this wide | Filled |
  | `round` | The outline's ends are round | Flat |

- **DRW-004** A paint is a role or a color. *(changed in 025)*
  - Roles: `glass` is white, or in dark the mix the app works out over the drink's dark header shade;
    `liquid`, `ice` and `stem` are the drink's color and the two shades the drawing takes from it
    (CAT-066).
  - `peel`, `rind` and `flesh`, in a peel's or a slice's shape, are the garnish's fruit's colors.
  - Any other paint is a name in the file's `colors`.

  The file's `fruits` has each fruit of CAT-062 and no other, with its `peel`, `rind` and `flesh`. A
  color, there or in `colors`, is `#` and six hex digits, or a `light` and a `dark` one. So every
  lemon matches, and a new fruit needs only its name and colors. *(changed in 024)*
- **DRW-005** The file has each of the 11 glasses of CAT-062 and no other. Each has:
  *(changed in 024)*
  - `shapes`, the glass and its drink with no ice, drawn in the file's order. A flute's bubbles are
    among them;
  - `ice`, one entry for each of `cubes`, `large` and `crushed` (CAT-069) and no other: the shapes
    `above`, drawn before the glass's, and the shapes `inside`, drawn after them. Each entry has at
    least one shape. `none` draws nothing and has no entry;
  - `rim`, its top edge, as `left`, `right` and `top`;
  - `places`, the points its garnishes go to (DRW-006): three, first to last, for each shape that goes
    at the edge, and for each shape that tries places, one point for each it tries;
  - `sized`, the garnish shapes worked out for it (DRW-008);
  - `seeThrough`, whether the drink shows through it (DRW-007).

  A message drawing that shows a glass takes its shapes from the file too, in colors of its own. *(changed in 025)*
- **DRW-006** The file's `garnishes` has each garnish shape of CAT-062 and no other, with how it finds
  its place, the same on every glass. A shape is drawn around its own point, which is moved to the
  glass's point for its place. It is in the file's `shapes`, or in every glass's `sized`, never both.
  No app has a position or a rule for a particular pair of garnishes. *(changed in 024)*

  | Shape | Rule in the file | Place |
  |---|---|---|
  | `slice`, `pineapple`, `passion-fruit` | `{"at": "edge"}` | The glass's edge points, in the list's order |
  | `salt-rim`, `sugar-rim` | `{"at": "rim"}` | The middle of the rim, taking no place |
  | `peel`, `cherry`, `mint`, `berry` | `{"tries": ["right", "left", "middle"]}` | The first of these that is free, in the list's order |
  | `celery` | `{"tries": ["middle"]}` | The middle |

  If anything is at the edge, the right place is taken. A garnish with no free place is left out, which
  no list CAT-070 accepts comes to.
- **DRW-007** Slices, pineapple and passion fruit half are drawn behind the glass, so the glass hides
  their lower part and they look set on its rim. So is celery on a glass that can't be seen through.
  Every other garnish is drawn in front. The rule is the same on every glass, and the file has no list
  of its own for it: each glass says only whether it is `seeThrough`. *(changed in 024)*
- **DRW-011** A drink is drawn from back to front in this order, the same in both apps:
  *(added in 024)*
  1. slices, pineapple and passion fruit half, the last in the list first, so each is behind the one
     before it;
  2. celery, on a glass that can't be seen through;
  3. the ice `above` the rim;
  4. the glass, with its drink;
  5. the ice `inside`;
  6. the other garnishes by shape, whatever the list's order: salt or sugar rim, mint, celery, peel,
     berries, cherry. Two peels keep the list's order.

  A garnish's place is DRW-006's. A garnish may pass the grid's top by 5 and its right side by 12, and
  never its left side or bottom; an app leaves it that room and doesn't cut it off. With every list
  CAT-070 accepts, on every glass, every garnish touches the glass and reaches its rim. Of what the
  glass leaves visible of each garnish, the other garnishes and the ice leave clear at least two fifths
  in every shipped drink, and at least an eighth in any other list, with every kind of ice. A celery
  stalk stands on the bottom of the glass's inside, or in the martini glass where the glass is first as
  wide as the stalk, and its top is above the rim. On a glass that can be seen through, a cherry and mint
  also sit a little in the drink, not above it, at the right and at the left of the rim, the places
  shipped drinks use, except for a cherry at the flute's left, which no shipped drink uses.
- **DRW-008** `make drawings` works out the shapes that depend on a glass's size, and neither app has a
  rule for one. In place of `sized`, a glass in the source has `sliceRadius`, `pineappleRadius`,
  `passionFruitRadius`, `peelScale`, and for its celery `celeryLean`, `celeryLeafScale` and
  `celeryOverRim`. The place `rim`, the middle of the glass's rim, is worked out too.

  Ice is worked out too. The source has one `ice.mound`, and in each glass `seeThrough` and `ice`: the
  cubes of `cubes` and `large` as `[x, y, side, turn]`, and of `crushed` where the mound goes (`at`,
  `scale`) and any small cubes. A cube is a square in `ice` with a corner radius of 5, or a quarter
  of its side if that is less. On a glass that can be seen through, cubes go `inside`; on the others
  they go `above` and show over the rim, and crushed ice there is the mound alone. *(changed in 024)*

  | Shape | Rule |
  |---|---|
  | `slice` | A circle of the radius in `rind`, one of 0.8 of it in `flesh`, and four lines across that in `rind`, 2.4 wide, 45 degrees apart |
  | `peel` | One curl, scaled, 7 times the scale wide |
  | `passion-fruit` | Circles of the radius, 0.86 and 0.7 of it, in `passion-skin`, `passion-pith` and `passion-pulp`, and 11 seeds in `passion-seed` |
  | `pineapple` | A quarter slice of the radius: green scales and brown rind along its curve, the flesh, its core and its fibers, and no leaves. Its point is half the radius from the middle of the curve |
  | `celery` | A stalk from the glass's `celery` place, its foot, leaning by `celeryLean` degrees to a top `celeryOverRim` above the rim, two veins and a leaf sized by `celeryLeafScale` |
  | `salt-rim` | A band 4 past the rim on each side, and about one coarse grain for every 9 units |
  | `sugar-rim` | A band 4 past the rim on each side, and about one fine grain for every 8 units, at least 5, in two rows |

  Numbers have at most 4 decimals. *(changed in 024)*

### Reading it

- **DRW-009** An app reads the file once, when a drawing or the shared catalog load (SHL-012) first
  asks for it. Any fault makes the whole file unreadable: it is not there, not JSON, of a version the
  app doesn't know, or has a shape, a color, a fruit, a glass or a garnish that breaks DRW-003 to DRW-008. Then: *(changed in 024)*
  - No drink is drawn, its garnish included. Its space stays, and every word, color and control is
    there as usual.
  - A message drawing that shows a glass keeps its background and leaves out the glass and what is on
    it. The warning mark (SHL-057) stays.
  - The person sees no message. The shared load records it once, on a channel of its own (SHL-016,
    SHL-037), with one of four reasons: not found, not JSON, unknown version or bad contents.

### The check

- **DRW-010** `make verify-drawings` MUST fail, naming each fault, when an app's copy differs from
  what the source gives, when a glass, garnish shape or fruit of CAT-062 has no drawing or colors or
  the file has one CAT-062 doesn't, when a glass has no point for a garnish's place or no entry for a
  kind of ice, and for every other fault in DRW-009. It also refuses a key it doesn't know, so a
  misspelled one is found, a color with a role's or a fruit part's name, and a shape that nothing
  uses. It fails too when Lemon, Lime or Orange has a color in
  `specs/data/iba/ingredient-map.json` that isn't its fruit's `rind`
  ([catalog-format](./catalog-format.md), CAT-071). *(changed in 026)*

### The shared cases

- **DRW-012** `specs/contracts/fixtures/garnish-cases.json` lists a glass and a list of garnishes,
  with each garnish's place (`edge 1` to `edge 3`, `right`, `middle`, `left` or `rim`) and its layer
  (`behind` or `front`), in drawing order (DRW-011). Both apps MUST match every case. *(added in 024)*

## Copy

None. This area has no screens.

## Contract versions

The file's `drawingsVersion` (DRW-002) is checked by both apps and by `make verify-drawings`.

## Shared fixtures

| Fixture | Rules it asserts |
|---|---|
| `specs/contracts/fixtures/garnish-cases.json` | DRW-006, DRW-007, DRW-011, DRW-012: each garnish alone, shapes that compete for a place, three slices, three peels, celery on the tiki mug and every shipped list |

Both apps' tests also read the shipped file, and make their own faulty ones.

## Differences from the code

None found on either platform on 2026-12-30, comparing the reader, both kinds of drawing and the
shared load with every rule.

## Not built yet

Nothing.

## History

| Change | What it changed here | Record |
|---|---|---|
| 026 | The check compares Lemon, Lime and Orange with their slices' rinds (DRW-010) | [specs/026-ingredient-colors](../026-ingredient-colors/) |
| 024 | A cherry and mint in front of a glass that can be seen through sit a little in the drink (DRW-011) | [specs/024-drink-looks](../024-drink-looks/) |
| 024 | Where garnishes sit: what is behind the glass and the order to draw in, the limits on what shows and how far a drawing passes the grid, the quarter slice of pineapple and the new celery; no list of what is behind a glass; `drawingsVersion` 4 (DRW-002, DRW-005, DRW-007, DRW-008, DRW-011, DRW-012) | [specs/024-drink-looks](../024-drink-looks/) |
| 024 | A look's list of garnishes: a rule for each shape, fruits' colors, several points on a glass, the passion fruit half and the shared cases; `drawingsVersion` 3 (DRW-002, DRW-004 to DRW-008, DRW-010, DRW-012) | [specs/024-drink-looks](../024-drink-looks/) |
| 024 | Ice is its own choice, out of the glasses' shapes, with its places on each glass; `drawingsVersion` 2 (DRW-002, DRW-005, DRW-008, DRW-010) | [specs/024-drink-looks](../024-drink-looks/) |
| 025 | The area, and one file for both apps' glasses and garnishes, with its check (DRW-001 to DRW-010) | [specs/025-shared-drawings](../025-shared-drawings/) |
