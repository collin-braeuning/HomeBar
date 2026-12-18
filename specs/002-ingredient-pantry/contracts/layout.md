# Contract: Layout at Both Postures

## The hinge is where the API says it is

A layout that avoids a fold MUST derive the split from the **reported geometry** of the fold, and
MUST NOT assume where it is. On Android that is `FoldingFeature.bounds`; on iOS it is the `frame`
and `margins` of a `ReservedRegion` whose `kind` is `.division`, read from a `GeometryProxy`:

```swift
// iOS 27.1+. In SwiftUICore, not SwiftUI, which is where looking for it first fails.
proxy.reservedRegions(kind: .division)        // the hinge
proxy.reservedRegions(kind: .occlusion)       // camera, notch, and other hardware
```

Assuming a centred hinge is the specific error this rule exists to forbid. It is correct on the
hardware anyone tests on and wrong on anything with an asymmetric fold, and because it is right
on the device in front of you, nothing catches it.

A fold is honoured only when it is **fully occluding** and the layout axis matches it — a crease
that content can render across is not a boundary. On Android that is
`occlusionType == FULL && orientation == VERTICAL` for a column split. On iOS, `isActive` must be
true and the region's `frame` must actually intersect the content.

## Occlusions are consulted too

Content MUST NOT render beneath a hinge division **or a hardware occlusion** (Principle III), so
both region kinds are read: on iOS `reservedRegions(kind: .division)` and
`reservedRegions(kind: .occlusion)`, on Android every `FoldingFeature` the window reports, a
hinge being the one occlusion Jetpack WindowManager exposes as geometry. Both go through the same
decision below; Android's display cutouts are not geometry the app is handed, and are kept clear by
window insets rather than by this decision. A region that is not a vertical crease —
a camera island or notch, which is wider than it is tall — does not split columns; the grid is laid
out inside the safe area, which is what keeps scrolled content clear of it. That last claim is not
asserted by a unit test and is checked in the gate 6 screenshots.

## The fold decision

When a fully occluding vertical fold crosses the grid's content, the grid is a left run of columns,
a gutter exactly as wide as the fold, and a right run. Coordinates are in **content space**: x = 0 is
the content's leading edge, after padding.

- `leftWidth = fold.minX`, `gutter = fold.maxX − fold.minX`, `rightWidth = contentWidth − fold.maxX`.
- **The three widths sum to `contentWidth` exactly.** Inter-cell spacing applies *within* a run of
  columns and never at the gutter's edges; a layout that adds spacing beside the gutter overflows the
  content by twice the spacing, which is the defect this sentence exists to prevent.
- Each side's columns follow the fold path's rule, per side and on both platforms:
  `max(0, floor((side + 12) / (280 + 12)))`. A side narrower than one cell yields **zero** columns
  and its width is left empty, so the gutter stays over the hinge.
- A fold applies when it *intersects* the content: `maxX > 0` and `minX < contentWidth`. One that
  sits entirely outside it does not, and the adaptive grid is used. A side that is exactly zero
  wide is a legitimate zero-column side, not a reason to fall back.
- Known limit: when **both** sides are narrower than one cell the adaptive grid is used, and that
  can draw beneath the fold. It needs a window under roughly 570 units wide that also contains a
  fold, which no shipping device produces. It is recorded rather than designed for.

`fixtures/fold-cases.json` carries the cases. Both suites MUST assert every one, and the sum
invariant on every non-null case.

## Posture is not device identity

Pane and column counts come from the window the app is given and the posture reported, never from
a device name, a model check, or a hardcoded dimension. This repeats Principle III because it is
the rule most often broken by a one-line fix under time pressure.

## What is NOT asserted by tests

Hinge avoidance cannot be asserted in a unit test on either platform: neither Robolectric nor a
SwiftUI unit test does real geometry with a synthetic fold. It is verified by the merge gate 6
screenshots at both postures, which is why that gate exists and why a stale screenshot is a
failing gate rather than an untidy artifact.

This is an honest gap, recorded rather than papered over. The unit suites assert that the
*decision* follows the reported geometry — given a fold at these bounds, this many columns and
this gutter — not that the rendered pixels clear the hinge.

## The minimum cell width is 280, and both platforms agree on it

The grid's minimum cell width is **280** — 280dp on Android, 280 points on iOS. The two units are
the same scale, so the number is shared rather than merely analogous. Inter-cell spacing is **12**
on both.

Column count is therefore:

    columns(width) = max(1, floor((width + 12) / (280 + 12)))

This was not always true, and the divergence is worth recording because no gate caught it. Both
platforms implemented FR-027 correctly as written — column count a function of width, never of
device identity — and both suites passed, while iOS used a minimum of 160 and Android 280. At the
same width they disagreed by 1.75×: on a phone iOS drew two columns and Android one; at 1333 units
Android drew four and iOS two. FR-027 constrained the *shape* of the rule and left its constant
free, so two implementations satisfied the contract and disagreed with each other. A behaviour
contract that fixes a formula but not its constants is not a parity contract.

280 is the chosen value because a cell carries an ingredient's name and its category, and 160 is
too narrow for the longer names: at that width "Angostura bitters" wraps to two lines and the row
heights stop matching.

`width` here is the **content width the grid lays cells out in** — the window width after the
grid's own padding is taken off, which is the number the cell-size calculation actually receives.
It is not the window width. This is stated because the first draft of this section said only
"width", and that is the same looseness that produced the divergence: a table of numbers is not a
parity contract until both platforms agree what the numbers measure. Padding itself is outside
this table.

Both suites assert this table at these widths, so a change to either constant fails on both sides:

| Width | Columns |
|------:|--------:|
|   400 |       1 |
|   600 |       2 |
|   900 |       3 |
|  1200 |       4 |
|  1333 |       4 |

The floor of 1 matters: a window narrower than 280 still gets a single column rather than none.
The fold path keeps its own rule, where a side narrower than one cell legitimately yields zero
columns for that side.
