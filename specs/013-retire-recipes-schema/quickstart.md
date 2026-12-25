# Quickstart: verify 013

Run from the repository root after the change is built.

```sh
test ! -e specs/contracts/recipes.schema.json && echo "schema gone"
git grep -n recipes.schema    # only 001 plan/tasks, 008 research/decisions, 012 decisions and specs/013-* may match
git diff --stat origin/014-recipe-quantity -- ios/HomeBar/Resources android/app/src/main/assets specs/contracts/fixtures   # empty
make verify-catalog verify-references verify-expectations verify-match-coverage \
     verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios
make lint-android             # PC, or the CI lint job: the KDoc line in Recipe.kt
```

Expected: every check passes exactly as on `main`. No app test result changes, because no app code
changes; `make android-test` and `make ios-test` are optional confirmation, not required.
