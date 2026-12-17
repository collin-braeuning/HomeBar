import Foundation

#if DEBUG
  /// Test tooling only (screenshot capture): `-startDestination ingredients`.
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
      default: return nil
      }
    }
  }
#endif
