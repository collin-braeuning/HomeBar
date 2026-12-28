import SwiftUI

/// The 11 glasses (CAT-062): each one's shape, from `design/sheets/garnishes.html`, and where the
/// garnishes sit on it, from `design/starting-values/drawings.json`, both in feature 021. All on a
/// 120 by 150 grid.
extension Glass {
  var shape: [DrawingElement] {
    switch self {
    case .cocktail: Self.cocktailShape
    case .martini: Self.martiniShape
    case .rocks: Self.rocksShape
    case .highball: Self.highballShape
    case .flute: Self.fluteShape
    case .wine: Self.wineShape
    case .goblet: Self.gobletShape
    case .mug: Self.mugShape
    case .julep: Self.julepShape
    case .hurricane: Self.hurricaneShape
    case .tiki: Self.tikiShape
    }
  }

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

  private static let cocktailShape: [DrawingElement] = [
      .fill("M8 22h104c0 34-22 52-52 52S8 56 8 22z", .glass),
      .fill("M13 36h94c-4 23-22 34-47 34S17 59 13 36z", .liquid),
      .rect(56, 74, 8, 60, .stem),
      .rect(28, 132, 64, 8, .stem, corner: 4)
  ]

  private static let martiniShape: [DrawingElement] = [
      .fill("M4 16h112L64 76h-8z", .glass),
      .fill("M18 30h84L62.5 74h-5z", .liquid),
      .rect(56, 74, 8, 60, .stem),
      .rect(28, 132, 64, 8, .stem, corner: 4)
  ]

  private static let rocksShape: [DrawingElement] = [
      .fill("M10 34h100l-7 100a7 7 0 0 1-7 6H24a7 7 0 0 1-7-6z", .glass),
      .fill("M14 58h92l-5 70H19z", .liquid),
      .rect(30, 50, 34, 34, .ice, corner: 5, turn: -12, about: point(47, 67)),
      .rect(60, 76, 30, 30, .ice, corner: 5, turn: 14, about: point(75, 91))
  ]

  private static let highballShape: [DrawingElement] = [
      .fill("M26 28h68l-5 106a7 7 0 0 1-7 6H38a7 7 0 0 1-7-6z", .glass),
      .fill("M29.5 48h61l-4 82H33.500z", .liquid),
      .rect(38, 43, 26, 26, .ice, corner: 5, turn: -10, about: point(51, 56)),
      .rect(56, 73, 24, 24, .ice, corner: 5, turn: 12, about: point(68, 85)),
      .rect(40, 99, 22, 22, .ice, corner: 5, turn: -8, about: point(51, 110))
  ]

  private static let fluteShape: [DrawingElement] = [
      .fill("M42 12h36c4 44-2 78-18 82-16-4-22-38-18-82z", .glass),
      .fill("M43 32h34c2 33-4 55-17 58-13-3-19-25-17-58z", .liquid),
      .circle(56, 46, radius: 2.6, .ice),
      .circle(64, 56, radius: 2.6, .ice),
      .circle(57, 68, radius: 2.6, .ice),
      .rect(56, 93, 8, 41, .stem),
      .rect(28, 132, 64, 8, .stem, corner: 4)
  ]

  private static let wineShape: [DrawingElement] = [
      .fill("M26 20h68c7 38-6 64-34 64S19 58 26 20z", .glass),
      .fill("M23.800 44h72.400c0 23-13 36-36.200 36S23.800 67 23.800 44z", .liquid),
      .rect(56, 83, 8, 51, .stem),
      .rect(28, 132, 64, 8, .stem, corner: 4)
  ]

  private static let gobletShape: [DrawingElement] = [
      .fill("M12 24h96c8 50-12 84-48 84S4 74 12 24z", .glass),
      .fill("M12 48h96c1 34-16 54-48 54S11 82 12 48z", .liquid),
      .fill("M52 107h16l3 27H49z", .stem),
      .rect(24, 131, 72, 9, .stem, corner: 4.5)
  ]

  private static let mugShape: [DrawingElement] = [
      .stroke("M90 58c30-6 32 52-6 52", .stem, width: 9),
      .fill("M16 40h76v92a8 8 0 0 1-8 8H24a8 8 0 0 1-8-8z", .glass),
      .fill("M21 58h66v72a5 5 0 0 1-5 5H26a5 5 0 0 1-5-5z", .liquid),
      .rect(30, 52, 24, 24, .ice, corner: 5, turn: -10, about: point(42, 64)),
      .rect(54, 56, 22, 22, .ice, corner: 5, turn: 10, about: point(65, 67))
  ]

  private static let julepShape: [DrawingElement] = [
      .fill("M22 44c0-12 16-18 38-18s38 6 38 18z", .ice),
      .fill("M20 42h80l-12 90a9 9 0 0 1-9 8H41a9 9 0 0 1-9-8z", .glass),
      .fill("M20 42h80l-1.6 12H21.6z", .stem),
      .fill("M29.7 114h60.600l-1.500 11H31.200z", .liquid)
  ]

  private static let hurricaneShape: [DrawingElement] = [
      .fill("M28 28h64c2 24-10 31-10 45s8 20 2 37c-3 10-10 14-24 14s-21-4-24-14c-6-17 2-23 2-37S26 52 28 28z", .glass),
      .fill("M31 46h58c-3 12-11 17-11 27s7 20 2 35c-2 8-8 11-20 11s-18-3-20-11c-5-15 2-25 2-35S34 58 31 46z", .liquid),
      .rect(54, 122, 12, 12, .stem),
      .rect(34, 132, 52, 8, .stem, corner: 4)
  ]

  private static let tikiShape: [DrawingElement] = [
      .fill("M24 36h72l-4 97a7 7 0 0 1-7 7H35a7 7 0 0 1-7-7z", .glass),
      .fill("M24 36h72l-.500 12H24.500z", .liquid),
      .fill("M32 58h20l6 8-26 2zM88 58H68l-6 8 26 2z", .stem),
      .fill("M36 72h17v7a8.500 8.500 0 0 1-17 0zM84 72H67v7a8.500 8.500 0 0 0 17 0z", .liquid),
      .fill("M57 70h6l6 24H51z", .stem),
      .rect(35, 101, 50, 20, .stem, corner: 6),
      .fill("M40 101h8v8h-8zM56 101h8v8h-8zM72 101h8v8h-8zM48 113h8v8h-8zM64 113h8v8h-8z", .glass),
      .fill("M29 128h62l-.300 6H29.300z", .liquid)
  ]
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
