import ComposableArchitecture
import SwiftUI
import UIKit

@testable import HomeBar

/// Hosts `RootView` in a real window at a scenario's size and draws it to a PNG (SCI-026,
/// SCI-027; why: 005 research R4, R10). The technique was checked by the T003 spike:
/// `drawHierarchy` on a `UIWindow` attached to the host app's window scene, with horizontal size
/// class, idiom and scale applied as trait overrides.
@MainActor
enum ScreenshotRenderer {
  struct Failure: Error, CustomStringConvertible {
    var description: String
  }

  /// `HOMEBAR_SCREENSHOT_DIR`, which `xcodebuild` passes through from
  /// `TEST_RUNNER_HOMEBAR_SCREENSHOT_DIR`.
  static func outputDirectory() throws -> URL {
    guard let path = ProcessInfo.processInfo.environment["HOMEBAR_SCREENSHOT_DIR"], !path.isEmpty
    else {
      throw Failure(
        description: """
          HOMEBAR_SCREENSHOT_DIR is not set. Run through `make ios-screenshots`, or export \
          TEST_RUNNER_HOMEBAR_SCREENSHOT_DIR=<absolute directory>.
          """
      )
    }
    let url = URL(fileURLWithPath: path, isDirectory: true)
    try FileManager.default.createDirectory(at: url, withIntermediateDirectories: true)
    return url
  }

  /// The split view's sidebar button was still there. In some windows the app's removal of it
  /// never lands, so the image is rendered again in a new one.
  private struct SidebarButtonRemains: Error {}

  static func render(_ loaded: LoadedScenario, size: ScenarioSize) async throws -> UIImage {
    for _ in 1..<5 {
      do {
        return try await attempt(loaded, size: size)
      } catch is SidebarButtonRemains {}
    }
    throw ScenarioError.unsatisfiable(
      scenario: loaded.scenario.id, reason: "the sidebar button was not removed"
    )
  }

  private static func attempt(_ loaded: LoadedScenario, size: ScenarioSize) async throws -> UIImage {
    UIView.setAnimationsEnabled(false)

    let store = Store(initialState: loaded.state) {
      RootFeature()
    } withDependencies: {
      // Diagnostics only log; a render has no reader for them, and the library refuses the live
      // client inside a test process.
      loaded.apply(
        to: &$0,
        diagnostics: DiagnosticsClient(
          recordSkip: { _ in }, recordIngredientSkip: { _ in }, recordFailure: { _ in },
          recordOrphanedPantry: { _ in }, recordPantryFailure: { _, _ in }
        )
      )
    }

    let host = hostController(for: store, size: size, style: style(loaded.scenario))
    guard
      let scene = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene })
        .first
    else { throw Failure(description: "the test host has no window scene") }
    let window = UIWindow(windowScene: scene)
    window.frame = CGRect(x: 0, y: 0, width: size.width, height: size.height)
    window.overrideUserInterfaceStyle = style(loaded.scenario)
    window.rootViewController = host
    if !loaded.sheetActions.isEmpty { overrideTraits(of: window, size: size) }
    window.isHidden = false
    defer {
      window.isHidden = true
      window.rootViewController = nil
    }
    window.layoutIfNeeded()

    try await settle(store, loaded)

    if size.horizontalSizeClass == .regular { reattach(host, to: window) }

    // Let the hosting controller lay out and any navigation push land before drawing.
    try await Task.sleep(for: .milliseconds(600))
    window.layoutIfNeeded()

    try await openSheet(store, loaded, in: window)

    try await applyAfterLoadFilters(store, loaded, in: window)

    try await waitForSidebarButtonRemoval(in: host, window: window)

    let format = UIGraphicsImageRendererFormat()
    format.scale = CGFloat(size.scale)
    format.opaque = true
    return UIGraphicsImageRenderer(bounds: window.bounds, format: format).image { _ in
      window.drawHierarchy(in: window.bounds, afterScreenUpdates: true)
    }
  }

  private static func applyAfterLoadFilters(
    _ store: StoreOf<RootFeature>, _ loaded: LoadedScenario, in window: UIWindow
  ) async throws {
    // After-load filters go through the same actions as the controls, onto a laid-out screen.
    for action in loaded.afterLoadActions {
      store.send(.ingredients(action))
      try await settle(store, loaded)
      try await Task.sleep(for: .milliseconds(600))
      window.layoutIfNeeded()
    }
    let allApplied = store.state.ingredients.criteria == loaded.scenario.filters?.criteria
    if !loaded.afterLoadActions.isEmpty, !allApplied {
      throw ScenarioError.unsatisfiable(
        scenario: loaded.scenario.id, reason: "the after-load filters did not all apply"
      )
    }
  }

  /// A sheet takes its traits from the window, not from the host's overrides (why: 015 research R10).
  private static func overrideTraits(of window: UIWindow, size: ScenarioSize) {
    let isRegular = size.horizontalSizeClass == .regular
    window.traitOverrides.horizontalSizeClass = isRegular ? .regular : .compact
    if isRegular { window.traitOverrides.userInterfaceIdiom = .pad }
    window.traitOverrides.displayScale = CGFloat(size.scale)
    window.traitOverrides.preferredContentSizeCategory = .large
  }

  /// Called only once the screen is attached: a sheet presented before it is attached again is lost.
  private static func openSheet(
    _ store: StoreOf<RootFeature>, _ loaded: LoadedScenario, in window: UIWindow
  ) async throws {
    guard !loaded.sheetActions.isEmpty else { return }
    for action in loaded.sheetActions { store.send(.catalog(action)) }
    try await Task.sleep(for: .milliseconds(1200))
    window.layoutIfNeeded()
  }

  /// A split view that is in the window from its first layout keeps its bars stacked under the
  /// tab bar here, which the running app never does. Attaching the settled screen again lays them
  /// out as the app does.
  private static func reattach(_ host: UIViewController, to window: UIWindow) {
    window.rootViewController = nil
    window.rootViewController = host
    window.layoutIfNeeded()
  }

  /// The app removes the split view's sidebar button, and that lands some time after the first
  /// layout. An image drawn before it shows the button, which the running app never does.
  private static func waitForSidebarButtonRemoval(
    in host: UIViewController, window: UIWindow
  ) async throws {
    func splits(_ controller: UIViewController) -> [UISplitViewController] {
      ((controller as? UISplitViewController).map { [$0] } ?? [])
        + controller.children.flatMap(splits)
    }
    let deadline = ContinuousClock.now + .seconds(3)
    var waited = false
    while splits(host).contains(where: { $0.displayModeButtonVisibility != .never }) {
      guard ContinuousClock.now < deadline else { throw SidebarButtonRemains() }
      waited = true
      try await Task.sleep(for: .milliseconds(100))
      window.layoutIfNeeded()
    }
    // Time for the bar to redraw without it.
    if waited { try await Task.sleep(for: .milliseconds(600)) }
  }

  private static func style(_ scenario: Scenario) -> UIUserInterfaceStyle {
    scenario.appearance == .dark ? .dark : .light
  }

  private static func hostController(
    for store: StoreOf<RootFeature>, size: ScenarioSize, style: UIUserInterfaceStyle
  ) -> UIViewController {
    // The scenario's appearance, default text size, en_US and UTC (SCI-027).
    let root = RootView(store: store)
      .environment(\.locale, Locale(identifier: "en_US"))
      .environment(\.timeZone, TimeZone(identifier: "UTC")!)
      .transaction { $0.animation = nil }
    let host = UIHostingController(rootView: root)
    host.traitOverrides.horizontalSizeClass =
      size.horizontalSizeClass == .regular ? .regular : .compact
    if size.horizontalSizeClass == .regular {
      // Regular width alone leaves TabView in its phone form on an iPhone host (T003 finding).
      host.traitOverrides.userInterfaceIdiom = .pad
    }
    host.traitOverrides.displayScale = CGFloat(size.scale)
    host.traitOverrides.preferredContentSizeCategory = .large
    host.overrideUserInterfaceStyle = style
    return host
  }

  /// Waits until the state layer has finished what the scenario starts, so the image never
  /// shows a half-loaded screen. A `pending` catalog is the one that must still be loading.
  private static func settle(_ store: StoreOf<RootFeature>, _ loaded: LoadedScenario) async throws {
    let scenario = loaded.scenario
    if case .pending = scenario.catalog.source {
      try await Task.sleep(for: .milliseconds(500))
      let state = store.state
      let loading =
        state.catalog.status == .loading && state.ingredients.status == .loading
      guard loading else {
        throw ScenarioError.unsatisfiable(
          scenario: scenario.id, reason: "a pending catalog did not stay loading"
        )
      }
      return
    }

    let deadline = ContinuousClock.now + .seconds(15)
    while ContinuousClock.now < deadline {
      let state = store.state
      if isSettled(state, loaded) {
        try ScenarioLoader.verify(loaded, settled: state)
        return
      }
      try await Task.sleep(for: .milliseconds(50))
    }
    throw ScenarioError.unsatisfiable(scenario: scenario.id, reason: "state did not settle in 15s")
  }

  private static func isSettled(_ state: RootFeature.State, _ loaded: LoadedScenario) -> Bool {
    switch loaded.scenario.destination {
    case .recipes:
      guard state.catalog.status != .loading else { return false }
      // The saved unit and favorites arrive on their own too (008). Until they have, the state
      // shows the defaults, so a scenario asking for the defaults has nothing to wait for.
      guard state.catalog.favorites == Set(loaded.scenario.favorites),
        state.catalog.unit == loaded.scenario.unit ?? .standard
      else { return false }
      // The match groups need the owned set, which arrives separately from the catalog (004).
      if case .loaded = state.catalog.status, state.catalog.owned != loaded.ownedIDs {
        return false
      }
      if let open = loaded.scenario.openRecipe, case .loaded = state.catalog.status {
        return state.catalog.selectedRecipeID == open
      }
      return true
    case .ingredients:
      return state.ingredients.status != .loading
        && state.ingredients.owned.count == loaded.ownedIDs.count
    case .settings:
      // It shows nothing that has to arrive.
      return true
    }
  }

  static func write(_ image: UIImage, named name: String, in directory: URL) throws {
    guard let data = image.pngData() else {
      throw Failure(description: "could not encode \(name) as PNG")
    }
    try data.write(to: directory.appendingPathComponent(name))
  }
}
