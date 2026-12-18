# Specification Quality Checklist: Match Tiers & the "Almost Make" List

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-18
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

- FR-001, FR-011 and FR-014 name "pure function", "derived state" and "platforms". These are
  constitutional obligations (Principles II, III, V) rather than design choices, so they stay in
  the spec where a reviewer will check them.
- **Two away** was resolved without an amendment (Collin, 2026-12-18): a presentation group
  inside the unavailable tier. The three contract tiers are untouched.
- **Substitutes** were resolved by 002's existing assumption: none.
- **Garnishes** were open at planning time and answered by Collin on 2026-12-18 ("Garnish
  being optional makes sense"). The answer matched the default already planned, so no design
  changed; the marker was removed in a declared spec-correction commit.
