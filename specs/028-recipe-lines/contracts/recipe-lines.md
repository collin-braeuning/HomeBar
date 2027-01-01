# Contract: Recipe Lines in Catalog Format 10

What both apps must do alike. When each pull request is built, these rules move into the area specs, which are then
the source of truth.

## The document

```json
{ "id": "…", "name": "Water", "category": "other", "alwaysOwned": true }

{
  "ingredientId": "<Blackstrap rum>",
  "brand": "Example",
  "alternatives": [ { "ingredientId": "<Dark rum>", "brand": "Goslings" } ],
  "amount": 45, "unit": "ml", "preparation": "…", "optional": true
}

{ "ingredientId": "<Cracked ice>", "amount": 170, "unit": "g" }
```

| Key | Rule | Fault path |
|---|---|---|
| `alwaysOwned` (ingredient) | Only a JSON `true` means always owned. Anything else means no, and is never a fault, as for `optional` (CAT-041) | none |
| `alternatives` (line) | Absent, `null` or an empty list means none. Otherwise a list | `ingredients[<n>].alternatives` when not a list |
| An alternative | An object | `ingredients[<n>].alternatives[<m>]` |
| Its `ingredientId` | As the line's own (CAT-035), and not the line's own ingredient or an earlier alternative, even one with a fault | `ingredients[<n>].alternatives[<m>].ingredientId` |
| `brand` (line, alternative) | Absent or `null` means none. Otherwise a non-blank string, kept as written | `ingredients[<n>].brand`, `ingredients[<n>].alternatives[<m>].brand` |
| `unit: "g"` | `amount` required, whole. It never converts | as `dash` |

- A line's **choices** are its own ingredient, then its alternatives in order.
- An alternative that names a skipped ingredient skips the recipe (CAT-015).
- A decoder reads a line's first 2 entries in `alternatives` and ignores the rest, faults included. The recipe loads.
  Each line cut short gives one report: the recipe's position and id, the path `ingredients[<n>].alternatives`, and a
  reason with how many there were. It is apart from the skips, and isn't given for a recipe that is skipped. The shared
  catalog load logs it as an error, on a channel of its own (*Alternatives dropped*).
- The number is one constant in each app and `MAX_ALTERNATIVES` in `scripts/verify-references.py`.
  `make verify-references` refuses a shipped line with more, and fails when the three numbers differ.
- `make verify-references` also refuses a shipped `alwaysOwned` that isn't `true`, a color on an always-owned
  ingredient, and any other ingredient without one.

## Matching (contract version 3 with choices, 4 with always-owned ingredients)

1. A line is **settled** when any of its choices is owned or always owned. The match engine and the recipe screen's owned
   mark ask the same function.
2. A **need** is the set of choices of an unsettled required line. A recipe's needs are those sets with equal ones
   counted once, and without any need that has another need as a proper subset. A need shows its choices in the order
   of the first line that has them.
3. The **missing list** is the needs, each a list of ingredient ids. Needs compare by their choices' name keys (MAT-012),
   one by one in shown order; when one runs out, the shorter is first. Tiers and groups count needs.
4. The **optional-missing list** is built the same way from unsettled optional lines, without any set that contains
   every choice of some required line of the recipe.
5. **Unlock score** of a recipe: the number of recipes with at least one need whose every need has one of this recipe's
   needs as a subset, itself included.
6. `oneAway` and `twoAway` keep MAT-020's order. The names compared are the missing list's, need by need as in 3.
7. **Next bottles**: a candidate is an unowned ingredient in some need. It *finishes* the recipes where every need holds
   it, and *brings closer* the recipes where any need does. Candidates that finish none are dropped, and the rest are
   ordered by MAT-023. Going down that order, a candidate is skipped when one bottle already suggested finishes every
   recipe it finishes. The first three left are suggested.

In `match-cases.json` each entry of `missing` and `optionalMissing` becomes a list of names
(`[["Bourbon", "Rye whiskey"], ["Campari"]]`). With no alternatives, every other result is the same as in version 2.

New cases, at least: either choice owned; neither owned counts once; two choices missing; the same choices on two lines;
a need inside another; an optional choice; unlock score with a choice; a next bottle skipped for its twin; a bottle
that settles two different needs. With version 4: water never missing, a recipe of only always-owned lines, a stray
owned mark for water, a choice with an always-owned ingredient.

## Text

| What | Text |
|---|---|
| Names of a line's choices | `A`; `A or B`; `A, B or C` |
| A line | `[measure] [names] [preparation]` (UNT-022). On a card, only the first name |
| A count's plural | On the preparation when there is one, otherwise on every choice's name (`2 Lemons or Limes`) |
| Grams | `170 g`; spoken `170 grams`, `1 gram`. Same in every display unit |
| Near miss, one | `Needs <name>`, the need's first choice |
| Near miss, two | `Needs <name> and <name>`, each need's first choice |
| Brand, shown under the line's text | `<brand> suggested`; with several, joined like names (`A or B suggested`) |
| Line, spoken | `<line>`, then `, <brand> suggested`, then `, Optional`, then the owned words (REC-035) |

## My Ingredients

The list, its search, filters and counts hold the loaded ingredients that aren't always owned. "Empty bar" (PAN-017,
REC-012) looks only at saved marks for listed ingredients on My Ingredients, and at the owned set on the recipe list,
as now. A saved mark for an always-owned ingredient isn't an orphan: it isn't reported (PAN-059).
Nobody can make one, because these ingredients are new and never listed. If one existed, the recipe list would treat it
as it treats a mark for a removed ingredient today.
