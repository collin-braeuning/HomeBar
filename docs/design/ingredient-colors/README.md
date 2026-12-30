# Ingredient colors for 026

`colors.json` replaces `specs/026-ingredient-colors/design/colors.json`. It has the same 132 names. Five colors changed.

| Ingredient | Before | After | Why |
|---|---|---|---|
| Overproof rum | `#D08A2A` | `#CFE3EC`, the clear color | Its only recipe line is "Jamaica Overproof White Rum", which is clear |
| Falernum | `#E9DDA6` | `#E3CB82` | Difford's Guide describes Velvet Falernum as clear amber |
| Hazelnut liqueur | `#C08A4A` | `#DDB062` | Its recipe line is Frangelico. Difford's Guide describes it as clear, pale amber |
| Tawny port | `#9C3A2A` | `#A8532C` | Taylor's says port loses its deep red as it ages and turns amber |
| Pineapple | `#F4C430` | `#FFD23F` | The same yellow as the new slice, as mint, celery, cherry and passion fruit already match theirs |

- 20 ingredients now share the clear color. 026's spec says 19.
- Lemon, lime and orange are the same as their slice's rind.
- **Passion fruit liqueur** stays gold, as Giffard's is. Passoã, another common one, is red.
- **Cuban aguardiente** stays pale straw. I found nothing that says how it looks.

## The edge, a proposal

Collin hasn't approved this yet. The sheets show it on every icon, and `icon-edge.html` shows tiles with and without it.

Every icon would get an edge inside its shape, 1.5 wide: the picture's color, near-black or white, mixed 30% into the ingredient's color (each sRGB channel is `color + 0.3 × (ink − color)`, rounded).

It makes a pale icon easier to see, but its contrast stays under 3 to 1 on many tiles (1.65 at the lowest). The picture on it still passes.

It needs no list of exceptions and no new color in the catalog. It also helps the other end: dark ingredients, such as cloves, vanish on an owned tile in dark the same way.

## Contrast, all 132, light and dark, both platforms

| Pair | Needed | Lowest |
|---|---|---|
| Name on a tile | 4.5 | 9.0 (Absinthe, owned, dark, Android) |
| Category on a tile | 4.5 | 8.2 (Dry white wine, owned, light) |
| Suggestion's name | 4.5 | 16.0 (Islay Scotch, dark) |
| "Finishes 1 drink" | 4.5 | 8.4 (Sugar, light) |
| Picture on its icon | 3 | 4.3 (Aged rum) |
| Picture with no shape | 3 | 9.1 (Cognac, dark) |
| Ring | 3 | 4.0 (Sugar, light) |
| Check | 3 | 9.0 (Absinthe, dark, Android) |
| Icon's edge on its tile | none | 1.65 (Egg white, owned, light). Without the edge it is 1.00 (Cloves, owned, dark) |
