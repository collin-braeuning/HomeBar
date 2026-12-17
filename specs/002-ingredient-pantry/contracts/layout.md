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
