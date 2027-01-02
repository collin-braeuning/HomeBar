import Foundation

#if DEBUG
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
  }
#endif
