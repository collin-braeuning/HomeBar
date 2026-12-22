# Research: State-Driven Screenshots

**Feature**: [spec.md](spec.md) | **Plan**: [plan.md](plan.md) | **Date**: 2026-12-19

Each entry is a decision with its reason and the alternatives turned down. Anything not checked by
running code in this session says so.

## R1 — What other apps do

**Finding.** Teams with a unidirectional state layer render screens from a known state inside a
test process, on both platforms, and keep full-app automation for the few pictures that need the
real app (store listings, device-specific hardware). On iOS the usual tool is a hosted view
rendered in a test bundle (Point-Free's swift-snapshot-testing is the best known); on Android it is
a JVM renderer, either Paparazzi (layoutlib) or Roborazzi (Robolectric's native graphics). Those
tools are normally used to *assert* against recorded images. HomeBar uses the rendering half only;
see R2.

**What HomeBar did until now.** Launch arguments (`-startDestination`, `-startRecipe`) plus capture
by hand on a running simulator and emulator, and PR #16's script that presses Device Hub's pose
buttons through UI scripting for the iPhone Duo. Each new state needed a new argument and a longer
script: the growth problem the request describes.

## R2 — Generate, never assert

**Decision.** Rendering writes PNG files. No step compares a new image with a committed one in a
way that can fail a build; the pull request's diff of `docs/screenshots/` shows a reviewer what
changed (spec FR-012).

**Rationale.** Constitution v2.0.0 removed snapshot assertions because reference images churn on
every spacing change, and Principle V still says snapshot tests are not required. Gate 6 needs
current pictures, which generation gives without the churn cost, because refreshing is one command
per platform and the pull request's image diff shows a reviewer what moved.

**Alternatives.** A failing freshness gate in CI: rejected here, because it reinstates automated
visual regression testing, which v2.0.0 says is a MINOR amendment of its own.

## R3 — Android renderer: Roborazzi on the existing Robolectric setup

**Decision.** Roborazzi in record mode, on Robolectric with `@GraphicsMode(NATIVE)`, driven by the
Compose test rule the module already uses (`AccessibilityGateTest`).

**Rationale.** The module already runs Robolectric 4.15.1 with `createComposeRule`, real resources
(`isIncludeAndroidResources`) and display qualifiers (`w411dp-h891dp-xxhdpi`). Roborazzi adds the
capture call to that setup instead of introducing a second rendering stack. It renders the real
Activity-backed composition, so `NavigationSuiteScaffold` adapts to the window and
`WindowInfoTracker` returns no fold (correct for a non-foldable size class).

**Alternatives.** Paparazzi: renders through layoutlib with no Activity, so code that asks the
Activity for window info (the ingredient list's `WindowInfoTracker` call) has nothing to ask; it
would also be a second renderer beside Robolectric. Compose Preview Screenshot Testing: renders
`@Preview` functions, which would mean a preview per scenario, the per-platform duplication the
shared contract removes.

**Declared correction (T002, 2026-12-20).** Checked against Maven Central and GitHub releases:
the latest stable Roborazzi is **1.82.0** (published 2026-12-13), group `io.github.takahirom.roborazzi`.
Roborazzi does not pin a Robolectric version itself — callers supply their own — so it is
compatible with the project's existing Robolectric 4.15.1 pin; its own repository happens to build
against 4.18.1, which is not a requirement for consumers. No Compose BOM constraint is published
either, so the project's existing `composeBom = "2026.12.00"` is unaffected. Pinned as
`roborazzi = "1.82.0"` (library `roborazzi-compose` plus the `roborazzi-gradle-plugin` /
`io.github.takahirom.roborazzi` Gradle plugin), test-only.

Robolectric API 37 check (same task): no stable Robolectric release supports API 37 as of
2026-12-20. Robolectric 4.16.1 is current and covers up to API 36 (Baklava); API 37 ("Cinnamon
Bun") support exists only on the project's unreleased main branch. The SDK pin therefore stays at
35, as this section originally said, and there is nothing to adopt in a separate commit yet.

**Not verified in this session.** Whether Roborazzi 1.82.0's `captureRoboImage` and
`@GraphicsMode(NATIVE)` combination behaves as documented against this project's exact Robolectric
4.15.1 + Compose BOM 2026.12.00 + AGP 9.5.3 toolchain is confirmed by the first render task (T018,
T020), not by this research pass.

The Roborazzi Gradle plugin (`io.github.takahirom.roborazzi`) is pinned in the version catalog but
not applied: its only job is the `record`/`verify`/`compare` Gradle tasks, which assert a new
image against a committed one — the comparison R2 rules out. `captureRoboImage()` is a plain test
function from the `roborazzi`/`roborazzi-compose` libraries and needs no plugin, so the module
adds only those two as `testImplementation`.

## R4 — iOS renderer: a small in-repo renderer, no snapshot library

**Decision.** A test-target helper of roughly fifty lines hosts `RootView` in a `UIWindow` attached
to the test host's window scene, sized to the scenario size, with `traitOverrides` for horizontal
size class and display scale, animations disabled, and draws it with `UIGraphicsImageRenderer` and
`drawHierarchy(in:afterScreenUpdates:)`. The output directory comes from the
`TEST_RUNNER_HOMEBAR_SCREENSHOT_DIR` environment variable, which `xcodebuild` passes to the test
process as `HOMEBAR_SCREENSHOT_DIR`.

**Rationale.** HomeBar wants generation only (R2). Snapshot libraries are built around
record-then-assert: a recording run is reported as a failure by design, and their file layout
(`__Snapshots__` beside the test) does not match `docs/screenshots/`. Writing the files directly
is less code than configuring a library out of its default behaviour, and it adds no package to a
project that already compiles five macro plugins on every clean CI build.

**Alternatives.** swift-snapshot-testing: rejected for the reasons above, though its
`drawHierarchy` strategy is the same technique and is the reference if the in-repo helper misses an
edge case. SwiftUI `ImageRenderer`: rejected, because it does not draw UIKit-backed views, and
`List`, `NavigationStack` and `TabView` are UIKit-backed.

**Verified by the T003 spike (Xcode 27, iOS 27.3 simulators).**

- `RootView` in a `UIWindow(windowScene:)` on the test host's scene, `window.frame` 1032x1376,
  `drawHierarchy(in:afterScreenUpdates:)` through `UIGraphicsImageRenderer` at scale 2, gives a
  2064x2752 PNG. Needs `UIWindow(windowScene:)`: `UIWindow()` is a deprecation error under
  warnings-as-errors.
- A simulator test can write to a host path outside its container. The directory arrived through
  `TEST_RUNNER_HOMEBAR_SCREENSHOT_DIR` as `HOMEBAR_SCREENSHOT_DIR` and the PNG landed there.
- **Correction:** `traitOverrides.horizontalSizeClass = .regular` alone is not enough on an iPhone
  host. The layout widens (three-column grid) but `TabView` stays the phone form, a floating
  bottom bar. Adding `traitOverrides.userInterfaceIdiom = .pad` yields the iPad form (tab bar in
  the top toolbar). The renderer therefore applies idiom `.pad` with regular width for the
  expanded size and leaves the idiom alone for compact. There is no sidebar in either form.
- R5 confirmed: on the iPhone Duo host the render picked up the fold (a gutter drawn mid-image, the
  content laid out around it). On iPhone 18 Pro the image is clean. The renderer must run on a
  non-foldable host.
- The spike's store needs `catalog`, `pantry` and `diagnostics` overridden; the live ones trip
  the dependency library's test-context check.
- An Xcode project is tracked in git, so a new test file does not run until `make ios-project`
  regenerates it. A `-quiet` run with no matching tests exits 0 with zero tests: read the counts
  from the xcresult.

## R5 — Host simulator for iOS renders: iPhone 18 Pro, not iPhone Duo

**Decision.** `make ios-screenshots` defaults to the iPhone 18 Pro simulator, separate from
`make ios-test`'s iPhone Duo default.

**Rationale.** The renderer overrides size and traits, so the host device only fixes the OS
version. But the ingredient list reads fold geometry from `reservedRegions`, and a window on an
unfolded iPhone Duo can report the hinge as a division region, which would put a fold gutter into
a compact or expanded image that is meant to show no fold. A non-foldable host removes that
possibility instead of depending on the simulator's posture.

## R6 — Applying a scenario: inputs through existing seams

**Decision.** Each platform gets one debug-only scenario loader that turns a scenario into the
state layer's inputs, used by both the renderer and the debug launch (User Story 3):

- **iOS.** `RootFeature.State` with `destination` set, `catalog.pendingSelectionID` set from
  `openRecipe`, and the ingredient filter input fields set from `filters`; dependencies overridden
  with `withDependencies` for the catalog client (bundled, fixture or never-returning) and the
  pantry client (in-memory). The store then runs `.onAppear` as the view would.
- **Android.** `HomeBarGraph` built with a `CatalogSource` for the scenario and an in-memory
  `PantryRepository`, the start destination passed to `rememberRootState`, the initial recipe
  passed to `CatalogPresenter` (today's `debugStartRecipeId`, renamed), and initial filter criteria
  passed to `IngredientsPresenter` as a new constructor input.

**Rationale.** These are the seams the state layer already has (constitution Principle V requires
every dependency to be injectable). Initial selection and initial filters are inputs; the filtered
list, the narrowed indication and the detail content are still derived by the reducer or
presenter, which is the property FR-004 protects.

**Alternatives.** Sending the filter actions or events after load: equally faithful on iOS, but on
Android the presenter's event sink is only reachable from inside the composition, so a test would
have to reach into rendered state to emit events, which is the UI-coupling the feature avoids.
Using one mechanism on both platforms keeps the loaders symmetrical.

**Declared correction (implementation, 2026-12-20): a `pending` catalog differs by platform.**
On iOS, `CatalogClient.load` is synchronous and the reducer's effects run on the main actor, so a
never-returning client freezes the main thread and hangs the render. Instead, the iOS loader marks
the catalog and ingredients state as already started (`hasStartedLoading = true`), so `.onAppear`
starts no load and the status stays loading. The catalog override is a stub that nothing calls.
Android keeps the never-returning `CatalogSource`, which blocks a background IO thread, because
`read` is not suspending. Both platforms reach the same state, a load that never settles, which is
what the `pending` value means in `contracts/scenarios.md`.

## R7 — Where committed images come from: local renders, copied one platform at a time

*Revised 2026-12-21. The owner rescoped the feature to local capture only (decisions O3); the
first decision is kept below under Alternatives.*

**Decision.** `make ios-screenshots` (Mac) and `make android-screenshots` (any machine with the
Android SDK, no emulator) render into `.build/screenshots/<platform>/` as before. `make
screenshots-copy` runs `scripts/copy-screenshots.py`, which, for each platform that has a render
folder (or only the platforms named on its command line), checks that every image the contract
lists for that platform is present, removes that platform's rendered files in `docs/screenshots/`
whose scenario is gone, copies the new ones in, and rewrites that platform's entry in
`docs/screenshots/manifest.json`: the commit, whether the tree had uncommitted changes outside
`docs/screenshots/`, the host OS, the toolchain fields from the renderer's own manifest, and the
file list. The other platform's images and entry are left as they are. The script is stdlib Python,
so the Windows PC runs it as `python -I scripts\copy-screenshots.py android` without `make`. CI
renders nothing; it keeps the contract check.

**Rationale.** The goal is an easy way for a contributor to show a reviewer what the app looks
like now, and that needs neither CI time nor artifacts. iOS and Android are built on different
machines (the `dev-machines` split), so the copy must work one platform at a time. Renders on two
machines can differ slightly in fonts and anti-aliasing; the manifest records which machine drew
each platform so a reviewer can tell that from a real change.

**Alternatives.** CI renders both platforms on every pull request and a script pulls the images
for `HEAD` (the first decision, built in T021 to T024 and removed on 2026-12-21): one rendering
environment per platform and a cloud-only refresh, but more than the goal needs, and it added two
render steps, an artifact upload per platform and a report job to every CI run. A CI job that
commits the images itself: rejected, because it needs write access and pushes commits nobody
reviewed into a branch, which also disturbs gate 7's commit-order evidence.

## R8 — Keeping screenshot runs out of the ordinary test runs

**Decision.** iOS: a new test target `HomeBarScreenshots` with its own scheme; `make ios-test`
runs the `HomeBar` scheme and never touches it. Android: screenshot tests live in
`com.homebar.screenshots` and the unit test task excludes that package unless the Gradle property
`screenshots` is set; `make android-screenshots` sets it.

**Rationale.** Thirty-two renders would slow every test run, and a render failure should name
itself rather than appear as a state-layer test failure.

## R9 — Debug launch argument

**Decision.** iOS `-scenario <id>`; Android `--es scenario <id>`. Debug builds only: compiled out
on iOS, `BuildConfig.DEBUG`-gated on Android, as the current arguments are. The scenario file and
the fixtures it names are packaged into debug builds only: on Android through a `debug` source set
assets directory pointing at `specs/contracts/screenshots` and `specs/contracts/fixtures`; on iOS
through a Debug-only copy phase with declared input and output files (the project sets
`ENABLE_USER_SCRIPT_SANDBOXING`). `-startDestination` and `-startRecipe` and their Android extras
are removed, and PR #16's capture script switches to `-scenario`.

**Rationale.** One name per state for both rendered and captured pictures. Keeping the old
arguments as well would leave two ways to reach the same state and a reason to add a third.

## R10 — Determinism

**Decision.** Animations off (iOS `UIView.setAnimationsEnabled(false)` and a transaction with
animations disabled; Android the Compose test clock with auto-advance and `waitForIdle`), fixed
locale `en_US`, fixed time zone `UTC`, light appearance, default text size. The provenance
fragment records Xcode, simulator runtime, Robolectric SDK level and Roborazzi version.

**Rationale.** SC-003 requires identical output for identical input. No current screen shows a
date or random data, so no clock or random seed is substituted; the scenario loader is where one
would go.
