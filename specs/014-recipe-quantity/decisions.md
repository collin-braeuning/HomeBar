# Decisions: Recipe Quantity and a Recipe Screen That Fits a Tablet (014)

Every decision made while specifying this feature, in one place for review. **Owner** means Collin
decided it. **Agent** means a call made under the agreed split; each has its reason, and any of
them can be overturned. Agent calls marked ★ change what a person sees or what the spec promises,
so they are the ones to check first.

This spec was written overnight on 2026-12-25 while Collin was asleep, under the instruction to run
the Spec Kit flow on every board item without a plan. Every ★ call took the recommended option and
is **pending Collin's review**.

## For Collin to review

Listed in the order worth reading. Each says what was recommended and what changes if you pick
otherwise.

| # | Call (recommended, taken) | If you pick otherwise |
|---|---|---|
| A3 ★ | **Count nouns go plural.** `1 Sugar cube` × 2 reads `2 Sugar cubes`; `1 Egg white` × 2 reads `2 Egg whites`. A small fixed rule (consonant+y → ies; s/x/z/ch/sh → es; else s) on the line's last word, only for a count the catalog wrote as 1. | **Leave words alone**: drop the rule and six fixture cases; the screen shows `2 Sugar cube`. **Plural in the catalog**: a catalog format change (collides with #84 and #50) instead of the rule; always right, including irregular nouns. |
| A5 ★ | **Two columns at a recipe area of 600 or more**, the window size class compact/medium breakpoint, on the width the recipe actually has. Phones in landscape (874 pt, 891 dp) get two columns too. | **Only at the expanded class (840)**: phones in landscape and small tablets stay one column; iPad portrait (1032 wide here) still splits. **Never on phones**: would need a device or idiom check, which the constitution forbids; it would have to be expressed as a larger breakpoint instead. |
| A6 ★ | **No steps on a wide screen: ingredients stay in the leading column**, trailing side empty, so the lines don't stretch. | **Full width**: simpler, but brings back the stretched look the issue complains about on 4 shipped drinks (Old Fashioned, Negroni, Gin and Tonic, Dark and Stormy). **A capped readable width, centred**: a third layout to specify and test. |
| A2 ★ | **Copy**: control `Quantity`; buttons `Decrease quantity` / `Increase quantity`; value `1 drink` / `<n> drinks`; only the number is drawn between `−` and `+`. | Other words (`Servings`, `Fewer`/`More`, `×2`) change `copy.md` and both string tables only. A visible caption next to the number would add a string and a layout line. |
| A7 ★ | **When quantity resets**: every time a recipe is opened (from the list, after going back, or picking another recipe where list and detail are side by side). Kept through unit changes, favorite taps, rotation, fold, resize, backgrounding. | Resetting on a unit change would lose the person's number mid-pour; keeping it across recipes contradicts your "starts at 1 each time a recipe is opened". |
| A1 ★ | **Quantity means drinks** (servings of the recipe as written); steps aren't rewritten for a batch. | "Batch" wording or step changes are new copy and new behaviour, out of this issue's scope. |
| A9 ★ | **Order and stacking**: unit control first, quantity after it on the same line; quantity wraps below when they don't fit. | Quantity first, or quantity on its own line always; a layout-only change. |
| A8 ★ | **Lines with no amount never change** at any quantity, including `A splash of`, `A pinch of` and `Top with`. | Multiplying vague measures ("a few more dashes") would need new wording per measure. |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Scope of #82 (from the review of #75): a quantity control on the recipe screen from 1 to 4; the unit control only as wide as it needs; on a tablet, ingredients and steps side by side, a recipe with no steps showing only its ingredients; quantity shows even when the unit control is hidden (dashes, counts); iOS and Android with tests; VoiceOver and TalkBack names; new phone and tablet screenshots; amend 008, `units.md` and its shared test cases. Not included: the list beside the recipe (#7), quantities above 4. | spec Input, US1, US2, Out of Scope |
| O2 | Parts are multiplied too, although the ratio is the same, so the control always does something visible (2026-12-24). | spec Clarifications run 1, FR-003 |
| O3 | Quantity multiplies the amount shown: ¾ oz × 4 = 3 oz, 1½ parts × 2 = 3 parts (2026-12-24). | FR-003, `units-quantity.md`, research R1 |
| O4 | Quantity starts at 1 each time a recipe is opened and isn't saved, unlike the unit (2026-12-24). | FR-001, research R5 |
| O5 | Recipe cards in the list don't change (2026-12-24). | FR-007 |
| O6 | Parts keep the current rounding to the nearest half; whole-number parts were considered and dropped (2026-12-24). | FR-004, Out of Scope |
| O7 | Operating model (2026-12-18 to 12-25): run the full flow with a decisions record; make implementation calls and record them; take recommended answers for product questions overnight and mark them ★; one spec per PR; an implementation plan a Sonnet agent can follow goes on the issue; the issue gets the "has plan" label (posted by the parent session). | this file, the PR, issue #82 |
| O8 | Steps don't state an ingredient's amount; they name it, and the ingredient line carries the amount (2026-12-26). Five steps changed. | FR-019, T044 |
| O9 | Measured water and ice become ingredients that are always owned and hidden from My Ingredients (2026-12-26). Its own issue, #164, after this feature. | FR-019, #164 |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Quantity counts drinks; spoken `drinks`. | It's what "make 2" means at a home bar; the steps (shake, strain) don't change meaning. | spec Clarifications run 1, Assumptions |
| A2 ★ | Copy as in "For Collin to review"; the number alone is drawn. | Matches the issue's `- 1 +`; the name and value carry the meaning for assistive technology. | `contracts/copy.md`, FR-009 |
| A3 ★ | Plural rule for counts written as 1. | Three shipped lines would otherwise read wrongly at every quantity above 1, and the issue names sugar cubes. A catalog plural is the clean alternative but costs a format version for three lines (research R2). | FR-006, `units-quantity.md` |
| A4 | Quantity shows when any line has an amount; hidden only when none has. | With no amounts it would change nothing (008 A18's reasoning for the unit control). No shipped recipe lacks amounts. | FR-002 |
| A5 ★ | Two columns at a recipe area ≥ 600. | The size class boundary both platforms use; landscape phones benefit too. | FR-012, `detail-layout.md`, research R4 |
| A6 ★ | No steps: leading column only. | Keeps the "don't stretch" promise for 4 shipped drinks. | FR-014 |
| A7 ★ | Reset on every open; kept otherwise. | O4, read literally; keeping through rotation and fold is what "opened" excludes. | FR-001, research R5 |
| A8 ★ | No-amount lines unchanged; #50's amount-less measures too. | Nothing to multiply; consistent with how units treat them. | FR-003, `units-quantity.md` "If #50 lands first" |
| A9 ★ | Unit control first, quantity after; quantity wraps below. | Reads left to right as "how" then "how many"; the unit control is the wider of the two, so it keeps the first line. | FR-011 |
| A15 | Name, descriptor and status above both columns; #85's source line below both. | They describe the whole recipe, and 009's spec puts the source last on the screen. | FR-012, research R9 |
| A16 | Ingredients and controls are read before steps in two columns (each column its own accessibility container / traversal group). | Without it both screen readers may read across visual rows, mixing an ingredient with a step. | FR-016, `detail-layout.md` |
| A17 | Text size doesn't change the column decision. | Columns are 272 or wider at the breakpoint and everything wraps; a text-size rule would be a third input to test for little gain. | FR-012, `detail-layout.md` |

### How it is specified

| # | Decision | Why | Where |
|---|---|---|---|
| A10 | 008 is amended through a **new 014 feature folder** that owns the stories, decisions and screenshots, with the contract change written as a proposal (`contracts/units-quantity.md`); implementation tasks fold it into 008's `units.md` and change 008's Out of Scope line in the implementation PR. Not edited in place in this spec PR. | 008 is merged and describes built code (gate 4): editing it now would make it describe a quantity nothing implements, which is what 008's own A33 avoided for 004. One normative units contract stays (no second arithmetic document to drift), and `verify-unit-coverage.py` needs no new path. The overnight brief also forbids editing another feature's spec from a spec PR. | research R3, tasks T002, T003 |
| A11 | `unitContractVersion` is the next number at build time: 2, or 3 if #50's amendment merged first. Same for whichever lands second. | Both amendments add cases and change no existing result, so they compose; only the number and the `hasAmount` key collide. | research R3, tasks T001, T003 |
| A12 | Quantity is a parameter of the formatter with a default of 1. | Cards and every existing call stay unchanged (O5), and `n = 1` is 008 by construction. | research R1, tasks T005–T008 |
| A13 | The column rule reads the **recipe area's width** with the size class breakpoint, not the window's size class. | After #7 the detail is a pane narrower than the window; the window's class would still say expanded and squeeze two columns into a narrow pane. Today the two are the same width, so nothing differs until #7. Still "adapt to the window given", never device identity. | research R4, FR-012 |
| A14 | With a qualifying hinge, columns split at its reported edges (002's rule); a side under 280 makes the hinge not apply (recorded limit). | Constitution III and 002 `layout.md`: from reported geometry, never the screen's middle. | `detail-layout.md` |
| A21 | Screenshots need a new scenario key `quantity` and so a `scenarios.json` `schemaVersion` bump (4, or the next free number); seeded through `pendingQuantity` (iOS) and `RecipeDetailScreen.initialQuantity` (Android). | 005's rule: adding a key is a bump (008 A32 precedent). The seed affects only the scenario's own detail, so a person never sees it. | `contracts/scenarios-quantity.md`, T035 |
| A22 | Re-render all four recipe-detail scenarios at both sizes on both platforms, add `recipe-detail-quantity` (Old Fashioned × 2), retake the three iPhone Duo recipe-detail captures. Recipe list images unchanged. | Gate 6: every touched screen. Old Fashioned × 2 shows a volume, a plural count, dashes and an unmeasured line, and has no steps (A6) at expanded. | research R8, T038, T039 |
| A23 | Every unit fixture case gains `hasAmount`; lines may carry `name`/`preparation` and expected `line`/`lineSpoken` for the plural cases. | `hasAmount` is a new per-recipe output and should be asserted everywhere, not only in new cases; the plural rule is about line text, so its cases assert whole lines through the screens' own functions. | `units-quantity.md`, T004, T009, T010 |
| A24 | A new shared fixture `detail-layout-cases.json` for the column decision, excluded from `verify-expectations` like `fold-cases.json`. | Hinge avoidance can't be unit-tested in pixels (002), but the decision can, and a shared fixture keeps both platforms' rule identical. | `detail-layout.md`, T023 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A18 | iOS: `quantity` lives in `CatalogFeature.State`, with `quantityDecreased`/`quantityIncreased`, reset in `.select` (different id), `.deselect` and `apply`. | The detail has no reducer of its own; Principle II forbids view-held state. | research R5, T013 |
| A19 | Android: `rememberRetained` in `RecipeDetailPresenter`, keyed by the screen instance. | Survives rotation and fold, dropped on pop; `rememberSaveable` would survive process death, which would be "saving" it (O4). | research R5, T014 |
| A20 | Both controls built from plain buttons and a hidden number, the value reported on each button; no SwiftUI `Stepper`, no hand-rolled adjustable element. | `Stepper`'s VoiceOver exposure is unverified here and 008 A34 found a SwiftUI control misreporting names; this way every name and value is asserted by the existing accessibility harnesses. Material 3 has no stepper. | research R6, T015, T016 |
| A25 | Unit control: hug its content and cap at the proposed width (iOS `sizeThatFits`, hugging); drop `fillMaxWidth()` (Android). | Those two lines are what stretch it today. A37's text-size handling is kept. | research R7, T029, T030 |
| A26 | Android's hinge helper moves from `IngredientsUi.kt` to `ui/FoldBounds.kt`. | Two screens now read the hinge; one implementation keeps 002's filter rule in one place. | T028 |
| A27 | Two implementation parts (spec; then everything), with a documented cut point if Collin wants three. | Quantity and layout touch the same screen; separate PRs would re-render every recipe-detail image twice for gate 6. | plan "Parts" |

## Analyze findings (2026-12-25)

Cross-checked spec, plan, research, data model, contracts and tasks.

| Finding | Severity | Resolution |
|---|---|---|
| Clarification said columns are "at least 288" at the breakpoint; the contract's arithmetic gives 272 (`(600 − 32 − 24) / 2`) | Medium | Spec and A17 corrected to 272 |
| Plan's file list cited task numbers from a draft of tasks.md | Medium | Plan rewritten against final T001–T041 |
| A layout fixture case named "still-splits" expected `single` | Low | Renamed `fold-narrow-area-single` |
| FR-018 (screenshots) and FR-017 (amend 008) had no task until T002/T003/T035/T038/T039 were cross-referenced | — | Mapped; every FR and SC has a task (table below) |
| `verify-copy.py` reads two strings, not `<plurals>`, for Android counts | Low | T012 follows `match_finishes_one`/`_many` |
| Research said 13 recipes have 3+ steps and 5 have none | Low | Corrected to 16 and 4 from the shipped catalog |
| `scenarios.json` version may collide with #62 (spec 015), planned the same night | Low | A21: next free number at build time; T001 checks |

Coverage (requirement → tasks): FR-001 T013, T014, T019, T020 · FR-002 T005, T006, T014, T017,
T019 · FR-003 T003–T010 · FR-004 T004 cases · FR-005 T013–T016, T019–T022 · FR-006 T004, T007,
T008 · FR-007 T007, T008 (cards untouched), T011 · FR-008 T009–T011 · FR-009 T012, T015, T016,
T021, T022 · FR-010 T029, T030, T033, T034 · FR-011 T015, T016, T033, T034 · FR-012 T024, T025,
T031, T032 · FR-013 T023, T026, T027 · FR-014 T024, T025, T033, T034 · FR-015 T024, T028, T031,
T032, T038 · FR-016 T031–T034 · FR-017 T002, T003 · FR-018 T035, T038, T039 · SC-001 T011 ·
SC-002 T009, T010, T026, T027 · SC-003 T013, T014 · SC-004 T038, T039 · SC-005 T021, T022, T033,
T034, T040.

Left open: none blocking. The Android hinge path has no committed screenshot (no Android foldable
in the gate 6 set); it rests on the fixture and on 002's identical rule (research R8).

## Second analysis, on top of the IBA catalog (speckit-analyze, 2026-12-25)

Run again before building, against the 90-drink catalog and catalog format 5. Collin was away, so the fixes
were applied with the recommended option; ★ marks the ones to check.

| # | Severity | Finding | What was done |
|---|---|---|---|
| D1 ★ | High | Three steps name an amount that isn't on an ingredient line (Canchanchara, Mint Julep, Zombie), so at quantity 2 the drink would come out wrong. | Those steps say "per drink" (A28, FR-019, T042). Alternative: a note under the steps whenever the quantity is above 1. |
| D2 | High | The arithmetic was written for whole amounts. Lines now hold quarters, half ml, spoons, drops and shots. | Rewritten; six cases added (20 in all); `unitContractVersion` 3. |
| D3 | Medium | Ranges and "a few dashes" were covered, but 010 dropped them. | Removed. |
| D4 | Medium | The examples used the old recipes (Daiquiri with syrup, 60 ml Old Fashioned, 24 drinks). | Updated to the IBA's. |
| D5 | Medium | The no-steps layout (A6, FR-014) was checked on the Old Fashioned, but every shipped drink now has steps. | Kept, since custom cocktails (#64) may have none. Checked with a recipe built in a test; no screenshot shows it. |
| D6 | Medium | T011 compared a line with itself, so it couldn't fail. | It now checks that the number at 4 is four times the number at 1, and that existing expected text is unedited. |
| D7 ★ | Medium | One large build PR goes against small stacked PRs with a sub-issue each. | Split into four parts (plan "Parts"), replacing A27. Screenshots come once, in part 4, so parts 3 and 4 merge together. |
| D8 | Note | The plural rule now applies to five lines: `Sugar cube` in three drinks, the Pisco Sour's `Egg white`, the Caipirinha's `Lime`. All come out right. | Listed in `units-quantity.md`. |

No constitution conflicts. All 19 requirements have a task.

| # | Decision | Why | Where |
|---|---|---|---|
| A28 | The Canchanchara's and Mint Julep's water and the Zombie's ice say "per drink" in their step, until #164 replaces that (O9). | They have no ingredient line to carry the amount, steps don't follow the quantity (A1), and two words keep them right at every quantity. | FR-019, T042 |
| A29 | At a hinge, the name, descriptor, status and source line stay within the leading column. Found while checking the iPhone Duo images: they were full width, so by estimate at least 15 of the 90 descriptors would have run under the hinge when partially open. | Constitution III: content must not render beneath a hinge. Every other layout is unchanged. | FR-015, `detail-layout.md`, T043 |
| A30 | Android's minus icon is a small drawable, `ic_remove.xml`. | `material-icons-core` has no `Remove`, and the extended set would be a new dependency for one icon. | T016 |
| A31 | The unit control's new width (T029, T030) was built with the quantity control, in part 3. | At full width, the two could never share a line. | plan "Parts" |

## Related items

| Item | Relation | What to watch for |
|---|---|---|
| #85 / PR #88 (source line, part 3 of #49) | Same screen, same two files (`RecipeDetailView.swift`, `RecipeDetailUi.kt`) | Whichever merges second places the source line after the columns container, full width (T031, T032). Small textual merge conflict at the end of the content stack |
| #7 / PR #24 (two-pane list and detail) | Same screen family; the detail becomes a pane | No change needed here (A13). #7's plan predates 008 and this; its screenshots will show columns inside the detail pane. A dated note for #7 is in this item's summary for the parent to post |
| #50 / PR #55 (IBA catalog, spec 010) | Same contract (`units.md`), fixture and formatters | Version number (A11); quantity rules for half ml, spoons, ranges, amount-less measures (`units-quantity.md` "If #50 lands first"); the plural rule skips ranges. A dated note for #50 is in this item's summary |
| #49 / #84 / PR #87 (catalog format v4) | Catalog format; this feature doesn't change it | If A3 is overturned in favour of a catalog plural, that field belongs in the next format version, alongside #84/#50 |
| #14 / PRs #18, #27 (components, "beautify") | #27's plan includes detail-screen colours | Colours only; no structural conflict. A restyle should keep the controls row and columns |
| #62 / spec 015 (recipe list filters) | Likely adds `scenarios.json` keys | Next free `schemaVersion` goes to whichever lands second (A21) |
| #8 (iOS recipe-unavailable state) | Same screen, a state with no recipe | No controls there; nothing to do |
| #12 (spec-vs-code audit) | Audits 001/002 drift | None; 014 is new |
