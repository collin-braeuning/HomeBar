import Foundation
import Testing

@testable import HomeBar

/// A case of specs/contracts/fixtures/reports/error-report-cases.json.
struct ReportCase: Decodable, Sendable, CustomTestStringConvertible {
  var id: String
  var channel: String
  var input: ReportInput
  var report: ReportExpectation?

  var testDescription: String { id }

  var expected: [ErrorReport] {
    guard let report else { return [] }
    let details = report.details.mapValues { detail in
      switch detail {
      case .number(let number): ErrorReport.Detail.number(number)
      case .text(let text): ErrorReport.Detail.text(text)
      }
    }
    return [ErrorReport(name: report.name, details: details)]
  }

  static let all: [ReportCase] = {
    struct File: Decodable { var cases: [ReportCase] }
    let url = FixtureLoader.fixtureURL("reports/error-report-cases.json")
    // A file that can't be read leaves no cases, which `casesWereRead` fails on.
    guard let data = try? Data(contentsOf: url) else { return [] }
    return (try? JSONDecoder().decode(File.self, from: data).cases) ?? []
  }()
}

struct ReportInput: Decodable, Sendable {
  var index: Int?
  var entryId: UUID?
  var field: ReportField?
  var reason: String?
  var count: Int?
  var catalog: String?
  var cause: String?
  var operation: String?
  var error: String?
}

/// A skip has a list of paths, dropped alternatives one.
enum ReportField: Decodable, Sendable {
  case one(String)
  case many([String])

  init(from decoder: any Decoder) throws {
    let value = try decoder.singleValueContainer()
    if let text = try? value.decode(String.self) {
      self = .one(text)
    } else {
      self = .many(try value.decode([String].self))
    }
  }
}

struct ReportExpectation: Decodable, Sendable {
  var name: String
  var details: [String: ReportDetail]
}

enum ReportDetail: Decodable, Sendable {
  case number(Int)
  case text(String)

  init(from decoder: any Decoder) throws {
    let value = try decoder.singleValueContainer()
    if let number = try? value.decode(Int.self) {
      self = .number(number)
    } else {
      self = .text(try value.decode(String.self))
    }
  }
}
