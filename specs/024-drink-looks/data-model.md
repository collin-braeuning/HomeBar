# Data Model: Ice and Several Garnishes in a Drink's Drawing

Nothing the person has saved changes. These are the catalog's look and what each app makes of it. The wire form and
its faults are in [contracts/look.md](./contracts/look.md).

## Look

| Field | Type | When absent |
|---|---|---|
| `glass` | One of the 11 glasses, unchanged | A fault |
| `ice` | An ice | The glass's own ice |
| `garnish` | 0 to 3 garnishes, in order | None |
| `color` | `#RRGGBB`, unchanged | A fault |

The decoder turns an absent `ice` into the glass's own, so the rest of the app always has one:

| Glass | Its own ice |
|---|---|
| `rocks`, `highball`, `mug` | `cubes` |
| `julep` | `crushed` |
| `cocktail`, `martini`, `flute`, `wine`, `goblet`, `hurricane`, `tiki` | `none` |

The default look (CAT-064) is a `cocktail` glass, so it has no ice.

## Ice

`none`, `cubes`, `large`, `crushed`.

## Garnish

| Shape | Fruit | Where |
|---|---|---|
| `peel` | Required | In front |
| `slice` | Required | At the edge, behind |
| `pineapple` | None | At the edge, behind |
| `passion-fruit` | None | At the edge, behind |
| `cherry`, `mint`, `berry` | None | In front |
| `celery` | None | In front, or behind a glass that can't be seen through |
| `salt-rim`, `sugar-rim` | None | On the rim, in front |

Two garnishes are the same when both the shape and the fruit are.

## Fruit

`lemon`, `lime`, `orange`, `grapefruit`. Each has a peel, a rind and a flesh color, kept in one place in the drawings
file (R8).

## From the old values

| Before | After |
|---|---|
| `lemon-peel`, `orange-peel` | `peel` with `lemon` or `orange` |
| `lemon`, `lime`, `orange` | `slice` with that fruit |
| `orange-cherry` | A `slice` with `orange`, then `cherry` |
| The other seven | The same name as the `shape` |

## Shipped looks

- **Pull request 1** gives an `ice` to the 14 drinks in the spec's [The ice](./spec.md#the-ice). The rest don't state
  one, since their glass's own is right.
- **Pull request 2** rewrites every garnish by the table above. No drawing changes.
- **Pull request 3** applies the spec's [The garnishes](./spec.md#the-garnishes) and moves the Bloody Mary to a
  `highball`. It already states `none`, so it gains no ice there.
