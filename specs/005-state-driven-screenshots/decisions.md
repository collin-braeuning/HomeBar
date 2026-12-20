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

## Agent decisions

### What the feature is

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Generate pictures only; never fail a build on a pixel difference. CI reports what would change. | Constitution v2.0.0 removed snapshot assertions because reference images churn. A failing visual gate would be its own MINOR amendment. | spec FR-012, research R2 |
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
| A15 ★ | Committed images come only from CI. Render steps join the existing iOS and Android jobs; `make screenshots-pull` downloads them in any session with `gh`, including the cloud. | One rendering environment per platform, so images change only when screens change; keeps gate 6 off the Mac. | spec FR-010, research R7 |
| A16 | CI never pushes. Workflow stays read-only; the pull script commits from a session. | Write access and bot commits would also disturb gate 7's commit-order evidence. | research R7 |
| A17 | The pull refuses images unless both platforms rendered on the branch's current head commit. | An image from an older commit committed as current is a failing gate 6. | spec FR-010 |
| A18 | A provenance manifest (`docs/screenshots/manifest.json`) records commit, run, contract version and tool versions. | Today's README says the Duo shots' source commit "is not recorded"; this fixes that for rendered images. | spec FR-011, data-model |
| A19 | Missing images are reported by the CI report job, not failed by the contract check. | Failing would make every PR that adds a scenario red until a second push. | spec SC-006, tasks T022 |
| A20 | Screenshot tests live in their own iOS target and scheme and an excluded Android package. | 32 renders would slow every test run; a render failure should name itself. | research R8 |
| A21 | Android gets one new seam, an initial-criteria input on `IngredientsPresenter`; `debugStartRecipeId` becomes a constructor parameter. iOS uses its existing state input fields. | Circuit presenters own their state, so inputs go in through constructors; this is the documented TCA/Circuit asymmetry. | research R6 |
| A22 ★ | One debug launch argument, `-scenario <id>`, replaces `-startDestination` and `-startRecipe`; scenario data ships in debug builds only and never touches the stored pantry. | One name per state for rendered and captured pictures. | spec FR-014/015, research R9 |
| A23 | Determinism: animations off, `en_US`, UTC, light mode, default text size. | Same input, same image (SC-003). | research R10 |
| A24 | Feature numbered **005**. | 003 and 004 are taken by open PRs #18 and #15. | — |
| A25 | Owned and filter scenarios wait for PR #17; the debug launch waits for PR #16. | Both add code these steps build on. | spec Assumptions, tasks Dependencies |

## Issue #20 states (2026-12-20)

Issue #20 asks for the ingredient list's filter and empty states at compact width on both
platforms and depends on this feature. These calls fold it into the first contract. They were made
overnight while you were away, so the product calls (★) are picks waiting for your review, not
settled answers. Full reasoning: spec Clarifications, Session 2026-12-20.

| # | Decision | Why | Where |
|---|---|---|---|
| A26 ★ | **Product call.** Add four compact ingredient-list scenarios to the first contract: `ingredient-list-search` (query `rum`, shows the four rums), `-category` (Liqueurs, all sixteen), `-search-empty` (query `zzz`, "No matches") and `-bar-empty` (owned filter on, nothing owned, "Your bar is empty"). This grows your O2 set from 11 scenarios and 32 images to **15 and 40**. | The issue can't be met until this feature exists, each state is one contract entry with no extra platform code, and 002 FR-010/SC-008 say these presentations must stay distinct. Alternative: leave them for a follow-up change after 005 merges. | spec FR-016, `scenarios.json` |
| A27 ★ | **Product call.** Issue #20's fifth state (owned-only, seeded pantry) is **not** added: `ingredient-list-filtered` (owned filter on over `home-shelf`, plus Spirits) already shows it at both sizes. So #20's ten images are eight new ones plus the two existing `-filtered` compact images. | It overlaps O2. With the new category-only image, owned-only alone is the one combination not drawn by itself. If you want it isolated: one more entry, `ingredient-list-owned-only`, two images. | spec Clarifications |
| A28 ★ | The suffix `ingredient-list-compact-owned` keeps this feature's meaning (the sample pantry, no filter), not the issue's (owned filter on). | Two meanings for one file name would make the refresh overwrite one picture with another. | spec Clarifications |
| A29 ★ | Issue #20's images use this feature's width names (`ios_402pt_ingredient-list-compact-search.png`, `android_411dp_…`), not the issue's device names (`ios_iphone-18-pro_…`, `android_phone-emulator-411dp_…`). State suffixes are the issue's, unchanged. They are rendered by CI, not captured on the Mac and the Windows emulator. | A10: the device field is how the refresh tells rendered images from device captures; a device name would make it treat them as captures it must never touch. | spec Clarifications, contracts/scenarios.md |
| A30 | The search and category scenarios own nothing. | Each image then shows one control alone, and `-search-empty` differs from `-bar-empty` only in which filter is on. | `scenarios.json` |
| A31 | No second pantry for the issue's twelve-ingredient seed; owned scenarios keep `home-shelf` (nine). | One sample pantry keeps pictures comparable; the twelve-ingredient seed was a workaround for running-app captures, which O1 replaces. | spec Clarifications |
| A32 | No `schemaVersion` bump. | The entries use only existing keys (the contract's own rule), and version 1 hasn't merged, so nothing reads it yet. See the proposed constitution change below. | contracts/scenarios.md › Versioning, plan Constitution Check |
| A33 | Compact only, as the issue scopes it. | Filter and empty states don't change the layout; the expanded ingredient-list images already show the column reflow. | `scenarios.json` |
| A34 ★ | If a platform hides a filter's control at the initial scroll position (an iOS search field, a category picked from a closed menu), the image shows that; no screen changes to make a control visible. The narrowing indication is the evidence. | A screenshot the app was changed to produce isn't a record of the app. | spec Clarifications, tasks T024a |
| A35 | The verifier must accept filters that leave nothing visible (`ownedOnly` with no pantry, a query nothing contains). | Those are exactly the two empty states; a "helpful" check would forbid them. | contracts/scenarios.md › filters, data-model |
| A36 | Quickstart §5's throwaway example becomes `ingredient-list-garnish`. | `ingredient-list-search` is now a real scenario, so the SC-002 proof needs another new entry. | quickstart §5, tasks T026 |
| A37 | New tasks T024a (review #20's ten images) and T025a (comment the file list on #20, don't close it); T011/T012 also assert which empty state each new scenario reaches; T025 drops PR #17's "seeded pantry" README section and lists #20's states. | Issue #20 is met by the first refresh, not by tasks of its own. | tasks.md |

### Analyze findings (2026-12-20)

| # | Finding | Severity | What was done |
|---|---|---|---|
| F1 | The constitution says "A change to anything under `specs/contracts/` MUST bump the contract's `schemaVersion`"; `contracts/scenarios.md` says adding a scenario or pantry is not a version change, and SC-002 (one file per new scenario) depends on that. Predates this session. | CRITICAL under the analyze rules (constitution conflict) | **Not fixed.** Resolving it means either the constitution clarification below or giving up SC-002; both are yours. Tonight's additions are unaffected (version 1 is unmerged). Noted in plan Constitution Check. |
| F2 | Counts said 11 scenarios / 16 per platform / 32 in plan, research, quickstart and tasks. | Medium | Fixed to 15 / 20 / 40. PR #21's description still says 11 / 32; it's not edited from this branch. |
| F3 | Quickstart §5 and T026 used `ingredient-list-search` as a throwaway, now a real scenario. | Medium | Fixed (A36). |
| F4 | Prose called the empty-state scenarios "no-matches" and "empty-bar" while ids say `search-empty` and `bar-empty`. | Low | Prose now uses the ids. |
| F5 | New FR-016 states and US1 scenario 6 needed coverage. | — | T011/T012 (state), T024/T024a (images), quickstart §2–§3. Every FR and SC still maps to a task. |

## Proposed constitution changes

Not committed; each needs your go-ahead.

- **Contract changes (F1).** Clarify the rule so it covers formats rather than every edit, for
  example: "A change to a contract's *format* (a key, a type, a default, an allowed value) MUST
  bump its `schemaVersion` … Adding entries that use only keys its readers already understand,
  and editing fixtures or prose, is not a format change." That matches how the project already
  works (fixtures and `expectations.md` have been edited without version bumps) and what
  `scenarios.json` needs. Size: a clarification; the versioning policy would decide PATCH or
  MINOR.

## Not verified yet

- The current Roborazzi release and its fit with Robolectric 4.15.1 (task T002, on the PC).
- That the iOS technique draws the regular-width `TabView` and can write to a host path from a
  simulator test (task T003, on the Mac).
- Rendered Android images use Robolectric's API 35, not the API 37 the emulator shots used, until
  Robolectric supports 37.
- That the iOS search field shows the query text in the compact `-search` and `-search-empty`
  images at the initial scroll position (A34); checked by eye in T024a.
- The visible row counts for the issue #20 scenarios (4 rums, 16 liqueurs) were counted from the
  bundled `catalog.json` with a script, not run through either app's filter.
