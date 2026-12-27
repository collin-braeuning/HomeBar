# Decisions: Living Specs (018)

Every decision made while specifying and building this feature, in one place for review. **Owner**
means Collin decided it. **Agent** means a call made under the agreed split; each has its reason,
and any can be overturned. Agent calls marked ★ change what the spec or the constitution promises,
so they are the ones to check first.

Written on the evening of 2026-12-26 under Collin's instruction to run the Spec Kit flow on #114 and
build as much as possible. Every ★ call took the recommended option. **Collin approved
them on 2026-12-26**, after reviewing #127 and #128. The differences between rules and code (D1–D24)
are not part of that approval: they are tracked in the issues named under "The differences found".

## For Collin to review

Listed in the order worth reading. Each says what was recommended and what changes if you pick
otherwise.

| # | Call (recommended, taken) | If you pick otherwise |
|---|---|---|
| A7 ★ | **Principle I's "no spec edit as a side effect" is reconciled with the new gate 4**: recording in an area spec what the feature's own spec decided is part of implementing; deciding an area rule the feature's spec didn't decide needs an instruction. | **Leave Principle I as it is**: gate 4 and Principle I then contradict each other for every feature PR. **Drop the sentence**: agents could change rules while implementing, which is what the sentence was written to stop. |
| A12 ★ | ***Contract changes*: each versioned contract's area says what bumps its version, with a floor** (a changed result or a changed decoded shape always bumps; moving or rewording text and deleting an unread file never do). Settles 005 F1 and 013 E2. | **Literal 4.0.1 reading** ("anything under `specs/contracts/`"): adding a scenario, 013's deletion and part 3's moves would each need bumps that refuse every existing fixture for no change in meaning. **One rule for all contracts** (every added case bumps): matches units, contradicts screenshots. |
| A1 ★ | **Seven areas**: the issue's six plus **App shell** (destinations, launch and the shared load, layout rules at both postures, diagnostics, user-data store rules). | **Six**: those rules go into `recipes` or `pantry`, so one screen's area holds rules the other follows. **More** (split the recipe list from the recipe screen): they share the preferences store, the favorite, match copy and catalog states. |
| A6 ★ | **Constitution 4.1.0 (MINOR)**: adds obligations and moves where current rules are written, removes nothing. | **5.0.0 (MAJOR)** if you read "feature specs are no longer where current rules live" as redefining Principle I. The text is the same either way; only the number differs. |
| A8 ★ | **Take 013's wording fixes (013 A3), adapted** to name the area specs. | **Leave them for later**: Principle III keeps saying the domain schema is under `specs/contracts/`, which is untrue today and less true after this. |
| A9 ★ | **`AGENTS.md` holds the agent instructions, `CLAUDE.md` imports it.** Short: read the constitution and the area index first, update the areas your change affects. | **`CLAUDE.md` only**: other agents miss it. **No file, constitution only**: an agent reads the constitution only if told to. |
| A2 ★ | **`specs/areas/<slug>.md`**, index at `specs/areas/README.md`. | **`specs/contracts/areas/`**: every prose edit starts both test suites under 012 rule 1. |
| A23 ★ | **Correct `expectations.md`'s "Validation order is fixed"**, which says decoding stops at the first failure and duplicates are checked last. 002's contract, both decoders and the fixtures report every failure and let duplicates accumulate. Corrected to point at the `catalog-format` rules. | **Leave it**: a shared contract keeps contradicting the area spec and both platforms. |
| A18 ★ | **One-line pointer at the top of each merged feature's `spec.md`** (part 3), saying it is a record and linking the area index. | **No pointer**: an agent that opens 008's `spec.md` first still reads "amounts are whole numbers" as current. |
| D1–D24 | **24 differences between rules and code** (below). None was fixed; each is a decision. | |

## The differences found (decisions for Collin)

Each is recorded in its area's "Differences from the code" table with what each platform does and
the file. The ones worth looking at first:

| Area | Rule | What differs | Why it matters |
|---|---|---|---|
| app-shell | SHL-025 | **The recipe list and every full-screen state message ignore the hinge** on both platforms; only the ingredient grid and the recipe screen read fold geometry. | Constitution III: "Content MUST NOT render beneath a hinge division." #24 would fix the list; nothing open fixes the state messages. |
| recipes | REC-059 | **iOS has no recipe-unavailable state**; Android has it, with copy and a test. 002 calls it a defect; `expectations.md` says iOS can't reach it. | Parity. `verify-copy` already reports its three strings as not yet met. |
| app-shell | (constitution) | The constitution names `ArrangementView`, `onHingeChange`/`DeviceHingeContext` and `ListDetailPaneScaffold`; **neither app uses any of them** (both read reserved regions / `FoldingFeature` directly). | Principle III's "each platform MUST use its own native adaptive API". Not a rule an area can restate; recorded here only. |
| pantry | PAN-064 | iOS never reports a failed pantry read or observation; Android reports observe but not read. | Diagnostics contract. |
| pantry | PAN-063 | After a failed write Android doesn't re-read the store. | Store failure behaviour differs. |
| app-shell, pantry | SHL-034, PAN-018 | iOS posts no announcement when an empty or error state appears; Android uses polite and assertive live regions. | Accessibility parity. |
| app-shell | SHL-040 | Android logs ids and skip reasons in full (known `TODO(ANDROID_LOG_REDACTION)`). | Privacy rule in `diagnostics.md`. |
| catalog-format | CAT-016, 023, 032 | Skip-record ids, a name of only combining marks, U+0085 as blank, non-UTC timestamps: each platform differs or both accept more than the rule. | Contract parity on edge input; no shipped data reaches them. |
| recipes | REC-020 | A card's spoken ingredient list is joined with a locale "and" list on iOS, commas on Android. | Copy parity; no spec fixed it. |
| screenshots-and-ci | SCI-021, SCI-017 | Android's renderer checks less than iOS's when a scenario names an id missing from its catalog, and decides "loading" by the variant name. | A bad fixture scenario renders the wrong screen silently. |

The rest (SHL-009, SHL-024, PAN-008, PAN-017, PAN-029, PAN-041, PAN-059, MAT-012/020, MAT-026,
UNT-024) are small or unreachable today; each area says why.

**Tracked in** (2026-12-26, grouped by fix, since several cross areas): #168 accessibility, #169 pantry
failures, #170 screenshot tooling, #171 edge cases, #172 rules to correct. #7, #8 and #12 already
covered SHL-025 (the recipe list only), REC-059 and SHL-040. MAT-026 is a measurement still to make,
not a defect (004 T031).

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | #114's proposal: one living spec per area, always current; each rule names the feature that last changed it; feature folders are the record of one change; every feature PR updates the areas it affects; parts #115, #116, #117 in that order; start after the open stack (#55 to #112). | issue #114, spec Input |
| O2 | Run the full Spec Kit flow, build as much as possible, be extra thorough cross-referencing specs and the constitution, stack after the open PRs (2026-12-26). | spec Input |
| O3 | Operating model (2026-12-18 to 12-25): full flow with a decisions record; implementation calls recorded; product calls taken with the recommended answer when away and marked ★; one spec per PR; a plan a Sonnet agent can follow on the issue with the "has plan" label; stories broken into sub-issues, each stacked PR closing its own. | this file, the PRs, the issues |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Seven areas. | research R1 | spec Clarifications run 1, format contract |
| A2 ★ | `specs/areas/`, index `README.md`. | research R2 | FR-002 |
| A3 | Permanent rule ids, prefix and three digits, never reused. | Comments and tests can cite a rule that survives later changes (research R3). | FR-005, format contract |
| A4 | `*(changed in NNN)*` or `*(changed in #NN)*`. | The issue's own example; PR numbers cover changes with no folder (#37, #60, #4). | FR-004 |
| A5 | Machine-read tables copied with shapes unchanged; scripts move in part 3. | research R4; keeps parts 1 and 2 free of any CI change. | FR-006, FR-014 |
| A11 | `expectations.md` and `diagnostics.md` stay under `specs/contracts/`. | They already span areas and are current (apart from A23); moving them would rename what `verify-expectations` reads for no gain. | FR-013 |
| A13 | Differences are recorded, never resolved, in area specs. | The issue says so, and the owner decides which side is right. | FR-007 |
| A14 | Open spec PRs get a cross note on their issues that, under 4.1.0, they update the areas when built. | research R8 | the issues |
| A21 | #12 is covered by the area check, not closed here. | Part 2 compared 001 and 002 with the code (the issue's suggestion), but #12 is your board item; close it if the recorded differences are enough. | #12 note |
| A22 | Each area records the date and commit it was checked at (2026-12-26, ead837c). | So a later reader knows how old the comparison is. | format contract |

### The constitution (part 1)

| # | Decision | Why | Where |
|---|---|---|---|
| A6 ★ | 4.1.0. | research R5 | FR-008 |
| A7 ★ | Principle I reconciliation. | research R5 | FR-009 |
| A8 ★ | 013's wording, adapted. | research R5 | FR-010 |
| A12 ★ | What bumps a contract version. | research R5 | FR-010, FR-015 |
| A15 | The list of areas lives in the index, not the constitution. | Adding or splitting an area shouldn't need an amendment. | format contract, "The areas" |
| A16 | A transition sentence: until an area is written, its feature folders stay authoritative. | Parts merge one by one; between the amendment and the last area, some areas don't exist yet. | constitution Principle I |
| A24 | `AGENTS.md` and the plan template are not in the amendment PR. | Governance: an amendment is standalone. They ride in the index PR. | plan "Parts" |
| A30 | A merged feature folder is not kept up to date, but may be corrected where the record is wrong or annotated to point to what replaced it. Its decisions are never rewritten to match later behaviour. | Approved by Collin, 2026-12-26. A flat "MUST NOT be edited" also banned harmless corrections and needed an exception for #117's own pointers. | FR-009, constitution Principle I |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A9 ★ | `AGENTS.md` + `CLAUDE.md` import. | research R6 | FR-012 |
| A10 | Plan template gains "Area specs this changes". | research R6 | FR-012 |
| A17 | Old contracts become stubs naming the area specs and the `git log -p -- <path>` command that shows their full text. | 014's own stubs set the pattern; a command keeps working when a rebase or squash changes commit ids. | FR-017 |
| A18 ★ | One-line pointer on merged features' `spec.md`. | See review table. | FR-017 |
| A19 | `specs/data/iba/` and `specs/data/ci/path-cases.json`. | research R7 | FR-018 |
| A20 | Path rules unchanged. | research R7 | FR-019 |
| A25 | Part-2 sub-issues are sub-issues of #116, not #114. | #114 then shows its four parts; #116 shows its eight. Both are sub-issues as you asked. | issues #119–#126 |
| A26 | A spec sub-issue, #118, closed by the spec PR. | The linked-issue check needs a `Closes`; 014's #106 set the pattern. | #118 |
| A27 | `verify-copy` reads only `## Copy` in each area. | Area specs have other tables; restricting avoids false copy rows (research R4). | FR-014 |
| A28 | The seven areas were drafted in parallel by helpers working from one brief and the format contract, then checked by script for dropped strings, rows and fixtures. | Seven independent documents; the format contract keeps them uniform. | research R4 |
| A31 | The spec template gains a mandatory "Current rules this builds on" section, and the tasks template a task that updates the area specs. The skill files stay as Spec Kit ships them. | Approved by Collin, 2026-12-26. Spec Kit's commands read only the current feature's folder and the constitution, so nothing sent `/speckit-specify` to the area specs. A Spec Kit upgrade may replace skills and templates; check the templates after one. | FR-012 |

## Found while building part 3 (#117)

| # | Finding | What was done |
|---|---|---|
| A29 | This folder's format contract would be edited every time an area is added, but feature folders are frozen after merge. | Moved to `specs/areas/writing-an-area.md`; a stub stays here. |
| F1 | The adaptive grid column rule (`max(1, floor((w + 12) / 292))`) was in no area: `pantry` and `app-shell` each pointed at the other. | Added as PAN-065, tagged 002. |
| F2 | Android's debug launch (`startRecipe`, `startDestination`) uses in-memory recipe preferences; SCI-038 says the app starts with its own stored data. | Recorded as a Differences row in `screenshots-and-ci` (25 differences in all). |
| F3 | A KDoc example in `RecipeDetailUi.kt` gave the spoken line as "2 oz Gin"; measures are spoken in words (UNT-019 to UNT-021). | Comment fixed to "2 ounces Gin". |
| F4 | Some `@Test` names carry feature ids (`ShippedCatalogTests`, `IngredientsPantryFeatureTests` and others). | Left: renaming tests is code, not a comment. |
| F5 | The exact results of nine catalog fixtures were only in 002's old table, which was out of date for three of them (`multiple-failures`, `accumulation-edges`, `dangling-reference`). | Added to `expectations.md` from the current fixtures and both platforms' tests (T038). |

Every verify check was broken once in its new source and failed (exit 1, or 2 for a missing Copy
section); the table is in #117's pull request.

## Analysis (speckit-analyze, 2026-12-26)

| # | Severity | Finding | What was done |
|---|---|---|---|
| E1 | High | Principle I (no spec edit as a side effect) contradicts the new gate 4 as drafted. | A7. |
| E2 | High | `expectations.md` contradicts 002, both decoders and the fixtures on validation order. | A23. |
| E3 | Medium | `ci-changed-areas.py` doesn't parse the path-rule table; it only checks `pathRulesVersion`. #117 assumed a table parser. | Part 3 repoints the version check; the table in the area spec is for readers, as it was in 012. Recorded in the area. |
| E4 | Medium | 008's `units.md` lists 43 unit cases; the fixture has 63 (014 T003 ticked without the rows). | The `units` area lists all 63 (its Shared fixtures). |
| E5 | Medium | 005's debug-launch replacement (`-scenario`, US3) is specified but unbuilt; 006 documents the old arguments. | Areas describe the old arguments as current and list 005 US3 under Not built yet. |
| E6 | Low | `filtering.md`'s case table omits two names the fixture includes. | The `pantry` area takes the fixture as the assertion. |
| E7 | Low | `docs/screenshots/README.md` gives a file-name template no file follows. | Recorded in `screenshots-and-ci`; a one-line docs fix for part 3. |
| E8 | Low | `scripts/convert-catalog-v3.py --check` fails on the current catalog and nothing runs it. | Recorded in `units`; left alone (not in scope). |
| E9 | High | FR-017 would turn this folder's own format contract into a stub with no home for its text, though every new area edits it. | FR-001, FR-017, T025: it moves whole to `specs/areas/writing-an-area.md` in part 3. |
| E10 | High | SC-003's grep misses citations without a path, such as `004 FR-014`, so it could pass with FR-016 unmet. | A second grep in SC-003, T024, T029 and the quickstart. |
| E11 | High | `.specify/feature.json` still named 014, so Spec Kit commands read and wrote 014's folder. | Points at 018. |
| E12 | Medium | The plan said parts 1 to 10 change no check's input; part 8 edits `expectations.md`. | Plan, "Merging", corrected. |
| E13 | Medium | FR-017 and A17 asked for a commit id in each stub; a rebase or squash would make it useless. | A `git log -p` command instead. |

No critical findings remain open.
