import SwiftUI

/// Where the garnishes sit on each of the 11 glasses (CAT-062), on the 120 by 150 grid. The glasses'
/// own shapes are in `drawings.json` (DRW-005).
extension Glass {
  var placement: GlassPlacement {
    switch self {
    case .cocktail: Self.cocktailPlacement
    case .martini: Self.martiniPlacement
    case .rocks: Self.rocksPlacement
    case .highball: Self.highballPlacement
    case .flute: Self.flutePlacement
    case .wine: Self.winePlacement
    case .goblet: Self.gobletPlacement
    case .mug: Self.mugPlacement
    case .julep: Self.julepPlacement
    case .hurricane: Self.hurricanePlacement
    case .tiki: Self.tikiPlacement
    }
  }
}

extension Glass {
  private static let cocktailPlacement =
    GlassPlacement(
      rimLeft: 8, rimRight: 112, rimTop: 22,
      slice: point(94, 23), sliceRadius: 22,
      peel: point(86, 28), peelScale: 1,
      cherry: point(72.48, 29), pineapple: point(92, 25), berry: point(38.24, 35),
      mint: point(76.64, 38), cherryBesideSlice: point(36.08, 28),
      celery: point(51.68, 56), celeryDegrees: 36.9,
      behindGlass: []
    )

  private static let martiniPlacement =
    GlassPlacement(
      rimLeft: 4, rimRight: 116, rimTop: 16,
      slice: point(98, 21), sliceRadius: 20,
      peel: point(92, 22), peelScale: 1,
      cherry: point(73.44, 29), pineapple: point(92, 25), berry: point(38.72, 30),
      mint: point(77.92, 38), cherryBesideSlice: point(34.24, 28),
      celery: point(51.04, 50), celeryDegrees: 41.4,
      behindGlass: []
    )

  private static let rocksPlacement =
    GlassPlacement(
      rimLeft: 10, rimRight: 110, rimTop: 34,
      slice: point(92, 34), sliceRadius: 26,
      peel: point(84, 28), peelScale: 1,
      cherry: point(72, 34), pineapple: point(90, 28), berry: point(38, 47),
      mint: point(76, 38), cherryBesideSlice: point(37, 34),
      celery: point(52, 90), celeryDegrees: 22.1,
      behindGlass: [.lemon, .lemonPeel, .cherry, .mint, .orangeCherry]
    )

  private static let highballPlacement =
    GlassPlacement(
      rimLeft: 26, rimRight: 94, rimTop: 28,
      slice: point(88, 28), sliceRadius: 20,
      peel: point(86, 34), peelScale: 0.82,
      cherry: point(68.16, 29), pineapple: point(84, 25), berry: point(36.08, 41),
      mint: point(70.88, 38), cherryBesideSlice: point(44.36, 28),
      celery: point(54.56, 84), celeryDegrees: 23.8,
      behindGlass: [.lemon, .orangeCherry]
    )

  private static let flutePlacement =
    GlassPlacement(
      rimLeft: 42, rimRight: 78, rimTop: 12,
      slice: point(84, 20), sliceRadius: 15,
      peel: point(70, 20.4), peelScale: 0.82,
      cherry: point(60, 29), pineapple: point(68, 25), berry: point(34.16, 30),
      mint: point(65.76, 38), cherryBesideSlice: point(51.72, 28),
      celery: point(57.12, 68), celeryDegrees: 30,
      behindGlass: []
    )

  private static let winePlacement =
    GlassPlacement(
      rimLeft: 26, rimRight: 94, rimTop: 20,
      slice: point(88, 20), sliceRadius: 18,
      peel: point(86, 26), peelScale: 0.82,
      cherry: point(68.16, 29), pineapple: point(84, 25), berry: point(36.08, 33),
      mint: point(70.88, 38), cherryBesideSlice: point(44.36, 28),
      celery: point(54.56, 76), celeryDegrees: 26.6,
      behindGlass: []
    )

  private static let gobletPlacement =
    GlassPlacement(
      rimLeft: 12, rimRight: 108, rimTop: 24,
      slice: point(90, 24), sliceRadius: 22,
      peel: point(82, 30), peelScale: 1,
      cherry: point(71.52, 29), pineapple: point(88, 25), berry: point(37.76, 37),
      mint: point(75.36, 38), cherryBesideSlice: point(37.92, 28),
      celery: point(52.32, 80), celeryDegrees: 25.1,
      behindGlass: []
    )

  private static let mugPlacement =
    GlassPlacement(
      rimLeft: 16, rimRight: 92, rimTop: 40,
      slice: point(86, 40), sliceRadius: 22,
      peel: point(84, 34), peelScale: 0.82,
      cherry: point(63.12, 40), pineapple: point(82, 34), berry: point(30.56, 53),
      mint: point(66.16, 44), cherryBesideSlice: point(36.52, 40),
      celery: point(47.92, 96), celeryDegrees: 22.1,
      behindGlass: [.lemon, .lemonPeel, .cherry, .mint, .orangeCherry]
    )

  private static let julepPlacement =
    GlassPlacement(
      rimLeft: 20, rimRight: 100, rimTop: 42,
      slice: point(94, 42), sliceRadius: 22,
      peel: point(92, 36), peelScale: 0.82,
      cherry: point(69.6, 27), pineapple: point(90, 36), berry: point(36.8, 55),
      mint: point(72.8, 34), cherryBesideSlice: point(41.6, 27),
      celery: point(53.6, 98), celeryDegrees: 22.1,
      behindGlass: [.lemon, .lemonPeel, .orangeCherry, .celery]
    )

  private static let hurricanePlacement =
    GlassPlacement(
      rimLeft: 28, rimRight: 92, rimTop: 28,
      slice: point(86, 28), sliceRadius: 20,
      peel: point(84, 34), peelScale: 0.82,
      cherry: point(67.68, 29), pineapple: point(82, 25), berry: point(35.84, 41),
      mint: point(70.24, 38), cherryBesideSlice: point(45.28, 28),
      celery: point(54.88, 84), celeryDegrees: 23.8,
      behindGlass: [.lemon, .orangeCherry]
    )

  private static let tikiPlacement =
    GlassPlacement(
      rimLeft: 24, rimRight: 96, rimTop: 36,
      slice: point(90, 36), sliceRadius: 22,
      peel: point(88, 30), peelScale: 0.82,
      cherry: point(68.64, 36), pineapple: point(86, 30), berry: point(36.32, 49),
      mint: point(71.52, 40), cherryBesideSlice: point(43.44, 36),
      celery: point(54.24, 92), celeryDegrees: 22.1,
      behindGlass: [.lemon, .lemonPeel, .cherry, .mint, .orangeCherry, .celery]
    )

  private static func point(_ across: CGFloat, _ down: CGFloat) -> CGPoint {
    CGPoint(x: across, y: down)
  }
}
