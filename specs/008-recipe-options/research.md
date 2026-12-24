# Research: Recipe Options — Optional Items, Units and Favorites (008)

Each entry records a decision, the evidence behind it, and what was rejected. Decision ids
(A1, A2…) refer to [decisions.md](./decisions.md).

## R1 — What the shipped catalog's measures actually are

**Measured** over `ios/HomeBar/Resources/catalog.json` (identical to the Android copy, `make
verify-catalog`), 24 recipes, 99 lines:

| Shape | Lines | Example | v3 encoding |
|---|---|---|---|
| `<n> ml` | 71 | `60 ml` | `"amount": 60, "unit": "ml"` |
| `<n> dashes` | 3 | `2 dashes` | `"amount": 2, "unit": "dash"` |
| bare `<n>` | 4 | `1` (cube), `8` (leaves) | `"amount": 1` |
| no measure | 21 | garnishes, rim, rinse, float | neither key |

Every amount is a positive integer. The ml amounts are 10, 15, 20, 22, 25, 30, 40, 45, 50, 60,
90, 100, 120 and 150: UK-style 25 ml and 50 ml steps, plus 22 ml (¾ oz) in the two equal-parts
drinks. Every recipe has at least one ml line.

**Decision**: replace the free-text `measure` with a structured `amount` and `unit` (A14), whole
numbers only (A15). **Rejected**: keeping `measure` and parsing it on each platform. A parser per
platform is exactly the kind of parity hazard 002's filtering contract had to pin by
measurement, and the format can remove it outright because every shipped value already fits.
**Rejected**: decimal amounts. Nothing needs them today, and integers are what make R3's
arithmetic exact. Reopen if a recipe needs a half measure (½ barspoon); the change would be a
`schemaVersion` bump to allow a fixed set of fractions, not arbitrary decimals.

## R2 — Which lines are optional after this feature

004 R1 listed every line whose ingredient is a garnish or whose measure is absent. Under 004's
rule 17 are optional. This feature marks those 17, plus the two rims (A7):

| Recipe | Line | 004 | 008 |
|---|---|---|---|
| Old Fashioned, Negroni, Cosmopolitan, Boulevardier | Orange (peel) | optional | optional |
| Martini, Sazerac | Lemon (peel) | optional | optional |
| French 75 | Lemon (twist) | optional | optional |
| Daiquiri, Gimlet | Lime (wheel) | optional | optional |
| Moscow Mule, Gin and Tonic, Dark and Stormy | Lime (wedge) | optional | optional |
| Aperol Spritz | Orange (slice) | optional | optional |
| Manhattan | Cocktail cherry | optional | optional |
| Espresso Martini | Coffee beans | optional | optional |
| Penicillin | Candied ginger | optional | optional |
| Mai Tai | Mint (sprig) | optional | optional |
| Mojito | Mint (leaves), 8 | required | required |
| **Margarita** | **Salt (rim)** | required | **optional** |
| **Sidecar** | **Sugar (rim)** | required | **optional** |
| Sazerac | Absinthe (rinse) | required | required |
| Penicillin | Islay Scotch (float) | required | required |

19 optional lines of 99. The rinse and the float stay required: each defines its drink (a
Sazerac without the rinse is a different drink), and nobody asked otherwise.

**Consequence for matching**: with the shipped catalog, only the Margarita and the Sidecar can
change group. A person without salt who owns tequila, triple sec and lime juice moves from One
away to Ready. No other recipe's result changes. A scripted comparison of 004's engine against
the new rule over the shipped catalog, for every pantry that lacks exactly one ingredient, is task T021's check.

## R3 — Conversion arithmetic both platforms can agree on exactly

**Problem**: "round to the nearest quarter ounce" read naively is a parity hazard twice over.
Floating point: 25 ÷ 30 × 4 is 3.333…, harmless, but a tie computed in floating point can land
on either side. Rounding mode: Swift's `rounded()` rounds half away from zero, Kotlin's
`kotlin.math.round` rounds half to even, and `Math.round` rounds half up. For 2.5 the three give
3, 2 and 3.

**Decision**: the contract states each rounding as integer arithmetic on whole millilitres,
which has one answer in every language (A3, A5, FR-009):

```
quarterOunces(ml)    = max(1, (ml × 8 + 30) div 60)      // round_half_up(ml × 4 / 30), min ¼ oz
halfParts(ml, base)  = (ml × 4 + base) div (2 × base)    // round_half_up(ml × 2 / base)
```

`div` is integer division of non-negative numbers, the same in Swift (`/` on `Int`) and Kotlin
(`/` on `Int`). Proof of the first: `round_half_up(x) = floor(x + ½)`, and
`ml × 4 / 30 + ½ = (ml × 8 + 30) / 60`. The second the same way with `ml × 2 / base + ½ =
(ml × 4 + base) / (2 × base)`.

**Ties**: an ounce tie needs `ml × 4 / 30` to end in exactly .5, so `ml = 15 × (2k + 1) / 4`,
which is never a whole number. Ounce ties cannot occur with integer amounts. Parts ties can: the
Daiquiri's 25 ml over a 20 ml base is exactly 2.5 half-parts, which rounds up to `1½ parts`.
The fixture pins it (`parts-tie-rounds-up`).

**Rejected**: exact ounces (29.5735 ml). 50 ml becomes 1.69 oz, which rounds to `1¾ oz` either
way; the difference shows only at larger amounts (150 ml is 5 oz at 30 and 5.07 at 29.57,
rounding to 5 either way). The bar convention costs nothing visible on this catalog and reads
as bartenders write. **Rejected**: rounding to eighths. `⅞ oz` and `⅜ oz` are real jigger marks
but rare in recipes, and 25 ml → `⅞ oz` would make the Daiquiri read unlike any printed recipe
(`¾ oz`).

**Whole catalog in oz and parts** (computed with the formulas above):

| Recipe | ml | oz | parts |
|---|---|---|---|
| Old Fashioned | 60 | 2 | 1 |
| Negroni | 30 / 30 / 30 | 1 / 1 / 1 | 1 / 1 / 1 |
| Daiquiri | 60 / 25 / 20 | 2 / ¾ / ¾ | 3 / 1½ / 1 |
| Manhattan | 60 / 30 | 2 / 1 | 2 / 1 |
| Martini | 60 / 10 | 2 / ¼ | 6 / 1 |
| Margarita | 50 / 25 / 25 | 1¾ / ¾ / ¾ | 2 / 1 / 1 |
| Whiskey Sour | 60 / 25 / 20 | 2 / ¾ / ¾ | 3 / 1½ / 1 |
| Moscow Mule | 50 / 15 / 120 | 1¾ / ½ / 4 | 3½ / 1 / 8 |
| Mojito | 50 / 25 / 15 / 60 | 1¾ / ¾ / ½ / 2 | 3½ / 1½ / 1 / 4 |
| Cosmopolitan | 40 / 15 / 30 / 15 | 1¼ / ½ / 1 / ½ | 2½ / 1 / 2 / 1 |
| Gin and Tonic | 50 / 150 | 1¾ / 5 | 1 / 3 |
| Sazerac | 60 | 2 | 1 |
| Aperol Spritz | 90 / 60 / 30 | 3 / 2 / 1 | 3 / 2 / 1 |
| Dark and Stormy | 60 / 100 | 2 / 3¼ | 1 / 1½ |
| Tom Collins | 50 / 25 / 15 / 60 | 1¾ / ¾ / ½ / 2 | 3½ / 1½ / 1 / 4 |
| Boulevardier | 45 / 30 / 30 | 1½ / 1 / 1 | 1½ / 1 / 1 |
| Paper Plane | 22 × 4 | ¾ × 4 | 1 × 4 |
| Gimlet | 60 / 20 / 15 | 2 / ¾ / ½ | 4 / 1½ / 1 |
| Espresso Martini | 50 / 25 / 30 | 1¾ / ¾ / 1 | 2 / 1 / 1 |
| Last Word | 22 × 4 | ¾ × 4 | 1 × 4 |
| Penicillin | 60 / 25 / 20 | 2 / ¾ / ¾ | 3 / 1½ / 1 |
| Mai Tai | 60 / 15 / 15 / 25 | 2 / ½ / ½ / ¾ | 4 / 1 / 1 / 1½ |
| Sidecar | 50 / 20 / 20 | 1¾ / ¾ / ¾ | 2½ / 1 / 1 |
| French 75 | 30 / 15 / 10 / 60 | 1 / ½ / ¼ / 2 | 3 / 1½ / 1 / 6 |

Two readings worth Collin's eye, both consequences of A5 rather than defects: the Espresso
Martini's 25 / 30 ml both read `1 part` (30 ÷ 25 = 1.2), and the Dark and Stormy reads `1` and
`1½` parts. Both are faithful to the rule; a different rule (parts from the rounded ounces) was
tried and gives `8 : 3 : 3` for the Daiquiri, which is less readable. Recorded as A5.

## R4 — Where the chosen unit and favorites are stored

**Decision**: one new store per platform, separate from the pantry, holding two record types
(A22, A23):

- **Favorite record**: set membership, exactly like a pantry record. Unfavoriting soft-deletes
  it and re-favoriting revives the same row, so 002's transition table (P2–P6) carries over
  unchanged and a later sync merges favorites the way it merges the pantry.
- **Recipe unit record**: a value per recipe, last write wins. It carries the four Principle IV
  fields; its soft-delete marker stays null in this feature and is there for sync and a future
  "reset to default".

**Rejected: one record holding both** (the issue's first suggestion). A favorite is membership
and a unit is a value. On one row, unfavoriting a recipe set to oz either soft-deletes the row
(losing the unit) or doesn't (so `deletedAt` no longer means "not a favorite"). Two records keep
both meanings plain.

**Rejected: adding the tables to the pantry store**. The pantry store is at schema version 1
with a P9 round-trip test that exists to catch a missing migration. Adding entities to it is a
schema change that needs a migration and touches a store with real data. A new store starts at
its own version 1, so no existing data is migrated and the constitution's "every schema change
MUST ship with a versioned, tested migration" is met trivially: the change is a new schema, not
a changed one. The new store declares itself at version 1 from its first commit (002 R9), so its
own first change will have a version to migrate from.

**Mechanism** (each platform's existing pattern, nothing new):

- iOS: SwiftData models `FavoriteRecord` and `RecipeUnitRecord` in `RecipePreferencesSchemaV1`
  with an empty `SchemaMigrationPlan`, in their own `ModelContainer` and store file
  (`RecipePreferences.store`), behind a `RecipePreferencesClient` dependency whose surface is
  plain values only (002 R4). Owner from `OwnerIdentityClient`.
- Android: Room `RecipePreferencesDatabase` (version 1, file `recipe-preferences.db`) with
  `FavoriteEntity`, `RecipeUnitEntity` and one DAO, behind a `RecipePreferencesRepository`
  interface; a `FallbackRecipePreferencesRepository` mirroring `FallbackPantryRepository` for
  the open-failure path. Owner from `OwnerIdentity`. Built once in `HomeBarApplication` and
  passed through `HomeBarGraph`.

## R5 — Optional flag versus the 004 policy

**Decision**: remove `MatchPolicy.garnishesOptional` and its constant on both platforms (A16).
`isOptional(line)` becomes `line.optional`, still in one place per platform (`MatchPolicy` keeps
the function so the engine and the detail label keep asking the same place, the reason 004 gave
it a home). The match contract's `policy` input is removed and `matchContractVersion` goes to 2.

**Fixture rework** (13 cases today): the fixture catalog moves to v3 shapes (`"measure": "1 oz"`
becomes `"amount": 30, "unit": "ml"`, garnish lines gain `"optional": true` where 004's rule made
them optional). The two `strict-policy-*` cases can't be expressed by a policy any more; they
are rewritten as catalog data, a fixture recipe whose garnish line is unmarked, and renamed
`unmarked-garnish-blocks` and `unmarked-garnish-owned-is-ready`. They prove the same thing (an
unmarked garnish blocks). Two cases are added: `marked-line-with-measure-is-optional` and
`same-ingredient-optional-and-required-is-required`. With the rewritten pair they pin that the
flag, and nothing about category or measure, decides, and that a required line wins over an
optional line for the same ingredient (004 FR-005). The cases' `garnishesOptional` key is removed. Final count
15 (13 kept or rewritten, 2 added).

**Rejected**: keeping `garnishesOptional` as a fallback when a line has no flag. Two sources of
truth for one question is what the issue set out to remove, and the catalog is bundled, so
every line can carry its answer.

## R6 — Where the unit control and favorite controls go

**Recipe detail, unit**: a three-segment control under the ingredient heading, above the lines it
changes. iOS `Picker` with `.segmented` style; Android Material 3
`SingleChoiceSegmentedButtonRow`. Labels `ml`, `oz`, `parts`; the control's accessible name is
`Units` (copy contract). It appears only when the recipe has an ml line (A18).

**Recipe detail, favorite**: a heart button in the navigation bar (iOS `.toolbar`, Android
`TopAppBar` action), filled when a favorite. Material's `Icons.Filled.Favorite` and
`Icons.Outlined.FavoriteBorder` are in the core icon set already on the classpath; iOS uses SF
Symbols `heart` / `heart.fill`. No new dependency.

**Recipe list row, favorite**: a trailing heart button on each row. On both
platforms the row is a card that is one button and replaces its children with one spoken
description (iOS `.accessibilityElement(children: .ignore)`, Android `clearAndSetSemantics`), so a
heart inside it could not be reached by a screen reader. The heart is drawn on the card but laid
over it in code, as a second button beside the card button, with its own tap target and label. Each heart is at least 44 × 44 pt / 48 × 48 dp.

**Recipe list, filter**: a toggle button in the list's toolbar (iOS) / top app bar (Android),
labelled `Favorites`, selected state announced. When on, the list is narrowed in state, not in
the view (Principle II).

**Overlap with PR #18** (003, platform-native recipe card): if 003's card has merged when US3 is
built, the heart goes on that card; if not, on today's. The task
says both; the state and tests are the same either way.

## R7 — How the favorites filter narrows 004's groups

The engine is unchanged and still computes groups over every recipe (A20, FR-018). The state
layer narrows each group to recipes in the favorites set when the filter is on, keeping 004's
order, and hides empty groups (004 FR-012). Next-bottle suggestions are computed over the whole
catalog either way. Before the pantry is read (004 FR-015, ungrouped list), the filter narrows
the ungrouped list the same way.

Selection: when the filter removes the selected recipe from the list (the filter turned on, or
the recipe unfavorited with the filter on), the selection clears only if the detail is
beside the list (A21, O7). On a phone the detail is a screen of its own: iOS keeps it open through
the selection, so clearing would close it under the person, while Android's would stay, and the
platforms would differ. Neither platform has a "selection leaves the list" rule today, and side by
side arrives with PR #24, so that half is built when #24 is on the branch.

## R8 — Versioning and the constitution

| Thing changed | Rule | Version |
|---|---|---|
| Catalog document | Contract changes bump `schemaVersion` | 2 → 3 |
| Match engine contract and fixture | 004: a result-changing contract change bumps `matchContractVersion` | 1 → 2 |
| Unit conversion | New contract and fixture under `specs/contracts/fixtures/units/` | `unitContractVersion` 1 |
| Diagnostics | New channel "Recipe preferences store failed" in `specs/contracts/diagnostics.md` | none; unversioned prose, as 006 A8 |
| Screenshot scenarios | New keys to seed favorites and units (R10); 005's rule makes a new key a bump | 2 → 3 |
| Local stores | New store at its own schema version 1; pantry store untouched | none migrated |
| Constitution | "every ingredient present" → "every required ingredient present" | separate amendment PR (A2), PATCH or MINOR per its versioning rule |

No migration of the bundled catalog: it ships inside the binary and is never migrated at
runtime (Principle IV), and v3 is refused by an old binary only because an old binary never
sees it.

**`specs/contracts/recipes.schema.json`** still describes catalog v1 (`"const": 1`) and was not
updated by 002, which wrote v2 as prose in its own contracts. This feature follows 002's
precedent (v3 as prose in `contracts/catalog-format-v3.md`) and leaves the stale schema alone,
noted in decisions.md as something to tidy separately (A30).

## R9 — Merge order with in-flight work

| PR | Relation | Expected conflict |
|---|---|---|
| #31 `004-match-ui` | Merged to `main` | None |
| #54 `52-lint-setup` | Base of this branch | None; merge `main` in once it merges |
| #18 / #27 `003-ui-components` | Recipe card | The row's favorite control (R6) |
| #24 `001-us3-two-pane` | Two-pane at both postures | Selection-clearing on filter (R7) touches the same selection code |
| #26 `007` | Pantry store notice | `specs/contracts/diagnostics.md` and `HomeBarGraph` both gain entries |
| Constitution amendment (A2) | Wording only | None; must merge before this feature's code |

## R10 — Screenshots (merge gate 6)

Screens touched: recipe detail (unit control, heart, rim lines now `(Optional)`), recipe list
(row hearts, filter control, favorites-only view, empty favorites note). New scenarios in
`scenarios.json`: `recipe-detail-oz` (Daiquiri in oz), `recipe-detail-parts` (Daiquiri in parts),
`recipe-list-favorites` (two favorites, filter on), `recipe-list-favorites-empty`. Existing
recipe screenshots are re-rendered because every row gains a heart. Three new optional scenario
keys, valid only with `destination: recipes`, move `scenarios.json` to version 3:

| Key | Type | Default | Meaning |
|---|---|---|---|
| `favorites` | array of recipe uuids | `[]` | Favorites in an in-memory preferences store |
| `units` | object, recipe uuid to `ml`, `oz` or `parts` | `{}` | Remembered units in that store |
| `favoritesOnly` | boolean | `false` | The favorites filter's starting state |

A recipe id the loaded catalog lacks fails the check, as `openRecipe` does. Rendering needs the Mac
(iOS) and the PC (Android).
