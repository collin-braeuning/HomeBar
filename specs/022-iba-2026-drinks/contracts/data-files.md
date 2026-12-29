# Contract: the data files and their checks

What changes in `specs/data/iba/`, `scripts/convert-iba-catalog.py` and `scripts/verify-references.py`. The
catalog itself stays at format 6.

## `iba-site-lines.json` (new)

The 15 drinks as the IBA's site lists them. `iba-lines.json` stays exactly what `--extract` makes from the 2023
dataset, so the two sources can't be mixed up.

```json
{
  "list": "https://iba-world.com/cocktails/all-cocktails/",
  "read": "2026-12-28",
  "drinks": [
    {
      "iba": "Rabo de Galo",
      "page": "https://iba-world.com/iba-cocktail/rabo-de-galo/",
      "lines": [
        { "quantity": "20", "unit": "ml", "ingredient": "Sweet Vermouth Cinzano Rosso", "optional": false }
      ]
    }
  ]
}
```

- Drinks are A to Z by `iba`. `lines` has the shape and the unit words `iba-lines.json` has.
- `ingredient` is the IBA's wording, brand included (FR-009). Nothing else from the page is kept.
- `quantity` and `unit` are the IBA's, except that a missing unit is written `ml` (IBA Tiki's two juices), and
  `3 to 4` is written `3-4`.

## The other files

| File | Change |
|---|---|
| `ingredient-map.json` | An entry for each new IBA wording, and the 13 new ingredients. `ids` also names the `iba-2026/` prefix |
| `recipes.json` | The 15, in A to Z place by display name. `Porn Star Martini` has the name `Passion Fruit Martini` |
| `garnish-lines.json` | The garnish lines in the spec's table |
| `recipe-text.json` | The words in [drinks.md](./drinks.md), and an `updatedAt` later than `2026-12-29T00:00:00Z` |
| `looks.json` | The looks in [drinks.md](./drinks.md), in catalog order |

- A new ingredient's id is UUIDv5 of its name, as today. A new recipe's is UUIDv5 of `iba-2026/` and the IBA's name.
- **`"countInPreparation": true`**, a new optional key on an `ingredient-map.json` line: the preparation says
  how much, so the line gets no amount. Only `Orange Wheel` and `Lemon Wheel` have it, for the Sherry Cobbler's
  `1/2`, with the preparation `half wheel`. It is only allowed on a count, and needs a preparation. Any other
  fraction of a count still fails.

## `convert-iba-catalog.py`

- Reads both line files. A drink in both fails, and so does a drink in either that another data file lacks.
- The source's edition is `2023` for a drink in `iba-lines.json` and `2026` for one in `iba-site-lines.json`.
  Name and link are the same.
- `iba-site-lines.json` fails when `read` isn't a date like `2026-12-28`, or when a `page` isn't an `https`
  address on `iba-world.com`. It also fails on a key the example above doesn't have, so none of a page's prose
  gets in (FR-009).
- `--check-text --pages DIR` compares the words of the 15 with saved copies of their pages, one
  `<last part of the page address>.html` each. It fails when a page is missing. It works with `--dataset PATH`,
  without it, or beside it. The pages are never committed.
- `--extract` doesn't change.

## `verify-references.py`

One source name may have several editions (CAT-057, item 7). One spelling per source is still checked. A wrong
edition can't reach the catalog, because the script writes it from the file a drink is in and
`verify-conversion` fails on any hand edit.
