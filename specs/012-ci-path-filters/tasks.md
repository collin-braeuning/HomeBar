# Tasks: Run Only the Tests a Change Needs

**Input**: Design documents from `specs/012-ci-path-filters/`

**Tests**: The recorded path cases are the tests (FR-008). No app code changes, so Principle V's
state-layer tests don't apply.

`[cloud]` tasks need only git and Python 3. Nothing in this feature needs the Mac or the PC. The
verification on GitHub (T010) is the owner looking at pull requests, not an agent polling checks.

## Phase 1: The rules (blocks everything else)

- [x] T001 [cloud] Create `scripts/ci-changed-areas.py` per plan.md "Design": stdin paths → `ios=`,
  `android=`, `lint=` lines; rules 1 to 7 of `specs/012-ci-path-filters/contracts/path-rules.md`;
  `--self-test` against `specs/012-ci-path-filters/contracts/path-cases.json`, including the
  `pathRulesVersion` check (FR-001, FR-003, FR-008). Make it executable, like the other scripts.
- [x] T002 [cloud] Add `verify-ci-paths` to `Makefile` (target, `.PHONY`, `test` prerequisites), then
  run `make verify-ci-paths` and the three commands in `quickstart.md`; all 35 cases pass (SC-002).

## Phase 2: User Story 1 - A pull request runs only the platform it touches (P1)

**Goal**: platform jobs skip, and still report, when their area isn't touched.

**Independent test**: an Android-only pull request shows `iOS state-layer tests` as skipped and is mergeable.

- [x] T003 [US1] [cloud] In `.github/workflows/tests.yml`, add the `changes` job exactly as in plan.md
  "Design" (checkout `fetch-depth: 2`, `persist-credentials: false`; `shell: bash`; a push
  diffs against `github.event.before`, and a non-merge-commit pull request prints all `true`; `core.quotePath=false` on the diff) (FR-001, FR-006, FR-007).
- [x] T004 [US1] [cloud] In `.github/workflows/tests.yml`, add `needs: changes` and the `if:` from
  plan.md to `ios`, `android` and `lint`. Leave `name:`, `runs-on`, steps and caches untouched
  (FR-002, FR-004, FR-005, FR-009).

## Phase 3: User Story 2 - Shared changes still test both platforms (P1)

**Goal**: contracts, the Makefile, the workflow and unknown paths run everything.

- [x] T005 [US2] [cloud] Confirm the cases `shared-fixture`, `makefile`, `tests-workflow`,
  `unknown-top-level`, `ios-plus-docs` and `rules-script` pass under `make verify-ci-paths`; they carry US2's
  acceptance scenarios 1 to 4 and US3 scenario 2. US2 scenarios 5 and 6 (push to `main`) are the first branch of T003's step (T011).

## Phase 4: User Story 3 - A broken check can't wave a pull request through (P2)

- [x] T006 [US3] [cloud] In `.github/workflows/tests.yml`, add the step "Verify the CI path rules
  against their recorded cases" (`make verify-ci-paths`) as the last step of `catalog-parity`
  (FR-008). Confirm the `if:` expressions from T004 start with `!cancelled() &&` and test
  `needs.changes.result != 'success'` first, then `!= 'false'`, so an empty output runs the job
  (FR-007, research R5).

## Phase 5: Polish

- [x] T007 [cloud] Extend the header comment of `.github/workflows/tests.yml`: the checks `main`
  requires, why there is no `paths:` filter, that a skipped job counts as passing, and a pointer to
  `specs/012-ci-path-filters/contracts/path-rules.md`. Check that `catalog-parity` still has no
  `needs` (FR-005).
- [x] T008 [P] [cloud] Add the one sentence to `README.md` "Build and test" (plan.md "Design", FR-009).
- [X] T009 [cloud] Bring this spec to "as built" (merge gate 4): set **Status** in `spec.md`, and
  record in `decisions.md` anything the implementation changed. The implementation goes as commits
  on `012-ci-path-filters`, the branch of this spec's PR, which already says `Closes #61`.
- [ ] T010 [cloud] After merge, the owner checks the first spec-only or docs-only pull request (both
  platform checks show as skipped and it can merge; SC-001, SC-003) and a push run on
  `main` (it ran only what the merged files touch; SC-004). Agents don't poll for this.
- [x] T011 [cloud] Apply the path rules to pushes to `main` too (O4, FR-006): diff against
  `github.event.before`, not `HEAD^1`, and run the step's script on a real stack merge, a single
  merge and an unknown earlier commit.

## Dependencies

T001 → T002 → T003 → T004 → T005, T006 → T007 → T009 → (merge) → T010. T011 was added in review and follows T003. T008 touches only
`README.md` and can be done at any point. The whole feature is one pull request.
