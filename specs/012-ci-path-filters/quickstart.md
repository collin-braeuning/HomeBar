# Quickstart: Run Only the Tests a Change Needs (012)

Nothing here needs a Mac or the PC.

## In the cloud or on any machine (Python 3)

1. `make verify-ci-paths`: every case in `contracts/path-cases.json` passes.
2. Try a path by hand:

   ```bash
   printf 'android/app/build.gradle.kts\n' | python3 -I scripts/ci-changed-areas.py
   # ios=false
   # android=true
   # lint=true
   ```

3. The changes a branch makes against `main`, as CI would see them:

   ```bash
   git diff --name-only --no-renames origin/main...HEAD | python3 -I scripts/ci-changed-areas.py
   ```

## On GitHub (the owner, when he next looks at a pull request)

The implementation pull request edits `tests.yml`, so it runs every job (rule 7). The first pull
request after it merges that changes only specs or docs should show `iOS state-layer tests` and
`Android state-layer tests` as skipped and still be mergeable. An Android-only pull request should
show iOS skipped and Android run.
