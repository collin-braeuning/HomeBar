import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-018, REC-020, REC-076 and REC-077: a card and its drawing as VoiceOver gets them, and what
/// gives way to the words. An extension of the serialized suite, which these share the
/// accessibility switch with.
extension MatchAccessibilityTests {
  @Test(
    "a card is one stop that reads what it read, and its drawing is none",
    arguments: [DynamicTypeSize.large, .accessibility5]
  )
  func cardIsOneStop(size: DynamicTypeSize) async throws {
    let result = try shipped()
    let recipe = try #require(result.recipes.first { $0.name == "Negroni" })
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let card = RecipeCardView(recipe: recipe, ingredients: ingredients, nearMiss: .one("Campari"))
      .environment(\.dynamicTypeSize, size)

    let elements = try await read(card, until: "Negroni")
    let spoken = recipe.accessibilityLabel(in: ingredients, unit: .standard)
    #expect(elements.map(\.label) == ["\(spoken) Needs Campari."])
  }

  @Test("the drawing and its block go at an accessibility text size")
  func drawingGivesWay() throws {
    let result = try shipped()
    let recipe = try #require(result.recipes.first { $0.name == "Negroni" })
    let ingredients = IdentifiedArray(uniqueElements: result.ingredients)
    let shades = recipe.look.shades

    for (size, expected) in [
      (DynamicTypeSize.large, shades.light.header), (.accessibility1, shades.light.card)
    ] {
      let renderer = ImageRenderer(
        content: RecipeCardView(recipe: recipe, ingredients: ingredients)
          .environment(\.dynamicTypeSize, size)
          .environment(\.colorScheme, .light)
          .frame(width: 370)
      )
      let image = try #require(renderer.cgImage)
      // Just inside the leading edge, halfway down: the block, or the card where there is none.
      let found = try pixel(of: image, at: CGPoint(x: 3, y: image.height / 2))
      let channels = [16, 8, 0].map { Int(expected >> $0 & 0xFF) }
      #expect(zip(found, channels).allSatisfy { abs($0 - $1) <= 2 }, "\(size) \(found) \(channels)")
    }
  }

  private func pixel(of image: CGImage, at point: CGPoint) throws -> [Int] {
    var bytes = [UInt8](repeating: 0, count: 4)
    let space = try #require(CGColorSpace(name: CGColorSpace.sRGB))
    let context = try #require(
      CGContext(
        data: &bytes, width: 1, height: 1, bitsPerComponent: 8, bytesPerRow: 4,
        space: space,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
      )
    )
    context.draw(
      image,
      in: CGRect(
        x: -point.x, y: point.y - CGFloat(image.height - 1),
        width: CGFloat(image.width), height: CGFloat(image.height)
      )
    )
    return bytes.prefix(3).map(Int.init)
  }

  @Test("suggestions sit side by side from a content width of 340, and stack at large text")
  func suggestionArrangement() {
    #expect(BuySuggestions.arrangement(contentWidth: 370, size: .large) == .tiles)
    #expect(BuySuggestions.arrangement(contentWidth: 340, size: .xxxLarge) == .tiles)
    #expect(BuySuggestions.arrangement(contentWidth: 339.5, size: .large) == .rows)
    #expect(BuySuggestions.arrangement(contentWidth: 288, size: .large) == .rows)
    #expect(BuySuggestions.arrangement(contentWidth: 370, size: .accessibility1) == .largeRows)
    #expect(BuySuggestions.arrangement(contentWidth: 288, size: .accessibility5) == .largeRows)
  }

  @Test(
    "each suggestion is one stop with its name and what it finishes, however they are arranged",
    arguments: [(370.0, DynamicTypeSize.large), (288, .large), (370, .accessibility5)]
  )
  func suggestionsSpeak(contentWidth: Double, size: DynamicTypeSize) async throws {
    let gin = Ingredient(id: UUID(), name: "Gin", category: .spirit)
    let view = BuySuggestions(
      suggestions: [.init(ingredient: gin, finishes: 2)], contentWidth: contentWidth
    )
    .environment(\.dynamicTypeSize, size)

    let elements = try await read(view, until: "Gin")
    #expect(elements.map(\.label) == ["Gin, Finishes 2 drinks"])
  }
}
