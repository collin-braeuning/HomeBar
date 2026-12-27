# Decisions: The Recipe List Beside a Recipe (019)

**Owner** means Collin decided it. **Agent** means a call that can be overturned. ★ marks agent calls
that change what a person sees. Collin confirmed A2 to A9 on 2026-12-26. "From #24" means the call was first
recorded in draft PR #24 (`eca7dd6`, 001's `decisions.md`).

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Build two panes with each platform's own container (2026-12-18). | FR-001 |
| O2 | Partly open only has to be "not completely broken" (2026-12-18). | Edge Cases |
| O3 | Scroll position is left to each platform (2026-12-18). | Assumptions |
| O4 | Do #7 before #8, and retire the recipe-unavailable state here instead of building it on iOS (2026-12-26). | FR-018 to FR-020 |
| O5 | With both panes showing, selecting a different drink moves the screen reader to the recipe's name (2026-12-26). | FR-021 |
| O6 | The plan as reviewed (2026-12-26): each container places the hinge boundary, and iOS uses `NavigationSplitView`, whose trial build passed. The constitution amendment that needs is a separate step. | FR-013, FR-015, research R1, R2 |
| O7 | Keep the system back button on iOS, note its fault in code and build no workaround (2026-12-27). On the iPhone Duo simulator (iOS 27.3) it is sometimes missing after folding closed with a recipe open. A plain `NavigationSplitView` does it too, and the edge swipe still goes back. Collin did not see it in about 10 folds by hand and expects Apple to fix it. | FR-006, FR-008 |

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A1 | A new folder, 019, replaces 001's User Story 3. This reverses #24's A23. | The constitution now makes a merged folder a record that isn't kept up to date, and #24 edits 002 contract files that are now pointers. | spec header |
| A2 ★ | Two panes from Android's medium width (600 dp) and iOS's regular width. From #24. | Common Android foldables report medium width when unfolded, below the 840 dp where Android shows two panes by default. Width answers whether there is room; `FoldingFeature`, like `ReservedRegion` on iOS, only says where the hinge is. A tablet has room and no fold, and a foldable sharing its screen has a fold and no room. | FR-001 |
| A3 ★ | Folding with a recipe open leaves the recipe showing. From #24. | The person was reading it. | FR-008 |
| A4 ★ | The prompt's wording. From #24. | Calm, and not an error. | Copy |
| A5 ★ | Loading, empty and error show alone on a wide window. From #24. | There is nothing to choose from. | FR-003 |
| A6 ★ | Android back never clears the selection while both panes show, and there is no close control. From #24. | The list is already visible, so there is nothing to go back to. | FR-012 |
| A7 ★ | Android's recipe-unavailable screen is removed, not kept as a fallback. Changes #24's A6. | A selection limited to loaded recipes can't produce it, and unreachable copy would keep an exception in the shared rules. | FR-018 |
| A8 ★ | The selected card is marked while both panes show. Missing from #24. | Otherwise nothing links the recipe to its card, least of all for a screen reader. | FR-005 |
| A9 ★ | The recipe list's full-screen messages avoid the hinge here; the ingredient list's don't. | Raised on #7 on 2026-12-26. This keeps the change to one destination. | FR-014, Out of Scope |
| A10 | A recipe the filter hides closes only beside the list. | 008 FR-016 decided it, and 015 repeats it. | FR-011 |
| A11 | Whether REC-054 goes is settled by a check after both platforms are built. | #7 asks for that check, and it needs real hinge geometry. | FR-017 |
| A12 | A recipe selected beside the list opens at its top, whatever the last one was scrolled to. | It is a different recipe, as when it opens as its own screen today. | FR-010 |
| A13 | Full-screen messages use the wider side of a hinge, the leading side when equal. | Most room for large text; one rule both platforms can test. | FR-014 |
| A14 | On Android the recipe becomes part of the catalog screen's state and `RecipeDetailScreen` goes. Reverses #24's A15. | Its loading and unavailable states can't occur once only a loaded recipe can be selected, and iOS already works this way. | research R5 |
| A15 | "Clear of the hinge" allows one device pixel. Found by analyze. | The platform's own container rounded to 0.2 points past the hinge in the trial. | FR-013, SC-003, research R7 |
| A16 | #145 merges into #144's branch, then #144 merges to `main`. Found by analyze. | Two merges to `main` would leave it for a while with two panes on Android only and area specs that don't match. | plan, Delivery |
| A17 | REC-054 stays on both platforms. This is the answer to FR-017 and A11. | On an iPhone Duo an active hinge crosses the recipe in some layout passes while it folds closed. No settled layout on either platform had one, and none was found on Android. FR-017 keeps the rule if either platform can reach the state. | FR-017, research T-4 |
