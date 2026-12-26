# Contract: Recipe Detail Columns (014)

**Spec**: [../spec.md](../spec.md) (FR-010 to FR-016) | **Research**: [R4](../research.md#r4--the-two-column-decision)
| **Builds on**: [002's layout.md](../../002-ingredient-pantry/contracts/layout.md), whose rules on
reading a hinge apply here unchanged.

The decision, on both platforms, of whether recipe detail is one column or two, and where the two
columns end. Like 002's ingredient grid, the decision is a pure function of reported geometry, so
it can be asserted by a shared fixture; that the pixels then clear the hinge is evidenced by the
gate 6 screenshots, not by a unit test (002 `layout.md`, "What is NOT asserted by tests").

## Inputs

- `areaWidth`: the width the recipe detail is given, in points (iOS) or dp (Android). This is the
  recipe's own area: the whole window today, the detail pane once #7 puts the list beside it. It
  is never a device name, model or screen constant (constitution III).
- `contentWidth`: `areaWidth` less the detail's existing 16 of padding on each side
  (`areaWidth − 32`). Coordinates below are in **content space**: x = 0 is the content's leading
  edge, after padding, as in 002.
- `fold`: at most one reported region, already filtered as 002 `layout.md` says (iOS: an active
  `ReservedRegion` of kind `.division` or `.occlusion` that is taller than wide; Android: a
  `FoldingFeature` that `splitsColumns()`: separating, `FULL` occlusion, `VERTICAL`), given as
  `minX` and `maxX` in content space. Absent when none qualifies.
- `hasSteps`: whether the recipe has at least one step.

## The decision

```
breakpoint = 600          (window size class compact/medium boundary, both platforms)
gap        = 24           (between columns when no hinge separates them)
minSide    = 280          (002's minimum cell width, for a side the hinge leaves)

foldApplies = fold present
              and fold.maxX > 0 and fold.minX < contentWidth           (it crosses the content)
              and fold.minX ≥ minSide and contentWidth − fold.maxX ≥ minSide

if foldApplies:
    split(leading = fold.minX, gutter = fold.maxX − fold.minX, trailing = contentWidth − fold.maxX, atHinge = true)
else if areaWidth ≥ breakpoint:
    split(leading = (contentWidth − gap) / 2, gutter = gap, trailing = (contentWidth − gap) / 2, atHinge = false)
else:
    single
```

A `split` places, in order: the ingredients section (heading, the unit control and quantity, the
lines) in the leading column, then the steps section (heading and steps) in the trailing column if
`hasSteps`. With no steps the trailing column is empty space (spec FR-014): the ingredients keep
the leading column's width. `single` is today's one column: ingredients, then steps.

Above the columns, full width and unchanged: the name, the descriptor and the match status line.
Below the columns, full width: anything that ends the screen (the source line).

**At a hinge** (`atHinge`), those lines are no wider than `leading` and wrap there, above and below the
columns alike, so no text crosses the hinge (constitution III; decisions A29). They stay full width in
every other layout.

A fold the platform doesn't report as active, such as an iPhone Duo opened flat, is not a boundary
(002 `layout.md`): the width rule decides, and content may cross the flat crease.

**Invariant**: in every `split`, `leading + gutter + trailing = contentWidth` exactly. As in 002,
spacing is never added beside a hinge gutter.

**Known limit** (same shape as 002's): a hinge that crosses the content but leaves a side under
280 is ignored, and the width rule then decides, which can draw beneath it. No shipping device
produces such a window. Recorded, not designed for.

Text size does not enter the decision (decisions A17). At the breakpoint each column is 272 wide
(`(568 − 24) / 2`); text wraps and nothing has a fixed height.

## The controls row

Inside the ingredients section, before the lines:

- The unit control (when `hasVolume`) is as wide as its options need, capped at the section's
  width. It never fills the width by default (spec FR-010).
- The quantity control (when `hasAmount`) follows it on the same line if both fit in the section's
  width at the current text size; otherwise it wraps onto its own line below the unit control
  (FR-011). Neither is clipped. With only one of the two, it stands alone at the leading edge.
- On iOS this is a `ViewThatFits(in: .horizontal)` over a horizontal and a vertical arrangement;
  on Android a `FlowRow`. Both are each platform's own wrapping layout, not a shared abstraction
  (constitution III).

## Reading order

In a `split`, each column is its own accessibility container (iOS `.accessibilityElement(children:
.contain)` on each column; Android `Modifier.semantics { isTraversalGroup = true }` on each column),
so VoiceOver and TalkBack read the whole leading column, controls first, before the trailing one,
never across by visual row (FR-016).

## Fixture: `specs/contracts/fixtures/detail-layout-cases.json` (new)

```json
{
  "note": "Shared cases for 014 contracts/detail-layout.md. Widths in points/dp; fold in content space.",
  "breakpoint": 600, "gap": 24, "minSide": 280, "padding": 16,
  "cases": [
    { "name": "...", "areaWidth": 1032, "fold": { "minX": 0, "maxX": 0 } | null, "hasSteps": true,
      "expected": { "layout": "single" }
                | { "layout": "split", "leading": 488, "gutter": 24, "trailing": 488, "atHinge": false } }
  ]
}
```

| name | areaWidth | fold (content space) | hasSteps | expected |
|---|---|---|---|---|
| `phone-portrait-single` | 402 | — | yes | single |
| `just-below-breakpoint-single` | 599 | — | yes | single |
| `at-breakpoint-split` | 600 | — | yes | split 272 / 24 / 272 |
| `ipad-split` | 1032 | — | yes | split 488 / 24 / 488 |
| `android-expanded-split` | 1333 | — | yes | split 638.5 / 24 / 638.5 |
| `no-steps-leading-only` | 1032 | — | no | split 488 / 24 / 488, trailing empty |
| `vertical-fold-splits-at-fold` | 800 | 380–400 | yes | split 380 / 20 / 368 |
| `asymmetric-fold-not-centred` | 800 | 450–470 | yes | split 450 / 20 / 298 |
| `fold-side-too-narrow-ignored` | 800 | 600–620 | yes | split 372 / 24 / 372 (width rule; known limit) |
| `fold-outside-content-ignored` | 800 | 800–820 | yes | split 372 / 24 / 372 |
| `fold-narrow-area-single` | 590 | 270–290 | yes | single (left side 270 < 280, area < 600) |
| `fold-and-no-steps` | 800 | 380–400 | no | split 380 / 20 / 368, trailing empty |

`hasSteps` never changes the widths (a recipe with no steps keeps the leading column, FR-014); the
two `no-steps` / `fold-and-no-steps` cases pin that. Whether the trailing column draws the steps is
the view's job and is asserted by the accessibility tests (T033, T034).

Both platforms' suites load the file from `specs/` directly (no copy) and assert every case and the
sum invariant on every split. `atHinge` is true in exactly the three cases that split at the fold:
`vertical-fold-splits-at-fold`, `asymmetric-fold-not-centred` and `fold-and-no-steps`. `scripts/verify-expectations.py` gains an `EXCLUSIONS` entry for it,
as it has for `fold-cases.json` (it is a layout table, not a catalog document).
