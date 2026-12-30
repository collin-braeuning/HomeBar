# Area specs

How HomeBar behaves **now**, one document per area of the app. These are the source of truth for
current behaviour (constitution, Principle I). The numbered feature folders beside this one are
the record of one change each: why it was made, its plan, tasks and decisions. Read an area to learn
what the app does; read a feature folder to learn why.

## The areas

| Area | Covers | Status |
|---|---|---|
| [App shell](./app-shell.md) (`SHL`) | The two destinations and moving between them; launch and the shared catalog load; layout rules every screen follows at both postures; diagnostics; the rules every user-data store follows. | Written; checked against the code 2026-12-26 |
| [Recipe list and recipe screen](./recipes.md) (`REC`) | Tier groups, cards and the favorites filter; the recipe screen's lines, unit and quantity controls, favorite, match status, source line and columns; selection; the recipe preferences store. | Written; checked against the code 2026-12-26 |
| [Ingredients and pantry](./pantry.md) (`PAN`) | The ingredient list and its grid at both postures; search, filters and name normalisation; owned marks; the pantry store. | Written; checked against the code 2026-12-26 |
| [Matching](./matching.md) (`MAT`) | The match engine: required lines, the three tiers, order, next bottles, `matchContractVersion`. | Written; checked against the code 2026-12-26 |
| [Catalog format](./catalog-format.md) (`CAT`) | The bundled catalog document, its version, failure semantics and skip reporting; the build-time checks; where the shipped catalog comes from. | Written; checked against the code 2026-12-26 |
| [Drawings](./drawings.md) (`DRW`) | The file both apps draw a drink's glass and garnish from, its version, shapes, places and colors; what happens when it can't be read; `make verify-drawings`. | Written; checked against the Android code 2026-12-30, and iOS but for the garnishes |
| [Units and measures](./units.md) (`UNT`) | How an amount is shown and spoken: ml, oz, parts, the IBA measures, plurals, quantity, `unitContractVersion`. | Written; checked against the code 2026-12-26 |
| [Screenshots and CI](./screenshots-and-ci.md) (`SCI`) | Screenshot scenarios and gate 6 in practice; the tests workflow, path rules, linked-issue check, lint and every `make verify-*` check. | Written; checked against the code 2026-12-26 |

Until an area is written, the feature folders stay authoritative for it (constitution, Principle I).

## Shared contracts that span areas

These already describe current behaviour and stay where they are. Areas link to them.

- [`specs/contracts/expectations.md`](../contracts/expectations.md): what each catalog fixture must
  produce on both platforms, and the coverage each platform owes.
- [`specs/contracts/diagnostics.md`](../contracts/diagnostics.md): the diagnostic channels, their
  privacy, and their delivery.
- [`specs/contracts/fixtures/`](../contracts/fixtures/): the shared fixtures both test suites read.
- [`specs/contracts/screenshots/scenarios.json`](../contracts/screenshots/scenarios.json): the
  screenshot scenarios.

## Reading a rule

Each rule has a permanent id (`REC-012`) and ends with the change that last altered it:
`*(changed in 014)*` names a feature folder, `*(changed in #60)*` a pull request with no folder.
Ids are never reused; a removed rule stays listed under its area's "Removed". Code comments cite
rules by id. Each area also lists where the code differs from a rule ("Differences from the code"),
for the owner to decide, and which open specs would change it ("Not built yet").

The shape every area follows is
[writing-an-area.md](./writing-an-area.md).

## Changing an area

A feature's pull request updates every area its change affects (merge gate 4): it edits the rules,
tags each changed rule with the feature, adds a History row, and removes any Differences row it
resolves. Recording what the feature's own spec decided needs no further instruction; changing a
rule the feature didn't decide does (constitution, Principle I and Agent conduct).

Adding, splitting or renaming an area is an edit to this table and to the one in
[writing-an-area.md](./writing-an-area.md),
made in the pull request that needs it.
