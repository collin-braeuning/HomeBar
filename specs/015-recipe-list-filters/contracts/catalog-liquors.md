# Contract: Liquors in the Catalog

Catalog format 11, or the next free version when it is built. It moves into
[catalog-format](../../areas/catalog-format.md) with pull request 2.

```json
{
  "schemaVersion": 11,
  "liquors": [{ "name": "Whiskey", "color": "#FFA24A" }],
  "ingredients": [{ "id": "…", "name": "Bourbon", "category": "spirit", "color": "#FFA24A", "liquor": "Whiskey" }],
  "recipes": []
}
```

## Reading it

| What the document has | What the apps do |
|---|---|
| `liquors` absent, `null` or not a list | No liquors. The catalog loads |
| An entry that isn't an object, or has no `name`, a blank one or one that isn't text | Leave the entry out |
| An entry whose `color` is absent or isn't `#` and six hex digits | Keep it, with the default color `#ABABB0` |
| A second entry with the same `name` | Leave the second out |
| An ingredient with `liquor` absent, `null` or not text, or a name not in the list | No liquor. The ingredient loads |

Names match exactly. None of these is reported or skips anything.

## Checks on the shipped catalog

`make verify-references` fails unless:

- every `spirit` ingredient has a `liquor`, and no other ingredient does;
- every `liquor` is in `liquors`, and every entry there is used by an ingredient;
- every entry has a name of its own and a valid color.

## The data

`specs/data/iba/ingredient-map.json` holds the list and each ingredient's liquor, and `scripts/convert-iba-catalog.py`
writes them to both copies. Which spirit has which is the spec's [table](../spec.md#kinds-of-spirit).

| Liquor | Color | Borrowed from |
|---|---|---|
| Absinthe | `#C3E455` | Absinthe |
| Brandy | `#FF9E74` | Brandy |
| Cachaça | `#4DC3E6` | Cachaça |
| Dark rum | `#EB8E68` | Dark rum |
| Gin | `#45C1DE` | Gin |
| Light rum | `#5BBDEB` | White rum |
| Mezcal | `#90A8EA` | Mezcal |
| Tequila | `#F7D06A` | Tequila reposado |
| Vodka | `#78B4FA` | Vodka |
| Whiskey | `#FFA24A` | Bourbon |
