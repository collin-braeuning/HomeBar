# Research: Living Specs (018)

## R1 — Which areas

Supports ★ A1.

The issue suggested six: recipe list and recipe screen; ingredients and pantry; matching; catalog
format with valid measures; units and measures; screenshots and CI. Mapping every current contract
and every built feature's requirements onto them left these with no home:

| Rules | Where they are today |
|---|---|
| The two destinations and their names | 002 `copy.md`, 001 spec |
| Loading the catalog once and sharing it | 002 `catalog-loading.md`, 006 (whole feature) |
| Where a hinge is, occlusions, posture is not device identity, the 280 minimum | 002 `layout.md`, used by 014's columns as well as 002's grid |
| Identity, owner, `updatedAt`, soft delete for every store | the constitution, 002 data-model, 008 data-model |
| Diagnostics channels | `specs/contracts/diagnostics.md` |

Putting them in `recipes` or `pantry` would make one screen's area the home of rules the other screen
follows, which is the scattering #114 is meant to end. A seventh area, `app-shell`, holds exactly
these. Splitting `recipes` into list and screen was considered and rejected: the two share the
preferences store, the favorite, the match status copy and the shared catalog states, and a reader
asking about either needs both.

Units stayed separate from catalog format, as the issue suggested: which combinations are *valid* in
the document is `catalog-format`; how one is *shown* is `units`. 010's `measures-iba.md` mixed both,
which is how it came to repeat 008's display rules at an older version.

## R2 — Folder

Supports ★ A2.

| Option | For | Against |
|---|---|---|
| `specs/areas/` (taken) | Reads as what it is; sits beside feature folders; under 012's rule 6, so editing prose starts only the verify job. | The word "areas" is also used by `ci-changed-areas.py` for platforms; the script's name is internal and the index says so. |
| `specs/contracts/areas/` | Principle III's sentence about contracts would stay literally true. | Rule 1 would start both test suites for every prose edit; most area rules (screens, copy, CI) aren't contracts. |
| `docs/specs/` | Away from Spec Kit folders. | Splits "specs" across two roots; Spec Kit commands and the constitution look under `specs/`. |

## R3 — Rule ids and tags

Supports A3, A4.

Comments in 34 Swift and Kotlin files name feature folders today ("002 contracts/layout.md, 'The fold
decision'"), and every later feature that moves the rule leaves them wrong. A permanent id survives
any number of changes to the rule's text or its last-change tag, and is greppable. Three digits per
area covers the largest area (66 rules) with room. Ids are never renumbered because a renumbered id
silently points old comments at a different rule.

The tag says the *last* change, as the issue asks. A rule's full history is `git log -S` on its id,
and the History table lists every change that touched the area.

## R4 — Machine-read tables

Supports A5.

What each script reads today, found by reading the scripts:

| Script | Reads | Match |
|---|---|---|
| `verify-copy.py` | 5 `copy.md` files | two-column rows with one backticked string; a `not-yet-met` marker defers a section to the next `##` |
| `verify-rule-coverage.py` | 4 format contracts | the first table whose header is `Failure / contributes to field / Asserted by` in each file |
| `verify-expectations.py` | 002 `pantry.md`, 008 `recipe-preferences.md`, `specs/contracts/expectations.md` | `P<n>`, `F<n>`/`U<n>`/`B<n>` row ids; fixture headings |
| `verify-match-coverage.py` | 004 `match-engine.md` | `**matchContractVersion**: <n>` |
| `verify-unit-coverage.py` | 008 `units.md` | `**unitContractVersion**: <n>` |
| `ci-changed-areas.py` | 012 `path-rules.md`, `path-cases.json` | `**pathRulesVersion**: <n>`; the rules themselves are in the script |

So the area specs carry the same shapes, and part 3 changes paths plus two small things:
`verify-rule-coverage` reads one merged table instead of four, and `verify-copy` reads only the
`## Copy` section of each area, because an area spec has many other tables and a two-column table
with a backticked value elsewhere would otherwise be taken for copy.

The drafts were checked against the old files by script: all 78 copy strings present (3 added that
the screens show and no old table listed); 14 `P` rows and 22 `F`/`U`/`B` rows identical in order;
the merged skip table names every fixture the four old tables named, plus two more.

## R5 — Constitution version and content

Supports ★ A6, ★ A7, ★ A8, ★ A12.

The versioning policy: MAJOR removes or redefines a principle incompatibly; MINOR adds one or
materially expands guidance; PATCH clarifies. 4.1.0 adds obligations (area specs, gate 4) and moves
where the source of truth is written, without removing any. Feature specs still must describe the
built behaviour at merge; they just stop being where current rules are read afterwards. That is an
expansion, not a loosening, so MINOR. The 3.0.0 and 4.0.0 notes set the precedent that loosening a
NON-NEGOTIABLE principle is MAJOR; this tightens one.

Principle I's "An AI agent MUST NOT edit a spec as a side effect of implementing it" would, read
literally, forbid what the new gate 4 requires of every feature PR. The amendment states the line:
recording what the feature's own spec decided is implementation; deciding a new area rule needs an
instruction.

013's proposed wording (013 decisions A3) fixed a sentence that was already loose: format contracts
have lived in feature folders since 002, and the bundled dataset lives in the app resources, not under
`specs/contracts/`. With area specs it can be made exact.

The *Contract changes* paragraph is read three ways today: the constitution says any change under
`specs/contracts/` bumps `schemaVersion`; 005 says adding a scenario doesn't (its F1, open); 013
deleted a file without a bump (its A2, E2); 010 and 014 bumped `unitContractVersion` for added cases
only. Saying that each contract's area states what bumps it, with a floor (a changed result or a
changed decoded shape), matches all four practices and lets this feature move text without bumps.

## R6 — Where agents are told

Supports ★ A9, A10.

The repository has no `CLAUDE.md` or `AGENTS.md`. Claude Code loads `CLAUDE.md` and follows `@path`
imports; Codex, Cursor and other agents read `AGENTS.md`. One file with the text and one import keeps
a single source. The text is short: read the constitution and `specs/areas/README.md` first; feature
folders explain why; update the area specs your change affects, tagging each rule; use the Spec Kit
commands in `.claude/skills/`; machine roles are in the `dev-machines` skill.

The plan template's Constitution Check is where every feature already meets gate 4; adding "Area
specs this changes" there makes the obligation visible at plan time rather than at review.

## R7 — Build inputs in feature folders

Supports A19, A20.

Two feature folders hold files that later changes will edit: 010's `data/` (read by
`convert-iba-catalog.py` and `verify-conversion`; a refresh against the IBA's list is already
planned) and 012's `path-cases.json` (read by `ci-changed-areas.py --self-test`; every path-rule
change adds cases). Under the amended Principle I feature folders are not kept up to date, so both move.

`specs/contracts/` was rejected: rule 1 says both suites read files there at test time, which these
aren't, and every edit would start both suites for nothing. `specs/data/` falls under rule 6 (the
verify job, which always runs, covers both readers). The verify job is what reads them, so nothing
loses coverage.

012's rule 1 still starts both suites for every change under `specs/contracts/`, which is where the
fixtures and scenarios the platform tests read stay. Area specs are read only by the verify scripts.
So the path rules need no change.

## R8 — Related open work

Supports A14.

| Item | Touches | Note added |
|---|---|---|
| #7 (PR #24, 001 two panes) | `recipes`, `app-shell` (the recipe list ignores the hinge today, SHL-025) | yes |
| #22 (PR #26, 007) | `pantry` | yes |
| #14 (PRs #18, #27, 003) | `recipes`, `pantry` | yes |
| #62 (PR #95, 015) | `recipes`, `pantry`, `catalog-format` (a new ingredient field) | yes |
| #63 (PR #92, 016) | `app-shell` (owner identity), every store | yes |
| #64 (PR #93, 017) | `recipes`, `units`, `matching` | yes |
| #12 (audit 001 and 002) | `recipes`, `pantry`, `app-shell` record every difference found | yes |
| #96 (either-or ingredients) | `catalog-format`, `matching` | in the areas' "Not built yet" |
