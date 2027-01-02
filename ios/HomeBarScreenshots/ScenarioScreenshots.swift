import Foundation
import Testing
import UIKit

@testable import HomeBar

/// One scenario at one size class, from the contract.
struct ScreenshotCase: Sendable, Hashable, CustomTestStringConvertible {
  var scenarioID: String
  var size: SizeClass
  var testDescription: String { "\(scenarioID) \(size.rawValue)" }
}

/// Renders every scenario of `specs/contracts/screenshots/scenarios.json` at each of its iOS
/// sizes into `HOMEBAR_SCREENSHOT_DIR`, and writes `manifest-ios.json` beside them. Asserts nothing
/// about pixels: a failure here means a scenario could not be applied or rendered.
@Suite(.serialized)
@MainActor
struct ScenarioScreenshots {
  nonisolated static let repoRoot = URL(fileURLWithPath: #filePath)
    .deletingLastPathComponent()  // HomeBarScreenshots
    .deletingLastPathComponent()  // ios
    .deletingLastPathComponent()  // repo root
  nonisolated static let fixturesDirectory = repoRoot.appendingPathComponent(
    "specs/contracts/fixtures", isDirectory: true
  )
  nonisolated static let contractURL = repoRoot.appendingPathComponent(
    "specs/contracts/screenshots/scenarios.json"
  )
  nonisolated static let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000cc")!

  nonisolated static let file = try? ScenarioFile.load(from: contractURL)
  nonisolated static let cases: [ScreenshotCase] = (file?.scenarios ?? []).flatMap { scenario in
    scenario.iosSizes.map { ScreenshotCase(scenarioID: scenario.id, size: $0) }
  }

  /// `ios_<width>pt_<screen>-<size>[-<variant>].png`.
  nonisolated static func fileName(
    _ scenario: Scenario, size: SizeClass, file: ScenarioFile
  ) -> String {
    let width = Int(file.sizes[size]?.width ?? 0)
    return "ios_\(width)pt_\(scenario.fileStem(size: size)).png"
  }

  @Test("the contract loads and lists cases")
  func contractLoads() throws {
    let file = try ScenarioFile.load(from: Self.contractURL)
    #expect(!file.scenarios.isEmpty)
    #expect(!Self.cases.isEmpty)
  }

  @Test("render", arguments: cases)
  func render(_ item: ScreenshotCase) async throws {
    let directory = try ScreenshotRenderer.outputDirectory()
    let file = try ScenarioFile.load(from: Self.contractURL)
    let scenario = try file.scenario(id: item.scenarioID)
    guard let size = file.sizes[item.size] else {
      throw ScenarioError.invalid("no size '\(item.size.rawValue)'")
    }

    let image: UIImage
    do {
      let loaded = try await ScenarioLoader.load(
        scenario, in: file, fixturesDirectory: Self.fixturesDirectory, owner: Self.owner
      )
      image = try await ScreenshotRenderer.render(loaded, size: size)
    } catch let error as ScenarioError {
      Issue.record("\(error)")
      return
    }

    let name = Self.fileName(scenario, size: item.size, file: file)
    try ScreenshotRenderer.write(image, named: name, in: directory)
    #expect(Int(image.size.width) == Int(size.width))
    try writeManifest(file: file, directory: directory)
  }

  /// Lists the contract's images that exist now, so a stale file from a removed scenario is not
  /// claimed. Rewritten after each render; the last one is the complete list.
  private func writeManifest(file: ScenarioFile, directory: URL) throws {
    let expected = file.scenarios.flatMap { scenario in
      scenario.iosSizes.map { Self.fileName(scenario, size: $0, file: file) }
    }
    let present = expected.filter {
      FileManager.default.fileExists(atPath: directory.appendingPathComponent($0).path)
    }.sorted()

    let env = ProcessInfo.processInfo.environment
    let xcode = Self.xcodeVersion() ?? "unknown"
    let manifest: [String: Any] = [
      "xcode": xcode,
      "simulator": env["SIMULATOR_DEVICE_NAME"] ?? "unknown",
      "runtime": "iOS " + (env["SIMULATOR_RUNTIME_VERSION"] ?? "unknown"),
      "scenarioSchemaVersion": file.schemaVersion,
      "files": present
    ]
    let data = try JSONSerialization.data(
      withJSONObject: manifest, options: [.prettyPrinted, .sortedKeys]
    )
    try data.write(to: directory.appendingPathComponent("manifest-ios.json"))
  }

  /// `DTXcode` is Xcode's numeric version in the built bundle's Info.plist: 2710 is 27.1.
  private static func xcodeVersion() -> String? {
    guard let raw = Bundle.main.infoDictionary?["DTXcode"] as? String, let version = Int(raw)
    else { return nil }
    let (major, minor, patch) = (version / 100, (version / 10) % 10, version % 10)
    return patch == 0 ? "\(major).\(minor)" : "\(major).\(minor).\(patch)"
  }
}
