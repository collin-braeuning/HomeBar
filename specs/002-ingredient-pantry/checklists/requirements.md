# Specification Quality Checklist: Ingredient Catalog & Pantry

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-16
**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [x] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [ ] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

Validation passed after one clarification round. Both items that initially failed were the
same two markers, and both were carried into `/speckit-clarify` rather than guessed, because
each changed the size of the feature rather than merely its detail.

- **FR-029 — catalog breadth** → resolved as a wider curated set. The integrity gate is one-way
  containment: a dangling reference fails the build, an unreferenced ingredient does not. The
  cost accepted here is that a dead catalog entry can accumulate without anything complaining;
  the reviewing eye is the only check on catalog breadth.
- **FR-030 — ingredient selection** → resolved as row-toggles-ownership, no detail view. This
  is the single largest scope reduction available to the feature, and it is what keeps a slice
  carrying a contract bump and a new persistence tier finishable to the Principle VII standard.

Two further decisions were taken in the same round and are recorded in `## Clarifications`: the
eight-value category set, and the locally generated owner identifier (FR-019a).

### Re-validated after the 2026-12-18 clarification round

Fifteen of sixteen items still pass. **"Feature meets measurable outcomes defined in Success
Criteria" now fails**, and it fails because the spec moved rather than because the code regressed.
Three clarifications added obligations the tree does not yet satisfy:

- **SC-010 / FR-016 / FR-025** — filter criteria and the search term must now survive a move
  between top-level destinations. One platform already does this; the other keeps the criteria
  only while the screen is shown. No test on either platform exercises the transition.
- **SC-009 / FR-026** — an unowned row must announce `not owned`. Neither platform's row label
  carries it today; both read `<name>, <category>` when unowned. `verify-copy` does not catch it
  because the row label is a template rather than a literal.
- **SC-002 / SC-004 / SC-008** — restated as properties an automated test asserts. The
  one-activation and per-keystroke proxies and the fifth presentation (`Your bar is empty`) each
  need an assertion that does not exist yet.

This item is left unchecked deliberately, on the precedent FR-030's deferral note set: a gate that
reads "spec describes what was built" should fail while the two disagree, rather than pass because
the disagreement went unrecorded. It is re-checkable once the three items above are closed.

### Re-validated again after Phase 7 (2026-12-19) — still 15/16

**All three obligations above are now closed.** The destination switch is fixed on Android and
asserted on both platforms; both platforms state ownership in both directions and `verify-copy`
gates the fragment rather than the whole template; the one-activation, per-keystroke and
fifth-presentation assertions all exist.

**The item stays unchecked anyway, for a narrower and different reason: SC-003 is evidenced on one
platform.** Its force-quit half is asserted at the store layer on both (P8). Its restart and
update halves are walked, and the walk ran on iOS only — Collin has no Android hardware, Android
work belongs to the Windows machine by standing instruction, and that machine's emulator cannot
boot since its OS change. So the claim "marks survive device restart and app update" has evidence
on iOS and plausibility on Android. The Room store has the same shape and P1–P14 cover it at the
store layer, which is a good reason to *expect* it to hold and not a reason to tick a box that
asks whether it was shown.

Two smaller things keep company with it, both recorded rather than hidden: **SC-002's iOS half**
is asserted at the reducer and not at the view, because this project still has no SwiftUI
semantics harness (T091a, T103); and **SC-001a** is owed at the first pantry schema version 2 and
deliberately unmet now (T111).

Checking this box needs one of: an Android device walk, a hypervisor on the Windows machine, or a
decision to walk Android on the Mac against the standing instruction. That is Collin's call, not
a thing to resolve by relabelling the gate.

**Reconciled later on 2026-12-19: SC-003 is evidenced on both platforms.** The Windows machine
got hardware acceleration once BIOS virtualization was enabled. T110's Android walk (5a and 5b,
Room store fingerprinted before and after, with a falsifying copy) passes, so the stated reason
above no longer holds. The box is still left unchecked and stays 15/16 until T107 re-runs the
gate. T107's definition re-checks this item only once T103 and T109 are done, and both are
partial. The two smaller items above (SC-002's iOS half, SC-001a) are unchanged.

### Judgment calls recorded for deliberate disagreement

1. **Persistence is named in `## Dependencies` and `## Out of Scope`, not in any
   requirement.** SwiftData and Room appear once, as a dependency note flagging that this
   feature stands up infrastructure 001 deferred. Every FR and SC states the obligation
   behaviourally — marks survive termination, restart, and update — so the requirements
   remain falsifiable without naming a store.

2. **FR-008 and SC-007 are non-regression requirements, which is unusual in a spec.** They
   are here because this feature changes how recipe ingredients are stored, and the
   user-visible claim worth protecting is that nothing on the recipe screens changes at
   all. Stating it as a requirement is what makes "we did not break 001" a test result.

3. **The contract bump is stated as a dependency, not a requirement.** FR-007 requires a
   version identifier a reader will refuse when unknown — the user-facing consequence.
   That the bump is from 1 to 2, and which files move, is planning detail.

4. **The dangling-reference rule appears in both Edge Cases and FR-021.** The edge case
   states the runtime behaviour (skip the recipe, record the skip) and FR-021 states the
   build-time gate. Both exist on purpose: the gate is how a person never meets the
   condition, and the runtime rule is how the gate's own failure stays loud instead of
   rendering a cocktail with a line missing.

5. **Story 3 ranks below Story 2 although filtering was requested explicitly and the
   pantry was not.** Filtering is cuttable from a list that is already complete; the
   pantry is what the eventual bar is made of, and it carries the structural work. If the
   milestone runs short, Principle VII says Story 3 is the one that goes.
