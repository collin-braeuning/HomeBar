# Drink drawings for 024

`drink-drawings.json` is the source. Every sheet beside it was drawn from it. Its cherry and mint places changed on 2026-12-31 and the sheets weren't drawn again, so they show the old ones.

## The file

All numbers are on the 120 by 150 grid, y down. Shapes use the keys of `specs/025-shared-drawings/contracts/drawings-file.md` (`path`, `rect`, `circle`, `corner`, `turn`, `about`, `stroke`, `round`, `paint`).

| Key | What it is |
|---|---|
| `colors`, `fruits` | Every fixed color. A fruit has a peel, a rind and a flesh |
| `order` | Back to front |
| `once` | The cube and the mound, before they are placed |
| `shapes` | Cherry, mint and berries, the same on every glass, around their own point |
| `garnishes` | For each: its layer, and the places it tries |
| `glasses.*.shapes` | The glass and its drink, with no ice. The flute's bubbles are here |
| `glasses.*.ice` | For each kind, what goes behind the glass (`above`) and on top of the drink (`inside`), already in place |
| `glasses.*.places` | Where each garnish's own point goes. `edge` is the first, second and third slice |
| `glasses.*.sized` | The garnishes sized for this glass: slice, pineapple, passion fruit, peel, celery and the two rims |
| `glasses.*.from` | The sizes those were made from |
| `looks` | The 26 drinks, with glass, ice, garnishes and color |

`peel`, `rind` and `flesh` take the garnish's fruit. `glass`, `liquid`, `ice` and `stem` come from the drink, as today.

## Measured

- 9,108 lists of garnishes, every accepted one on every glass, with crushed ice. Each garnish has at least 13% clear, and one eighth is needed.
- The same lists with no ice, cubes and the large cube: at least 14% clear.
- The 26 drinks: at least 47% clear (the Sherry Cobbler's lemon), and 40% is needed.
- Nothing passes the left or the bottom. The furthest up is 5 past the top, and the furthest right is 11.8 past the side.
- Every garnish touches its glass and reaches its rim. Every pineapple's point is behind its glass.

## Different from the first trial and today

- **Second and third slices** sit up to 6 lower or further in, so that a pineapple's point stays hidden and its rind stays on the grid. The first is where the spec puts it.
- **Celery** has one place, the middle. With three garnishes at most, its left and right are never reached.
- **Celery in the martini glass** stands 6 above the tip of the V, where the glass is first as wide as the stalk.
- **Mint and cherry on the julep cup** are 10 and 6 lower. Today they end above the rim, so with no ice they would float. This moves the mint on the Mint Julep.
- **The passion fruit's skin** is lighter in dark (`#9A5C9E`), because the dark purple disappears on dark cards.
- **The left cherry** is further left than today's `cherryBesideSlice` on every glass. This moves it by 10 on the Old
  Fashioned and the Whiskey Sour.
- **A cherry and mint sit in the drink** on the rocks, highball, wine, goblet, mug and hurricane glasses (FR-025,
  decided on 2026-12-31). `drink-drawings.json` has the new places, and moves the Old Fashioned's and the Whiskey
  Sour's cherry by 9, not 10. The HTML sheets weren't drawn again, so they still show the old places.
- **The large cube** on the julep cup and tiki mug sits lower than first delivered, so that it hides less of a slice.
  Changed after the design was delivered.
- **The berries** are lighter in dark (`#C2407F`), because today's color nearly disappears on the Bramble's and Russian
  Spring Punch's dark cards. Added after the design was delivered.
