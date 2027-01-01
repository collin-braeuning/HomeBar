# Quickstart: Checking 029

## Automatic

- `make verify-firebase-boundary`. Then add `import FirebaseCore` to any other iOS file and run it again: it fails and
  names the file. Undo it.
- `make verify-copy verify-screenshot-scenarios`
- Both platforms' test suites. Every row of the [reports table](./contracts/error-reports.md#the-reports) has a test.

## By hand

Use the test build (`make ios-reporting-test`, `make android-reporting-test`). It is a release build with two more rows in
About, "Test crash" and "Test error". Use a real phone for each platform if there is one.

1. **A crash (SC-001)**: press Test crash, open the app again and wait up to 10 minutes. The dashboard shows it with the
   right file and line. On iOS, run it without the debugger, or the debugger keeps the crash.
2. **An error**: press Test error twice, then close and open the app. The dashboard shows one, with its name and details.
3. **Grouping**: do step 2 on both platforms with two different report names. Each name is one issue.
4. **Offline (SC-005)**: in airplane mode, go through both lists, a recipe and the filters, then crash the app. Open it
   still offline, then again online. The crash arrives.
5. **Off (SC-003)**: record the phone's traffic with a proxy such as Proxyman or Charles. Turn the switch off, press Test
   error, press Test crash, and open the app again. There is no request to a Google or Firebase address. Turn it on and
   open the app once more: neither of the two arrives.
6. **Off lasts**: turn it off, install the same build over the app, and open About. It is still off.
7. **A debug build**: run one and crash it. Nothing arrives.
8. **Speed (SC-004)**: time 10 cold launches of a release build of `main` and of this branch on the same phone, to the
   first recipe card. Compare the medians.
9. **About**: VoiceOver and TalkBack, the largest text size, dark, a half-open foldable, and an iPad. The policy opens in
   the browser.
10. **Permissions**: the release app's merged Android manifest has `INTERNET` and `ACCESS_NETWORK_STATE` and no
    `AD_ID`. They are the app's first network permissions, and neither shows a question.
11. **Apple's privacy report**: make it from the archived build in Xcode, and compare it with
    [the suggested answers](./contracts/about.md#the-store-forms-suggested-answers).

Record 1, 3, 5, 8 and 10 in the last pull request's description.
