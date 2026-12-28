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

- Specify it with the Spec Kit skills (`speckit-*` in `.claude/skills/`), one at a time, reviewing
  each result: specify → clarify → plan → checklist (optional) → tasks → analyze → implement →
  converge. Analyze is required before implementing anything that touches both platforms
  (constitution, *Flow*). If converge adds tasks, implement and converge again.
- A feature gets its own folder under `specs/`. The skills work on the folder named in
  `.specify/feature.json`, not the current branch, so check it before running one.
- Each skill has its own instructions. Don't fetch the Spec Kit website for the flow.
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

## Working in batches

Every round of fix, test, screenshot, push and review costs usage, however small the fix. Spend one
round on a group of fixes, not one each.

- **What to fix now**: a bug, a broken rule, or anything later pull requests build on. Fix it in the
  pull request it belongs to, together with the other review comments on it.
- **What to collect**: cosmetic changes and preferences. Add them to one open follow-up issue per
  area, saying what is wrong, where, and what was decided, so nobody has to investigate it again.
- **Tests**: while working on a small fix, run only the tests it affects. CI runs the full suite
  once the batch is pushed.
- **Screenshots**: retake them once, at the end of the batch and before the pull request is marked
  ready (merge gate 6, SCI-001). Open only the images that should have changed.
- **Review**: review a pull request once, when both platforms are done, and send all the comments
  together.
- **Handovers**: a follow-up says only what is new. Don't ask for files already read in that
  session to be read again, and don't clear a session between related tasks.

## Stacked pull requests

GitHub won't merge a stack when a branch lacks commits from the one below it. Never push a lower
branch on its own: commit there, then run `make stack-sync`, which updates every branch above it and
pushes them together (SCI-062). Run it too after inserting a pull request or changing a base on
GitHub. It also pushes any unpushed commits on the stack's branches, and pull requests that aren't
drafts run their checks again, so sync before marking them ready. Without `make`, run
`python3 -I scripts/stack.py sync`.
