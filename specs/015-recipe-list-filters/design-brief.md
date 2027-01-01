# Design request: recipe filter sheet for HomeBar

HomeBar is a cocktail app with two native versions: iOS (SwiftUI) and Android (Jetpack
Compose, Material 3). It lists 105 cocktails, grouped by what you can make with the bottles
you own. We're adding filters. Please design the filter sheet, and the recipe list's top area
that opens it. The [screenshots](#how-it-looks-today) show how the app looks today.

## How it looks today

More are in [docs/screenshots](../../docs/screenshots/).

**iPhone, recipe list**

![iPhone, recipe list](../../docs/screenshots/ios_402pt_recipe-list-compact-matched.png)

**Android, recipe list**

![Android, recipe list](../../docs/screenshots/android_411dp_recipe-list-compact-matched.png)

**iPhone, Ingredients with a search on**

![iPhone, Ingredients with a search on](../../docs/screenshots/ios_402pt_ingredient-list-compact-search.png)

**iPhone, recipe list in dark**

![iPhone, recipe list in dark](../../docs/screenshots/ios_402pt_recipe-list-compact-matched-dark.png)

## Recipe list (top area)

- A search field, "Search recipes". It finds drinks by name only.
- A Filter button. It replaces today's Favorites button. It needs an "on" state that doesn't
  rely on color alone, and room for the number of filters that are on.
- While a filter or search is on, a line reads "Showing 19 of 105 recipes" with a
  "Clear filters" button. It stays in view as the list scrolls. The Ingredients screenshot
  already has this pattern.
- When nothing matches: "No matches" and "Clear filters".

## Filter sheet, top to bottom

1. "Cancel" (closes the sheet and drops the changes) and "Clear all" (turns everything in the
   sheet off and keeps it open).
2. A "Favorites" toggle.
3. A "Liquors" section. Pick any number; a drink with any of them matches:
   Absinthe, Brandy, Cachaça, Dark rum, Gin, Light rum, Tequila and mezcal, Vodka, Whiskey
4. An "Ingredients" section with its own search field, "Search ingredients", fully separate
   from the recipe search. 134 ingredients, each only a name and a checkbox. Pick any number;
   a drink must use all of them.
5. A full-width button that always stays at the bottom: "Show 19 drinks". The number changes
   with every choice. The list changes only when this is pressed. It also works at
   "Show 0 drinks" and "Show 1 drink".

## Questions for you to answer

1. **Ingredient layout:** one or two per row? We lean towards two. Long names must wrap, never
   be cut off: "Worcestershire sauce", "Passion fruit liqueur", "Elderflower cordial".
2. **Grouping:** one A to Z list, or grouped by category? The categories are Spirit (31),
   Liqueur (33), Mixer (7), Juice (8), Syrup (14), Bitters (3), Garnish (16), Other (22).
3. **Liquors:** pills, tiles or checkboxes? They should be quick to tap and look different
   from the ingredients.
4. **Overlap:** Gin is both a liquor and an ingredient. The liquor "Gin" also covers Old Tom
   gin; the ingredient is only Gin. How do we keep that from being confusing?
5. **Either or both:** liquors match any, ingredients match all. Does the sheet need to say so,
   and how, in very few words?
6. **Hidden choices:** how does someone see what they've picked once it's scrolled away or
   hidden by the ingredient search?

Please show two or three different directions for the sheet on iPhone first, and say which you
recommend. Then finish the chosen one in the states below.

## Look and feel

- Playful, bright and light. Color comes only from drinks and ingredients. The page, text and
  controls are black, white and grey, and a control that is on is filled with the text color.
- No other accent color. No outlines around icons.
- Each platform uses its own controls: a native iOS sheet, and a Material 3 bottom sheet. They
  don't have to match pixel for pixel. Fonts are SF Pro on iOS and Roboto on Android.
- Corners: recipe cards 22, ingredient tiles 20. Side margins 16.

| Color | iOS light | iOS dark | Android light | Android dark |
|---|---|---|---|---|
| Page | #FFFFFF | #000000 | #FFFFFF | #121317 |
| Panel | #F5F5F8 | #1C1C1F | #F5F5F8 | #1D1E23 |
| Field | #EFEFF2 | #1C1C1F | #EFEEF3 | #24252B |
| Text, and "on" fill | #17171B | #F5F5F7 | #1B1B1F | #ECEBF2 |
| Text on that fill | #FFFFFF | #15160F | #FFFFFF | #15160F |
| Quiet text | #5B5B63 | #A8A8B2 | #5B5B63 | #A8A8B2 |
| Empty checkbox or ring | #77777F | #92929C | #77777F | #92929C |

Ingredient colors, if you use any: Absinthe #C3E455, Brandy #FF9E74, Cachaça #4DC3E6,
Dark rum #EB8E68, Gin #45C1DE, White rum #5BBDEB, Tequila reposado #F7D06A, Vodka #78B4FA,
Bourbon #FFA24A.

## Must work

- Text contrast of at least 4.5:1, and 3:1 for checkboxes and icons that carry meaning.
- Nothing is shown by color alone.
- Tap targets of at least 44 x 44 pt on iOS and 48 x 48 dp on Android.
- The largest text sizes: nothing cut off. Two columns may become one.
- Wide screens, where the list sits beside an open recipe, and foldables, where no choice may
  sit under the hinge.

## Screens to deliver

Phone sizes: iPhone 402 x 874 and Android 411 x 914, in light and dark.

1. Recipe list with no filters
2. Recipe list with filters on
3. Sheet just opened, nothing chosen: "Show 105 drinks"
4. Sheet with Whiskey, Gin and Lemon juice chosen: "Show 19 drinks"
5. Sheet scrolled down into the ingredients
6. Ingredient search for "rum" (8 results), and a search that finds nothing
7. Sheet at a very large text size
8. Sheet on an iPad or unfolded phone

Also include spacing, text sizes, corner sizes, and the selected, unselected and pressed states.

## All 134 ingredient names

- **Spirit (31):** Absinthe, Aged rum, Blackstrap rum, Blended Scotch, Bourbon, Brandy, Cachaça, Calvados, Cognac, Cuban aguardiente, Dark rum, Demerara rum, Gin, Gold rum, Grappa, Irish whiskey, Islay Scotch, Jamaican rum, Mezcal, Old Tom gin, Overproof rum, Pernod, Pisco, Rhum agricole, Rye whiskey, Tequila blanco, Tequila reposado, Vanilla vodka, Vodka, Vodka citron, White rum
- **Liqueur (33):** Allspice dram, Amaretto, Amaro Nonino, Aperol, Apricot brandy, Bénédictine, Campari, Cherry liqueur, Coffee liqueur, Cointreau, Crème de cacao, Crème de cassis, Crème de menthe, Crème de mûre, Crème de violette, Cynar, Drambuie, Dry vermouth, Fernet-Branca, Galliano, Grand Marnier, Green Chartreuse, Hazelnut liqueur, Lillet Blanc, Maraschino liqueur, Orange curaçao, Passion fruit liqueur, Peach brandy, Peach schnapps, Raspberry liqueur, Sweet vermouth, Triple sec, Yellow Chartreuse
- **Mixer (7):** Coffee, Cola, Espresso, Ginger ale, Ginger beer, Grapefruit soda, Soda water
- **Juice (8):** Cranberry juice, Grapefruit juice, Lemon juice, Lime juice, Orange juice, Pineapple juice, Sugar cane juice, Tomato juice
- **Syrup (14):** Agave nectar, Chamomile cordial, Demerara syrup, Donn's mix, Elderflower cordial, Falernum, Grenadine, Honey, Orgeat, Passion fruit syrup, Raspberry syrup, Simple syrup, Sugar, Vanilla sugar
- **Bitters (3):** Angostura bitters, Orange bitters, Peychaud's bitters
- **Garnish (16):** Basil, Blackberries, Candied ginger, Celery, Cocktail cherry, Coffee beans, Fresh ginger, Lemon, Lime, Mint, Orange, Passion fruit, Pineapple, Raspberries, Red chili, White grapes
- **Other (22):** Amontillado sherry, Black pepper, Celery salt, Champagne, Cloves, Coconut cream, Dry white wine, Egg white, Egg yolk, Heavy cream, Nutmeg, Orange flower water, Palo Cortado sherry, Passion fruit purée, Prosecco, Red wine, Salt, Tabasco, Tawny port, Vanilla extract, White peach purée, Worcestershire sauce
