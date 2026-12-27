# Spec versus code audit, 2026-12-17

Scope: `specs/001-*`, `specs/002-*`, `specs/contracts/`, and the constitution, read against the tree on
`002-us2-us3-pantry-filtering`. Each finding says what the spec says, what the code does, and what was
done. Items fixed in the same change are marked **fixed**; the rest are open and tracked.

## Fixed in this change

| # | Spec said | Code did | Resolution |
|---|---|---|---|
| 1 | Ids compare as UUIDs (iOS) | Android compared raw strings; a case-only difference resolved on one platform only | **fixed** — contract states case-insensitive comparison, `mixed-case-ids.json`, both decoders and `verify-references.py` |
| 2 | Per-side fold columns (`layout.md`) | Android drew exactly one column per side; iOS grid overflowed by twice the spacing | **fixed** — shared `fold-cases.json`, both platforms assert it |
| 3 | `plan.md`/`research.md` R6: owner id in `DataStore` | `SharedPreferences` (synchronous read needed at graph build) | **fixed in spec** — recorded as a declared correction |
| 4 | `expectations.md`: decodes `recipes.json` | File is `catalog.json` since Phase 0 | **fixed in spec** |
| 5 | README: "walking skeleton… Welcome screen" | Two features built; Welcome removed | **fixed** |
| 6 | Principle VI: exactly one exemplar slice | iOS still carried Welcome | **fixed** — removed |
| 7 | `verify-copy` should gate user-facing strings | Not run in CI | **fixed** — added to the contract-checks job |
| 8 | T091a: row exposes one action, asserted in semantics tests on both platforms | Only Android asserts; iOS has no semantics harness | **fixed** — Android asserted it already; the iOS half is asserted by this change (#187), not merged yet, and T091a is ticked |

## Open

| # | Finding | Why it is open |
|---|---|---|
| A | ~~Constitution Principle III names `ArrangementView`, `onHingeChange` / `DeviceHingeContext` as the APIs layouts MUST use; `layout.md` uses `GeometryProxy.reservedRegions`.~~ **Closed 2026-12-18, no amendment needed — the finding was wrong.** Principle III names **`ReservedRegion`** itself among the iOS adaptive APIs, and its binding clause is "its own native adaptive API **rather than a hand-rolled abstraction over both**". `layout.md` uses `ReservedRegion` on iOS and `FoldingFeature` on Android; both are named in the principle, and neither is a hand-rolled abstraction. `ArrangementView` is list-detail-specific and FR-027 forbids list-detail on this screen; `onHingeChange` is unused because the geometry is read from the proxy instead. The two documents never disagreed. | **Closed.** No constitution change is owed. The earlier recommendation to amend Principle III would have edited a principle to match code that already complied with it |
| B | ~~`TODO(ANDROID_LOG_REDACTION)` in `contracts/diagnostics.md`: Android logs `recipeId` and `reason` in full while iOS redacts them. The new orphan channel is redacted on both.~~ **Closed 2026-12-27 by #185, not merged yet (PR #189, open).** Android's skip log lines carry the position and field paths only, and the TODO is gone from `diagnostics.md`. | **Fixed, not merged.** |
| C | ~~iOS lacks the recipe-unavailable state entirely (issue #8); `copy.md` carries its strings as not-yet-met~~ **Resolved 2026-12-27 in 019, not merged yet.** The recipe-unavailable state was removed from the app rather than built on iOS (PR #178, in 019's stack with #177 and #180, all open). Issue #8 is still open. | **Resolved, not merged.** |
| D | ~~001 US3 (adaptive two-pane layout at both postures) unbuilt (issue #7); 001 T043–T053 unticked~~ **Closed 2026-12-27 in 019, not merged yet.** Two panes are built on both platforms (PRs #177, #178 and #180, all open). Issue #7 is still open. | **Built, not merged.** |
| E | `IngredientFilter` on iOS uses `normalizeIngredientName`, not `folding(options:locale: nil)` as T069 said | Behaviourally proven against every fixture name and a tr_TR pass; `filtering.md` accepts either, so T069's wording was a preference, now annotated |
| F | ~~FR-016 ("filter state survives width and posture change") is asserted at the state layer on iOS (state lives in the store) but on Android only by construction (`rememberRetained`); no test rotates or resizes~~ **Closed by 002's T096 and T097.** T096 asserts that the filters survive a destination switch, and T097 that they survive the destination leaving composition and are gone after process death. No test rotates or resizes: the manifest handles those changes, so they do not recreate the activity. | **Closed.** |
| G | ~~Hinge avoidance and the claim that a camera island is kept clear by the safe area are not unit-testable; they rest on gate 6 screenshots, and no fold-posture screenshot exists~~ **Closed for iOS by PR #16 (merged)**, which captures each screen at the three iPhone Duo poses. There is still no Android fold-posture screenshot. | **Closed for iOS.** |
| H | ~~Merge gate 6 screenshots are stale for the filter controls, the owned indicator and the fold fix~~ **Closed.** The ingredient-list screenshots were retaken in `1d4ab7f`, as 002's T108 records, and screenshots are now rendered from scenarios (005). | **Closed.** |
| I | `8f1fae8` uses `Gate-7: spec-correction` for what was a scope deferral | History is published; recorded in PR #4 |
| J | Release builds: Room with `isMinifyEnabled = true` is untested. **Partly closed 2026-12-27:** CI builds the Android release app (#186, PR #190, open, not merged yet). Nobody has run the release app. | **Open:** the release app has not been run |
