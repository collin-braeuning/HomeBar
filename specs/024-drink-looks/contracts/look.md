# Contract: a look with ice and several garnishes

What changes in a recipe's `look`. It becomes part of [catalog-format](../../areas/catalog-format.md) as it is built:
`ice` with format 7, `garnish` as a list with format 8.

```json
"look": {
  "glass": "rocks",
  "ice": "crushed",
  "garnish": [{ "shape": "berry" }, { "shape": "slice", "fruit": "lemon" }],
  "color": "#885978"
}
```

| Key | Required | Value |
|---|---|---|
| `glass` | Yes | Unchanged |
| `ice` | No | `none`, `cubes`, `large` or `crushed`. Absent means the glass's own ice |
| `garnish` | No | A list of up to three. Absent or empty means none |
| `garnish[n].shape` | Yes | `peel`, `slice`, `cherry`, `pineapple`, `berry`, `mint`, `celery`, `salt-rim`, `sugar-rim` or `passion-fruit` |
| `garnish[n].fruit` | For `peel` and `slice` only | `lemon`, `lime`, `orange` or `grapefruit` |
| `color` | Yes | Unchanged |

Every list is closed and matched exactly, case included. Adding a value is a format change.

## Faults

Each skips the recipe (CAT-012). Every bad key is reported, and the paths are sorted as they are today.

| Fault | Path |
|---|---|
| `ice` is `null`, not a string or not listed | `look.ice` |
| `garnish` is `null` or not a list | `look.garnish` |
| `garnish` has more than three items | `look.garnish`, and no item is checked |
| An item isn't an object | `look.garnish[n]` |
| `shape` is absent, `null`, not a string or not listed | `look.garnish[n].shape`, and its `fruit` isn't checked |
| `fruit` on a peel or slice is absent, `null`, not a string or not listed | `look.garnish[n].fruit` |
| `fruit` is present on any other shape, even as `null` | `look.garnish[n].fruit` |
| An item is the same as an earlier one | `look.garnish[n]`, for the later one |
| A salt rim and a sugar rim are both there | `look.garnish[n]`, for the later one |

The last two compare only items with no fault of their own. An unknown key in the look or in an item is ignored
(CAT-004), but in `looks.json` it fails the build (CAT-065).

## Fixtures

- `look-fields.json` gains a good look for each kind of ice, an absent one, an empty list, three garnishes and every
  shape, and a recipe for each fault above. Its `Unknown Key` recipe uses `ice` as the unknown key today, so that
  becomes another word.
- `v6-document.json` and `v7-document.json` are refused.
