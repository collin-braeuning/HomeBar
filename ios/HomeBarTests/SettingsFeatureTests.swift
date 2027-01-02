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

  @Test("Test error reports the two stores in turn, each with the error ReportingTest")
  func testErrors() async {
    let reported = LockIsolated<[String]>([])
    var state = SettingsFeature.State(version: "1.2.3")
    state.reportingTest = true
    let store = TestStore(initialState: state) {
      SettingsFeature()
    } withDependencies: {
      $0.diagnostics = FixtureLoader.silentDiagnostics
      $0.diagnostics.recordPantryFailure = { operation, error in
        reported.withValue { $0.append("pantry \(operation.rawValue) \(error)") }
      }
      $0.diagnostics.recordPreferencesFailure = { operation, error in
        reported.withValue { $0.append("preferences \(operation.rawValue) \(error)") }
      }
    }
    await store.send(.testErrorTapped) { $0.isPantryErrorNext = false }
    await store.send(.testErrorTapped) { $0.isPantryErrorNext = true }
    await store.send(.testErrorTapped) { $0.isPantryErrorNext = false }
    #expect(
      reported.value == [
        "pantry write ReportingTest", "preferences write ReportingTest", "pantry write ReportingTest"
      ]
    )
  }

  @Test("without the flag, neither test action does anything")
  func testActionsAreOff() async {
    let store = TestStore(initialState: SettingsFeature.State(version: "1.2.3")) { SettingsFeature() }
    await store.send(.testErrorTapped)
    await store.send(.testCrashTapped)
  }
}
