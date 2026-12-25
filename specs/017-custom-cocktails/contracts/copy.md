# Contract: Screen Copy — Custom Cocktails (017)

Every new string, written once, in the tone of 002, 004 and 008: calm, plain, no exclamation
marks. `scripts/verify-copy.py` checks every string here on both platforms once this file is added
to its list (first US1 task). One string per row, because `verify-copy.py` skips a row holding more
than one. `<name>`, `<query>`, `<count>` and `<ingredient>` are filled in at run time; the gate
checks the text around them.

Measure text and its spoken forms come from 008's `units.md`, not from here.

## Recipe list

| Element | String |
|---|---|
| New cocktail button (iOS toolbar button label and Android FAB text) | `New cocktail` |
| Yours filter label | `Yours` |
| Yours filter, spoken when on | `Showing only your cocktails` |
| Yours filter empty note, title | `You haven't made any cocktails yet.` |
| Yours filter empty note, body | `Tap New cocktail to write one down.` |
| Store notice | `Your cocktails can't be opened right now.` |
| Card label for a custom cocktail | `Yours` |
| Card label, spoken | `Your recipe` |

## Recipe screen

| Element | String |
|---|---|
| Label under the name | `Yours` |
| Source line text for a custom cocktail | `Your recipe` |
| Edit button | `Edit` |
| Photo, accessible description | `Photo of <name>` |
| Orphaned ingredient suffix | `(no longer in HomeBar's list)` |

The source line is `Source: Your recipe`, built with 009's `Source:` prefix where #85 is on
`main`; otherwise US1 adds the string `Source: Your recipe` and its spoken form
`Source, Your recipe`.

## Editor

| Element | String |
|---|---|
| Title, new | `New cocktail` |
| Title, existing | `Edit cocktail` |
| Save button | `Save` |
| Cancel button (iOS) | `Cancel` |
| Name label | `Name (required)` |
| Description label | `Description` |
| Description placeholder | `A few words for the list` |
| Ingredients section header | `Ingredients` |
| Add ingredient button | `Add ingredient` |
| Ingredient field label | `Ingredient` |
| Measure control label | `Measure` |
| Measure option ml | `ml` |
| Measure option oz | `oz` |
| Measure option dashes | `dashes` |
| Measure option count | `count` |
| Measure option none | `none` |
| Measure option ml, spoken | `Milliliters` |
| Measure option oz, spoken | `Ounces` |
| Measure option dashes, spoken | `Dashes` |
| Measure option count, spoken | `Count` |
| Measure option none, spoken | `No measure` |
| Amount label | `Amount` |
| Preparation label | `Preparation` |
| Preparation placeholder | `peel, wheel, leaves…` |
| Optional switch label | `Optional` |
| Remove line action | `Remove` |
| Move up action | `Move up` |
| Move down action | `Move down` |
| Steps label | `Steps` |
| Steps placeholder | `One step per line` |
| Steps, spoken | `Steps, one per line` |
| Add photo button | `Add photo` |
| Replace photo button | `Replace photo` |
| Remove photo button | `Remove photo` |
| Delete button | `Delete cocktail` |

## Ingredient picker

| Element | String |
|---|---|
| Search prompt | `Search ingredients` |
| Result count, one | `1 ingredient` |
| Result count, several | `<count> ingredients` |
| More results note | `Keep typing to see more` |
| No results | `No ingredient called “<query>”. You can only use ingredients from HomeBar's list for now.` |

## Questions

| Element | String |
|---|---|
| Discard title | `Discard changes?` |
| Discard confirm | `Discard` |
| Discard keep | `Keep editing` |
| Delete title | `Delete <name>?` |
| Delete body | `This can't be undone.` |
| Delete confirm | `Delete cocktail` |
| Delete cancel | `Cancel` |

## Problems

| Element | String |
|---|---|
| Name missing | `Give your cocktail a name.` |
| Name too long | `Keep the name to 60 characters.` |
| Description too long | `Keep the description to 80 characters.` |
| No ingredients | `Add at least one ingredient.` |
| Too many ingredients | `A cocktail can have up to 20 ingredients.` |
| Amount missing | `Enter an amount, or choose none.` |
| Amount invalid, ml | `Enter an amount from 1 to 10000 ml.` |
| Amount invalid, oz | `Enter an amount from 0.25 to 330 oz.` |
| Amount not a quarter | `Use quarter ounces, like 0.75 or 1.5.` |
| Amount invalid, dashes | `Enter from 1 to 100 dashes.` |
| Amount invalid, count | `Enter a number from 1 to 100.` |
| Preparation too long | `Keep the preparation to 30 characters.` |
| Ingredient not in list | `<ingredient> is no longer in HomeBar's list. Choose another or remove this line.` |
| Too many steps | `A cocktail can have up to 30 steps.` |
| Step too long | `Keep each step to 300 characters.` |
| Save failed | `Couldn't save your cocktail. Try again.` |
| Photo failed | `That photo couldn't be used. Try another.` |

`missing` maps to *Amount missing*; `invalid`, `notWhole` and `outOfRange` map to the kind's
*Amount invalid* string; `notQuarter` maps to *Amount not a quarter* (`amount-entry.md`).
