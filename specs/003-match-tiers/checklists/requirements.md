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

- [ ] No [NEEDS CLARIFICATION] markers remain — one remains (FR-006, garnishes), with a
      recommended default behind a single constant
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
- **Garnishes** remain open. The marker is kept on purpose: the default is a product decision
  Collin has not made. Planning proceeds because the decision is isolated to one constant per
  platform and the shared fixture covers both settings, so flipping it later changes no test.
