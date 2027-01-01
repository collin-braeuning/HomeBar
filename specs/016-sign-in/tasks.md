# Tasks: Sign-in and Account Identity (016)

**Input**: Design documents from `specs/016-sign-in/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/account.md,
contracts/record-merge.md, contracts/supabase.md, contracts/copy.md

**Tests**: REQUIRED. Principle V: every transition (contracts/account.md T1–T17) and every merge
case tested on both platforms; no test touches the network.

## Format: `[ID] [P?] [Story] [Machine] Description`

- **[P]**: can run in parallel (different files, no dependency on an incomplete task)
- **[Story]**: US1–US4 from spec.md
- **Machine**: **[Collin]** only Collin can do it (accounts, consoles, keys, terms); **[cloud]**
  code and document edits; **[Mac]** Xcode, iOS simulator, iOS tests and screenshots; **[PC]**
  Android SDK, emulator, Android tests and screenshots.

**Parts**: each part is one PR closing its own part issue (plan.md, "Parts"). Start each part's
branch from `main` after the previous part merges; merge `origin/main` in, never rebase or
force-push.

**Commit discipline**: a spec edit is a deliberate, separate commit (Principle I). If building
shows the spec is wrong, stop, say so, and change the spec where the problem was found; at merge
the spec describes the behaviour as built (gate 4).

**Lint**: every commit passes `make lint`, with SwiftLint's default limits; split a file that
reaches one.

---

## Part 0: Supabase and provider setup — Collin only (research R6)

Not a PR. Part 1 needs none of it; part 2 needs T001–T004 and T006 to sign in for real; part 3
needs T005 and T007.

- [ ] T001 [Collin] Create the Supabase project (US East). Note the project URL and the
  anon/publishable key. Turn off email, phone and anonymous sign-in.
- [ ] T002 [Collin] Apple Developer: enable Sign in with Apple on App ID `com.homebar.HomeBar`;
  create a Services ID (for Android's browser flow) with Supabase's callback URL; create a Sign in
  with Apple key (.p8) and keep it out of the repo.
- [ ] T003 [Collin] Google Cloud: OAuth consent screen (needs the privacy policy URL from T007; a
  placeholder works for testing users); OAuth clients Web, iOS (`com.homebar.HomeBar`) and Android
  (`com.homebar`, debug and release SHA-1).
- [ ] T004 [Collin] Supabase dashboard, per `contracts/supabase.md` "Project settings": enable Apple
  (Services ID first, then the App ID; secret from the .p8) and Google (Web, iOS, Android client
  IDs, Web first; Skip nonce check on); add redirect URL `com.homebar://login-callback`.
- [ ] T005 [Collin] After T047 merges: `supabase secrets set` for `APPLE_TEAM_ID`, `APPLE_KEY_ID`,
  `APPLE_PRIVATE_KEY`, `APPLE_CLIENT_ID`, `APPLE_SERVICES_ID`; then
  `supabase functions deploy delete-account` (steps in `supabase/README.md`).
- [ ] T006 [Collin] Fill `ios/Config/secrets.xcconfig` on the Mac and the `homebar.*` keys in
  `android/local.properties` on the PC from the committed examples (after T027 and T031).
- [ ] T007 [Collin] Write and publish a privacy policy and an account deletion page (suggested:
  `docs/privacy.md`, `docs/delete-account.md` via GitHub Pages); choose the contact address on the
  deletion page; enter both URLs in App Store Connect and Play Console; update App Privacy and
  Data safety answers (email and user ID, linked, app functionality).
- [ ] T008 [Collin] Calendar reminder: regenerate the Apple client secret in Supabase every
  6 months (only the Android browser flow and revocation need it).

---

## Part 1: Active owner and the move (US1, foundation for US2–US4)

**Goal**: every store reads the active owner per call and can move and delete an owner's records.
Signed out, the app behaves exactly as `main` does. No UI, no network, no new dependency.

- [ ] T009 [cloud] Branch `63-active-owner` (or the part issue's number) from `main`. Run the cloud
  gates once and record they pass: `make verify-catalog verify-references verify-copy verify-rule-coverage verify-expectations verify-match-coverage verify-unit-coverage verify-screenshot-scenarios`.
- [ ] T010 [P] [cloud] Write `specs/contracts/fixtures/record-merge.json` (`schemaVersion` 1) with
  every case in `specs/016-sign-in/contracts/record-merge.md`, UUIDs for ids and owners, ISO-8601
  UTC times, a `store` field per record (`pantry`, `favorite`, `unit`).
- [ ] T011 [P] [cloud] Write `scripts/verify-merge-coverage.py` (pattern of
  `scripts/verify-match-coverage.py`): fails unless every case name in `record-merge.json` appears
  in `ios/HomeBarTests/RecordMergeTests.swift` and
  `android/app/src/test/kotlin/com/homebar/account/RecordMergeTest.kt`. Add `verify-merge-coverage`
  to the `Makefile` (target, `.PHONY`, the `test` prerequisites) and a step to the cloud-gates job
  in `.github/workflows/tests.yml` (see Related items: #61 touches the same file).
- [ ] T012 [cloud] iOS: `ios/HomeBar/Sources/Account/ActiveOwnerClient.swift` — `current() -> UUID`,
  `observe() -> AsyncStream<UUID>`; live value returns the local owner from `OwnerIdentityClient`
  until part 2 wires the session; `testValue` pinned, plus a controllable value for tests.
- [ ] T013 [cloud] iOS: `ios/HomeBar/Sources/Pantry/PantryStore.swift` gains `adopt(from:to:)`,
  `deleteAll(owner:)`, `hasRecords(owner:)` per `data-model.md` and `record-merge.md`, in one
  `ModelContext` save each. `ios/HomeBar/Sources/Pantry/PantryClient.swift`: `.backed(by:owner:)`
  takes the `ActiveOwnerClient`, reads it on every call, and `observe` re-emits when the owner
  changes. Tests in `ios/HomeBarTests/PantryStoreTests.swift`; the schema round-trip test stays
  unchanged and passing (no schema change).
- [ ] T014 [cloud] iOS: the same for `ios/HomeBar/Sources/Preferences/RecipePreferencesStore.swift`
  (favorites keyed by `recipeID`, unit as one per owner) and
  `ios/HomeBar/Sources/Preferences/RecipePreferencesClient.swift`, whose `publish(to:)` path must
  also fire on an owner change. Tests in `ios/HomeBarTests/RecipePreferencesStoreTests.swift`.
- [ ] T015 [cloud] iOS: `ios/HomeBar/Sources/Account/UserDataClient.swift` — `adoptAll(from:to:)`,
  `deleteAll(owner:)`, `hasRecords(owner:)` over both stores. `ios/HomeBarTests/RecordMergeTests.swift`
  loads `record-merge.json` (via `FixtureLoader.swift`) and runs every case by name against
  in-memory stores, including an interrupted run (pantry adopted, preferences not, run again).
- [ ] T016 [cloud] iOS: owner-switch tests at the state layer — in
  `ios/HomeBarTests/IngredientsPantryFeatureTests.swift` and `CatalogFavoritesTests.swift`, change
  the active owner and assert the feature state shows the new owner's pantry and favorites without
  the reducer restarting anything.
- [ ] T017 [P] [cloud] Android: `android/app/src/main/kotlin/com/homebar/account/ActiveOwner.kt` —
  `current(): String`, `changes: StateFlow<String>`; `LocalActiveOwner(owner: OwnerIdentity)` for
  part 1; a test double in `android/app/src/test/kotlin/com/homebar/account/FakeActiveOwner.kt`.
- [ ] T018 [P] [cloud] Android: `pantry/PantryDao.kt` gains `reassign`, `deleteAllFor(ownerId)`,
  `countFor(ownerId)` and a transactional `adopt`; `pantry/PantryRepository.kt` takes `ActiveOwner`
  instead of `OwnerIdentity`, reads it per call, and `observe` uses `changes.flatMapLatest`. Tests
  in `android/app/src/test/kotlin/com/homebar/pantry/PantryRepositoryTest.kt`.
- [ ] T019 [P] [cloud] Android: the same in `preferences/RecipePreferencesDatabase.kt` and
  `preferences/RecipePreferencesRepository.kt` (including the emit-before-write path of 008 A29);
  `FallbackRecipePreferencesRepository.kt` and `InMemoryRecipePreferencesRepository.kt` pass the
  new operations through. Tests in `.../preferences/RecipePreferencesRepositoryTest.kt` and
  `RecipePreferencesEmissionTest.kt`.
- [ ] T020 [cloud] Android: `account/UserDataMover.kt` over both repositories; wire `ActiveOwner`
  in `HomeBarApplication.kt` and `HomeBarGraph.kt`. `android/app/src/test/kotlin/com/homebar/account/RecordMergeTest.kt`
  runs every fixture case by name (Robolectric + in-memory Room, as `PantryRepositoryTest` does),
  including the interrupted run.
- [ ] T021 [cloud] Android: owner-switch tests in `IngredientsPresenterTest.kt` and
  `CatalogPresenterTest.kt` (change the owner; the presenter's state follows).
- [ ] T022 [Mac] `make ios-project` (new `Account/` files), commit the regenerated project, then
  `make ios-test ios-test-turkish lint-ios`.
- [ ] T023 [PC] `make android-test lint-android`.
- [ ] T024 [cloud] `make verify-merge-coverage` and the cloud gates; walk quickstart Part 1; open
  the PR ("Closes #<part 1 issue>", "Part of #63").

**Checkpoint**: app identical to `main` for every person; the move is proven on both platforms.

---

## Part 2: Sign in and sign out (US2, US3)

**Goal**: the Account destination, Apple and Google sign-in, sign-out, session loss, behind the
switch (on in debug, off in release).

### Libraries, config and the switch

- [ ] T025 [cloud] Branch `63-sign-in` from `main` after part 1 merges.
- [ ] T026 [cloud] iOS: add `supabase-swift` (product `Auth` only) and `GoogleSignIn-iOS` (products `GoogleSignIn`
  and `GoogleSignInSwift`, the latter for the SwiftUI button) to
  `ios/project.yml` with `exactVersion`, after confirming the current release of each and that it
  builds under Swift 6 strict concurrency with warnings as errors (research R9). Record versions
  and the check in the commit message.
- [ ] T027 [cloud] iOS config (research R7, R10): `ios/Config/secrets.example.xcconfig` (empty
  `HOMEBAR_SUPABASE_URL`, `HOMEBAR_SUPABASE_KEY`, `HOMEBAR_GOOGLE_CLIENT_ID`,
  `HOMEBAR_GOOGLE_URL_SCHEME`); `ios/Config/secrets.xcconfig` (already matched by the root `.gitignore`), included optionally
  from `project.yml` so a missing file still builds; Info.plist keys from those settings;
  `HOMEBAR_ACCOUNTS_ENABLED` YES for Debug, NO for Release; the Google URL scheme; a new
  `ios/HomeBar/HomeBar.entitlements` with Sign in with Apple; add `*.p8` to the root `.gitignore`. `ios/HomeBar/Sources/Account/AccountConfig.swift`
  reads them once: `isEnabled`, `isConfigured`.
- [ ] T028 [cloud] iOS: `ios/HomeBar/Sources/Account/AccountClient.swift` per `contracts/account.md`.
  Live value: Supabase `AuthClient` from `AccountConfig`; Apple via `ASAuthorizationController`
  (email scope only, SHA-256 nonce, raw nonce to `signInWithIdToken`); Google via `GIDSignIn` then
  `signInWithIdToken` (no nonce, research R3); session restored from the device on `observe()` with
  no network wait; `sessionEvents()` from the library's auth state changes. Check the current
  Supabase error codes and map only "user no longer exists" to `accountDeleted` (account.md, A21).
  `testValue` unimplemented; a `FakeAccountClient` helper in tests. Logs carry no email, token,
  nonce or id (FR-028).
- [ ] T029 [cloud] iOS: `ActiveOwnerClient` live value derives from `AccountClient.observe()` when
  `AccountConfig.isEnabled`; `HomeBarApp.swift` / `RootFeature.swift` start the session observation
  at launch and run `UserDataClient.adoptAll` on each transition to signed in and on a signed-in
  launch when `hasRecords(local)` (FR-010, FR-012), and `deleteAll` on `accountDeleted` (FR-019).
  Tests in `ios/HomeBarTests/RootFeatureTests.swift`, including FR-001: with an `AccountClient`
  whose network calls never return, launch still reaches the loaded Recipes state.
- [ ] T030 [P] [cloud] Android: add `auth-kt`, a Ktor engine, `androidx.credentials`,
  `credentials-play-services-auth`, `googleid` (and `androidx.browser` if needed) to
  `android/gradle/libs.versions.toml` and `android/app/build.gradle.kts`, after confirming current
  releases and supabase-kt's compatibility with Kotlin 2.4.21 (research R9).
- [ ] T031 [P] [cloud] Android config: `app/build.gradle.kts` reads `homebar.supabaseUrl`,
  `homebar.supabaseKey`, `homebar.googleWebClientId` from `local.properties` into `BuildConfig`
  (empty defaults) and sets `ACCOUNTS_ENABLED` true for debug, false for release; a committed
  `android/local.properties.example` lists the keys; `AndroidManifest.xml` gains the
  `com.homebar://login-callback` deep link on `MainActivity`.
  `android/app/src/main/kotlin/com/homebar/account/AccountConfig.kt` exposes `isEnabled`,
  `isConfigured`.
- [ ] T032 [cloud] Android: `account/AccountRepository.kt` (interface per `contracts/account.md`),
  `account/SupabaseAccountRepository.kt` (Google via Credential Manager `GetGoogleIdOption` with the
  Web client ID and a hashed nonce, then `signInWith(IDToken)` with the raw nonce; Apple via
  `signInWith(Apple)` in a Custom Tab returning through the deep link, handled in
  `MainActivity.kt`; session restored locally; session events mapped as in T028), and
  `android/app/src/test/kotlin/com/homebar/account/FakeAccountRepository.kt`.
- [ ] T033 [cloud] Android: `ActiveOwner` live implementation from the repository's state when
  enabled; the move and `deleteAll` triggers in `HomeBarApplication.kt` as in T029, including the FR-001
  launch test. Tests in
  `android/app/src/test/kotlin/com/homebar/account/ActiveOwnerTest.kt` and
  `HomeBarApplicationTest.kt`.

### The Account screen

- [ ] T034 [P] [cloud] Copy: every string in `contracts/copy.md` (deletion strings included, so part
  3 adds none) in `ios/HomeBar/Sources/Account/AccountCopy.swift` and
  `android/app/src/main/res/values/strings.xml`; add `specs/016-sign-in/contracts/copy.md` to the
  list in `scripts/verify-copy.py`; `make verify-copy`.
- [ ] T035 [US2] [US3] [cloud] iOS: `ios/HomeBar/Sources/Account/AccountFeature.swift` implementing
  T1–T8, T14, T16, T17; `ios/HomeBarTests/AccountFeatureTests.swift` with one `TestStore` test per
  transition (T5: a second tap does nothing; T4 shows the failure notice; T3 shows none).
- [ ] T036 [US2] [US3] [cloud] iOS: `ios/HomeBar/Sources/Account/AccountView.swift`
  (`SignInWithAppleButton`, `GoogleSignInButton`, provider line and email, Sign out and its
  `confirmationDialog`, notices; adaptive and hinge-aware like `IngredientsView`);
  `RootFeature.Destination.account` present only when enabled; third `TabView` item with
  `person.crop.circle` in `RootView.swift`. `RootFeatureTests.swift` covers the destination.
- [ ] T037 [US2] [US3] [cloud] Android: `account/AccountScreen.kt`, `account/AccountPresenter.kt`
  (T1–T8, T14, T16, T17) and `android/app/src/test/kotlin/com/homebar/account/AccountPresenterTest.kt`
  with one `presenterTestOf` test per transition.
- [ ] T038 [US2] [US3] [cloud] Android: `account/AccountUi.kt` (provider-guideline buttons drawn by
  the app, provider line, Sign out with an `AlertDialog`, notices; adaptive and hinge-aware);
  `Destination.ACCOUNT` in `RootPresenter.kt` (only when enabled) and `RootUi.kt` with
  `Icons.Default.AccountCircle`; `HomeBarGraph.kt` registers the screen. Tests in
  `RootPresenterTest.kt` and `TopLevelNavigationTest.kt`.
- [ ] T039 [cloud] Accessibility (FR-026): spoken labels, busy states announced ("Signing in"),
  notices announced; iOS `ios/HomeBarTests/AccountAccessibilityTests.swift` (pattern of
  `FavoritesAccessibilityTests.swift`); Android rows in `ui/AccessibilityGateTest.kt`.
- [ ] T040 [cloud] Screenshots seed: add an account key (`notConfigured` / `signedOut` /
  `signedIn` with a fixed fake email) to `specs/contracts/screenshots/scenarios.json`, bump its
  `schemaVersion` by one, update both scenario readers (`ios/HomeBar/Sources/App/Scenario/ScenarioLoader.swift`,
  `android/app/src/debug/kotlin/com/homebar/scenario/ScenarioLoader.kt`), `scripts/verify-screenshot-scenarios.py` and their tests; add the six
  Account scenarios (three states × compact, expanded). If 014 or 015 bumped it first, take the
  next number.
- [ ] T041 [Mac] `make ios-project`, `make ios-test ios-test-turkish lint-ios`; with T006's config,
  walk quickstart Part 2 steps 1–8 on the iPhone 18 Pro simulator (Apple sign-in needs a simulator
  signed in to an Apple Account).
- [ ] T042 [PC] `make android-test lint-android`; walk quickstart Part 2 steps 1–8 on the emulator
  (Google Play image signed in to a Google account; Apple through the browser).
- [ ] T043 [Mac] `make ios-screenshots` and `make screenshots-copy PLATFORM=ios`; commit.
- [ ] T044 [PC] `make android-screenshots` and `make screenshots-copy PLATFORM=android`; commit.
- [ ] T045 [cloud] Confirm a release build shows no Account destination (quickstart step 9, by
  test: `ACCOUNTS_ENABLED=false` graph and `isEnabled == false` root); spec matches the build;
  open the PR ("Closes #<part 2 issue>", "Part of #63").

**Checkpoint**: sign-in works in debug on both platforms; release unchanged.

---

## Part 3: Delete account (US4)

- [ ] T046 [cloud] Branch `63-delete-account` from `main` after part 2 merges. Check Apple's current
  token and revoke endpoint request shapes and whether a current Supabase release revokes Apple
  tokens on user deletion itself. If it does, stop and ask Collin before dropping the Apple steps:
  that changes `contracts/supabase.md`, and an agent changes a spec only on his explicit
  instruction (constitution, Agent conduct), as its own commit.
- [ ] T047 [cloud] `supabase/functions/delete-account/logic.ts` (pure decisions: caller, Apple
  identity, outcomes), `index.ts` (Deno handler calling Apple and the admin API),
  `index.test.ts` (the four outcomes, Apple before deletion, nothing deleted on an Apple failure,
  no secrets or emails logged), and `supabase/README.md` (research R6 steps, secrets, deploy).
  Run `deno test supabase/functions/delete-account/` if Deno is available; otherwise say it was
  not run.
- [ ] T048 [P] [cloud] `.github/workflows/tests.yml`: a small job running the Deno tests (pin the
  Deno version); coordinate the `supabase/**` path with #61's filters.
- [ ] T049 [US4] [cloud] iOS: `AccountClient.deleteAccount()` (for Apple, a fresh
  `ASAuthorizationController` request for the authorization code, `appleClient: "ios"`; then the
  function; on success delete the account's device records before ending the session, so a kill
  in between is caught at next launch by T15) and `AccountFeature` T9–T13, T15 with tests in
  `AccountFeatureTests.swift`; on success, `UserDataClient.deleteAll(owner:)`; Delete button and
  destructive `confirmationDialog` in `AccountView.swift`.
- [ ] T050 [US4] [cloud] Android: the same in `SupabaseAccountRepository.kt` (Apple code from the
  browser flow, `appleClient: "web"`), `AccountPresenter.kt` (T9–T13, T15), `AccountUi.kt`, and
  `AccountPresenterTest.kt`.
- [ ] T051 [Mac] `make ios-test lint-ios`; with T005 done, walk quickstart Part 3 on the simulator.
- [ ] T052 [PC] `make android-test lint-android`; walk quickstart Part 3 on the emulator.
- [ ] T053 [Mac] [PC] Re-render the signed-in Account screenshots (now with Delete account); commit.
- [ ] T054 [cloud] Spec matches the build; open the PR ("Closes #<part 3 issue>", "Closes #63" if no
  part is left).

---

## Cross-cutting

- [ ] T055 [cloud] Whichever of #63 part 1 and #64 (custom cocktails, spec 017) lands second adds
  the custom cocktail store to `UserDataClient` / `UserDataMover` (`adopt` keyed by record id,
  `deleteAll`) with merge cases in `record-merge.json`.
- [ ] T056 [cloud] Before any release build turns `ACCOUNTS_ENABLED` on: part 3 merged, the sync
  spec merged, T007 done. Recorded here so the switch isn't flipped early.

## Dependencies

- Part 1 → Part 2 → Part 3, each merged before the next starts.
- T010 before T015 and T020; T012 before T013–T016; T017 before T018–T021.
- T026–T027 before T028; T030–T031 before T032; T034 before T035–T038.
- Collin's T001–T004 and T006 before T041/T042's real sign-in walk; T005 after T047, before T051/T052.

## Parallel examples

- Part 1: T010, T011, T017–T019 together; iOS T012–T016 alongside Android T017–T021.
- Part 2: T026/T027 alongside T030/T031; T034 alongside T035–T038 once copy names are fixed.
