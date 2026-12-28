# Decisions: A New Look for Every Screen (021)

**Owner** means Collin decided it. **Agent** means a call that can be overturned. ★ marks agent calls
that change what a person sees.

## Owner decisions

All from the design review on 2026-12-27 and 2026-12-28.

| # | Decision | Where |
|---|---|---|
| O1 | The design is Layout 4, "Tinted header": soft tints with a colored header, not a colored page. | FR-007, FR-010 |
| O2 | This is the UI, not the UX. Every screen keeps its information and actions. | SC-003, Out of Scope |
| O3 | No skeuomorphism or old design languages. Each platform stays native and the two aren't merged. | FR-026 |
| O4 | Light and dark are both supported, so no dark-first design. | FR-021, FR-022 |
| O5 | Cards have a light touch of color. | FR-007 |
| O6 | Size never shows whether a drink can be made. | FR-008 |
| O7 | A card lists one ingredient to a line. | FR-007 |
| O8 | A recipe's ingredient rows, and the ingredient tiles, have the same corners owned or not. | FR-012, FR-014 |
| O9 | Phones show two columns of ingredients on both platforms, and the iPad shows the same tiles. | FR-015 |
| O10 | Owned and not owned keep the category color, lighter when not owned, and the check tells them apart. | FR-012, FR-014 |
| O11 | Loading placeholders are the size of what replaces them. | FR-017 |
| O12 | A drink's colors are hex values, not color names (2026-12-28). | FR-001, FR-002 |
| O13 | The spec defines how a drink's look is structured, not specific colors, which can change (2026-12-28). | look.md, FR-001 |
| O14 | Glasses and garnishes are in the spec, because creating a recipe (017) will likely need them (2026-12-28). | look.md |
| O15 | A look stores one color, and the apps work out its shades from it (2026-12-28). It replaces the draft's 15 stored values per drink. | FR-002, look.md |
| O16 | A garnish is in the list only if it sticks out of the glass or sits on the rim (2026-12-28). Celery, a salt rim and a sugar rim were added. | look.md |
| O17 | The work is split into phases that each leave the app looking finished, not into spec, iOS and Android (2026-12-27). | [Phases](#phases) |
| O18 | A person can't make a glass or garnish of their own. They choose from the lists (2026-12-27). | look.md, Out of Scope |
| O19 | No pair of glass and garnish has a drawing of its own. The martini's own citrus curl is replaced by the shared one (2026-12-27). | FR-006, look.md |
| O20 | Android always uses HomeBar's own colors, never the wallpaper's, with no setting (2026-12-28). This was agent call A2, which also drops iOS's copper accent. | FR-021 |
| O21 | Searching while the ingredients load does whatever is easiest to build (2026-12-28). iOS keeps accepting text, as it does today. Android shows its search and chips disabled, so nothing moves when the tiles arrive. This was agent call A17. | FR-018 |
| O22 | On Android, `Owned only` is the first chip in the filter row, before the categories, as the design draws it (2026-12-27). | FR-029 |
| O23 | The search field has a clear button on both platforms, to keep searching and filtering separate; Android's is labelled `Clear text` (2026-12-27). | FR-030, PAN-070 |
| O24 | A key in `looks.json` other than `id`, `name`, `glass`, `garnish` and `color` fails the build, so a misspelt one can't drop a drink's garnish quietly (2026-12-27). The apps still ignore an unknown key in a catalog's `look`. | FR-004, CAT-065 |
| O25 | The iPhone target is 10 whole ingredients, and Android's stays 12 (2026-12-28). On iPhone the system's large title and floating tab bar leave room for 10, and the bars aren't changed. | SC-002 |
| O26 | The search field and filters are on opposite sides of a fold on Android only (2026-12-28). On iOS both are right of the fold on a partly open iPhone Duo, where the system's bars put them; `states/ios-foldable-ingredients-folded` draws the filters on the left. | PAN-069 |
| O27 | In dark the glass is opaque, the color that white at 46% makes over the dark header shade (2026-12-28). A see-through glass showed the garnish behind it on 22 drinks. Light doesn't change. | [look.md](./contracts/look.md#shades), T049 and T050 |
| O28 | On iPad, tapping the system search field's clear button may also close the search, so the field doesn't keep focus there (2026-12-28). It still empties the search term only. iPhone and Android keep focus. This is the system's behavior, and it isn't worked around. | FR-030, PAN-070 |
| O29 | Aviation, Bramble, New York Sour and Russian Spring Punch are `#885978`, not `#5A2F4C`. Collin chose it (2026-12-28): the old color was about as light as the dark header shade, so the drink vanished in dark. These four now differ from the design sheets and `design/starting-values/looks.json`, which stay as they were. | [looks.json](../data/iba/looks.json) |
| O30 | On iPad, and any width with two panes, the recipe list's column on iOS has the app's own page color, black in dark and white in light, with no system sidebar glass. Collin's words: "make it black" (2026-12-28). | REC-078, T093 |
| O31 | "Worth buying next" sits side by side when the list's content width, without the 16 at each edge, is at least 340, and stacks as rows below that, on both platforms (2026-12-28). It replaces stacking beside a recipe, and matches every drawing. | REC-076, [design.md](./contracts/design.md#buy-suggestion) |
| O32 | Android's recipe list has the title `Recipes` at the start of the bar that holds Favorites, as drawn. iOS already has its navigation title, and Android's ingredient list has none (2026-12-28). | REC-079, T094 |
| O33 | Side by side, a "Worth buying next" suggestion is always a third of the width, on both platforms, also when there are only one or two (2026-12-28). Collin chose it over stretching them to fill the line, which Android did. | REC-076, T095 |

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | A drink's look is data in the catalog, in a new format version. The alternative is a separate file keyed by recipe id. | One place says what a drink is, and both apps can't drift apart. It costs a format change, with both decoders and every fixture. | FR-001 to FR-005 |
| A3 ★ | Each of the 90 drinks' glass, color and garnish. | Glasses come from the recipe's steps and garnishes from its ingredients. The color is a judgment of how the drink looks. | [looks.json](./design/starting-values/looks.json) |
| A4 ★ | The column rule: two from 296 of content width, three from 736, then one more for each 248. It applies beside a hinge too. | It gives O9 on every size drawn and stays one rule on both platforms. | FR-015, FR-016 |
| A5 ★ | Half as many columns at an accessibility text size. | Two columns would break most names across lines. | FR-015 |
| A6 ★ | Placeholders replace the spinner on both platforms, with no shimmer. | The layout doesn't jump, and there is no motion to turn off. | FR-017 |
| A7 ★ | Each full-screen message gets a small drawing. | Plain text would look unfinished beside the rest. | FR-019 |
| A8 ★ | A filter that is on is filled with ink, in black or white, not in a color. | Color already means a drink or a category. | design.md |
| A9 ★ | At accessibility text sizes the drawings go first. | They are decoration, and the words need the width. | FR-025 |
| A10 | A new folder, 021, replaces 003, which was never merged. | 003 chose system colors and no drawings, the opposite of O1. | spec header |
| A11 | Kept from 003: each component defined once per platform, one token file per platform, a contrast test per pair, previews of every state, 44 and 48 targets, and no new dependency. | They fit this design as well. | FR-022, FR-024 |
| A12 | A bad value in a `look`, a color that isn't hex included, skips the recipe. | It is how every other bad recipe value behaves. | FR-003 |
| A13 | Screenshots gain a dark appearance for three screens, not all of them. | Those three hold nearly every token pair. Every scenario in dark would double the images. | FR-028 |
| A14 | Token values can be tuned without a spec change while contrast passes. | Real screens will show things the drawings can't. | Assumptions |
| A16 | Where the screens and the draft's data disagreed on a drink's color, the screens win: Dry Martini, Rusty Nail, Black Russian, French Connection and Daiquiri. Espresso Martini becomes dark. | Collin reviewed the screens. An Espresso Martini isn't pale. | [looks.json](./design/starting-values/looks.json) |
| A18 | Four garnishes now match their recipes: peel for Mimosa, Planter's Punch and Ve.N.To, a slice for Tipperary. | The draft had them the wrong way round. | [looks.json](./design/starting-values/looks.json) |
| A19 | Two glasses added, `goblet` and `tiki`, so the list covers the IBA's current drinks. Pisco Sour moves from a wine glass to a goblet. | The IBA names a goblet for it. The IBA Tiki and four other unshipped drinks need one of the two. | look.md |
| A20 | Five more garnishes set from the recipes: a salt rim for Margarita, a sugar rim for Lemon Drop Martini and Brandy Crusta, celery for Bloody Mary and a lemon peel for Horse's Neck. | Each shows from the side, and the recipe's steps have it. | [looks.json](./design/starting-values/looks.json) |
| A21 | Shades use a fixed lightness and a chroma limit each, in CIELAB. | Every one of 4,186 test colors meets the contrast table. | [shades.md](./contracts/shades.md) |
| A22 ★ | The recipe list and the recipe screen change in the same phase. | A tablet shows them side by side. | [plan.md](./plan.md#delivery) |
| A23 | Dark screenshots come in phase 1. | Every later phase can then be checked in dark. | FR-028 |
| A24 | A fold that leaves neither side room for a tile is ignored, as today. | No shipping device does this, and an empty screen would be worse. | FR-016 |
| A25 | Category icons are the same drawing in both apps. Every control keeps its platform's own icon. | They are pictures of what an ingredient is, like the glasses, and neither platform's set covers all eight. | FR-026, design.md |
| A26 | A drawing isn't clipped to the 120 by 150 grid: a leaf tip can pass the top by up to 5 units. Nothing passes the sides or the bottom. | The design draws it this way (celery, and mint on a julep), and a clipped leaf would look cut. | T049 and T050, `DrinkDrawing` |
| A27 | The match status sits across the header's edge with one pane and inside the header beside a list. | The contract said "on a phone"; the foldable and tablet screens draw it inside, and the number of panes is what the layout knows. | REC-081, [design.md](./contracts/design.md#recipe-header) |
| A28 | The scalloped shape behind Android's header drawing is the stem color at 22% over the header shade. | The screens use a color no shade gives. This mix comes close to it in light and dark, for any drink. | [design.md](./contracts/design.md#recipe-header) |
| A29 | The unit and quantity controls stay under the `Ingredients` heading on every screen. | The iOS foldable draws them beside it, but REC-031 and REC-050 put them on their own line, and that is what is built. | [design.md](./contracts/design.md#recipe-controls-and-steps) |

## Glasses that needed a choice

Every other glass is the one the recipe's steps name, or the nearest drawing to it. These were read on the IBA's own pages on 2026-12-27.

| Drink | The IBA says | Drawn as |
|---|---|---|
| Canchanchara | "The glass", with no kind | Rocks |
| Whiskey Sour | A cobbler glass, or an old fashioned glass with ice | Rocks. There is no cobbler drawing |
| Piña Colada | A large glass | Hurricane |
| Illegal | A cocktail glass, or a clay mug | Cocktail |
| Bloody Mary | A rocks glass, or a highball with ice | Rocks |
| Mai Tai | A double rocks glass, or a highball | Rocks |
| Suffering Bastard | A Collins glass, or its own mug | Highball |
| Moscow Mule | A mule cup, or a rocks glass | Mug |
| Mint Julep | A steel julep cup | Julep cup, added after this check. It was a mug |

The IBA's list had 102 drinks on 2026-12-27. HomeBar ships the 90 of the 2023 edition (010). 15 of the 102
aren't in HomeBar, and three of HomeBar's (Barracuda, Golden Dream and Yellow Bird) are no longer listed.
The 15 were checked against the glasses and garnishes on 2026-12-28, and each has a glass here.
A recipe added later needs a look, and FR-004's check fails without one.

## Open

Nothing. The ★ calls can still be overturned.

## Phases

[#14](https://github.com/collin-braeuning/HomeBar/issues/14) is built in four phases after this spec (#206).
Each phase is one stack that covers both platforms, and the app looks finished after it merges.

| Phase | What a person sees after it |
|---|---|
| 1. The app's own colors (#207) | Black, white and grey in light and dark. Layouts don't change |
| 2. Ingredient tiles (#208) | Two columns on a phone, in category colors |
| 3. Every drink's look (#209) | Glass, garnish and color on the cards and the recipe |
| 4. Loading and messages (#210) | Placeholders and message drawings, and `Clear filters` on Android |

The pull requests in each are in [plan.md](./plan.md#delivery).
