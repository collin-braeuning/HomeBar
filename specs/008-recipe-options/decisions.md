# Decisions: Recipe Options — Optional Items, Units and Favorites (008)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means a call made under the agreed split; each has its reason, and
any of them can be overturned. Agent calls marked ★ change what a person sees or what the spec
promises, so they are the ones to check first.

Collin asked for the full flow with the issue's recommendations used wherever a question was
still open ("Run spec flow", 2026-12-23). Every ★ call below therefore began as a recommendation
in issue #48 and is **pending his review**. Where to find the full reasoning is in the last
column.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Widen issue #48 from optional items to one spec change that also covers each cocktail working in ml, oz or parts, and marking a cocktail as a favorite (2026-12-23). | spec Input, US1–US3 |
| O2 | Run the full Spec Kit flow, using the recommendations in issue #48 for every open question (2026-12-23). | spec Clarifications |
| O3 | Garnishes are optional for matching (2026-12-17, confirmed in 004). Kept: every line 004 made optional is marked optional in v3. | spec FR-006, research R2 |
| O4 | Don't tie UI and data layers together to fix data issues (2026-12-18). The favorites filter narrows groups in state; no view reads a store. | plan Constitution Check II, research R7 |
| O5 | Each spec is one PR; once specced, an implementation plan a Sonnet agent can follow goes on the issue (2026-12-19). | this PR, issue #48 |
| O6 | Recipe cards in the list follow the chosen unit; the control to change it is on the recipe detail (2026-12-23). | spec Clarifications run 6, FR-008 |
| O7 | On a phone, unfavoriting from the detail with the filter on leaves the detail open; side by side it closes (2026-12-23). | spec Clarifications run 6, FR-016 |
| O8 | Open the constitution amendment (A2) as its own issue and PR (2026-12-23). Confirms A2. | spec Dependencies |
| O9 | The unit is a setting of the person: changing it on one recipe's detail changes it for every recipe, so nobody has to switch each one from the default (2026-12-23). Replaces A4. | spec Clarifications run 7, FR-012 |
| O10 | Only the `optional` field can make a line optional; there is no garnish rule. A missing or malformed value means required (2026-12-23). Replaces A13. | spec FR-002, FR-005, `catalog-format-v3.md` |
| O11 | Until a person chooses a unit, every recipe shows oz, because the audience is primarily American (2026-12-24). It was ml. The catalog still stores ml. | spec FR-012, `recipe-preferences.md` U1 |
| O12 | When a unit or favorite can't be saved, the person's choice stays on screen until the app closes; a control never flips back by itself (2026-12-24, #79). Replaces the revert in A12. Built for a backend later: controls save on the device only, and a future sync works from what is saved there. | spec FR-023, `recipe-preferences.md` "A choice whose write failed", spec 011 |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | "Each cocktail works in ml, oz or parts" means a person can switch any cocktail between the three; the catalog keeps one source amount, in ml. | Authoring every recipe three times triples catalog work and lets the three drift; converting from one source can't drift. | spec Clarifications run 1, FR-008 |
| A2 ★ | The constitution's "every ingredient present" becomes "every required ingredient present", in a separate amendment PR that merges before this feature's code. | 004 already reads it that way; with a per-line flag the text should say so. Kept separate because a constitution change has its own versioning and review. | spec Dependencies, plan Constitution Check, tasks T002 |
| A3 ★ | 1 oz = 30 ml, rounded half up to the nearest quarter ounce, with fractions, never below `¼ oz`. | The bar convention; the catalog's 25 and 50 ml land on the US `¾` and `1¾ oz`; exact 29.57 ml changes nothing visible on this catalog (research R3). | spec Clarifications run 1, FR-009, `units.md` |
| A4 | Replaced by O9. Was: the unit is remembered per cocktail. | Switching every cocktail would get tiresome. The default is now O11's. | spec FR-012 |
| A5 ★ | Parts = each volume line ÷ the recipe's smallest volume line, rounded half up to the nearest half part. | Reads well for equal-parts and classic sours. Two readings worth a look: the Espresso Martini's 25 and 30 ml both read `1 part`, and the Daiquiri reads `3 : 1½ : 1`. Parts from rounded ounces was tried and is worse (`8 : 3 : 3`). | spec Clarifications run 1, research R3 |
| A6 ★ | Long drinks with a big top-up (Gin and Tonic 50 / 150 ml, Dark and Stormy 60 / 100 ml) use the same parts rule (`1 : 3`, `1 : 1½`). | One rule, no per-recipe exceptions. If one reads badly in use, a later change can let a line opt out of parts. | research R3, `units.md` cases `parts-large-top-up-*` |
| A7 ★ | The Margarita's salt rim and the Sidecar's sugar rim are optional. The Sazerac's absinthe rinse and the Penicillin's Islay float stay required. | Many people skip a rim; the rinse and the float define their drinks. Only the Margarita and Sidecar can change group as a result. | spec Clarifications run 1, FR-006, research R2 |
| A8 ★ | Favorite from the recipe detail and from each row in the list. | One tap from wherever the person is looking. | spec Clarifications run 2, FR-014 |
| A9 ★ | Favorites show through a filter that narrows 004's groups, not a new group. | Keeps "what can I make" as the main view, and a favorite that's two away still says so. | spec Clarifications run 2, FR-016 |
| A10 ★ | Favorites don't sort first within a group. | 004's order is tested and meaningful (best near-miss first); the filter covers "just my favorites". | spec Clarifications run 2, Out of Scope |
| A11 ★ | The favorites filter is off at launch and never saved. | A list that opens already filtered, with nothing saying why the Martini is missing, is confusing; a filter that resets can't cause that. | spec Clarifications run 2, FR-016 |
| A12 ★ | If preferences can't be read or saved, nothing new is shown: recipes show oz and no favorites, and the failure is logged. Controls no longer revert when a save fails (O12). | Proportionate for a convenience feature; 007's pantry notice is the pattern if this ever happens in practice. | spec Clarifications run 2, FR-023, `recipe-preferences.md` |
| A18 | The unit control is hidden on a recipe with no volume lines. | Switching would change nothing. No shipped recipe is like this. | spec Clarifications run 4, FR-008 |
| A19 ★ | `ml` is spoken as `milliliters`; every converted amount is spoken in words, never as a glyph. Changes today's spoken ml lines too. | Some voices read `ml` letter by letter and `¾` inconsistently; one spoken table fixes all units at once. | spec Clarifications run 4, FR-013, `units.md` |
| A20 | The favorites filter doesn't change next-bottle suggestions. | Suggestions answer "what should I buy", which shouldn't depend on what's on screen. | spec Clarifications run 4, FR-018 |
| A21 | When filtering hides the selected recipe, the selection clears only where the detail is beside the list. Narrowed by O7. | Beside the list, a detail for a recipe the list no longer shows is confusing; on a phone, closing it takes away the way to undo the tap. | spec Clarifications run 4, research R7 |

### Catalog format

| # | Decision | Why | Where |
|---|---|---|---|
| A13 | Replaced by O10. Was: an `optional` value that isn't a boolean or `null` skips the recipe. `"optional": false` is still valid, and the shipped catalog never writes it. | Same as every other malformed line in v2's failure semantics. | spec FR-002, `catalog-format-v3.md` |
| A14 | `measure` is replaced by a structured `amount` and `unit` (`ml` or `dash`; no unit means a count). A leftover `measure` key is a fault. | Parsing text on two platforms is a parity hazard the format can remove; every shipped measure fits (research R1). The fault stops a half-converted catalog loading quietly. | spec FR-003, research R1 |
| A15 | Amounts are whole numbers from 1 to 10000. | Every shipped amount is one, and integers make the conversion exact. Reopen if a recipe needs a half measure; that would be a version bump allowing a fixed set of fractions. | spec Clarifications run 3, research R1 |
| A16 | `garnishesOptional` is removed outright; `MatchPolicy` keeps only `isOptional(line) = line.optional`, as the one place the engine and the label both ask. | Two sources of truth for one question is what the issue set out to remove. | spec FR-005, research R5 |
| A17 | Every `ml` line, optional or not, counts when finding the base for parts. | A line's parts shouldn't depend on what the person owns. | spec Clarifications run 4, `units.md` |
| A24 | Conversion is specified as integer arithmetic (`max(1, (ml × 8 + 30) div 60)` quarter ounces; `(ml × 4 + base) div (2 × base)` half parts). | Swift's `rounded()`, Kotlin's `round()` and `Math.round` disagree on ties; integer division doesn't. Ounce ties can't occur with whole ml; parts ties can and round up. | research R3, FR-009 |
| A25 | Match fixture: v3 shapes, `garnishesOptional` removed, the two strict cases rewritten as catalog data and renamed, two cases added (15 total). `matchContractVersion` 2. | Each old case still proves what it proved; the new two pin that only the flag decides and that a required line wins over an optional one. | research R5, tasks T018 |
| A26 | v3 is written as prose in this feature's `contracts/`, as 002 did for v2. | Follows the precedent; fixtures stay in `specs/contracts/fixtures/`. | `catalog-format-v3.md` |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A22 | Favorites and the unit live in a new store, separate from the pantry, at its own schema version 1. | Adding tables to the pantry store is a schema change needing a migration on a store with real data; a new store migrates nothing and still meets "every schema change ships with a tested migration" (B2 round-trip from day one). | research R4, plan Constitution Check IV |
| A23 | Two record types, not one: a favorite record (membership, soft-deleted on unfavorite, 002's transitions) and a unit preference record (one value per owner, last write wins; O9). The issue's first suggestion of one record is not followed. | The unit belongs to the person and a favorite to a recipe, so they can't share a row. | research R4, data-model |
| A27 | Choosing oz, the default, explicitly writes a unit record (U5) rather than deleting one. | Choosing the default is still a choice; keeps the record set monotonic and sync-friendly. | `recipe-preferences.md` U5 |
| A28 | New source folders (`Units/`, `Preferences/` on iOS; `units`, `preferences` on Android) and a regenerated `project.pbxproj` on the Mac. | The store is three types that don't belong in catalog files; 006 avoided new files, here the cost is one [Mac] task. | plan Structure Decision, tasks T015, T033 |
| A29 | Android's preferences boundary emits the desired state before the database write (and the old state again on failure). | The list and detail are separate presenters on a two-pane layout; without this, FR-014's "both controls at once" would wait on a Room round trip. Found by analyze. | `recipe-preferences.md` Observe, tasks T028 |
| A30 | `specs/contracts/recipes.schema.json` still describes catalog v1 and is left as it is. | 002 didn't update it either; changing it is unrelated cleanup. Worth its own small issue. Retired by 013 (#86). | research R8 |
| A31 | New diagnostics channel "Recipe preferences store failed", no `diagnostics.md` version bump. | Same shape as the pantry channel; unversioned prose, as 006 A8. | research R8, tasks T023 |
| A32 | `scenarios.json` moves to version 3. Replaces the first answer, no bump, which held only for scenarios that add no keys. | Seeding favorites and the unit needs new keys, and both 005 and the constitution make that a bump. | research R8, R10 |
| A33 | 004's spec and match contract, and 002's v2 contract, get short "superseded by 008" notes in the spec commits; the full rewrite of 004's FR-006, SC-005 and contract is the first US1 task (T017). | Rewriting them now would make them describe code that doesn't exist on this branch yet. | tasks T017 |
| A34 | iOS's unit control is a small UIKit segmented control, not a SwiftUI segmented `Picker` (T037, research R6). | In full test runs the `Picker` sometimes exposed its segments as `ml`, `oz`, `parts` instead of the spoken names; the UIKit control takes each name from its item. Seen in tests, not checked in the running app. | `RecipeDetailView.swift` |
| A35 | The empty favorites note stands where the recipes would be. The pantry notice and "Worth buying next" stay above it. | FR-018: the filter doesn't change next-bottle suggestions, and hiding them would. | spec FR-017, FR-018 |
| A36 | Overlapping writes differ inside, not in outcome: iOS cancels a superseded write, Android runs every write in order. | Both end with the last choice saved, which is what B5 to B7 assert. | `contracts/recipe-preferences.md` |
| A37 | The iOS unit control sets its own title font and height so its labels grow with the text size (T059). Replaces the first answer, that they could not. | UIKit's segmented control does not scale its titles by itself. At the largest size in the iPhone Duo's narrow layout, `parts` is still cut off; its spoken name is unaffected. | `RecipeDetailView.swift` |

## Analyze findings (2026-12-23)

Cross-checked spec, plan, data model, contracts and tasks.

| Finding | Severity | Resolution |
|---|---|---|
| On Android two-pane, the row heart and the detail heart live in different presenters, so FR-014's "both at once" depended on a Room round trip | Medium | A29: the boundary emits the desired state first; T028, `recipe-preferences.md` |
| Every FR and SC maps to at least one task; no task without a requirement | — | None needed |
| Spec, research and tasks use "recipe unit record", "favorite record", "display unit" consistently | — | None needed |
| Constitution "every ingredient present" vs optional lines | Low (004 already reads it as required) | A2, T002 gates merging |
| `verify-*` scripts use fixed paths, so the spec-only commits break no gate; each script's extension is a task | — | T006, T011, T032, T034 |

## Second analyze (2026-12-23, against the code after #54)

| Finding | Severity | Resolution |
|---|---|---|
| Constitution amendment not open; T002 and Dependencies disagreed on what it blocks | Critical | O8; T002 gates merging only |
| New scenario keys were planned without a version bump | Critical | A32, T050, research R10 |
| A heart inside the card can't be reached by a screen reader | High | Laid over the card: FR-019, R6, T045, T046 |
| Clearing the selection would close an iPhone's detail and not an Android phone's | High | O7, FR-016, R7, T043, T047 |
| Units on list cards unspecified | High | O6, FR-008, T035–T040 |
| New fixtures had no state-layer tests, which `verify-expectations` requires | High | T009, T010 |
| JSON type mix-ups (`true` as an amount, `1` as optional, `"60"`) had no fixture | High | `line-fields-v3.json`, T007, T008 |
| Android labels optional lines by ingredient, not by line | Medium | T020 |
| T035 started the preferences observation in the wrong place | Medium | T035 follows `observePantry` |
| `verify-copy` skipped rows with several strings | Medium | `copy.md` split, T034 |
| `--check` had no v2 file left to compare with | Medium | T005 reads it from git |
| Written before #54's lint limits | Medium | Lint rule in tasks.md, file splits in T007, T009, T039, T047 |
| Spoken half parts, branch base and two Android test files out of step | Low | US2 scenario 7, plan, T001, T008 |

## Noticed, not changed

- The two equal-parts drinks use 22 ml, which is ¾ oz as a US recipe would write it; the rest of
  the catalog is UK-style 25 / 50 ml. Harmless, and the oz view now shows both as `¾ oz`.
- `specs/contracts/recipes.schema.json` is stale at v1 (A30). Retired by 013 (#86).
