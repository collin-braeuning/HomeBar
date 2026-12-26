# Contract: Path Rules for the Tests Workflow (012)

**pathRulesVersion**: 1

Which jobs in `.github/workflows/tests.yml` a pull request or a push to `main` runs, decided from
the files it changes (spec FR-001 to FR-003, FR-006). The executable form is `scripts/ci-changed-areas.py`; the recorded cases are
[path-cases.json](./path-cases.json). If this table and the script disagree, the table is right and
the script is the bug.

This is a CI contract, not an app contract, so it lives in this feature folder rather than under
`specs/contracts/` and the constitution's `schemaVersion` rule doesn't apply. Bump
`pathRulesVersion` here and in `path-cases.json` together when a rule changes.

## Input

One path per line, relative to the repository root, as `git diff --name-only --no-renames` prints
them. Empty lines are ignored. Paths are compared case-sensitively.

## Output

Three lines, in this order, each `true` or `false`, in the `key=value` form `$GITHUB_OUTPUT` takes:

```text
ios=<bool>
android=<bool>
lint=<bool>
```

Each value is `true` when at least one changed file marks that area. With no files, all three are
`false`.

## Rules

Each file is matched against the rules in order and takes the first rule that matches. "`X/`" matches
a path that starts with `X/` (a whole folder name, so `iosx/a` is not under `ios/`). A name without a
slash matches that exact path at the root.

| # | Path | ios | android | lint | Why |
|---|---|---|---|---|---|
| 1 | `specs/contracts/` | yes | yes | no | Both test suites read the shared fixtures and scenarios here at test time. |
| 2 | `ios/` | yes | no | yes | iOS app, tests, project and catalog copy. |
| 3 | `android/` | no | yes | yes | Android app, tests, Gradle files, `.editorconfig` and catalog copy. |
| 4 | `.swiftlint.yml` | no | no | yes | Read only by SwiftLint. |
| 5 | `scripts/ci-changed-areas.py` | yes | yes | yes | The rules themselves: a change to them runs everything once. |
| 6 | `docs/`, `specs/` (anything not matched by rule 1), `.specify/`, `.claude/`, `scripts/`, `.githooks/`, `Brewfile`, `.gitignore`, `.github/workflows/linked-issue.yml`, `.github/actionlint.yaml`, and any root file ending in `.md` | no | no | no | Docs, specs, the constitution, agent skills, local tooling and the verify scripts. Catalog parity, which always runs, covers the verify scripts. |
| 7 | anything else | yes | yes | yes | Fail-safe. Includes `Makefile`, `.github/workflows/tests.yml`, `.gitattributes`, any other workflow, and any new top-level path. |

## The workflow around the rules

- A push to `main` follows the same rules, for the files that differ between `main` before the push
  and after it. Merging a stack is one push, so all of its pull requests count (FR-006).
- If the rules can't be applied (a pull request's checkout has no merge commit, git fails, or the script fails),
  every job runs (FR-007).
- Catalog parity and linked issue are never filtered by path (FR-005).
- A draft pull request skips catalog parity, lint, iOS and Android whatever it changes. They run when
  it is marked ready for review. Linked issue still runs, and pushes to `main` are unaffected.
- A platform job that the rules skip still reports under its own name as skipped (FR-004).
