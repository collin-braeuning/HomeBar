# Working in HomeBar

HomeBar is two native apps, Swift/SwiftUI with TCA on iOS and Kotlin/Compose with Circuit on
Android, built from one specification. Read these before changing anything:

1. **[The constitution](.specify/memory/constitution.md).** It governs every decision, including
   what an agent may change without being asked.
2. **[The area specs](specs/areas/README.md).** How the app behaves now, one document per area,
   each rule with a permanent id. They are the source of truth for current behaviour. Start with
   the area your change touches.
3. **The feature folders** (`specs/NNN-name/`) only when you need to know why a rule is as it is.
   They are records of one change each and are not kept up to date after the feature merges: if a
   rule is wrong, fix the area spec. Correct a merged folder only where its record is wrong, and
   never rewrite its decisions to match later behaviour.

## When you change behaviour

- Specify it with the Spec Kit commands in `.claude/skills/` (`speckit-specify`, `-clarify`,
  `-plan`, `-tasks`, `-analyze`, `-implement`). A feature gets its own folder under `specs/`.
- In the same pull request, update every area spec the change affects: edit the rules, end each
  changed rule with `*(changed in NNN)*`, add a History row, and remove any "Differences from the
  code" row you resolve (merge gate 4).
- Recording what your feature's own spec decided is part of implementing it. Changing any other
  rule in a spec, a contract or the constitution needs an explicit instruction (Agent conduct).
- If a spec is ambiguous, stop and ask rather than choosing an interpretation.
- Cite rules in code comments by id (`// REC-047`), not by feature folder.

## Checks

`make help` lists every target. `make test` runs the `make verify-*` contract checks and both
platforms' state-layer tests; `make lint` runs SwiftLint and ktlint. Which machine runs which step
(cloud, the Mac for iOS, the Windows PC for Android) is in the `dev-machines` skill.
