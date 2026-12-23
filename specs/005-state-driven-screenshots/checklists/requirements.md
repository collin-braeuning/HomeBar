# Specification Quality Checklist: State-Driven Screenshots

**Purpose**: Validate specification completeness and quality before proceeding to planning
**Created**: 2026-12-19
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

- The feature is developer tooling, so its "users" are contributors and reviewers, and some
  repository terms (merge gate 6, `docs/screenshots/`, debug builds) are unavoidable. Frameworks
  and libraries are kept out of the requirements; the clarifications name the platform
  mechanisms only where a decision depends on them (for example, that iOS cannot fake fold
  geometry), and the tools themselves are chosen in `research.md`.
- Clarify was run twice. The first pass recorded 14 decisions; the second found two more (window
  versus full-length capture, which CI run may be pulled) and nothing after that.
- 2026-12-21: the owner rescoped rendering to local only. A third clarify session records it and
  the three questions it raised (which machine commits, what a local refresh records, what a
  partial render does); FR-010, FR-011, FR-012, SC-004, SC-005 and SC-006 were rewritten to
  match.
- Analyze pass (2026-12-19): every FR and SC maps to at least one task; fixes applied for SC-006
  (the CI report, not the contract check, lists gaps; since 2026-12-21 the local copy refuses a
  render with gaps instead), FR-009 (on iOS the app runs as the test
  host, so the requirement forbids driving it rather than launching it), and an over-specific
  navigation claim in US1 scenario 4.
- Issue #20 pass (2026-12-20): four compact ingredient-list scenarios added to FR-016 and the
  contract. Clarify ran three times: the first two found nine questions (recorded in the spec's
  Session 2026-12-20), the third found none. Analyze findings and the one unresolved constitution
  conflict are in `decisions.md`.
- Names and timing pass (2026-12-21): the owner renamed `ingredient-list-owned` to `-marked`,
  replaced `-filtered` with `-owned-only`, and added FR-018 (filters applied after load) and
  SC-007 after issue #36 went unseen by the rendered images. Recorded in the spec's "Session
  2026-12-21: names and timing" and `decisions.md` O4–O5.
