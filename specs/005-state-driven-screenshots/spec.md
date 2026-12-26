# Feature Specification: State-Driven Screenshots

> **Record of feature 005.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `005-state-driven-screenshots`

**Created**: 2026-12-19

**Status**: Draft

**Input**: User description: "As the app becomes more complex there is a growing complexity with
capturing screenshots. We need a way to do this, and so far we've been going down the scriptable
launch argument route. Is there a better way that would work on both platforms? What do other apps
do for this kind of UI testing / verification? I thought one benefit of reactive store's
architecture was that I could just set a state independently of interacting with the UI layer."
Followed by: "Spec it for HomeBar", replying to the suggested direction of shared state fixtures,
view-level rendering on each platform, and launch arguments kept to a few full-app shots driven by
a fixture name.

## Clarifications

### Session 2026-12-19

Decisions in this session were made by the agent writing the spec, under the owner's standing split:
implementation-level calls are the agent's and are recorded here with their reasons; product calls
go to the owner and are marked **owner** with the date. Every decision, including the tooling
calls made in planning, is listed in [`decisions.md`](decisions.md).

- **Q: Do rendered images replace the running-app captures as the merge gate 6 record, or sit
  beside them?** → **Replace them** (owner, 2026-12-19). The twelve compact and expanded
  shots become rendered images produced from named scenarios; the running-app captures are deleted
  when their rendered replacements are committed. The iPhone Duo fold-posture shots stay
  running-app captures (see the posture answer below). Reason: keeping both doubles the upkeep the
  feature exists to remove, and two pictures of one screen invite the question of which one is
  current. Gate 6 asks for current screenshots at both window sizes; it does not ask for a running
  app, so no amendment is needed. The README sentence "All captured from a running app" is
  replaced.
- **Q: Is this a reinstatement of snapshot testing, which constitution v2.0.0 removed?** → **No.**
  The feature generates pictures; it never compares a new picture against a recorded one in a way
  that can fail a build (FR-012). Principle V's "Snapshot tests are NOT required" and v2.0.0's
  reason for dropping them (reference images churning on every spacing change) are both left
  standing. Informing a reviewer without failing anything is in scope; a
  failing visual gate would be a MINOR amendment and is out of scope. Since 2026-12-21 a reviewer
  sees what changed in the pull request's own diff of `docs/screenshots/`.
- **Q: How is a screen put into a scenario's state: by constructing the state value directly, or by
  running the app's own state layer with the scenario's inputs?** → **By running the state layer**
  (FR-004). Each scenario names *inputs* (which catalog, which ingredients are owned, which
  filters, which recipe is open) and each platform feeds them to its real reducer or presenter
  through the dependencies it already injects, then renders whatever state results. Reason: a
  hand-built state can depict something the app can never reach, and on iOS the filtered list is
  derived inside the store, so building it by hand would duplicate logic the picture is meant to
  show. This still sets state without touching the UI, which is the property the request was
  after: no taps, no coordinates, no scripted navigation.
- **Q: What is rendered: one screen in isolation, or the app's root at the scenario's
  destination?** → **The root**, so each picture includes the top-level navigation (tab bar,
  navigation rail or bar) the way the current gate 6 shots do. Reason: Principle III's adaptive
  navigation is part of what gate 6 evidences, and an isolated screen would hide it. Device chrome
  outside the app (status bar, home indicator, hardware frame) is not drawn.
- **Q: Where are scenarios defined?** → **Once, in a shared contract file both platforms read**
  (`specs/contracts/screenshots/scenarios.json`, FR-002). Reason: Principle III puts shared
  meaning in versioned contracts. Two lists kept in step by hand is the drift the contracts exist
  to prevent, and a shared file is what makes the iOS and Android pictures of one scenario show
  the same data.
- **Q: Where do the scenario catalogs come from?** → **The bundled catalog by default, or an
  existing fixture under `specs/contracts/fixtures/`** (FR-003). Empty and failed states reuse
  `empty-catalog.json` and `not-json.json`, whose outcomes `expectations.md` already contracts.
  Reason: no new catalog data to keep in parity.
- **Q: How is the loading state captured, given it normally lasts a fraction of a second?** →
  A scenario may name a catalog that **never finishes loading** (FR-003). The state layer is then
  genuinely in its loading state, not a drawing of one.
- **Q: Are fold postures rendered too?** → **No.** Rendered scenarios cover window sizes only. The
  nine iPhone Duo posture shots stay running-app captures. Reason: iOS reports folds from hardware
  geometry that a rendered view has no supported way to fake, and Android rendering one while iOS
  cannot would break the symmetry Principle III asks for. Posture behaviour is already asserted by
  the shared `fold-cases.json` fixture at the state layer; the pictures are evidence on top.
- **Q: Which machine produces the committed images?** → *Superseded on 2026-12-21; see the
  session below.* The first answer was continuous integration, with a command that pulled CI's
  images into the tree.
- **Q: What happens to the existing launch arguments `-startDestination` and `-startRecipe`?** →
  **Replaced by a single debug-only scenario argument** (User Story 3, FR-014). The running app
  can load any scenario by name, which the posture captures use. Reason: one vocabulary of named
  states for every picture, rendered or captured, instead of a growing list of flags that each
  encode one navigation path.
- **Q: How are rendered files named?** → The existing schema
  `<platform>_<device>_<state>.png` is kept. For rendered images the *device* field is the
  rendered window width with its unit (`ios_402pt_…`, `android_411dp_…`), and *state* is the
  scenario's screen, size class and optional variant (`ingredient-list-compact-category`). Device
  captures keep their device names (`ios_iphone-duo_…`), so a reader can tell the two kinds apart
  from the name alone.
- **Q: Which scenarios ship first?** → The three screens at both sizes (today's twelve), plus the
  empty, failed and loading states of the recipe list and the ingredient list at compact size, plus
  the ingredient list with owned ingredients and with an active filter (FR-016) (owner,
  2026-12-19; extended by four compact ingredient-list states for issue #20, see Session
  2026-12-20; the owned and filter scenarios renamed and the filter split, see "Session
  2026-12-21: names and timing"). Reason: Principle VII's definition of done names empty and error states; this
  is the first time they can be evidenced without hand-editing a catalog on a device.
- **Q: Does this feature depend on unmerged work?** → **Yes, on 002 User Stories 2 and 3** (PR #17)
  for the owned and filter inputs, and on PR #16's posture capture script for User Story 3.
  Implementation of the affected tasks waits for those merges; the rest does not.
- **Q: Does a rendered image show the window, or the whole scrollable content?** → **The window**,
  at its initial scroll position, exactly as tall as the scenario's size (FR-007). Reason: that is
  what a person sees and what today's shots show; a full-length list would also make the image
  change whenever a recipe is added to the catalog.
- **Q: Which build's images may be pulled into the tree?** → *Withdrawn on 2026-12-21*, along
  with CI rendering. What a local refresh records instead is answered below.

### Session 2026-12-21

- **Q: Does continuous integration render and publish the screenshots?** → **No. Screenshots are
  rendered and refreshed locally only** (owner, 2026-12-21). The goal is an easy way for a
  contributor to capture what the app looks like now so a human reviewer can see it; full CI
  integration is not needed yet. CI keeps the contract check (FR-008) and the state-layer tests,
  and no longer renders, uploads, reports on or pulls images. Constitution gate 6 asks only for
  current screenshots at both sizes on both platforms, so no amendment is needed.
- **Q: Which machine produces the committed images?** → **The machine that rendered them**
  (FR-009, FR-010). iOS renders on a Mac with Xcode; Android renders on any machine with the
  Android SDK, with no emulator. One command per platform copies that platform's render into
  `docs/screenshots/` and leaves the other platform's images alone, so the two can be refreshed on
  different machines and in different commits. Reason: today iOS work happens on the Mac and
  Android work on the Windows PC, and neither has the other's toolchain.
- **Q: What does a local refresh record, given there is no CI run to point to?** → Per platform:
  the commit the render ran on and whether the working tree had uncommitted changes, the contract
  version, the machine's operating system, and the renderer's toolchain (FR-011). Reason: images
  from two machines can differ slightly in fonts and anti-aliasing, so a reviewer needs to know
  where a picture came from to judge a small difference.
- **Q: What does the refresh do with a partial render?** → **Refuses it** (FR-010). If any image
  the contract lists for that platform is missing from the render, nothing is copied. Reason:
  without a CI report, this is what keeps every scenario and size present on both platforms
  (SC-006).

### Session 2026-12-20

Issue #20 asks for the ingredient list's filter and empty states at compact width on both
platforms, and depends on this feature to capture them. These answers fold it into the first
contract. The same split applies; answers marked **product call** change what the spec promises
or what the screenshots show, and wait for the owner's review (see [`decisions.md`](decisions.md),
"Issue #20 states").

- **Q: Are issue #20's states added to this feature's first contract, or left for a later
  change?** → **Added to the first contract** (**product call**, 2026-12-20, pending the owner's
  review). FR-016 gains four compact ingredient-list scenarios: narrowed by a search (`rum`),
  narrowed by one category (Liqueurs), a search that matches nothing (`zzz`), and the owned filter
  on with nothing owned. The contract grows from 11 scenarios and 32 images to 15 and 40. Reason:
  the issue cannot be met until this feature exists, each state is one contract entry with no
  platform code beyond what FR-016 already requires (filters and an empty pantry), and 002
  FR-010 and SC-008 name these presentations as ones that must stay distinct.
- **Q: Issue #20's fifth state, owned-only with a seeded pantry, overlaps the existing scenarios.
  Is it added as its own scenario?** → *Reversed by the owner on 2026-12-21: it is added, as
  `ingredient-list-owned-only`, and `ingredient-list-filtered` is removed; see "Session
  2026-12-21: names and timing".* The original answer was **No; `ingredient-list-filtered` covers
  it** (**product call**, pending review). That scenario already has the owned filter on over the sample pantry
  (with Spirits also selected) at both sizes, and `ingredient-list-owned` shows the same pantry
  unfiltered. The new category-only scenario shows the category control alone, so owned-only
  alone is the one combination not drawn by itself. If the owner wants it isolated, it is one more
  entry (`ingredient-list-owned-only`, two images). The issue's suffix
  `ingredient-list-compact-owned` keeps this feature's meaning (the pantry, no filter), not the
  issue's (the owned filter on). *Also reversed 2026-12-21: that scenario is now
  `ingredient-list-marked`, so no file is named `owned` at all.*
- **Q: Which file names do issue #20's images take: the issue's device names
  (`android_phone-emulator-411dp_…`, `ios_iphone-18-pro_…`) or this feature's widths?** →
  **This feature's widths** (`ios_402pt_ingredient-list-compact-search.png`,
  `android_411dp_ingredient-list-compact-bar-empty.png`). The state suffixes are the issue's,
  unchanged. Reason: these are rendered images, and the device field is how a reader and the
  refresh tell a rendered image from a device capture (FR-005, FR-013); a device name would make
  the refresh treat them as captures it must never touch.
- **Q: Which pantry do the search and category scenarios use?** → **None** (the default, nothing
  owned). Reason: each image then shows one control's effect alone. `ingredient-list-search-empty`
  also owns nothing, so the only input that differs from `ingredient-list-bar-empty` is which
  filter is on.
- **Q: The issue names a twelve-ingredient seeded pantry. Is it added as a second pantry?** →
  **No.** The owned scenarios use the existing `home-shelf` pantry. Reason: one sample pantry
  keeps the pictures comparable, and the twelve-ingredient seed was a workaround for running-app
  captures, which rendered images replace (owner, 2026-12-19).
- **Q: Does adding these scenarios bump the contract's `schemaVersion`?** → **No.** They use only
  existing keys, which the contract says is not a version change. *(The answer also said version
  1 had not merged and so nothing read it yet. That stopped being true when PR #35 merged the
  readers on 2026-12-21; the contract's own rule still applies.)* The constitution's general wording
  ("A change to anything under `specs/contracts/` MUST bump the contract's `schemaVersion`") reads
  more broadly; that tension predates this session and is recorded in `decisions.md` as a proposed
  clarification for the owner, not resolved here.
- **Q: Are these four states rendered at expanded size too?** → **No, compact only**, as the issue
  scopes them. Reason: the filter and empty states do not change the layout, and the expanded
  ingredient-list images already show the column reflow.
- **Q: What if a platform does not show a filter's control in the initial window (for example, an
  iOS search field collapsed at the initial scroll position, or a category chosen from a closed
  menu)?** → **The image shows what the app shows.** The narrowing indication (002 FR-015) is what
  evidences an active filter; this feature changes no screen to make a control visible. Reason: a
  screenshot that the app was changed to produce is not a record of the app.
- **Q: Quickstart §5 used `ingredient-list-search` as its throwaway example scenario, which is now
  a real one. What does it use?** → A category scenario the contract does not contain
  (`ingredient-list-garnish`), so the proof of SC-002 still adds a genuinely new entry.

### Session 2026-12-21: names and timing

The owner found an iOS layout bug (issue #36): with a filter turned on, the ingredient list's
large title left empty space above the search field, and the title and search field scrolled
up under the "Showing N of M" banner. The rendered `ingredient-list-filtered` image showed the
same state drawn correctly, and its name and `ingredient-list-owned`'s did not say what each image
shows.

- **Q: Why did the rendered filtered image not show issue #36?** → Every scenario's filters are in
  the state the screen starts with, so the banner exists from the screen's first layout. The bug
  needs the banner to appear after the screen has already laid out, which is how a person meets
  it: the list loads, then they turn a filter on. The renderer also never scrolls (FR-007), which
  is the second half of what the owner saw.
- **Q: Are the owned and filtered scenarios renamed?** → **Yes** (owner, 2026-12-21). Names say
  what the image shows:
  - `ingredient-list-owned` → **`ingredient-list-marked`**: the sample pantry marked, no filter.
    "Owned" next to an owned-only toggle read as the filter being on.
  - `ingredient-list-filtered` is **removed** and split into **`ingredient-list-owned-only`** (the
    owned filter alone, over the sample pantry, at both sizes) and the existing
    **`ingredient-list-category`** (Liqueurs, compact). The old scenario combined Spirits with
    owned-only, but only the owned-only control looks different when on, so the image read as
    owned-only.
  - The contract stays at 15 scenarios and 40 images.
- **Q: Can a scenario turn its filters on after the screen has loaded?** → **Yes; a new
  requirement, FR-018** (owner, 2026-12-21). A scenario may say its filters are applied after
  load. The platform then starts the screen with no filters, lets it settle and lay out, sends the
  filter changes to the state layer as the same actions or events the controls send, lets it
  settle again, and renders. This is still FR-004 (inputs to the real state layer, no
  hand-built state) and FR-009 (no taps, no driving the interface). Reason: a fault that
  depends on a change arriving after first layout is invisible to a scenario that starts in its
  final state. `ingredient-list-category` uses it, because a category picked after load is
  exactly issue #36.
- **Q: Does FR-018 bump the contract's `schemaVersion`?** → **Yes, to 2.** It adds a key, and
  version 1 has merged with readers that refuse unknown keys. Both platforms' readers move to
  version 2 in the same change (constitution, Contract changes).
- **Q: Does FR-018 catch the scrolling half of issue #36?** → **No.** Images stay at the
  initial scroll position (FR-007). Scrolling is a different input, deliberately left out; a
  fault that shows only after scrolling still needs a person to look.

### Session 2026-12-22: filters after load, planned

FR-018 was written on 2026-12-21 but never planned; tasks T048–T053 named the work in a line
each. This session plans it. Answers are the agent's under the standing split unless marked
**owner**; ★ marks an agent call that changes what an image shows or what the spec promises.
All are in [`decisions.md`](decisions.md) (O6, O7, A42–A55).

- **Q: Does FR-018 stay in this feature and PR #23, or become its own spec?** → **It stays**
  (**owner**, 2026-12-22). The agent had suggested a separate spec because merge gate 7 would
  have required a declared correction on every planning commit after PR #23's code. The owner
  chose instead to drop the spec-before-code rule (**owner**, 2026-12-22): constitution 4.0.0
  (PR #43) lets spec and code be written in tandem. Until PR #43 merges and PR #23 merges `main`,
  gate 7 still runs on PR #23 and will flag this session's commits; that is expected and goes away
  with the amendment.
- **Q: Is the search text delivered as one action, or one per character?** → **One action with
  the whole query.** Both search fields send the field's whole value on each edit (iOS
  `queryChanged(String)`, Android `QueryChanged(query)`), so one action is exactly what the control
  sends for a paste. The banner appears on the first non-empty query either way, so per-character
  delivery adds states without adding a case the fault depends on.
- **Q: Does the state layer settle after each criterion, or once after all?** → **After each.** A
  person changes one control at a time, and on Android each event has to go through the event sink
  of the state the previous one produced.
- **Q: Do animations stay off for an after-load scenario?** → **Yes** (FR-007, SC-003). If the iOS
  render then fails to show issue #36 without its fix, SC-007 fails and the work stops for the owner
  (task T055).
- **Q: Which criteria are delivered?** → **Only those that differ from the default**: a non-empty
  query, each listed category, and owned-only when `true`. An empty query or `false` is already the
  starting state.
- **Q: May `afterLoad` be combined with a `pending` catalog, or with filters that set nothing?** →
  **No; the contract check refuses both.** A pending catalog never settles, so there is no "after
  load"; and with nothing to deliver the key would claim a timing the image does not show.
- **Q: What does the state-layer test compare between an after-load scenario and the same filters
  given initially?** → **What a screen can show**: the criteria, the visible ingredient ids in
  order, the narrowed and total counts, the emptiness presentation and the owned set (SC-008). Not
  whole-state equality: Android's state carries an event-sink closure, and the two paths may differ
  in fields no screen reads.
- **Q: Does the debug launch (User Story 3, not built yet) apply an after-load scenario's filters
  after load too?** → **Yes, the same way** (★). The launch exists to open the running app in the
  state the rendered image shows, including how it got there.
- **Q: Where do SC-007's before-fix and with-fix images go?** → **`docs/evidence/005-sc-007/`,
  committed, and shown in the pull request.** Not under `docs/screenshots/`, where a refresh removes
  any rendered-looking file the contract does not list (FR-013).
- **Q: Is Android's `ingredient-list-category` image expected to change?** → **No.** Android's
  narrowing header has always sat inside the grid, and issue #36 was iOS-only. Android still
  applies the filter after load, for parity (constitution Principle III); any difference is noted
  in the pull request and fails nothing (FR-012).
- **Q: What, measurably, is "the screen has completed a layout"?** → **iOS**: the renderer's
  existing post-settle wait and the window's `layoutIfNeeded()` have returned. **Android**: Compose
  is idle and no node carries the "Loading" description, the screenshot test's existing settle
  condition. Both are how each renderer already decides the first frame is final.
- **Q: Does a version 2 reader still accept a version 1 file?** → **No.** Readers accept exactly
  the version they are written for, as the edge case "The contract's version and a platform's
  reader disagree" and the catalog readers already do.

A further clarify pass found no question whose answer would change a test or the plan.

## User Scenarios & Testing *(mandatory)*

The users of this feature are the people and agents who build HomeBar and the reviewers who read
its pull requests. There is no change visible to a person using the app.

### User Story 1 - Regenerate every gate 6 screenshot without driving the app (Priority: P1)

A change touches the ingredient list. Today, refreshing its screenshots means launching each app
on a simulator or emulator, waiting for a cold start, passing launch arguments, resizing the
Android window, and capturing by hand on two machines. Instead, the contributor runs one command
per platform and gets every compact and expanded screenshot,
rendered from the app's own state layer, with no taps, no coordinates and no emulator.

**Why this priority**: This is the cost the request is about, and it falls on every pull request
that touches a screen (gate 6). Everything else in the feature builds on being able to render a
named state.

**Independent Test**: On a clean checkout, run the Android render with no emulator or device
attached, and the iOS render without launching or driving the app yourself. Confirm both
produce one image per scenario and size, named per the schema, showing the expected screen at
the expected width.

**Acceptance Scenarios**:

1. **Given** a checkout with no emulator running, **When** the Android render runs, **Then** it
   writes one image for every scenario and size the contract lists for Android.
2. **Given** nobody launches or drives the app, **When** the iOS render runs, **Then** it
   writes one image for every scenario and size the contract lists for iOS.
3. **Given** the scenario that opens the Old Fashioned, **When** it is rendered on both platforms,
   **Then** both images show the Old Fashioned's detail with the same ingredient lines.
4. **Given** the expanded size, **When** the ingredient list is rendered, **Then** the image shows
   the multi-column layout `contracts/layout.md` specifies for that width, and the top-level
   navigation each app uses at that width.
5. **Given** the same commit and the same rendering environment, **When** the render runs twice,
   **Then** every image is identical between the two runs.
6. **Given** the `ingredient-list-search-empty` and `ingredient-list-bar-empty` scenarios, **When**
   they are rendered on either platform, **Then** the first shows 002's "No matches" presentation
   and the second "Your bar is empty", each with its own wording from 002 `contracts/copy.md`,
   and neither is the empty-catalog presentation.

---

### User Story 2 - Add a new screenshot by naming a state, not writing a script (Priority: P2)

A later feature adds a "two away" group to the recipe list. Its author wants a screenshot of the
list with a pantry that produces that group. They add one entry to the shared scenario file (an
id, the screen, the owned ingredients) and both platforms render it on the next run. No capture
script grows, and no platform-specific test is written for the picture itself.

**Why this priority**: This is what keeps screenshot cost flat as the app grows, which is the
underlying complaint. It is ranked below Story 1 because it is only valuable once rendering exists.

**Independent Test**: Add a scenario that combines an existing screen with a new set of inputs,
change no platform code, and run both renders. Confirm a new image appears on each platform and
that it reflects the new inputs.

**Acceptance Scenarios**:

1. **Given** a new scenario using an existing screen and existing input kinds, **When** both
   renders run, **Then** each produces an image for it without any platform source change.
2. **Given** a scenario naming owned ingredients, **When** it is rendered, **Then** exactly those
   ingredients show as owned.
3. **Given** a scenario naming a filter, **When** it is rendered, **Then** the list shows the
   filtered result and the indication that the list is narrowed, as 002 specifies.
4. **Given** a scenario that names a recipe, ingredient or fixture that does not exist, **When**
   either render runs, **Then** the run fails and names the scenario and the unknown reference,
   rather than rendering a fallback screen.
5. **Given** a scenario is removed from the contract, **When** the screenshots are refreshed,
   **Then** its images are removed from `docs/screenshots/` too.

---

### User Story 3 - Open the running app in a named state (Priority: P3)

Some pictures still need the real app on a real device or simulator: the iPhone Duo at each fold
posture today, store images later. The person capturing them launches the debug app with a
scenario name and it opens directly in that state, with the same data the rendered images use and
without touching the pantry they keep on that simulator.

**Why this priority**: It serves a small number of captures and is independently cuttable; the
rendered path covers gate 6 without it. It replaces two single-purpose launch arguments with one.

**Independent Test**: Launch the debug app on a simulator and on an emulator with the argument
naming the Old Fashioned scenario and confirm both open on that recipe. Launch with the owned
scenario, quit, relaunch normally, and confirm the device's own pantry is unchanged.

**Acceptance Scenarios**:

1. **Given** a debug build, **When** it is launched with a scenario name, **Then** it opens at that
   scenario's destination with that scenario's catalog, pantry, filters and open recipe.
2. **Given** a debug build launched with a scenario naming owned ingredients, **When** the app is
   later launched without the argument, **Then** the device's stored pantry is exactly as it was
   before.
3. **Given** a release build, **When** it is launched with a scenario name, **Then** the argument
   is ignored and the app starts normally.
4. **Given** an unknown scenario name, **When** a debug build is launched with it, **Then** the
   app starts normally and records the unknown name in its debug log.

---

### Edge Cases

- **A scenario lists a size its screen does not support.** Not possible: every screen is required
  at both sizes by gate 6. A scenario may narrow its sizes (FR-006) but may not add new ones.
- **A catalog fixture skips some entries.** The scenario renders what the state layer loads; skips
  are reported by the app's own diagnostics, as in production.
- **Two scenarios produce the same file name.** The contract check fails before any rendering
  (FR-008).
- **A render runs on a different OS version or machine.** It produces images that may differ
  slightly from the committed ones in fonts or anti-aliasing with no change to the screen. The
  provenance record says which machine and toolchain produced each platform's committed images
  (FR-011), so a reviewer can tell the two causes apart.
- **The rendered image catches a transient state** (an animation midway, a placeholder). The
  render waits until the state layer has settled and animations are disabled (FR-007).
- **Dynamic content.** No HomeBar screen today shows the current date or random data. Should one
  appear, the scenario must pin it (FR-007).
- **The contract's version and a platform's reader disagree.** The reader refuses the file and the
  render fails, as catalog readers do with an unknown schema version.

## Requirements *(mandatory)*

### Functional Requirements

**Scenarios**

- **FR-001**: A *scenario* MUST name one state of the app by its inputs: a destination, a catalog
  source, a set of owned ingredients, filter criteria, an open recipe, and the window sizes to
  render. Every field but the identifier, screen and destination has a default (bundled catalog,
  nothing owned, no filters, no recipe open, both sizes).
- **FR-002**: Scenarios MUST be defined once, in a versioned contract under `specs/contracts/`
  that both platforms read. Neither platform may define a scenario of its own.
- **FR-003**: A catalog source MUST be one of: the bundled catalog; a named fixture file under
  `specs/contracts/fixtures/`; or *pending*, a source that never finishes loading.
- **FR-004**: A platform MUST produce a scenario's state by supplying the scenario's inputs to its
  own state layer (the same reducer or presenter the app runs, with its dependencies substituted)
  and letting it settle. It MUST NOT construct the resulting state value by hand. A screenshot
  therefore can only depict a state the app can reach.
- **FR-005**: A scenario's file name MUST be derived from it: platform, rendered width with unit,
  then screen, size class and optional variant, per the `docs/screenshots/` schema.
- **FR-006**: The contract MUST define the window sizes once per platform: for each size class
  (compact, expanded) the width, height and display scale on iOS and on Android. These MUST match
  the devices today's gate 6 shots were taken on (iOS: iPhone 18 Pro, iPad Pro 13-inch (M5);
  Android: the 411dp phone emulator, and the same emulator at 1333dp).
- **FR-007**: A rendered image MUST show the window at the scenario's size and its initial scroll
  position, after the state layer has settled, with animations disabled. Anything that varies between runs (time, randomness) MUST be fixed by the
  scenario or the render.
- **FR-008**: A check MUST fail, before rendering, when the contract is malformed, two scenarios
  would produce the same file name, or a scenario references a fixture, recipe or ingredient that
  does not exist. The check runs with the repository's other verifiers.

**Rendering and refreshing**

- **FR-009**: Each platform MUST render every scenario at each of its sizes with one command,
  without driving the app's interface (no taps, navigation scripts or window resizing) and
  without an Android emulator or device. On iOS the app may run only as the host of the test
  process. The render MUST include the app's top-level navigation and MUST NOT draw device
  chrome.
- **FR-010**: Images are rendered and refreshed locally. Copying one platform's render into
  `docs/screenshots/` MUST be one command, run on the machine that rendered it, and it MUST NOT
  change the other platform's images or provenance. It MUST refuse, copying nothing, when the
  render is missing any image the contract lists for that platform. Continuous integration does
  not render, publish or pull screenshots.
- **FR-011**: Every refresh MUST write a provenance record alongside the images, per platform: the
  commit the render ran on and whether the working tree had uncommitted changes, the contract
  version, the machine's operating system, and the rendering toolchain.
- **FR-012**: Nothing in this feature MAY fail a build because a rendered image differs from a
  committed one. A reviewer sees which images changed, were added or were removed in the pull
  request's diff of `docs/screenshots/`.
- **FR-013**: A refresh MUST remove that platform's rendered images whose scenario no longer exists, and MUST NOT
  touch device captures (files whose device field names hardware).

**Running-app scenarios**

- **FR-014**: Debug builds on both platforms MUST accept a scenario name at launch and start in
  that scenario's state, with the same catalog, pantry, filters, destination and open recipe the
  rendered image uses. The `-startDestination` and `-startRecipe` arguments (iOS) and
  `startDestination` and `startRecipe` extras (Android) MUST be removed.
- **FR-015**: A launch with a scenario MUST NOT read from or write to the device's stored pantry.
  Release builds MUST ignore the argument entirely, and the scenario contract MUST NOT ship in a
  release build.

**Initial scenarios**

- **FR-016**: The contract MUST include: recipe list, recipe detail (the Old Fashioned) and
  ingredient list at both sizes; the recipe list and the ingredient list in their empty, failed
  and loading states at compact size; the ingredient list with the sample pantry marked and no
  filter (`marked`), and with only the owned filter on over that pantry (`owned-only`), at both
  sizes; and, at compact size, the ingredient list narrowed by a search, narrowed by one category
  with that category applied after load (FR-018), with a search that matches nothing, and with the
  owned filter on while nothing is owned (issue #20). A scenario's variant MUST name what its
  image shows, not only which inputs it sets.
- **FR-018**: A scenario MAY state that its filters are applied **after load**
  (`"filtersApplied": "afterLoad"`). A platform MUST then supply the scenario's other inputs, let
  the state layer settle and the screen complete a layout with no filter active, then deliver each
  criterion that differs from its default to the state layer as the same action or event the
  screen's own control sends, in the order query (one action carrying the whole text), each
  category in the order the contract lists them, then owned-only, letting the state layer settle
  after each, and render only after the last has settled. The default (`"initially"`) is that
  filters are part of the starting state, as before. The contract check MUST refuse `afterLoad`
  without filters, with filters that set nothing, or with a `pending` catalog. Adding the key is a
  `schemaVersion` bump to 2: both platforms' readers and the contract check MUST accept exactly
  version 2, in the same change. Delivering filters after load MUST add no code path to release
  builds, and the debug launch (FR-014) MUST apply an after-load scenario the same way.

**Documentation**

- **FR-017**: `docs/screenshots/README.md` MUST describe how images are produced and refreshed,
  which images are rendered and which are device captures, that renders from different machines
  can differ slightly, and MUST drop the instructions this feature makes obsolete.

### Key Entities

- **Scenario**: One named state of the app, by its inputs. Identifier, screen, optional variant,
  destination, catalog source, owned ingredients, filter criteria, open recipe, sizes.
- **Window size**: A named size class with each platform's concrete width, height and scale.
- **Rendered image**: One scenario at one size on one platform; its name is derived from those
  three.
- **Provenance record**: For each platform, which commit, machine, toolchain and contract version
  produced the committed rendered images.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every gate 6 screenshot on both platforms is regenerated with zero manual steps on
  the device: no taps, no window resizing, no waiting for a cold start, and no emulator.
- **SC-002**: Adding a scenario for an existing screen changes exactly one file (the scenario
  contract), and both platforms produce its image on the next run.
- **SC-003**: Two renders of the same commit in the same environment produce identical images,
  100% of the time.
- **SC-004**: *Removed on 2026-12-21.* It asked for refreshes from a session with no Mac and no
  Android SDK, which only CI rendering made possible.
- **SC-005**: For every committed rendered image, a reader can tell from the provenance record
  which commit, machine and toolchain produced it.
- **SC-006**: For every scenario and size, an image exists on both platforms.
- **SC-007**: *Removed on 2026-12-22 (owner, decision O9).* It asked for the iOS
  `ingredient-list-category` image to show issue #36 when rendered without the fix. It does not
  (research R13). The rendered images are not expected to catch every fault.
- **SC-008**: For every scenario that applies its filters after load, both platforms' state-layer
  tests show it settling to the same criteria, visible ingredient ids in order, narrowed and total
  counts, emptiness presentation and owned set as the same filters given initially.

## Assumptions

- 002 User Stories 2 and 3 (PR #17) merge before the owned and filter scenarios are implemented.
  The contract includes those inputs from its first version.
- The iPhone Duo posture capture script (PR #16) merges before User Story 3 is implemented; until
  then it keeps using the launch arguments it has.
- Rendered images are an honest record of a screen even without device chrome; safe-area insets
  that only a physical device reports (the camera housing, the home indicator) are not drawn.
- A contributor refreshing screenshots has a Mac with Xcode for iOS and a machine with the Android
  SDK for Android, as the owner does (the MacBook Air and the Windows PC). Continuous integration
  does not need to render.
- Dark appearance, larger text sizes and locales other than English are out of scope; each is a
  later scenario dimension, not a new mechanism.
- Merge gate 6 is unchanged in wording and meaning; this feature changes how it is met.
- Issue #36's fix (PR #37) is on this branch. Its iOS commits (`ea154dd`, `231424e`, `ffdbc6a`)
  were reverted together on a scratch branch to produce the without-fix render.
- The iOS renderer's technique (a real `UIWindow` in the test host, animations off) does not
  always draw a late safe-area change the way the running app does: issue #36 shows in the app
  and not in the render (research R13). This is a known limit.
