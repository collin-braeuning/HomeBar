import Testing

@testable import HomeBar

struct LaunchArgumentsTests {
  @Test func recognisedValueSelectsThatDestination() {
    #expect(LaunchArguments.startDestination(from: ["HomeBar", "-startDestination", "ingredients"]) == .ingredients)
    #expect(LaunchArguments.startDestination(from: ["-startDestination", "recipes"]) == .recipes)
  }

  @Test func absentArgumentGivesDefault() {
    #expect(LaunchArguments.startDestination(from: ["HomeBar"]) == nil)
    #expect(LaunchArguments.startDestination(from: ["-startDestination"]) == nil)
  }

  @Test func unrecognisedValueGivesDefault() {
    #expect(LaunchArguments.startDestination(from: ["-startDestination", "bogus"]) == nil)
  }
}
