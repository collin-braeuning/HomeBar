# Decisions: Load the Catalog Once, Report Problems Where It Loads (006)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means an implementation-level call under the agreed split; each has its reason, and any
of them can be overturned. Agent calls marked ★ change what the person sees or what the spec
promises, so they are the ones worth checking first. This spec was written overnight while the
owner was away, so the ★ calls began as recommendations; the owner confirmed them on 2026-12-23 (O4).
Where to find the full reasoning is in the last column.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Scope as written in issue #6 (2026-12-17): one shared catalog load per platform — a cached value in `HomeBarGraph` on Android, a shared dependency rather than two independent effects on iOS; skip reporting at the load site; a test that ingredient skips are reported exactly once with the recipes screen absent; the rule recorded in `specs/002-ingredient-pantry/contracts/`. Not in scope: caching beyond "load once per process". | spec Input, FR-001–FR-010 |
| O2 | Don't tie UI and data layers together to fix data issues; duplicate catalog loading is issue #6's job (2026-12-18). | spec Assumptions, research R2, R5 |
| O3 | Scroll position is left to each platform's navigation (2026-12-18); unchanged by this feature. | spec FR-011 |
| O4 | A1 and A2 confirmed as built (2026-12-23). The app must be able to open on any screen, however many there are: whichever screen asks first starts the read, and the others reuse it. | spec FR-003, FR-007, `catalog-loading.md` rule 5 |
| O5 | If the catalog ever comes from a remote file, a failed read will need a refresh control, and A2 is revisited then (2026-12-23). Out of scope here. | spec Assumptions |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Once the catalog has been read, a screen entered or re-entered shows its loaded, empty or error state at once, never its loading state. Removes Android's loading flash on every return to a destination, and the first-entry flash on iOS's Ingredients tab. | Loading means "still reading", which stops being true after the first read; the flash is the visible symptom of the duplicate read. 002 R10 accepted it only "until both destinations share one catalog load". | spec Clarifications run 1, FR-006, US2 |
| A2 ★ | A failed read is kept for the process: no retry when moving between screens; every screen shows its error state; one failure report. | The catalog is bundled, so a second read of the same bytes fails the same way; neither platform's error state has a retry control, so nothing the person sees changes. | spec Clarifications run 1, FR-005, FR-008 |
| A3 | "Once" means once per app process. Android process death and restore is a new process and reads and reports again. | The issue says "per process"; a bundled asset cannot change within a process; a log session belongs to a process. | spec Clarifications runs 1–2, FR-001, Edge Cases |
| A4 | The read starts when the first screen needs it, not at app launch. | Keeps first-launch timing exactly as today and needs no launch hook; what changes is who owns the read, not when. | spec Clarifications run 1, FR-007 |
| A5 | A read once started completes, is reported and is kept even if the screen that started it goes away; concurrent askers share it. | Otherwise a fast tap away on first launch could cause a second read and a second report. | spec Clarifications run 2, FR-007, contracts S3–S4 |
| A6 | Every screen that shows catalog content is a reader and moves to the shared load: recipe list and ingredient list on both platforms, and Android's recipe detail (which reads on its own today). | A screen left reading on its own keeps the duplicate read and the reporting question alive. iOS detail reads the list's state and is not a separate reader. | spec Clarifications run 2, FR-001, data-model Readers |
| A7 | The rule lives in a new file, `specs/002-ingredient-pantry/contracts/catalog-loading.md`, as the issue asks; this feature's `contracts/shared-catalog.md` holds the per-platform interface and points to it. | The issue names that folder; a new file avoids conflicting with PR #17's edits to `copy.md` and `pantry.md`. | spec Clarifications run 1, FR-009, research R9 |
| A8 | Two sentences of `specs/contracts/diagnostics.md` amended ("reported by the state layer" now says: by the one shared load, never by a screen; and leaving a screen out must not stop a report). No `schemaVersion` bump. | Leaving the shared contract saying nothing about screens would let the old shape be re-derived. It is unversioned prose, and no channel's records, privacy or ordering change. | research R4, R9 |
| A9 | 002 research R10's accepted-cost paragraph amended to say feature 006 removes the re-read, the loading flash and the duplicate reports. | R10 recorded the cost as lasting "until both destinations share one catalog load"; leaving it would describe behaviour that no longer exists. | research R9 |
| A10 | The existing per-fixture state-layer expectations stay asserted in the same suites with unchanged values, now driven through the real shared load. | `verify-expectations` reads those suites by name; the expectations are about what each screen shows, which must not change. | spec Clarifications run 2, FR-010e, research R6 |
| A11 | No merge gate 6 screenshots retaken. | No screen's rendering, copy or layout changes; the removed loading frame appears in no committed screenshot. | research R10 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A12 | iOS: a `SharedCatalog` dependency (`\.sharedCatalog`) with `outcome()` and `current()`; each feature keeps its own `.onAppear` and state. Not `RootFeature` fanning one effect out to its children; not a `@Shared` key. | The issue asks for a shared dependency; it is the only shape independent of composition, so either feature works and reports correctly alone; symmetric with Android. Fan-out would move the composition dependence up one level. | research R1 |
| A13 | iOS: a kept outcome is applied synchronously in the reducer on `.onAppear` (via `current()`); otherwise an effect awaits `outcome()`. | Gives A1 on iOS's first entry to a tab. Reading an in-memory value is not a Principle II side effect (no persistence, network or timer), like reading `\.uuid`; the read itself stays in an effect. | research R1, R5 |
| A14 | iOS: `SharedCatalog` appended to `CatalogClient.swift`, its tests to `CatalogClientTests.swift`; no new Swift file. | The committed `project.pbxproj` lists files explicitly; a new file needs XcodeGen on the Mac or a hand edit, and PRs #15 and #17 both add `project.pbxproj` entries. Keeps the work cloud-implementable. Recorded as a Principle VI deviation in the plan. | research R7, plan Constitution Check |
| A15 | iOS mechanism: a private actor holding one `Task.detached` plus a `LockIsolated` kept cell. | Shares one in-flight read, is not cancelled with the calling effect, and gives a synchronous view; standard library only. | research R3 |
| A16 | Android: a `SharedCatalog` class built once in `HomeBarGraph` and passed to every reader; presenters stop taking `CatalogRepository`; `CatalogPresenter` stops taking `Diagnostics`. | The issue names `HomeBarGraph`; it lives once per process; it is the existing manual-DI seam, and none of research R5's reopen triggers fire. | research R2 |
| A17 | Android mechanism: `Mutex` plus `withContext(ioDispatcher + NonCancellable)`, with caching and reporting inside the non-cancellable block; a synchronous `current` property. | A naive memo either races or lets a cancelled first caller discard a finished read and repeat it. | research R3 |
| A18 | Android readers use `produceState(initialValue = catalog.current)` instead of retained state with a re-entry guard. | A presenter that restarts after the read starts in its final state; the cache moves to the data boundary, out of UI retention (O2). PR #17's retained filter criteria stay as they are. | research R5 |
| A19 | The decoders (`CatalogClient`, `CatalogRepository`) and their suites are unchanged; reporting moves from the screens to the shared load, in today's order (ingredient skips, recipe skips, or the failure), before the outcome is returned. | Keeps 002 research R2 (pure decoder, skips as data) and the diagnostics ordering rule. | research R4 |
| A20 | New tests: a shared-load suite per platform; recipes-absent tests at the ingredient state layer (plus Android's real root started at Ingredients); Android's deleted "no re-read, no re-report" test restored with a read counter; entry-after-read tests; cross-reader failure tests. | FR-010's five obligations, each on both platforms (Principle V). | tasks Phases 2–5, research R6 |
| A21 | *(Superseded by A26; #17 has merged.)* Recommended merge order: PR #17 first, then 006 (merge `main` into this branch, no rebase). Planned to work in either order, with the expected conflicts named. | #17 is larger and further along; 006's edits to the shared files are small and mechanical to re-apply. | research R8, plan Merge order |
| A22 | Feature numbered **006**. | 003, 004 and 005 are taken by open PRs #18, #15 and #21. | — |
| A23 | Android: `SharedCatalog` is a defaulted `HomeBarGraph` parameter, and the debug-only `rebuildGraph` reuses the current graph's instance. Refines A16. | Feature 005 made the graph rebuildable, which would have read and reported twice in one process. | research R2, T009 |
| A24 | Feature 005's scenario loaders move to the shared load; iOS `apply` takes the diagnostics as an argument. | Overriding `\.catalog` would do nothing after 006, and the shared load captures its diagnostics when built. | research R8, T037, T038 |
| A25 | SC-003 on iOS is checked from a required screen recording; both platforms' scenario screenshots are re-rendered and compared. | Reducer tests cannot see a rendered frame, and the screenshot scheme is outside `make ios-test`. | T035, T039 |
| A26 | Recommended merge order: 006, then PR #31. Replaces A21. Confirmed by the owner, 2026-12-23. | #31 builds more on the per-screen loads that 006 removes. Either order works. | research R8 |

## Proposed constitution changes

None. The plan's Constitution Check passes on every principle; the one deviation (A14, a type
appended to an existing file in the reference slice) is recorded in the plan as Principle VI
allows.

## Not verified yet

- Nothing has been built or run: no Xcode, Swift toolchain or Android SDK in the cloud session that
  wrote this. Every claim about current behaviour comes from reading the code at `d5ad82c`.
- That Android today re-reads and re-reports on each return to Recipes (research, "What the code
  does today") is inferred from commit `3279343` and `CatalogPresenter.kt`; not observed in a
  run or a log.
- That `withContext(… + NonCancellable)` keeps the read when the first caller is cancelled, as
  research R3 describes, is from the kotlinx.coroutines documentation; T008 tests it.
- That applying `current()` synchronously in `.onAppear` leaves no visible loading frame on iOS's
  first Ingredients entry is reasoned, not observed (T035 device walk).
- That no gate 6 screenshot needs retaking (A11) needs a reviewer's agreement.
- How PR #17's `RetainedStateHolder` interacts with the removed retained state is reasoned from its
  diff only; T027 runs the suites after merging.
