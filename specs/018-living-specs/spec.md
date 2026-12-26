# Feature Specification: Living Specs, One Current Spec per Area of the App

> **Record of feature 018.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `018-living-specs` (spec PR stacked on `82-tablet-layout`, #112)

**Created**: 2026-12-26

**Status**: Approved by Collin, 2026-12-26. Built in the same stack: the constitution change (#115), the area index and seven
area specs (#116's sub-issues #119 to #126), and the scripts and comments moved to them (#117).

**Input**: Issue #114, "Living specs: one current spec per area of the app", with its parts #115,
#116 and #117. Collin's instruction (2026-12-26): "run the speckit flow and attempt to implement as
much of 114 and the sub issues as possible. This will involve a lot of cross referencing the
specs/constitution so please be extra thorough with this foundational task. There are already PRs in
progress / review so please stack this work after those if that makes sense."

**Decisions**: every call made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Collin was away while it was written, so product calls (what the
spec promises, what the constitution says) took the recommended answer and are marked ★ there and
below. He approved them on 2026-12-26.

## Clarifications

Answers marked ★ are calls made for Collin, recommended option taken, and approved by him on 2026-12-26; see
[decisions.md](./decisions.md). Answers marked **(issue)** were already decided in #114 to #117.
Unmarked answers are implementation-level calls, each with its reason in decisions.md.

### Session 2026-12-26, run 1 (what an area spec is)

- **Q: Which areas, and how many?** → ★ Seven: the issue's six, with "Recipe list and recipe screen"
  kept whole, plus an **App shell** area for what every screen shares (the two destinations, launch
  and the shared catalog load, the layout rules at both postures, diagnostics, and the rules every
  user-data store follows). Without it those rules have no single home: they are in 001, 002's
  `layout.md` and `catalog-loading.md`, 006 and the constitution today. Slugs: `app-shell`,
  `recipes`, `pantry`, `matching`, `catalog-format`, `units`, `screenshots-and-ci` (A1). FR-001.
- **Q: Where do they live?** → ★ `specs/areas/<slug>.md`, with an index at
  `specs/areas/README.md` (A2). Not under `specs/contracts/`, which holds files both platforms read
  at test time and whose changes start both test suites under 012's path rules. FR-002.
- **Q: How does a rule say which feature last changed it?** → An italic tag at the end of the rule:
  `*(changed in 014)*` for a feature folder, `*(changed in #60)*` for a pull request with no folder
  (A4) **(issue: "such as (changed in 014)")**. FR-004.
- **Q: How are rules cited from code and tests?** → Each rule has a permanent id, the area prefix
  and three digits (`REC-012`), never reused or renumbered; a removed rule keeps its id in a
  `Removed` list (A3). Code comments cite ids instead of feature folders. FR-005, FR-016.
- **Q: Do the tables the `make verify-*` scripts read move too?** → Yes, unchanged in shape, into the
  area that owns them (copy tables into the screen areas, the skip-reporting table into
  `catalog-format`, store expectation rows into `pantry` and `recipes`, contract version lines into
  `matching` and `units`, the path-rule version into `screenshots-and-ci`). Until #117 lands the
  scripts keep reading the old files (A5) **(issue #116: "Leave the old contract files in place")**.
  FR-006, FR-014.

### Session 2026-12-26, run 2 (the constitution)

- **Q: What version is the amendment?** → ★ 4.1.0, MINOR: it adds obligations (gate 4 now covers
  area specs) and says where current rules live, without removing or loosening a principle (A6).
  FR-008.
- **Q: Principle I forbids an agent editing a spec "as a side effect of implementing it". Gate 4
  will now require every feature PR to update area specs. How do the two fit?** → ★ Recording in an
  area spec what the feature's own spec decided is part of implementing that feature, not a side
  effect, and needs no further instruction. Changing an area rule that the feature's spec did not
  decide still needs an explicit, separate instruction (A7). FR-009.
- **Q: Does this PR take 013's proposed wording fixes (013 decisions A3)?** → ★ Yes, adapted: the
  Principle III and Technology sentences name the area specs and the shared fixtures instead of "the
  domain schema", and *Contract changes* says what bumps a version. That also settles 005's open
  question F1 and 013's E2 (A8) **(issue #115 asked for the decision)**. FR-010.
- **Q: What does bump a contract version now?** → ★ Each versioned contract states, in its area
  spec, what bumps its version. At the least, a change to a result, or to a shape a reader must
  decode, bumps it. Moving or rewording text that changes no meaning, and deleting a file no
  platform reads, do not. So moving the contracts into area specs bumps nothing (A12). FR-010,
  FR-015.
- **Q: Where are agents told to read the area specs first?** → ★ A new `AGENTS.md` at the root, and
  a `CLAUDE.md` that imports it, so Claude Code and other agents read the same short text (A9)
  **(issue #115 asked for the decision)**. The plan template also asks which area specs a feature
  changes (A10). FR-011, FR-012.

### Session 2026-12-26, run 3 (edges)

- **Q: `specs/contracts/expectations.md` and `diagnostics.md` already describe current behaviour
  across areas. Do they move?** → No. They stay as shared contracts, listed in the index; areas link
  to them (A11). The one stale section found in `expectations.md` ("Validation order is fixed",
  which contradicts 002's rule that every failure is reported) is corrected to point at the
  `catalog-format` rules in that area's PR (A23). FR-013.
- **Q: When the code differs from a rule, which wins in the area spec?** → Neither, silently. The
  area spec states the rule as the newest built feature decided it and records the difference in
  its "Differences from the code" table for Collin to decide (A13) **(issue #116: "record any
  difference instead of guessing which side is right")**. FR-007.
- **Q: What happens to the old contracts in feature folders?** → In #117 each is replaced by a short
  stub, as 014 already did for `units-quantity.md`, naming the area sections that now hold its rules
  (A17) **(issue #117)**. Feature `spec.md`, plan, research, tasks, data-model and decisions stay as
  written; each merged feature's `spec.md` gets one line at the top saying it is a record and where
  the current rules are (A18). FR-016, FR-017.
- **Q: Build inputs that sit in feature folders (010's IBA data, 012's path cases) will change
  again. Where do they go?** → `specs/data/` (A19): `specs/data/iba/` and
  `specs/data/ci/path-cases.json`. They stay out of `specs/contracts/`, because no app test reads
  them and 012's rule 1 would start both test suites for every edit. FR-018.
- **Q: Do the CI path rules need to change?** → No (A20). Platform tests read only
  `specs/contracts/`, which still starts both suites; an area spec is read only by the verify
  scripts, and the job that runs them always runs. #117's check is recorded in its PR. FR-019.

Run 4 of clarify found no further question that would change what is built.

## User Scenarios & Testing *(mandatory)*

The "users" here are the people and agents who change the app: Collin, Claude sessions in the cloud
and on his machines, and anyone reviewing the repository as a portfolio piece.

### User Story 1 - Learn how one part of the app works from one document (Priority: P1)

Someone who wants to know how the recipe screen behaves opens one file and finds every current
rule for it, each saying which change last altered it, with nothing out of date.

**Why this priority**: It is the goal of #114. Today the same answer needs 001, 004, 008, 009 and
014, and two of them contradict later features.

**Independent Test**: Pick any rule a test asserts on either platform; it is stated in exactly one
area spec, which a reader finds from the index in one step.

**Acceptance Scenarios**:

1. **Given** the index, **When** a reader looks for how quantity changes an amount, **Then** the
   index names `units`, and `units.md` states the rule with its id and `*(changed in 014)*`.
2. **Given** 008's `spec.md` still says amounts are whole numbers, **When** a reader opens
   `catalog-format.md` and `units.md`, **Then** they state the current rule (half millilitres,
   quarter spoons, the IBA measures) and name 010.
3. **Given** a rule the code doesn't follow on one platform, **When** a reader opens its area,
   **Then** the difference is in "Differences from the code" with what each platform does.

### User Story 2 - A feature keeps the area specs current (Priority: P2)

A feature PR updates every area spec it affects, so the area specs never fall behind the code.

**Why this priority**: Without it the area specs go stale like the feature specs did, and #114
would only move the problem.

**Independent Test**: The constitution's gate 4 names the area specs, and the plan template has a
section listing the area specs a feature changes.

**Acceptance Scenarios**:

1. **Given** a new feature changes a copy string, **When** its PR is reviewed, **Then** gate 4 asks
   for the string in the area's Copy table, tagged with the feature, and `verify-copy` reads it
   from there.
2. **Given** an agent starts work in the repository, **When** it reads `AGENTS.md` (Claude Code
   through `CLAUDE.md`), **Then** it is told to read the constitution and the area specs first and
   to update the area specs its change affects.

### User Story 3 - The checks read the area specs (Priority: P3)

Every `make verify-*` check that reads a written contract reads it from its area spec, and still
fails when the rule it guards is broken.

**Why this priority**: Until then the old contract files stay authoritative for the scripts and the
rules are written twice.

**Independent Test**: For each check, break its rule in the area spec (drop a copy string, drop a
fixture name, change a version line, drop a store row) and the check fails; restore it and it passes.

**Acceptance Scenarios**:

1. **Given** #117 is merged, **When** someone searches the scripts, `Makefile`, `tests.yml` and the
   Swift and Kotlin sources for a numbered spec folder, **Then** the only hits are history
   (git-log style mentions in records), not paths a check reads or comments that point readers to
   a rule.
2. **Given** a feature-folder contract, **When** a reader opens it, **Then** it says where its rules
   now live and holds no rule of its own.

### Edge Cases

- A rule that two features each changed: it names only the most recent; the History table lists
  both.
- A rule whose last change can't be told from the records: the writer names the newest feature whose
  documents state it as written and says so in the area's PR (format contract, "Writing a rule").
- A built feature whose spec promised something never built (005 user story 3, 004's next-bottle
  check by hand): the rule describes what is built and the gap is under "Not built yet" or
  "Differences".
- An open spec PR (#18, #24, #26, #27, #92, #93, #95) merges after this stack: under the amended gate
  4 it must update the area specs its feature changes. Each issue gets a cross note.
- A rule that one screen uses but that is general (where a hinge is): it lives in `app-shell`, and
  the screen's own decision lives with the screen.
- Two areas both list a copy string with the same text for different elements (`Ingredients` is
  both a destination and a heading on the recipe screen): both rows stay, because each is a
  different element.

## Requirements *(mandatory)*

### Functional Requirements

**Area specs (part 2, #116)**

- **FR-001**: The repository MUST have exactly the seven area specs of A1, each owning the topics
  [contracts/area-spec-format.md](./contracts/area-spec-format.md) assigns it, with no current rule
  left in only a feature folder. The format contract is written in this folder and moves to
  `specs/areas/writing-an-area.md` in #117 (FR-017).
- **FR-002**: Area specs MUST live at `specs/areas/<slug>.md`, and `specs/areas/README.md` MUST list
  every area with what it covers and whether it is written.
- **FR-003**: Each area spec MUST follow the format contract's sections, in order.
- **FR-004**: Each rule MUST end with the change that last altered it, as `*(changed in NNN)*` or
  `*(changed in #NN)*`.
- **FR-005**: Each rule MUST carry a permanent id (prefix and three digits); ids MUST NOT be reused
  or renumbered.
- **FR-006**: The tables the scripts read MUST be copied into their owning area with their shapes
  unchanged (format contract, "Tables the scripts read"), so that every string, fixture name, store
  row and version the old files carry is present in the area specs.
- **FR-007**: Each area spec MUST be checked against the code on both platforms on the date it
  states, and MUST record every difference found, with what each platform does, without choosing a
  side.
- **FR-013**: `specs/contracts/expectations.md` and `specs/contracts/diagnostics.md` MUST stay in
  place, be listed in the index as shared contracts, and be linked from the areas that rely on
  them.

**Constitution (part 1, #115)**

- **FR-008**: The constitution MUST be amended to 4.1.0, in a pull request of its own, with a Sync
  Impact Report stating what changed, why, and the migration for existing documents.
- **FR-009**: Principle I MUST say that area specs describe current behaviour and are the source of
  truth; that feature folders are the record of one change and are not kept up to date after the
  feature merges, though they may be corrected where the record is wrong or annotated to point to
  what replaced them, and never rewritten to match later behaviour (A30); that each area rule names the feature that last
  changed it; and that recording in an area spec what a feature's own spec decided is part of
  implementing it.
- **FR-010**: Principle III, the Technology section's parity and matching sentences, and the
  *Contract changes* paragraph MUST name the area specs and say what bumps a contract version (A8,
  A12).
- **FR-011**: Merge gate 4 MUST require that every area spec a change affects describes the
  behaviour after it.
- **FR-012**: `AGENTS.md` MUST tell agents to read the constitution and the area index first, to
  update the area specs a change affects, and where feature folders fit; `CLAUDE.md` MUST import it.
  The plan template MUST ask which area specs a feature changes, the spec template MUST have a
  mandatory section naming the area specs read and the rules the feature adds, changes or removes,
  and the tasks template MUST include a task that updates those area specs (A31).

**Scripts, comments and old contracts (part 3, #117)**

- **FR-014**: `verify-copy`, `verify-rule-coverage`, `verify-expectations`, `verify-match-coverage`,
  `verify-unit-coverage` and `ci-changed-areas.py --self-test` MUST read their written contracts
  from the area specs. `verify-copy` MUST read only each area's `## Copy` section.
- **FR-015**: Moving a contract's text MUST NOT change any contract version
  (`matchContractVersion` 2, `unitContractVersion` 3, `pathRulesVersion` 1, scenarios
  `schemaVersion` 4, catalog format 5).
- **FR-016**: Swift and Kotlin comments, scripts, the `Makefile` and `tests.yml` that point a reader
  to a rule in a feature folder MUST point to the area spec, citing rule ids where a comment names a
  rule.
- **FR-017**: Each feature-folder contract (`specs/NNN-*/contracts/*.md`) MUST be replaced by a stub
  naming the area specs that hold its rules and the `git log -p` command that shows its full text.
  This folder's format contract is still edited whenever an area is added or split, so its text MUST
  move whole to `specs/areas/writing-an-area.md`, and its stub names that file. Each
  merged feature's `spec.md` MUST start with a one-line pointer to the area index.
- **FR-018**: 010's IBA data MUST move to `specs/data/iba/` and 012's path cases to
  `specs/data/ci/path-cases.json`, with every reader updated.
- **FR-019**: The CI path rules MUST still start both platform test suites for any change under
  `specs/contracts/`, and the verify job MUST still run for any change under `specs/`, except on a draft pull
  request, which runs it when it is marked ready for review (#167).
- **FR-020**: Every `make verify-*` check MUST still fail when the rule it guards is broken in its
  new source; this is shown by breaking each one once and recording the failure in #117's PR.

### Key Entities

- **Area spec**: one file per area; sections, rule ids and tags as the format contract fixes. See
  [data-model.md](./data-model.md).
- **Rule**: id, text, the change that last altered it, optional table.
- **Area index**: the list of areas, their coverage and status, and the shared contracts.
- **Feature folder**: the record of one change; after it merges it is not kept up to date, only corrected or
  annotated (A30).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Every copy string, skip-reporting fixture name, pantry and preferences store row, and
  contract version in the old contract files is present in the area specs (checked by script in
  each area's PR; all 78 old copy strings, 14 `P` rows, 22 `F`/`U`/`B` rows and 9 rule fixtures were
  found in the drafts).
- **SC-002**: To learn how the recipe screen works, a reader opens one area spec (and follows links
  for formatting and matching), down from five feature folders.
- **SC-003**: After #117, `grep -rE "specs/0[0-9]{2}-" scripts Makefile .github ios android` finds no
  path a check reads and no comment that sends a reader to a feature folder for a rule. Citations
  without a path (`004 FR-014`, "008 `units.md`") are found by the second grep in
  [quickstart.md](./quickstart.md), part 3: each one left also cites an area rule id or is marked
  `why:`, meaning it points to a reason and not to a rule.
- **SC-004**: Each `make verify-*` check fails when its rule is broken in the area spec (FR-020), and
  all of them pass on the finished stack.
- **SC-005**: Every difference between a rule and the code found while writing the areas is listed
  in an area spec, and the count is reported to Collin.

## Assumptions

- The open stack (#91, #94, #90, #110, #111, #112) merges before this one, as #114 asks. This stack
  is built on `82-tablet-layout` (#112), so the area specs describe 012, 013 and 014 as built.
- The open spec PRs that aren't built (#18, #24, #26, #27, #92, #93, #95) merge later and update the
  area specs under the amended gate 4.
- No platform behaviour changes. The only code edits are comments; platform tests are unaffected,
  though lint (line length) still applies to the edited comments.

## Out of Scope

- Fixing the differences found between rules and code. Each is recorded for Collin to decide.
- Rewriting finished feature records (spec, plan, research, tasks, decisions) beyond the one-line
  pointer.
- #12's audit as a separate document: part 2's check against the code covers 001 and 002 (A21).
- Moving `expectations.md` or `diagnostics.md` into areas (A11).
