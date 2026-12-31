import SwiftUI
import Testing

@testable import HomeBar

/// Which pixels of the grid, with its room above and at the right, some elements cover.
private struct Mask {
  /// Pixels to a grid unit. At fewer, thin slivers that show are rounded away.
  static let scale = 4
  static let width = Int(DrinkDrawing.grid.width + DrinkDrawing.sideRoom) * scale
  static let height = Int(DrinkDrawing.grid.height + DrinkDrawing.headroom) * scale
  private static let wordsPerRow = (width + 63) / 64

  private var bits = [UInt64](repeating: 0, count: wordsPerRow * height)
  /// The words that may hold a pixel, so that a small garnish costs little to compare.
  private var used = 0..<0

  init() {}

  init(_ elements: [DrawingElement]) {
    var bytes = [UInt8](repeating: 0, count: Self.width * Self.height)
    bytes.withUnsafeMutableBytes { buffer in
      guard let context = CGContext(
        data: buffer.baseAddress, width: Self.width, height: Self.height, bitsPerComponent: 8,
        bytesPerRow: Self.width, space: CGColorSpaceCreateDeviceGray(), bitmapInfo: CGImageAlphaInfo.none.rawValue
      ) else { return }
      context.setShouldAntialias(false)
      context.setFillColor(gray: 1, alpha: 1)
      context.scaleBy(x: CGFloat(Self.scale), y: CGFloat(Self.scale))
      context.translateBy(x: 0, y: DrinkDrawing.headroom)
      for element in elements {
        context.addPath(element.area.cgPath)
        context.fillPath()
      }
    }
    var (first, last) = (bits.count, 0)
    for row in 0..<Self.height {
      for column in 0..<Self.width where bytes[row * Self.width + column] != 0 {
        let word = row * Self.wordsPerRow + column / 64
        bits[word] |= 1 << (column % 64)
        first = min(first, word)
        last = max(last, word + 1)
      }
    }
    used = first < last ? first..<last : 0..<0
  }

  mutating func remove(_ other: Mask) {
    let both = used.clamped(to: other.used)
    bits.withUnsafeMutableBufferPointer { mine in
      other.bits.withUnsafeBufferPointer { theirs in
        var index = both.lowerBound
        while index < both.upperBound {
          mine[index] &= ~theirs[index]
          index &+= 1
        }
      }
    }
  }

  var size: Int {
    var count = 0
    var index = used.lowerBound
    while index < used.upperBound {
      count &+= bits[index].nonzeroBitCount
      index &+= 1
    }
    return count
  }

  func touches(_ other: Mask) -> Bool {
    used.clamped(to: other.used).contains { bits[$0] & other.bits[$0] != 0 }
  }
}

/// Every list a look can have, in every order, as shapes: a fruit moves nothing. A shape that takes a
/// fruit may come again with another one.
private let acceptedLists: [[Garnish]] = {
  func isRim(_ shape: GarnishShape) -> Bool { shape == .saltRim || shape == .sugarRim }
  var (all, last) = ([[GarnishShape]](), [[GarnishShape]]([[]]))
  for _ in 1...3 {
    last = last.flatMap { list in
      GarnishShape.allCases
        .filter { $0.takesFruit || !list.contains($0) }
        .filter { !(isRim($0) && list.contains(where: isRim)) }
        .map { list + [$0] }
    }
    all += last
  }
  return all.map { shapes in
    shapes.enumerated().map { Garnish($1, $1.takesFruit ? Fruit.allCases[$0] : nil) }
  }
}()

/// The limits every drawing of garnishes keeps (FR-011, DRW-011).
struct DrinkGarnishLimitsTests {
  private struct Spotted: Hashable {
    let garnish: Garnish
    let place: String
  }

  private static func moved(_ piece: GlassDrawing.Piece, on drawn: GlassDrawing) throws -> [DrawingElement] {
    let point = try #require(drawn.point(piece.garnish.shape, piece.place))
    return try #require(drawn.elements[piece.garnish]).map { element in
      var moved = element
      moved.path = element.path.applying(CGAffineTransform(translationX: point.x, y: point.y))
      return moved
    }
  }

  /// The garnishes of `lists` on `glass` with less than `least` of what the glass leaves of them showing.
  private static func hidden(
    _ glass: HomeBar.Glass, _ lists: [[Garnish]], _ kinds: [Ice], least: Double
  ) throws -> [String] {
    let drawn = try #require(Drawings.shared.glass(glass))
    let body = Mask(Drawings.shared.shape(of: glass))
    var masks: [Spotted: Mask] = [:]
    var failures: [String] = []
    let pieced = lists.map { list in (list, drawn.pieces(list)) }
    for (_, pieces) in pieced {
      for piece in pieces {
        let key = Spotted(garnish: piece.garnish, place: piece.place.wire)
        if masks[key] == nil { masks[key] = Mask(try moved(piece, on: drawn)) }
      }
    }
    for kind in kinds {
      let above = Mask(drawn.ice[kind]?.above ?? [])
      for (list, pieces) in pieced {
        let each = pieces.map { masks[Spotted(garnish: $0.garnish, place: $0.place.wire)] ?? Mask() }
        for (index, piece) in pieces.enumerated() {
          var own = each[index]
          if piece.behind { own.remove(body) }
          let total = own.size
          for later in each[(index + 1)...] { own.remove(later) }
          if piece.behind { own.remove(above) }
          let share = total == 0 ? 0 : Double(own.size) / Double(total)
          if share < least {
            let names = list.map(\.shape.rawValue).joined(separator: ", ")
            failures.append("\(glass), \(kind) ice, [\(names)]: \(piece.garnish.shape) \(share)")
          }
        }
      }
    }
    return failures
  }

  @Test("there are 828 accepted lists of shapes")
  func listCount() {
    #expect(acceptedLists.count == 828)
  }

  @Test("every garnish touches its glass, reaches the rim and stays by the grid", arguments: HomeBar.Glass.allCases)
  func bounds(glass: HomeBar.Glass) throws {
    let drawn = try #require(Drawings.shared.glass(glass))
    let body = Mask(Drawings.shared.shape(of: glass))
    // Only the top and the right side give way (DRW-011).
    let allowed = CGRect(
      x: 0, y: -DrinkDrawing.headroom, width: DrinkDrawing.grid.width + DrinkDrawing.sideRoom,
      height: DrinkDrawing.grid.height + DrinkDrawing.headroom
    ).insetBy(dx: -0.01, dy: -0.01)
    var seen: Set<Spotted> = []
    for list in acceptedLists {
      for piece in drawn.pieces(list)
      where seen.insert(Spotted(garnish: piece.garnish, place: piece.place.wire)).inserted {
        let elements = try Self.moved(piece, on: drawn)
        let box = elements.map(\.area.cgPath.boundingBoxOfPath).reduce(CGRect.null) { $0.union($1) }
        let name = "\(piece.garnish.shape) at \(piece.place.wire)"
        #expect(Mask(elements).touches(body), "\(name) doesn't touch the glass")
        #expect(box.minY <= drawn.rim.top + 0.01, "\(name) stops below the rim: \(box)")
        #expect(allowed.contains(box), "\(name) leaves the grid: \(box)")
      }
    }
  }

  @Test(
    "an eighth of every garnish shows in every accepted list with every kind of ice",
    .timeLimit(.minutes(1)), arguments: HomeBar.Glass.allCases
  )
  func eighth(glass: HomeBar.Glass) throws {
    let failures = try Self.hidden(glass, acceptedLists, Ice.allCases, least: 0.125)
    #expect(failures.isEmpty, "\(failures.prefix(20).joined(separator: "\n"))")
  }

  @Test("two fifths of every garnish of every shipped drink shows")
  func shipped() throws {
    for recipe in try ShippedCatalogTests.shipped().recipes {
      let failures = try Self.hidden(recipe.look.glass, [recipe.look.garnish], [recipe.look.ice], least: 0.4)
      #expect(failures.isEmpty, "\(recipe.name): \(failures)")
    }
  }

  @Test("celery stands on the bottom of the inside and reaches above the rim", arguments: HomeBar.Glass.allCases)
  func celery(glass: HomeBar.Glass) throws {
    let drawn = try #require(Drawings.shared.glass(glass))
    let foot = try #require(drawn.point(.celery, .spot(.middle)))
    let stalk = try #require(drawn.elements[Garnish(.celery)]?.first)
    let box = stalk.path.cgPath.boundingBoxOfPath.offsetBy(dx: foot.x, dy: foot.y)
    #expect(box.minY < drawn.rim.top)
    #expect(abs(box.maxY - foot.y) < 0.01, "\(box)")
    // The drink, or on a glass that can't be seen through the glass itself, goes a little below the foot.
    let inside = drawn.shapes
      .filter { element in
        switch element.paint {
        case .liquid: drawn.seeThrough
        case .glass: !drawn.seeThrough
        default: false
        }
      }
      .map(\.area.cgPath.boundingBoxOfPath)
      .reduce(CGRect.null) { $0.union($1) }
    #expect((0...12).contains(inside.maxY - foot.y), "foot \(foot.y), inside \(inside)")
  }
}
