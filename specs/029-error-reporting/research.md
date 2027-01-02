# Research: Crash and Error Reports

Web pages were read on 2027-01-01, some as stored copies up to two weeks old. What couldn't be checked says so. Nothing
here was built or run.

## R1 — Crashlytics, and what it costs

Firebase Crashlytics is free for mobile apps on both of Firebase's plans, and the free plan needs no payment card. It
covers crashes, errors the app records itself, and on Android the times the system says an app stopped responding.
iOS has no equivalent of that last one in Crashlytics; Xcode's Organizer shows hangs from App Store builds.

The alternatives (Sentry, or Supabase with either) were compared in the chat, and Collin chose Firebase.

## R2 — No Google Analytics

Firebase recommends Analytics beside Crashlytics, for one thing: a trail of the screens before a crash. It isn't
required, and the share of crash-free users no longer depends on it. It would collect how people use the app, which
changes the privacy policy and both store forms. So it is left out, and the Firebase project is created without it.

If a crash ever can't be explained without that trail, Crashlytics' own `log` can record the current screen. That is a
new row of decisions, not a default.

## R3 — One report per name per launch

Crashlytics keeps only the eight newest recorded errors of a launch and sends them the next time the app opens. A store
that fails on every tap would fill that in seconds. Sending each name once per launch keeps the first of each, which is
usually the cause. Rejected: a limit on the total (a flood of skipped entries would use it up before a store failure) and
a time window (more state and a clock, for no better answer).

## R4 — The seam is the diagnostics channels

Every problem already goes through `DiagnosticsClient` (iOS) and `Diagnostics` (Android), once each, and every channel
has a test double. The report is made there, beside the log line, so no reducer, presenter or store changes how it
reports. Rejected: a general `Logger` that screens call with text. It invites free text, and free text is how personal
data gets out.

Two things need fixing first, because they were harmless only while nothing left the phone:

- **Android's catalog reason carries the parser's message** (`"Not valid JSON: ${e.message}"`, `CatalogRepository.kt`).
  `diagnostics.md` already says the reason comes from a fixed set, so this is a fault today. It becomes an enum with
  the four causes iOS's `CatalogError` has.
- **Operations and causes are strings.** `docs/reference-slice.md` asks for enums for closed sets. They become enums, so
  the compiler checks the reports table.

**iOS error names say too little.** `String(describing: type(of: error))` gives `SwiftDataError` or `NSError` for
nearly everything. The `NSError` domain and code tell a full disk from a damaged file. Android's class names
(`SQLiteFullException`, `SQLiteDatabaseCorruptException`) already do. Names of the app's own and its libraries' exceptions
are shortened in a release build, so `proguard-rules.pro` keeps the names of `Throwable` classes.

iOS doesn't report a failed pantry read or observation today (#169), so those two reports can't occur there until #169 is
fixed. This feature doesn't fix it.

## R5 — On for everyone, with no switch

| | On, no switch (taken) | On, with a switch | Ask on first launch |
|---|---|---|---|
| Reports received | All | Nearly all | Only from those who agree |
| To build and test | Least | The switch, its saved choice, and proof that off sends nothing (R6) | The same, and a question |
| Interrupts | Never | Never | At first launch, against SHL-007 |
| Apple 5.1.1(ii) | Asks for consent, and for a way to withdraw it | Withdrawing is covered | Covered |

Collin chose this on 2027-01-01: most apps send crash reports without asking or offering a switch, and Crashlytics is on by
default when it is added. What both stores do check is a privacy policy link inside the app and the privacy forms, and those
stay.

It isn't free of risk. Apple's text asks for consent "even if such data is considered to be anonymous", and some privacy
laws, the EU's among them, may too. That wasn't checked with a lawyer. If a reviewer raises it, add the switch as R6 says.

## R6 — If a switch is added later

Nothing now makes it harder: every Crashlytics call is in one file, and `start()` is the one place that would read the
choice. What was learned before it was dropped:

- Turning Crashlytics' collection off takes effect at the next launch. It keeps crash details on the phone meanwhile and
  **sends them when it is turned on again**. So unsent reports have to be deleted when the choice changes, and at each
  launch with it off. Android's reference documents `deleteUnsentReports`; iOS's reference page couldn't be read.
- Firebase's privacy page says "it's not possible to entirely disable data collection while using those services", and it
  isn't clear whether that includes an app with Crashlytics' collection off. Record the phone's traffic before promising
  that off sends nothing.
- If something is sent, not starting Firebase while it is off works only until sign-in uses Firebase too.

## R7 — The config files stay out of the repository

`GoogleService-Info.plist` and `google-services.json` hold identifiers and an API key. Firebase says that "API keys for
Firebase services are OK to include in code or checked-in config files", and every released app contains them, so they
can't be kept secret. They still stay out of the repository, which is public:

- With the files committed, a release build of anyone's clone would send its crashes to this project.
- Bots search public repositories for keys, a committed key stays in the history, and GitHub may raise an alert about it.
- 016 keeps Supabase's values out too, so there is one rule.

Both files are in `.gitignore`. Collin keeps a copy of each, and puts it on the machine that makes that platform's release
builds. A clone and CI build without them, and then the app runs without reports:

- **Android**: the Google services plugin fails the build when its file is missing. So the build applies it and the
  Crashlytics plugin only when the file is there.
- **iOS**: the Xcode project is committed and lists every file in the app's folder, so a listed plist would break a clone.
  `ios/project.yml` leaves it out, and a build step for the Release configuration copies it into the app when it is there.
  The symbol script runs only then too.
- **A release build without its file** prints a warning that names the file, so that a release isn't made without reports
  by accident. CI needs no secret, because it only checks that the app builds.

What still holds:

- Anyone can take the key out of a released app and send false crash reports. Limiting each key to its app in Google Cloud
  makes that harder.
- What will protect data later is the database's security rules and App Check, never a hidden config file. That is for
  the sync spec.
- Never add the Gemini API to these keys, and never commit a service account key.

Committing both was the first choice, for a build without extra steps. It was dropped because the build can do without them.

## R8 — Readable code lines

- **iOS**: Crashlytics needs each build's dSYM file. Firebase's script runs as the last build step, only for the Release
  configuration, with the input files its page lists. The project has `ENABLE_USER_SCRIPT_SANDBOXING: YES`, which is why
  the list matters. Linking needs `-ObjC`.
- **Android**: R8 renames code in release builds, so Crashlytics needs the mapping file, which its Gradle plugin uploads.
  CI builds the release app on every Android pull request only to see that it builds, and must not upload. So the upload is
  on except where `CI` is set. The opposite default was rejected: forgetting it once makes a release's crashes unreadable.

## R9 — Versions

The newest on 2027-01-01, to be confirmed when added: firebase-ios-sdk 13.3.0 (needs Xcode 26.2 or later), Firebase BoM
35.3.0 with Crashlytics 21.1.1 (minimum API 24), Google services plugin 4.6.0, Crashlytics Gradle plugin 3.0.8.

- **AGP 9.5.3 isn't confirmed.** Firebase's pages say nothing of AGP 9. One report of the plugin failing with it turned
  out to be the reporter's own setup, and a release-build crash was fixed in Crashlytics 20.0.1. So T020 adds the plugins
  first, before any code depends on them.
- **iOS build time.** Firebase's package brings several others, and Xcode downloads them all. The iOS CI job is already
  slow (#41, #46). T021 measures the build before and after and says so in the pull request.

## R10 — Room for what comes later

What is done now so that later is easy, and nothing more:

1. **One Firebase project with both apps in it.** Login, the database and sync use the same project and config files.
2. **Starting Firebase is its own file**, apart from crash reporting. Another product starts after it.
3. **Each Firebase product has one file per platform** that may import it, and a check holds the list. Screens and state
   use the app's own types. This is also what keeps leaving Firebase possible.

Not done now: a second project for development. Firebase recommends one per environment, but debug builds send nothing, so
it would be empty. It is worth making when a database holds real people's data. Its config file goes in
`android/app/src/debug/`, and iOS needs a step that picks the file.

Don't create the Firestore database in the console yet. Its location is chosen once.

## R11 — What 016 (sign-in) would need to change

Feature 016 (#63, draft PR #92) is written for Supabase. It isn't changed here. Its shape survives: the screens and state
see only the app's own account types, so the Account screen, its states and the move of records stay.

- **Owner ids.** Every record's owner is a UUID, and 016 uses Supabase's user id, which is one. A Firebase user id is a
  string whose format Firebase says not to rely on, and it isn't a UUID. 016 needs a rule for an account's UUID, such as
  one made at first sign-in and kept with the account. This is the one real design change.
- **Deleting an account.** 016 writes a server function because Supabase needs a secret key for it. Firebase's guides
  revoke Apple's token and delete the user from the app on both platforms, so the function may not be needed.
- **Apple's key.** Supabase needs a new secret every six months for Android. Firebase's setup takes the key itself. Its
  page doesn't say whether anything must be renewed.
- **The rest**: `contracts/supabase.md`, the setup tasks T001 to T006, the libraries, and the config-file rule (R7).
- **Sync** (not specified anywhere yet): Firestore keeps the last write to arrive, while the app's records are written to
  be merged by `updatedAt` (SHL-045). The sync spec has to choose.

Issue #63 still has the "has plan" label, and its plan says Supabase. Someone picking it up would build the wrong thing.

## Sources

- Crashlytics setup: https://firebase.google.com/docs/crashlytics/ios/get-started and
  https://firebase.google.com/docs/crashlytics/android/get-started
- Limits, grouping and turning collection off: https://firebase.google.com/docs/crashlytics/ios/customize-crash-reports
  and https://firebase.google.com/docs/crashlytics/android/customize-crash-reports
- Android reference: https://firebase.google.com/docs/reference/android/com/google/firebase/crashlytics/FirebaseCrashlytics
- Crash-free numbers without Analytics: https://firebase.google.com/docs/crashlytics/crash-free-metrics
- Code lines on Android: https://firebase.google.com/docs/crashlytics/android/get-deobfuscated-reports
- API keys: https://firebase.google.com/docs/projects/api-keys, and the Android file:
  https://firebase.google.com/docs/android/google-services-plugin-and-file
- Prices: https://firebase.google.com/pricing
- What Firebase collects: https://firebase.google.com/support/privacy,
  https://firebase.google.com/docs/ios/app-store-data-collection and
  https://firebase.google.com/docs/android/play-data-disclosure
- Separate projects: https://firebase.google.com/docs/projects/dev-workflows/general-best-practices
- Releases: https://firebase.google.com/support/release-notes/ios and
  https://firebase.google.com/support/release-notes/android
- AGP 9: https://github.com/firebase/firebase-android-sdk/issues/7652 and
  https://github.com/firebase/firebase-android-sdk/issues/7367
- Apple's rules, 5.1.1: https://developer.apple.com/app-store/review/guidelines/, and its privacy answers:
  https://developer.apple.com/app-store/app-privacy-details/
- Google Play: https://support.google.com/googleplay/android-developer/answer/10144311 and
  https://support.google.com/googleplay/android-developer/answer/10787469
- Apple sign-in through Firebase: https://firebase.google.com/docs/auth/ios/apple and
  https://firebase.google.com/docs/auth/android/apple
- User id format: https://groups.google.com/g/firebase-talk/c/5ENGCX8y04M
