# The app icon

Three glasses on a counter: a martini glass, a tall glass and a coupe. Collin picked it on 2026-12-29 and
approved every version here as drawn. These are the finished files and the values behind them.

![Light, dark, tinted and one-color](sheet/looks.png)

## The files

| File | Used for | Size and format | Goes in |
|---|---|---|---|
| [`ios/AppIcon.appiconset/`](ios/AppIcon.appiconset) | Home screen and App Store: light, dark and tinted | Three 1024 × 1024 PNGs and `Contents.json` | `ios/HomeBar/Resources/Assets.xcassets/AppIcon.appiconset/`, replacing the empty one |
| [`ios/icon-composer-layers/`](ios/icon-composer-layers) | The layered icon for Liquid Glass (optional) | 11 SVGs, 1024 × 1024, in three folders | Icon Composer, on a Mac |
| [`android/res/drawable/`](android/res/drawable) | Background, foreground and one-color layers | Three vector drawables, 108 × 108 dp | `android/app/src/main/res/drawable/` |
| [`android/res/mipmap-anydpi-v26/ic_launcher.xml`](android/res/mipmap-anydpi-v26/ic_launcher.xml) | Joins the three layers | XML | `android/app/src/main/res/mipmap-anydpi-v26/` |
| [`google-play/play-store-icon-512.png`](google-play/play-store-icon-512.png) | Google Play listing | 512 × 512, 32-bit PNG, opaque | Play Console, not the app |
| [`masters/`](masters) | Editing the drawing | SVG | Stays here |

The app needs iOS 27.1 and Android 12 (API 31), so neither platform needs older icon sizes.

## Measurements

![Measurements](sheet/measurements.png)

- **iOS:** a full 1024 × 1024 square. The system rounds the corners. The stripes meet at x = 374 and 650. The
  glasses run from x = 76 to 942 and from y = 268 to the counter at y = 760.
- **Android:** 108 × 108 dp. A phone's mask shows the middle 72 dp, and never cuts into the middle 66 dp circle.
  The drawing is 8% smaller than on iOS so that every glass stays in that circle: the farthest point is
  31.9 dp from the center, and the limit is 33.

## Colors

All sRGB. Dark and tinted are the iOS appearances. Android's one-color layer has no colors of its own, because
the system tints it.

| Part | Light | Dark | Tinted |
|---|---|---|---|
| Left stripe | `#FFC2B3` | `#612F29` | `#1E1E1E` |
| Middle stripe | `#FFD974` | `#5F451E` | `#303030` |
| Right stripe | `#B5E5D2` | `#1F493F` | `#1E1E1E` |
| Left counter | `#F58A75` | `#A34234` | `#444444` |
| Middle counter | `#F2AF3D` | `#9D6C1F` | `#5C5C5C` |
| Right counter | `#5DBB9D` | `#21735D` | `#444444` |
| Glasses | `#FFFFFF` | `#FFF8F0` | `#FFFFFF` |
| Martini drink | `#E8553F` | `#F26B54` | `#8A8A8A` |
| Tall drink | `#DB8A12` | `#EFA22F` | `#8A8A8A` |
| Coupe drink | `#1F8A6D` | `#35B892` | `#8A8A8A` |
| Ice | `#F6C36A` | `#FFD893` | `#D6D6D6` |

`AppIcon-dark.png` has a see-through background, as Apple asks, so iOS's own dark background shows through it.
Its stripes are `#E8553F`, `#E0951F` and `#24A07E` at 34% and its counter the same three at 66%. The dark values
in the table are how that looks over `#1C1C1E`; use them in Icon Composer.

## Layers

![Layers](sheet/layers.png)

In `icon-composer-layers`, each folder becomes a group and the numbers run from back to front. There is one file
per color because Icon Composer changes the color of a whole layer.

In `AppIcon.icon` the glass effect is off for the background group, so no lines show between the stripes, and
the other layers use the system defaults.

## In use

![Shapes and real sizes](sheet/previews.png)

The tinted previews are an approximation. The system does the tinting.

## What the platforms ask for

Read on 2026-12-29:

- Apple: [App icons](https://developer.apple.com/design/human-interface-guidelines/app-icons),
  [asset catalog](https://developer.apple.com/documentation/xcode/configuring-your-app-icon),
  [Icon Composer](https://developer.apple.com/documentation/xcode/creating-your-app-icon-using-icon-composer)
- Android: [adaptive icons](https://developer.android.com/develop/ui/compose/system/icon_design_adaptive)
- Google Play: [icon specifications](https://developer.android.com/distribute/google-play/resources/icon-design-specifications)

The files follow these pages but haven't been built in Xcode or Android Studio yet. The image files carry
Content Credentials metadata saying that Claude provided them.
