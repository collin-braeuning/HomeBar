# Research: Match Tiers & the "Almost Make" List

Decisions behind `plan.md`, each with what was rejected and why.

## R1 — Which lines are optional

**Decision (008, 2026-12-23)**: a line is optional exactly when the catalog marks it `optional`.
This is the per-line flag rejected below for its timing; 002 has since merged, so the format change
no longer collides with it. The rest of this section is the original decision, kept as history.

**Original decision (2026-12-18)**: behind one policy value, `garnishesOptional` (default `true`),
a line is optional exactly when its ingredient's category is `garnish` **and** the line has no
measure.

**Evidence** (the shipped catalog, 24 recipes, every line whose ingredient is a garnish or whose
measure is absent):

| Recipe | Line | Category | Measure | Optional under the rule |
|---|---|---|---|---|
| Old Fashioned, Negroni, Cosmopolitan, Boulevardier | Orange (peel) | garnish | none | yes |
| Martini, Sazerac | Lemon (peel) | garnish | none | yes |
| French 75 | Lemon (twist) | garnish | none | yes |
| Daiquiri, Gimlet | Lime (wheel) | garnish | none | yes |
| Moscow Mule, Gin and Tonic, Dark and Stormy | Lime (wedge) | garnish | none | yes |
| Aperol Spritz | Orange (slice) | garnish | none | yes |
| Manhattan | Cocktail cherry | garnish | none | yes |
| Espresso Martini | Coffee beans | garnish | none | yes |
| Penicillin | Candied ginger | garnish | none | yes |
| Mai Tai | Mint (sprig) | garnish | none | yes |
| **Mojito** | **Mint (leaves)** | garnish | **8** | **no** |
| Margarita | Salt (rim) | other | none | no |
| Sidecar | Sugar (rim) | syrup | none | no |
| Sazerac | Absinthe (rinse) | spirit | none | no |
| Penicillin | Islay Scotch (float) | spirit | none | no |

**Rejected**:

- *Category alone* ("garnish-category lines are optional"). Makes a Mojito ready without mint.
  Mint is a garnish-category ingredient because it garnishes the Mai Tai; in the Mojito it is the
  drink.
- *A per-line `optional` flag in the catalog.* The most precise option, and the right one if the
  owner wants rims optional or the Mojito mint rule to be explicit. Rejected for now because it
  is a catalog format bump (v3) touching both decoders, the schema and every fixture, which
  collides with the catalog work still in flight on 002. The rule above produces the same answer
  as a hand-authored flag for every shipped line except the two rims.
- *Absent measure alone.* Would make the absinthe rinse and the Islay float optional, which
  changes the drink.

**Consequence noted for the owner**: rims stay required. A Margarita without salt is one away.

**Decided**: Collin, 2026-12-18 — "Garnish being optional makes sense."

## R2 — Two away without a fourth tier

**Decision**: The engine returns the three contract tiers. Grouping splits `unavailable` by
missing count into Two away (2) and Not yet (3+). Decided by the owner on 2026-12-18 ("No
amendment needed for the 2 away bit").

**Why this is not a silent reinterpretation**: the constitution fixes tier boundaries and
requires the missing-one result to name what is missing. It does not forbid naming what is
missing for an unavailable result, and the engine already knows. Grouping is presentation.

## R3 — How to rank near misses

**Decision**: unlock score = the number of non-ready recipes whose missing set is a subset of
this recipe's missing set. Ties: missing names, then catalog order.

**Why a subset count**: it answers "if I bought exactly what this drink is missing, how many
drinks would I finish?" — the question the owner asked. For a one-away drink it equals the
number of drinks the single bottle finishes. For a two-away drink it credits the pair together.

**Rejected**:

- *Sum of per-ingredient unlock counts.* Gives a two-away pair zero when neither bottle alone
  finishes anything, even if together they finish three drinks.
- *Catalog order.* Deterministic but useless as advice.
- *Popularity or user ratings.* No data, and not offline-derivable.

**Ties by name before catalog order** so that drinks missing the same bottle sit together.

## R4 — No caching

**Decision**: recompute everything on every change.

At 24 recipes the pairwise score is under 600 subset checks. Caching would add state that can be
stale, which Principle II exists to prevent. SC-002 gives a budget; revisit only if a catalog
grows by an order of magnitude.

## R5 — Where the fixture lives, and who checks it

**Decision**: `specs/contracts/fixtures/match/match-cases.json`, checked by a new
`scripts/verify-match-coverage.py`, added to `make test`.

`verify-expectations.py` reads every top-level `*.json` in `specs/contracts/fixtures/` as a
catalog document and demands a catalog state-layer test for it. A subdirectory keeps the match
fixture out of that net without adding a second exclusion. The new gate mirrors the old one's
deliberate crudeness: every case id must appear in both engine suites.

The fixture carries its own small catalog (14 ingredients, 8 recipes) so it does not change when
the shipped catalog does. Expected values are written as names for review; names are unique in
that catalog.

## R6 — The owned set before it has been read

**Decision**: the state holds the owned set as optional. `nil` means not yet read; the list then
shows recipes ungrouped. A failed first read keeps it `nil` and sets a notice. A later failure
keeps the last owned set, so the groups stay, and sets the out-of-date notice.

**Rejected**: starting from an empty set. It would show every drink as Not yet for a frame and
announce that to screen-reader users, then reshuffle.

## R7 — Next bottle

**Decision**: candidates are unowned required ingredients that finish at least one drink on
their own. Rank: drinks finished, then drinks brought closer, then name. Cap three.

Requiring at least one finished drink keeps the list honest: a bottle that only brings drinks
"closer" is not a reason to buy it. The cap keeps the surface glanceable.
