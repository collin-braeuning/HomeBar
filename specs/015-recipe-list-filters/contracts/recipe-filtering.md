# Contract: Recipe Filtering

**Status**: Proposed | **filterContractVersion**: 1 | **Spec**: [../spec.md](../spec.md) FR-003 to FR-010, FR-015, FR-020 |
**Data model**: [../data-model.md](../data-model.md) | **Builds on**:
[002 filtering.md](../../002-ingredient-pantry/contracts/filtering.md)

Every rule here MUST hold identically on **both** platforms. Parity is asserted by the fixture at the
end, not assumed from each platform's collection APIs. A platform passing some cases and not others
is a release blocker (Principle III).

## Normalisation

Exactly 002's five steps (trim, NFD, strip U+0300–U+036F, expand `ß`/`ẞ` to `ss`, root-locale
lowercase), through each platform's existing `normalizeIngredientName`. No second implementation.
Everything 002 says the sequence deliberately does not do (`ø`, `ł`, `æ`, the dotless `ı`) holds
here too.

## Uses

A recipe **uses** an ingredient when any of its lines names that ingredient's id, whether the line
is optional or not.

## Families

- An ingredient's **family key** is the normalised `family`, or the normalised `name` when it has
  no family ([catalog-family.md](./catalog-family.md)).
- The **spirit choices** are the distinct family keys of `spirit` ingredients that some loaded
  recipe uses, ordered by key (code-point order, as 002 orders normalised names). Each is shown
  with the trimmed `family` (or `name`) of the first ingredient, in catalog order, with that key.
- A recipe's **families** are the family keys of the `spirit` ingredients it uses. Non-spirit
  ingredients contribute none, whatever their `family`.

## Ingredient choices

Every ingredient some loaded recipe uses, in sections by category in this order: `spirit`,
`liqueur`, `mixer`, `juice`, `syrup`, `bitters`, `garnish`, `other`; within a section by normalised
name; empty sections left out. A choices query narrows each section to ingredients whose normalised
name contains the normalised query (002's matching); a query that normalises to empty narrows
nothing.

## Criteria and composition

| Criterion | Passes when | Imposes nothing when |
|---|---|---|
| Search text | The normalised text is contained in the recipe's normalised name, or in the normalised name of an ingredient it uses | It normalises to empty |
| Favorites only (008) | The recipe's id is in the favorites set | Off |
| Families | The recipe's families and the chosen keys share at least one key (**any**) | None chosen |
| Ingredients | The recipe uses **every** chosen ingredient | None chosen |

A recipe is listed when it passes **every** criterion (conjunction, as 002 FR-015). An empty set is
never "nothing matches".

**Filtering a family or ingredient that is not a current choice** (possible only through a scenario
or a test): it is applied as written. A family key no recipe has lists nothing.

## Order

Filtering removes and never reorders. Listed recipes keep 004's group order and within-group order;
before the pantry is read, catalog order.

## Emptiness

When the catalog is loaded and nothing is listed: `noFavorites` if favorites-only is on and no loaded
recipe is a favorite (favorites naming recipes the catalog lacks don't count), otherwise
`noMatches`. When something is listed, none.

## Active

Filters are **active** when favorites-only is on, or the search text normalises to non-empty, or any
family or ingredient is chosen. The narrowing line shows exactly when filters are active and the
catalog is loaded.

## Fixture

`specs/contracts/fixtures/recipe-filter-cases.json`, read by `ios/HomeBarTests/RecipeFilterTests.swift`
and `android/app/src/test/kotlin/com/homebar/catalog/RecipeFilterTest.kt`, one test per case id, and
gated by `scripts/verify-recipe-filter-coverage.py`, which also checks the fixture's
`filterContractVersion` equals this contract's. The file holds a catalog document (the format
version on `main` when it is written, with `family` fields), a `favorites` list used by cases that
set `favoritesOnly`, the expected derived choices, and the cases. Each case's `expectedNames` is
**in order**; the order is part of the assertion. Every suite runs once more with the process locale
forced to Turkish (`make ios-test-turkish`; a default-locale override in the Android test, as
`IngredientFilterTest.kt` does).

### The fixture catalog

Ingredients, in this order:

| Name | Category | `family` | Why it is here |
|---|---|---|---|
| `Bourbon` | spirit | `"Whiskey"` | Baseline; first spelling of the whiskey family |
| `Rye whiskey` | spirit | `" whiskey "` | Same family, different spelling: one choice, shown as `Whiskey` |
| `Islay Scotch` | spirit | `"Whiskey"` | Capital `I`: the Turkish-locale search case |
| `White rum` | spirit | `"Rum"` | |
| `Aged rum` | spirit | `"Rum"` | Two rums, one choice |
| `Gin` | spirit | absent | No family: its own, shown as `Gin` |
| `Absinthe` | spirit | `7` | Malformed: its own family, shown as `Absinthe`, and the ingredient still loads |
| `Cuban aguardiente` | spirit | `"Aguardiente"` | A family no code names (SC-003) |
| `Pisco` | spirit | `"Brandy"` | Used by no recipe: `Brandy` is not a choice |
| `Campari` | liqueur | `"Amaro"` | A non-spirit family: never a choice, never a recipe family |
| `Crème de Cassis` | liqueur | absent | Accented ingredient name |
| `Ginger beer` | mixer | absent | `gin` matches it as a substring |
| `Lime juice` | juice | absent | |
| `Simple syrup` | syrup | absent | |
| `Mint` | garnish | absent | Used on an optional line |

Recipes, in this order (`?` marks an optional line):

| Name | Lines |
|---|---|
| `Old Fashioned` | Bourbon, Simple syrup |
| `Sazerac` | Rye whiskey, Absinthe, Simple syrup |
| `Daiquiri` | White rum, Lime juice, Simple syrup |
| `Mojito` | White rum, Lime juice, Simple syrup, Mint |
| `Mai Tai` | Aged rum, Lime juice, Mint? |
| `Gimlet` | Gin, Lime juice, Simple syrup |
| `Negroni` | Gin, Campari |
| `Dark and Stormy` | Aged rum, Ginger beer, Lime juice |
| `Penicillin` | Islay Scotch, Simple syrup |
| `Canchánchara` | Cuban aguardiente, Lime juice |
| `Kir` | Crème de Cassis |

`favorites`: Daiquiri, Negroni, and one id the catalog doesn't contain.

### Expected choices

- **Spirit choices**: `Absinthe`, `Aguardiente`, `Gin`, `Rum`, `Whiskey` (keys `absinthe`,
  `aguardiente`, `gin`, `rum`, `whiskey`). Not `Brandy`, not `Amaro`.
- **Ingredient sections**: Spirit: Absinthe, Aged rum, Bourbon, Cuban aguardiente, Gin, Islay
  Scotch, Rye whiskey, White rum. Liqueur: Campari, Crème de Cassis. Mixer: Ginger beer. Juice:
  Lime juice. Syrup: Simple syrup. Garnish: Mint. (No Pisco; no Bitters or Other section.)
- **Ingredient choice queries**: `lime` → Lime juice; `RUM` → Aged rum, White rum; `creme` → Crème
  de Cassis; `zzz` → nothing; `   ` → every choice.

### Cases

Families are given by key. `—` means not set. Every case expects `active` true unless it says false.

| Case | Query | Fav. only | Families | Ingredients | Expected | Emptiness |
|---|---|---|---|---|---|---|
| `nothing-active` | — | — | — | — | All eleven, catalog order; `active` false | none |
| `whitespace-query` | `"   "` | — | — | — | All eleven; `active` false | none |
| `family-single` | — | — | rum | — | Daiquiri, Mojito, Mai Tai, Dark and Stormy | none |
| `family-merged-spelling` | — | — | whiskey | — | Old Fashioned, Sazerac, Penicillin | none |
| `family-any-of-two` | — | — | gin, rum | — | Daiquiri, Mojito, Mai Tai, Gimlet, Negroni, Dark and Stormy | none |
| `family-absent-is-own` | — | — | gin | — | Gimlet, Negroni | none |
| `family-malformed-is-own` | — | — | absinthe | — | Sazerac | none |
| `family-data-only` | — | — | aguardiente | — | Canchánchara | none |
| `family-non-spirit-ignored` | — | — | amaro | — | Empty | noMatches |
| `ingredient-single-optional-line` | — | — | — | Mint | Mojito, Mai Tai | none |
| `ingredient-all-of-two` | — | — | — | Simple syrup, Mint | Mojito | none |
| `ingredient-none-use-all` | — | — | — | Campari, Mint | Empty | noMatches |
| `search-name-prefix` | `daiq` | — | — | — | Daiquiri | none |
| `search-case` | `NEGRONI` | — | — | — | Negroni | none |
| `search-accent-in-name` | `canchanchara` | — | — | — | Canchánchara | none |
| `search-ingredient-name` | `campari` | — | — | — | Negroni | none |
| `search-accent-in-ingredient` | `crème` | — | — | — | Kir | none |
| `search-substring` | `gin` | — | — | — | Gimlet, Negroni, Dark and Stormy | none |
| `search-turkish-hazard` | `islay` | — | — | — | Penicillin | none |
| `favorites-only` | — | on | — | — | Daiquiri, Negroni | none |
| `favorites-and-family` | — | on | rum | — | Daiquiri | none |
| `favorites-none-of-family` | — | on | whiskey | — | Empty | noMatches |
| `every-kind` | `mai` | — | rum | Lime juice | Mai Tai | none |
| `no-favorites-at-all` | — | on (favorites `[]`) | rum | — | Empty | noFavorites |
| `only-unknown-favorites` | — | on (favorites: the unknown id only) | — | — | Empty | noFavorites |

The last two cases override `favorites` for that case only (`favoritesOverride`), as 002's fixture
overrides its pantry.

Group order is not in this fixture: the cases are run over the ungrouped list (catalog order). The
narrowing inside 004's groups is asserted by state-layer tests on each platform (tasks T019, T020),
which reuse 004's grouping code and therefore its order.
