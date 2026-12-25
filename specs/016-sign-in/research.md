# Research: Sign-in and Account Identity (016)

Facts from the web were read on 2026-12-25 (pages served as cached copies dated 2026-12-23 and
2026-12-24). Where something could not be checked, it says so. Library versions are deliberately
not pinned here: confirm each against its release page when the task that adds it runs.

---

## R1 — Approach: what "SSO without hosting our own auth" can be (★ A1)

The issue wants sign-in with SSO providers and no auth to run, "even through a provider like
firebase". Three readings are realistic.

### Option A — Native provider sign-in, verified by Supabase Auth (recommended)

The app shows Apple's or Google's own sheet, gets an ID token (a signed statement from Apple or
Google saying who the person is), and hands it to Supabase Auth with `signInWithIdToken`
(`supabase-swift`) / `signInWith(IDToken)` (`supabase-kt`). Supabase checks the signature and the
audience (our client IDs), creates or finds the user, and returns a session.

- **What we don't run**: no auth server, no password store, no sign-in web page, no redirect on
  iOS. Supabase is hosted; we configure it in a dashboard.
- **What it costs**:
  - A Supabase project (Collin's account), with Apple and Google enabled and our client IDs
    listed. The free plan covers this app's scale; free projects are paused after a period of
    inactivity, and pricing and limits were not checked tonight.
  - An Apple Developer Services ID and signing key for Apple sign-in on Android, because Android
    has no native Apple sign-in and must use the browser OAuth flow. Supabase's docs say Apple
    requires a new secret generated from that key **every 6 months** for OAuth flows; native-only
    iOS would not need it. That is a twice-yearly chore (A3 accepts it; R3 gives the cheaper
    alternative).
  - Google Cloud OAuth clients: one Web, one iOS, one Android (with the signing certificate's
    SHA-1).
  - One small server function for account deletion (R4), because deleting a user and revoking
    Apple tokens need keys that must never be in the app.
  - A privacy policy and Play's deletion web page (R8).
- **Why it fits**: the constitution already pins Supabase for v3, including authentication, so
  no amendment; the user id it issues is a UUID, which is exactly the shape every record's owner
  reference already has (002 data model), so records can be owned by the account with no schema
  change (R2); and the same project later holds the synced data under row-level security keyed
  on that id.
- **Honest tension with the issue**: Supabase Auth *is* hosted auth, in the same family as
  Firebase Auth. What this option avoids is running or writing auth, not having an auth
  provider. There is no way to have one account across an iPhone and an Android phone without
  some service that verifies identity and holds data; this is the smallest one that also covers
  sync.

### Option B — Provider sign-in with no backend at all

The app shows Apple's or Google's sheet and keeps the identity it gets (a stable user id per
provider, and an email). Nothing leaves the device.

- **What it costs**: almost nothing to set up (no Supabase; Google still needs OAuth clients).
- **What it gives**: a name on a screen. The id can't be checked by anyone else, no other device
  can see data under it, and Apple's id for a person differs per developer team while Google's is
  unrelated to Apple's, so it can't even recognise the same person across the two platforms. It
  can't sync, back up or restore. It would satisfy "log in" literally and serve no purpose; it
  would still oblige account deletion (R4) because the stores treat it as account creation.
- **Variant considered**: Google sign-in on both platforms plus the user's own Google Drive app
  data folder as the sync store. No backend of ours, cross-platform, but it makes the backend
  Google Drive instead of Supabase (constitution amendment), excludes anyone without a Google
  account, and pushes merge logic into whole-file reconciliation. Rejected.

### Option C — Amend the constitution for a different backend

Firebase Auth + Firestore, or a self-hosted service. The issue itself rules out Firebase-like
overhead, and anything self-hosted is more overhead, not less. CloudKit is prohibited (single
platform). No candidate is cheaper than A while keeping cross-platform accounts.

**Decision**: Option A. If Collin decides accounts are not worth a backend at all, the right
outcome is to close #63 (or park it) rather than build B: the owner wiring in this spec's part 1
(R2) is still worth having, because it keeps custom cocktails (#64) ready for accounts.

---

## R2 — Making records belong to the account

**Today**: every pantry, favorite and unit record has `ownerId`, set from a local owner UUID made
on first launch (`ios/HomeBar/Sources/Pantry/OwnerIdentityClient.swift`,
`android/app/src/main/kotlin/com/homebar/pantry/OwnerIdentity.kt`). On iOS the owner is read
**once**, when each store client is built (`PantryClient.liveValue`, `RecipePreferencesClient.liveValue`
call `OwnerIdentityClient.liveValue.ownerID()`), so it is fixed for the process. Android reads it
on every repository call, but each observation is bound to the owner it started with.

**Decision**:

1. **Active owner** = the account's user id when signed in, else the local owner. A new
   `ActiveOwner` dependency (iOS) / interface (Android) gives the current value and a stream of
   changes. The local owner stays where 002 put it, unchanged.
2. Every store reads the active owner on **every call**, and every `observe` stream switches to
   the new owner when it changes (Android `flatMapLatest`; iOS: the store re-publishes to
   observers when the owner changes). Reducers and presenters don't change: they keep observing
   the same streams, which simply emit the new owner's data.
3. **No schema change**: re-owning rewrites `ownerId` values; columns and indexes are untouched.
   So no store version bump and no migration (Principle IV's "every schema change" is not
   triggered; 002's and 008's schema round-trip tests still pin the shape).
4. **The move** (`contracts/record-merge.md`) runs in each store, one transaction per store, on
   every transition to signed in and on every signed-in launch while local-owner records remain.
   That makes it crash-safe without a progress marker.
5. Signing out just changes the active owner back; nothing is rewritten (FR-014).

**Alternatives rejected**:

- *Keep the local owner on records and translate to the account at sync time.* Every server row
  would need a client-side mapping, row-level security couldn't be the plain `owner = auth.uid()`
  the constitution wants specified, and signing out couldn't hide one person's data from the
  next.
- *Rebuild the whole screen tree on sign-in/out.* Simpler to wire, but it throws away the recipe
  selection and filters for no reason and is harder to test than streams switching owner.
- *Copy instead of move on sign-in.* Leaves the same items owned twice on one device, which a
  later sync would push as duplicates.

---

## R3 — Providers and the store rules (★ A3)

- **App Store guideline 4.8 (Login Services)**: an app that uses a third-party login (Google is
  named) for the user's primary account must also offer an equivalent option that limits data to
  name and email, lets people keep their email private, and doesn't collect interactions for
  advertising without consent; Sign in with Apple meets it. *Checked against a secondary source
  quoting the guideline (an Apple Developer Forums thread), not the live guideline page.* Since
  the 2024 revision, Sign in with Apple is not literally required if another option meets those
  criteria, but it is the only one Apple names, so with Google offered on iOS, Apple is in
  practice required.
- **Native support**: iOS has native Apple (`AuthenticationServices`) and Google (the
  `GoogleSignIn` iOS SDK). Android has native Google through Credential Manager
  (`androidx.credentials` with Google's `googleid` library) and **no native Apple**; Supabase's
  docs say Apple on Android must use the OAuth browser flow (`signInWith(Apple)` in supabase-kt,
  opening a Custom Tab and returning through a deep link).
- **Choice**: Apple and Google on both platforms. Same two buttons, same copy, same flows; only
  Android's Apple path goes through the browser. That keeps Principle III's shared information
  architecture without argument, and lets an Apple-on-iPhone person reach the same account on
  Android.
- **Cheaper alternative, not taken**: Apple + Google on iOS, Google only on Android. Saves the
  Services ID, the browser flow and the six-monthly secret, but Apple-only people can't use
  Android, and the Android screen differs (one button), which reads as the "platform-exclusive
  feature" the constitution prohibits without an amendment. Listed in decisions for Collin.
- **Nonce**: Apple and Android Google flows send a SHA-256 of a random nonce to the provider and
  the raw nonce to Supabase. Supabase's Google guide says to enable "Skip nonce check" for the
  iOS Google SDK, which can't pass one; that weakens replay protection for iOS Google only and is
  what Supabase documents. Recorded as A17.

---

## R4 — Account deletion (★ A7)

- **Apple 5.1.1(v)** (read from Apple's guideline reference page): "Apps submitted to the App
  Store that support account creation must also let people initiate deletion of their account
  within the app." Deletion must remove the account and its personal data, be easy to find, need
  no email or phone call, and may ask for confirmation. "Apps that support Sign in with Apple
  should use the Sign in with Apple REST API to revoke user tokens."
- **Google Play** (read from Play Console Help, "Understanding Google Play's app account deletion
  requirements"): apps that allow account creation must provide an in-app path to delete the
  account and its data, **and** a web link where deletion can be requested, entered in Play
  Console, and must answer the Data safety form's deletion questions.
- **Supabase**: deleting a user needs the admin API (`auth.admin.deleteUser`), which needs the
  service role key, so it can't run in the app. Deleting the `auth.users` row cascades to
  sessions; app tables must reference `auth.users` with `on delete cascade`. Access tokens
  already issued stay valid until they expire. A user who owns Supabase Storage objects can't be
  deleted until those are removed: **this matters to #64's pictures** if they go in Storage.
- **Decision**: one Supabase Edge Function, `delete-account`, committed under `supabase/functions/`.
  It takes the caller's session; for an Apple identity it also takes a fresh Apple authorization
  code (the app asks Apple once more, US4 scenario 3), exchanges it and calls Apple's revoke
  endpoint using a client secret signed with the Apple key held as a function secret; then it
  deletes the user with the service role key available inside Supabase. The app then removes the
  account's records from the device (hard delete: the owner no longer exists, so soft-delete
  markers would only ever be read by a sync that can't happen).
- **Cost stated plainly**: this is server code we own, about one file, deployed by Collin with
  the Supabase CLI. Skipping Apple revocation would avoid the Apple key inside the function, but
  Apple says "should", and the Services ID key exists anyway for Android (R3).
- **Not verified**: the exact request shapes of Apple's token and revoke endpoints and whether a
  current Supabase release revokes Apple tokens itself. The implementing task checks both
  (tasks T046).

---

## R5 — One person, two providers (★ A14)

Supabase's documented default (from memory, *not checked tonight*) links a new identity to an
existing user when the email matches and is verified. Apple's relay addresses never match a
Google address. No linking UI here; if Collin wants it, Supabase has manual identity linking
and a later spec can add it.

---

## R6 — What only Collin can set up

Agents cannot create accounts, accept terms or hold signing keys. In order:

1. Supabase: create the project (region near DC), note the project URL and anon/publishable key.
2. Apple Developer: enable Sign in with Apple on the `com.homebar.HomeBar` App ID; create a
   Services ID and a Sign in with Apple key (.p8) for the Android browser flow and for
   revocation; register Supabase's callback URL on the Services ID.
3. Google Cloud: OAuth consent screen (needs the privacy policy URL); OAuth clients for Web,
   iOS (`com.homebar.HomeBar`) and Android (`com.homebar` with the debug and release SHA-1).
4. Supabase dashboard: enable Apple (client IDs: Services ID first, then the App ID; secret from
   the .p8) and Google (client IDs: Web first, then iOS, then Android; "Skip nonce check" on);
   add the redirect URL `com.homebar://login-callback` (A19).
5. Supabase CLI: set the function secrets and deploy `delete-account`.
6. Fill the untracked local config on the Mac and the PC from the committed examples (R7).
7. Publish the privacy policy and the deletion request page (R8).
8. A calendar reminder to regenerate the Apple client secret every 6 months.

These are tasks T001–T008, marked **[Collin]**.

---

## R7 — Config and secrets in a public repo

| Value | Secret? | Where it lives |
|---|---|---|
| Supabase project URL | No | Untracked local config; empty in the repo |
| Supabase anon / publishable key | No (ships in every app; RLS is the protection) | Untracked local config |
| Google client IDs (Web, iOS), iOS reversed client ID URL scheme | No | Untracked local config |
| Apple Services ID | No | Supabase dashboard; Android needs nothing for it |
| Apple .p8 key, client secret | **Yes** | Supabase dashboard and function secrets only |
| Supabase service role key | **Yes** | Never outside Supabase (available to Edge Functions there) |

- **iOS**: `ios/Config/secrets.xcconfig` (already git-ignored by the root `.gitignore` rule `secrets.xcconfig`), included from `project.yml`; a committed
  `ios/Config/secrets.example.xcconfig` with empty values. Build settings feed Info.plist keys
  (`HomeBarSupabaseURL`, `HomeBarSupabaseKey`, `GIDClientID`, the Google URL scheme), read once
  into an `AccountConfig` value.
- **Android**: `android/local.properties` keys (`homebar.supabaseUrl`, `homebar.supabaseKey`,
  `homebar.googleWebClientId`), already git-ignored by `android/.gitignore`, read by `app/build.gradle.kts` into
  `BuildConfig` fields defaulting to empty strings.
- **Why not commit them, since they're public by design?** A public repo with a working key
  invites strangers to create accounts on Collin's project for free. Keeping them local costs one
  file per machine. If Collin prefers committing them, nothing else changes (A18).
- Add `*.p8` to the root `.gitignore` beside the existing signing rules, so the Apple key can't be
  committed by accident (task T027).
- **Empty config** gives FR-020's "isn't set up" state, which is also what CI builds see.

---

## R8 — Privacy

- App Store requires a privacy policy URL for every app; with accounts, the App Privacy answers
  gain Contact Info (email) and Identifiers (user ID), linked to the person, used for app
  functionality, not tracking.
- Play needs the Data safety form updated the same way, plus the deletion web link (R4).
- Google's OAuth consent screen needs the policy URL too.
- A simple approach with no server: `docs/privacy.md` and `docs/delete-account.md` published by
  GitHub Pages from this repo. The deletion page can explain the in-app path and give a contact
  address for people who no longer have the app. Writing and publishing them, and choosing the
  contact address, are Collin's (T007).

---

## R9 — Libraries

- **iOS**: `supabase-swift`, product `Auth` only (not the whole `Supabase` umbrella: no Postgrest,
  Realtime or Storage until sync); `GoogleSignIn-iOS`; Apple's `AuthenticationServices` and
  `CryptoKit` (nonce hash). Added to `ios/project.yml` with `exactVersion`, like TCA.
- **Android**: `supabase-kt`'s `auth-kt` with a Ktor client engine (`ktor-client-okhttp` or
  `ktor-client-android`), `androidx.credentials`, `androidx.credentials:credentials-play-services-auth`,
  `com.google.android.libraries.identity.googleid`, `androidx.browser` (Custom Tabs, if auth-kt
  does not bring it). Added to `android/gradle/libs.versions.toml`.
- **To check at T026/T030**: supabase-kt's Kotlin version against this repo's Kotlin 2.4.21
  (pinned to Circuit), and that supabase-swift builds under Swift 6 strict concurrency with
  warnings as errors (`ios/project.yml`).
- The session is stored by each library's default store (Keychain on iOS; supabase-kt's settings
  store on Android). Not in SwiftData or Room: a session isn't a user-owned record.

---

## R10 — The switch (★ A9)

- iOS: a build setting `HOMEBAR_ACCOUNTS_ENABLED` (YES in Debug, NO in Release) surfaced as an
  Info.plist key and read into `AccountConfig.isEnabled`.
- Android: `buildConfigField("boolean", "ACCOUNTS_ENABLED", ...)`, true for debug, false for
  release.
- Off means: no Account destination, no sign-in library initialised, no move. The active owner is
  the local owner, so behaviour is identical to today. If a build with the switch off ever finds
  a kept session (for example a debug build replaced by a release build on the same device), it
  ignores it: the local owner stays active and nothing is moved.

---

## R11 — CI

- Tests never touch the network: `AccountClient`/`AccountRepository` are injected and faked
  (Principle V). The Supabase and Google SDKs are linked but not called in tests.
- CI builds with empty config, which the code treats as "not set up". No new GitHub secrets.
- The Edge Function gets Deno unit tests for its decision logic (`supabase/functions/delete-account/`),
  runnable in the cloud; adding them to `.github/workflows/tests.yml` overlaps #61's path filters
  (spec 012) — whichever lands second adds the `supabase/**` path to its filter.
- iOS build time grows with two new packages; worth watching against the 15-minute iOS runner
  limit #61 is about.

---

## R12 — Where Account lives (★ A11)

A third destination in the existing `TabView` (`ios/HomeBar/Sources/App/RootView.swift`) and
`NavigationSuiteScaffold` (`android/app/src/main/kotlin/com/homebar/RootUi.kt`), labelled
"Account", SF Symbol `person.crop.circle` / Material `Icons.Default.AccountCircle`. It is in
`RootFeature.Destination` / `Destination` like the others, so navigation stays state-driven
(Principle II) and the existing root tests extend naturally.

---

## R13 — Screenshots

The Account screen is new, so merge gate 6 needs it at compact and expanded on both platforms:
signed out, signed in, and not set up. Seeding the account state needs a new scenario key, which
moves `specs/contracts/screenshots/scenarios.json` to the next `schemaVersion` (005's rule; 008
A32 set the precedent). Other specs planned tonight (014, 015) may also bump it; whoever merges
second takes the next number.

---

## Sources

- Supabase, Sign in with Apple: https://supabase.com/docs/guides/auth/social-sign-in/auth-apple
- Supabase, Sign in with Google: https://supabase.com/docs/guides/auth/social-sign-in/auth-google
- Supabase, Swift `signInWithIdToken`: https://supabase.com/docs/reference/swift/auth-signinwithidtoken
- Supabase, managing user data (deletion, cascade, Storage caveat): https://supabase.com/docs/guides/auth/managing-user-data
- Apple, 5.1.1(v) account deletion: https://developer.apple.com/help/app-review/guideline-reference/5-1-1-account-deletion
- Apple, TN3194 account deletion and token revocation: https://developer.apple.com/documentation/technotes/tn3194-handling-account-deletions-and-revoking-tokens-for-sign-in-with-apple
- Apple Developer Forums on guideline 4.8 (secondary): https://developer.apple.com/forums/thread/765145
- Google Play account deletion requirements: https://support.google.com/googleplay/android-developer/answer/13327111
