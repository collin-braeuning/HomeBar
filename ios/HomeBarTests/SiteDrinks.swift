import Testing

/// One of the 15 drinks from the IBA's site, as 022's spec lists it.
struct SiteDrink: Sendable, CustomTestStringConvertible {
  let name: String
  /// The lines as detail shows them in ml.
  let required: [String]
  let optional: [String]
  /// The ingredients of the required lines.
  let needs: [String]
  var testDescription: String { name }
}

let siteDrinks = [
  SiteDrink(
    name: "Cardinale",
    required: [
      "40 ml Gin",
      "20 ml Dry vermouth",
      "10 ml Campari"
    ],
    optional: [
      "Lemon twist"
    ],
    needs: [
      "Gin",
      "Dry vermouth",
      "Campari"
    ]
  ),
  SiteDrink(
    name: "Chartreuse Swizzle",
    required: [
      "45 ml Green Chartreuse",
      "30 ml Pineapple juice",
      "22.5 ml Lime juice",
      "15 ml Falernum"
    ],
    optional: [
      "Mint leaves",
      "Nutmeg"
    ],
    needs: [
      "Green Chartreuse",
      "Pineapple juice",
      "Lime juice",
      "Falernum"
    ]
  ),
  SiteDrink(
    name: "Don's Special Daiquiri",
    required: [
      "30 ml Jamaican rum or Dark rum",
      "15 ml White rum",
      "15 ml Passion fruit syrup",
      "15 ml Lime juice",
      "15 ml Honey syrup"
    ],
    optional: [
      "Passion fruit half"
    ],
    needs: [
      "Jamaican rum",
      "White rum",
      "Passion fruit syrup",
      "Lime juice",
      "Honey"
    ]
  ),
  SiteDrink(
    name: "Garibaldi",
    required: [
      "45 ml Campari",
      "120 ml Orange juice"
    ],
    optional: [
      "Orange wedge"
    ],
    needs: [
      "Campari",
      "Orange juice"
    ]
  ),
  SiteDrink(
    name: "Gin Basil Smash",
    required: [
      "60 ml Gin",
      "22.5 ml Lemon juice",
      "22.5 ml Simple syrup or Demerara syrup",
      "10 Basil leaves"
    ],
    optional: [],
    needs: [
      "Gin",
      "Lemon juice",
      "Simple syrup",
      "Basil"
    ]
  ),
  SiteDrink(
    name: "Grand Margarita",
    required: [
      "45 ml Tequila blanco",
      "30 ml Grand Marnier",
      "15 ml Lime juice"
    ],
    optional: [
      "Salt rim",
      "Lime slice"
    ],
    needs: [
      "Tequila blanco",
      "Grand Marnier",
      "Lime juice"
    ]
  ),
  SiteDrink(
    name: "IBA Tiki",
    required: [
      "30 ml White rum",
      "30 ml Dark rum",
      "15 ml Amaretto",
      "5 ml Hazelnut liqueur",
      "5 drops Maraschino liqueur",
      "30 ml Passion fruit purée",
      "90 ml Pineapple juice",
      "30 ml Lime juice",
      "1 Fresh ginger slice"
    ],
    optional: [
      "Orange slice",
      "Lime slice",
      "Pineapple slice"
    ],
    needs: [
      "White rum",
      "Dark rum",
      "Amaretto",
      "Hazelnut liqueur",
      "Maraschino liqueur",
      "Passion fruit purée",
      "Pineapple juice",
      "Lime juice",
      "Fresh ginger"
    ]
  ),
  SiteDrink(
    name: "Jungle Bird",
    required: [
      "45 ml Blackstrap rum or Dark rum",
      "22.5 ml Campari",
      "45 ml Pineapple juice",
      "15 ml Lime juice",
      "15 ml Demerara syrup or Simple syrup"
    ],
    optional: [
      "Pineapple wedge"
    ],
    needs: [
      "Blackstrap rum",
      "Campari",
      "Pineapple juice",
      "Lime juice",
      "Demerara syrup"
    ]
  ),
  SiteDrink(
    name: "Missionary's Downfall",
    required: [
      "30 ml White rum",
      "15 ml Peach brandy or Peach schnapps",
      "15 ml Lime juice",
      "30 ml Honey syrup",
      "10 Mint leaves",
      "3 Pineapple chunks"
    ],
    optional: [
      "Mint sprig",
      "Pineapple slice"
    ],
    needs: [
      "White rum",
      "Peach brandy",
      "Lime juice",
      "Honey",
      "Mint",
      "Pineapple"
    ]
  ),
  SiteDrink(
    name: "Passion Fruit Martini",
    required: [
      "50 ml Vanilla vodka",
      "20 ml Passion fruit liqueur",
      "50 ml Passion fruit purée",
      "2 barspoons Vanilla sugar",
      "50 ml Champagne or Prosecco"
    ],
    optional: [
      "Passion fruit half"
    ],
    needs: [
      "Vanilla vodka",
      "Passion fruit liqueur",
      "Passion fruit purée",
      "Vanilla sugar",
      "Champagne"
    ]
  ),
  SiteDrink(
    name: "Pisco Punch",
    required: [
      "60 ml Pisco",
      "22.5 ml Pineapple juice",
      "15 ml Simple syrup or Demerara syrup",
      "15 ml Lemon juice",
      "30 ml Dry white wine",
      "3 Cloves"
    ],
    optional: [],
    needs: [
      "Pisco",
      "Pineapple juice",
      "Simple syrup",
      "Lemon juice",
      "Dry white wine",
      "Cloves"
    ]
  ),
  SiteDrink(
    name: "Rabo de Galo",
    required: [
      "60 ml Cachaça",
      "20 ml Sweet vermouth",
      "15 ml Cynar"
    ],
    optional: [
      "2 drops Angostura bitters",
      "Orange twist"
    ],
    needs: [
      "Cachaça",
      "Sweet vermouth",
      "Cynar"
    ]
  ),
  SiteDrink(
    name: "Remember the Maine",
    required: [
      "60 ml Rye whiskey or Bourbon",
      "22.5 ml Sweet vermouth",
      "15 ml Cherry liqueur",
      "7.5 ml Absinthe"
    ],
    optional: [
      "Lemon twist"
    ],
    needs: [
      "Rye whiskey",
      "Sweet vermouth",
      "Cherry liqueur",
      "Absinthe"
    ]
  ),
  SiteDrink(
    name: "Sherry Cobbler",
    required: [
      "45 ml Amontillado sherry",
      "45 ml Palo Cortado sherry",
      "1 teaspoon Sugar",
      "Orange half wheel",
      "Lemon half wheel"
    ],
    optional: [
      "Raspberries",
      "Blackberries",
      "Orange slice",
      "Lemon slice"
    ],
    needs: [
      "Amontillado sherry",
      "Palo Cortado sherry",
      "Sugar",
      "Orange",
      "Lemon"
    ]
  ),
  SiteDrink(
    name: "Three Dots and a Dash",
    required: [
      "45 ml Rhum agricole",
      "15 ml Aged rum or Gold rum",
      "7.5 ml Falernum",
      "7.5 ml Allspice dram",
      "15 ml Lime juice",
      "15 ml Orange juice",
      "15 ml Honey syrup",
      "2 dashes Angostura bitters"
    ],
    optional: [
      "3 Cocktail cherries",
      "Pineapple chunk"
    ],
    needs: [
      "Rhum agricole",
      "Aged rum",
      "Falernum",
      "Allspice dram",
      "Lime juice",
      "Orange juice",
      "Honey",
      "Angostura bitters"
    ]
  )
]
