import Foundation

#if DEBUG
  /// A scenario to start the app in, and the `scenarios.json` that holds it (SCI-038).
  struct ScenarioRequest: Equatable, Sendable {
    var id: String
    var file: URL

    /// `specs/contracts/fixtures`, beside the scenario file's folder.
    var fixturesDirectory: URL {
      file.deletingLastPathComponent().deletingLastPathComponent()
        .appendingPathComponent("fixtures", isDirectory: true)
    }
  }

  /// Test tooling only (screenshot capture): `-startDestination ingredients` and
  /// `-startRecipe <uuid>`.
  /// Compiled out of release builds, so the argument is ignored there.
  enum LaunchArguments {
    static func startDestination(
      from arguments: [String] = ProcessInfo.processInfo.arguments
    ) -> RootFeature.Destination? {
      guard let flag = arguments.firstIndex(of: "-startDestination"),
        arguments.indices.contains(flag + 1)
      else { return nil }
      switch arguments[flag + 1] {
      case "recipes": return .recipes
      case "ingredients": return .ingredients
      case "settings": return .settings
      default: return nil
      }
    }

    /// The recipe whose detail should open at launch, or nil if the argument is absent or
    /// not a UUID. Whether the id exists in the catalog is checked by `CatalogFeature`
    /// once the catalog has loaded.
    static func startRecipe(
      from arguments: [String] = ProcessInfo.processInfo.arguments
    ) -> Recipe.ID? {
      guard let flag = arguments.firstIndex(of: "-startRecipe"),
        arguments.indices.contains(flag + 1)
      else { return nil }
      return UUID(uuidString: arguments[flag + 1])
    }

    /// `-startScenario <id>` with `-scenarioFile <absolute path>` (SCI-038), or nil without
    /// `-startScenario`. A request missing its id or file is a failure, not nil, so that it never
    /// falls back to a default screen (SCI-021).
    static func startScenario(
      from arguments: [String] = ProcessInfo.processInfo.arguments
    ) -> Result<ScenarioRequest, ScenarioError>? {
      guard arguments.contains("-startScenario") else { return nil }
      func value(after name: String) -> String? {
        guard let flag = arguments.firstIndex(of: name), arguments.indices.contains(flag + 1)
        else { return nil }
        return arguments[flag + 1]
      }
      guard let id = value(after: "-startScenario") else {
        return .failure(.invalid("-startScenario needs a scenario id"))
      }
      guard let path = value(after: "-scenarioFile"), path.hasPrefix("/") else {
        return .failure(.invalid("-startScenario needs -scenarioFile with an absolute path"))
      }
      return .success(ScenarioRequest(id: id, file: URL(fileURLWithPath: path)))
    }
  }
#endif
