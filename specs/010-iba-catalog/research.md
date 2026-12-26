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
- **Size.** 90 drinks. The IBA sorts them into three groups, and the dataset's order follows those
  groups. HomeBar uses neither (O9).
- **Fields.** `name`, `category`, `method` (one paragraph), `garnish` (prose, 64 of 90),
  `ingredients[]` with `direction` (the original text), `quantity`, `unit`, `ingredient`.
- **Lines.** 356. Units: ml 285, dash 23, piece 11, bar spoon 9, teaspoon 7, drops 7, top up 6,
  splash 3, tablespoon 2, shot 1, fill up 1, pinch 1.
- **Quantities that aren't whole numbers.** 28 ml lines are halves (22.5 ×17, 7.5 ×8, 52.5 ×2,
  12.5 ×1); `1/2` and `1/4` bar spoon (Tuxedo); `few` (7 lines: 5 drops, 2 dashes, one
  of which is plain water); ranges `6-8`, `5-6`, `2-3` (pieces).
- **Optional in text.** 6 lines say "(optional)": Grand Marnier (Champagne Cocktail), Angostura
  (Horse's Neck), egg white (Illegal, Southside, Ve.N.To, Whiskey Sour).
- **Data quality.** Ingredient names vary in case and wording (168 distinct strings, 167 after
  trimming and NFC, for about 100 things); three use combining accents instead of precomposed letters (`Bénédictine`, `DOM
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
  directions can be, and so can a collection of recipes. Using all 90 drinks is the remaining
  risk; HomeBar leaves out the IBA's three groups and their order to reduce it (O9). Crediting the IBA doesn't replace permission. Before an App
  Store or paid release, ask the IBA or a lawyer.

## R2 — Measures the format can't hold yet

Format 4, whose lines are 008's, allows whole-number amounts and the units `ml` and `dash`. Against the dataset:

| Dataset shape | Lines | format 4 | This feature |
|---|---|---|---|
| whole ml | 257 | yes | unchanged |
| half ml (22.5, 7.5, 12.5, 52.5) | 28 | no | `amount` multiple of 0.5 on ml (A11) |
| dash, whole | 21 | yes | unchanged |
| dash / drops "few" | 7 (one is water, dropped) | no | a number: 2 dashes, 3 drops (O10) |
| drops, whole | 2 | no | `drop` unit |
| bar spoon, teaspoon, tablespoon | 18 | no | spoon units, quarter amounts (Tuxedo ½ and ¼) (A12) |
| shot | 1 | no | `shot` unit |
| splash, pinch | 4 | no | units with no amount |
| top up, fill up | 7 | no | `top` unit with no amount |
| piece, whole | 8 | yes (count) | count |
| piece, range | 3 | no | count, the lower number (O11) |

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
`preparation` (Sugar *cube*, Honey *syrup*, Mint *leaves*), as 002 did with Orange *peel*. A form
that wouldn't read well after the name (*powdered*, *superfine*, *grated*, *half*, cut into wedges)
goes in the steps instead (A29). Juice stays its own ingredient (002). Existing ids are kept whenever the HomeBar ingredient is the same
thing. Result: 118 ingredients, 68 carried over, 50 new. Dropped from today's catalog because no
IBA recipe uses them: Tonic water, Demerara syrup, Elderflower liqueur, Honey-ginger syrup,
Coffee beans, Cucumber, Grapefruit, Olive (A10).

The conversion script MUST normalise dataset names to NFC and trim them before looking them up.

### Ingredient list after the change (118)

| Ingredient | Category | Kept id | IBA names mapped to it |
|---|---|---|---|
| Absinthe | spirit | yes | Absinthe |
| Agave nectar | syrup | yes | Agave Syrup |
| Aged rum | spirit | yes | Aged Rum |
| Amaretto | liqueur | yes | Amaretto |
| Amaro Nonino | liqueur | yes | Amaro Nonino |
| Angostura bitters | bitters | yes | Angostura Bitters; Angostura bitters; Aromatic Bitters |
| Aperol | liqueur | yes | Aperol |
| Apricot brandy | liqueur | new | Apricot Brandy |
| Black pepper | other | new | Pepper |
| Blackberries | garnish | new | (garnish only) |
| Blended Scotch | spirit | yes | Blended Scotch Whisky; Scotch Whisky |
| Bourbon | spirit | yes | Bourbon or Rye Whiskey; Bourbon Whiskey |
| Brandy | spirit | new | Brandy |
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
| Cognac | spirit | yes | Cognac; Cognac or Brandy |
| Cointreau | liqueur | new | Cointreau |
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
| Gold rum | spirit | new | Gold Puerto Rican rum; Gold Rum |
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
| Lime | garnish | yes | Lime cut into small wedges |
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
| Pernod | spirit | new | Pernod |
| Peychaud's bitters | bitters | yes | Peychaud's Bitters |
| Pineapple | garnish | new | (garnish only) |
| Pineapple juice | juice | yes | Fresh Pineapple Juice |
| Pisco | spirit | yes | Pisco |
| Prosecco | other | yes | Prosecco; Sparkling wine |
| Raspberries | garnish | new | (garnish only) |
| Raspberry liqueur | liqueur | new | Raspberry Liqueur |
| Raspberry syrup | syrup | new | Raspberry Syrup |
| Red chili | garnish | new | thin Slices Red Chili Pepper → *slices* |
| Red wine | other | new | Red wine |
| Rhum agricole | spirit | new | Martinique Molasses Rhum |
| Rye whiskey | spirit | yes | Rye Whiskey; Rye Whiskey or Bourbon; Rye Whisky |
| Salt | other | yes | Salt |
| Simple syrup | syrup | yes | Simple Syrup; Simple syrup; Sugar Syrup; Sugar syrup |
| Soda water | mixer | yes | Soda water; Soda Water |
| Sugar | syrup | yes | Powdered Sugar; Sugar; Sugar Cube → *cube*; Superfine Sugar; White Cane Sugar |
| Sugar cane juice | juice | new | Sugar Cane Juice |
| Sweet vermouth | liqueur | yes | Sweet Red Vermouth; Sweet Vermouth |
| Tabasco | other | new | Tabasco |
| Tawny port | other | new | Red Tawny Port Wine |
| Tequila blanco | spirit | yes | 100% Agave Tequila; Tequila; Tequila 100% Agave |
| Tequila reposado | spirit | yes | Tequila Agave 100% Reposado |
| Tomato juice | juice | yes | Tomato Juice |
| Triple sec | liqueur | yes | Triple Sec |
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
| Plain Water | dropped: water goes in the step (A14) |
| Water | dropped: water goes in the step (A14) |

### Notes on individual mappings

- **Apricot Brandy → Apricot brandy**: a liqueur despite the name.
- **Aromatic Bitters → Angostura bitters**: Angostura is the aromatic bitters.
- **Bourbon or Rye Whiskey → Bourbon**: either-or: first choice, step says 'or rye' (A3).
- **Brandy → Brandy**: any brandy; kept apart from Cognac (A25).
- **Brut Champagne or Prosecco → Champagne**: either-or: first choice (A3).
- **Cognac or Brandy → Cognac**: either-or: first choice, step says 'or brandy' (A3).
- **Cointreau → Cointreau**: bought separately from triple sec (A25).
- **Crème de Menthe → Crème de menthe**: Grasshopper: green.
- **Donn's Mix → Donn's mix**: grapefruit and cinnamon syrup; step says how to make it.
- **Elderflower Cordial → Elderflower cordial**: HomeBar's Elderflower liqueur is a different bottle.
- **Fresh Lime → Lime juice**: Hemingway Special and Paloma give ml, so it's juice.
- **fresh Mint sprigs → Mint**: required: muddled.
- **Gold Rum → Gold rum**: bought separately from aged rum (A25).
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
- **Pernod → Pernod**: bought separately from absinthe (A25).
- **Rum → White rum**: Hemingway Special; white rum per IBA's daiquiri family.
- **Rye Whiskey or Bourbon → Rye whiskey**: either-or: first choice (A3).
- **Smirnoff Vodka → Vodka**: brand dropped.
- **Sparkling wine → Prosecco**: Russian Spring Punch; any dry sparkling wine.
- **Tabasco → Tabasco**: brand is the product.
- **White Crème de Menthe → Crème de menthe**: one bottle; colour doesn't change the taste.
- **White Cuban Ron → White rum**: IBA typo for ron/rum.

## R4 — Garnish lines

Rule (A5): each item in the dataset's garnish prose becomes a line, marked optional, with the
first choice where the prose offers one ("orange slice or zest" → Orange, slice). "If requested"
items are left out (Dry Martini's olives), and so is a second form of a garnish already listed (Gin
Fizz's lemon zest beside its lemon slice, Whiskey Sour's orange zest beside its half slice). Garnishes that make the drink what it is are required:
the Brandy Crusta's sugar rim and orange peel (a crusta is defined by them) and the Horse's Neck's
lemon spiral (the drink is named for it). Rims are optional elsewhere, as 008 made them (Margarita's
half salt rim, Lemon Drop Martini's sugar rim). The Pisco Sour's "Amargo bitters" garnish is
recorded as Angostura bitters, optional, since Amargo Chuncho is rarely stocked outside Peru and
Angostura is the usual stand-in. "Maraschino cherry" and "cherry" are HomeBar's Cocktail cherry.

When a garnish repeats an ingredient that is already a required line (mint in the Mint Julep,
Mojito, Southside and Old Cuban), both lines show; 008's rule that a required line wins decides matching.

### Garnish lines (64 drinks, 88 lines)

| Drink | Lines (✱ = required) |
|---|---|
| Alexander | Nutmeg |
| Americano | Orange (slice), Lemon (zest) |
| Aviation | Cocktail cherry |
| Barracuda | Pineapple (slice), Cocktail cherry, Mint (sprig) |
| Bee's Knees | Lemon (zest) |
| Bloody Mary | Celery (stalk), Lemon (wedge) |
| Boulevardier | Orange (zest), Lemon (zest) |
| Bramble | Lemon (slice), Blackberries |
| Brandy Crusta | Sugar (rim) ✱, Orange (peel) ✱ |
| Canchanchara | Lime (wedge) |
| Casino | Lemon (zest), Cocktail cherry |
| Champagne Cocktail | Orange (zest), Cocktail cherry |
| Clover Club | Raspberries |
| Corpse Reviver #2 | Orange (zest) |
| Cosmopolitan | Lemon (twist) |
| Cuba Libre | Lime (wedge) |
| Dark ‘n' stormy | Lime (wedge) |
| Dry Martini | Lemon (peel) |
| French Martini | Lemon (peel) |
| Gin Fizz | Lemon (slice) |
| Grasshopper | Mint (leaf) |
| Hanky Panky | Orange (zest) |
| Horse's Neck | Lemon (spiral) ✱ |
| John Collins | Lemon (slice), Cocktail cherry |
| Lemon drop Martini | Sugar (rim) |
| Long Island Ice Tea | Lemon (slice) |
| Mai-Tai | Pineapple (spear), Mint (leaves), Lime (peel) |
| Manhattan | Cocktail cherry |
| Margarita | Salt (rim) |
| Martinez | Lemon (zest) |
| Mimosa | Orange (twist) |
| Mint Julep | Mint (sprig) |
| Mojito | Mint (sprigs), Lime (slice) |
| Moscow Mule | Lime (slice) |
| Negroni | Orange (slice) |
| New York Sour | Lemon (zest), Cocktail cherry |
| Old Cuban | Mint (sprigs) |
| Old Fashioned | Orange (slice), Cocktail cherry |
| Paloma | Lime (slice) |
| Penicillin | Candied ginger |
| Pina Colada | Pineapple (slice), Cocktail cherry |
| Pisco Sour | Angostura bitters |
| Planter's Punch | Orange (zest) |
| Porto Flip | Nutmeg |
| Russian Spring Punch | Blackberries, Lemon (slice) |
| Rusty Nail | Lemon (zest) |
| Sazerac | Lemon (zest) |
| Sea Breeze | Orange (zest), Cocktail cherry |
| Sex on the Beach | Orange (slice) |
| Singapore Sling | Pineapple (slice), Cocktail cherry |
| Southside | Mint (sprigs) |
| Spicy Fifty | Red chili |
| Spritz | Orange (slice) |
| Stinger | Mint (leaf) |
| Suffering Bastard | Mint (sprigs), Orange (slice) |
| Tequila Sunrise | Orange (slice) |
| Tipperary | Orange (slice) |
| Tommy's Margarita | Lime (slice) |
| Tuxedo | Cocktail cherry, Lemon (zest) |
| VE.N.TO | Lemon (zest), White grapes |
| Vesper | Lemon (zest) |
| Vieux Carrè | Orange (zest), Cocktail cherry |
| Whiskey Sour | Orange (slice), Cocktail cherry |
| Zombie | Mint (leaves) |

## R5 — Names and recipe ids

Rule (A8): the IBA's name, except where its spelling is a typo, all capitals, or missing an
accent. Nine change. The 21 drinks that replace a current recipe keep that recipe's id (A17), so
screenshot scenarios (`recipe-detail` opens the Old Fashioned, `recipe-detail-matched` the
Martini, now Dry Martini) still resolve. Three current recipes leave: Gin and Tonic, Gimlet, Tom
Collins (A7). New ids are UUIDv5, as `data/ingredient-map.json` states, so rerunning the
conversion gives the same ids.

### Recipe names and ids

| IBA name | Shown as | Id |
|---|---|---|
| Alexander | Alexander | new |
| Americano | Americano | new |
| Angel Face | Angel Face | new |
| Aviation | Aviation | new |
| Barracuda | Barracuda | new |
| Bee's Knees | Bee's Knees | new |
| Bellini | Bellini | new |
| Between the Sheets | Between the Sheets | new |
| Black Russian | Black Russian | new |
| Bloody Mary | Bloody Mary | new |
| Boulevardier | Boulevardier | kept from Boulevardier |
| Bramble | Bramble | new |
| Brandy Crusta | Brandy Crusta | new |
| Caipirinha | Caipirinha | new |
| Canchanchara | Canchanchara | new |
| Casino | Casino | new |
| Champagne Cocktail | Champagne Cocktail | new |
| Clover Club | Clover Club | new |
| Corpse Reviver #2 | Corpse Reviver #2 | new |
| Cosmopolitan | Cosmopolitan | kept from Cosmopolitan |
| Cuba Libre | Cuba Libre | new |
| Daiquiri | Daiquiri | kept from Daiquiri |
| Dark ‘n' stormy | Dark 'n' Stormy | kept from Dark and Stormy |
| Dry Martini | Dry Martini | kept from Martini |
| Espresso Martini | Espresso Martini | kept from Espresso Martini |
| Fernandito | Fernandito | new |
| French 75 | French 75 | kept from French 75 |
| French Connection | French Connection | new |
| French Martini | French Martini | new |
| Gin Fizz | Gin Fizz | new |
| Golden Dream | Golden Dream | new |
| Grasshopper | Grasshopper | new |
| Hanky Panky | Hanky Panky | new |
| Hemingway Special | Hemingway Special | new |
| Horse's Neck | Horse's Neck | new |
| Illegal | Illegal | new |
| Irish Coffee | Irish Coffee | new |
| John Collins | John Collins | new |
| KIR | Kir | new |
| Last word | Last Word | kept from Last Word |
| Lemon drop Martini | Lemon Drop Martini | new |
| Long Island Ice Tea | Long Island Iced Tea | new |
| Mai-Tai | Mai Tai | kept from Mai Tai |
| Manhattan | Manhattan | kept from Manhattan |
| Margarita | Margarita | kept from Margarita |
| Martinez | Martinez | new |
| Mary Pickford | Mary Pickford | new |
| Mimosa | Mimosa | new |
| Mint Julep | Mint Julep | new |
| Mojito | Mojito | kept from Mojito |
| Monkey Gland | Monkey Gland | new |
| Moscow Mule | Moscow Mule | kept from Moscow Mule |
| Naked and Famous | Naked and Famous | new |
| Negroni | Negroni | kept from Negroni |
| New York Sour | New York Sour | new |
| Old Cuban | Old Cuban | new |
| Old Fashioned | Old Fashioned | kept from Old Fashioned |
| Paloma | Paloma | new |
| Paper Plane | Paper Plane | kept from Paper Plane |
| Paradise | Paradise | new |
| Penicillin | Penicillin | kept from Penicillin |
| Pina Colada | Piña Colada | new |
| Pisco Sour | Pisco Sour | new |
| Planter's Punch | Planter's Punch | new |
| Porto Flip | Porto Flip | new |
| Ramos Fizz | Ramos Fizz | new |
| Russian Spring Punch | Russian Spring Punch | new |
| Rusty Nail | Rusty Nail | new |
| Sazerac | Sazerac | kept from Sazerac |
| Sea Breeze | Sea Breeze | new |
| Sex on the Beach | Sex on the Beach | new |
| Sidecar | Sidecar | kept from Sidecar |
| Singapore Sling | Singapore Sling | new |
| Southside | Southside | new |
| Spicy Fifty | Spicy Fifty | new |
| Spritz | Spritz | kept from Aperol Spritz |
| Stinger | Stinger | new |
| Suffering Bastard | Suffering Bastard | new |
| Tequila Sunrise | Tequila Sunrise | new |
| Tipperary | Tipperary | new |
| Tommy's Margarita | Tommy's Margarita | new |
| Trinidad Sour | Trinidad Sour | new |
| Tuxedo | Tuxedo | new |
| VE.N.TO | Ve.N.To | new |
| Vesper | Vesper | new |
| Vieux Carrè | Vieux Carré | new |
| Whiskey Sour | Whiskey Sour | kept from Whiskey Sour |
| White Lady | White Lady | new |
| Yellow Bird | Yellow Bird | new |
| Zombie | Zombie | new |

## R6 — Descriptors and steps

Written by hand during implementation, reviewed in the implementation PR, not generated.

- **Descriptor**: one phrase, under about 60 characters, in today's voice ("Whiskey, sugar,
  bitters, and the patience to stir."). The 21 carried-over drinks keep theirs unless the IBA
  recipe makes it wrong (the Daiquiri's would need checking: the IBA's has superfine sugar, not
  syrup).
- **Steps**: short numbered imperatives covering what the IBA method says (build, shake or stir,
  strain, glass, how to apply the garnish), in HomeBar's words. Fix the method's typos. Where a
  line was an either-or between two HomeBar ingredients, say so in the step that uses it ("Add the
  bourbon (or rye)", "Top with Champagne (or Prosecco)").
  Where water was dropped (A14), the step says when to add it. Drinks the IBA builds in the glass
  can still have steps; 001 allows an empty list, but every IBA method has at least one action.
- **Never copied**: no sentence of the dataset's `method` is pasted in. `--check-text` in the
  conversion script reports any run of 8 or more words shared with the dataset's `method` or
  `garnish` (FR-017); a reviewer still reads for close rewording.

## R7 — What else moves

- **Pantry** (002): no migration. Marks on the 68 carried-over ingredients keep working. Marks on
  the 8 dropped ingredients become orphans: hidden, kept, reported once (FR-018).
- **Favorites** (008): a favorite for Gin and Tonic, Gimlet or Tom Collins is kept and ignored (008
  FR-022).
- **Matching** (004, 008): unchanged engine. With 90 recipes the re-match budget (004 SC-002,
  under 16 ms at 24 recipes) was measured on the shipped catalog on 2026-12-25 (T024). Times are
  for one `MatchEngine.match` call in a release build, in ms:

  | Pantry | iOS median | iOS worst | Android median | Android worst |
  |---|---|---|---|---|
  | Empty | 1.7 to 1.8 | 3.7 | 1.5 to 1.8 | 17.2 |
  | Home shelf (9) | 1.7 | 4.9 | 1.4 to 1.5 | 17.8 |
  | Everything (114) | 0.5 | 1.2 | 0.2 | 3.1 |

  - iOS: iPhone 18 Pro simulator, iOS 27.3, on an M2 MacBook Air; 2 passes of 200 per pantry.
  - Android: x86_64 emulator, API 37; 4 passes of 200 per pantry. At least 95% of each pass took
    4.5 ms or less. The slowest run went over 16 ms in 2 of the 12 passes; the cause wasn't traced.
  - The owner accepted the Android result as meeting the budget on 2026-12-25.
  - Debug builds are slower: a median of up to 15.6 ms and a worst of 40.5 ms on iOS, and 4.2 ms and
    53.4 ms on Android.
  - Not measured: a physical device, or the minimum OS versions 004 SC-002 names (iOS 27.1, API 31).
- **Match fixture**: self-contained; doesn't read the shipped catalog. Unchanged.
- **Unit fixture** (008): gains the cases in `contracts/measures-iba.md`; `unitContractVersion` 2.
- **Screenshots** (005): ids resolve (FR-015); every recipe screenshot is re-rendered because the
  content changes.
- **001's assumptions**: "approximately 24 hand-authored classic cocktails" and "no search" are
  out of date; a note goes on them now (A18).
