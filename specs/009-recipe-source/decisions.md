# Decisions: Recipe Source (009)

Every decision made while specifying this feature, in one place for review. **Owner** means
Collin decided it. **Agent** means a call made under the agreed split; each has its reason, and
any of them can be overturned. Agent calls marked ★ change what a person sees or what the spec
promises, so they are the ones to check first.

Collin asked for the full flow with the issue's recommendations used wherever a question was
open ("Start the spec", 2026-12-24). Every ★ call below therefore began as a recommendation in
issue #49, except A6 to A8, which came out of this spec's research, and is **pending his
review**.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Add a "source" field so it is easy to see where a cocktail comes from, as its own work item separate from the IBA catalog (2026-12-23 message, issues #49 and #50). | spec Input |
| O2 | Run the full Spec Kit flow on #49, using the issue's recommendations for open questions ("Start the spec", 2026-12-24). | spec Clarifications |
| O3 | Each spec is one PR; once specced, an implementation plan a Sonnet agent can follow goes on the issue (2026-12-19). | this PR, issue #49 |
| O4 | Don't tie UI and data layers together to fix data issues (2026-12-18). The line is formatted from the recipe value; no view reads the catalog. | plan Constitution Check II |
| O5 | The source line goes at the bottom of recipe detail ("The bottom is fine", 2026-12-24). Confirms the placement in A8. | spec FR-006 |
| O6 | `source` is optional, so the credits can be rolled back if needed ("make source optional in case we need to roll this back", 2026-12-25). Replaces A2's first answer. | spec FR-001, US2 |
| O7 | A source can have an optional link, and then the entire line is clickable ("allowing for an optional link would make sense. Make the entire text clickable in that case", 2026-12-25). Replaces A4's first answer. | spec FR-009 |

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | `source` makes the catalog format v4. **Settled 2026-12-24:** the first answer was to join v3 unless 008's decoders reached `main` first, and they did (#72). | A v3 without `source` exists on `main`, so the field, first planned as required, needed a new version. It stays 4 now that the field is optional (O6): the decoders, fixtures and catalogs already use it. | research R4, FR-001 |
| A2 ★ | **Changed by O6.** Absent or `null` means no source: the recipe loads and detail shows no line. Present but malformed is still a fault that skips the recipe. Every shipped recipe keeps its source (FR-005). | Removing a credit becomes a catalog edit with no app code or format change. A malformed source is a mistake, not a removal, so it still fails. Cost: the build gate no longer catches a source left out by accident; the shipped-catalog tests (FR-005) do. | spec FR-001, FR-003 |
| A3 ★ | Shown on recipe detail only, not on list rows or cards. | After #50 every card would say the same thing; revisit when the source starts to vary (user-authored recipes). | spec FR-008 |
| A4 ★ | **Changed by O7.** The link opens in the device's browser, and the app loads nothing itself. HomeBar's own recipes have none. | Keeps the app fully usable offline and adds no network code. | spec FR-009 |
| A5 ★ | A named group within a source goes in the optional `source.collection`. **Changed 2026-12-25:** it was meant for the IBA's groups, which #50 now leaves out (010 O9), so nothing shipped uses it. The IBA examples in the fixtures and tests are sample data. | It only means something relative to its source. | spec FR-002 |
| A6 ★ | **Changed from the issue's plan.** Every shipped recipe gets the source `HomeBar` until #50, not `IBA` on the IBA drinks. | 21 of 24 are IBA drinks by name, but only 7 of those use the IBA's amounts (Old Fashioned 60 ml here, 45 ml in the IBA recipe). Saying IBA under a recipe that isn't the IBA's would be false. #50 replaces them all with IBA recipes anyway. | research R1, spec FR-005 |
| A7 ★ | HomeBar's own recipes are credited `HomeBar`, with no edition or collection. | Short, true and matches the app's name; the recipes were written for the app. | spec FR-005 |
| A8 ★ | The line is the last element of detail, in secondary footnote style: `Source: <name> (<edition>) · <collection>`, parts left out when absent. | Where cookbooks credit a recipe; out of the way of making the drink; no extra heading. | research R3, `copy.md` |
| A9 | Spoken as one element with commas: "Source, <name>, <edition>, <collection>". | The middle dot and brackets are read inconsistently by voices on both platforms; an explicit label built from the same fields can't drift. | research R5, FR-007 |

### Catalog format

| # | Decision | Why | Where |
|---|---|---|---|
| A10 | `source` is an object on each recipe, not a top-level list of sources referenced by id. | Nothing stores or compares a source; one spelling per source is enforced by the build gate instead. Saves a failure level, a cascade and four fixtures. A later bump can add identity if something needs it. | research R2 |
| A11 | `edition` is free text, not a year number. | "2023" and "2024 revision" both fit; nothing computes with it. | contract |
| A12 | Source faults are recipe-level: `source`, `source.name`, `source.edition`, `source.collection`, on the existing recipe channel. No new diagnostics channel. | Same as every other malformed recipe field in v2; diagnostics.md needs no change. | contract, FR-003 |
| A13 | Cross-recipe consistency (same name, same edition; names equal ignoring case and spacing; no unknown keys in `source`) is checked by `scripts/verify-references.py`, not by the app. Unknown keys are ignored at runtime, as everywhere else in the format. | The catalog only ships through the build, so the gate is enough; a runtime cross-recipe check would need a new kind of skip. | contract, FR-004 |
| A14 | Collections aren't checked against a list. | A misspelt collection is a display mistake, not a wrong answer, and nothing shipped uses one. | contract |
| A15 | Two new fixtures, `source-fields.json` and `v3-document.json` (refused), plus every v3 fixture moved to v4 with `source` on its recipes; `valid-minimal.json` carries both a name-only and a full source. | Covers each fault row and both happy shapes with the fewest files. | contract Fixtures |
| A23 | `source.url` is checked against one written pattern, `https` only, not each platform's URL parser. | The parsers accept different strings, so a parser rule would break parity. | contract |
| A24 | A linked line is underlined as well as colored. A line with no link keeps the plain secondary style. | Color alone doesn't tell everyone it is a link; plain text shouldn't look tappable. | spec FR-009 |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A16 | Based on `main`. | 008 merged through #71 to #76. The old `008-recipe-options` branch (#51, closed) is superseded and must not be merged in. | plan, tasks T001 |
| A17 | No new source files: `RecipeSource` lives in `Recipe.swift` / `Recipe.kt`, the formatter beside it, the line in the existing detail views. | Avoids regenerating `project.pbxproj` on the Mac for one value type (006's precedent). | plan Structure |
| A18 | The formatter is a pure function of the source (and, on Android, the label string), tested directly against the four rows in `copy.md`. | Keeps the view dumb and the cases assertable on both platforms without UI tests. | data-model |
| A19 | No new screenshot scenario; all four recipe-detail scenarios and the iPhone Duo detail shots are regenerated. | The shipped catalog only has the name-only form; the full form is covered by formatter and decoder tests, and #50 re-renders every detail. | research R6 |
| A20 | 001's assumption "The catalog is authored for this project rather than imported, keeping provenance clean" gets a note now pointing here and to #50; 008's v3 contract gets a note saying v4 supersedes it. | Principle I: the earlier spec shouldn't contradict this one while both are open. | spec commits |
| A21 | Three stacked PRs: this spec, format 4, then the source line. Each code PR is complete on both platforms and has its own issue. | Collin reviews line by line and asked for small PRs (2026-12-24). The format PR changes nothing on screen, so it can merge first. | plan Pull requests |
| A22 | The line's position, its single spoken element and its absence from cards are asserted by accessibility tests on both platforms, not only checked by hand. | `expectations.md` requires assistive-technology structure to be asserted, and both suites already cover detail. | tasks T023 |

## Open for Collin

The ★ calls above, except A8's placement, which is confirmed (O5). A6 is the one that departs from what issue #49 said.
