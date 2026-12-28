import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// PAN-074 and SC-005: a loading screen's placeholders are where its tiles will be. An extension of
/// the serialized suite, whose window these share the screen with.
extension MatchAccessibilityTests {
  struct Window: CustomTestStringConvertible, Sendable {
    let testDescription: String
    let width: CGFloat
    let height: CGFloat
    var hingeAt: CGFloat?
    var textSize = DynamicTypeSize.large
  }

  @Test(
    "PAN-074: a placeholder has the size and place of its tile",
    arguments: [
      Window(testDescription: "phone", width: 402, height: 874),
      Window(testDescription: "iPad", width: 1032, height: 1376),
      Window(testDescription: "beside a hinge", width: 951, height: 669, hingeAt: 465),
      Window(testDescription: "largest text", width: 402, height: 874, textSize: .accessibility5)
    ])
  func placeholderFrames(window: Window) async throws {
    // Names and categories short enough not to wrap, at any of these widths and sizes.
    let all = (0..<8).map { Ingredient(id: UUID(), name: "G\($0)", category: .other) }
    let regions: [(frame: CGRect, isActive: Bool)] = window.hingeAt.map {
      [(frame: CGRect(x: $0, y: 0, width: 20, height: 4000), isActive: true)]
    } ?? []
    func screen(_ store: StoreOf<IngredientsFeature>) -> some View {
      IngredientsView(store: store)
        .environment(\.stubbedHingeRegions, regions)
        .dynamicTypeSize(window.textSize)
    }

    var state = IngredientsFeature.State()
    state.hasStartedLoading = true
    state.status = .loaded(IdentifiedArray(uniqueElements: all))
    let labels = all.map { rowLabel($0, owned: false) }
    var tiles: [CGRect] = []
    _ = try await read(
      screen(Store(initialState: state) { IngredientsFeature() }),
      width: window.width, height: window.height
    ) { found in
      // Those the lazy grid built, which are the first ones.
      let frames = labels.map { label in
        found.first { $0.label == label }?.object?.accessibilityFrame
      }
      let built = frames.prefix { $0 != nil }.compactMap { $0 }
      defer { tiles = built }
      return !built.isEmpty && built == tiles
    }

    let recorder = PlaceholderFrames()
    var placeholders: [Int: CGRect] = [:]
    _ = try await read(
      screen(loadingStore()).environment(\.placeholderFrames, recorder),
      width: window.width, height: window.height
    ) { _ in
      defer { placeholders = recorder.frames }
      return !placeholders.isEmpty && placeholders == recorder.frames
    }

    try #require(!tiles.isEmpty)
    for (index, tile) in tiles.enumerated() {
      let placeholder = try #require(placeholders[index], "no placeholder \(index)")
      #expect(abs(placeholder.minX - tile.minX) <= 0.5, "\(index): \(placeholder) \(tile)")
      #expect(abs(placeholder.minY - tile.minY) <= 0.5, "\(index): \(placeholder) \(tile)")
      #expect(abs(placeholder.width - tile.width) <= 0.5, "\(index): \(placeholder) \(tile)")
      #expect(abs(placeholder.height - tile.height) <= 0.5, "\(index): \(placeholder) \(tile)")
    }
  }
}
