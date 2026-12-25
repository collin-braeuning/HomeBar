# Decisions: Recipe List Filters — Spirit, Ingredients and Search (015)

Every decision made while specifying this feature, in one place for review. **Owner** means Collin
decided it. **Agent** means a call made under the agreed split; each has its reason, and any of
them can be overturned. Calls marked ★ change what a person sees or what the spec promises, so
they are the ones to check first.

The flow ran overnight on 2026-12-25 with nobody to answer, so every ★ call below is **pending
Collin's review**: the recommended answer was taken and the work kept going.

## For Collin to review

The ★ calls, most consequential first. "If you pick otherwise" says what would change.

| # | Call taken (recommendation) | If you pick otherwise |
|---|---|---|
| A2 ★ | **"Types of liquor" = a broad kind of spirit** (Gin, Rum, Whiskey...) that the catalog states on each spirit in a new `family` field, so the choices come from the data and #50's new spirits slot in with no code. Costs a catalog format bump. | **One choice per spirit ingredient** (Aged rum, White rum, Bourbon, Rye...): no format change, 15 choices today and 27 after #50; part 2 disappears and FR-002/FR-003 shrink. Overlaps the ingredient filter, which can already pick one spirit. |
| A4 ★ | **Spirit: any chosen kind; ingredients: every chosen ingredient; across kinds: all.** "Lime juice + Mint" means drinks with both. | **Ingredients: any** (the usual rule inside one filter): "Lime juice + Mint" lists every lime drink and every mint drink. Two fixture cases and one acceptance scenario change. |
| A5 ★ | **Add text search** (US3), over recipe names and ingredient names, with the ingredient list's rules. Its own part, cuttable. `gin` also finds ginger drinks. | **No search**: drop US3, FR-008, part 4 and one scenario. Or **names only**: `campari` finds nothing; one fixture case changes. |
| A3 ★ | **The kinds**: Absinthe, Brandy (Cognac, Pisco; later Calvados, Grappa), Cachaça (own), Gin, Rum, Tequila and mezcal (one kind), Vodka, Whiskey (US spelling, Scotch included). | Any regrouping is a data edit to research R2's table and the catalog, with no code change; e.g. split Tequila and Mezcal, fold Cachaça into Rum, spell "Whisky". |
| A13 ★ | **Controls**: iOS toolbar gets a Spirit menu and an Ingredients button beside Favorites, plus a search field; Android gets the ingredient list's header (search, Favorites + Ingredients chips, a "Spirit" row of chips), with the Favorites chip moved out of the top bar. Ingredient choices in a sheet. | Android **Spirit as a dropdown chip** (like iOS's menu): two taps instead of one, and a menu-open flag the presenter must own. iOS **chips** instead of a menu: not iOS-native chrome (Principle III). |
| A6 ★ | **Filters are screen state**: off at launch, kept across opening a recipe and switching tabs (as 008 A11 for favorites). | **Remembered**: a new saved record (constitution IV fields, migration, store tests on both platforms) and a list that can open already narrowed with nothing saying why the Martini is missing. |
| A7 ★ | **Filters don't change match groups or "Worth buying next"** (as 008 FR-018). | **Suggestions follow the filter** ("best next bottle for rum drinks"): the engine gains a recipe subset input, its fixture a case, and 004/008's rule changes. |
| A8 ★ | **"Showing n of 24 recipes · Clear filters"** whenever a filter is on, **including favorites only**, so 008's favorites screens gain the line. | Leave favorites-only without the line: the line's rule gets an exception and Clear filters doesn't show for favorites alone. |
| A9 ★ | **Empty**: "No favorites yet" wins when the favorites filter is on and there are no favorites at all; otherwise "No matches" with Clear filters. | Always "No matches": someone with no favorites never learns how to add one from here. |
| A10 ★ | **A recipe a filter hides**: 008's rule for every filter and for typing (beside the list it closes; on a phone it stays open). | **Never close it**: the detail beside the list shows a recipe the list no longer has (008 rejected this for favorites). |
| A11 ★ | **Optional lines count** for spirit and ingredient matching (Mint lists the Mai Tai). | Required lines only: Mint lists only the Mojito; one fixture case changes. |
| A12 ★ | **Ingredient choices** = every ingredient some recipe uses, by category, applied as you tap, no counts, not narrowed by the other filters. | Counts or narrowing choices ("faceted"): more derived state and fixture cases; or an Apply button: a draft selection in state. |
| A1 ★ | **Scope**: favorites, spirit, ingredients and search. Not category, "can make now", owned ingredients or sorting. | Each is its own small addition later; "can make now" overlaps 004's Ready group. |
| A14 ★ | **Four part PRs** (spec; catalog families; spirit + ingredient filters; search), each with its own part issue for the linked-issue check. | Three parts (search folded into part 3), or two (catalog and filters together, a large PR). |
| A25 ★ | **Scenario names**: `recipe-list-spirit`, `recipe-list-ingredients`, `recipe-list-search`, `recipe-list-filters-empty`, `recipe-list-ingredient-picker`. | Names are values; renaming is free. |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Issue #62: "Allow users to filter by categories like favorites, certain types of liquors, ingredients etc..." | spec Input |
| O2 | Run the full Spec Kit flow overnight on items without a plan, detailed and aware of the other board items, with a decisions artifact; product calls taken on his behalf and recorded (2026-12-25 board run; standing rule of 2026-12-18). | this file |
| O3 | Favorites filter is screen state, off at launch (008 A11, confirmed in 008's spec). Kept and extended to every filter (A6). | FR-012 |
| O4 | On a phone, a detail a filter hides stays open; beside the list it closes (008 O7). Extended to every filter (A10). | FR-016 |
| O5 | Don't tie UI and data layers together (2026-12-18): filtering is in the state layer; no view filters. | plan Constitution Check II |
| O6 | The audience is primarily American (008 O11): "Whiskey" spelled the US way. | research R2 |

## Agent decisions

### What the feature promises (★ calls above, plus)

| # | Decision | Why | Where |
|---|---|---|---|
| A31 | Controls are spoken by name with state in words; the narrowing line and "No matches" are announced (FR-017); Android's Spirit row speaks per chip rather than a count. | 002's and 008's accessibility patterns; a count on a label that isn't a control would be read with nothing to act on. | FR-017, `copy.md` |

### Catalog data

| # | Decision | Why | Where |
|---|---|---|---|
| A20 | Families compare by 002's normalisation; shown with the first spelling in catalog order; a spirit without a family is its own. | One normaliser per platform (002's rule); first-in-catalog is deterministic; the fallback means no edit can hide a spirit. | FR-003, `catalog-family.md` |
| A21 | A malformed `family` means none, never a fault. | Like 008 O10 for `optional`: a display hint shouldn't drop a whole ingredient (and with it every recipe using it). | FR-002 |
| A22 | `verify-references.py` fails the build if a shipped spirit has no family. | The fallback is for robustness, not for shipping unclassified spirits; the script already walks the shipped catalog. | FR-002, T006 |
| A23 | The format version is "N+1 of whatever `main` has" and may share a bump with #50 if both are mid-build. | #84 (v4) and #50 are in flight; naming a number now would be wrong by the time it is built. | `catalog-family.md`, T002 |
| A34 | `family` is allowed on any ingredient; only spirits' families are offered. | A later feature (liqueur kinds) needs no format change; the fixture pins that a liqueur's family is ignored. | `catalog-family.md` |
| A35 | Example amounts (`Showing 7 of 24`) are for today's catalog; the rules, not the numbers, are the promise. | #50 may land first and change every count. | spec Assumptions |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A24 | A shared fixture `recipe-filter-cases.json` (25 cases) with a coverage gate `verify-recipe-filter-coverage.py`, a Make target and a CI step; Turkish pass on both. | Same guarantee the match fixture has; 002's locale hazard applies to search. | FR-020, research R8 |
| A26 | Picker open/closed and its query are state; the iOS Spirit menu's open flag is system-owned; Android families are inline chips so no menu flag lives in a view. | Principle II: navigation and content with its own state are state; a system menu isn't app state (as 002's category menu). | research R5, plan Constitution Check II |
| A27 | The picker's rows are padded to the leading side of a separating vertical fold; fallback is a pushed screen. | The constitution forbids content under a hinge; native sheets are centred and can straddle one. | FR-019, research R7 |
| A28 | iOS keeps 008's `favoritesOnly` where it is and adds `recipeFilter` beside it. | 008's tests, scenario key and toggle keep working; the predicate takes both. | research R6 |
| A29 | New Swift files, so `make ios-project` on the Mac, committed alone. | XcodeGen; 008 A28's precedent. | T025 |
| A30 | The picker's search is empty each time it opens; choices persist. | A stale query hiding most choices on reopening looks like missing data. | FR-007 |
| A32 | One predicate per platform (`RecipeFilter.passes`) and `isListed(id)` exposed for #7's selection rule. | The selection rule and the list must never disagree about what is listed. | research R6, T019 |
| A33 | Criteria store family keys and ingredient ids, not display names. | Display names can change spelling; keys are what comparison uses. Scenarios name families by shown name for readability and normalise on read. | data-model, `scenarios-v4.md` |
| A36 | A per-recipe index built once per loaded catalog. | One pass with set lookups per change (SC-005); the catalog never changes while loaded (006). | research R6 |
| A37 | Copy reuses 002's literals (`Clear filters`, `No matches`, `Search ingredients`); the sheet is titled `Choose ingredients`, distinct from the `Ingredients` control and destination. | The two lists should speak alike; a sheet titled like the tab it isn't would confuse VoiceOver users. | `copy.md` |
| A38 | `scenarios.json` gains `recipeFilters` (query, spirits, ingredients, pickerOpen) in a version bump; part 3 defines `query` so part 4 needs no second bump. | 005's rule: a new key is a bump; bumping once is cheaper than twice. | `scenarios-v4.md`, plan Delivery |
| A39 | The Android picker screenshot uses Roborazzi's `captureScreenRoboImage`. | `onRoot()` misses a bottom sheet's separate window. Found by analyze. | research R9, T038 |
| A40 | The beside-the-list selection rule is built by T045 only if #7 is on `main` first; otherwise #7 builds it. | Nothing puts the detail beside the list on `main` today (as 008 T043). Found by analyze. | FR-016, T045 |

## Analyze findings (2026-12-25)

Cross-checked spec, plan, research, data model, contracts and tasks.

| Finding | Severity | Resolution |
|---|---|---|
| FR-016's beside-the-list half had no task if #7 lands first | High | T045 (conditional), A40 |
| The Android screenshot renderer captures the root composition, which leaves out a bottom sheet | High | A39; T038 and research R9 |
| FR-017 asked the Spirit "control" for a count on Android, where Spirit is a label over chips | Medium | FR-017 and `copy.md` reworded; A31 |
| `isActive` (data model) vs `isFiltering` (tasks) | Medium | data model defines both: `isFiltering` = active and loaded |
| FR-018 (largest text) had no explicit check task | Low | T044 covers it; quickstart step 5 |
| A contract reference pointed at the state tasks for group narrowing instead of the test tasks | Low | Fixed to T023, T024 |
| Every FR and SC maps to at least one task; no task without a requirement | — | None needed |
| Constitution: no MUST violated; one convention departure (A4) recorded | — | None needed |
| SC-005 (performance) has no automated assertion | Low, left open | Index design (A36) makes it structural; timing tests would be flaky. Checked by quickstart |
| `verify-rule-coverage.py` reads catalog contracts for skip rules; `family` adds none | — | No change needed |

## Proposed elsewhere (not changed here)

- **Constitution**: no amendment needed. The Contract changes clause is followed (catalog and
  scenarios bumps).
- **008 spec**: FR-016/FR-018 notes ("extended by 015") and the Android filter's new place, in T042 as
  a deliberate spec commit when part 3 is built.
- **001 spec**: Out of Scope's "No search, filter, or sort" gets a "superseded by 015" note in T042.
- **#50 / 010**: its `data/ingredient-map.json` needs a `family` per spirit once part 2 is on `main`
  (research R2 lists the eight new ones); its A18 ("search is its own item") is this feature. Note
  for #50 in the summary, not an edit to its branch.

## Related items

| Item | Relation | What to watch |
|---|---|---|
| #50 IBA catalog (spec 010, PR #55) | Overlaps the catalog and the ingredient list | 27 spirits need families; format version sequencing (A23); all example counts change to the 90-drink catalog; its A18 deferred search to this item |
| #49 recipe source, part #84 (PR #87, catalog v4) | Same catalog format | Part 2 takes the version after v4 if #87 has merged |
| #7 two-pane (PR #24) | Selection rule and list pane | FR-016's beside-the-list half (T045 or #7); the filter controls live in the list pane |
| #82 recipe quantity (spec 014) | Same `scenarios.json` | Whichever bumps the scenarios version second takes the next number |
| #14 UI components / beautify (PRs #18, #27) | Same list screen | Filter controls and "No matches" use whatever accent and card are on `main`; the row heart overlay rule still applies |
| #61 CI path filters (spec 012) | Same `.github/workflows/tests.yml` | The new `verify-recipe-filter-coverage` step and the new fixture/script paths must be inside the catalog job's filter |
| #64 custom cocktails (spec 017) | Future recipes and ingredients | User-authored spirits need a family to appear under Spirit; authored recipes must pass the same predicate |
| #86 retire `recipes.schema.json` (spec 013) | Catalog contracts | The stale schema doesn't mention `family`; nothing to do if it is deleted |
| 008 favorites | Extended | Favorites filter semantics unchanged; gains the narrowing line (A8); Android chip moves (A13) |
