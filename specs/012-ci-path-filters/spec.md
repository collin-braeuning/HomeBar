# Feature Specification: Run Only the Tests a Change Needs

> **Record of feature 012.** How the app behaves now is in the [area specs](../areas/README.md);
> this folder explains why this change was made. (Pointer added by 018, #117.)

**Feature Branch**: `012-ci-path-filters`

**Created**: 2026-12-25

**Status**: Built; T010 (what GitHub shows) is checked after merge

**Input**: GitHub issue #61, written by the owner: "Only run tests when a relevant folder changes. If
a PR modifies iOS code only to fix a bug there is no need to run android code. This might help with
the 15 minute timeouts for the iOS runner for constitution / android bug fixes."

The "person" in this spec is whoever opens or merges a pull request: today, the owner and the agents
working for them.

## Clarifications

### Session 2026-12-25

Nobody was available to answer, so the agent took the recommended answer each time (the agreed
overnight rule). ★ marks calls about what the checks promise or what is in scope; they are listed for
review in [decisions.md](./decisions.md). The rest are implementation calls, each with its reason there.

**Run 1**

- Q: What counts as "changed" for a pull request? → A: The files the pull request changes compared
  with the current tip of its base branch, which is exactly the merge GitHub tests. Deleted files and
  both sides of a rename count. A6. FR-001.
- Q: What runs on a push to `main`? → A: The same path rules as a pull request, applied to
  everything the push added. Changed 2026-12-26 by the owner (O4); it was "everything, every time"
  (A1). FR-006.
- Q: How does a skipped platform job show on a pull request, given that `main` requires
  `iOS state-layer tests` and `Android state-layer tests`? → A: ★ As "skipped", under the same check
  name, which GitHub counts as passing. No ruleset change is needed. A2. FR-004.
- Q: Which paths run which platform? → A: ★ The table in
  [contracts/path-rules.md](./contracts/path-rules.md): `ios/` runs iOS, `android/` runs Android,
  `specs/contracts/` (the shared fixtures both test suites read) runs both, and docs, feature specs,
  `.specify/` (the constitution), `.claude/`, `scripts/` and the like run neither. A3. FR-002, FR-003.
- Q: What runs for a path the table doesn't name? → A: ★ Both platforms. A new kind of file costs one
  full run; a forgotten one can't skip tests. A4. FR-003.

**Run 2**

- Q: What happens if working out the changed files fails? → A: Both platforms run, and the failure
  is visible on the run. A7. FR-007.
- Q: Does the lint job follow the same rule? → A: ★ Yes: it runs when iOS or Android code or the
  SwiftLint config changes, or for anything that runs everything (`Makefile`, the workflow, unknown
  paths). It is skipped for docs-only and `specs/contracts/`-only changes. It is not a
  required check. A5. FR-005.
- Q: Is the catalog parity job filtered? → A: No. It runs on every pull request: it takes seconds on
  Linux, and it is where the path rules are tested. A8. FR-005.
- Q: Does this change the iOS runner, its image or its timeout? → A: ★ No. Those belong to #46. This
  feature stops the iOS job from running for changes that can't affect it; it doesn't diagnose the
  15-minute waits themselves. A9. Out of Scope.
- Q: Is there a way to force a full run on a pull request? → A: ★ Not in this feature. Editing
  `.github/workflows/tests.yml` or `Makefile` runs everything, and `make test` runs
  everything locally. A10. Out of Scope.

**Run 3** found nothing material left. Two questions were considered and settled as edge cases rather
than asked: a stacked pull request retargeted to `main` (Edge Cases), and an empty diff (Edge Cases).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - A pull request runs only the platform it touches (Priority: P1)

The owner opens a pull request that fixes an Android bug, or amends the constitution, or adds a spec.
The iOS job doesn't run, so the pull request isn't held up by the iOS runner, and it can still merge
because every required check reports.

**Why this priority**: It is the issue: iOS runs, and their waits, on changes that can't affect iOS.

**Independent Test**: Open a pull request that changes only a file under `android/`; the iOS check
shows as skipped, the Android check runs, and the pull request is mergeable once Android passes.

**Acceptance Scenarios**:

1. **Given** a pull request that changes only files under `android/`, **When** its checks run,
   **Then** the Android job runs, the iOS job is skipped, and the pull request can merge once the
   checks that ran have passed.
2. **Given** a pull request that changes only files under `ios/`, **When** its checks run, **Then**
   the iOS job runs and the Android job is skipped.
3. **Given** a pull request that changes only `.specify/memory/constitution.md`, or only files in a
   feature folder such as `specs/012-ci-path-filters/`, **When** its checks run, **Then** neither
   platform job runs, catalog parity and linked issue run, and the pull request can merge once those pass.
4. **Given** a pull request that changes only screenshots under `docs/screenshots/`, **When** its checks
   run, **Then** neither platform job runs.

---

### User Story 2 - Shared changes still test both platforms (Priority: P1)

A change that either platform's tests depend on runs both, so skipping never hides a break.

**Why this priority**: Without it, User Story 1 trades waiting for missed failures.

**Independent Test**: Open a pull request that changes only a file under `specs/contracts/fixtures/`;
both platform jobs run.

**Acceptance Scenarios**:

1. **Given** a pull request that changes a file under `specs/contracts/`, **When** its checks run,
   **Then** both platform jobs run.
2. **Given** a pull request that changes `Makefile` or `.github/workflows/tests.yml`, **When** its
   checks run, **Then** both platform jobs and lint run.
3. **Given** a pull request that changes a file in a place the path rules don't name, **When** its
   checks run, **Then** both platform jobs and lint run.
4. **Given** a pull request that changes files under both `ios/` and `docs/`, **When** its checks run,
   **Then** the iOS job runs and the Android job is skipped.
5. **Given** a push to `main` that changes only files under `android/`, **When** its checks run,
   **Then** the Android job runs and the iOS job is skipped.
6. **Given** a stack merged to `main` in one push, where only a lower pull request changes `ios/`,
   **When** its checks run, **Then** the iOS job runs.

---

### User Story 3 - A broken check can't wave a pull request through (Priority: P2)

If the step that works out what changed fails, the platform jobs run instead of being skipped.

**Why this priority**: A skipped job counts as passing, so a failure that skipped everything would
let untested code merge. It is rare, so it ranks below the two stories above.

**Independent Test**: Make the classification step fail on a test branch (for example, exit 1 at
its start); both platform jobs run.

**Acceptance Scenarios**:

1. **Given** the classification step fails, **When** the workflow continues, **Then** both platform
   jobs and lint run, and the failed step shows on the run.
2. **Given** a pull request that changes the path rules' script, **When** its checks run, **Then**
   both platform jobs and lint run.
3. **Given** a change to the path rules that breaks one of the recorded cases, **When** catalog parity
   runs, **Then** it fails and names the case.

### Edge Cases

- **Empty diff** (the pull request's changes are already on its base branch): neither platform job
  runs. There is nothing to test.
- **Stacked pull request**: compared with its own base branch, which is what it would merge into.
  When its base merges and it is retargeted to `main`, the ruleset's "up to date with `main`" rule
  makes the branch take `main` in before it can merge. That push runs the checks again against
  `main`.
- **Pull request with merge conflicts**: GitHub runs no `pull_request` workflow until the conflict is
  fixed, as today.
- **Pull request from a fork**: same rules as any other pull request. Nothing about forks changes.
- **A file moved from `ios/` to `android/`**: both sides of the move count, so both platforms run.
- **A file whose path only starts like a folder** (for example `iosx/` or `specs/contracts-old/`): it
  is not that folder. Matching is by whole folder name.
- **Concurrent pushes**: a newer push to the same pull request still cancels the older run, as today.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: For a pull request, the checks MUST decide what to run from the files that pull request
  changes compared with the current tip of its base branch, counting added, modified and deleted
  files and both paths of a rename.
- **FR-002**: The iOS job MUST run only when the path rules mark iOS as affected;
  the Android job, likewise for Android.
- **FR-003**: The path rules MUST be those in [contracts/path-rules.md](./contracts/path-rules.md).
  A file no rule names MUST mark both platforms and lint as affected.
- **FR-004**: A platform job that doesn't run MUST still report under its existing check name
  (`iOS state-layer tests`, `Android state-layer tests`) with a result GitHub counts as passing, so
  that `main`'s ruleset needs no change.
- **FR-005**: Catalog parity MUST run on every pull request and push. Lint MUST run when the path
  rules mark lint as affected.
- **FR-006**: A push to `main` MUST follow the same path rules, for the files that differ between
  `main` before the push and after it, however many merges the push holds.
- **FR-007**: If the changed files can't be worked out, or an area has no answer, every job that
  depends on it MUST run.
- **FR-008**: The path rules MUST be checked against the recorded cases in
  [contracts/path-cases.json](./contracts/path-cases.json) on every pull request, and a broken case
  MUST fail the run and name the case.
- **FR-009**: Nothing outside `.github/workflows/tests.yml`, `Makefile`, the path rules' script and
  its cases, and the README's CI line may change. Job names, the runner image and existing steps stay
  as they are.

### Key Entities

- **Affected areas**: three yes/no answers worked out once per run, `ios`, `android` and `lint`,
  from the changed files. They exist only for the run.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A pull request that changes only Android code, docs, specs outside `specs/contracts/`, or
  the constitution starts no iOS job, in 100% of such pull requests where the changed files could be
  worked out (FR-007).
- **SC-002**: Every case in `contracts/path-cases.json` gives its recorded answer.
- **SC-003**: Every pull request that passes its checks is mergeable without a ruleset change: no
  required check is left waiting.
- **SC-004**: Every push to `main` runs catalog parity and exactly the jobs the path rules mark for
  everything it added, where the changed files could be worked out (FR-007).

## Assumptions

- `main`'s ruleset (read 2026-12-25) requires `Catalog parity`, `iOS state-layer tests`,
  `Android state-layer tests` and `Linked issue`, with "require branches to be up to date" on. Lint is
  not required.
- GitHub reports a job skipped by its own `if:` condition as a skipped check with the job's name, and
  counts it as passing for required checks. A workflow skipped by a `paths:` filter reports nothing,
  which would leave a required check waiting forever; that is why the filter is not used.
- A pull request must be up to date with `main` before it merges, so its own checks tested what lands
  on `main`, and a platform it doesn't touch is unchanged since it was last tested.
- Both platforms' test suites read `specs/contracts/` at test time (`ios/HomeBarTests/FixtureLoader.swift`,
  `android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`). No other folder outside `ios/`
  and `android/` is read by either suite.

## Dependencies

- None in behaviour. It is built on top of the IBA catalog stack (PR #105), which adds a step to
  catalog parity in the same workflow file.

## Out of Scope

- The iOS runner, its image and its timeout (#46). The cost: when the iOS job does run, it can still
  wait for the hosted runner as it does today.
- A label or manual trigger that forces a full run on a pull request.
- Splitting lint into separate iOS and Android jobs, or filtering steps inside a job.
- Changing `main`'s ruleset.
- Caching or speeding up the jobs themselves.
