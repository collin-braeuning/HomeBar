# Data Model: The 15 IBA Drinks HomeBar Doesn't Have

No type, stored data or format changes. The catalog gains entries.

## New ingredients

| Name | Category | Id |
|---|---|---|
| Allspice dram | `liqueur` | `54bdc2b1-2902-528c-bc04-38de7da2d3db` |
| Amontillado sherry | `other` | `db8d1841-f6ec-5b2b-ac3a-2ee942a9ddc9` |
| Basil | `garnish` | `ba020754-823a-5923-a94b-f772bb02e12f` |
| Blackstrap rum | `spirit` | `0a2f7a4d-5898-5100-9429-de1cf9099b26` |
| Cloves | `other` | `820d957c-407f-52bd-8c2b-91fd8674ab28` |
| Cynar | `liqueur` | `6caab162-e09e-560f-974d-fdd65c90417a` |
| Hazelnut liqueur | `liqueur` | `148a0aef-3550-5fe2-af68-1ba0e855c1c1` |
| Palo Cortado sherry | `other` | `7621864c-2c37-5fda-82d2-ab382751244c` |
| Passion fruit | `garnish` | `7c6781ec-612f-5122-b45e-140cc9edbafd` |
| Passion fruit liqueur | `liqueur` | `a8dee75d-dcd5-5e3a-bdf3-bf7cd6f87668` |
| Passion fruit purée | `other` | `8e142492-4076-5f2d-9671-173a92764f47` |
| Passion fruit syrup | `syrup` | `91df99d3-cb5d-5f80-a1e7-f227e3c75aab` |
| Vanilla sugar | `syrup` | `b9abdfe1-12ae-5f71-92d4-66668e1ee923` |

## How the lines are encoded

The amounts are in [spec.md](./spec.md#the-lines). These are the cases that aren't a plain amount and unit:

| Line | Ingredient | Amount | Unit | Preparation |
|---|---|---|---|---|
| Honey syrup | Honey | in ml | `ml` | `syrup` |
| Basil 10 leaves | Basil | 10 | none | `leaves` |
| Mint 10 leaves | Mint | 10 | none | `leaves` |
| Pineapple 3 chunks | Pineapple | 3 | none | `chunks` |
| Cloves 3 | Cloves | 3 | none | none |
| Fresh ginger 1 slice | Fresh ginger | 1 | none | `slice` |
| Orange or Lemon half wheel | Orange, Lemon | none | none | `half wheel` |
| Maraschino liqueur 5 drops | Maraschino liqueur | 5 | `drop` | none |
| Champagne (on the side) | Champagne | 50 | `ml` | none; the steps say it |
| Passion fruit half | Passion fruit | none | none | `half` |
| Cocktail cherry 3 | Cocktail cherry | 3 | none | none |
| Other garnishes | as named | none | none | the cut, where the spec names one |

Only the Rabo de Galo's Angostura bitters and the garnish lines are optional.
