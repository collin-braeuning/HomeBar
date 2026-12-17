<!--
SYNC IMPACT REPORT
==================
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

- No implementation work MUST begin without a complete spec under `specs/`, committed in
  commits of its own before the first line of the implementation it governs. The spec MAY
  merge in the same pull request as that implementation; it MUST NOT be written, completed,
  or revised to describe code already built.
- When implementation reveals that a spec is wrong, the spec MUST be amended first and
  the code brought to match it. Code and spec MUST NOT be allowed to disagree silently.
- An AI agent MUST NOT edit a spec as a side effect of implementing it. Spec changes are
  a separate, deliberate act.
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
- Shared meaning lives in versioned, platform-agnostic contracts under `specs/contracts/`:
  the domain schema, the bundled recipe dataset, and the match-engine fixtures.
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
  abstraction over both: `ArrangementView`, `onHingeChange` / `DeviceHingeContext`, and
  `ReservedRegion` on iOS; `ListDetailPaneScaffold`, `NavigationSuiteScaffold`, and
  `FoldingFeature` on Android. The pairing is symmetric in intent and intentionally
  asymmetric in implementation — this is Principle III applied to layout, not an
  exception to it.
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
layout uses `ArrangementView`, `onHingeChange` / `DeviceHingeContext`, and
`GeometryProxy.reservedRegions(kind:options:layoutDirectionBehavior:)`, honoring both
division and occlusion region kinds.

**Android.** Kotlin and Jetpack Compose, with Circuit (Slack) for presentation and
navigation. Local persistence is Room, used strictly as a cache. Adaptive layout uses
Material 3 adaptive (`ListDetailPaneScaffold`, `NavigationSuiteScaffold`) over
`WindowSizeClass`, with `androidx.window`'s `FoldingFeature` for posture and hinge
bounds. The dependency-injection mechanism is deferred — see TODO(ANDROID_DI_MECHANISM)
— but whatever is chosen MUST satisfy Principle V's test-override requirement.

**Architectural asymmetry is accepted and MUST be documented.** TCA composes reducers;
Circuit composes presenters. Presentation-layer specs therefore diverge between
platforms. This is a deliberate trade: platform idiom was preferred over literal
structural symmetry, because parity is carried by the domain schema and the match
fixtures rather than by reducer shape. Any spec that assumes a single shared reducer tree
is incorrect by construction.

**Backend (v3 only).** Supabase — Postgres, authentication, and row-level security — via
`supabase-swift` and `supabase-kt`. Row-level security policies are part of the data
contract and MUST be specified, not improvised. Merge and conflict-resolution rules MUST
be specified before any sync code is written. CloudKit is prohibited: it would make the
account single-platform and defeat the project's premise.

**Matching semantics.** The match engine resolves a pantry and a recipe into exactly
three tiers: ready (every ingredient present), missing-one (exactly one absent, which
MUST be named in the result), and unavailable (two or more absent). Tier boundaries are
contract, not implementation detail, and changing them is a contract version bump.

**Prohibited without a constitutional amendment:** shared binaries or cross-compiled
cores, Server Driven UI, CloudKit, platform-exclusive features, network dependencies in
v1 or v2 code paths, layout branching on device identity or hardcoded dimensions, and
any hand-rolled cross-platform layout abstraction.

## Development Workflow & Quality Gates

**Flow.** `/speckit-specify` → `/speckit-clarify` → `/speckit-plan` → `/speckit-tasks` →
`/speckit-implement`, with `/speckit-analyze` run before implementation begins on any
feature touching both platforms. A feature's spec and its implementation MAY travel in one
pull request, in that order; see merge gate 7. The ordering of the flow is not relaxed by
sharing a pull request with the code it produces.

**Contract changes.** A change to anything under `specs/contracts/` MUST bump the
contract's `schemaVersion`, update both platforms' decoders and fixtures in the same
milestone, and include a migration for any persisted shape it affects.

**Merge gates.** A change MUST NOT merge to the default branch unless:

1. Every new or modified state transition has a passing test on the platform it touches.
2. The shared match fixtures pass on both platforms.
3. A cross-platform feature is complete on both platforms, or is behind a flag disabled
   in both.
4. The feature's spec reflects the behavior as built.
5. New slices follow the reference slice, or document why they do not.
6. Any screen the change touches has current screenshots committed under
   `docs/screenshots/` at both compact and expanded window sizes, on both platforms. A
   screenshot that no longer matches the screen it documents is a failing gate, not a
   stale artifact.
7. In a pull request carrying both a feature's spec and its implementation, every commit
   that writes or revises **specification content** precedes every commit that writes
   platform code, and no commit does both — unless the commit **declares itself a
   correction and says why**.

   A declared correction carries a `Gate-7: spec-correction` trailer and a `Reason:` line
   stating why the change could not have been made earlier. Declared corrections are
   reported on every passing run of the gate, never passed silently. A missing or empty
   reason is a failing gate: the declaration is the entire safeguard, and an empty one is
   worse than no rule at all, because it looks like compliance.

   This replaces strict ordering, which did not survive its first feature. It was satisfied
   twice by rebasing — which proves history can be rewritten, not that the spec came first —
   and once it blocked a correction nobody could have made earlier: an ambiguity in a
   contract that was invisible until two implementations read it differently and each asked
   whether the other had read it the same way. Ordering was always a proxy for "the spec was
   not retrofitted", and a declared, reasoned correction is better evidence than an order a
   rebase can fake.

   What this gate no longer claims: it does not prove a spec preceded its code, because
   nothing mechanical can. It proves every departure was declared and reasoned where a
   reviewer reads it. Principle I still forbids revising a spec to describe code already
   built; that is a rule about intent, and no script was ever going to check it.

   **Specification content** is `spec.md`, `plan.md`, `research.md`, `data-model.md`,
   `quickstart.md`, and everything under a `contracts/` directory. These state what the
   software must do, so writing one after the code is the retrofit the gate exists to catch.

   Two things under `specs/` are **not** specification content and are exempt:
   - `tasks.md` and `checklists/`, which track work rather than specify behaviour. Their
     status marks are expected to change as implementation proceeds, and forbidding that
     would mean either an unticked plan or a dishonest one.
   - A commit that purely **relocates** specification files. It MUST move them and update
     every reference in the same commit, because splitting it would leave the tree broken,
     and MUST change nothing else. The pull request MUST say which commit it is.

   Both carve-outs were found by applying the gate rather than by reading it, which is
   recorded here because it is the argument for scripting it (`verify-commit-order`): a
   gate whose boundaries are discovered by hand will be discovered wrongly.

**Agent conduct.** An agent MAY write code, tests, and plans. An agent MUST NOT amend a
spec, the contracts, or this constitution as a side effect of another task; those require
an explicit, separate instruction. When an agent finds a spec ambiguous it MUST stop and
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

**Version**: 3.0.0 | **Ratified**: 2026-12-16 | **Last Amended**: 2026-12-17
