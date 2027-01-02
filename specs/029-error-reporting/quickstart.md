# Quickstart: Checking 029

## Automatic

- `make verify-firebase-boundary`. Then add `import FirebaseCore` to any other iOS file and run it again: it fails and
  names the file. Undo it.
- `make verify-copy verify-screenshot-scenarios`
- Both platforms' test suites. Every row of the [reports table](./contracts/error-reports.md#the-reports) has a test.
- A release build of each app in a fresh clone, without the Firebase files: it builds, prints a warning that names the
  missing file, and the app runs.

## By hand

Use the test build (`make ios-reporting-test`, `make android-reporting-test`). It is a release build with two more rows in
Settings, "Test crash" and "Test error". Use a real phone for each platform if there is one.

1. **A crash (SC-001)**: press Test crash, open the app again and wait up to 10 minutes. The dashboard shows it with the
   right file and line. On iOS, run it without the debugger, or the debugger keeps the crash.
2. **An error**: press Test error three times, then close and open the app. The presses send `pantry-store-failed.write`,
   `preferences-store-failed.write` and the first again. The dashboard shows each name once, with its details.
3. **Grouping**: do step 2 again on both platforms. Each name is still one issue, now with two events.
4. **Offline (SC-005)**: in airplane mode, go through both lists, a recipe and the filters, then crash the app. Open it
   still offline, then again online. The crash arrives.
5. **A debug build (SC-003)**: record the phone's traffic with a proxy such as Proxyman or Charles. Run a debug build, crash
   it and open it again. There is no request to a Google or Firebase address, and nothing arrives.
6. **Speed (SC-004)**: time 10 cold launches of a release build of `main` and of this branch on the same phone, to the
   first recipe card. Compare the medians.
7. **Settings**: VoiceOver and TalkBack, the largest text size, dark, a half-open foldable, and an iPad. The policy opens in
   the browser.
8. **Permissions**: the release app's merged Android manifest has `INTERNET` and `ACCESS_NETWORK_STATE` and no
    `AD_ID`. They are the app's first network permissions, and neither shows a question.
9. **Apple's privacy report**: make it from the archived build in Xcode, and compare it with
    [the suggested answers](./contracts/settings.md#the-store-forms-suggested-answers).

Not checked: that Android's reports of the app not responding arrive. FR-001 relies on Crashlytics for those.

Record 1, 3, 5, 6 and 8 in the last pull request's description.
