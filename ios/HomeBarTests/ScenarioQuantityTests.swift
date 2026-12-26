import Foundation
import Testing

@testable import HomeBar

/// Version 4 (014): `quantity`. Here because `ScenarioLoaderTests.swift` is near its length limit.
extension ScenarioLoaderTests {
  nonisolated private static let open = #","openRecipe":"\#(first)""#

  @Test("quantity decodes from 1 to 4, and is absent by default", arguments: 1...4)
  func decodesQuantity(quantity: Int) throws {
    #expect(try decode(Self.open).quantity == nil)
    #expect(try decode(#"\#(Self.open),"quantity":\#(quantity)"#).quantity == quantity)
  }

  @Test(
    "a quantity out of range, of a wrong type or with no openRecipe is refused",
    arguments: [
      #"\#(open),"quantity":0"#,
      #"\#(open),"quantity":5"#,
      #"\#(open),"quantity":1.5"#,
      #"\#(open),"quantity":"2""#,
      #"\#(open),"quantity":null"#,
      #","quantity":2"#
    ]
  )
  func refusesBadQuantity(keys: String) {
    #expect(throws: (any Error).self) { try decode(keys) }
  }

  @Test("the quantity scenario seeds the detail it opens")
  func quantityIsSeeded() async throws {
    let file = try #require(Self.file)
    let scenario = try file.scenario(id: "recipe-detail-quantity")
    let loaded = try await ScenarioLoader.load(
      scenario, in: file, fixturesDirectory: FixtureLoader.fixturesDirectory,
      bundled: Self.shippedClient, owner: Self.owner
    )
    #expect(scenario.quantity == 2)
    #expect(loaded.state.catalog.pendingQuantity == 2)
    #expect(loaded.state.catalog.quantity == 1)
  }
}
