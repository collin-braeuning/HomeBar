import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// SHL-059 to SHL-061 in specs/areas/app-shell.md.
@MainActor
struct SettingsFeatureTests {
  @Test("the version is the app's own")
  func version() throws {
    let info = try #require(Bundle.main.infoDictionary)
    let expected = try #require(info["CFBundleShortVersionString"] as? String)
    #expect(SettingsFeature.State().version == expected)
    #expect(!expected.isEmpty)
    #expect(Copy.Settings.version("1.2.3") == "Version 1.2.3")
  }

  @Test("pressing the privacy policy opens its published address, once")
  func privacyPolicy() async {
    let opened = LockIsolated<[URL]>([])
    let store = TestStore(initialState: SettingsFeature.State()) {
      SettingsFeature()
    } withDependencies: {
      $0.openURL = OpenURLEffect { url in
        opened.withValue { $0.append(url) }
        return true
      }
    }
    await store.send(.privacyPolicyTapped).finish()
    #expect(opened.value == [URL(string: "https://collin-braeuning.github.io/HomeBar/privacy")!])
  }
}
