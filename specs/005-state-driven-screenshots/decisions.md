# Decisions: State-Driven Screenshots (005)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Product call, for review** means the agent picked its recommendation because
the question is about what the feature promises, and it stands until Collin says otherwise.
**Agent** means an implementation-level call under the agreed split; each has its reason, and any
of them can be overturned. Where to find the full reasoning is in the last column.

## Needs your review

| # | Decision | Why | Where |
|---|---|---|---|
| P1 | The first contract ships 11 scenarios (32 images): today's 3 screens at both sizes; the recipe list and ingredient list empty, failed and loading at compact size; the ingredient list with a sample pantry and with a filter (spirits, owned only) at both sizes. | Principle VII names empty and error states in the definition of done, and this is the first time they can be shown without editing a catalog on a device. More can be added later by editing one file. | spec FR-016, `scenarios.json` |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Rendered images **replace** the twelve running-app gate 6 captures. The nine iPhone Duo posture shots stay device captures. (2026-12-19) | spec Clarifications |

## Agent decisions

### What the feature is

| # | Decision | Why | Where |
|---|---|---|---|
| A1 | Generate pictures only; never fail a build on a pixel difference. CI reports what would change. | Constitution v2.0.0 removed snapshot assertions because reference images churn. A failing visual gate would be its own MINOR amendment. | spec FR-012, research R2 |
| A2 | No constitution amendment. | Gate 6 asks for current screenshots at both sizes, not for a running app; Principle V says snapshot tests are not required, not forbidden. | plan Constitution Check |
| A3 | Scenarios are defined once in `specs/contracts/screenshots/scenarios.json`, read by both platforms. | Principle III puts shared meaning in versioned contracts; it is what makes the iOS and Android pictures show the same data. | spec FR-002, contracts/scenarios.md |
| A4 | A scenario names **inputs** (catalog, pantry, filters, open recipe, destination), and each platform runs its real reducer or presenter to get the state. No hand-built state. | A hand-built state can show something the app can't reach, and iOS derives the filtered list inside the store. This still sets state with no UI interaction, which was your original point. | spec FR-004, research R6 |
| A5 | Render the app's root at the scenario's destination, including tab bar or navigation, without device chrome. | Adaptive navigation is part of what gate 6 shows. | spec Clarifications |
| A6 | Render the window at its initial scroll position, not the full scrollable list. | Matches what a person sees and today's shots; a full list would change whenever a recipe is added. | spec FR-007 |
| A7 | Catalogs come from the bundled catalog or the existing fixtures (`empty-catalog.json`, `not-json.json`); a `pending` source shows the real loading state. | No new catalog data to keep in parity; `expectations.md` already defines those outcomes. | spec FR-003 |
| A8 | Fold postures are not rendered; the iPhone Duo shots stay device captures. | iOS reads folds from hardware geometry a rendered view can't fake, and doing it on Android only would break parity. `fold-cases.json` already tests the logic. | spec Clarifications |
| A9 | Window sizes match today's devices: iOS 402×874pt @3x and 1032×1376pt @2x; Android 411×891dp xxhdpi and 1333×800dp hdpi. | The switch changes how images are made, not which windows they show. | spec FR-006, `scenarios.json` |
| A10 | File names keep the existing schema; rendered images use the width as the device field (`ios_402pt_…`, `android_411dp_…`). | A reader tells rendered images from device captures by name alone, and the refresh can never delete a device capture. | contracts/scenarios.md |
| A11 | Out of scope: dark mode, large text, other locales. | Each is a later scenario dimension, not a new mechanism (Principle VII). | spec Assumptions |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A12 | Android renders with **Roborazzi** on the existing Robolectric setup. | The module already runs Robolectric with Compose and display qualifiers. Paparazzi has no Activity, so the ingredient list's window-info call has nothing to ask, and it would be a second renderer. | research R3 |
| A13 | iOS uses a ~50-line in-repo renderer, **not** swift-snapshot-testing. | Snapshot libraries are built to record-then-assert and report a recording as a failure; generation-only is less code without them, and it adds no package. `ImageRenderer` can't draw `List`/`TabView`. | research R4 |
| A14 | iOS renders host on iPhone 18 Pro, not iPhone Duo. | An unfolded Duo can report its hinge to any window, which would put a fold gutter into a no-fold image. | research R5 |
| A15 | Committed images come only from CI. Render steps join the existing iOS and Android jobs; `make screenshots-pull` downloads them in any session with `gh`, including the cloud. | One rendering environment per platform, so images change only when screens change; keeps gate 6 off the Mac. | spec FR-010, research R7 |
| A16 | CI never pushes. Workflow stays read-only; the pull script commits from a session. | Write access and bot commits would also disturb gate 7's commit-order evidence. | research R7 |
| A17 | The pull refuses images unless both platforms rendered on the branch's current head commit. | An image from an older commit committed as current is a failing gate 6. | spec FR-010 |
| A18 | A provenance manifest (`docs/screenshots/manifest.json`) records commit, run, contract version and tool versions. | Today's README says the Duo shots' source commit "is not recorded"; this fixes that for rendered images. | spec FR-011, data-model |
| A19 | Missing images are reported by the CI report job, not failed by the contract check. | Failing would make every PR that adds a scenario red until a second push. | spec SC-006, tasks T022 |
| A20 | Screenshot tests live in their own iOS target and scheme and an excluded Android package. | 32 renders would slow every test run; a render failure should name itself. | research R8 |
| A21 | Android gets one new seam, an initial-criteria input on `IngredientsPresenter`; `debugStartRecipeId` becomes a constructor parameter. iOS uses its existing state input fields. | Circuit presenters own their state, so inputs go in through constructors; this is the documented TCA/Circuit asymmetry. | research R6 |
| A22 | One debug launch argument, `-scenario <id>`, replaces `-startDestination` and `-startRecipe`; scenario data ships in debug builds only and never touches the stored pantry. | One name per state for rendered and captured pictures. | spec FR-014/015, research R9 |
| A23 | Determinism: animations off, `en_US`, UTC, light mode, default text size. | Same input, same image (SC-003). | research R10 |
| A24 | Feature numbered **005**. | 003 and 004 are taken by open PRs #18 and #15. | — |
| A25 | Owned and filter scenarios wait for PR #17; the debug launch waits for PR #16. | Both add code these steps build on. | spec Assumptions, tasks Dependencies |

## Not verified yet

- The current Roborazzi release and its fit with Robolectric 4.15.1 (task T002, on the PC).
- That the iOS technique draws the regular-width `TabView` and can write to a host path from a
  simulator test (task T003, on the Mac).
- Rendered Android images use Robolectric's API 35, not the API 37 the emulator shots used, until
  Robolectric supports 37.
