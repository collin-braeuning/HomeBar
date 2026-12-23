# Decisions: State-Driven Screenshots (005)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means an implementation-level call under the agreed split; each has its reason, and any
of them can be overturned. Agent calls marked ★ change what the screenshots show or what the
spec promises, so they are the ones worth checking first. Where to find the full reasoning is in the last column.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Rendered images **replace** the twelve running-app gate 6 captures. The nine iPhone Duo posture shots stay device captures. (2026-12-19) | spec Clarifications |
| O2 | The first contract ships 11 scenarios (32 images): today's 3 screens at both sizes; the recipe list and ingredient list empty, failed and loading at compact size; the ingredient list with a sample pantry and with a filter (spirits, owned only) at both sizes. (2026-12-19) | spec FR-016, `scenarios.json` |
| O4 | **Scenario names say what the image shows.** `ingredient-list-owned` becomes `ingredient-list-marked`; `ingredient-list-filtered` (Spirits plus owned-only) is removed, replaced by `ingredient-list-owned-only` (owned filter alone, both sizes) beside issue #20's `ingredient-list-category`. Reverses A31 and A32 below. (2026-12-21) | spec "Session 2026-12-21: names and timing", FR-016, `scenarios.json` |
| O5 | **A scenario may apply its filters after load** (FR-018), so a fault that needs a change after first layout can show in a render. `ingredient-list-category` uses it. Adding the key bumps the contract to version 2 on both platforms. Prompted by issue #36, which the filtered image could not show. (2026-12-21) | spec FR-018, SC-007, contracts/scenarios.md |
| O6 | **FR-018 stays in this feature and PR #23**, rather than moving to a spec and pull request of its own. (2026-12-22) | spec "Session 2026-12-22: filters after load, planned" |
| O7 | **Drop the spec-before-code rule.** Constitution 4.0.0 (PR #43, issue #42) removes merge gate 7 so spec and code can be written in tandem; this session's 005 commits rely on it. (2026-12-22) | PR #43 |
| O8 | **A48 and A50 confirmed**: the debug launch applies an after-load scenario's filters after load, and Android's `ingredient-list-category` image is not expected to change, with any difference noted in the PR rather than failing anything. (2026-12-22) | spec "Session 2026-12-22: filters after load, planned" |
| O9 | **SC-007 removed; no scroll step in the iOS renderer.** The without-fix render does not show issue #36, though the running app does. The pipeline is an improvement, not a guarantee that every fault is caught. After-load filters stay. (2026-12-22) | spec SC-007, research R13, T055 |
| O3 | **Local only.** Screenshots are rendered and refreshed on a contributor's machine so a human reviewer can see what the app looks like now. CI does not render, upload, report on or pull them. (2026-12-21) | spec Clarifications (2026-12-21), FR-010 |

## Agent decisions

### What the feature is

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Generate pictures only; never fail a build on a pixel difference. The pull request's diff of `docs/screenshots/` shows what changed. | Constitution v2.0.0 removed snapshot assertions because reference images churn. A failing visual gate would be its own MINOR amendment. | spec FR-012, research R2 |
| A2 | No constitution amendment. | Gate 6 asks for current screenshots at both sizes, not for a running app; Principle V says snapshot tests are not required, not forbidden. | plan Constitution Check |
| A3 | Scenarios are defined once in `specs/contracts/screenshots/scenarios.json`, read by both platforms. | Principle III puts shared meaning in versioned contracts; it is what makes the iOS and Android pictures show the same data. | spec FR-002, contracts/scenarios.md |
| A4 | A scenario names **inputs** (catalog, pantry, filters, open recipe, destination), and each platform runs its real reducer or presenter to get the state. No hand-built state. | A hand-built state can show something the app can't reach, and iOS derives the filtered list inside the store. This still sets state with no UI interaction, which was your original point. | spec FR-004, research R6 |
| A5 ★ | Render the app's root at the scenario's destination, including tab bar or navigation, without device chrome. | Adaptive navigation is part of what gate 6 shows. | spec Clarifications |
| A6 ★ | Render the window at its initial scroll position, not the full scrollable list. | Matches what a person sees and today's shots; a full list would change whenever a recipe is added. | spec FR-007 |
| A7 | Catalogs come from the bundled catalog or the existing fixtures (`empty-catalog.json`, `not-json.json`); a `pending` source shows the real loading state. | No new catalog data to keep in parity; `expectations.md` already defines those outcomes. | spec FR-003 |
| A8 ★ | Fold postures are not rendered; the iPhone Duo shots stay device captures. | iOS reads folds from hardware geometry a rendered view can't fake, and doing it on Android only would break parity. `fold-cases.json` already tests the logic. | spec Clarifications |
| A9 | Window sizes match today's devices: iOS 402×874pt @3x and 1032×1376pt @2x; Android 411×891dp xxhdpi and 1333×800dp hdpi. | The switch changes how images are made, not which windows they show. | spec FR-006, `scenarios.json` |
| A10 ★ | File names keep the existing schema; rendered images use the width as the device field (`ios_402pt_…`, `android_411dp_…`). | A reader tells rendered images from device captures by name alone, and the refresh can never delete a device capture. | contracts/scenarios.md |
| A11 ★ | Out of scope: dark mode, large text, other locales. | Each is a later scenario dimension, not a new mechanism (Principle VII). | spec Assumptions |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A12 | Android renders with **Roborazzi** on the existing Robolectric setup. | The module already runs Robolectric with Compose and display qualifiers. Paparazzi has no Activity, so the ingredient list's window-info call has nothing to ask, and it would be a second renderer. | research R3 |
| A13 | iOS uses a ~50-line in-repo renderer, **not** swift-snapshot-testing. | Snapshot libraries are built to record-then-assert and report a recording as a failure; generation-only is less code without them, and it adds no package. `ImageRenderer` can't draw `List`/`TabView`. | research R4 |
| A14 | iOS renders host on iPhone 18 Pro, not iPhone Duo. | An unfolded Duo can report its hinge to any window, which would put a fold gutter into a no-fold image. | research R5 |
| A15 ★ | *Reversed 2026-12-21 by O3.* Committed images come from local renders. `make screenshots-copy` copies each platform's render from `.build/screenshots/` into `docs/screenshots/`: iOS on the Mac, Android on the Windows PC. | O3. The two platforms' toolchains live on different machines, so the copy works one platform at a time and never touches the other's images. | spec FR-010, research R7 |
| A18 | A provenance manifest (`docs/screenshots/manifest.json`) records, per platform, the commit, whether the tree had uncommitted changes, the machine's OS, the toolchain and the contract version. | Renders from different machines can differ slightly, so a reviewer needs to know where each platform's pictures came from. Today's README says the Duo shots' source commit "is not recorded"; this fixes that for rendered images. | spec FR-011, data-model |
| A20 | Screenshot tests live in their own iOS target and scheme and an excluded Android package. | 32 renders would slow every test run; a render failure should name itself. | research R8 |
| A21 | Android gets one new seam, an initial-criteria input on `IngredientsPresenter`; `debugStartRecipeId` becomes a constructor parameter. iOS uses its existing state input fields. | Circuit presenters own their state, so inputs go in through constructors; this is the documented TCA/Circuit asymmetry. | research R6 |
| A22 ★ | One debug launch argument, `-scenario <id>`, replaces `-startDestination` and `-startRecipe`; scenario data ships in debug builds only and never touches the stored pantry. | One name per state for rendered and captured pictures. | spec FR-014/015, research R9 |
| A23 | Determinism: animations off, `en_US`, UTC, light mode, default text size. | Same input, same image (SC-003). | research R10 |
| A24 | Feature numbered **005**. | 003 and 004 are taken by open PRs #18 and #15. | — |
| A25 | Owned and filter scenarios wait for PR #17; the debug launch waits for PR #16. | Both add code these steps build on. | spec Assumptions, tasks Dependencies |

### Local refresh (2026-12-21, after O3)

| # | Decision | Why | Where |
|---|---|---|---|
| A26 | The copy works per platform and updates only that platform's entry in `manifest.json`. | iOS and Android are rendered on different machines and may be refreshed in different commits. | spec FR-010, research R7 |
| A27 | The copy refuses, copying nothing, when the render is missing any image the contract lists for that platform. Extra files in the render folder (left from an older contract) are ignored. | Without a CI report, this keeps every scenario and size present on both platforms (SC-006). A direct `gradlew.bat` run does not clear the folder first, so stale files are expected there. | spec FR-010, SC-006 |
| A28 | The copy records uncommitted changes rather than refusing them. | A reviewer screenshot of work in progress is still useful; the flag tells the reader the commit alone does not reproduce it. | spec FR-011 |
| A29 | The copy is a stdlib Python script that runs without `make`, so the Windows PC can run it directly. | The Makefile needs bash and the PC runs Gradle through `gradlew.bat`. | research R7 |

### Issue #20 states (2026-12-20, carried onto main 2026-12-21)

Issue #20 asks for the ingredient list's filter and empty states at compact width on both
platforms. These calls fold it into the contract. They were made while the owner was away, so the
★ product calls are picks waiting for review. Full reasoning: spec Clarifications, Session
2026-12-20. Numbered A30–A41 here; PR #23 first numbered them A26–A37, which collided with the
local refresh decisions above once main was merged in.

| # | Decision | Why | Where |
|---|---|---|---|
| A30 ★ | **Product call.** Add four compact ingredient-list scenarios: `ingredient-list-search` (query `rum`, the four rums), `-category` (Liqueurs, all sixteen), `-search-empty` (query `zzz`, "No matches") and `-bar-empty` (owned filter on, nothing owned, "Your bar is empty"). With O4's split, the contract goes from 11 scenarios and 32 images to **15 and 40**. | Each state is one contract entry with no extra platform code, and 002 FR-010/SC-008 say these presentations must stay distinct. Alternative: a follow-up change. | spec FR-016, `scenarios.json` |
| A31 | *Reversed by O4.* Issue #20's owned-only state was not added because `ingredient-list-filtered` covered it. | — | — |
| A32 | *Reversed by O4.* `ingredient-list-compact-owned` kept this feature's meaning (pantry, no filter). It is now `-marked`. | — | — |
| A33 ★ | Issue #20's images use this feature's width names (`ios_402pt_ingredient-list-compact-search.png`, `android_411dp_…`), not the issue's device names, with the issue's state suffixes. They are rendered and copied locally like every other rendered image (O3). | A10: the device field is how the refresh tells rendered images from device captures. | spec Clarifications, contracts/scenarios.md |
| A34 | The search and category scenarios own nothing. | Each image then shows one control alone, and `-search-empty` differs from `-bar-empty` only in which filter is on. | `scenarios.json` |
| A35 | No second pantry for the issue's twelve-ingredient seed; owned scenarios keep `home-shelf` (nine). | One sample pantry keeps pictures comparable. | spec Clarifications |
| A36 | No `schemaVersion` bump for adding or renaming scenarios. | The contract's own rule (only keys are format). Version 1 has now merged (PR #35), so the earlier "nothing reads it yet" reason no longer applies; the open constitution conflict is F1. FR-018 does bump (O5). | contracts/scenarios.md › Versioning |
| A37 | Compact only for the four issue #20 states. | Filter and empty states don't change the layout; the expanded images already show the column reflow. | `scenarios.json` |
| A38 ★ | If a platform hides a filter's control at the initial scroll position (an iOS search field, a category picked from a closed menu), the image shows that; no screen changes to make a control visible. The narrowing indication is the evidence. | A screenshot the app was changed to produce isn't a record of the app. | spec Clarifications, tasks T046 |
| A39 | The verifier accepts filters that leave nothing visible (`ownedOnly` with no pantry, a query nothing contains). | Those are exactly the two empty states. | contracts/scenarios.md › filters, data-model |
| A40 | Quickstart §5's throwaway example becomes `ingredient-list-garnish`. | `ingredient-list-search` is now a real scenario. T026 still names the old example and is updated with it. | quickstart §5, tasks T026 |
| A41 | `ingredient-list-category` is the scenario that applies its filter after load (O5), not a new one. | It is exactly issue #36's state, so the same image both documents the category filter and guards against the fault; one image, not two. | spec FR-016, SC-007 |

### Filters after load, planned (2026-12-22)

Full reasoning: spec "Session 2026-12-22: filters after load, planned" and research R11–R16.

| # | Decision | Why | Where |
|---|---|---|---|
| A42 | The search text is delivered as one `queryChanged`/`QueryChanged` with the whole query. | That is what both search fields send for a paste; the banner appears on the first non-empty query either way. | spec Clarifications, contracts/scenarios.md step 6 |
| A43 | The state layer settles after each delivered criterion. | A person changes one control at a time; on Android each event goes through the latest state's event sink. | FR-018 |
| A44 | Animations stay off for after-load scenarios. | SC-003. If issue #36 then does not show, T055 stops for the owner. | research R13 |
| A45 | Only criteria that differ from the default are delivered, in the order query, categories (contract order), owned-only. | The default is already the starting state. | FR-018, contracts/scenarios.md step 6 |
| A46 | The contract check refuses `afterLoad` without filters, with filters that set nothing, or with a `pending` catalog. | Nothing to deliver, or no "after load" to deliver it at. | FR-018, T048 |
| A47 | SC-008 compares criteria, visible ids in order, counts, emptiness and the owned set, not whole state. | Everything the screen shows that depends on filters; whole-state equality would compare Android's event-sink closure. | research R14 |
| A48 ★ | *Confirmed by the owner (O8).* The debug launch (User Story 3) applies an after-load scenario's filters after load too. | The launch opens the app in the state the image shows, including how it got there. | FR-018, T029, T031 |
| A49 | SC-007's two images are committed under `docs/evidence/005-sc-007/`. | `docs/screenshots/` would have them removed by the next refresh (FR-013); a PR description can be edited away. | research R16, T055 |
| A50 ★ | *Confirmed by the owner (O8).* Android's `ingredient-list-category` is not expected to change; any difference is noted in the PR and fails nothing. | Android's header sits in the grid and issue #36 was iOS-only. Android still applies the filter after load for parity. | spec Clarifications |
| A51 | "A completed layout" is each renderer's existing first-frame condition (iOS post-settle wait plus `layoutIfNeeded()`; Android idle with no "Loading" node). | Already how each renderer decides the first frame is final. | contracts/scenarios.md step 6 |
| A52 | Readers and the verifier accept exactly version 2 and refuse 1. | Same strictness as the catalog readers and 005's version edge case. | FR-018, R15 |
| A53 | iOS delivers through the store the renderer already holds; the loader returns the actions. | The actions are the controls' own and return no effect; no production code changes. | research R11 |
| A54 | Android observes the screen's state with Circuit's `EventListener.onState` in the screenshot test and sends through its `eventSink`; no change to `HomeBarGraph` or the presenter. | Checked in Circuit 0.40.0's sources; FR-018 forbids a release code path. | research R12 |
| A55 | The contract file moves to version 2 in task T048, not in this planning change. | This planning change merges into PR #23 before any reader accepts version 2; bumping the file now would break PR #23's tests and renders until T049 and T050 land. | tasks T048 |

### Analyze findings (2026-12-20, updated 2026-12-21)

| # | Finding | Severity | What was done |
|---|---|---|---|
| F1 | The constitution says "A change to anything under `specs/contracts/` MUST bump the contract's `schemaVersion`"; `contracts/scenarios.md` says adding a scenario or pantry is not a version change, and SC-002 depends on that. | CRITICAL under the analyze rules (constitution conflict) | **Not fixed; the owner's call.** Proposed clarification below. Now that version 1 has merged, the scenarios added and renamed here rely on the contract's rule alone. |
| F2 | Counts said 11 / 16 / 32 across plan, research, quickstart and tasks. | Medium | Fixed to 15 / 20 / 40 where they describe the contract; done tasks (T019, T020, T024) keep the counts they ran with. |
| F3 | Quickstart §5 used `ingredient-list-search` as a throwaway, now a real scenario. | Medium | Fixed in quickstart (A40); T026 updated. |
| F4 | Prose called the empty-state scenarios "no-matches" and "empty-bar" while ids say `search-empty` and `bar-empty`. | Low | Prose uses the ids. |
| F5 | (2026-12-22) T048–T053 were one line each and left the delivery order, the seams, the refusals and the tests open. | High | Planned: research R11–R16, contracts step 6, tasks T048–T057. |
| F6 | (2026-12-22) FR-018 says the debug launch applies after-load scenarios the same way, but T029 and T031 did not mention it. | Medium | Both tasks now say so. |
| F7 | (2026-12-22) Gate 7 still runs on PR #23 until constitution 4.0.0 (PR #43) merges and PR #23 merges `main`; these planning commits will fail it until then. | Medium | Recorded (O7). Nothing to change in the spec. |
| F8 | (2026-12-22) SC-007 rests on R13's expectation that a render with animations off reproduces issue #36. | Medium | It did not reproduce. T055 stopped for the owner, who removed SC-007 (O9). |
| F9 | (2026-12-22) T047's comment was posted on issue #20 on 2026-12-22, but T047 is unticked, and T046 is open. | Low | Left for whoever does T046; T047 should be redone after T057 with the final names and commit. |

## Proposed constitution changes

Not committed; each needs the owner's go-ahead.

- **Contract changes (F1).** Clarify the rule so it covers formats rather than every edit, for
  example: "A change to a contract's *format* (a key, a type, a default, an allowed value) MUST
  bump its `schemaVersion` … Adding entries that use only keys its readers already understand,
  and editing fixtures or prose, is not a format change." That matches how the project already
  works and what `scenarios.json` needs.

### Reversed on 2026-12-21 (O3)

These described CI rendering and were removed with it: A16 (CI never pushes; the pull script
commits from a session), A17 (the pull refuses images unless both platforms rendered on the head
commit), A19 (missing images reported by the CI report job). The code they described, built in
T021 to T024, is removed from the branch.

## Not verified yet

- The current Roborazzi release and its fit with Robolectric 4.15.1 (task T002, on the PC).
- That the iOS technique draws the regular-width `TabView` and can write to a host path from a
  simulator test (task T003, on the Mac).
- Rendered Android images use Robolectric's API 35, not the API 37 the emulator shots used, until
  Robolectric supports 37.
