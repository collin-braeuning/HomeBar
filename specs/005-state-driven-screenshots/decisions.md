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
