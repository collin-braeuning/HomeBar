# Contract: Error Reports

What the app sends when something goes wrong without a crash, and where Firebase is allowed in the code. The reports
themselves are in [diagnostics.md](../../contracts/diagnostics.md#the-reports).

## The reports

The reports table, the catalog causes and the rules for sending moved to
[diagnostics.md](../../contracts/diagnostics.md#the-reports).

## Starting

Nothing is handed to Crashlytics unless `start()` has succeeded. Until then, and always in a debug build, a report is
dropped after its log line. Calling Crashlytics before Firebase has started ends the app.

## How each platform hands a report to Crashlytics

Crashlytics decides how reports are grouped. These shapes give one group per report name.

- **iOS**: `record(error:)` with an `NSError` whose `domain` is the report's name, whose `code` is 0 and whose `userInfo`
  is the details. Crashlytics groups by domain and code.
- **Android**: `recordException(throwable, keys)`. The throwable is the app's own `ReportedError`, its message is the
  report's name, and its stack trace is replaced by one frame whose class is the report's name, because Crashlytics groups
  mostly by stack frames. `keys` is the details.

Crashlytics keeps the 8 newest of these per launch and sends them the next time the app opens. That is why each name
is sent once per launch ([report rules](../../contracts/diagnostics.md#report-rules)):
a store that fails on every tap would push out everything else.

## The boundary

```text
state layer → DiagnosticsClient / Diagnostics ─┬→ the phone's log (as today)
                                               └→ ErrorReporter ── once per name ──→ Crashlytics
app start   → CrashReporting.start ──→ Firebase, then Crashlytics
```

Only these files may import Firebase:

| Platform | File | Holds |
|---|---|---|
| iOS | `ios/HomeBar/Sources/Reporting/FirebaseStart.swift` | A check that the options load, then `FirebaseApp.configure()`. It says whether Firebase started, and does nothing else |
| iOS | `ios/HomeBar/Sources/Reporting/CrashlyticsReporting.swift` | Every Crashlytics call |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/FirebaseStart.kt` | `FirebaseApp.initializeApp`. It says whether Firebase started, and does nothing else |
| Android | `android/app/src/main/kotlin/com/homebar/reporting/CrashlyticsReporting.kt` | Every Crashlytics call |

`make verify-firebase-boundary` fails when another file imports `Firebase…` or `com.google.firebase…`, and when either
build lists an Analytics package, any file sets a Crashlytics user id, or a committed build file turns on the reporting test
build's flag. A later part (login, a database) adds its own file to the list, in its own pull request.

## What the state layer and the app see

| Name | iOS | Android | Behaviour |
|---|---|---|---|
| Error reporter | `ErrorReportingClient` (`@Dependency`) | `ErrorReporter` (interface) | `send(report)` |
| Crash reporting | `CrashReporting` | `CrashReporting` | `start()` at launch |

The test value of each records its calls. On iOS an unset test value fails the test, as `SharedCatalog`'s does.

**`start()`** runs before a store or the catalog is opened. In a release build it starts Firebase, and Crashlytics starts
with it. In any other build it does nothing, so nothing is collected or sent. If Firebase can't start, for example because a
clone has no config file, the app goes on without reports.
