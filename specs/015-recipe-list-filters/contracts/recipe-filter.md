# Contract: What the Filters List

It moves into [recipes](../../areas/recipes.md) with pull requests 3 and 4.

## The rule

A drink **uses** an ingredient when any of its lines, optional or not, has it among its choices: the line's own
ingredient or an alternative. A drink is listed when all four are true:

| Filter | True when |
|---|---|
| Search | The text normalises to nothing, or the drink's normalised name contains it (PAN-022 to PAN-025) |
| Favorites | It is off, or the drink is a favorite |
| Liquors | None is chosen, or the drink uses an ingredient of at least one |
| Ingredients | The drink uses every chosen one |

The order and the groups never change. A chosen liquor or ingredient the catalog doesn't have matches nothing.

## What the sheet offers

- **Liquors**: those of the ingredients that loaded drinks use, by normalised name.
- **Ingredients**: those that loaded drinks use, without the always owned ones, by normalised name. The sheet's search
  narrows these only.

## Nothing to list

"No favorites yet" when Favorites is on and no loaded drink is a favorite. Otherwise "No matches".

## Shared cases

`specs/contracts/fixtures/recipe-filter-cases.json` holds a few ingredients, drinks and favorites, and the cases. Each case
has the filters and the names expected, in order. Both apps pass every one, also in Turkish, and for each the "Show"
number equals the number of names.

Cases: nothing on; one liquor; two liquors; a liquor through an alternative only; a liquor through an optional line; one
ingredient; two ingredients on different lines; two that share a line; an ingredient that is only an alternative; an
always-owned ingredient isn't offered; an ingredient no drink uses isn't offered; Favorites; Favorites with a liquor;
Favorites with no favorites; search by case, by accent and mid-word; search for an ingredient's name finds nothing;
search of spaces; search with a liquor; `I` and `i` in Turkish; all four at once; nothing passes; a spirit with no
liquor.

## Layout cases

`specs/contracts/fixtures/filter-sheet-cases.json`: content width, hinge and accessibility size in; one side or two, each side's
width, and both column counts out.

- Two sides when a hinge that counts leaves at least 280 on each side; the gap is the hinge. Otherwise, with a hinge that
  crosses, one side on the wider part, or the leading one when equal.
- With no hinge, two equal sides with 24 between from a content width of 800.
- Ingredient columns: PAN-065 for the side's width.
- Liquor columns: `min(5, max(1, floor((width + 8) / (84 + 8))))`. At an accessibility size, the ingredient columns.
