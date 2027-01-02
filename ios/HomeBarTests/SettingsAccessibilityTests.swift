import ComposableArchitecture
import SwiftUI
import Testing
import UIKit

@testable import HomeBar

/// SHL-059 to SHL-061: what Settings gives assistive technology, and where its rows go.
extension MatchAccessibilityTests {
  private var settingsRows: [String] {
    [Copy.Settings.whatIsSent, Copy.Settings.privacyPolicy, Copy.Settings.version("1.2.3")]
  }

  private func settingsView(opened: LockIsolated<[URL]> = LockIsolated([])) -> SettingsView {
    SettingsView(
      store: Store(initialState: SettingsFeature.State(version: "1.2.3")) {
        SettingsFeature()
      } withDependencies: {
        $0.openURL = OpenURLEffect { url in
          opened.withValue { $0.append(url) }
          return true
        }
      }
    )
  }

  @Test("Settings reads its title as a heading, then the text, the link and the version")
  func settingsElements() async throws {
    let opened = LockIsolated<[URL]>([])
    var activated = false
    var barTitle: String?
    let elements = try await read(
      settingsView(opened: opened),
      inspect: { barTitle = Self.navigationBar(in: $0)?.topItem?.title },
      until: { found in
        let isReady = settingsRows.allSatisfy { row in found.contains { $0.label == row } }
        if isReady, !activated {
          activated = found.first { $0.isLink }?.object?.accessibilityActivate() ?? false
        }
        return isReady && !opened.value.isEmpty
      }
    )

    // The title is the navigation bar's own, which VoiceOver reads as a heading. A test can't see
    // that trait, and the bar comes after the content in the view tree.
    #expect(barTitle == Copy.Destination.settings)
    let rows = elements.filter { $0.label != Copy.Destination.settings }
    #expect(rows.map(\.label) == settingsRows)
    #expect(rows.map(\.isHeader) == [false, false, false])
    #expect(rows.map(\.isLink) == [false, true, false])
    #expect(rows.filter(\.isAction).map(\.label) == [Copy.Settings.privacyPolicy])
    #expect(activated)
    #expect(opened.value == [SettingsFeature.privacyPolicy])
  }

  @Test("at the largest text size every row of Settings can be scrolled to (SHL-032)")
  func settingsAtLargestSize() async throws {
    var seen: Set<String> = []
    _ = try await read(
      settingsView().dynamicTypeSize(.accessibility5), width: 667, height: 375,
      until: { found in
        seen.formUnion(found.map(\.label))
        // The form builds a row only once it is near the screen, so scroll on between reads.
        for scroll in Self.visibleScrollViews() {
          let bottom = scroll.contentSize.height + scroll.adjustedContentInset.bottom - scroll.bounds.height
          scroll.contentOffset.y = min(bottom, scroll.contentOffset.y + 100)
        }
        return settingsRows.allSatisfy(seen.contains)
      }
    )
    #expect(settingsRows.filter { !seen.contains($0) } == [])
  }

  private static func navigationBar(in view: UIView) -> UINavigationBar? {
    (view as? UINavigationBar) ?? view.subviews.lazy.compactMap { navigationBar(in: $0) }.first
  }

  private static func visibleScrollViews() -> [UIScrollView] {
    UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }
      .flatMap(\.windows).filter { $0.frame.height == 375 && !$0.isHidden }
      .compactMap { scrollView(in: $0) }
  }

  @Test("Settings keeps its rows on one side of a hinge (SHL-025)", arguments: [CGFloat(200), 500])
  func settingsClearOfHinge(foldAt: CGFloat) async throws {
    let fold = (frame: CGRect(x: foldAt, y: 0, width: 20, height: 4000), isActive: true)
    let elements = try await read(
      settingsView().environment(\.stubbedHingeRegions, [fold]), width: 800,
      until: { found in settingsRows.allSatisfy { row in found.contains { $0.label == row } } }
    )
    let side = MessagePlacement.make(contentWidth: 800, folds: [fold])
    let rows = elements.filter { settingsRows.contains($0.label) }
    #expect(rows.count == 3)
    for row in rows {
      #expect(row.frame.minX >= side.offset - 0.5, "\(row.label)")
      #expect(row.frame.maxX <= side.offset + side.width + 0.5, "\(row.label)")
    }
  }

  @Test(
    "in a wide window the rows of Settings are at most 600 wide, from the leading edge (SHL-061)",
    // No hinge, and a hinge whose wider side is more than 600.
    arguments: [nil, 200] as [CGFloat?]
  )
  func settingsWidth(foldAt: CGFloat?) async throws {
    let folds = foldAt.map { [(frame: CGRect(x: $0, y: 0, width: 20, height: 4000), isActive: true)] } ?? []
    let start = foldAt.map { $0 + 20 } ?? 0
    let elements = try await read(
      settingsView().environment(\.stubbedHingeRegions, folds), width: 1032,
      until: { found in settingsRows.allSatisfy { row in found.contains { $0.label == row } } }
    )
    let rows = elements.filter { settingsRows.contains($0.label) }
    #expect(rows.count == 3)
    for row in rows {
      #expect(row.frame.minX >= start - 0.5, "\(row.label)")
      #expect(row.frame.minX <= start + 40, "\(row.label)")
      #expect(row.frame.maxX <= start + 600 + 0.5, "\(row.label)")
    }
  }

  @Test("only the reporting test build has Test crash and Test error (SCI-064)", arguments: [false, true])
  func settingsTestRows(isTestBuild: Bool) async throws {
    var state = SettingsFeature.State(version: "1.2.3")
    // What the build says, which is off in every committed configuration.
    #expect(!state.reportingTest)
    state.reportingTest = isTestBuild
    let view = SettingsView(store: Store(initialState: state) { SettingsFeature() })
    let elements = try await read(
      view, until: { found in settingsRows.allSatisfy { row in found.contains { $0.label == row } } }
    )
    let tests = elements.map(\.label).filter { [ReportingTest.crash, ReportingTest.error].contains($0) }
    #expect(tests == (isTestBuild ? [ReportingTest.crash, ReportingTest.error] : []))
  }

  @Test("the app has Settings as its third destination")
  func settingsDestination() async throws {
    var state = RootFeature.State()
    state.destination = .settings
    let store = Store(initialState: state) {
      RootFeature()
    } withDependencies: {
      $0.sharedCatalog = FixtureLoader.sharedCatalog(
        fixture: "valid-minimal.json", diagnostics: FixtureLoader.silentDiagnostics
      )
      $0.diagnostics = FixtureLoader.silentDiagnostics
    }
    let elements = try await read(RootView(store: store), until: Copy.Destination.settings)
    let tabs = [Copy.Destination.recipes, Copy.Destination.ingredients, Copy.Destination.settings]
    let buttons = elements.filter { $0.isButton && tabs.contains($0.label) }
    // The tab bar publishes each tab twice, once for each of its layers.
    #expect(Array(buttons.map(\.label).prefix(tabs.count)) == tabs)
    #expect(Set(buttons.map(\.label)) == Set(tabs))
    #expect(Set(buttons.filter(\.isSelected).map(\.label)) == [Copy.Destination.settings])
  }
}
