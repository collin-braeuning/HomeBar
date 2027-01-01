import Foundation
import Testing

@testable import HomeBar

/// `recipeFilter` and `filterSheet` (015).
extension ScenarioLoaderTests {
  @Test("a recipe filter and an open sheet decode")
  func decodesFilterKeys() throws {
    let scenario = try decode(
      #","recipeFilter":{"liquors":["Gin"],"ingredients":["\#(Self.first)"],"search":"sour"}"#
        + #","filterSheet":{"query":"rum"}"#
    )
    #expect(scenario.recipeFilter.liquors == ["Gin"])
    #expect(scenario.recipeFilter.ingredients == [UUID(uuidString: Self.first)])
    #expect(scenario.recipeFilter.search == "sour")
    #expect(scenario.filterSheet?.query == "rum")
    #expect(try decode(#","filterSheet":{}"#).filterSheet?.query == "")
  }
}
