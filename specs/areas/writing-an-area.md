# Writing an Area Spec

The shape every area spec follows. Written by [018](../018-living-specs/); kept here, beside the
areas, because it changes whenever an area is added or split.

An area spec is one Markdown file under `specs/areas/`, named `<slug>.md`, that says how one part of
the app behaves **now**. This contract fixes its sections, how a rule is written, and the tables
the `make verify-*` scripts read, so every area reads the same way and the scripts can find what
they need.

## The areas

| Slug | Area | Rule prefix | Covers | Sub-issue |
|---|---|---|---|---|
| `app-shell` | App shell | `SHL` | The top-level destinations and how the app moves between them; Settings; launch and the shared catalog load; layout rules every screen follows at both postures (hinge, occlusions, minimum width); diagnostics (pointing to `specs/contracts/diagnostics.md`); the user-data rules every store follows (identity, owner, timestamps, soft delete). | #120 |
| `recipes` | Recipe list and recipe screen | `REC` | The recipe list (tier groups, headers, cards, favorites filter, notes about the pantry); the recipe screen (lines, optional items, unit control, quantity control, favorite, match status, source line, columns and the hinge); selection; the recipe preferences store, including a choice that could not be saved. | #121 |
| `pantry` | Ingredients and pantry | `PAN` | The ingredient list (categories, rows, the grid and its fold decision); search and filters, including name normalisation; owned marks; the pantry store. | #122 |
| `matching` | Matching | `MAT` | The match engine: inputs, which lines are required, the three tiers, grouping and order, next bottles, properties, the match fixture format and `matchContractVersion`. | #123 |
| `catalog-format` | Catalog format | `CAT` | The bundled catalog document at its current version: ingredients, recipes, lines, measures, sources, identifiers, version handling, failure semantics and skip reporting; the build-time checks on the shipped catalog; where the shipped catalog comes from (the IBA data, the conversion script, the licence notices). | #124 |
| `drawings` | Drawings | `DRW` | The file both apps draw a drink's glass and garnish from: its source and copies, version, shapes, places and colors; an unreadable file; the check. | #277 |
| `units` | Units and measures | `UNT` | How an amount is shown and spoken: ml, oz and parts, rounding, the IBA measures, counts and their plurals, multiplying by the quantity, the unit fixture format and `unitContractVersion`. | #125 |
| `screenshots-and-ci` | Screenshots and CI | `SCI` | Screenshot scenarios and their file names, what gate 6 needs in practice, the iPhone Duo captures; the tests workflow, its path rules, the linked-issue check, lint, and what each `make verify-*` check guards. | #126 |

Where two areas touch, the rule lives in the area named in **Covers** and the other links to it.
A screen's copy, empty states and error states live with the screen, never with the data it
shows. A shared rule that only one screen uses today (the ingredient grid's fold decision) lives
with that screen; the general rule it applies (where a hinge is) lives in `app-shell`.

Adding, renaming, splitting or removing an area is an edit to this table and to the index
([README.md](./README.md)), made in the pull request that needs it. It is not a constitution change.

## Sections, in order

Every area spec has these sections, in this order. A section with nothing in it says so in one
line ("None.") rather than being left out, so a reader knows it was considered.

1. **Title and header.** `# <Area>`, then a header block:

   ```markdown
   **Area**: `<slug>` · **Rule prefix**: `<PFX>`
   **Covers**: <one sentence>
   **Last checked against the code**: <YYYY-MM-DD>, at <short commit>, on iOS and Android
   ```

   Then one paragraph: this document says what the app does now and is the source of truth
   (constitution, Principle I); the feature folders it names explain why a rule changed.

2. **`## Scope`**: what is in, and for each neighbouring topic, which area owns it (a relative
   link).

3. **`## Rules`**: the current rules, grouped under `###` topic headings. See "Writing a rule".

4. **`## Copy`** (areas with screens: `app-shell`, `recipes`, `pantry`). Every string a screen in
   the area shows or speaks, in the table shape `verify-copy` reads (see "Tables the scripts
   read"). Areas without screens write "None. This area has no screens."

5. **`## Contract versions`** (areas that own a versioned contract). The version lines, written
   exactly as the scripts match them, for example `**matchContractVersion**: 3`. Others write
   "None."

6. **`## Shared fixtures`**: each file under `specs/contracts/fixtures/` (or `screenshots/`) that
   asserts rules in this area, and which rules. A fixture listed in more than one area is fine.

7. **`## Differences from the code`**: where the code on either platform does something other
   than a rule says, found when the area was last checked. A table:

   ```markdown
   | Rule | What the rule says | iOS | Android | Found |
   |---|---|---|---|---|
   ```

   Each row says what each platform actually does, with the file. It never says which side is
   right: that is a decision for the owner, recorded here until it is made. If nothing differs,
   write "None found on <date>." and list what was compared in one sentence.

8. **`## Not built yet`**: open specs that will change this area when they are built, each with its
   folder or pull request and the rules it would touch. These are not current behaviour and no
   rule above may describe them.

9. **`## History`**: the features and pull requests that changed this area, newest first:

   ```markdown
   | Change | What it changed here | Record |
   |---|---|---|
   | 014 | Quantity control; two columns on a wide screen | [specs/014-recipe-quantity](../014-recipe-quantity/) |
   ```

## Writing a rule

- One rule per bullet, starting with its id in bold: `- **REC-012** …`. Ids are the area prefix, a
  hyphen and three digits. They are numbered in order of first appearance when the area is first
  written, and **never reused or renumbered**: a rule that is removed keeps its id in a
  `### Removed` list at the end of `## Rules` with the change that removed it, and a new rule takes
  the next unused number. Code comments and tests cite rules by id.
- A rule states behaviour a test can falsify (Principle I): who sees what, when, with which values.
  "MUST" is used where the feature specs used it; plain present tense ("The list shows …") is
  equally binding.
- It ends with the change that last altered it, in italics: `*(changed in 014)*` for a feature
  folder, or `*(changed in #60)*` for a pull request that had no feature folder. A rule that came
  from one feature and was never altered names that feature. Where the last change can't be told
  from the records, the writer names the most recent feature whose documents state the rule as
  written and says so in the area's pull request.
- A rule written as a table (a copy table, a skip-reporting table, a path-rule table) carries the
  tag once, in the line that introduces the table, and the table's rows keep the ids or keys they
  already had (`P1`, `F3`, a path rule's number).
- Rules describe behaviour, never pixels or chrome (Principle III). Platform differences that are
  intended (TCA reducer versus Circuit presenter, `NavigationStack` versus `TopAppBar`) are stated
  as such, once, where they matter.
- A rule is written once. Another area that needs it links to it by id
  (`[CAT-014](./catalog-format.md#rules)`) rather than restating it.
- Reasons are short. Where the reason is long, the rule links to the decision in the feature
  folder that made it.

## Tables the scripts read

The `make verify-*` scripts read these tables from the area specs (since #117), so their shapes
are fixed:

| Table | Area | Shape the script matches | Script |
|---|---|---|---|
| Screen copy | `app-shell`, `recipes`, `pantry` | Two-column rows whose second cell is one backticked string: `\| Element \| \`String\` \|`. A section to report rather than check is preceded by `<!-- verify-copy: not-yet-met -->`. Template strings use `<name>`, `<n>` and the other placeholders `verify-copy.py` lists. | `verify-copy.py` |
| Skip reporting | `catalog-format` | One table, all versions' rules merged, header exactly `\| Failure \| contributes to \`field\` \| Asserted by \|`, rows to the first blank line, each naming at least one backticked fixture file. | `verify-rule-coverage.py` |
| Pantry store expectations | `pantry` | Rows starting `\| P<n> \|`. | `verify-expectations.py` |
| Recipe preferences expectations | `recipes` | Rows starting `\| F<n> \|`, `\| U<n> \|`, `\| B<n> \|`. | `verify-expectations.py` |
| Match contract version | `matching` | `**matchContractVersion**: <n>` | `verify-match-coverage.py` |
| Unit contract version | `units` | `**unitContractVersion**: <n>` | `verify-unit-coverage.py` |
| CI path rules | `screenshots-and-ci` | The `**pathRulesVersion**: <n>` line. The numbered rule table (SCI-052) is for readers; the script holds the rules themselves. | `ci-changed-areas.py` |

`specs/contracts/expectations.md` (what each catalog fixture must produce, and the coverage each
platform owes) and `specs/contracts/diagnostics.md` (the diagnostic channels) already describe
current behaviour across areas and stay where they are. Areas link to them; the index lists them.

## What is not in an area spec

- Why a rule was chosen, beyond a clause. That stays in the feature folder that chose it.
- Plans, tasks, checklists and research.
- Behaviour an open spec proposes but nothing implements (see "Not built yet").
- Pixel sizes and visual design, except breakpoints and widths that a test asserts (the 280 minimum
  cell, the 600 two-column breakpoint).
