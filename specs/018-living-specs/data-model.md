# Data Model: Living Specs (018)

The "data" here is documents. The normative shape of an area spec is
[contracts/area-spec-format.md](./contracts/area-spec-format.md); this file names the entities and
how they relate.

## Area spec

One file, `specs/areas/<slug>.md`.

| Field | Meaning |
|---|---|
| slug | `app-shell`, `recipes`, `pantry`, `matching`, `catalog-format`, `units`, `screenshots-and-ci` |
| rule prefix | `SHL`, `REC`, `PAN`, `MAT`, `CAT`, `UNT`, `SCI` |
| covers | one sentence; the format contract's table is authoritative |
| last checked | date and commit at which every rule was compared with both platforms' code |
| rules | ordered list of Rule, grouped by topic |
| copy | copy tables (screen areas only) |
| contract versions | version lines (contract areas only) |
| shared fixtures | fixture file → rule ids |
| differences | Difference rows |
| not built yet | open spec → rules it would touch |
| history | Change rows, newest first |

## Rule

| Field | Meaning |
|---|---|
| id | prefix, hyphen, three digits; permanent; never reused |
| text | falsifiable statement of current behaviour |
| last change | feature number (`014`) or pull request (`#60`) |
| table | optional; machine-read tables keep their own row ids (`P1`, `F3`) |

A removed rule moves to the area's `### Removed` list with the change that removed it.

## Difference

| Field | Meaning |
|---|---|
| rule | id(s) |
| rule says | the rule's claim in brief |
| iOS, Android | what each does, with the file |
| found | date |

A Difference is resolved by a later change that fixes the code or changes the rule; that change
removes the row and tags the rule.

## Change

| Field | Meaning |
|---|---|
| change | feature number or pull request |
| what it changed | in this area |
| record | link to the feature folder or PR |

## Area index

`specs/areas/README.md`: one row per area (slug, covers, status written / not yet), and the shared
contracts that span areas (`specs/contracts/expectations.md`, `specs/contracts/diagnostics.md`,
`specs/contracts/fixtures/`, `specs/contracts/screenshots/scenarios.json`) and build inputs under
`specs/data/`.

## Feature folder (unchanged entity, new status)

`specs/NNN-name/`: the record of one change. After it merges, it is not kept up to date. It may be
corrected where the record is wrong, or annotated to point to what replaced it, as part 3 does with
a pointer line in `spec.md` and the contract stubs.

## Counts at 2026-12-26 (ead837c), after #117

| Area | Rules | Copy rows | Differences |
|---|---|---|---|
| app-shell | 53 | 2 | 5 |
| recipes | 66 | 58 | 2 |
| pantry | 65 | 22 (+2-row category table) | 8 |
| matching | 30 | 0 | 2 |
| catalog-format | 60 | 0 | 4 |
| units | 30 | 0 | 1 |
| screenshots-and-ci | 60 | 0 | 3 |
| **Total** | **364** | **82** | **25** |
