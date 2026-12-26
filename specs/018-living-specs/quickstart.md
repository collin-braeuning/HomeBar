# Quickstart: Checking Living Specs (018)

## Part 1: the constitution (#115)

1. Read `.specify/memory/constitution.md`'s Sync Impact Report for 4.1.0.
2. Check: Principle I names `specs/areas/`; gate 4 names area specs; *Contract changes* says what
   bumps a version; the footer says 4.1.0.

## Part 2: the areas (#119 to #126)

For each area PR:

1. Open `specs/areas/README.md`; the area is listed as written.
2. Open the area; its sections follow `specs/018-living-specs/contracts/area-spec-format.md`
   (`specs/areas/writing-an-area.md` once #117 is merged).
3. Pick three rules at random and find the code that implements each on both platforms.
4. Read "Differences from the code": each row is a decision for Collin.

Script check that nothing was dropped (run from the repo root on the last area PR):

```bash
python3 -I - <<'PY'
import re
ROW = re.compile(r"^\|[^|]+\|\s*`([^`]+)`\s*\|\s*$", re.M)
old = ["specs/002-ingredient-pantry/contracts/copy.md", "specs/004-match-tiers/contracts/copy.md",
       "specs/008-recipe-options/contracts/copy.md", "specs/009-recipe-source/contracts/copy.md",
       "specs/014-recipe-quantity/contracts/copy.md"]
new = ["specs/areas/app-shell.md", "specs/areas/recipes.md", "specs/areas/pantry.md"]
o = {s for f in old for s in ROW.findall(open(f).read())}
n = {s for f in new for s in ROW.findall(open(f).read())}
print("missing:", sorted(o - n))
PY
```

## Part 3: scripts and comments (#117)

```bash
make verify-catalog verify-conversion verify-references verify-expectations \
     verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy \
     verify-screenshot-scenarios verify-ci-paths
grep -rnE "specs/0[0-9]{2}-" scripts Makefile .github ios android   # expect no pointers to rules

# Citations without a path: expect no output
git grep -nE '(^|[^0-9A-Za-z#.-])0(0[1-9]|1[0-4]) (FR-|US[0-9]|U[0-9]|A[0-9]|`|contracts|spec|research|decision|data-model)' \
  -- scripts Makefile .github ios android | grep -vE 'why:|[A-Z]{3}-[0-9]{3}'
```

Each check is broken once on purpose in the PR description's table (FR-020). Platform suites need
running only for lint: comment edits can't change behaviour, but SwiftLint and ktlint check line
length.
