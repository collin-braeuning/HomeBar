# Decisions: Pantry Store Failure Notice (007)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means an implementation-level call under the agreed split; each has
its reason, and any of them can be overturned. This was specified overnight while Collin was
away, so product questions were not brought to him: the agent picked its recommended answer and
kept going. Agent calls marked ★ change what people see or what the spec promises — they are the
**product calls** to check first. Where to find the full reasoning is in the last column.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | On PR #17, store failures are logged only for now; whether to tell the person is tracked in issue #22. (2026-12-20) | issue #22, PR #17 review follow-up |
| O2 | Spec issue #22 overnight with the full Spec Kit flow; each spec is a PR; then a Sonnet-ready implementation plan on the issue. (2026-12-20) | overnight request |
| O3 | Standing: don't tie UI and data layers together to fix data issues. (2026-12-18) | spec FR-009, research R1 |
| O4 | Standing: Partially Open fold state is low priority, "as long as it isn't completely broken". (2026-12-18) | research R5, quickstart §4 |

## Agent decisions

### What the person is told (product calls)

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | Tell the person about two failures: the store not opening, and a single write failing. A failed read or observation stays log-only. | Those two undo something the person did (all of this session's marks; the row just tapped). A failed read undoes nothing — the list keeps its last set — and a truly broken store surfaces at the next write. | spec Clarifications, FR-007 |
| A2 ★ | The store notice stays for the whole session and cannot be dismissed. | The condition stays true until the app closes and affects every mark made meanwhile; a dismissed notice lets the person forget and lose more. The failure is rare, so the screen space is almost never paid. | spec FR-002 |
| A3 ★ | The write notice lasts 10 seconds from the failure, clears at once on any mark or unmark, and a newer failure replaces it and restarts the 10 seconds. No dismiss control. | It explains one past event; the next tap makes it stale either way. 10 s matches a platform's long transient message and leaves room for slow speech rates. | spec FR-005 |
| A4 ★ | The write notice names the ingredient. | The reverted row may be off screen or filtered out (an unmark under *Owned only* removes it and the revert brings it back). For a screen reader user the name is the only pointer. | spec Clarifications, copy.md |
| A5 ★ | Notices show only on the ingredients destination, only while its catalog is loaded (including *No matches* and *Your bar is empty*). Not on recipes; not over loading, empty or unreadable catalog. | Marks are made only there; a second error over "Couldn't load ingredients" competes with the one that matters. | spec FR-001 |
| A6 ★ | Copy. Store notice: heading `Your bar can't be saved`; body `Something went wrong opening your saved ingredients. Marks you make now will be lost when the app closes. Try closing and reopening the app.`; announcement `Error. Your bar can't be saved. Marks you make now will be lost when the app closes.` Write notice: `Couldn't save your change to <name>. Try again.`; announcement `Error. Couldn't save your change to <name>. Try again.` | 002's error tone (assertive, `Error. `-prefixed, never blaming); "bar" as in `Your bar is empty`; the remedy sentence reused verbatim from the unreadable catalog; says the consequence, not the cause. "Your change" fits a failed mark and a failed unmark. | 002 `contracts/copy.md` "Pantry store notices (007)" |
| A7 ★ | Neither notice blocks: no alert, sheet or confirmation; the list stays fully usable. | 002 kept the list working on a temporary store so a broken disk doesn't stop browsing; an alert would undo that. | spec FR-010 |
| A8 ★ | 002 FR-018 and SC-003 keep the durability promise and name the unopenable store as the one exception, with the duty to tell the person attached. | Durability is the pantry's point and holds on every other path; weakening it generally for one rare case is the wrong trade. | 002 spec FR-018, SC-003, Clarifications 2026-12-20 |
| A9 ★ | The store notice makes no promise that marks saved earlier are safe. | The app can't tell a full disk from a damaged file. | spec Clarifications, copy.md |
| A10 ★ | No retry button on either notice. | Retrying a write is tapping the row; retrying the open is reopening the app, which no in-app button can do. Principle VII. | spec Out of Scope |
| A11 ★ | Out of scope: recovering mid-session (retrying the open, repairing or resetting a damaged store, exporting marks). | A separate feature with its own design problem. | spec Assumptions, Out of Scope |

### How it behaves

| # | Decision | Why | Where |
|---|---|---|---|
| A12 | Both notices can show at once. | They say different things; a write can fail on the temporary store. | contract N12 |
| A13 | The write notice's 10 seconds count from the failure wherever the person is; returning sooner shows the rest, later shows nothing. Width/posture changes don't reset it. | A lifetime that restarts on return could last forever; one cleared by leaving would differ between TCA (state outlives the view) and Circuit (retained presenter state) unless built to match. | spec FR-005, contract N13 |
| A14 | A notice is announced when it begins to show; a repeat on returning to the destination is neither required nor a defect. | The notice is in the reading order; forcing or suppressing a repeat would add a mechanism for a non-problem. Recorded so it isn't filed as a parity defect. | spec FR-008 |
| A15 | Store notice above the list content, write notice below it; both confined to the leading side of a fully occluding vertical fold. | Principle III: never beneath a hinge. Reuses each platform's existing fold reading (`IngredientGridPlan.make`, `rememberFoldBounds`). | contract "Placement rules", research R5 |
| A16 | On Android the store notice goes inside 002's header (capped at 40% of the height). | Keeps 002 FR-026's fix for large text: the notice can't push the list out of reach. | research R5 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A17 | The pantry boundary gains *Report durability* (`persistent` / `sessionOnly`), a query, not a stream. | Puts the fact in state-layer state without the view reading the store (O3, Principle II); a value is substitutable in tests (Principle V). It is settled once per process, so a stream would carry one value forever. | research R1, contract D1–D3 |
| A18 | iOS: `PantryClient.durability` has a default `{ .persistent }`; Android: `PantryRepository.durability()` is an interface default. | Existing memberwise clients, Room store and fakes keep compiling; only the fallback paths answer `sessionOnly`. | research R1 |
| A19 | iOS sends `.storeIsSessionOnly` only when the answer is `sessionOnly`. | The initial state already means `persistent`, so existing exhaustive `TestStore` tests need no new `receive`. | research R2 |
| A20 | iOS times the write notice with `\.continuousClock` in a cancellable store effect; Android stamps the failure time with an injected `now` and clears it from a `LaunchedEffect`, held in `rememberRetained`. | Testable without waiting 10 real seconds on both; the asymmetry is the documented TCA/Circuit one, stated so it isn't mistaken for drift. | research R3 |
| A21 | Announcements: iOS `onChange` on the `NavigationStack` (as the narrowing announcement); Android an assertive live region with the announcement as content description (as the unreadable catalog). | Each platform's existing pattern in this slice. `announceForAccessibility` is deprecated on Android. | research R4 |
| A22 | The strings live in 002's `copy.md`, not a 007 file. | `verify-copy` reads that one file, "every string on the ingredient screens"; the notices are on that screen. | research R6 |
| A23 | The strings sit under `<!-- verify-copy: not-yet-met -->` until code exists; the implementation's first commit removes the marker as a spec-only commit before any platform code. | Keeps `verify-copy` green on this spec-only PR and the strings visible on every run; keeps gate 7's order. Only the branch head must pass. | research R6, tasks T001 |
| A24 | New expectation rows use the ids D1–D3 and N1–N13 in 007's own contract, not new P-rows in 002's `pantry.md`. | `verify-expectations` would fail tonight on P-rows with no tests. The implementation extends the script to the D/N rows with the tests (T006). | research R8 |
| A25 | One debug-only switch per platform (`-simulatePantryFailure open|write`; Android extra `simulatePantryFailure`) to reach both failures for walks and screenshots. | A real failure needs a full or damaged disk. Follows the existing debug launch-option pattern; release builds ignore it. If 005 merges first, screenshots come from a scenario instead. | research R7, tasks T028–T029 |
| A26 | Gate 6: add four store-notice screenshots; keep the existing ingredient-list shots. | Nothing changes on that screen with a healthy store. The write notice is transient and needs no screenshot. | plan Constitution Check, quickstart §5 |
| A27 | Feature numbered 007; branch stacked on `002-us2-us3-pantry-filtering` (PR #17). | The pantry store and its fallback exist only on that branch. The number came with the overnight brief; 003–005 are taken by open branches. | spec Status |
| A28 | Amending 002's spec (FR-018, SC-003, `pantry.md`, `copy.md`) is done here, as separate spec commits, under the overnight instruction. | Principle I: code and spec must not disagree silently, and an agent may amend a spec only on explicit instruction; this is that instruction, recorded in 002's Clarifications. | 002 spec Clarifications 2026-12-20 |

## Proposed constitution changes

None.

## Noticed, not fixed (outside this feature)

- **iOS does not report read or observe failures.** `PantryClient.backed`'s `observe` swallows the
  initial read with `try?`, and nothing reports `read` or `observe`; `DiagnosticsClient`'s comment
  lists only `open` and `write`. 002's `pantry.md` lists `open`, `read`, `observe` and `write`, and
  Android reports `observe`. A 002 parity gap on PR #17's branch; 007 does not depend on it because
  read/observe failures get no notice.
- **The existing narrowing banner and search field are not fold-confined.** They span the full
  width on both platforms. 002's, not 007's.

## Analyze (2026-12-20)

Coverage: 14 of 14 functional requirements and 5 of 5 success criteria map to at least one task;
36 tasks; no constitution conflicts; no unresolved placeholders.

| ID | Severity | Finding | Outcome |
|---|---|---|---|
| F1 | MEDIUM | FR-002 says the store notice survives leaving and returning to the destination; contract N4 and its tasks did not assert it. | Fixed: N4 now includes the destination round trip; T008 (via `RootFeature`) and T009 (retained state holder) assert it |
| F2 | MEDIUM | T014's fold cap suggested a bare `GeometryReader` inside the safe-area inset, which would expand to fill the proposed height. | Fixed: measure in the notice's background or with `onGeometryChange`, and reuse `IngredientGridPlan.make` |
| F3 | LOW | Two tasks cited the wrong task ids for "copy lands" and "last row test". | Fixed |
| F4 | LOW | Clarify inserted requirements out of order. | Fixed at specify validation: renumbered FR-001–FR-014 |
| F5 | LOW | FR-010 (notices never block the list) has no automated assertion. | Not fixed: it is a property of the chosen chrome (no dialog, no focus), walked in T030/T031. An automated check would assert the absence of a dialog, which proves little |
| F6 | MEDIUM | T036 updates `decisions.md`, which `verify-commit-order` classes as specification content; doing it after platform code would break gate 7. | Mitigated in T036: record the outcome in the PR description instead, or ask |

## Not verified yet

- Nothing was built or run: no Xcode, Swift or Android SDK in the cloud session. Every task tagged
  [Mac] or [PC] is unrun.
- That Circuit's `test {}` runs the presenter's `LaunchedEffect` delays on the test scheduler's
  virtual time, so N6/N13 can use `advanceTimeBy` (expected from how `presenterTestOf` collects
  under `runTest`; check on the PC, T019).
- That a live region appearing on Android is announced by TalkBack on first appearance, and
  whether it repeats on returning to the destination (A14 allows either; T031).
- That a `GeometryReader` in the notice's background reports the reserved regions in a usable
  coordinate space inside a safe-area inset on iPhone Duo (T014, T030).
- That the iOS `-simulatePantryFailure open` path, set before `PantryClient.liveValue` is first
  read, exercises the real fallback (T028, T030).
- Merge order with PR #17: any further commit on #17 that edits 002's `spec.md`, `pantry.md` or
  `copy.md` will conflict with this branch's 002 amendments and need resolving when this branch is
  updated.
