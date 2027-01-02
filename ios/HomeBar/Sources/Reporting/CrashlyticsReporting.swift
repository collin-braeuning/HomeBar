import FirebaseCrashlytics
import Foundation

/// Every Crashlytics call is here. Only to be called once Firebase has started.
enum CrashlyticsReporting {
  static func record(_ report: ErrorReport) {
    Crashlytics.crashlytics().record(error: error(for: report))
  }

  /// Crashlytics groups by domain and code, which gives one group per report name.
  static func error(for report: ErrorReport) -> NSError {
    let details: [String: Any] = report.details.mapValues { detail in
      switch detail {
      case .number(let number): number
      case .text(let text): text
      }
    }
    return NSError(domain: report.name, code: 0, userInfo: details)
  }
}
