# Contract: the drawings file

All numbers are on the 120 by 150 grid, with (0, 0) at the top left.

| File | What it is |
|---|---|
| `specs/data/drawings.json` | The source, edited by hand |
| `ios/HomeBar/Resources/drawings.json`, `android/app/src/main/assets/drawings.json` | What the apps ship, made by `make drawings` |

## What the apps read

```json
{
  "drawingsVersion": 1,
  "colors": {
    "lemon": "#F2B600",
    "cherry-stem": { "light": "#7A2A2A", "dark": "#C46A5C" }
  },
  "glasses": {
    "rocks": {
      "shapes": [
        { "path": "M10 34h100l-7 100a7 7 0 0 1-7 6H24a7 7 0 0 1-7-6z", "paint": "glass" },
        { "rect": [30, 50, 34, 34], "corner": 5, "turn": -12, "paint": "ice" }
      ],
      "rim": { "left": 10, "right": 110, "top": 34 },
      "places": { "slice": [92, 35], "cherry": [77, 32] },
      "sized": { "slice": [ { "circle": [0, 0, 22], "paint": "rind" } ] },
      "behind": ["lemon", "lime", "orange"]
    }
  },
  "shapes": {
    "cherry": [ { "path": "M0 0C-2-13 4-22 15-25", "paint": "cherry-stem", "stroke": 3.5, "round": true } ]
  },
  "garnishes": {
    "orange-cherry": [
      { "shape": "slice", "at": "slice", "colors": { "rind": "orange", "flesh": "orange-flesh" } },
      { "shape": "cherry", "at": "cherry-beside-slice" }
    ]
  }
}
```

The numbers here are examples. The real ones are today's.

### A shape

Exactly one of `path` (SVG path data), `rect` (`[x, y, width, height]`) or `circle` (`[x, y, radius]`), and a
`paint`.

| Key | Means | If absent |
|---|---|---|
| `corner` | A rectangle's corner radius | Square corners |
| `turn` | Degrees clockwise a rectangle is turned about its own center, or about `about` | Not turned |
| `about` | The point `turn` goes around, `[x, y]` | The rectangle's center |
| `stroke` | The shape is an outline this wide | Filled |
| `round` | The outline's ends are round | Flat |

### Paint

| Value | Color |
|---|---|
| `glass` | White, or in dark the mix the app works out over the drink's dark header shade |
| `liquid`, `ice`, `stem` | The look's color and the two shades the drawing takes from it (CAT-066) |
| A name in the garnish's `colors` | The named color it maps to |
| A name in the file's `colors` | That color |

### A glass

- `shapes`: drawn in order.
- `rim`: the glass's top edge. The apps' tests use it to check that a garnish reaches it.
- `places`: the point each garnish shape is moved to.
- `sized`: garnish shapes that depend on this glass, around their own point: `slice`, `peel`, `salt-rim`, `sugar-rim`
  and `celery`. A shape is in every glass's `sized` or in the file's `shapes`, never both.
- `behind`: garnishes drawn before the glass, each one listed. The rest are drawn after it.

## What only the source has

Per glass, in place of `sized`: `sliceRadius`, `peelScale` and `celeryDegrees`. The script
turns them, and the rim, into shapes with today's rules:

| Shape | Rule |
|---|---|
| `slice` | A circle of the radius in `rind`, one of 0.8 of it in `flesh`, and four lines across that in `rind`, 2.4 wide, 45 degrees apart |
| `peel` | One curl, scaled, 7 times the scale wide |
| `celery` | A stalk that leans by the angle and reaches 30 to the right, two veins and a leaf |
| `salt-rim` | A band 4 past the rim on each side, and about one coarse grain for every 9 units |
| `sugar-rim` | A band 4 past the rim on each side, and about one fine grain for every 8 units, at least 5, in two rows |

Numbers are written with at most 4 decimals. The exact constants are in `Garnishes.swift` and `Garnishes.kt` today,
and move into the script.

## Faults

The apps treat any fault as an unreadable file. The check names each one.

- Not JSON, or `drawingsVersion` missing or not 1.
- A shape with none or more than one of `path`, `rect` and `circle`, a path the reader can't read, a wrong count of
  numbers, or a paint that is neither a role nor a named color.
- A glass or garnish in CAT-062 that is missing, or one that isn't in CAT-062.
- A garnish that uses a shape or a place some glass doesn't have.
- A color that isn't `#` and six hex digits.

A change to what the file means takes the next version, in both apps, in one pull request. A changed shape, position
or color does not.
