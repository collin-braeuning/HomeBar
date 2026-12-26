# Feature Specification: Load the Catalog Once, Report Problems Where It Loads

> **Record of feature 006.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `006-shared-catalog-load`

**Created**: 2026-12-20

**Status**: Draft

**Input**: GitHub issue #6, "Load the catalog once, and report skips at the load site"
(opened by the owner on 2026-12-17). Summary of the issue: both destinations read the bundled
catalog independently on both platforms, with no cache; only the recipes screen reports catalog
problems, so whether an ingredient skip is ever reported depends on a screen the ingredient list
has no relationship with. Replace both reads with one shared load per platform that every
destination observes, move problem reporting to that load, test that ingredient skips are
reported exactly once with the recipes screen absent, and record the rule in
`specs/002-ingredient-pantry/contracts/` so it is not re-derived. Not in scope: any caching
beyond "load once per process".

## Clarifications

### Session 2026-12-20 (run 1)

Decisions in this session were made by the agent writing the spec while the owner was away,
under the owner's standing split: implementation-level calls are the agent's and are recorded
here with their reasons; product calls (what the person sees, what the spec promises) are picked
with a recommendation and marked **PRODUCT CALL** for the owner's review. Every decision is
listed in [`decisions.md`](decisions.md).

- **Q: Does "load once" mean once per app process, once per launch, or once per install?** →
  **Once per app process.** On iOS a process is a launch. On Android a process can outlive its
  Activity (rotation, returning from the background), and a new process after the system
  reclaimed the old one is a new process that reads and reports again. Reason: the issue says
  "load once per process"; the catalog is a read-only asset bundled in the binary
  (Principle IV), so it cannot change within a process, and a log session belongs to a process.
  Applied in FR-001 and Edge Cases.
- **Q: Once the catalog has been read, may a destination that is entered or re-entered show its
  loading state, even briefly?** → **No** (**PRODUCT CALL**, recommended). Once the one read has
  finished, any screen entered or re-entered starts in its loaded, empty or error state. Today
  Android shows the loading state for a moment every time the person returns to a destination
  (research R10 of feature 002 accepted that cost "until both destinations share one catalog
  load"); iOS does not on return, but its Ingredients tab shows it on first entry while it does a
  read of its own. Reason: the loading state means "the app is still reading", which
  stops being true after the first read; showing it again is the visible symptom of the
  duplicated read this feature removes. Applied in FR-006 and User Story 2.
- **Q: If the read fails, is it tried again when the person moves to another destination or
  screen?** → **No** (**PRODUCT CALL**, recommended). A failed read is kept for the process like a
  successful one: every screen that shows catalog content shows its error state, and the failure
  is reported once. Reason: the catalog is bundled, so a failure is a defect in the binary and a
  second read of the same bytes fails the same way; there is no retry control in either
  platform's error state today, so nothing the person sees changes. Applied in FR-005, FR-008 and
  Edge Cases.
- **Q: Does the read start when the app launches, or when the first screen needs the catalog?**
  → **When the first screen needs it**, whichever screen that is. Reason: it keeps the read where
  it is today in time (the first destination's first appearance), so first-launch behaviour is
  unchanged, and it needs no app-launch hook on either platform. What changes is who owns the
  read, not when it happens. Applied in FR-007.
- **Q: Where is the rule "load once, report at the load site" recorded?** → **In a new file,
  `specs/002-ingredient-pantry/contracts/catalog-loading.md`**, as the issue asks, with this
  feature's `contracts/shared-catalog.md` describing each platform's interface and pointing back
  to it. Two sentences in `specs/contracts/diagnostics.md` are amended so it says the reporting
  belongs to the shared load and never to a screen. Reason: the issue names that folder, it is where the catalog
  format and the pantry already live, and a new file avoids conflicting with PR #17, which edits
  `copy.md` and `pantry.md` in the same folder. Applied in FR-009.

### Session 2026-12-20 (run 2)

- **Q: Which screens count as readers of the catalog?** → **Every screen that shows catalog
  content.** Today: the recipe list and ingredient list on both platforms, and the recipe detail
  screen on Android, which reads the catalog itself (on iOS, detail reads the recipe list's
  state and does no read of its own). Later: the ingredient list with pantry marks and filters
  (PR #17) and the matching views of feature 004. Reason: a screen left reading on its own keeps
  the duplicated read and its reporting question alive; listing them makes FR-001 checkable.
  Applied in FR-001 and Key Entities.
- **Q: If the screen that started the read is left before the read finishes, what happens to the
  read?** → **It completes, is kept, and its problems are reported once.** The next screen to ask
  gets the kept result without a second read. Reason: otherwise leaving a destination mid-read
  (a fast tap away on first launch) could cause a second read and, if the first had already
  reported, a second report. Applied in FR-007 and Edge Cases.
- **Q: Do the existing per-fixture expectations (`specs/contracts/expectations.md`) still have to
  be asserted at each screen's state layer?** → **Yes, with unchanged outcomes.** Each
  platform's state-layer suites drive the real shared load over the fixture, with recording
  diagnostics, so the same state and the same reports are asserted as today; a separate suite on
  each platform covers the shared load itself. Reason: `make verify-expectations` reads the
  state-layer suites by name, and the expectations are about what each screen shows, which this
  feature must not change. Applied in FR-010 and SC-004.
- **Q: Does a new Android process after the system reclaimed the app (process death, then
  restore) read and report again?** → **Yes.** It is a new process with an empty cache and a new
  log session. Reason: follows from the per-process answer in run 1; recorded separately because
  Android restores the destination and any open recipe after process death, which can look like
  "returning" to a screen. Applied in Edge Cases.

### Session 2026-12-20 (run 3)

Coverage scan found no remaining question that would change the design, the tests or what the
person sees. Categories checked and found clear: scope and out-of-scope (the issue's own "Not in
scope"), data model (no new stored data), lifecycle (one read, kept for the process), error and
loading states (FR-005, FR-006), observability (FR-002 to FR-004), concurrency (FR-007),
terminology ("read", "shared load", "load site", "reader" used consistently), acceptance
testability (SC-001 to SC-005). Nothing deferred to planning except the per-platform mechanism,
which is the plan's job.

### Session 2026-12-20 (planning)

Implementation-level calls made while planning, recorded here with their reasons; the full
reasoning is in [research.md](research.md) and every call is in [decisions.md](decisions.md).

- **Q: On iOS, is the shared load a dependency, or does the root feature run one load and pass it
  to both destinations?** → **A dependency** (`SharedCatalog`). Reason: the issue asks for one; it
  is the only shape in which either destination works and reports correctly when used alone; it
  matches Android. (research R1)
- **Q: How does an iOS destination entered after the read avoid a loading frame?** → **It applies
  the kept outcome in its reducer on appear**, and only asks asynchronously when nothing is kept.
  Reason: FR-006 on first entry; reading an in-memory value is not a side effect. (research R5)
- **Q: Does the iOS shared load get its own source file?** → **No; it is appended to
  `CatalogClient.swift`.** Reason: the committed Xcode project lists files explicitly, a new file
  needs XcodeGen on the Mac, and two open PRs also edit the project file. (research R7)
- **Q: On Android, where does the shared load live and how do screens get it?** → **One
  `SharedCatalog` built by `HomeBarGraph`, passed to every reader's constructor.** Reason: the
  issue names the graph; it lives exactly once per process. (research R2)
- **Q: How does an Android screen that restarts after the read avoid its loading state?** → **It
  starts from the shared load's kept value** instead of retained UI state. Reason: FR-006, and the
  owner's note that data problems are not fixed by keeping UI alive. (research R5)
- **Q: Does this land before or after PR #17?** → **After, preferably; planned for either.**
  Reason: #17 is larger and further along; this feature's edits to shared files are small.
  (research R8)

### Session 2026-12-23 (after `/speckit-analyze`)

`main` had moved since planning: PR #17, feature 005 and constitution v4.0.0 merged. Requirements
are unchanged except SC-004's list of gates.

- **Q: Does "once per process" hold when a debug launch rebuilds Android's object graph (feature
  005)?** → **Yes.** The rebuilt graph reuses the shared load. Reason: FR-001 has no debug
  exception, and reuse is one argument. (research R2)
- **Q: Do feature 005's scenario loaders use the shared load?** → **Yes**, on both platforms, one per
  scenario run. Reason: after this feature nothing reads the old source. (research R8)
- **Q: How is SC-003 checked on iOS, where state tests cannot see a rendered frame?** → **By stepping
  through a screen recording**, as a required step. (tasks T035)

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Catalog problems are reported whichever screen is open (Priority: P1)

Whoever diagnoses a problem report relies on the catalog log: one line per dropped recipe, one
per dropped ingredient, one if the whole catalog could not be read. Today those lines are written
only when the recipes destination loads. A person who opens the app straight to the ingredient
list (or a future version where the recipes destination is lazy, moved or removed) produces no
ingredient-skip lines at all, and every test still passes. After this feature, the lines are
written by the one shared read, exactly once per process, whichever screen asks first and
whether or not the recipes destination ever appears.

**Why this priority**: It is the reason the issue exists. The log is the only evidence that
partial loading happened (`specs/contracts/diagnostics.md`), and today its completeness depends
on screen composition, the most volatile thing in an app.

**Independent Test**: With a catalog containing one malformed ingredient, start the app (or the
state layer) at the ingredient list and never show the recipes destination; exactly one
ingredient-skip report is recorded. Repeat with the recipes destination first; still exactly
one.

**Acceptance Scenarios**:

1. **Given** a catalog with one malformed ingredient entry, **When** only the ingredient list is
   shown and the recipes destination never appears, **Then** exactly one ingredient-skip report
   is recorded, with the entry's position and field.
2. **Given** a catalog with one malformed recipe entry, **When** only the ingredient list is
   shown, **Then** exactly one recipe-skip report is recorded, even though no recipe is displayed.
3. **Given** a catalog that cannot be read at all, **When** the first screen to need it is the
   ingredient list, **Then** exactly one catalog-failure report is recorded before the ingredient
   list shows its error state.
4. **Given** any catalog, **When** the person visits both destinations in either order, **Then**
   every problem in the catalog is reported exactly once, not once per destination.

---

### User Story 2 - Returning to a destination is instant (Priority: P2)

A person switching between Recipes and Ingredients expects each to come back as they left it.
Scroll position and an open recipe already survive the switch (feature 002, FR-025). On Android,
the list briefly shows its loading state on every return because the destination reads the
catalog again; on iOS, the Ingredients tab shows it on its first entry for the same reason. After this feature, once the catalog has been read, returning to a destination
shows its content immediately on both platforms, and the catalog is not read again.

**Why this priority**: It is the visible half of the same fix, and it removes a cost feature 002
recorded as accepted only until this issue was done (002 research R10). It is P2 because the
flash is brief and nothing is lost.

**Independent Test**: After the first destination has loaded, switch destinations ten times and
open and close a recipe; the loading state never appears again, and the catalog is read once in
total.

**Acceptance Scenarios**:

1. **Given** the recipe list has loaded, **When** the person switches to Ingredients for the
   first time, **Then** the ingredient list shows its content without passing through its loading
   state.
2. **Given** both destinations have been visited, **When** the person switches back and forth,
   **Then** neither destination ever shows its loading state again, and scroll position and the
   open recipe are preserved as before.
3. **Given** the catalog has been read, **When** the person opens a recipe's detail, **Then** the
   detail shows the recipe without a loading state and without a second read.

---

### User Story 3 - Every screen agrees on one read (Priority: P3)

Every screen that shows catalog content shows the result of the same read: a recipe dropped from
the list is unavailable on its detail screen, an ingredient dropped from the catalog is absent
from the ingredient list and from every recipe, and a catalog that failed fails everywhere. A
screen added later (the pantry-marked ingredient list, the matching views) joins the same read
and adds no reporting of its own.

**Why this priority**: The single read makes this true by construction; the story exists so that
it is stated and tested rather than assumed, and so the next reader follows the rule instead of
re-deriving it.

**Independent Test**: With a failing catalog, every destination and the detail screen show their
error or unavailable state and one failure is reported; with one malformed recipe, the recipe is
absent from the list and unavailable by id on detail, and one skip is reported.

**Acceptance Scenarios**:

1. **Given** a catalog that cannot be read, **When** the person visits every destination, **Then**
   each shows its error state and exactly one failure is reported.
2. **Given** a catalog with one malformed recipe, **When** detail is requested for that recipe's
   id, **Then** it is unavailable, and no additional report is made.
3. **Given** the rule is recorded in the pantry feature's contracts, **When** a new screen needs
   catalog content, **Then** the contract tells its author to use the shared load and not to
   report catalog problems itself.

---

### Edge Cases

- **The first screen to ask is not the recipes destination** (debug start at Ingredients, or a
  future launch screen): it starts the read; reports are made by the read, not by that screen.
- **Two screens ask at the same moment** (both destinations visible in a future wide layout, or a
  second destination selected while the first is still loading): both wait for the one read in
  progress; there is never a second read.
- **The screen that started the read is left before it finishes**: the read completes and is
  kept; its problems are reported once; the next screen gets the kept result.
- **The read fails**: the failure is kept for the process; every screen shows its error state;
  one failure is reported, before the first screen shows the error. No retry.
- **Android configuration change** (rotation, resize, fold): the process continues, so nothing is
  read or reported again.
- **Android process death and restore**: a new process; the catalog is read and its problems
  reported again, once. The restored destination shows its loading state until that read
  finishes, as on a fresh launch.
- **Automated tests**: each test gets its own shared load, so one test's read or reports never
  leak into another's.
- **Empty catalog** (valid, no recipes or no ingredients): the empty state everywhere, as today;
  nothing reported.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The bundled catalog MUST be read and interpreted at most once per app process,
  however many screens show its content and however many times the person enters, leaves or
  returns to them. Every screen that shows catalog content (today: recipe list, recipe detail,
  ingredient list) MUST obtain it from that one read.
- **FR-002**: Every skipped recipe entry, skipped ingredient entry and catalog-level failure
  produced by that read MUST be reported exactly once per process through the existing channels
  of `specs/contracts/diagnostics.md`, regardless of which screen asked first and whether the
  recipes destination is ever shown.
- **FR-003**: Whether, and how many times, a problem is reported MUST NOT depend on any
  particular screen or destination being shown, composed, present in the app or shown first.
  No screen reports catalog problems itself.
- **FR-004**: A catalog-level failure MUST be reported before any screen shows the resulting
  error state (the ordering rule of `specs/contracts/diagnostics.md`, unchanged).
- **FR-005**: Every screen MUST present content derived from the same read: an entry skipped by
  the read is absent from every screen, and a failed read puts every screen that shows catalog
  content into its error (or, for recipe detail, unavailable) state.
- **FR-006**: Once the read has finished, a screen that is entered or re-entered MUST present its
  loaded, empty or error state immediately, without showing its loading state first.
- **FR-007**: Before the read has finished, a screen that needs the catalog MUST show its existing
  loading state. The read MUST start when the first screen needs the catalog. Screens that ask
  while it is in progress MUST wait for it rather than start another, and a read once started
  MUST complete and be kept even if the screen that started it goes away.
- **FR-008**: The result of the read, success or failure, MUST be kept for the life of the
  process. It is never re-read, retried or invalidated within a process.
- **FR-009**: The rule MUST be recorded in `specs/002-ingredient-pantry/contracts/` in a form a
  later feature can follow without re-deriving it: one read per process, reported where it is
  read, screens never report catalog problems, and new readers use the shared read.
- **FR-010**: Each platform MUST have automated state-layer tests proving: (a) ingredient skips
  (and recipe skips and catalog failures) are reported exactly once when only the ingredient list
  is used and the recipes destination is absent; (b) moving between destinations does not read
  the catalog again or report again; (c) a screen started after the read has finished presents
  its final state first, with no loading state; (d) screens asking at the same time cause one
  read; (e) every fixture in `specs/contracts/expectations.md` still produces the same screen
  state and the same reports as before.
- **FR-011**: Apart from FR-006, nothing the person sees changes: copy, empty states, error
  states, loading state on first read, selection, scroll position and navigation behave exactly
  as specified by features 001 and 002.

### Key Entities

- **Catalog read**: the one interpretation of the bundled catalog file in a process. Produces
  either a loaded result (recipes, ingredients, recipe skips, ingredient skips) or a catalog-level
  failure. Pure; reports nothing itself (feature 002 research R2).
- **Shared load (load site)**: the one place per process that performs the catalog read, keeps
  its result, reports the read's problems once, and hands the kept result to every reader. It
  belongs to the app's state layer, not to any screen.
- **Reader**: any screen's state layer that shows catalog content. Readers ask the shared load
  for the result and derive their own state from it; they never read the file or report catalog
  problems.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: On both platforms, an automated run that uses only the ingredient list over a
  catalog with one malformed ingredient records exactly 1 ingredient-skip report (today: 0).
- **SC-002**: On both platforms, across a session of 10 destination switches plus opening and
  closing a recipe, the catalog is read exactly 1 time and each problem is reported exactly
  1 time (today on Android: one read and one set of reports per return to Recipes).
- **SC-003**: After the first read, 0 loading-state frames are shown by any screen entered or
  re-entered, on both platforms.
- **SC-004**: 100% of the existing per-fixture expectations pass on both platforms with
  unchanged screen states and unchanged reports, and the cloud gates (`make verify-catalog
  verify-references verify-expectations verify-rule-coverage verify-copy verify-screenshot-scenarios`) pass unchanged.
- **SC-005**: A maintainer adding a new screen that shows catalog content can find the rule in
  one file under `specs/002-ingredient-pantry/contracts/` without reading any code.

## Assumptions

- The catalog stays bundled and read-only for the life of the process (Principle IV). If the
  catalog ever becomes downloadable or user-authored (v2 recipe authoring), invalidation becomes
  a real problem and this feature's "never re-read" rule must be revisited; that is out of scope
  here, as the issue states.
- Feature 002's reporting channels, their privacy annotations and their ordering rule are
  unchanged; this feature moves where they are called from, not what they carry.
- iOS already keeps both destinations' state alive under one parent for the whole launch, so on
  iOS a return never reloads. The visible change there is limited to the Ingredients tab's first
  entry after Recipes has loaded, which no longer flashes its loading state; the rest is one read
  instead of two and reporting that no longer depends on the recipes destination appearing.
- Screen rendering does not change, so the screenshots committed for merge gate 6 remain current.
- PR #17 (pantry and filtering) and feature 004 (matching) will add readers; they are expected to
  adopt the shared load whichever lands first (see the plan's merge-order section).
- The owner's standing note applies: data-layer problems are not fixed by keeping UI alive
  (2026-12-18). This feature removes the duplicated read at the data boundary rather than by
  retaining screens.
