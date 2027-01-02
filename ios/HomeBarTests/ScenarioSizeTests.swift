import Foundation
import Testing

@testable import HomeBar

/// Version 8: the foldable sizes, which only Android has (SCI-009).
extension ScenarioLoaderTests {
  @Test("foldable sizes load and yield no iOS cases")
  func foldableSizes() throws {
    let file = try ScenarioFile.load(from: Self.contractURL)
    #expect(Set(file.sizes.keys) == [.compact, .expanded])

    let only = try decode(#","sizes":["foldable-square","foldable-wide","foldable-closed"]"#)
    #expect(only.sizes == [.foldableSquare, .foldableWide, .foldableClosed])
    #expect(only.iosSizes.isEmpty)

    let mixed = try file.scenario(id: "recipe-detail-store")
    #expect(mixed.sizes.count == 5)
    #expect(mixed.iosSizes == [.compact, .expanded])
    #expect(try file.scenario(id: "recipe-list-store").iosSizes == [.compact])
    #expect(try decode("").sizes == [.compact, .expanded])
  }

  @Test(
    "a size with the wrong platforms is refused",
    arguments: [("foldable-wide", true), ("compact", false)]
  )
  func refusesWrongPlatforms(size: String, addsIOS: Bool) throws {
    let data = try Data(contentsOf: Self.contractURL)
    var json = try #require(try JSONSerialization.jsonObject(with: data) as? [String: Any])
    var sizes = try #require(json["sizes"] as? [String: [String: Any]])
    let ios = addsIOS ? sizes["compact"]?["ios"] : nil
    sizes[size]?["ios"] = ios
    json["sizes"] = sizes
    let changed = try JSONSerialization.data(withJSONObject: json)
    #expect(throws: ScenarioError.self) {
      try JSONDecoder().decode(ScenarioFile.self, from: changed)
    }
  }
}
