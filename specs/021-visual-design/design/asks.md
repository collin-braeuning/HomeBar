# Asks for the design agent

What the design still needs, on the [canvas](https://claude.ai/artifact/Bpq2AvaiS2snFVZgFj8nPM), in
Layout 4's style. Send back updated HTML for [`design/`](./README.md), light and dark, for both platforms
unless an ask says otherwise. No specific color has to be kept.

## Where they are

Asks 1 to 13 were sent back on 2026-12-28. Names are files in this folder, for both platforms and in light and
dark. Ask 14 is still open.

| Ask | Where |
|---|---|
| 1, 2, 3 | `sheets/garnishes`, with new garnish colors in [drawings.json](./starting-values/drawings.json) |
| 4 | `sheets/drinks` |
| 5 | `#ABABB0`, a neutral grey. The last card in `sheets/drinks`, the last row in `sheets/rules`, and in [drawings.json](./starting-values/drawings.json) |
| 6 | `sheets/amounts`, and every recipe screen |
| 7 | `states/recipes-largest-text`, `states/recipe-largest-text`, `states/ingredients-largest-text`. The wrapped match status is also in `sheets/amounts` |
| 8 | `states/foldable-ingredients`, `states/foldable-ingredients-folded` |
| 9 | `states/foldable-recipes-loading`, `states/foldable-ingredients-loading`, `states/tablet-recipes-loading`, `states/tablet-ingredients-loading` |
| 10 | `states/pantry-notice` |
| 11 | `states/ingredients-loading` and the two wide ones, on Android |
| 12 | `states/first-launch`, on iOS |
| 13 | Every iOS ingredients screen |

## Needed before the drawings are built

1. **Two glasses**, on the same 120 by 150 grid as the other nine:
   - `goblet`: a wide bowl on a short stem, easy to tell from `wine`. Used by the Pisco Sour.
   - `tiki`: a tiki mug. No shipped drink uses it yet.
2. **Three garnishes**, drawn to fit any glass:
   - `celery`: a stalk that sticks out of the glass. Used by the Bloody Mary.
   - `salt-rim`: a coated rim. Used by the Margarita.
   - `sugar-rim`: a coated rim that looks different from salt. Used by the Lemon Drop Martini and the
     Brandy Crusta.
3. **Where garnishes sit on each glass.** A person will be able to pair any glass with any garnish when 017
   is built, so show one sheet of all 11 glasses with all 13 garnishes.
4. **The drinks sheet, redrawn** from [looks.json](./starting-values/looks.json). It still shows earlier
   colors, garnishes and glasses for some drinks. Each color there is the drink's own; the shades around it
   are worked out ([look.md](../contracts/look.md#shades)).
5. **The default look**: a cocktail glass with no garnish in one neutral color, for a recipe that has no
   look. The draft used the same blue as the Vesper, so it needs a color no drink has.

## Needed before the screens are built

6. **Quantity control.** The buttons are drawn 38 by 34 on iOS and 40 by 40 on Android. They must be at least
   44 by 44 and 48 by 48. Show the row with the unit control beside it, and with the quantity on its own line
   when both don't fit.
7. **Largest text size**, on a phone: the recipe list, a recipe and the ingredients. Card drawings go,
   suggestions stack, ingredients are in one column, and no text is cut off. Show what happens to the match
   status pill when its text wraps.
8. **Foldable ingredients**: opened flat, and partly folded with the tiles either side of the hinge.
9. **Foldable and tablet loading**, for the recipe list and the ingredients.
10. **The pantry notice** `Couldn't read your bar, so drinks aren't grouped right now.`, above a list with no
    groups. It looks like the out-of-date notice.
11. **Android's search and filter chips while loading**, drawn as unavailable.

## Small fixes

12. **iOS first launch**: the Rusty Nail card cuts off its last line, `Lemon zest`. A card grows to fit its
    text.
13. **iOS category control**: its label in the HTML is `Categories`. It should be `Filter by category`.

## Later, with 017

14. **Picking a look** in the recipe editor: a glass, a garnish or none, and a color, with a preview of the
    drawing. Wait for 017's spec to include it.
