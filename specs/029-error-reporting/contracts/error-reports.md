# Contract: Error Reports

What the app sends when something goes wrong without a crash, and where Firebase is allowed in the code. The reports
themselves are in [diagnostics.md](../../contracts/diagnostics.md#the-reports).

## The reports

The reports table, the catalog causes and the rules for sending moved to
[diagnostics.md](../../contracts/diagnostics.md#the-reports).

## Starting, handing over and the boundary

These moved to [diagnostics.md](../../contracts/diagnostics.md#delivery) and
[its boundary](../../contracts/diagnostics.md#the-boundary).

## What the state layer and the app see

| Name | iOS | Android | Behaviour |
|---|---|---|---|
| Error reporter | `ErrorReportingClient` (`@Dependency`) | `ErrorReporter` (interface) | `send(report)` |
| Crash reporting | `CrashReporting` | `CrashReporting` | `start()` at launch |

The test value of each records its calls. On iOS an unset test value fails the test, as `SharedCatalog`'s does.

**`start()`** runs before a store or the catalog is opened. In a release build it starts Firebase, and Crashlytics starts
with it. In any other build it does nothing, so nothing is collected or sent. If Firebase can't start, for example because a
clone has no config file, the app goes on without reports.
