# Contract: Match Engine

**matchContractVersion**: 2

Version 2 (008, `specs/008-recipe-options/research.md` R5) removed version 1's `policy` input: a
line is optional when the catalog marks it, not when its category and measure suggest it.

The algorithm both platforms implement. It is normative: where this document and an
implementation disagree, the implementation is wrong. The shared fixture
`specs/contracts/fixtures/match/match-cases.json` is its executable form, and both platforms
MUST reproduce every case exactly, order included (constitution Principles III and V).

Changing anything below that alters a fixture result is a contract change: bump
`matchContractVersion`, update the fixture, and update both engines in the same milestone. The
three tier boundaries are additionally constitutional and cannot change without an amendment.

## Inputs

- `catalog`: the decoded catalog (ingredients and recipes, skipped entries already removed),
  with recipes in catalog order.
- `owned`: a set of ingredient ids. May contain ids the catalog does not know. Ids compare
  case-insensitively, as 002's catalog-format-v2 *Identifier comparison* requires: an
  implementation that holds ids as strings canonicalises `owned` to lower case (root locale)
  before any comparison.

## Definitions

- `norm(name)`: 002 `filtering.md` normalisation (`normalizeIngredientName`).
- `nameKey(id)`: `(norm(name of id), id)`. Ids compare as their canonical lowercase string.
- `optional(line)`: `line.optional`, the flag in 008's `catalog-format-v3.md`. Category, amount and
  unit never decide it.
- `acceptable(line)`: `{ line.ingredientId }`. (A later substitution feature widens this set;
  nothing else changes.)
- `satisfied(line)`: `acceptable(line) ∩ owned ≠ ∅`.

## Per recipe

```
required(r)        = distinct { l.ingredientId | l in r.lines, !optional(l) }
missing(r)         = sort_by_nameKey { id in required(r) | the line(s) for id are not satisfied }
optionalMissing(r) = sort_by_nameKey (distinct { l.ingredientId | l in r.lines, optional(l),
                                                 !satisfied(l) } − required(r))
tier(r)            = ready       if |missing(r)| = 0
                     missingOne  if |missing(r)| = 1
                     unavailable otherwise
```

## Grouping and order

```
group(r) = ready   if |missing| = 0
           oneAway if |missing| = 1
           twoAway if |missing| = 2
           notYet  otherwise

unlockScore(r) = |{ s in recipes : 0 < |missing(s)| and missing(s) ⊆ missing(r) }|   (r ≥ 1 for non-ready r)
```

- `ready`, `notYet`: catalog order.
- `oneAway`, `twoAway`: sort by `unlockScore` descending, then by the list
  `[norm(name) for id in missing(r)]` ascending, compared element by element as ordinary string
  comparison of the normalised names (code point order, never a locale collator), then by catalog
  index ascending.
- `unlockScore` is reported for `oneAway` and `twoAway` results and is 0 elsewhere.

## Next bottles

```
candidates = { x in ⋃ required(r) : x ∉ owned }
readyUnlocks(x)  = |{ r : missing(r) = [x] }|
recipesCloser(x) = |{ r : x ∈ missing(r) }|
nextBottles = top 3 of { x in candidates : readyUnlocks(x) ≥ 1 }
              sorted by readyUnlocks desc, recipesCloser desc, nameKey asc
```

## Output

`MatchOutcome { ready, oneAway, twoAway, notYet: [MatchResult], nextBottles: [NextBottle] }` as
defined in `data-model.md`, ordered as above. Callers MUST NOT re-sort.

## Properties every implementation has

- Pure: same inputs, same output; no I/O; no clock.
- Owned ids outside the catalog, or required by no recipe, change nothing.
- An owned id that differs from a catalog id only in letter case is that catalog id
  (`owned-ids-compare-case-insensitively`).
- Every decoded recipe appears in exactly one group.
- Changing a line's `optional` flag changes only whether that line counts as required.
- An ingredient on both a required and an optional line of one recipe is required.

## Fixture format

```json
{
  "matchContractVersion": 2,
  "catalog": { "ingredients": [...], "recipes": [...] },     // catalog-format-v3 line shapes
  "cases": [
    {
      "id": "kebab-case-unique",
      "description": "what this case proves",
      "owned": ["<ingredient id>", ...],
      "expected": {
        "ready":   [{ "recipe": "<name>", "tier": "ready", "missing": [], "optionalMissing": [...] }],
        "oneAway": [{ "recipe": "<name>", "tier": "missingOne", "missing": ["<name>"], "optionalMissing": [...], "unlockScore": 2 }],
        "twoAway": [...],
        "notYet":  [...],
        "nextBottles": [{ "ingredient": "<name>", "readyUnlocks": 2, "recipesCloser": 2 }]
      }
    }
  ]
}
```

Recipe and ingredient names are unique within the fixture catalog, so expected values use names
for readability. Each platform's test resolves names to ids before comparing.
