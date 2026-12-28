# Contract: a drink's shades

How both apps work out a drink's shades from its one color ([look.md](./look.md#shades)). It becomes part
of [catalog-format](../../areas/catalog-format.md) in phase 3, with its fixture.

## The rule

1. Read the color as sRGB and convert it to CIELAB (D65).
2. Keep its hue. Set the lightness (L*) from the table. Set the chroma to the color's own or the table's
   limit, whichever is smaller.
3. If the result is outside sRGB, scale the chroma down in steps of 1% until it fits, to 0 if needed. Each
   linear channel may be over or under by 0.0001, and is then clamped.
4. Round each channel to the nearest whole number from 0 to 255, halves up.

A color with a chroma of 0 has no hue, so all its shades are grey.

| Shade | Light: L*, chroma limit | Dark: L*, chroma limit |
|---|---|---|
| `card` | 96, 12 | 9, 12 |
| `header` | 88, 35 | 26, 35 |
| `text` | 9, 20 | 93, 12 |
| `quietText` | 30, 25 | 80, 18 |
| `strong` | 39, 60 | 76, 60 |
| `ownedRow` | 92, 20 | 20, 22 |

| Shade | Both appearances: L*, chroma limit |
|---|---|
| `ice` | The color's own L* plus 45% of the way to 100, 45 |
| `stem` | 67, 35 |

## Constants

Use double precision, and these values, so the two apps agree.

- sRGB to linear: `v / 12.92` up to 0.04045, else `((v + 0.055) / 1.055) ^ 2.4`. Back: `12.92 v` up to
  0.0031308, else `1.055 v ^ (1 / 2.4) - 0.055`.
- White: 0.95047, 1, 1.08883. CIELAB's ε is 216 / 24389 and its κ is 24389 / 27.

| Linear RGB to XYZ | R | G | B |
|---|---|---|---|
| X | 0.4124564 | 0.3575761 | 0.1804375 |
| Y | 0.2126729 | 0.7151522 | 0.0721750 |
| Z | 0.0193339 | 0.1191920 | 0.9503041 |

| XYZ to linear RGB | X | Y | Z |
|---|---|---|---|
| R | 3.2404542 | -1.5371385 | -0.4985314 |
| G | -0.9692660 | 1.8760108 | 0.0415560 |
| B | 0.0556434 | -0.2040259 | 1.0572252 |

## Examples

| Color | | `card` | `header` | `text` | `quietText` | `strong` | `ownedRow` | `ice` | `stem` |
|---|---|---|---|---|---|---|---|---|---|
| `#E8412C` | Light | `#FFF1ED` | `#FFD3C9` | `#301003` | `#693A30` | `#A73221` | `#FFE2DB` | `#FF9D87` | `#DD8F7E` |
| | Dark | `#28140F` | `#692A1E` | `#FFE6E0` | `#E8BDB2` | `#FFA490` | `#4C251D` | the same | the same |
| `#000000` | Light | `#F3F3F3` | `#DDDDDD` | `#191919` | `#474747` | `#5C5C5C` | `#E8E8E8` | `#6A6A6A` | `#A3A3A3` |
| | Dark | `#191919` | `#3E3E3E` | `#EBEBEB` | `#C6C6C6` | `#BBBBBB` | `#303030` | the same | the same |

## The fixture

`specs/contracts/fixtures/shade-cases.json` lists colors with all their shades: a pale, a mid and a dark
drink, black, white, a grey, and saturated red, yellow, green and blue. Both apps match every channel to
within 1, because the last bit of a power function can differ between them.

Changing a number in the first two tables changes the fixture and both apps in one pull request. It isn't a
catalog format change, because no document changes.
