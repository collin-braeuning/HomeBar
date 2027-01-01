import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// REC-096 in the hosted views: where the field is, and that the views leave its text alone.
extension CatalogSplitTests {
  private func searched() throws -> CatalogFeature.State {
    var state = CatalogFeature.State()
    state.hasStartedLoading = true
    state.apply(
      .success(
        try CatalogClient.decoding(loadCatalogData: {
          try Data(contentsOf: FixtureLoader.shippedCatalog)
        }).load()
      )
    )
    state.search = "sour"
    return state
  }

  private func host(_ view: some View, width: CGFloat, sizeClass: UIUserInterfaceSizeClass) throws -> UIWindow {
    let scene = try #require(UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first)
    let window = UIWindow(windowScene: scene)
    window.frame = CGRect(x: 0, y: 0, width: width, height: 900)
    window.traitOverrides.horizontalSizeClass = sizeClass
    window.rootViewController = UIHostingController(rootView: view)
    window.isHidden = false
    return window
  }

  private func searchFields(in view: UIView) -> [UISearchTextField] {
    (view as? UISearchTextField).map { [$0] } ?? view.subviews.flatMap { searchFields(in: $0) }
  }

  private func field(in window: UIWindow) async throws -> UISearchTextField {
    for _ in 0..<50 {
      window.layoutIfNeeded()
      let found = searchFields(in: window).first
      if let found, found.bounds.width > 0 { break }
      try await Task.sleep(for: .milliseconds(100))
    }
    let found = searchFields(in: window).first
    return try #require(found)
  }

  @Test("the search field belongs to the list's column (REC-096)")
  func searchColumn() async throws {
    let state = try searched()
    let store = Store(initialState: state) {
      CatalogFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    let window = try host(CatalogSplitView(store: store), width: 1032, sizeClass: .regular)
    defer { window.isHidden = true }
    let field = try await field(in: window)
    #expect(field.text == "sour")
    #expect(field.placeholder == "Search recipes")
    #expect(field.convert(field.bounds, to: window).maxX <= 516)
  }

  @Test("the views keep the search's text through a visit to Ingredients (REC-023)")
  func searchKept() async throws {
    var state = RootFeature.State()
    state.catalog = try searched()
    state.ingredients.hasStartedLoading = true
    let store = Store(initialState: state) {
      RootFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    let window = try host(RootView(store: store), width: 402, sizeClass: .compact)
    defer { window.isHidden = true }
    _ = try await field(in: window)
    for destination in [RootFeature.Destination.ingredients, .recipes] {
      store.send(.destinationSelected(destination))
      try await Task.sleep(for: .milliseconds(500))
      window.layoutIfNeeded()
    }
    #expect(store.catalog.search == "sour")
  }
}
