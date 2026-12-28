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

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | A drink's look is data in the catalog, as format version 6. The alternative is a separate file keyed by recipe id. | One place says what a drink is, and both apps can't drift apart. It costs a format change, with both decoders and every fixture. | FR-001 to FR-005 |
| A2 ★ | The app's own colors replace Android's wallpaper colors and iOS's copper accent. | The drinks' colors would clash with an accent that changes from phone to phone, and contrast couldn't be tested. Android people lose a feature some like. | FR-021 |
| A3 ★ | Each of the 90 drinks' glass, color and garnish. | Glasses come from the recipe's steps and garnishes from its ingredients. The color is a judgment of how the drink looks. | looks.json |
| A4 ★ | The column rule: two from 296 of content width, then one more for each 248. It applies beside a hinge too. | It gives O9 on every size drawn and stays one rule on both platforms. An unfolded phone gets more columns than today. | FR-015, FR-016 |
| A5 ★ | Half as many columns at an accessibility text size. | Two columns would break most names across lines. | FR-015 |
| A6 ★ | Placeholders replace the spinner on both platforms, with no shimmer. | The layout doesn't jump, and there is no motion to turn off. | FR-017 |
| A7 ★ | Each full-screen message gets a small drawing. | Plain text would look unfinished beside the rest. | FR-019 |
| A8 ★ | A filter that is on is filled with ink, in black or white, not in a color. | Color already means a drink or a category. | design.md |
| A9 ★ | At accessibility text sizes the drawings go first. | They are decoration, and the words need the width. | FR-025 |
| A10 | A new folder, 021, replaces 003, which was never merged. | 003 chose system colors and no drawings, the opposite of O1. | spec header |
| A11 | Kept from 003: each component defined once per platform, one token file per platform, a contrast test per pair, previews of every state, 44 and 48 targets, and no new dependency. | They fit this design as well. | FR-022, FR-024 |
| A12 | An unknown value in a `look` skips the recipe. | It is how every other bad recipe value behaves. | FR-003 |
| A13 | Screenshots gain a dark appearance for three screens, not all of them. | Those three hold nearly every token pair. Every scenario in dark would double the images. | FR-028 |
| A14 | Token values can be tuned without a spec change while contrast passes. | Real screens will show things the drawings can't. | Assumptions |

## Open

| # | Question | Written as |
|---|---|---|
| Q1 | Do Android's search field and filter chips show while the ingredients load? | They show (FR-018) |

## Proposed parts

Each is one pull request on top of the one before, closing its own sub-issue of
[#14](https://github.com/collin-braeuning/HomeBar/issues/14). The four existing sub-issues can be reused,
and two would be new. No issue has been changed yet.

| Part | What | Sub-issue |
|---|---|---|
| 1 | This spec, its plan and its tasks | [#146](https://github.com/collin-braeuning/HomeBar/issues/146) |
| 2 | Catalog version 6 and the 90 looks. Nothing visible yet | New |
| 3 | Colors, type and spacing on both platforms, the drink drawings and the recipe list | [#147](https://github.com/collin-braeuning/HomeBar/issues/147) |
| 4 | The recipe screen | New |
| 5 | Ingredient tiles and the column rule | [#148](https://github.com/collin-braeuning/HomeBar/issues/148) |
| 6 | Loading, messages, filters and the dark screenshots | [#149](https://github.com/collin-braeuning/HomeBar/issues/149) |

Each part updates the area specs it changes and retakes the images it affects.
