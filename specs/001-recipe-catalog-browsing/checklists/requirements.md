# Specification Quality Checklist: Recipe Catalog Browsing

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
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

Validation passed on the first iteration. Three judgment calls are recorded here so a
reviewer can disagree with them deliberately rather than by accident.

1. **Platform tooling is named in `## Dependencies`, nowhere else.** The iPhone Duo
   simulator and the Android foldable emulator profile appear because merge gate 6 in the
   constitution already requires them and the feature inherits that obligation. Every
   functional requirement and success criterion is free of platform, framework, and API
   names. The architectures mandated by the constitution (and the specific adaptive-layout
   APIs) were deliberately excluded from this document and belong in `plan.md`.

2. **FR-016 and FR-017 are structural, not user-facing.** The sync-ready record fields and
   the catalog format version have no user-observable behaviour in this slice — they exist
   so that authoring and synchronisation in later milestones do not force a data migration.
   They are verified by schema tests rather than by an acceptance scenario. This is a
   deliberate acceptance of Principle IV's requirement that the schema be sync-ready from
   the first release.

3. **Malformed entries are skipped; the catalog still loads (FR-019, FR-020).** An earlier
   draft failed the whole catalog read on any bad entry, on the grounds that a catalog which
   quietly loses drinks is worse than one that admits it is broken. That was overruled, and
   correctly: the objection was silent loss, not partial loading, and silence is already
   prevented by the expected-count decode test (FR-013) which fails the build when an entry
   goes missing. Runtime is now resilient and the build is still strict. The diagnostic
   channel itself remains open as TODO(CATALOG_DECODE_OBSERVABILITY).

Open items carried into planning (none are spec defects):

- `TODO(CATALOG_DECODE_OBSERVABILITY)` — FR-020 requires skipped entries to be observable
  from a test on both platforms. Resolved in `research.md`.
- `TODO(ANDROID_DI_MECHANISM)` — resolved in `research.md` as "not yet"; constructor
  injection already meets the constitutional requirement at this graph size.
- Merge gate 6 changed under the feature. Constitution v2.0.0 replaced automated snapshot
  coverage with committed screenshots at both window sizes. The spec's Dependencies section
  reflects the new obligation.

## Re-validation 2026-12-20 (User Story 3 clarify)

All items still pass after the US3 clarifications, with one judgment call recorded:

4. **The US3 Clarifications name window-size rules per platform.** "Wide enough for two panes"
   cannot be made testable without saying who decides it, and the honest answer is each
   platform's native container (Principle III). The Clarifications therefore name the width
   class and size class each platform uses; the requirements themselves (FR-008 to FR-012) stay
   behavioural and point to 002 `contracts/layout.md` for the rule. API names appear only in that
   contract and in `plan.md` / `research.md`.
