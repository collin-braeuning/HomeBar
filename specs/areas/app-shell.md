# App shell

**Area**: `app-shell` · **Rule prefix**: `SHL`
**Covers**: The top-level destinations and how the app moves between them and adapts its navigation to the window; launch and the one shared catalog load; the layout rules every screen follows at both postures; the app-wide presentation and copy rules; diagnostics; and the rules every store of the person's data follows.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the app does now and is the source of truth for the app shell
(constitution, Principle I). Where it and an implementation disagree, the implementation is wrong,
unless the disagreement is listed under "Differences from the code", where it waits for the owner's
decision. The feature folders it names explain why a rule changed; each is the record of one
change, not the current rules.

## Scope

In this area: the top-level destinations, how they are reached, and what survives moving between
them; where the app starts, including the debug-only start arguments the app reads at launch; the
shared catalog load (one read per process, reported where it is read, kept for the process); the
layout rules every screen applies (where a hinge is, which folds count, occlusions, posture is not
device identity, the 280 minimum both platforms share, what tests can and cannot assert about the
hinge); app-wide presentation rules (labels, reachability, tone, how copy is held in parity); the
diagnostic channels, summarised here and defined in the shared contract; and the rules every store
of the person's data follows (identity, owner, timestamps, soft delete, schema versions, failure).

Neighbouring topics and the areas that own them:

- The recipe list and the recipe screen, selection, the recipe screen's one-or-two-column decision
  (its 600 breakpoint, gap and widths), opening a recipe's source
  link in the device's browser, the recipe preferences store's own expectations (F, U and B rows)
  and a choice that could not be saved, and the recipe screens' loading, empty and error copy:
  [recipes](./recipes.md#rules).
- The ingredient list, its grid and the grid's own fold decision and column table, search and
  filters and how long filter criteria live, owned marks, the pantry store's own expectations
  (P rows), orphaned pantry records, and the ingredient list's loading, empty and error copy:
  [pantry](./pantry.md#rules).
- The match engine: [matching](./matching.md#rules).
- The catalog document itself: its fields, decoding, which entries are skipped, the causes of a
  catalog-level failure, skip records, the bundled tier being read-only, and the shipped-catalog
  count check: [catalog-format](./catalog-format.md#rules).
- How amounts are shown and spoken: [units](./units.md#rules).
- The screenshot scenario contract, the renderers, merge gate 6 and the iPhone Duo captures, CI,
  and what each `make verify-*` check does (including how `verify-copy` reads copy tables):
  [screenshots-and-ci](./screenshots-and-ci.md#rules).

Two shared contracts describe current behaviour across areas and stay where they are:
[`specs/contracts/diagnostics.md`](../contracts/diagnostics.md) (the diagnostic channels, their
payloads, ordering and privacy) and [`specs/contracts/expectations.md`](../contracts/expectations.md)
(what each catalog fixture must produce, the presentation expectations, and the coverage each
platform owes). This area links to them rather than copying them.

## Rules

### Destinations and navigation

- **SHL-001** The app has exactly three top-level destinations, in this order: Recipes (the recipe
  list), Ingredients (the ingredient list) and Settings (SHL-059). Each is reachable in one
  activation from the others, through each platform's own top-level navigation: on iOS a tab bar
  (`TabView`) at every window width; on Android a `NavigationSuiteScaffold`, which is a bottom bar
  on a compact window and a rail on a wider one, as the scaffold's default decides from the window.
  The two chromes differ on purpose (constitution III); the information architecture is the same.
  *(changed in 029)*
- **SHL-002** The app opens on Recipes. The only exceptions are the debug start arguments
  (SHL-009, SHL-010) and Android's restore of a saved destination (SHL-006). *(changed in 002)*
- **SHL-003** The selected destination is state held by the root of each platform's state layer
  (iOS `RootFeature.State.destination`; Android the root state from `rememberRootState`). Only a
  select action or event changes it, and selecting a destination changes that value and nothing
  else (constitution II). *(changed in 002)*
- **SHL-004** Moving to another destination and back keeps each destination's own state: each
  list's scroll position, the recipe that was open or selected, the recipe list's search, filters and
  open filter sheet ([REC-023](./recipes.md)), and the ingredient list's search term and filter criteria (how long those live is [pantry](./pantry.md#rules)'s). Keeping that
  state only while its destination is on screen does not satisfy this rule: it MUST survive the
  destination not being shown. *(changed in 029)*
- **SHL-005** Scroll position is view state kept by each platform's own navigation, never mirrored
  into the state layer. On iOS the `TabView` keeps the destinations' views alive. On Android only
  the active destination is composed; the inactive one leaves composition and its saveable state
  (its list's scroll position and its navigation stack) and its retained state are held, keyed by
  destination, until the person returns, and the retained state ends with the process.
  *(changed in 029)*
- **SHL-006** On Android the selected destination, each destination's navigation stack and the selected
  recipe are saved with the Activity's state, so a configuration change (rotation, resize, fold) or a
  process death and restore returns the person to the destination, and the recipe, they were on. On iOS
  a process is a launch, and each launch starts at Recipes with nothing selected. This difference is
  intended: each platform restores what its own lifecycle restores. *(changed in 019)*

### Launch

- **SHL-007** Reaching the first screen needs no account, no setup step, no permission prompt and
  no network call: its content comes from the catalog bundled in the app. *(changed in 002)*
- **SHL-008** The app is fully usable with no network connection at any point. No screen, no
  catalog read and no store of the person's data needs or waits for a remote service.
  *(changed in 011)*
- **SHL-009** Debug builds read a start-destination argument at launch: on iOS
  `-startDestination <value>`, on Android the intent extra `startDestination`. The value `recipes`
  starts at Recipes, `ingredients` at Ingredients and `settings` at Settings; an absent, empty or
  unrecognised value starts at Recipes. *(changed in 029)*
- **SHL-010** Debug builds read a start-recipe argument at launch: on iOS `-startRecipe <uuid>`, on
  Android the intent extra `startRecipe`. A UUID-shaped value implies the Recipes destination and
  wins over a disagreeing start destination. The recipe is selected once the catalog has loaded, only
  if the id is in the loaded catalog, and opens where a selected recipe would: beside the list with two
  panes, or as a screen of its own with one. An absent, malformed or unknown id leaves nothing
  selected, with no error state. *(changed in 019)*
- **SHL-011** Release builds ignore both start arguments: iOS compiles their parser out
  (`#if DEBUG`), and Android reads the extras only when `BuildConfig.DEBUG` is true. A release launch
  always follows SHL-002. *(changed in #4)*

### Settings

- **SHL-059** Settings is the third destination. It shows, in this order and in each platform's own
  settings style, what the app sends, a link to the privacy policy and the app's version, in the
  words of [Copy](#copy). Its title is a heading to assistive technology, and its icon is
  `gearshape` on iOS and Material's filled `Settings` on Android. It shows nothing from the catalog,
  so it has no loading, empty or error state. On Android, Back from it goes to Recipes, as it does
  from Ingredients. *(added in 029)*
- **SHL-060** Activating the privacy policy link opens
  `https://collin-braeuning.github.io/HomeBar/privacy` in the device's browser. The app does not
  load the page. With no browser it does nothing, as a recipe's source link does
  ([REC-058](./recipes.md#rules)). *(added in 029)*
- **SHL-061** Settings follows the layout rules of every screen: no text or control beneath a hinge
  or an occlusion (SHL-025), and every row reachable at the largest text size (SHL-032, SHL-033).
  Its content is at most 600 points (iOS) or dp (Android) wide, from the leading edge, so that lines
  stay short enough to read. *(added in 029)*

### The shared catalog load

Written first in 002 (`catalog-loading.md`) and 006 (`shared-catalog.md`), both now records.
006's obligations S1 to S8, which some tests still name, are SHL-012 to SHL-020 below
(S1 SHL-012, S2 SHL-016, S3 SHL-014, S4 and S5 SHL-015, S6 SHL-018, S7 SHL-019, S8 SHL-012 and
SHL-016).

- **SHL-012** The bundled catalog is read and interpreted at most once per app process, by one
  shared load, however many screens show its content and however often the person enters, leaves
  or returns to them. Every screen that shows catalog content gets it from that load, and no screen
  reads the catalog file or calls the decoder itself. The readers today are the recipe list and the
  ingredient list on both platforms; the recipe screen shows the recipe list's state and is not a
  separate reader. *(changed in 019)*
- **SHL-013** The read starts when the first screen asks for the catalog, whichever screen that is;
  nothing reads at launch. The app can open on any destination and the read and its reports are the
  same. *(changed in 006)*
- **SHL-014** A screen that asks while the read is in progress waits for that read and never starts
  another. A read once started completes, is reported and is kept even if every screen that asked
  for it goes away. *(changed in 006)*
- **SHL-015** The outcome, success or catalog-level failure, is kept for the life of the process.
  It is never re-read, retried or invalidated within the process, and no screen offers a retry. A
  configuration change keeps it. An Android process death and restore is a new process, which reads
  and reports again, once. *(changed in 006)*
- **SHL-016** The shared load reports the read's problems, never a screen: a drawings failure
  (DRW-009), then every skipped ingredient, then every skipped recipe, or the one catalog failure,
  each exactly once per process, before the outcome is handed to any screen. A drawings failure never
  makes the catalog fail. Whether and how often a problem is reported does not depend on which
  screens exist, are shown, or are shown first. *(changed in 025)*
- **SHL-017** Every screen shows the result of the same read. An entry the read skipped is absent
  from every screen. A failed read puts every screen that shows catalog content into its error
  state. A valid catalog with no entries puts each screen into its empty state and reports nothing.
  *(changed in 019)*
- **SHL-018** Before the read has finished, a screen that needs the catalog shows its own loading
  state. Once it has finished, a screen entered or re-entered presents its loaded, empty or error
  state immediately, without showing its loading state first and without a second read.
  *(changed in 006)*
- **SHL-019** The shared load is injectable (constitution V). Production holds exactly one per
  process: on iOS the live value of the `sharedCatalog` dependency; on Android the one
  `SharedCatalog` built with the first `HomeBarGraph` and handed on to any graph a debug launch
  rebuilds, so a rebuilt graph never reads or reports again. Each test builds its own, and on iOS a
  test that reaches the catalog without supplying one fails. *(changed in 006)*
- **SHL-020** A screen added later that shows catalog content takes the shared load as an injected
  dependency and derives its own state from the outcome. It adds no catalog read and no catalog
  reporting. *(changed in 006)*
- **SHL-054** Each platform's state-layer suites MUST assert, over the real shared load and the shared
  fixtures: at least three concurrent askers cause one read; the ingredient skips, the recipe skips
  and a catalog failure are each reported once, and a clean read reports nothing; a failure is kept;
  the kept outcome is absent before the read and present after it; a cancelled first asker still
  leaves one read, one report and a kept outcome; the ingredient list alone, with the recipes screen
  absent, still reports an ingredient skip once; ten destination switches cause one read and one set
  of reports; and a screen started after the read presents its final state first. *(changed in 006)*

### Layout at both postures

Written first in 002 (`layout.md`) and applied to the recipe screen by 014 (`detail-layout.md`),
both now records. The ingredient grid's column rule, fold decision and column table are
[pantry](./pantry.md#the-grid-and-its-fold-decision)'s; the recipe screen's column decision is
[recipes](./recipes.md#one-column-or-two-and-the-hinge)'.

- **SHL-021** Every layout adapts to the window it is given (for a screen, the area it is given)
  and the posture the device reports. Pane counts, column counts and splits come from that width and
  that posture, never from a device name, a model check or a hardcoded screen dimension
  (constitution III). *(changed in 002)*
- **SHL-022** A layout that avoids a fold derives the split from the fold's reported geometry, never
  from where a fold is assumed to be: on Android `FoldingFeature.bounds`; on iOS the `frame` of a
  `ReservedRegion` read from a `GeometryProxy`. A fold is never assumed to be centred.
  *(changed in 002)*
- **SHL-023** A fold is a boundary only when content cannot render across it, it lies on the axis of
  the split, and it crosses the content: on Android a `FoldingFeature` that is separating, `FULL`
  occlusion and `VERTICAL` for a column split; on iOS an active region that is taller than it is
  wide. It crosses the content when `maxX > 0` and `minX < contentWidth`. A fold the platform does
  not report as active (an iPhone Duo opened flat), a horizontal hinge (tabletop) and a fold outside
  the content split nothing; the screen's width rule decides. *(changed in 014)*
- **SHL-024** Hardware occlusions are consulted as well as hinge divisions: on iOS both
  `reservedRegions(kind: .division)` and `reservedRegions(kind: .occlusion)` go through the same
  decision; on Android every `FoldingFeature` the window reports, a hinge being the one occlusion
  Jetpack WindowManager exposes as geometry. A region that is not a vertical crease (a camera island
  or a notch) splits no columns; content is kept clear of it by laying out inside the safe area on
  iOS and inside the window insets on Android, where display cutouts are not geometry the app is
  handed. *(changed in 002)*
- **SHL-025** No screen renders text or an interactive element beneath a hinge division or a
  hardware occlusion (constitution III). *(changed in 002)*
- **SHL-026** Coordinates for a split are in content space: x = 0 is the content's leading edge,
  after the screen's padding. A split at a fold is a leading part `fold.minX` wide, a gutter exactly
  as wide as the fold (`fold.maxX − fold.minX`), and a trailing part `contentWidth − fold.maxX`
  wide. The three widths sum to `contentWidth` exactly, and no spacing is ever added beside the
  gutter. *(changed in 014)*
- **SHL-027** The minimum width is 280 on both platforms: 280 points on iOS and 280 dp on Android,
  which are the same scale, so the number is shared rather than analogous. It is the narrowest side a
  hinge may leave on the recipe screen before the hinge is ignored ([recipes](./recipes.md#rules)).
  The ingredient grid has its own widths ([pantry](./pantry.md#rules)). *(changed in 021)*
- **SHL-028** Each platform reads posture with its own native API and no shared abstraction (iOS
  `GeometryProxy.reservedRegions(kind:)`; Android `androidx.window`'s `FoldingFeature` through
  `WindowInfoTracker`). Every layout decision is a pure function of the reported geometry and the
  width, asserted on both platforms against a shared fixture. That the rendered content then clears
  the hinge, a camera or a notch is not asserted by any unit test on either platform; it is evidenced by the merge gate 6
  screenshots at both postures ([screenshots-and-ci](./screenshots-and-ci.md#rules)), which is why a
  stale screenshot is a failing gate. *(changed in 014)*

### Presentation and copy, on every screen

The per-element accessibility structure of the recipe list and recipe screen is in
[`expectations.md`](../contracts/expectations.md#presentation-expectations) and
[recipes](./recipes.md#rules); the rules below apply to every screen.

- **SHL-029** Nothing a screen reader stops on is unlabelled, including nodes a component publishes
  on its own behalf (a progress indicator that reports its own progress is a stop).
  *(changed in 001)*
- **SHL-030** Every loading state is one labelled element, so the wait is announced rather than read as an
  empty screen. Each screen's loading label is that screen's copy. *(changed in 021)*
- **SHL-031** Purely decorative imagery is hidden from assistive technology. A destination's icon is
  decorative: what is announced for a destination is its label (see Copy). *(changed in 001)*
- **SHL-032** Every full-screen state lets content taller than the viewport be reached, at the
  largest system text size and in a short landscape window. The loading state is exempt.
  *(changed in 001)*
- **SHL-033** All content and controls stay legible and operable at the largest system text size the
  platform supports, and content wraps rather than being truncated silently. *(changed in 002)*
- **SHL-034** Copy keeps one tone: an empty state is a calm statement of fact and is announced
  politely; an error is assertive, and its announcement begins `Error. ` so it is never heard as
  an empty state; neither blames the person. The empty and error states each announce one
  sentence, worded identically on both platforms. The announcement is made when the message appears
  or is replaced by a different one, and not again while the same message stays on screen, including
  through a change of width or posture. *(changed in 020)*
- **SHL-035** Every string a screen shows or speaks is written once, in the Copy section of the area
  that owns the screen, and appears verbatim on both platforms. A template's placeholders may be
  filled differently on each platform, but its literal words are copy like any other. A string on
  one platform only is a contract change. Diagnostic text is not copy (SHL-040). *(changed in 002)*
- **SHL-036** There is no app-level catalog screen. Each screen that shows catalog content has its
  own loading, empty and error presentation and copy, owned by that screen's area, and they are
  distinct from one another. *(changed in 002)*

### Color

- **SHL-055** Both apps use their own colors, in a light and a dark set that follows the system's
  appearance. The page, text, controls and the panels behind content are black, white and grey, and a
  control that is on is filled with the color of the text. One exception: a switch on iOS is the
  system's, in its own green, because its white knob can't be seen on dark's near-white text color. The
  only other color is the warning color of an error's mark. Nothing takes a color from the device: Android does not use the wallpaper's
  colors and has no setting to bring them back, and iOS has no accent color of its own.
  *(changed in 015)*
- **SHL-056** In light and in dark, text has at least 4.5 to 1 contrast with what is behind it, and a
  check, ring, outline or icon that carries meaning at least 3 to 1. Each platform's tests assert the
  pairs of [021's design contract](../021-visual-design/contracts/design.md#contrast) whose colors the
  app has, and [PAN-076](./pantry.md)'s for ingredients. Bars, controls and materials the platform draws
  are the platform's. *(changed in 026)*
- **SHL-057** No state is told by color alone. Each also has a shape, a mark or words: owned is a
  filled check and not owned an empty ring; a filter that is on is filled behind its label or icon;
  a favorite is a filled heart; the selected card is outlined; a link is underlined; an error has a
  warning mark; a chosen tile of the filter sheet has a check mark; and the Filter button shows how many
  filters are on. *(changed in 015)*

### Diagnostics

[`specs/contracts/diagnostics.md`](../contracts/diagnostics.md) defines the channels, what each
carries, their ordering and their privacy annotations. Summary:

- **SHL-037** Problems the person cannot act on are recorded through injectable diagnostic channels,
  never shown to the person: for the catalog, a skipped recipe, a skipped ingredient, a line's
  dropped alternatives and a catalog-level failure; for the drawings, a file that can't be read; for
  the stores of the person's data, an orphaned pantry record, a pantry store failure and a recipe
  preferences store failure. Each is its own channel. Each writes its log line and then, except for
  the orphaned pantry record, makes the report that
  [`diagnostics.md`](../contracts/diagnostics.md#the-reports) gives. *(changed in 029)*
- **SHL-038** Each channel fires exactly once per occurrence, and the log has every one. Each report
  name is sent at most once per launch. A catalog-level failure, and a store that could not be
  opened, is recorded before the state it causes is shown. A drawings failure is recorded before the
  catalog's result is shown. *(changed in 029)*
- **SHL-039** Channels are called by the state layer, never by the catalog decoder, which returns
  skips as data. Catalog problems are reported only by the shared load (SHL-016). What a channel
  takes comes from closed sets: the catalog's four causes, the drawings' four reasons and a store's
  four operations. A store's error is its type and, on iOS, the system's domain and code. A report
  holds nothing a person entered, owns or chose, no entry's identifier, no skip's reason, no error's
  message and not the local owner. In tests the channels and the reporter are replaced by
  implementations that record calls, so every report is asserted from a test on both platforms.
  *(changed in 029)*
- **SHL-040** A release build sends every crash, on Android every time the system says the app
  stopped responding, and each report of SHL-037 to Firebase Crashlytics
  ([`diagnostics.md`](../contracts/diagnostics.md#delivery)). The log lines, in OSLog on iOS and
  `android.util.Log` on Android, stay on the device. Each value is annotated by what it is, as
  `diagnostics.md`'s privacy table says; a `reason` is a closed vocabulary and is never localised or
  shown; a store channel carries only the operation and the error (SHL-039). *(changed in 029)*
- **SHL-062** Only release builds send. Every release build made with its Firebase config file does,
  with no switch and without asking. One made without the file, as from a clone, runs the same and
  sends nothing, and building it warns and names the file. No report is tied to a person: the app
  gives the service no user id, and it includes no Google Analytics and no advertising identifier. No
  screen, store or catalog read waits for sending, and with no connection, or with the service
  failing, the app behaves the same. *(added in 029)*
- **SHL-063** Reporting starts once at launch, before a store or the catalog is opened, and only in
  a release build. A debug build, a test, a preview and a screenshot render never start it. If it
  can't start, the app goes on, and nothing is handed to Crashlytics: a report is dropped after its
  log line. Starting Firebase is separate from crash reporting. *(added in 029)*
- **SHL-064** No type from Firebase appears outside the files that
  [`diagnostics.md`'s boundary](../contracts/diagnostics.md#the-boundary) lists, and
  `make verify-firebase-boundary` holds each platform to it. The state layers and screens see only
  the app's own reporter and crash reporting, which tests replace. *(added in 029)*
- **SHL-058** The text of any error, assertion or precondition that can end the app includes nothing a
  person entered, owns or chose, and no entry's identifier, because a crash report would carry it.
  This covers text a library makes from a value the app gives it, such as a missing key.
  *(added in 029)*

### The person's data

Each store's own expectation rows are in its area: the pantry's in [PAN-058](./pantry.md#the-pantry-store)
and the recipe preferences' in [REC-062](./recipes.md#recipe-preferences-store). The rules below are
the ones every store follows.

- **SHL-041** Data is in three tiers that are never conflated (constitution IV): the bundled
  catalog, which is read-only and never written, migrated at runtime or synced
  ([catalog-format](./catalog-format.md#rules)); the person's data, written to a store on the
  device first; and sync, a later milestone. The person's data today is the pantry and the recipe
  preferences (favorites and the chosen unit). *(changed in 008)*
- **SHL-042** A change to the person's data counts as saved when it is stored on the device. No save
  needs or waits for a network connection, and a later sync failure will not be a failed save.
  *(changed in 011)*
- **SHL-043** Every record of the person's data carries, from the first write: a stable UUID primary
  key generated when the record is created and never reused, separate from the id of what the
  record is about; a non-null owner reference equal to the local owner (SHL-049); an `updatedAt`
  timestamp in UTC, set on creation and on every change, soft deletion and revival included; and a
  soft-delete marker, `deletedAt`, null while the record is live. *(changed in 008)*
- **SHL-044** Removing something sets `deletedAt` and keeps the record; adding it again revives the
  same record (same id, `deletedAt` cleared, `updatedAt` advanced) and never inserts a second. The
  store, not the caller, keeps at most one live record per owner and subject (an ingredient, a
  recipe, or the owner's one unit). *(changed in 008)*
- **SHL-045** A write that would change nothing (setting what is already set) writes nothing and
  leaves `updatedAt` unchanged, so it can never win a later last-write-wins merge against a real
  change. *(changed in 008)*
- **SHL-046** Writes set a desired state and never toggle, and a store applies them in the order it
  receives them, so repeated calls converge. The state layer applies a change to what the person
  sees at once and keeps only the latest write per subject in flight, so the last action wins.
  *(changed in 008)*
- **SHL-047** Records whose owner is not the current local owner are invisible to every read: not
  deleted and not adopted. *(changed in 008)*
- **SHL-048** A record that names a catalog entry the catalog no longer contains is not shown and is
  not deleted. *(changed in 008)*
- **SHL-049** The local owner is one UUID per installation, generated once, the first time a store
  needs it on first launch, and kept outside every store (iOS `UserDefaults`, Android
  `SharedPreferences`). It is never null, never shared between installations, and never regenerated
  while the app stays installed. It is read through one injectable dependency, shared by every
  store, so a test can pin it. *(changed in 002)*
- **SHL-050** Each store is reached through one injectable boundary whose surface is plain values:
  no persistence type (`@Model`, `ModelContext`, entity or DAO) crosses it, and a state-layer test
  can substitute an in-memory implementation. Stores are separate, each with its own schema, and no
  store reads or writes another's records. *(changed in 008)*
- **SHL-051** Each store declares an explicit schema version from its first commit (version 1 for
  both stores today) and is tested by opening a store written at version 1 and reading it back. Every
  schema change ships with a versioned, tested migration. No migration exists yet, because no store
  has changed its schema. *(changed in 008)*
- **SHL-052** A store that cannot be opened is reported once on its channel and replaced by an
  in-memory store for the rest of the session, so the screens keep working and only durability is
  lost. What a failed read, observe or write does is each store's own rule
  ([pantry](./pantry.md#rules), [recipes](./recipes.md#rules)). *(changed in 008)*
- **SHL-053** Nothing purges a soft-deleted record. Rules for merging records and resolving conflicts
  are not specified yet, and MUST be specified before any sync code is written (constitution,
  Technology Stack). *(changed in 002)*

### Removed

None.

## Copy

The destination labels and Settings are app-level. Each catalog screen's loading, empty and error
copy (including `Couldn't load recipes` and `Couldn't load ingredients`) belongs to that screen's
area (SHL-036). The labels are what each destination shows and what is announced for it, on both
platforms. `Settings` is also that screen's title. In `Version <version>` the platform fills in the
app's version *(changed in 029)*:

| Element | String |
|---|---|
| Recipes destination | `Recipes` |
| Ingredients destination | `Ingredients` |
| Settings destination | `Settings` |
| What is sent | `When HomeBar crashes or something goes wrong, it sends a report so it can be fixed. Your ingredients and favorites are never in it.` |
| Privacy policy link | `Privacy policy` |
| Version | `Version <version>` |

## Contract versions

None. This area owns no versioned contract; `specs/contracts/diagnostics.md` is unversioned prose.

## Shared fixtures

| Fixture | Rules it asserts here |
|---|---|
| `specs/contracts/fixtures/fold-cases.json` | SHL-022, SHL-023 (a fold outside the content), SHL-026 (the sum invariant on every split), SHL-027, through the recipe list's message placement suites (`MessagePlacementTests.swift`, `MessagePlacementTest.kt`; REC-067) and the ingredient grid's suites ([pantry](./pantry.md#shared-fixtures)) |
| `specs/contracts/fixtures/detail-layout-cases.json` | SHL-022, SHL-023 (asymmetric and outside folds), SHL-026, SHL-027 (a side under 280), through the recipe screen's suites ([recipes](./recipes.md#shared-fixtures)) |
| `specs/contracts/fixtures/valid-minimal.json` | SHL-016 (nothing reported for a clean read), SHL-018 (nothing kept before the read, the outcome after it), SHL-014 (concurrent askers share one read, iOS), in each platform's shared-load suite |
| `specs/contracts/fixtures/one-malformed-entry.json` | SHL-014 (a cancelled first asker still keeps and reports the read; concurrent askers share one read, Android), SHL-016 (one recipe skip, reported once), in each platform's shared-load suite |
| `specs/contracts/fixtures/malformed-ingredient.json` | SHL-016 (one ingredient skip, then its cascaded recipe skips, each once, in the shared-load suites and with the ingredient list's state layer alone, the recipes screen absent, on both platforms); SHL-012 (one read and one set of reports across ten destination switches, iOS `RootFeatureTests`; Android asserts the same over a generated catalog in `TopLevelNavigationTest`) |
| `specs/contracts/fixtures/not-json.json` | SHL-015, SHL-017 (a failure is kept, reported once, and fails both destinations) |

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| SHL-024 | Android consults every `FoldingFeature` the window reports. | Reads every region of both kinds and uses the first that qualifies and crosses the content (`App/HingeBoundary.swift`). | `ui/FoldBounds.kt` keeps only the first `FoldingFeature` (`firstOrNull()`) and then checks it, so a qualifying fold listed after a non-qualifying one is ignored. No shipping device reports two. | 2026-12-26 |
| SHL-009 | The values are `recipes`, `ingredients` and `settings`. | Matched exactly; any other case starts at Recipes (`App/LaunchArguments.swift`). | Matched ignoring case, so `INGREDIENTS` also starts at Ingredients; the start recipe is trimmed before it is checked (`RootPresenter.kt`). Debug builds only. | 2026-12-26 |

## Not built yet

- **005 User Story 3, the scenario launch** (built spec, tasks T029 to T033 not done): one
  debug-only `-scenario <id>` argument (Android extra `scenario`) replacing the start-destination
  and start-recipe arguments, the scenario data shipped in debug builds only, and a scenario launch
  that never reads or writes the stored pantry or saved preferences. Would replace SHL-009 to
  SHL-011. The scenario contract is [screenshots-and-ci](./screenshots-and-ci.md#rules)'s.
- **016 sign-in** (PR #92): a fourth top-level destination, `Account`, present only when the build
  turns sign-in on; an active owner that is the account's id when signed in and the local owner
  otherwise; local-owner records moved to the account on sign-in; the network touched only by the
  Account screen's own actions. Would touch SHL-001, SHL-008, SHL-043, SHL-047, SHL-049, SHL-053 and
  the Copy table.
- **017 custom cocktails** (PR #93): a third store of the person's data, the person's own cocktails,
  following SHL-043 to SHL-051 and adding a `createdAt`; by its research R10 it would not fall back
  to an in-memory store when it cannot be opened (a deviation from SHL-052). Custom cocktails would
  join the recipe list beside the shared load's result. Would touch SHL-041, SHL-050, SHL-052.
- **007 pantry store failure notice** (PR #26): notices on the Ingredients destination that survive
  leaving it and returning. Would extend SHL-004; otherwise [pantry](./pantry.md#rules)'s.
- **003 UI components** (PRs #18, #27): one state-message component on each platform, with a
  decorative icon hidden from assistive technology on both. Would touch SHL-031 and SHL-032.
- **Deferred by built specs**: no schema migration on the path to first paint (002 SC-001a), owed
  when a store first reaches schema version 2 (SHL-051). If the catalog's content
  ever changes within a process (a remote catalog, or authoring read through the shared load), the
  shared load's keep-forever rule (SHL-015) must be revisited first, and a failed read would then
  need a retry control (006 O5).

## History

| Change | What it changed here | Record |
|---|---|---|
| 029 | Release builds send crashes and reports to Firebase Crashlytics, which closes `TODO(REMOTE_DIAGNOSTICS)` (SHL-040, SHL-062 to SHL-064) | [specs/029-error-reporting](../029-error-reporting/) |
| 029 | Settings, a third destination, with what is sent, the privacy policy link and the version (SHL-001, SHL-004, SHL-005, SHL-009, SHL-059 to SHL-061 and Copy) | [specs/029-error-reporting](../029-error-reporting/) |
| 029 | Each diagnostics channel but the orphaned record also makes a report, once per name per launch, from closed sets; no crash text holds anything of the person's or an entry's id (SHL-037 to SHL-040, SHL-058) | [specs/029-error-reporting](../029-error-reporting/) |
| 015 | The recipe list's search, filters and open sheet last through a switch of destination (SHL-004); a switch on iOS keeps the system's green (SHL-055); the filter sheet's states are told by more than color (SHL-057) | [specs/015-recipe-list-filters](../015-recipe-list-filters/) |
| 028 | A channel for a line's dropped alternatives (SHL-037) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 026 | The pairs for ingredient colors are PAN-076's (SHL-056) | [specs/026-ingredient-colors](../026-ingredient-colors/) |
| 025 | The shared load also reports a drawings file that can't be read, on a channel of its own (SHL-016, SHL-037, SHL-038) | [specs/025-shared-drawings](../025-shared-drawings/) |
| 021 | Loading states are placeholders, still announced by one label (SHL-030) | [specs/021-visual-design](../021-visual-design/) |
| 021 | The ingredient list's full-screen states stay on one side of a hinge, which closes the SHL-025 difference | [specs/021-visual-design](../021-visual-design/) |
| 021 | The 280 minimum width is the recipe screen's only; the ingredient grid has its own (SHL-027) | [specs/021-visual-design](../021-visual-design/) |
| 021 | The apps' own colors in light and dark, their contrast, and no state told by color alone (SHL-055 to SHL-057) | [specs/021-visual-design](../021-visual-design/) |
| #185 | Android's skip log lines no longer write an entry's id or reason, which removes the SHL-040 difference | Issue #185 |
| 020 | An empty or error message is announced once each time it appears or is replaced (SHL-034); iOS now posts these announcements, which closes its SHL-034 difference | [specs/020-screen-reader-parity](../020-screen-reader-parity/) |
| 019 | The recipe list and its full-screen states stay clear of a hinge, so the SHL-025 difference covers only the ingredient list's full-screen states; Android restores the selected recipe itself, and its recipe screen no longer reads the catalog; the start recipe opens beside the list with two panes; no screen has an unavailable state | [specs/019-two-pane-recipes](../019-two-pane-recipes/) |
| 014 | The 280 minimum reused as the narrowest side a hinge may leave on the recipe screen; which folds count restated (separating, inactive, horizontal); the split rule applied to the recipe screen | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| #109 | Android's hinge helpers moved to `ui/FoldBounds.kt`; no change in behaviour | PR #109 |
| 011 | A choice counts as saved once it is stored on the device; sync will be separate | [specs/011-keep-unsaved-choice](../011-keep-unsaved-choice/) |
| 008 | The recipe preferences store, the second store of the person's data, following the pantry's record rules; its diagnostic channel (#68) | [specs/008-recipe-options](../008-recipe-options/) |
| 006 | One shared catalog load per process, reported where it loads, kept for the process; returning to a destination shows its content at once | [specs/006-shared-catalog-load](../006-shared-catalog-load/) |
| 005 | Android's object graph rebuilt for debug launches; the scenario launch argument specified but not built | [specs/005-state-driven-screenshots](../005-state-driven-screenshots/) |
| #4 | The debug start-destination and start-recipe arguments | PR #4 |
| 002 | The Ingredients destination and top-level navigation; state kept per destination; the layout contract (hinge, occlusions, 280); the destination copy and the copy gate; the first store of the person's data and the local owner; ingredient and pantry diagnostic channels | [specs/002-ingredient-pantry](../002-ingredient-pantry/) |
| 001 | The catalog read, empty distinct from error, offline launch, the recipe skip and catalog failure channels, the app-wide presentation expectations | [specs/001-recipe-catalog-browsing](../001-recipe-catalog-browsing/) |
