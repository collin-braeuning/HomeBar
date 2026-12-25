# Decisions: Sign-in and Account Identity (016)

Every decision made while specifying this feature, in one place for review. **Owner** means Collin
decided it. **Agent** means a call made under the agreed split (2026-12-18); each has its reason
and any can be overturned. Agent calls marked ★ are product calls: they change what a person sees,
what the spec promises, or the scope. They were made overnight on 2026-12-25 without Collin and
are **pending his review**.

## For Collin to review (★, recommendation taken)

| # | Call taken | Why | If you pick otherwise |
|---|---|---|---|
| A1 ★ | **Approach**: native Sign in with Apple / Google, handed to **Supabase Auth** as an ID token. No auth server of ours, no password store, no sign-in web page (except Apple on Android). | The constitution already pins Supabase for v3; an account is only useful once a backend can hold data for it; the Supabase user id is a UUID, so records fit unchanged. Provider sign-in with no backend gives a name and an id nothing can use (no sync, no restore, not even the same id across Apple and Google). Research R1 has the costs: a Supabase project, Apple Services ID and key, Google OAuth clients, one Edge Function, a privacy page. Honest note: Supabase Auth *is* hosted auth, like Firebase Auth; this avoids running auth, not having a provider. | **No backend (R1 option B)**: drop parts 2–3; keep part 1 (owner wiring) so #64 stays account-ready; consider closing or parking #63. **Another backend**: a constitution amendment first (Technology Stack pins Supabase; CloudKit stays prohibited). |
| A2 ★ | Sign-in is **optional**; the app is fully usable signed out and never asks at launch. | Principle IV: no v1/v2 feature may depend on the network. | Required sign-in would need a constitution amendment and would break offline-first. |
| A3 ★ | **Providers**: Apple and Google, **both on both platforms**. Android's Apple sign-in opens Apple's page in the browser. | App Store 4.8: offering Google sign-in on iOS requires an equivalent privacy-preserving option; Sign in with Apple is the one Apple names (checked via a secondary source, research R3). Apple on Android lets an iPhone-Apple user reach the same account and keeps the screens identical (Principle III). | **Google-only on Android** saves the Services ID, browser flow and a six-monthly Apple secret renewal, but Apple-only people can't use Android, and the Android screen differs, which reads as a "platform-exclusive feature" (prohibited without an amendment). **Apple-only on iOS** avoids 4.8 but then Android Google users can't sign in on iPhone. |
| A4 ★ | **First sign-in moves the device's data into the account**: bar, favorites, unit (and custom cocktails once #64 exists) look exactly the same. | Signing in must never look like losing everything; records already carry an owner field for exactly this (002 R6). | "Start the account empty" would hide the person's bar on sign-in; "ask each time" adds a dialog most people would answer the same way. |
| A5 ★ | When the device already holds data for that account, **merge item by item; the most recent change wins; a tie keeps the account's**. No prompt. | Lossless for sets like a bar and favorites; deterministic; the same rule sync will start from (FR-023, `contracts/record-merge.md`). | A prompt ("keep this device's bar or the account's?") is possible but heavier; a union-only rule would resurrect items the person removed. |
| A6 ★ | **Sign-out keeps the account's data on the device, hidden**; signed out, the app shows only what was made while signed out (an empty bar right after sign-out). The confirmation says so. | Keeping it visible would carry one person's data into whichever account signs in next on that device. Deleting it before sync exists would lose the only copy. | "Keep it visible" (simpler for a one-person phone, but crosses accounts); "delete on sign-out" (only safe once sync holds a copy — the sync spec should revisit). |
| A7 ★ | **Account deletion in the app** (Account → Delete account → confirm): deletes the server account, revokes Apple tokens for Apple accounts, deletes that account's records on this device, signs out. Needs a connection. | Apple 5.1.1(v) requires in-app deletion for apps with account creation and asks for Apple token revocation; Google Play requires an in-app path and a web deletion-request page (research R4). | Deletion is not optional for store release. Skipping Apple revocation would remove the Apple key from the function, against Apple's "should". |
| A8 ★ | **Scope**: sign-in, account identity and the owner wiring only. **Sync is its own later spec.** This spec sets sync's preconditions: owner = Supabase user id (FR-022), the merge rule (FR-023), RLS and cascade conventions (FR-024, `contracts/supabase.md`), no tables yet (FR-025). | The constitution requires merge rules and RLS specified before sync code; that is a spec by itself. | Folding sync in roughly doubles this spec and its first PR. |
| A9 ★ | **Sign-in is hidden in release builds until sync ships** (on in debug). | Signed in without sync, a person gains nothing visible; Principle VII warns against finished-looking features with no purpose. Merge gate 3 allows code behind a flag off on both platforms. | Ship it on: then deletion (part 3), the privacy page and store forms must be done first, and people get an account that does nothing yet. |
| A10 ★ | **Milestone order: #64 (custom cocktails, v2) does not wait for #63**, contrary to #64's text. | Every saved record already has an owner from its first commit (Principle IV), so custom cocktails can be saved on the device now and are moved into the account at first sign-in (FR-010). Waiting would hold v2, the milestone the constitution calls submittable, on a backend the constitution keeps out of v2. This plan works in either order (T055). | If #63 goes first, nothing here changes; #64 then adds its store to the move. |
| A11 ★ | **Account is a third top-level destination** beside Recipes and Ingredients (only when sign-in is on). | Same on both platforms, state-driven like the others, room for settings later. | A toolbar button on each list opening an Account sheet/screen: less prominent, needs a new presentation path per platform. |
| A12 ★ | Signed in, Account shows **"Signed in with Apple/Google" and the email** (an Apple relay address as is). The app requests **email only**, never the name. | Enough to tell accounts apart; minimal data (also what 4.8's criteria favour). | Showing the name means requesting it (Apple gives it only on first sign-in). |
| A13 ★ | When the server rejects the session (account deleted elsewhere, access revoked), the app **signs out on the device and says "You've been signed out."** A lost connection never signs anyone out. | Honest and safe; offline-first. | Keeping a dead session would show "signed in" while nothing works. |
| A14 ★ | One person using Apple on one device and Google on another: **Supabase's default linking** (same verified email → one account; Apple relay emails never match). No manual linking. | Simplest; a later spec can add manual linking. Not checked against current Supabase behaviour (research R5). | Manual linking UI: more screens, more tests. |

## Agent decisions (implementation)

| # | Decision | Why | Where |
|---|---|---|---|
| A15 | Sign-out ends the session on the device at once; telling the server is best effort. | Sign-out must work offline. | FR-013 |
| A16 | Records are **re-owned on the device** to the account id; no translation at sync time. Stores read an **active owner** per call and switch observations on change, instead of rebuilding the screen tree. | Lets RLS be plain `owner_id = auth.uid()`; keeps selections and filters; testable as streams. | research R2 |
| A17 | Apple and Android-Google flows use a SHA-256 nonce; iOS Google uses Supabase's "Skip nonce check". | Supabase's documented setup; the iOS Google SDK can't pass a nonce. Weakens replay protection for that one path only. | research R3 |
| A18 | Supabase URL/key and Google client IDs live in **untracked local config** (`ios/Config/secrets.xcconfig`, already ignored by the root `.gitignore`; `android/local.properties`), with committed examples; `*.p8` added to `.gitignore`. | Not secrets, but a working key in a public repo invites strangers onto Collin's project. CI builds with empty config. If Collin would rather commit them, nothing else changes. | research R7 |
| A19 | Redirect `com.homebar://login-callback` for Android's Apple browser flow. | Matches `applicationId` `com.homebar`; custom scheme needs no domain verification. | `contracts/supabase.md` |
| A20 | The move doesn't bump `updatedAt`; clock skew between devices is accepted. | `updatedAt` should mean when the person chose, which is what last-writer-wins compares; the sync spec may move to server time. | `record-merge.md` |
| A21 | When unsure whether a rejected session means the account is gone, **keep** the account's records on the device. | Hidden records cost only space; deleting a live account's only copy can't be undone. | `contracts/account.md` |
| A22 | Local-owner records are deleted outright after merging; account records are deleted outright on account deletion. | Neither can ever be read by a sync (the local owner never syncs; a deleted account can't). | `record-merge.md` |
| A23 | The move reruns on every signed-in launch while local-owner records exist; no progress marker. | Crash-safe and idempotent with nothing extra to store. | FR-012, research R2 |
| A24 | Three parts, one PR each: active owner + move; sign in/out; delete account. Part 0 is Collin's setup. | Part 1 is useful alone and has no backend; each part is reviewable. | plan "Parts" |
| A25 | Account deletion runs in one Supabase **Edge Function** (`supabase/functions/delete-account/`), Apple revocation before user deletion. | Deleting a user and revoking Apple tokens need keys that can't ship in an app. Ordering means a failure never leaves a deleted account with live Apple tokens. | `contracts/supabase.md` |
| A26 | `supabase-swift`'s `Auth` product only; supabase-kt's `auth-kt` only. | No Postgrest/Realtime/Storage until sync; smaller builds (iOS CI time, #61). | research R9 |
| A27 | The session lives in each library's own secure store, never in SwiftData/Room. | A session isn't a user-owned record. | data-model |
| A28 | Merge cases become a shared fixture (`specs/contracts/fixtures/record-merge.json`, `schemaVersion` 1) with a `verify-merge-coverage` gate. | Same pattern as the match fixture; parity as a test result. | T010, T011 |
| A29 | `scenarios.json` takes the next `schemaVersion` for the account seed key. | 005's versioning rule; 008 A32 precedent. | T040 |
| A30 | No schema change, so no migration. | Only `ownerId` values change. | data-model |
| A31 | Android draws both provider buttons per each provider's guidelines; iOS uses the system / SDK buttons. Their titles sit in a three-column table in `copy.md` so the copy gate doesn't look for them in iOS source. | Each platform's idiom; Apple offers no Android button component. | `contracts/copy.md` |
| A32 | A notice set while Account isn't showing appears the next time it is opened and clears on leaving. | The root owns the session; the screen only renders. | `contracts/account.md` |

## Proposed constitution changes

None required. If Collin picks Google-only on Android (A3 alternative) or no backend (A1 option B),
an amendment would be needed: Principle III / "platform-exclusive features" for the first,
Technology Stack "Backend (v3 only)" for the second.

## Analyze findings (2026-12-25)

| Finding | Severity | Resolution |
|---|---|---|
| FR-001 (no network on launch) had no explicit test | Medium | T029 and T033 add a launch test with an account client that never answers |
| A kill between server deletion and device cleanup could leave records if the error code isn't recognised | Medium | T049/T050 delete device records before ending the session; A21 still keeps records when unsure |
| T046 planned to change `contracts/supabase.md` without asking | High (Agent conduct) | T046 now stops and asks Collin first |
| Where a notice shows when Account isn't on screen was unspecified | Low | A32, `contracts/account.md` |
| iOS SwiftUI Google button needs the `GoogleSignInSwift` product | Low | T026 |
| Android scenario reader lives in `src/debug`, not `src/main` | Low | T040 path fixed |
| Every FR maps to at least one task; every task maps to an FR, a story or setup | — | None |
| Terminology ("local owner", "active owner", "the move") consistent across spec, contracts and tasks | — | None |

## Related items

| Item | Relation | Watch for |
|---|---|---|
| #64 Custom cocktails (spec 017) | Its text says #63 first; this spec recommends #64 not wait (A10). Its store joins the move and deletion (T055). | 017's custom cocktail records must carry `ownerId` from the active owner (the local owner until part 1 lands; any owner after). If pictures go to Supabase Storage later, `delete-account` must remove them first (Supabase blocks deleting a user who owns Storage objects). |
| #61 CI path filters (spec 012) | Both touch `.github/workflows/tests.yml`. | This spec adds a `verify-merge-coverage` step (T011) and a Deno job for `supabase/**` (T048); whichever lands second adds its paths to the other's filters. iOS build time grows with two new packages. |
| #12 Spec-vs-code audit | Its Android log redaction leftover. | FR-028 forbids emails, tokens, nonces and ids in logs on both platforms; reuse #12's redaction if it lands first. |
| #62 Recipe list filters (spec 015), #82 Quantity (spec 014) | All may bump `specs/contracts/screenshots/scenarios.json`. | Take the next `schemaVersion` at merge (T040). |
| #14 UI components / beautify | Account is a new screen. | Use #14's components and colours if they have landed; re-render Account screenshots if they land after. |
| #7 Two-pane | Root navigation gains a third destination. | No conflict expected; the two-pane work stays within Recipes. |
| 002 pantry, 008 recipe options (on main) | Their stores gain `adopt` / `deleteAll` and read the active owner per call. | Schema round-trip tests stay unchanged; 008's emit-before-write path (A29 there) must follow the owner. |
