# Implementation Plan: Sign-in and Account Identity

**Branch**: `016-sign-in` | **Date**: 2026-12-25 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/016-sign-in/spec.md`

## Summary

Optional sign-in with Apple or Google on both platforms, verified by Supabase Auth from a native
ID token (no auth server of our own, no sign-in web page except Apple on Android). Signing in moves
the device's records into the account under a specified merge rule; signing out hides them;
deleting the account deletes it on the server (one Edge Function) and on the device. Every store
reads an **active owner** that is the account id when signed in and the local owner otherwise.
No sync and no data tables: those are the sync spec's, and this spec fixes the preconditions it
needs. Sign-in is on in debug builds and off in release builds until sync ships (★ A9).

Proposed as **three parts**, each its own PR with a part issue (see "Parts" below). Part 1 needs no
backend and is worth building even if Collin parks accounts.

## Technical Context

**Language/Version**: Swift 6 (strict concurrency, warnings as errors), Kotlin 2.4.21; TypeScript
on Deno for one Supabase Edge Function.

**Primary Dependencies**: existing TCA 1.27.0, Circuit 0.40.0, SwiftData, Room. New (research R9):
iOS `supabase-swift` (product `Auth`), `GoogleSignIn-iOS`, Apple `AuthenticationServices`;
Android `supabase-kt` `auth-kt` + a Ktor engine, `androidx.credentials`,
`credentials-play-services-auth`, `googleid`, `androidx.browser` if not transitive. Versions
confirmed at the task that adds them.

**Storage**: unchanged stores (pantry, recipe preferences); session in each library's secure
default store; no server tables.

**Testing**: TCA `TestStore`; Circuit `presenterTestOf` + Turbine; store tests over in-memory
SwiftData / Room; Deno tests for the function. No test touches the network.

**Target Platform**: iOS 27.1+, Android minSdk 31 / targetSdk 37.

**Project Type**: two native mobile apps + one hosted function.

**Performance Goals**: launch unchanged (no network on the launch path, FR-001); the move of a few
hundred records completes in one transaction per store, well under a second.

**Constraints**: offline-first (Principle IV); no secrets in the repo; CI builds with empty
config; Principle III parity of copy and flows.

**Scale/Scope**: one new destination, one new screen per platform, one boundary per platform, two
store operations per store, one function.

## Constitution Check

*Checked against constitution v4.0.1, before research and again after design.*

| Principle / gate | How this plan satisfies it | Status |
|---|---|---|
| **I. Spec-governed** | Spec, three clarify runs, plan, research, data model, four contracts, quickstart, tasks, decisions under `specs/016-sign-in/`. | Pass |
| **II. Unidirectional state flow** | Account state, busy, confirm and notice are state (`contracts/account.md`); sign-in, sign-out, deletion and the move are effects owned by the account reducer / presenter; the destination is root state. Stores switching owner is inside the dependency, not in views. | Pass |
| **III. Platform-native, contract parity** | Same two providers, same copy (`contracts/copy.md`), same transitions T1–T17 on both. Native buttons on iOS; provider-guideline buttons on Android. Android's Apple path goes through the browser because Apple offers no native API there; the person sees the same button, copy and outcome. Shared merge cases (`record-merge.md`) run on both. Account screen adapts to the window and hinge like every screen. | Pass (see note 1) |
| **IV. Offline-first, sync-ready** | App fully usable signed out and signed in offline (FR-001, FR-008). No v1/v2 path gains a network dependency: the network is touched only from the Account screen's own actions and the library's background token refresh, whose failure changes nothing (FR-015). Owner reference, UUIDs, `updatedAt`, soft delete untouched; the account id is a UUID so records fit unchanged. No schema change, so no migration (data-model). | Pass |
| **V. Tested at the state layer** | T1–T17 tested on both; every merge case tested on both; `AccountClient` / `AccountRepository`, `ActiveOwner`, `UserDataClient` / `UserDataMover` injectable with test values; no reducer or presenter reaches a Supabase or provider type. | Pass |
| **VI. Reference slice** | `Account/` (iOS) and `account/` (Android) copy the catalog reference slice's layout: feature, client/repository boundary, views, tests. | Pass |
| **VII. Ship narrow and finished** | Both platforms in every part; empty (signed out), error (sign-in failed, delete failed, not set up), accessibility and adaptive layout specified. Sign-in stays behind a switch that is off in release until sync exists, so nothing half-useful reaches people (merge gate 3). | Pass (see note 2) |
| **Technology stack — Backend (v3 only)** | Supabase Auth via `supabase-swift` / `supabase-kt`, as pinned. RLS conventions specified in `contracts/supabase.md` before any table exists; merge rule specified in `record-merge.md` before any sync code. No CloudKit. | Pass |
| **Prohibited without amendment** | No shared binary, no SDUI, no CloudKit. "Network dependencies in v1 or v2 code paths": none (see IV). "Platform-exclusive features": none, because Apple and Google are offered on both platforms (★ A3). | Pass |
| **Contract changes** | New fixture `specs/contracts/fixtures/record-merge.json` at `schemaVersion` 1 with tests on both platforms. `scenarios.json` `schemaVersion` +1 for the account seed key, both readers and its gate in one task (T040). Copy contract joins `verify-copy.py`. | Pass |
| Gate 1 transitions tested | T1–T17 and merge cases, both platforms. | Pass |
| Gate 2 match fixtures | Unaffected; still run. | Pass |
| Gate 3 both platforms or flagged | Both platforms in each part; switch off in release. | Pass |
| Gate 4 spec reflects behaviour | Quickstart walk-through at the end of each part. | Pass |
| Gate 5 reference slice | See VI. | Pass |
| Gate 6 screenshots | Account at compact and expanded, signed out / signed in / not set up, both platforms; Recipes and Ingredients re-rendered only to show the third destination. | Pass (needs Mac and PC) |

**Note 1 — Android's Apple sign-in uses a browser page.** Principle III requires shared behaviour,
not identical mechanics, and the constitution's own pairing of native APIs accepts asymmetric
implementation for symmetric intent. If Collin prefers Google-only on Android (cheaper, research
R3), that becomes a platform difference in what a person can do, which is the "platform-exclusive
feature" the constitution prohibits without an amendment; decisions A3 records it.

**Note 2 — Building v3 work before v2 is finished.** Principle VII fixes milestones and forbids
them absorbing each other's scope; it does not forbid starting v3 work early. With the switch off
in release, no v3 behaviour ships inside v2. The milestone order itself is a ★ call (A10).

No violations; Complexity Tracking is empty. The one new kind of artefact, server code
(`supabase/functions/delete-account/`), is required by the stores' deletion rules (research R4) and
is the simplest form that meets them.

## Parts (one PR each; Collin opens the part issues)

The repo's linked-issue check needs every PR to close an issue. Proposed part issues, each closed
by its PR; #63 stays open until part 3 merges:

| Part | Title | What | Depends on | Size |
|---|---|---|---|---|
| 0 | Supabase and provider setup | Collin's dashboard and console work (T001–T008). Not a PR. | — | Collin, ~1–2 h |
| 1 | Active owner and the move | `ActiveOwner`, stores read owner per call and switch observations, `adopt` / `deleteAll`, merge fixture and tests. No UI, no network, no new dependencies. Signed out, behaviour identical. | — | Medium |
| 2 | Sign in and sign out | Libraries, config, switch, `AccountClient` / `AccountRepository`, Account destination and screen, T1–T8, T14, T16, T17, screenshots. | Part 1; part 0 to try it for real | Large |
| 3 | Delete account | `delete-account` function and its tests, T9–T13, T15, deletion copy, privacy and deletion pages linked. | Part 2 | Medium |

Branches: `016-sign-in` carries this spec. Implementation branches `63-active-owner`,
`63-sign-in`, `63-delete-account` (or the part issue numbers, per repo habit), each off `main`
after the previous part merges. Sign-in must not be switched on in a release build until part 3
and the sync spec have merged.

## Project Structure

### Documentation (this feature)

```text
specs/016-sign-in/
├── spec.md
├── plan.md               # this file
├── research.md           # R1–R13
├── data-model.md
├── quickstart.md
├── decisions.md
├── contracts/
│   ├── account.md        # boundary, screen state, transitions T1–T17, launch
│   ├── record-merge.md   # the move and its cases (→ specs/contracts/fixtures/record-merge.json)
│   ├── supabase.md       # project settings, RLS conventions, delete-account
│   └── copy.md
├── checklists/requirements.md
└── tasks.md
```

### Source Code (repository root)

```text
ios/
├── project.yml                                   # + packages, + Config/secrets.xcconfig, + URL scheme, + capability
├── Config/secrets.example.xcconfig              # new, committed; secrets.xcconfig git-ignored
├── HomeBar/HomeBar.entitlements                  # new: Sign in with Apple
├── HomeBar/Sources/Account/                      # new slice
│   ├── AccountConfig.swift                       # switch + config, read once
│   ├── AccountClient.swift                       # boundary (live: Supabase + providers; test value)
│   ├── ActiveOwnerClient.swift
│   ├── UserDataClient.swift                      # adopt / deleteAll across stores
│   ├── AccountFeature.swift                      # screen reducer, T1–T17
│   ├── AccountView.swift
│   └── AccountCopy.swift
├── HomeBar/Sources/App/RootFeature.swift, RootView.swift, HomeBarApp.swift   # third destination, session observation
├── HomeBar/Sources/Pantry/PantryClient.swift, PantryStore.swift, OwnerIdentityClient.swift
├── HomeBar/Sources/Preferences/RecipePreferencesClient.swift, RecipePreferencesStore.swift
└── HomeBarTests/ AccountFeatureTests.swift, ActiveOwnerTests.swift, RecordMergeTests.swift,
                  PantryStoreTests.swift, RecipePreferencesStoreTests.swift, RootFeatureTests.swift

android/
├── gradle/libs.versions.toml, app/build.gradle.kts   # deps, BuildConfig fields, manifest placeholders
├── app/src/main/AndroidManifest.xml                  # deep link for Apple browser flow
├── app/src/main/res/values/strings.xml
├── app/src/main/kotlin/com/homebar/account/          # new slice
│   ├── AccountConfig.kt, AccountRepository.kt, SupabaseAccountRepository.kt,
│   ├── ActiveOwner.kt, UserDataMover.kt, AccountScreen.kt, AccountPresenter.kt, AccountUi.kt
├── app/src/main/kotlin/com/homebar/ HomeBarApplication.kt, HomeBarGraph.kt, RootPresenter.kt, RootUi.kt, MainActivity.kt
├── app/src/main/kotlin/com/homebar/pantry/ OwnerIdentity.kt, PantryDao.kt, PantryRepository.kt
├── app/src/main/kotlin/com/homebar/preferences/ RecipePreferencesDatabase.kt, RecipePreferencesRepository.kt
└── app/src/test/kotlin/com/homebar/account/ AccountPresenterTest.kt, ActiveOwnerTest.kt, RecordMergeTest.kt, FakeAccountRepository.kt

supabase/
├── README.md                                     # Collin's setup steps (research R6), deploy commands
└── functions/delete-account/ index.ts, logic.ts, index.test.ts

specs/contracts/fixtures/record-merge.json        # new shared fixture
specs/contracts/screenshots/scenarios.json        # + account seed, schemaVersion +1
scripts/verify-copy.py                            # + specs/016-sign-in/contracts/copy.md
docs/privacy.md, docs/delete-account.md           # Collin writes and publishes (T007)
```

**Structure Decision**: a new `Account` slice per platform, copying the catalog reference slice;
store changes stay inside the existing pantry and preferences slices; server code in a top-level
`supabase/` folder, the layout the Supabase CLI expects.

## Things to get right

- **iOS clients capture the owner at construction today** (`PantryClient.liveValue`,
  `RecipePreferencesClient.liveValue`). Part 1 must change them to read `ActiveOwner` per call;
  otherwise sign-in silently keeps writing under the local owner.
- **Observation must switch owner** without the reducer or presenter restarting it, or the lists
  keep showing the old owner's data until relaunch. Test: change the owner, assert the stream
  emits the new owner's set.
- **The move must never lose or double a record.** Run it in one transaction per store; test every
  case on both platforms; test the interrupted case (adopt pantry, "crash", relaunch signed in,
  adopt again).
- **No network on launch.** Restoring the session must be local; never `await` a refresh before
  the first screen.
- **Never sign out on a network error** (FR-015); only on a server rejection.
- **When unsure whether the account is gone, keep the records** (A21).
- **No secrets, emails, tokens, nonces or user ids in logs** (FR-028), including Android logcat
  (see #12's log redaction leftover).
- **CI has no config**: the build must compile and every test pass with empty values.
- **Switch off means today's app**: no Account destination, no library initialised, local owner.

## Complexity Tracking

Empty.
