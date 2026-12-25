# Research: IBA Catalog (010)

Findings behind the spec's decisions. Decision ids refer to [decisions.md](./decisions.md). The
three files in [data/](./data/) are the machine-readable form of R3 to R5 and are what the
conversion script reads; the tables below are generated from them.

## R1 — The dataset

[rasmusab/iba-cocktails](https://github.com/rasmusab/iba-cocktails), last commit 2023-03-12,
scraped 2023-03-05.

- **Two folders.** `iba-web/` is scraped from the IBA's own site (iba-world.com); `wikipedia/`
  from Wikipedia's list. This feature uses `iba-web/iba-cocktails-web.json` only: it is the IBA's
  wording and already splits each ingredient into `quantity`, `unit` and `ingredient`.
- **Size.** 90 drinks: The Unforgettables 33, Contemporary Classics 31, New Era Drinks 26.
- **Fields.** `name`, `category`, `method` (one paragraph), `garnish` (prose, 64 of 90),
  `ingredients[]` with `direction` (the original text), `quantity`, `unit`, `ingredient`.
- **Lines.** 356. Units: ml 285, dash 23, piece 11, bar spoon 9, teaspoon 7, drops 7, top up 6,
  splash 3, tablespoon 2, shot 1, fill up 1, pinch 1.
- **Quantities that aren't whole numbers.** 28 ml lines are halves (22.5 ×17, 7.5 ×8, 52.5 ×2,
  12.5 ×1); `1/2` and `1/4` bar spoon (Tuxedo); `few` (7 lines: 5 drops, 2 dashes, one
  of which is plain water); ranges `6-8`, `5-6`, `2-3` (pieces).
- **Optional in text.** 6 lines say "(optional)": Grand Marnier (Champagne Cocktail), Angostura
  (Horse's Neck), egg white (Illegal, Southside, Ve.N.To, Whiskey Sour).
- **Data quality.** Ingredient names vary in case and wording (154 distinct strings for about 100
  things); three use combining accents instead of precomposed letters (`Bénédictine`, `DOM
  Bénédictine`, `Crème de Cassis`), so they only match after NFC normalisation; typos (`White
  Cuban Ron`, "mint springs" in garnish prose); names in capitals (`KIR`, `VE.N.TO`).
- **Licence.** `LICENSE` is MIT, "Copyright (c) 2023 Rasmus Bååth", covering the repository,
  with a note that the `wikipedia/` content is CC BY-SA 3.0. MIT requires the copyright and
  permission notice in "all copies or substantial portions"; shipping the converted catalog in the
  apps is such a portion, so the notice ships too (A16). The data was scraped from the IBA's
  site; ingredient lists and amounts are facts, but the method paragraphs are the IBA's prose,
  which is why HomeBar writes its own steps (A4). Not legal advice; a reasonable reading of the
  licence and the data.
- **IBA terms (checked 2026-12-25).** The home, privacy, cocktail list and Daiquiri pages on
  iba-world.com link to no terms of use or reuse policy; the footer says "All rights reserved".
  So there is no permission to rely on. In the US a mere listing of ingredients isn't protected
  ([Copyright Office](https://www.copyright.gov/help/faq/faq-protect.html)) and neither is a
  procedure ([17 U.S.C. 102(b)](https://www.law.cornell.edu/uscode/text/17/102)), but written
  directions can be, and so can a collection of recipes. Using all 90 drinks with the IBA's three
  collections is the remaining risk. Crediting the IBA doesn't replace permission. Before an App
  Store or paid release, ask the IBA or a lawyer.

## R2 — Measures the format can't hold yet

Format 4, whose lines are 008's, allows whole-number amounts and the units `ml` and `dash`. Against the dataset:

| Dataset shape | Lines | format 4 | This feature |
|---|---|---|---|
| whole ml | 257 | yes | unchanged |
| half ml (22.5, 7.5, 12.5, 52.5) | 28 | no | `amount` multiple of 0.5 on ml (A11) |
| dash, whole | 21 | yes | unchanged |
| dash / drops "few" | 7 (one is water, dropped) | no | dash or drop with no amount: "A few dashes of" (A13) |
| drops, whole | 2 | no | `drop` unit |
| bar spoon, teaspoon, tablespoon | 18 | no | spoon units, quarter amounts (Tuxedo ½ and ¼) (A12) |
| shot | 1 | no | `shot` unit |
| splash, pinch | 4 | no | units with no amount |
| top up, fill up | 7 | no | `top` unit with no amount |
| piece, whole | 8 | yes (count) | count |
| piece, range | 3 | no | count with `amountMax` (A13) |

**Rejected: round halves to whole ml.** 22.5 ml is the IBA's ¾ oz; rounding to 22 or 23 makes
every one of these drinks disagree with its source, and the Last Word, shipped today at 22 ml,
would still read differently from the IBA. Halves keep the source exact, and on half-millilitre
integers 008's arithmetic stays exact and unchanged for whole ml (proof in the contract).

**Rejected: convert spoons and shots to ml.** A barspoon is roughly 5 ml but varies, and nobody
measures one with a jigger; showing `5 ml` where the IBA says `1 bar spoon` makes the recipe
harder to follow. Keeping them as written, like dashes, matches 008's rule that only ml converts.

**Rejected: a free-text measure for the odd cases.** Format 3 removed free text so neither platform
parses strings; reintroducing it for 17 lines would bring the parity hazard back.

## R3 — Ingredient mapping

Rule (A6): one ingredient per thing someone buys separately. Generic where brands are
interchangeable; brand where the drink depends on it. A form of the same thing goes in the line's
`preparation` (Sugar *cube*, Honey *syrup*, Mint *leaves*), as 002 did with Orange *peel*. Juice
stays its own ingredient (002). Existing ids are kept whenever the HomeBar ingredient is the same
thing. Result: 114 ingredients, 68 carried over, 46 new. Dropped from today's catalog because no
IBA recipe uses them: Tonic water, Demerara syrup, Elderflower liqueur, Honey-ginger syrup,
Coffee beans, Cucumber, Grapefruit, Olive (A10).

The conversion script MUST normalise dataset names to NFC and trim them before looking them up.

### Ingredient list after the change (114)

| Ingredient | Category | Kept id | IBA names mapped to it |
|---|---|---|---|
| Absinthe | spirit | yes | Absinthe; Pernod |
| Agave nectar | syrup | yes | Agave Syrup |
| Aged rum | spirit | yes | Aged Rum; Gold Puerto Rican rum; Gold Rum |
| Amaretto | liqueur | yes | Amaretto |
| Amaro Nonino | liqueur | yes | Amaro Nonino |
| Angostura bitters | bitters | yes | Angostura Bitters; Angostura bitters; Aromatic Bitters |
| Aperol | liqueur | yes | Aperol |
| Apricot brandy | liqueur | new | Apricot Brandy |
| Black pepper | other | new | Pepper |
| Blackberries | garnish | new | (garnish only) |
| Blended Scotch | spirit | yes | Blended Scotch Whisky; Scotch Whisky |
| Bourbon | spirit | yes | Bourbon or Rye Whiskey; Bourbon Whiskey |
| Bénédictine | liqueur | yes | Bénédictine; DOM Bénédictine |
| Cachaça | spirit | yes | Cachaça |
| Calvados | spirit | new | Calvados |
| Campari | liqueur | yes | Bitter Campari |
| Candied ginger | garnish | yes | (garnish only) |
| Celery | garnish | new | (garnish only) |
| Celery salt | other | new | Celery Salt |
| Chamomile cordial | syrup | new | Chamomile cordial |
| Champagne | other | yes | Brut Champagne or Prosecco; Champagne; Chilled Champagne |
| Cherry liqueur | liqueur | new | Cherry liqueur |
| Cocktail cherry | garnish | yes | (garnish only) |
| Coconut cream | other | yes | Coconut Cream |
| Coffee | mixer | new | Hot coffee |
| Coffee liqueur | liqueur | yes | Coffee Liqueur; Kahlúa |
| Cognac | spirit | yes | Brandy; Cognac; Cognac or Brandy |
| Cola | mixer | yes | Coca Cola; Cola |
| Cranberry juice | juice | yes | Cranberry Juice |
| Crème de cacao | liqueur | new | Crème de Cacao |
| Crème de cassis | liqueur | yes | Crème de Cassis |
| Crème de menthe | liqueur | new | Crème de Menthe; White Crème de Menthe |
| Crème de mûre | liqueur | new | Crème de Mûre |
| Crème de violette | liqueur | new | Crème de Violette |
| Cuban aguardiente | spirit | new | Cuban Aguardiente |
| Dark rum | spirit | yes | Goslings Rum; Jamaican dark rum |
| Demerara rum | spirit | new | Demerara Rum |
| Donn's mix | syrup | new | Donn's Mix |
| Drambuie | liqueur | new | Drambuie |
| Dry vermouth | liqueur | yes | Dry Vermouth |
| Dry white wine | other | new | Dry White Wine |
| Egg white | other | yes | Egg White; Egg white; Raw Egg White |
| Egg yolk | other | new | Egg Yolk |
| Elderflower cordial | syrup | new | Elderflower Cordial |
| Espresso | mixer | yes | strong Espresso |
| Falernum | syrup | new | Falernum |
| Fernet-Branca | liqueur | yes | Fernet Branca |
| Fresh ginger | garnish | new | quarter size Sliced Fresh Ginger → *slices* |
| Galliano | liqueur | new | Galliano |
| Gin | spirit | yes | Dry Gin; Gin; London Dry Gin |
| Ginger ale | mixer | yes | Ginger Ale |
| Ginger beer | mixer | yes | Ginger beer; Ginger Beer |
| Grand Marnier | liqueur | new | Grand Marnier |
| Grapefruit juice | juice | yes | Grapefruit Juice |
| Grapefruit soda | mixer | new | Pink Grapefruit Soda |
| Grappa | spirit | new | White Smooth Grappa |
| Green Chartreuse | liqueur | yes | Green Chartreuse |
| Grenadine | syrup | yes | Grenadine Syrup; Grenadine syrup |
| Heavy cream | other | yes | Cream; Fresh cream; Fresh Cream |
| Honey | syrup | yes | Honey mix → *syrup*; Honey Syrup → *syrup*; Monin Honey Syrup → *syrup*; Raw Honey |
| Irish whiskey | spirit | yes | Irish Whiskey |
| Islay Scotch | spirit | yes | Lagavulin 16 y Whisky |
| Jamaican rum | spirit | new | Amber Jamaican Rum; Jamaican Rum |
| Lemon | garnish | yes | (garnish only) |
| Lemon juice | juice | yes | Fresh Lemon Juice; Fresh lemon juice; Fresh lemon Juice; Lemon juice |
| Lillet Blanc | liqueur | new | Lillet Blanc |
| Lime | garnish | yes | Lime cut into small wedges → *wedges* |
| Lime juice | juice | yes | Fresh Lime; Fresh lime; Fresh Lime Juice; Fresh lime juice; Freshly Squeezed Lime Juice; Lime Juice |
| Maraschino liqueur | liqueur | yes | Maraschino Liqueur; Maraschino Luxardo |
| Mezcal | spirit | yes | Espadin Mezcal; Mezcal |
| Mint | garnish | yes | fresh Mint sprigs → *sprigs*; Mint Leaves → *leaves*; Mint Sprigs → *sprigs* |
| Nutmeg | other | yes | (garnish only) |
| Old Tom gin | spirit | new | Old Tom Gin |
| Orange | garnish | yes | (garnish only) |
| Orange bitters | bitters | yes | Orange Bitters |
| Orange curaçao | liqueur | yes | Curacao; Orange Curacao |
| Orange flower water | other | new | Orange Flower Water |
| Orange juice | juice | yes | Fresh orange juice; Fresh Orange Juice |
| Orgeat | syrup | yes | Orgeat Syrup |
| Overproof rum | spirit | yes | Jamaica Overproof White Rum |
| Peach schnapps | liqueur | new | Peach Schnapps |
| Peychaud's bitters | bitters | yes | Peychaud's Bitters |
| Pineapple | garnish | new | (garnish only) |
| Pineapple juice | juice | yes | Fresh Pineapple Juice |
| Pisco | spirit | yes | Pisco |
| Prosecco | other | yes | Prosecco; Sparkling wine |
| Raspberries | garnish | new | (garnish only) |
| Raspberry liqueur | liqueur | new | Raspberry Liqueur |
| Raspberry syrup | syrup | new | Raspberry Syrup |
| Red chilli | garnish | new | thin Slices Red Chili Pepper → *slices* |
| Red wine | other | new | Red wine |
| Rhum agricole | spirit | new | Martinique Molasses Rhum |
| Rye whiskey | spirit | yes | Rye Whiskey; Rye Whiskey or Bourbon; Rye Whisky |
| Salt | other | yes | Salt |
| Simple syrup | syrup | yes | Simple Syrup; Simple syrup; Sugar Syrup; Sugar syrup |
| Soda water | mixer | yes | Soda water; Soda Water |
| Sugar | syrup | yes | Powdered Sugar → *powdered*; Sugar; Sugar Cube → *cube*; Superfine Sugar → *superfine*; White Cane Sugar |
| Sugar cane juice | juice | new | Sugar Cane Juice |
| Sweet vermouth | liqueur | yes | Sweet Red Vermouth; Sweet Vermouth |
| Tabasco | other | new | Tabasco |
| Tawny port | other | new | Red Tawny Port Wine |
| Tequila blanco | spirit | yes | 100% Agave Tequila; Tequila; Tequila 100% Agave |
| Tequila reposado | spirit | yes | Tequila Agave 100% Reposado |
| Tomato juice | juice | yes | Tomato Juice |
| Triple sec | liqueur | yes | Cointreau; Triple Sec |
| Vanilla extract | other | new | Vanilla Extract |
| Vanilla vodka | spirit | new | Vodka Vanilla |
| Vodka | spirit | yes | Smirnoff Vodka; Vodka |
| Vodka citron | spirit | yes | Vodka Citron |
| White grapes | garnish | new | (garnish only) |
| White peach purée | other | new | White Peach Puree |
| White rum | spirit | yes | Rum; White Cuban Ron; White Rum; White rum |
| Worcestershire sauce | other | new | Worcestershire Sauce |
| Yellow Chartreuse | liqueur | yes | Yellow Chartreuse |

### Dropped

| IBA name | Why |
|---|---|
| Plain Water | dropped: water goes in the step (A12) |
| Water | dropped: water goes in the step (A12) |

### Notes on individual mappings

- **Apricot Brandy → Apricot brandy**: a liqueur despite the name.
- **Aromatic Bitters → Angostura bitters**: Angostura is the aromatic bitters.
- **Bourbon or Rye Whiskey → Bourbon**: either-or: first choice, step says 'or rye' (A9).
- **Brandy → Cognac**: one brandy bottle; cognac is a brandy.
- **Brut Champagne or Prosecco → Champagne**: either-or: first choice (A9).
- **Cognac or Brandy → Cognac**: either-or collapses to one bottle.
- **Cointreau → Triple sec**: generic (A11).
- **Crème de Menthe → Crème de menthe**: Grasshopper: green.
- **Donn's Mix → Donn's mix**: grapefruit and cinnamon syrup; step says how to make it.
- **Elderflower Cordial → Elderflower cordial**: HomeBar's Elderflower liqueur is a different bottle.
- **Fresh Lime → Lime juice**: Hemingway Special and Paloma give ml, so it's juice.
- **fresh Mint sprigs → Mint**: required: muddled.
- **Gold Rum → Aged rum**: gold and aged rum bought interchangeably.
- **Goslings Rum → Dark rum**: brand dropped; any dark rum.
- **Grand Marnier → Grand Marnier**: cognac-based; not interchangeable with triple sec.
- **Honey Syrup → Honey**: renders 'Honey syrup'; one jar of honey.
- **Kahlúa → Coffee liqueur**: brand dropped.
- **Lagavulin 16 y Whisky → Islay Scotch**: brand dropped; any peated Islay.
- **Lillet Blanc → Lillet Blanc**: aromatised wine, filed with the vermouths.
- **Lime cut into small wedges → Lime**: Caipirinha: muddled, required.
- **Maraschino Luxardo → Maraschino liqueur**: Luxardo is the usual maraschino; one bottle.
- **Martinique Molasses Rhum → Rhum agricole**: IBA's wording is odd; Martinique rhum is agricole.
- **Mint Leaves → Mint**: required: muddled.
- **Mint Sprigs → Mint**: required: muddled.
- **Monin Honey Syrup → Honey**: brand dropped.
- **Old Tom Gin → Old Tom gin**: sweeter; bought separately.
- **Pernod → Absinthe**: Pernod is an anise spirit used the same way.
- **Rum → White rum**: Hemingway Special; white rum per IBA's daiquiri family.
- **Rye Whiskey or Bourbon → Rye whiskey**: either-or: first choice (A9).
- **Smirnoff Vodka → Vodka**: brand dropped.
- **Sparkling wine → Prosecco**: Russian Spring Punch; any dry sparkling wine.
- **Tabasco → Tabasco**: brand is the product.
- **White Crème de Menthe → Crème de menthe**: one bottle; colour doesn't change the taste.
- **White Cuban Ron → White rum**: IBA typo for ron/rum.

## R4 — Garnish lines

Rule (A5): each item in the dataset's garnish prose becomes a line, marked optional, with the
first choice where the prose offers one ("orange slice or zest" → Orange, slice). "If requested"
items are left out (Dry Martini's olives). Garnishes that make the drink what it is are required:
the Brandy Crusta's sugar rim and orange peel (a crusta is defined by them) and the Horse's Neck's
lemon spiral (the drink is named for it). Rims are optional elsewhere, as 008 made them (Margarita's
half salt rim, Lemon Drop Martini's sugar rim). The Pisco Sour's "Amargo bitters" garnish is
recorded as Angostura bitters, optional, since Amargo Chuncho is rarely stocked outside Peru and
Angostura is the usual stand-in. "Maraschino cherry" and "cherry" are HomeBar's Cocktail cherry.

When a garnish repeats an ingredient that is already a required line (mint in the Mint Julep,
Southside and Old Cuban), both lines show; 008's rule that a required line wins decides matching.

### Garnish lines (64 drinks, 86 lines)

| Drink | Lines (✱ = required) |
|---|---|
| Bloody Mary | Celery (stalk), Lemon (wedge) |
| Champagne Cocktail | Orange (zest), Cocktail cherry |
| Corpse Reviver #2 | Orange (zest) |
| Cosmopolitan | Lemon (twist) |
| Cuba Libre | Lime (wedge) |
| Grasshopper | Mint (leaf) |
| Horse's Neck | Lemon (spiral) ✱ |
| Long Island Ice Tea | Lemon (slice) |
| Mai-Tai | Pineapple (spear), Mint (leaves), Lime (peel) |
| Margarita | Salt (half rim) |
| Mimosa | Orange (twist) |
| Mint Julep | Mint (sprig) |
| Mojito | Lime (slice) |
| Moscow Mule | Lime (slice) |
| Pina Colada | Pineapple (slice), Cocktail cherry |
| Pisco Sour | Angostura bitters |
| Sea Breeze | Orange (zest), Cocktail cherry |
| Sex on the Beach | Orange (half slice) |
| Singapore Sling | Pineapple (slice), Cocktail cherry |
| Tequila Sunrise | Orange (half slice) |
| Vesper | Lemon (zest) |
| Zombie | Mint (leaves) |
| Barracuda | Pineapple (slice), Cocktail cherry, Mint (sprig) |
| Bee's Knees | Lemon (zest) |
| Bramble | Lemon (slice), Blackberries |
| Canchanchara | Lime (wedge) |
| Dark ‘n' stormy | Lime (wedge) |
| French Martini | Lemon (peel) |
| Lemon drop Martini | Sugar (rim) |
| New York Sour | Lemon (zest), Cocktail cherry |
| Old Cuban | Mint (sprigs) |
| Paloma | Lime (slice) |
| Penicillin | Candied ginger |
| Russian Spring Punch | Blackberries, Lemon (slice) |
| Southside | Mint (sprigs) |
| Spicy Fifty | Red chilli |
| Spritz | Orange (slice) |
| Suffering Bastard | Mint (sprigs), Orange (slice) |
| Tipperary | Orange (slice) |
| Tommy's Margarita | Lime (slice) |
| VE.N.TO | Lemon (zest), White grapes |
| Alexander | Nutmeg (grated) |
| Americano | Orange (half slice), Lemon (zest) |
| Aviation | Cocktail cherry |
| Boulevardier | Orange (zest) |
| Brandy Crusta | Sugar (rim) ✱, Orange (peel) ✱ |
| Casino | Lemon (zest), Cocktail cherry |
| Clover Club | Raspberries |
| Dry Martini | Lemon (peel) |
| Gin Fizz | Lemon (slice) |
| Hanky Panky | Orange (zest) |
| John Collins | Lemon (slice), Cocktail cherry |
| Manhattan | Cocktail cherry |
| Martinez | Lemon (zest) |
| Negroni | Orange (half slice) |
| Old Fashioned | Orange (slice), Cocktail cherry |
| Planter's Punch | Orange (zest) |
| Porto Flip | Nutmeg (grated) |
| Rusty Nail | Lemon (zest) |
| Sazerac | Lemon (zest) |
| Stinger | Mint (leaf) |
| Tuxedo | Cocktail cherry, Lemon (zest) |
| Vieux Carrè | Orange (zest), Cocktail cherry |
| Whiskey Sour | Orange (half slice), Cocktail cherry |

## R5 — Names and recipe ids

Rule (A8): the IBA's name, except where its spelling is a typo, all capitals, or missing an
accent. Nine change. The 21 drinks that replace a current recipe keep that recipe's id (A17), so
screenshot scenarios (`recipe-detail` opens the Old Fashioned, `recipe-detail-matched` the
Martini, now Dry Martini) still resolve. Three current recipes leave: Gin and Tonic, Gimlet, Tom
Collins (A7). New ids are UUIDv5, as `data/ingredient-map.json` states, so rerunning the
conversion gives the same ids.

### Recipe names and ids

| IBA name | Shown as | Collection | Id |
|---|---|---|---|
| Bellini | Bellini | Contemporary Classics | new |
| Black Russian | Black Russian | Contemporary Classics | new |
| Bloody Mary | Bloody Mary | Contemporary Classics | new |
| Caipirinha | Caipirinha | Contemporary Classics | new |
| Champagne Cocktail | Champagne Cocktail | Contemporary Classics | new |
| Corpse Reviver #2 | Corpse Reviver #2 | Contemporary Classics | new |
| Cosmopolitan | Cosmopolitan | Contemporary Classics | kept from Cosmopolitan |
| Cuba Libre | Cuba Libre | Contemporary Classics | new |
| French 75 | French 75 | Contemporary Classics | kept from French 75 |
| French Connection | French Connection | Contemporary Classics | new |
| Golden Dream | Golden Dream | Contemporary Classics | new |
| Grasshopper | Grasshopper | Contemporary Classics | new |
| Hemingway Special | Hemingway Special | Contemporary Classics | new |
| Horse's Neck | Horse's Neck | Contemporary Classics | new |
| Irish Coffee | Irish Coffee | Contemporary Classics | new |
| KIR | Kir | Contemporary Classics | new |
| Long Island Ice Tea | Long Island Iced Tea | Contemporary Classics | new |
| Mai-Tai | Mai Tai | Contemporary Classics | kept from Mai Tai |
| Margarita | Margarita | Contemporary Classics | kept from Margarita |
| Mimosa | Mimosa | Contemporary Classics | new |
| Mint Julep | Mint Julep | Contemporary Classics | new |
| Mojito | Mojito | Contemporary Classics | kept from Mojito |
| Moscow Mule | Moscow Mule | Contemporary Classics | kept from Moscow Mule |
| Pina Colada | Piña Colada | Contemporary Classics | new |
| Pisco Sour | Pisco Sour | Contemporary Classics | new |
| Sea Breeze | Sea Breeze | Contemporary Classics | new |
| Sex on the Beach | Sex on the Beach | Contemporary Classics | new |
| Singapore Sling | Singapore Sling | Contemporary Classics | new |
| Tequila Sunrise | Tequila Sunrise | Contemporary Classics | new |
| Vesper | Vesper | Contemporary Classics | new |
| Zombie | Zombie | Contemporary Classics | new |
| Barracuda | Barracuda | New Era Drinks | new |
| Bee's Knees | Bee's Knees | New Era Drinks | new |
| Bramble | Bramble | New Era Drinks | new |
| Canchanchara | Canchanchara | New Era Drinks | new |
| Dark ‘n' stormy | Dark 'n' Stormy | New Era Drinks | kept from Dark and Stormy |
| Espresso Martini | Espresso Martini | New Era Drinks | kept from Espresso Martini |
| Fernandito | Fernandito | New Era Drinks | new |
| French Martini | French Martini | New Era Drinks | new |
| Illegal | Illegal | New Era Drinks | new |
| Lemon drop Martini | Lemon Drop Martini | New Era Drinks | new |
| Naked and Famous | Naked and Famous | New Era Drinks | new |
| New York Sour | New York Sour | New Era Drinks | new |
| Old Cuban | Old Cuban | New Era Drinks | new |
| Paloma | Paloma | New Era Drinks | new |
| Paper Plane | Paper Plane | New Era Drinks | kept from Paper Plane |
| Penicillin | Penicillin | New Era Drinks | kept from Penicillin |
| Russian Spring Punch | Russian Spring Punch | New Era Drinks | new |
| Southside | Southside | New Era Drinks | new |
| Spicy Fifty | Spicy Fifty | New Era Drinks | new |
| Spritz | Spritz | New Era Drinks | kept from Aperol Spritz |
| Suffering Bastard | Suffering Bastard | New Era Drinks | new |
| Tipperary | Tipperary | New Era Drinks | new |
| Tommy's Margarita | Tommy's Margarita | New Era Drinks | new |
| Trinidad Sour | Trinidad Sour | New Era Drinks | new |
| VE.N.TO | Ve.N.To | New Era Drinks | new |
| Yellow Bird | Yellow Bird | New Era Drinks | new |
| Alexander | Alexander | The Unforgettables | new |
| Americano | Americano | The Unforgettables | new |
| Angel Face | Angel Face | The Unforgettables | new |
| Aviation | Aviation | The Unforgettables | new |
| Between the Sheets | Between the Sheets | The Unforgettables | new |
| Boulevardier | Boulevardier | The Unforgettables | kept from Boulevardier |
| Brandy Crusta | Brandy Crusta | The Unforgettables | new |
| Casino | Casino | The Unforgettables | new |
| Clover Club | Clover Club | The Unforgettables | new |
| Daiquiri | Daiquiri | The Unforgettables | kept from Daiquiri |
| Dry Martini | Dry Martini | The Unforgettables | kept from Martini |
| Gin Fizz | Gin Fizz | The Unforgettables | new |
| Hanky Panky | Hanky Panky | The Unforgettables | new |
| John Collins | John Collins | The Unforgettables | new |
| Last word | Last Word | The Unforgettables | kept from Last Word |
| Manhattan | Manhattan | The Unforgettables | kept from Manhattan |
| Martinez | Martinez | The Unforgettables | new |
| Mary Pickford | Mary Pickford | The Unforgettables | new |
| Monkey Gland | Monkey Gland | The Unforgettables | new |
| Negroni | Negroni | The Unforgettables | kept from Negroni |
| Old Fashioned | Old Fashioned | The Unforgettables | kept from Old Fashioned |
| Paradise | Paradise | The Unforgettables | new |
| Planter's Punch | Planter's Punch | The Unforgettables | new |
| Porto Flip | Porto Flip | The Unforgettables | new |
| Ramos Fizz | Ramos Fizz | The Unforgettables | new |
| Rusty Nail | Rusty Nail | The Unforgettables | new |
| Sazerac | Sazerac | The Unforgettables | kept from Sazerac |
| Sidecar | Sidecar | The Unforgettables | kept from Sidecar |
| Stinger | Stinger | The Unforgettables | new |
| Tuxedo | Tuxedo | The Unforgettables | new |
| Vieux Carrè | Vieux Carré | The Unforgettables | new |
| Whiskey Sour | Whiskey Sour | The Unforgettables | kept from Whiskey Sour |
| White Lady | White Lady | The Unforgettables | new |

## R6 — Descriptors and steps

Written by hand during implementation, reviewed in the implementation PR, not generated.

- **Descriptor**: one phrase, under about 60 characters, in today's voice ("Whiskey, sugar,
  bitters, and the patience to stir."). The 21 carried-over drinks keep theirs unless the IBA
  recipe makes it wrong (the Daiquiri's would need checking: the IBA's has superfine sugar, not
  syrup).
- **Steps**: short numbered imperatives covering what the IBA method says (build, shake or stir,
  strain, glass, how to apply the garnish), in HomeBar's words. Fix the method's typos. Where a
  first line was an either-or, say so in the step that uses it ("Add the bourbon (or rye)").
  Where water was dropped (A14), the step says when to add it. Drinks the IBA builds in the glass
  can still have steps; 001 allows an empty list, but every IBA method has at least one action.
- **Never copied**: no sentence of the dataset's `method` is pasted in.

## R7 — What else moves

- **Pantry** (002): no migration. Marks on the 68 carried-over ingredients keep working. Marks on
  the 8 dropped ingredients become orphans: hidden, kept, reported once (FR-018).
- **Matching** (004, 008): unchanged engine. With 90 recipes the re-match budget (004 SC-002,
  under 16 ms at 24 recipes) needs remeasuring; the engine is linear in lines, so about 4× the
  work. Task T024 measures it.
- **Match fixture**: self-contained; doesn't read the shipped catalog. Unchanged.
- **Unit fixture** (008): gains the cases in `contracts/measures-iba.md`; `unitContractVersion` 2.
- **Screenshots** (005): ids resolve (FR-015); every recipe screenshot is re-rendered because the
  content changes.
- **001's assumptions**: "approximately 24 hand-authored classic cocktails" and "no search" are
  out of date; a note goes on them now (A18).
