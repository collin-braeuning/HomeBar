# Decisions: IBA Catalog (010)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means a call made under the agreed split; each has its reason, and
any can be overturned. Agent calls marked ★ change what a person sees or what the spec promises,
so they are the ones to check first.

Collin asked for the full flow on #50 ("Does #50 not have a plan? I asked in this chat for it to
be specd out", 2026-12-24). Every ★ call began as a recommendation in issue #50, except A11 to
A14 and A16 to A18, which came out of this spec's research, and all are **pending his review**.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | The cocktail list includes only IBA cocktails, from rasmusab/iba-cocktails; ingredients are redone to match (2026-12-23). | spec Input, FR-001 |
| O2 | A source field shows where each cocktail comes from, as its own item (#49, spec 009). | Dependencies |
| O3 | Run the full spec flow on #50 (2026-12-24). | spec Clarifications |
| O4 | Each spec is one PR with a Sonnet-ready plan on the issue (2026-12-19); add the "has plan" label once specced (2026-12-24). | this PR, issue #50 |
| O5 | Garnishes are optional for matching (2026-12-17). Kept for every IBA garnish except the three in A5. | research R4 |
| O6 | Say HomeBar isn't affiliated with the IBA, and use no IBA photos, logo or copied text (agreed 2026-12-25). | FR-016, FR-017 |
| O7 | 009's `source` is optional, so the credits can be rolled back (2026-12-25). Removing the credits doesn't remove the recipes: withdrawing the IBA list means restoring the earlier catalog. | FR-007 |
| O8 | Every IBA recipe's source links to the IBA's full cocktail list, `https://iba-world.com/cocktails/all-cocktails/` ("linking to 'all' is fine for now", 2026-12-25). One address to keep working instead of 90; links to each drink's own page can come later. | FR-007 |
| O9 | Leave out the IBA's three groups, because they were flagged as a possible legal issue (2026-12-25). The catalog and data files are sorted A to Z too, because the dataset's order follows the groups. This lowers the risk; using the full list of 90 remains (research R1). | FR-007 |
| O10 | Every recipe has exact amounts: "a few" is read as a number and unit (2026-12-25). The numbers are the agent's: 2 dashes, as HomeBar's Old Fashioned already has, and 3 drops. Six lines: Old Fashioned (dashes); Champagne Cocktail, Illegal, New York Sour, Southside and Clover Club (drops). | FR-003 |
| O11 | No ranges for now; a range becomes its lower number (2026-12-25). Three lines: Old Cuban 6 mint leaves (IBA 6–8), Southside 5 (5–6), Penicillin 2 slices of ginger (2–3). It hardly changes what a person sees, and it saves a field, its faults and its wording on both platforms. | FR-003, contract |
| O12 | Substitutions, either-or lines included, are their own item, #96 (2026-12-25). | Out of Scope |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Build on format 4 (008's lines with 009's source and link), and make this feature's measures **format 5**. **Settled 2026-12-25**, when Collin asked for the spec to move to format 4; the first answer was to share a version with 008 and 009. | The dataset is already split into amount and unit, which is format 4's shape. The measures change what a line may hold, #87 ships format 4 first, and the constitution gives every contract change its own version. | spec FR-009, contract |
| A2 ★ | Use the repo's 2023 snapshot as is, edition `2023`; no check against the IBA's current site here. | It's the list Collin pointed to. A refresh is a later, separate change. | spec Assumptions |
| A3 ★ | Either-or lines (5) name the first choice; the steps mention the other when it is a different HomeBar ingredient (all five drinks). Not modelled for matching; #96 is. | Proper "any one counts" needs a format and match-engine change, too big to ride along. Cost: someone with only rye sees the Old Fashioned as one away. | spec FR-008, Out of Scope |
| A4 ★ | HomeBar writes its own numbered steps from the IBA method; no method text is copied. | Fixes the method's typos, matches the step list the app shows, and avoids copying the IBA's prose (research R1). | FR-008, R6 |
| A5 ★ | Garnishes become optional lines, first choice where the prose offers one. Required: Brandy Crusta's sugar rim and orange peel, Horse's Neck's lemon spiral. | Same as today's garnishes; those three define their drinks, like the Sazerac's rinse in 008. | research R4 |
| A6 ★ | One ingredient per thing bought separately; generic where brands are interchangeable, brand where the drink depends on it; existing ids kept. 167 dataset names → 118 ingredients (68 kept, 50 new). | Too fine makes the pantry long and fussy; too coarse makes drinks look ready when they aren't. Kept ids keep pantry marks. | research R3, FR-005 |
| A7 ★ | Gin and Tonic, Gimlet and Tom Collins leave. | Not IBA cocktails; Collin asked for IBA only. | FR-001 |
| A8 ★ | Nine renames to common spelling (Kir, Mai Tai, Long Island Iced Tea, Vieux Carré, Piña Colada, Last Word, Lemon Drop Martini, Ve.N.To, Dark 'n' Stormy); IBA names kept where they are real names (Dry Martini, Spritz). | The IBA's typos and capitals would read as mistakes in the app. | research R5 |
| A9 ★ | Descriptors hand-written for the 69 new drinks; the 21 that stay keep theirs unless wrong for the IBA recipe. | Required by 001; the dataset has none. | FR-008, R6 |
| A10 ★ | 8 ingredients no IBA recipe uses leave the catalog; marks on them become hidden orphans. | An ingredient nothing uses is clutter in a 118-item list; 002 already keeps the marks. | research R3, R7 |
| A11 ★ | Half millilitres are supported and shown (`22.5 ml`). | 28 lines; 22.5 ml is the IBA's ¾ oz and converts exactly; rounding would make each disagree with its source. | contract, R2 |
| A12 ★ | Spoons, shot, splash, pinch, drops and top are kept as written; only ml converts. | Converting a barspoon to `5 ml` is less useful behind a bar and less faithful to the source. | contract, R2 |
| A13 | **Replaced 2026-12-25 by O10 and O11.** "Few" had no number and ranges kept both ends; every amount is now one number. | | contract |
| A14 ★ | Plain water and water are dropped as ingredients; the steps say when to add water. | Nobody stocks water; as an ingredient it would keep three drinks from ever being Ready. | research R3 |
| A15 | The 6 lines the dataset marks "(optional)" carry 008's optional flag. | The source says so. | FR-004 |
| A16 ★ | The MIT notice ships in the repo (`THIRD_PARTY_NOTICES.md`) and as a bundled file in both apps; no acknowledgements screen. | Meets the licence's "included in copies" condition without new UI. A screen can come with an About page. | FR-012, R1 |
| A17 | New ids are UUIDv5 of the name; ids of 21 recipes and 68 ingredients carry over. | Reproducible conversion; pantry marks and screenshot scenarios keep resolving. | FR-005, FR-006, R5 |
| A18 ★ | No search in this feature. | 004's groups and 002's filter still help; search is its own item if 90 drinks feel long. | Out of Scope |

### Format and data

| # | Decision | Why | Where |
|---|---|---|---|
| A19 | Amounts are held as integer quarters after decoding (`amount × 4`); half ml is enforced on ml lines. | Keeps 008's no-floating-point rule; quarters cover the Tuxedo's ¼ barspoon. | contract |
| A20 | Conversion runs on half-millilitre integers; for whole ml it is 008's formula exactly. | Existing unit cases are unchanged; only new cases are added (`unitContractVersion` 2). | contract Units |
| A21 | `splash`, `pinch`, `top` must have no amount; every other unit needs one. | Each matches how the dataset uses it, and makes a malformed line a fault rather than odd text. | contract |
| A22 | The mapping, garnish lines and recipe names are data files in the spec (`data/*.json`), read by a committed conversion script that fails on anything unmapped. The dataset's lines are committed too, as `data/iba-lines.json`: names, quantities, units and optional flags, none of the IBA's prose. | The catalog can be regenerated and checked without the network, and reviewed; the review is of data, not of a hand-edited 3,000-line JSON file. | FR-013 |
| A23 | Dataset names are NFC-normalised and trimmed before lookup. | Three names use combining accents and would otherwise miss the map. | research R1, R3 |
| A24 | Pisco Sour's "Amargo bitters" garnish is recorded as Angostura bitters, optional. | Amargo Chuncho is rarely stocked; Angostura is the usual stand-in, and adding an ingredient for one optional garnish isn't worth it. | research R4 |
| A25 | Brandy, Cointreau, Pernod and Gold rum are ingredients of their own, not Cognac, Triple sec, Absinthe and Aged rum. | Collin, reviewing #55 (2026-12-25): they aren't interchangeable. It also follows A6's rule, one ingredient per thing bought separately. Replaces the first answer, which merged each pair. Cost: owning only Cointreau no longer matches a drink that lists triple sec; swaps like that belong to #96. | research R3 |
| A29 | A form that reads badly after the ingredient's name is left off the line and said in the steps: powdered and superfine sugar, grated nutmeg, half slices, the Margarita's half rim, and the Caipirinha's lime wedges. | The app shows the name then the preparation, so these came out as "1 teaspoon Sugar powdered" and "1 Lime wedges". | research R3, R4 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A26 | The spec is stacked on `009-recipe-source` (#53). The code starts from a base that also has #87 and #88. | It fills `source` and its link, and extends format 4's decoders. | plan |
| A27 | Decoder and formatter changes go in existing files; the bundled notices file is the only new app file, so one `make ios-project` on the Mac. | Keeps Mac work to the minimum. | plan |
| A28 | 001's catalog-size and no-search assumptions get a note now; 008's line and units contracts, and 009's format 4, get notes pointing here. | Principle I: earlier specs shouldn't contradict this one while both are open. | spec commits |
