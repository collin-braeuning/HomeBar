<!--
SYNC IMPACT REPORT
==================
Version change: 5.0.0 → 6.0.0
Bump rationale: MAJOR. A promise to the person is removed: that they can turn crash and error reports
off. v2.0.0, v3.0.0 and v5.0.0 set the precedent that recording a loosening as MINOR understates it for
anyone auditing compliance history.

v6.0.0 amendment (2027-01-01) — no switch for crash and error reports (issue #316, part of #314):
  - Technology Stack: "a person can turn it off" is removed from "Crash and error reports". Only
    release builds send, and a report never holds the person's data: both are unchanged.
  - Why: most apps send crash reports without a switch, and it is less to build and test before the
    first release. It may still be added later; nothing here forbids one.
  - Migration: none. Nothing is built. Feature 029's spec (draft PR #320) no longer has the switch.
  - Amended under the Agent conduct rule by explicit instruction (owner, 2027-01-01: "Yes, drop the
    switch", answering a question that named this sentence), as its own pull request.

v5.0.0 amendment details follow.

Version change: 4.2.0 → 5.0.0
Bump rationale: MAJOR. A prohibition is loosened (network code before v3) and a pinned technology is
replaced (Supabase by Firebase). v2.0.0 and v3.0.0 set the precedent that recording a loosening as
MINOR understates it for anyone auditing compliance history.

v5.0.0 amendment (2027-01-01) — crash and error reports in any milestone, and Firebase (issue #316,
part of #314):
  - Principle VII: crash and error reporting belongs to no milestone and may ship in any of them.
  - Technology Stack: Firebase Crashlytics, without Google Analytics, for crash and error reports.
    Only release builds send, a person can turn it off, and a report never holds the person's data.
  - Technology Stack: the v3 backend is Firebase instead of Supabase. Authentication is named; the
    database is left for the sync spec to name. Row-level security becomes the database's security
    rules, which must still be specified and tested. CloudKit stays prohibited.
  - Technology Stack: no Firebase type may reach a reducer, a presenter or a view.
  - Prohibited list: sending crash and error reports is the one exception to "no network dependencies
    in v1 or v2 code paths", and nothing may wait for it. Principle IV does not change.
  - Why: the app is close to its first release, and a crash on someone's phone leaves no trace its
    owner can read. Holding reports until v3 would leave the first release's crashes unknown. Firebase
    was chosen over Supabase because it covers reports, sign-in, data and sync in one service.
  - Migration: none. No code uses Supabase or sends anything today. Feature 016 (sign-in, #63, draft
    PR #92) is specified for Supabase and must be revised before it is built; what changes is in 029's
    research (R11). `specs/contracts/diagnostics.md` and the app shell area still describe delivery on
    the device only, which stays true until feature 029 is built and changes them.
  - Amended under the Agent conduct rule by explicit instruction (owner, 2027-01-01: "Open the PR",
    answering whether to allow crash reports now and Firebase instead of Supabase later), as its own
    pull request.

v4.2.0 amendment details follow.

Version change: 4.1.0 → 4.2.0
Bump rationale: MINOR. Materially expanded guidance: Principle III and the iOS stack name the
container for a list with a selection. No principle is removed or loosened, and no existing code or
layout stops complying.

v4.2.0 amendment (2026-12-26) — the iOS container for list and detail (issue #174, part of #7):
  - Principle III and the iOS stack: `NavigationSplitView` is the container for a list whose
    selection drives a detail. `ArrangementView` stays, for two related views with no navigation
    between them.
  - Principle III and the iOS stack: a layout reads the hinge from `ReservedRegion`, never from
    `onHingeChange` / `DeviceHingeContext`, which are for input that follows the hinge's movement.
  - Why: `ArrangementView` was named before anything used it. It has no selection, no collapse to
    one pane and no navigation, and held to a side-by-side split it shows only its first view when
    the area is taller than wide, so an iPad in portrait would lose the recipe. Apple's guidance is
    to keep navigation outside arrangement views, says split views adapt to the fold by themselves,
    and says not to use hinge updates for layout.
  - Evidence: a throwaway build on the iOS 27.3 simulators (2026-12-26), with the split view inside a
    tab bar. On a partly open iPhone Duo both columns met the reported hinge to within a pixel;
    closed, it collapsed to the selected item; an iPad mini in portrait showed both columns.
  - Migration: none. No code uses `ArrangementView` or `onHingeChange` today; the ingredient grid and
    the recipe screen already read `ReservedRegion`. Templates need no change.
  - Amended under the Agent conduct rule by explicit instruction (owner, 2026-12-26: "yes, open the
    amendment PR"), as its own pull request.

v4.1.0 amendment details follow.

Version change: 4.0.1 → 4.1.0
Bump rationale: MINOR. Materially expanded guidance: area specs become where the app's current
rules are written, and merge gate 4 now covers them. No principle is removed or loosened; feature
specs must still describe the behaviour as built when they merge.

v4.1.0 amendment (2026-12-26) — living area specs (issue #114, part 1, #115):
  - Principle I: area specs under `specs/areas/` describe how the app behaves now and are the
    source of truth for current behaviour. A feature folder is the record of one change and is not
    kept up to date after its feature merges; it may be corrected or annotated, never rewritten to
    match later behaviour. Each area rule names the change that last altered it. Until an area's
    spec exists, the feature folders remain authoritative for that area.
  - Principle I: recording in an area spec what a feature's own spec decided is part of
    implementing that feature, not a side effect; deciding an area rule the feature's spec did not
    decide still needs an explicit instruction. Without this sentence, "an AI agent MUST NOT edit a
    spec as a side effect of implementing it" would forbid what the new gate 4 requires.
  - Principle III and the Technology section: shared meaning is carried by the contract area
    specs and the shared fixtures, replacing "the domain schema" (013 decisions A3's proposal,
    adapted). The matching semantics paragraph points to the matching area spec.
  - Contract changes: each versioned contract says in its area spec what bumps its version; a
    changed result or a changed decoded shape always does; moving or rewording text that changes no
    meaning, and deleting a file no platform reads, never do. This settles 005's open F1 and 013's
    E2, and lets the contracts move into area specs without version bumps.
  - Flow: a feature's pull request updates the area specs it changes.
  - Merge gate 4 is extended to area specs. Agent conduct points to the reconciliation above.
  - Why (owner, issue #114): the rules for one screen were spread over up to five feature
    folders, and later features silently superseded earlier text (008 still says amounts are whole
    numbers; 010 changed that).
  - Migration for existing documents: issue #116 writes the seven area specs from the feature
    folders and checks them against the code; issue #117 points the verify scripts and code
    comments at them, replaces each feature-folder contract with a pointer, and adds a one-line
    pointer to each merged feature's spec. Those pointers are annotations, which
    Principle I allows. Existing code needs no migration.
  - Specified in `specs/018-living-specs/` (decisions A6, A7, A8, A12, A16, A30).
  - Amended under the Agent conduct rule by explicit instruction (owner, 2026-12-26: run the
    Spec Kit flow on #114 and build it), as its own pull request.

v4.0.1 amendment details follow.

Version change: 4.0.0 → 4.0.1
Bump rationale: PATCH. A wording clarification: the matching semantics now say what feature 004
already reads them to mean, and what the shipped match engine already does.

v4.0.1 amendment (2026-12-23) — tiers count required ingredients:
  - "Ready (every ingredient present)" becomes "every required ingredient present", and
    missing-one and unavailable count required ingredients too. The match engine contract
    defines which recipe lines are required.
  - Why: 004 made garnishes optional, so a drink missing only its garnish is ready. Feature 008
    (issue #48) marks optional lines in the catalog itself, so the text should say so.
  - Existing code needs no migration: tier boundaries and engine results do not change.
  - Amended under the Agent conduct rule by explicit instruction (owner, 2026-12-23), as its own
    pull request.

v4.0.0 amendment details follow.

Version change: 3.0.0 → 4.0.0
Bump rationale: MAJOR. Principle I is redefined again and merge gate 7 is removed: a spec no
longer has to be committed before the code it governs. This loosens a NON-NEGOTIABLE principle
and removes a gate, which the versioning policy below assigns to MAJOR.

v4.0.0 amendment (2026-12-22) — spec and code may be written in tandem:
  - Principle I drops "committed in commits of its own before the first line of the
    implementation it governs" and "MUST NOT be written, completed, or revised to describe code
    already built". A spec MAY be written, refined and corrected alongside its code, in any
    commit order. What stays: specs are the source of truth, every behavioural claim is
    falsifiable, a spec change is a deliberate act and never a side effect, and at merge the spec
    describes the behaviour as built (merge gate 4).
  - Merge gate 7 (commit order, with declared `Gate-7: spec-correction` and `Gate-7: relocation`
    trailers) is removed, with `scripts/verify-commit-order.py`, the `verify-commit-order` Make
    target and its CI step. Merge commits are no longer required for evidence; squash merges are
    allowed.
  - The Flow paragraph keeps the Spec Kit order as the way a feature is normally specified, and
    says that spec and implementation may then evolve together in one pull request.
  - Why (owner, 2026-12-22): building spec and code in tandem and revising the spec as the work
    teaches something is standard practice. Gate 7 made that expensive: feature 005's
    filters-after-load requirement (005 FR-018) was added to PR #23 after that pull request
    already carried code, so its plan and contract change could only land there as a string of
    declared corrections, each claiming it "could not have been known earlier", which was not
    true. A rule that is routinely satisfied by declarations that are not quite honest is worse
    than no rule.
  - What is given up, stated plainly: nothing in the history shows any more that a spec came
    before its code, and a spec written to match code already built is no longer distinguishable
    from one written first. Gate 4 still requires that spec and code agree when they merge, and
    the Agent conduct rule still requires an explicit instruction for an agent to change a spec.
  - Existing code and history need no migration. Older feature documents that mention gate 7
    (002 and 005 plans, tasks and research; `docs/audits/`) are records of the rule at the time
    and are left as written.
  - Reinstating ordering evidence is one MINOR amendment away.
  - Amended under the Agent conduct rule by explicit instruction ("Open the amendment", owner,
    2026-12-22), as its own pull request.

v3.0.0 amendment details follow.

Version change: 2.0.0 → 3.0.0
Bump rationale: MAJOR. Principle I is redefined: the precondition for implementation changes
from a *merged* spec to a *committed* spec. This is a loosening of a NON-NEGOTIABLE principle,
and the versioning policy below assigns MAJOR to redefinitions; v2.0.0 set the precedent that
recording a loosening as MINOR understates it for anyone auditing compliance history.

v3.0.0 amendment (2026-12-17) — spec and implementation may share a pull request:
  - Principle I no longer requires a merged spec before implementation begins. It requires a
    complete spec, committed in its own commits, before the first line of the code it governs.
    The spec may merge together with that code.
  - Merge gates add gate 7: in such a pull request, every commit writing specification
    content precedes every commit writing platform code, and no commit does both, unless the
    commit declares itself a correction with a `Gate-7: spec-correction` trailer and a stated
    reason. Declared corrections are printed on every passing run; a missing or empty reason
    fails. Gate 7 defines specification content explicitly and exempts work-tracking files
    (`tasks.md`, `checklists/`) and pure relocations.
  - Gate 7 was drafted as strict ordering and rewritten before this amendment merged, because
    feature 002 broke it four times while it was still open. Twice it was satisfied by
    rebasing, which proves history can be rewritten rather than that a spec came first. Once
    it blocked a correction nobody could have made earlier: a contract ambiguity invisible
    until two implementations read it differently. The exemptions were likewise found by
    applying the gate rather than by reading it — a relocation cannot be split from the
    references it updates without breaking the tree, and a task list that may not be ticked
    during implementation is either unticked or dishonest. The rule shipped is the one that
    survived use, not the one that was drafted.
  - The Flow paragraph records that sharing a pull request does not relax the flow's order.
  - Why: a spec-only merge leaves the default branch describing behaviour that does not exist,
    which reads to a reviewer exactly like the half-finished state Principle VII names as this
    project's characteristic failure. One pull request per feature also lets a reviewer read
    intent and realisation together, which is most of what the specs are for.
  - What is given up, stated plainly: the spec no longer gets an independent review pass
    before any code is written against it. A spec defect and its faithful implementation now
    arrive for review at the same moment, and the cost of discovering the defect there is the
    code as well as the spec. Gate 7 preserves the ordering but not the second opinion.
  - Gate 7 does not prove a spec preceded its code; nothing mechanical can. It proves every
    departure was declared and reasoned where a reviewer reads it. Principle I carries the
    actual prohibition, and it is a rule about intent.
  - Commit order is now load-bearing evidence rather than a convention. Squash-merging a
    feature pull request destroys it; gate 7 is unverifiable afterwards.
  - Reverting is one MINOR amendment away and should be reconsidered if a spec defect ever
    reaches review already implemented on both platforms.
  - Amended under the Agent conduct rule by explicit instruction, as its own pull request.
    Governance below forbids bundling an amendment into feature work; amending Governance to
    permit it was considered and rejected, because the protection being removed is the one
    that makes constitutional change visible.

v2.0.0 amendment details follow.

Version change: 1.1.0 → 2.0.0
Bump rationale: MAJOR. Merge gate 6 (automated snapshot coverage) is removed and replaced
with a weaker evidence requirement. The versioning policy below assigns MAJOR to governance
removals and redefinitions; recording a loosening as MINOR would understate the change for
anyone auditing compliance history.

v2.0.0 amendment (2026-12-16) — snapshot gate removed:
  - Merge gate 6 no longer requires automated snapshot coverage, nor a simulator or
    emulator run. It now requires current screenshots committed at both window sizes on
    both platforms.
  - Principle V drops its snapshot-test SHOULD.
  - Principle VII's definition of done now says adaptive layout is evidenced by committed
    screenshots rather than "verified".
  - Why: v1.1.0's gate 6 was written before the Android snapshot tooling was researched.
    Both mainstream options (Roborazzi, Compose Preview Screenshot Testing) render on the
    JVM; nothing in the ecosystem snapshots on an emulator. The gate mandated a practice
    its own ecosystem does not support. Rather than fix only the mechanism, the obligation
    itself was judged not worth its cost at this stage: recorded reference images churn on
    every spacing change, while the portfolio value of adaptive layout is carried by
    screenshots a reviewer will actually open.
  - Reinstating automated visual regression testing is one MINOR amendment away, and should
    be reconsidered once the catalog UI stabilises or if layout regressions begin slipping
    through unnoticed.
  - Amended by explicit instruction under the Agent conduct rule below, not as a side
    effect of the planning task that surfaced the conflict.

v1.1.0 amendment (2026-12-16) — foldable support:
  - Principle III gains adaptive-layout and reserved-region clauses
  - Principle VII's definition of done now includes adaptive layout at both postures
  - Technology Stack pins iOS 27.1 minimum and names the posture APIs on both platforms
  - Merge gates add a folded/unfolded snapshot requirement
  - Rationale for placement: layout adaptation is presentation parity, which Principle III
    already owns. An eighth principle was considered and rejected to avoid dilution.

v1.0.0 (2026-12-16) — initial ratification. All placeholder tokens replaced with
concrete governance for the HomeBar project.

Principles added (7, template provided 5 slots):
  - I.   Spec-Governed Development (NON-NEGOTIABLE)
  - II.  Unidirectional State Flow
  - III. Platform-Native With Contract Parity
  - IV.  Offline-First, Sync-Ready Data
  - V.   Behavior Tested At The State Layer (NON-NEGOTIABLE)
  - VI.  Reference Slice Convention
  - VII. Ship Narrow And Finished

Sections filled:
  - [SECTION_2_NAME]  → Technology Stack & Constraints
  - [SECTION_3_NAME]  → Development Workflow & Quality Gates
  - [GOVERNANCE_RULES] → Governance

Correction recorded in this amendment: an earlier draft asserted that iOS had no
foldable hardware and therefore no posture API. That was out of date. Apple announced
iPhone Duo on 2026-09-09, shipped it on 2026-10-23, and shipped foldable APIs in the
iOS 27.1 SDK. Fold posture is symmetric across both platforms.

Explicitly out of scope (recorded so it is not re-litigated):
  - Server Driven UI — dropped from the project entirely by owner decision
  - Kotlin Multiplatform / any shared binary — rejected in favor of contract parity

Deferred items:
  - TODO(ANDROID_DI_MECHANISM): Android dependency-injection library (Koin vs Hilt vs
    manual constructor injection) is deferred to /speckit-plan. The constitutional
    constraint is stated in Principle V and Technology Stack; the library is not pinned.

Follow-up: none blocking. Templates under .specify/templates/ read this file at runtime
and were intentionally not modified.
-->

# HomeBar Constitution

HomeBar is a home-bar companion: the user records the liquors, mixers, and ingredients
they actually own, and the app tells them which cocktails they can make right now and
which they are one ingredient away from.

This repository has a second purpose that governs many decisions below. It is a
portfolio artifact demonstrating the ability to ship a coherent architecture across two
native platforms using an AI-first development cycle. Where product convenience and
demonstrable engineering rigor conflict, rigor wins — the code is the evidence.

## Core Principles

### I. Spec-Governed Development (NON-NEGOTIABLE)

Specifications are the source of truth; code is a derived artifact.

- Every feature MUST have a spec under `specs/`. The spec and its implementation MAY be
  written in tandem, in one pull request and in any commit order, and the spec MAY be refined
  as the work teaches something. When the feature merges, its spec MUST describe the behaviour
  as built (merge gate 4).
- The app's current behaviour is written in area specs under `specs/areas/`, one per area of
  the app, listed in `specs/areas/README.md`. Area specs are the source of truth for how the app
  behaves now. Each rule in an area spec names the change that last altered it.
- A feature's folder under `specs/` is the record of one change: why it was made, its plan,
  tasks and decisions. After the feature merges it is not kept up to date: current rules are
  changed in the area specs, never there. It MAY be corrected where the record itself is wrong, or
  annotated to point to what replaced it, but its original decisions MUST NOT be rewritten to
  match later behaviour. Until an area's spec exists, the feature folders remain authoritative
  for that area.
- When implementation reveals that a spec is wrong, the spec MUST be amended in the same
  pull request and the code brought to match it. Code and spec MUST NOT be allowed to
  disagree silently.
- An AI agent MUST NOT edit a spec as a side effect of implementing it. Spec changes are
  a separate, deliberate act. Recording in an area spec what the feature's own spec decided is
  part of implementing that feature, not a side effect; changing an area rule that the feature's
  spec did not decide still requires an explicit, separate instruction.
- Every behavioral claim in a spec MUST be expressed so that a test can falsify it.

**Rationale:** The project is an AI-first development cycle, which only works if the
agent has an executable definition of correct behavior to check itself against. It is
also the mechanism that keeps two independent codebases from drifting, since there is
no shared binary to enforce agreement. The judgment recorded in the specs is the owner's
contribution; the typing is delegated.

### II. Unidirectional State Flow

State flows one direction on both platforms, with no exceptions for convenience.

- Feature state MUST be an immutable value type (Swift `struct`, Kotlin `data class`).
- Every state change MUST originate from a typed action or event. Views MUST NOT mutate
  state directly, and MUST NOT hold state the state layer does not own.
- Views render state and emit events. That is their entire contract.
- Side effects (persistence, network, timers) MUST be expressed as effects owned by the
  state layer, never performed inline inside a view body.
- Navigation MUST be driven by state, not by imperative calls scattered through views.

**Rationale:** Unidirectional flow and strict separation of concerns are the properties
this project exists to demonstrate, and they are what make reducer-level testing
(Principle V) possible at all. They also give an AI agent a single, predictable place to
make any given change.

### III. Platform-Native With Contract Parity

Each platform is written natively and idiomatically. Parity is enforced by contract,
not by shared code and not by discipline alone.

- There MUST be no shared binary, no Kotlin Multiplatform module, and no cross-compiled
  core. Each platform owns its full implementation.
- Shared meaning lives in versioned, platform-agnostic contracts: the area specs that define
  the catalog format, display units and matching, the bundled recipe dataset, and the shared
  fixtures under `specs/contracts/`.
- Both platforms MUST decode the same contract files and MUST pass the same fixture
  suites. A contract change is a versioned change and MUST be applied to both platforms
  in the same milestone.
- Screens MUST share information architecture, behavior, copy, empty states, and error
  states across platforms.
- Screens MUST NOT share chrome. iOS uses `NavigationStack`, SwiftUI lists, swipe
  actions, and SF Symbols; Android uses `TopAppBar`, Material components, FABs, and
  Material icons. Specs describe behavior, never pixels.
- Layouts MUST adapt to the window they are given and the posture the device is in.
  Layout decisions MUST NOT branch on device identity, model name, or hardcoded screen
  dimensions.
- Content MUST NOT render beneath a hinge division or a hardware occlusion. Both
  platforms expose this geometry and both MUST consult it.
- Each platform MUST use its own native adaptive API rather than a hand-rolled
  abstraction over both: `NavigationSplitView`, `ArrangementView`, and `ReservedRegion` on
  iOS; `ListDetailPaneScaffold`, `NavigationSuiteScaffold`, and `FoldingFeature` on Android.
  On iOS a list whose selection drives a detail MUST use `NavigationSplitView`;
  `ArrangementView` is for two related views with no navigation between them. The pairing is
  symmetric in intent and intentionally asymmetric in implementation — this is Principle III
  applied to layout, not an exception to it.
- Server Driven UI is out of scope for this project. No UI-tree contract, no renderer,
  no seam reserved for one.

**Rationale:** Cross-platform competence includes respecting each platform's idioms, so
an app that looks the same everywhere argues against the capability it is meant to
prove. Contract parity puts the guarantee where it is load-bearing — the data model and
the matching logic — rather than in cosmetic symmetry.

Adaptive layout is constitutional rather than planning detail for the same reason
sync-ready keys are: it is structural, so retrofitting it touches every screen, while
designing for it up front is nearly free. It is also increasingly not optional — recent
Android versions ignore orientation and resizability restrictions on large screens, so
windows get resized whether or not the app anticipated it. Both platforms now ship
first-party posture APIs, so ignoring the hinge reads as an oversight rather than a
scope decision.

### IV. Offline-First, Sync-Ready Data

Data is organized in three tiers, and the tiers MUST NOT be conflated.

- **Bundled catalog.** The curated recipe dataset is read-only, versioned, and ships
  inside each app binary. It MUST NOT be written to, migrated at runtime, or synced.
- **User data.** The pantry and user-authored recipes are written locally first. The
  local store is an offline cache supporting optimistic writes, not the eventual source
  of truth.
- **Sync.** Account-scoped synchronization is a later milestone, but its preconditions
  are not optional.
- Every user-owned record MUST carry a stable UUID primary key, an `updatedAt`
  timestamp, a soft-delete marker, and an owner reference, from the first commit that
  creates it.
- Every schema change MUST ship with a versioned, tested migration.
- The app MUST be fully usable with no network connection. Network availability MUST NOT
  gate any v1 or v2 feature.

**Rationale:** Retrofitting synchronization is expensive — stable identity, merge
ordering, and deletion semantics have to exist before any rows do — while designing for
it up front costs almost nothing. Keeping the read-only catalog out of the database also
keeps migrations small and makes the data model legible.

### V. Behavior Tested At The State Layer (NON-NEGOTIABLE)

Testing effort is concentrated where AI-generated code fails subtly rather than loudly.

- Every state transition MUST have a test on both platforms — TCA `TestStore` on iOS,
  Circuit `presenterTestOf` with Turbine on Android.
- The match engine MUST pass the shared fixture suite in `specs/contracts/` on both
  platforms. A fixture that passes on one platform and fails on the other is a release
  blocker, not a known issue.
- Every dependency of a reducer or presenter MUST be injectable and overridable in
  tests. No reducer may reach for a singleton, a global, or a live network client.
- Snapshot tests are NOT required. Visual correctness is evidenced by the committed
  screenshots named in the merge gates, not by recorded-image assertions.
- End-to-end UI automation MAY be added but MUST NOT be a merge gate.

**Rationale:** An agent reliably produces plausible code; what it gets wrong is edge-case
state transitions and matching semantics, which are invisible until someone exercises
them. Broad UI automation would add a flake tax without catching those. Mandatory
dependency injection is what makes the mandatory tests writable.

### VI. Reference Slice Convention

Each platform MUST maintain exactly one exemplar feature slice, marked as such in the
repository, that every subsequent slice copies in structure.

- A new feature slice MUST follow the reference slice's file layout, naming, test
  structure, and dependency-wiring pattern.
- Deviation from the reference slice is permitted but MUST be justified in the feature's
  plan, and if the new pattern is better the reference slice MUST be updated to match.
- The reference slice MUST stay current with the codebase. A stale exemplar is a defect.

**Rationale:** This is the core AI-first mechanism. An agent pattern-matching a concrete
in-repo example produces far more consistent output than one recalling a framework from
training data, which matters most on the Android side where Circuit has less
representation than first-party alternatives. It also means architectural consistency is
enforced by a file rather than by review vigilance.

### VII. Ship Narrow And Finished

Scope is cut by removing features, never by lowering the standard of the features that
remain.

- Milestones are fixed and MUST NOT absorb scope from each other:
  - **v1 — demoable.** Pantry editor, catalog with match tiers, recipe detail. Local
    only. Not the submission artifact.
  - **v2 — submittable.** Adds recipe authoring and recipe sharing by link or file, with
    no backend. This is the bar for sending the repository to an employer.
  - **v3 — accounts.** Adds authentication and cross-device synchronization.
- Crash and error reporting belongs to no milestone and MAY ship in any of them. It reports on
  the app, adds nothing a person uses, and MUST follow `specs/contracts/diagnostics.md`.
- A feature is "done" only when it has tests, empty states, error states, accessibility
  support, and adaptive layout evidenced by committed screenshots at both compact and
  expanded window sizes, on **both** platforms. Partial-platform features MUST NOT be
  merged to the default branch.
- A feature that cannot be finished to that standard within its milestone MUST be cut
  from the milestone rather than shipped incomplete.

**Rationale:** The characteristic failure of a portfolio project is being sixty percent
finished on two platforms at once. Three screens completed to a high standard interview
better than eight at demo quality, because a reviewer can probe any part of them and
find real work underneath.

## Technology Stack & Constraints

**iOS.** Swift and SwiftUI, with The Composable Architecture for state management.
Minimum deployment target is **iOS 27.1**, chosen so the foldable APIs can be used
unconditionally; `#available` branching for adaptive layout is therefore prohibited.
Dependencies are provided through TCA's `@Dependency` and overridden in tests via
`withDependencies`. Local persistence is SwiftData, used strictly as a cache. Adaptive
layout uses `NavigationSplitView`, `ArrangementView`, and
`GeometryProxy.reservedRegions(kind:options:layoutDirectionBehavior:)`, honoring both
division and occlusion region kinds. Layout MUST NOT be driven by `onHingeChange` /
`DeviceHingeContext`, which report the hinge's movement as input.

**Android.** Kotlin and Jetpack Compose, with Circuit (Slack) for presentation and
navigation. Local persistence is Room, used strictly as a cache. Adaptive layout uses
Material 3 adaptive (`ListDetailPaneScaffold`, `NavigationSuiteScaffold`) over
`WindowSizeClass`, with `androidx.window`'s `FoldingFeature` for posture and hinge
bounds. The dependency-injection mechanism is deferred — see TODO(ANDROID_DI_MECHANISM)
— but whatever is chosen MUST satisfy Principle V's test-override requirement.

**Architectural asymmetry is accepted and MUST be documented.** TCA composes reducers;
Circuit composes presenters. Presentation-layer specs therefore diverge between
platforms. This is a deliberate trade: platform idiom was preferred over literal
structural symmetry, because parity is carried by the contract area specs and the shared
fixtures rather than by reducer shape. Any spec that assumes a single shared reducer tree
is incorrect by construction.

**Crash and error reports.** Firebase Crashlytics, without Google Analytics. Only release
builds send, and a report never holds the person's data.

**Backend (v3 only).** Firebase: Authentication, and the Firebase database that the sync spec
names. Its security rules are part of the data contract and MUST be specified and tested, not
improvised. Merge and conflict-resolution rules MUST be specified before any sync code is
written. CloudKit is prohibited: it would make the account single-platform and defeat the
project's premise.

**Firebase stays at the edge.** No Firebase type may reach a reducer, a presenter or a view. The
files that may import it MUST be listed in `specs/contracts/diagnostics.md`, and a check MUST
enforce the list.

**Matching semantics.** The match engine resolves a pantry and a recipe into exactly
three tiers: ready (every required ingredient present), missing-one (exactly one required
ingredient absent, which MUST be named in the result), and unavailable (two or more required
ingredients absent). Which recipe lines are required is defined by the matching area spec.
Tier boundaries are contract, not implementation detail, and changing them is a contract
version bump.

**Prohibited without a constitutional amendment:** shared binaries or cross-compiled
cores, Server Driven UI, CloudKit, platform-exclusive features, network dependencies in
v1 or v2 code paths (except sending crash and error reports, which nothing may wait for),
layout branching on device identity or hardcoded dimensions, and any hand-rolled
cross-platform layout abstraction.

## Development Workflow & Quality Gates

**Flow.** `/speckit-specify` → `/speckit-clarify` → `/speckit-plan` → `/speckit-tasks` →
`/speckit-implement`, with `/speckit-analyze` run before implementation begins on any
feature touching both platforms. That is how a feature is normally specified; once it is,
its spec and implementation MAY evolve together in one pull request, and a spec change found
during implementation is made where it is found (Principle I). The same pull request updates
every area spec the feature changes.

**Contract changes.** A change to what a shared contract means MUST bump that contract's
version, update both platforms' decoders and fixtures in the same milestone, and include a
migration for any persisted shape it affects. Each versioned contract states in its area spec what
bumps its version; a changed result, or a change to a shape a reader must decode, always does.
Moving or rewording a contract's text without changing its meaning, and deleting a file no
platform reads, do not.

**Merge gates.** A change MUST NOT merge to the default branch unless:

1. Every new or modified state transition has a passing test on the platform it touches.
2. The shared match fixtures pass on both platforms.
3. A cross-platform feature is complete on both platforms, or is behind a flag disabled
   in both.
4. The feature's spec reflects the behavior as built, and every area spec the change affects
   describes the behavior after it, each changed rule naming the change.
5. New slices follow the reference slice, or document why they do not.
6. Any screen the change touches has current screenshots committed under
   `docs/screenshots/` at both compact and expanded window sizes, on both platforms. A
   screenshot that no longer matches the screen it documents is a failing gate, not a
   stale artifact.

**Agent conduct.** An agent MAY write code, tests, and plans. An agent MUST NOT amend a
spec, the contracts, or this constitution as a side effect of another task; those require
an explicit, separate instruction. Recording a feature's own decisions in the area specs is part
of that feature (Principle I). When an agent finds a spec ambiguous it MUST stop and
ask rather than choose an interpretation silently.

## Governance

This constitution supersedes all other development practices in this repository. Where a
convention, habit, or tool default conflicts with a principle above, the principle wins.

**Amendments.** Any change to this document MUST be a deliberate, standalone commit that
states what changed and why. Amendments MUST NOT be bundled into feature work. An
amendment that invalidates existing code MUST include a migration plan for that code.

**Versioning.** This document follows semantic versioning. MAJOR for removing or
redefining a principle in a backward-incompatible way; MINOR for adding a principle or
materially expanding guidance; PATCH for clarifications and wording that do not change
what is required.

**Compliance.** Every plan produced by `/speckit-plan` MUST include a constitution check,
and every deviation MUST be recorded with its justification rather than waived silently.
Complexity MUST be justified against Principle VII: if a simpler approach would finish
the milestone to standard, the simpler approach is required.

**Review.** The principles are reviewed at each milestone boundary (v1 → v2 → v3). The
reference slices named in Principle VI MUST be re-verified as current at the same time.

**Version**: 6.0.0 | **Ratified**: 2026-12-16 | **Last Amended**: 2027-01-01
