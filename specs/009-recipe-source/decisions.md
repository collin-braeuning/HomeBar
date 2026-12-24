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

## Agent decisions

### What the feature promises

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | `source` joins 008's format v3, as a separate spec and PR, if 008's v3 decoders haven't merged to `main` when this code starts; otherwise it bumps to v4. | One bump means the fixtures are rewritten once and no device sees a v3 catalog without a source. The fallback keeps the constitution's bump rule if 008 ships first. | research R4, tasks T002 |
| A2 ★ | `source` is required on every recipe; a recipe without one is skipped and recorded. | Optional would allow a catalog where some drinks silently have no source, which defeats "easy to see where it comes from". | spec FR-001, FR-003 |
| A3 ★ | Shown on recipe detail only, not on list rows or cards. | After #50 every card would say the same thing; revisit when the source starts to vary (user-authored recipes). | spec FR-008 |
| A4 ★ | No link to the source's website. | The app is offline-first, and a link adds a browser hand-off to design and test. Name and edition are enough to trace it. | spec FR-008 |
| A5 ★ | The IBA category goes in `source.collection`. | It only means something relative to the IBA list; a later filter by collection can read it there. | spec FR-002 |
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
| A14 | Collections aren't checked against a list. | A misspelt collection is a display mistake, not a wrong answer; #50 sets them once from the IBA data by script. | contract |
| A15 | One new fixture, `source-fields.json`, plus `source` added to every recipe in the v3 fixtures; `valid-minimal.json` carries both a name-only and a full source. | Covers each fault row and both happy shapes with the fewest files. | contract Fixtures |

### How it is built

| # | Decision | Why | Where |
|---|---|---|---|
| A16 | Stacked on `008-recipe-options` (PR #51). | The field is added to 008's v3 contract and fixtures. | plan |
| A17 | No new source files: `RecipeSource` lives in `Recipe.swift` / `Recipe.kt`, the formatter beside it, the line in the existing detail views. | Avoids regenerating `project.pbxproj` on the Mac for one value type (006's precedent). | plan Structure |
| A18 | The formatter is a pure function of the source (and, on Android, the label string), tested directly against the four rows in `copy.md`. | Keeps the view dumb and the cases assertable on both platforms without UI tests. | data-model |
| A19 | No new screenshot scenario; the Old Fashioned detail baselines are regenerated. | The shipped catalog only has the name-only form; the full form is covered by formatter and decoder tests, and #50 re-renders every detail. | research R6 |
| A20 | 001's assumption "The catalog is authored for this project rather than imported, keeping provenance clean" gets a note now pointing here and to #50; 008's v3 contract gets a note pointing to this amendment. | Principle I: the earlier spec shouldn't contradict this one while both are open. | spec commits |

## Open for Collin

The ★ calls above. A6 is the one that departs from what issue #49 said.
