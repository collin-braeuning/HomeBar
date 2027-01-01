# Feature Specification: Sign-in and Account Identity

**Feature Branch**: `016-sign-in` (spec PR into `main`)

**Created**: 2026-12-25

**Status**: Draft — spec and plan only, no app code. Every ★ call below awaits Collin's review.

**Input**: Issue #63, by Collin (2026-12-24): "Add the ability to log in with SSO providers.
Likely want to skip hosting our own auth even through a provider like firebase to avoid extra
overhead." Planned overnight on 2026-12-25 with the rest of the board, at Collin's request to
run the Spec Kit flow on every item without a plan.

**Builds on**: `002-ingredient-pantry` (the local owner identifier, FR-019a and research R6; the
pantry record rules), `008-recipe-options` (the favorites and unit records, which carry the same
owner reference), and the constitution's v3 milestone (Principle VII; Technology Stack,
"Backend (v3 only)").

**Related**: #64 (custom cocktails, spec 017, planned the same night) names "tying custom
cocktails to a user account" and says #63 must come first. This spec recommends the opposite
order and works in either (see Clarifications run 2 and [decisions.md](./decisions.md)).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★.

## Clarifications

Nobody could answer questions overnight, so each answer below is the recommended one, chosen
under the agreed split (Collin, 2026-12-18): product calls are marked ★ and wait for his review;
unmarked answers are implementation-level calls, each with its reason in decisions.md.

### Session 2026-12-25, run 1 (what "log in with SSO, without hosting our own auth" can mean)

- **Q: Which approach: hosted sign-in that verifies identity for us, provider sign-in with no
  backend at all, or a constitution amendment to some other backend?** → ★ Sign in with Apple and
  Google on the device, handed to Supabase Auth as an ID token (A1). There is no auth server of
  our own, no password storage, and no sign-in web page; the person sees the platform's own
  Apple or Google sheet. Supabase is already the constitution's pinned v3 backend, and an
  account only does something useful once a backend can hold data for it. Provider sign-in with
  no backend would give the app a name and an id it can do nothing with: no other device can see
  it, so there is nothing to sync and nothing to restore (research R1 compares all three with
  their costs). This does mean a Supabase project to set up and keep, which is the overhead the
  issue hoped to avoid; research R1 says what that is.
- **Q: Must the app stay fully usable signed out?** → ★ Yes. Signing in is optional, never asked
  for at launch, and nothing that works today depends on it (A2). Principle IV requires it: no
  v1 or v2 feature may depend on the network, and sign-in does. FR-001, FR-002.
- **Q: Which providers?** → ★ Sign in with Apple and Sign in with Google, both offered on both
  platforms (A3). On iPhone both are native sheets. On Android, Google is native and Apple opens
  a browser page, because Apple offers no native sign-in on Android. App Store guideline 4.8
  requires an iOS app that offers Google sign-in for the main account to also offer a login that
  limits data to name and email and lets people hide their email; Sign in with Apple is the
  option Apple names as meeting that (research R3; wording checked against a secondary source,
  not the live guideline page). Offering Apple on Android too is what lets someone who chose
  Apple on an iPhone reach the same account on Android, and keeps the screens identical across
  platforms (Principle III). FR-004.
- **Q: What happens to what is already on the device the first time someone signs in?** → ★ It
  moves into the account: the bar, favorites and unit choice stay exactly as they were (A4). If
  this device already holds data for that account (they signed in before and signed out), the
  two are merged item by item, and for each item the most recent change wins (A5). Nobody is
  asked. FR-010, FR-011, `contracts/record-merge.md`.
- **Q: What happens to the account's data on this device when someone signs out?** → ★ It stays
  on the device, kept for when they sign back in, and is hidden while signed out. Signed out, the
  app shows only what was made while signed out, which right after signing out is an empty bar
  (A6). The sign-out confirmation says so. Keeping it visible was rejected: it would carry one
  person's data into whichever account signs in next on that device. FR-013, FR-014.

### Session 2026-12-25, run 2 (scope, deletion, release and order)

- **Q: Can a person delete their account in the app?** → ★ Yes, from the Account screen, after a
  confirmation (A7). Deleting removes the account from the server and removes that account's data
  from this device; the app returns to signed out. It needs a connection; offline, nothing
  changes and the person is told why. Apple requires in-app deletion for any app that lets people
  create an account (guideline 5.1.1(v)), and Google Play requires an in-app path plus a web page
  where deletion can be requested (research R4). For a Sign in with Apple account, the app's
  Apple tokens are revoked as Apple asks. FR-016 to FR-019.
- **Q: Does this spec cover cross-device sync, or only sign-in?** → ★ Sign-in, the account
  identity, and making every saved record belong to the signed-in account. Sync is its own later
  spec (A8), because the constitution requires its merge rules and row-level security to be
  specified before any sync code, and that is a spec's worth of work by itself. This spec sets
  the preconditions sync needs (FR-022 to FR-025) and fixes the record merge rule sync must start
  from.
- **Q: Does sign-in reach people before sync exists?** → ★ No. Sign-in stays hidden in release
  builds until the sync spec ships, and is on in debug builds (A9). Signed in without sync, a
  person gets nothing they can see except their email on a screen, and a deletion flow; that is
  a finished-looking feature with no purpose, which Principle VII warns against. Merge gate 3
  allows code behind a flag that is off on both platforms.
- **Q: The constitution puts accounts in v3, after v2's recipe authoring and sharing. Issue #64
  (custom cocktails, v2) says #63 must be done first. Which order?** → ★ #64 does not wait for
  #63 (A10). Every saved record already carries an owner from its first commit (Principle IV), so
  custom cocktails can be built and saved on the device now, owned by the device, and this
  spec's first sign-in moves them into the account with everything else (FR-010). Making #64
  wait would hold the v2 milestone, the one the constitution calls submittable, on a backend the
  constitution keeps out of v2. This spec is planned to work in either order: whichever lands
  second wires the custom cocktail store into the move (decisions.md, Related items).
- **Q: Where does a person find sign-in?** → ★ A third top-level destination, "Account", beside
  Recipes and Ingredients (A11). It is the only place sign-in, sign-out and deletion appear. A
  toolbar button on each list was the alternative; a destination is the same on both platforms,
  needs no new presentation rules, and has room for settings later.

### Session 2026-12-25, run 3 (edges)

- **Q: What does the Account screen show when signed in?** → ★ Which provider they used and the
  email the account has, as the provider gave it; an Apple "Hide My Email" address shows as that
  address (A12). The app asks providers for email only, never the name. FR-007.
- **Q: What happens if the server says the session is no longer valid (account deleted on
  another device, access revoked in Apple or Google settings)?** → ★ The app signs out on this
  device, as if the person had signed out, and the Account screen says "You've been signed out."
  until they leave it (A13). A failure that is only a lost connection never signs anyone out.
  FR-015.
- **Q: Someone signs in with Apple on one device and Google on another, with the same email. One
  account or two?** → ★ Whatever Supabase does by default, which links identities that share a
  verified email into one account; an Apple relay email never matches, so those are two
  accounts (A14). Linking accounts by hand is out of scope. Research R5 notes this was not
  checked against current Supabase behaviour.
- **Q: Does sign-out need a connection?** → No. Sign-out ends the session on the device at once;
  telling the server is best effort (A15). FR-013.
- **Q: Run 3 coverage**: scope, data ownership, failure, deletion, privacy, release and ordering
  are Clear. No question left would change the data model, the tests or what a person sees.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Everything still works signed out (Priority: P1)

A person who never signs in uses HomeBar exactly as today: their bar, favorites and unit choice
are saved on the device, the app opens without a connection, and nothing asks them to sign in.

**Why this priority**: It is the constitution's floor (Principle IV) and the part most likely to
break quietly: changing who owns records touches every store. If only this story shipped, the
app would be unchanged for everyone, with the owner wiring in place for the rest.

**Independent Test**: With sign-in available, launch with no network and no account: the
Recipes list opens with the bar saved earlier, marking an ingredient saves it, and the app never
shows a sign-in prompt outside the Account destination.

**Acceptance Scenarios**:

1. **Given** a person who has never signed in, **When** they open the app with no connection,
   **Then** their saved bar, favorites and unit are shown, and no sign-in prompt appears.
2. **Given** a signed-out person, **When** they mark gin owned, favorite the Negroni and choose
   ml, **Then** all three are saved on the device and are still there after a relaunch.
3. **Given** sign-in is hidden (release build before sync), **When** the app opens, **Then**
   there are two destinations, Recipes and Ingredients, as today.

---

### User Story 2 - Sign in with Apple or Google, keeping what's on the device (Priority: P1)

A person opens Account, taps Sign in with Apple or Sign in with Google, confirms in the
provider's own sheet, and is signed in. Their bar, favorites and unit choice are unchanged.

**Why this priority**: It is the feature. Without the move of existing data, signing in would
look like losing everything.

**Independent Test**: With a pantry of gin and Campari, a favorite Negroni and oz chosen, sign in
with a test account: the Account screen shows the provider and email, the Ingredients list still
shows gin and Campari owned, the Negroni is still a favorite, and the unit is still oz.

**Acceptance Scenarios**:

1. **Given** a signed-out person with a saved bar, **When** they sign in with Google and confirm,
   **Then** the Account screen shows "Signed in with Google" and their email, and the bar,
   favorites and unit are exactly as before.
2. **Given** the same, **When** they sign in with Apple and choose to hide their email, **Then**
   the Account screen shows "Signed in with Apple" and the relay address.
3. **Given** a person on Android, **When** they tap Sign in with Apple, **Then** a browser page
   from Apple opens, and on confirming they return to the app signed in.
4. **Given** a person who cancels the provider sheet, **When** it closes, **Then** they are still
   signed out, nothing changed, and no error is shown.
5. **Given** no connection, **When** they tap either button, **Then** they stay signed out and
   see "Couldn't sign in. Check your connection and try again."
6. **Given** a device that already holds data for this account from an earlier sign-in, and
   changes made since while signed out, **When** they sign in again, **Then** each ingredient,
   favorite and the unit takes whichever change was made last (`contracts/record-merge.md`).
7. **Given** a signed-in person with no connection, **When** they open the app, **Then** it opens
   signed in, with their data, and everything works.

---

### User Story 3 - Sign out (Priority: P2)

A signed-in person signs out from Account. Their data is kept on the device for when they sign
back in, and the app shows the signed-out bar meanwhile.

**Why this priority**: Required for any account, but used rarely.

**Independent Test**: Signed in with gin owned, sign out: the Ingredients list shows nothing
owned. Sign back in with the same account: gin is owned again.

**Acceptance Scenarios**:

1. **Given** a signed-in person, **When** they tap Sign out, **Then** a confirmation explains
   that their bar stays on this device for when they sign back in, and that they'll start with an
   empty bar while signed out; Cancel leaves them signed in.
2. **Given** they confirm, **When** sign-out completes, **Then** the Account screen shows the
   sign-in buttons, and the Recipes and Ingredients lists show only data made while signed out.
3. **Given** they sign out with no connection, **When** they confirm, **Then** sign-out still
   completes on the device.
4. **Given** a signed-out person whose account data is kept on the device, **When** they sign in
   with a different account, **Then** the other account's data stays hidden and untouched.
5. **Given** the server reports that the session is no longer valid, **When** the app next
   refreshes it, **Then** the app signs out on the device and the Account screen shows "You've
   been signed out."

---

### User Story 4 - Delete the account (Priority: P2)

A signed-in person deletes their account from Account. The account and its data are gone, from
the server and from this device, and the app is signed out.

**Why this priority**: Both stores require it of any app that creates accounts, so it must ship
before sign-in reaches anyone (A9), but it is used once if ever.

**Independent Test**: Signed in with gin owned, delete the account and confirm: the app is
signed out, signing in again with the same provider creates a new empty account, and the
device keeps no record owned by the old account.

**Acceptance Scenarios**:

1. **Given** a signed-in person, **When** they tap Delete account, **Then** a confirmation says
   the account and everything saved to it will be deleted from HomeBar's server and this device,
   and that this can't be undone; Cancel changes nothing.
2. **Given** they confirm with a connection, **When** deletion finishes, **Then** they are
   signed out, the account's records on this device are gone, and the screen says "Your account
   was deleted."
3. **Given** a Sign in with Apple account, **When** they confirm, **Then** Apple asks them to
   confirm with Apple once more, and the app's Apple tokens are revoked before the account is
   deleted.
4. **Given** no connection, **When** they confirm, **Then** nothing is deleted, they stay signed
   in, and they see "Couldn't delete your account. Check your connection and try again."
5. **Given** the server deletes the account but the app closes before clearing the device,
   **When** it next opens, **Then** the session is found invalid, the app signs out (US3
   scenario 5) and the account's records on this device are removed.

---

### Edge Cases

- **Sign-in configuration missing from the build** (a fork, CI, or a clone without the local
  config): the Account destination shows "Sign-in isn't set up in this build." and no buttons.
  Every other screen is unaffected.
- **The app is killed during the move of device data into the account**: the move finishes the
  next time the app opens signed in; no record is lost or doubled (FR-012).
- **A store can't be opened** (002 and 008 already fall back to an in-memory store): sign-in
  still works; the move covers what the in-memory store holds, and the failure is logged as
  today.
- **Two quick taps on a sign-in button**: one sign-in attempt; the buttons are disabled while one
  is in progress.
- **The person signs in on a device that has another account's data kept from earlier**: that
  data stays hidden and untouched (US3 scenario 4).
- **Deleting while another device is signed in to the same account**: that device is signed out
  the next time it refreshes its session (FR-015); its kept records are removed then (US4
  scenario 5 applies to any device).
- **Clock skew between devices**: the merge rule compares the times each device recorded. A
  device with a wrong clock can win or lose a merge it shouldn't; accepted (decisions A20).

## Requirements *(mandatory)*

### Functional Requirements

**Signed out**

- **FR-001**: The app MUST be fully usable without signing in. No screen other than Account may
  ask a person to sign in, and launch MUST NOT wait on the network.
- **FR-002**: Signed out, every record the app saves MUST be owned by the device's local owner
  (002 FR-019a), exactly as today.

**Signing in**

- **FR-003**: The Account destination MUST appear on both platforms when sign-in is enabled
  (FR-021) and MUST NOT appear when it is not.
- **FR-004**: Signed out, Account MUST offer "Sign in with Apple" and "Sign in with Google", in
  that order, on both platforms, using each platform's own sign-in button style. On Android,
  Apple sign-in opens Apple's page in the browser and returns to the app.
- **FR-005**: While a sign-in is in progress both buttons MUST be disabled. A cancelled sign-in
  MUST leave the person signed out with no message. A failed one MUST leave them signed out with
  "Couldn't sign in. Check your connection and try again." (`contracts/copy.md`).
- **FR-006**: The app MUST ask providers for the person's email only, never their name or
  anything else.
- **FR-007**: Signed in, Account MUST show "Signed in with Apple" or "Signed in with Google" and
  the account's email as the provider gave it, or the provider line alone when there is none.
- **FR-008**: A signed-in session MUST survive relaunch and MUST be restored from the device
  without a connection.
- **FR-009**: Signed in, every record the app saves MUST be owned by the account's user id.

**The move of device data into the account**

- **FR-010**: When a person signs in, every user-owned record owned by the local owner (pantry,
  favorites, unit, and any later user-owned store such as #64's custom cocktails) MUST become
  owned by the account, per `contracts/record-merge.md`. The person MUST see the same bar,
  favorites and unit before and after.
- **FR-011**: Where the account already owns a record for the same item on this device, the two
  MUST merge into one: the one changed most recently wins, and on an exact tie the account's
  record wins. No item may end with two live records for one owner.
- **FR-012**: The move MUST be safe to interrupt and repeat: it runs again each time the app
  opens signed in while any local-owner record remains, and repeating it changes nothing.

**Signing out and losing the session**

- **FR-013**: Sign out MUST ask for confirmation with the copy in `contracts/copy.md`, then end
  the session on the device immediately, whether or not there is a connection.
- **FR-014**: After sign-out, the account's records MUST stay on the device unchanged and MUST
  NOT be shown; the app MUST show only local-owner records. Signing in again with that account
  MUST show its records again (merged per FR-011 with anything made while signed out).
- **FR-015**: When the server rejects the session as no longer valid, the app MUST sign out as in
  FR-013 without asking, and Account MUST show "You've been signed out." until the person leaves
  the screen. A network failure MUST NOT sign anyone out.

**Deleting the account**

- **FR-016**: Signed in, Account MUST offer "Delete account", which asks for confirmation with the
  copy in `contracts/copy.md`.
- **FR-017**: On confirmation with a connection, the app MUST have the server delete the account
  and, for an Apple account, revoke the app's Apple tokens first; then remove every record owned
  by the account from this device, sign out, and show "Your account was deleted."
- **FR-018**: If deletion fails (no connection, server error), nothing MUST change on the device
  and the person MUST stay signed in, with "Couldn't delete your account. Check your connection
  and try again."
- **FR-019**: When a device finds its session invalid because the account no longer exists, it
  MUST remove the account's records from the device as in FR-017.

**Configuration and release**

- **FR-020**: When the build has no sign-in configuration, Account MUST show "Sign-in isn't set
  up in this build." and no sign-in buttons; nothing else changes.
- **FR-021**: Sign-in MUST be switched by one build setting per platform: on in debug builds, off
  in release builds until the sync spec merges.

**Preconditions this spec sets for sync** (constitution, "Backend (v3 only)")

- **FR-022**: Every user-owned record's owner reference MUST be the Supabase user id when signed
  in, so a server row's owner column and row-level security policy can be `owner = auth.uid()`
  without translation (`contracts/supabase.md`).
- **FR-023**: The record merge rule in `contracts/record-merge.md` is the rule sync MUST start
  from; the sync spec may extend it but MUST say where it differs.
- **FR-024**: Every server table that holds user data MUST reference the auth user with delete
  cascade, so deleting an account deletes its data (`contracts/supabase.md`).
- **FR-025**: No sync, server table or server write other than account deletion is added by this
  spec.

**Quality**

- **FR-026**: Account MUST meet the app's accessibility bar: every control has a spoken label,
  sizes follow the text size setting, and states are announced (signed in, signed out, errors).
- **FR-027**: Account MUST adapt to compact and expanded windows and avoid the hinge like every
  other screen (Principle III), with screenshots at both sizes on both platforms (merge gate 6).
- **FR-028**: Logs MUST NOT contain an email, a token, a nonce or a user id.

### Key Entities

- **Account session**: who is signed in, if anyone: the account's user id, the provider, and the
  email if any. Kept on the device by the sign-in library; never in the app's data stores.
- **Active owner**: the owner every store reads and writes: the account's user id when signed in,
  else the local owner. Not stored; derived from the session.
- **Local owner**: unchanged from 002: a UUID made once per installation.
- **User-owned record**: pantry records (002), favorite and unit records (008), and later custom
  cocktails (#64). Each already carries id, owner, updatedAt and deletedAt.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: With no network, a signed-out launch and a signed-in launch both reach the Recipes
  list with saved data, and every v1/v2 feature works, on both platforms.
- **SC-002**: In every case of `contracts/record-merge.md` the resulting records match the
  expected ones on both platforms: no item lost, none doubled.
- **SC-003**: Signing in takes two taps in the app plus the provider's own confirmation.
- **SC-004**: After signing in, the bar, favorites and unit a person sees are identical to before.
- **SC-005**: After an account is deleted, the device holds no record owned by it and the server
  holds no account for it.
- **SC-006**: A release build shows no Account destination until sign-in is switched on.

## Out of Scope

- Cross-device sync, server tables for user data, conflict handling beyond the local merge rule
  (the sync spec).
- Email and password, magic links, phone sign-in, other providers.
- Linking two accounts by hand, changing an account's email.
- Showing or editing the person's name or photo.
- Deleting the kept account data on sign-out (revisit in the sync spec, once the server holds a
  copy).
- A web version of the app.

## Assumptions

- Collin creates and owns the Supabase project and the Apple and Google console entries
  (research R6). Agents can't.
- The anon (publishable) Supabase key and OAuth client IDs are not secrets; they ship in the app
  by design. The Apple signing key, the Supabase service role key and the Edge Function's
  secrets never enter the repo or the app (research R7).
- A privacy policy page and, for Google Play, a page where deletion can be requested, exist
  before sign-in is switched on in a release (research R8).
- Exact library versions are confirmed at implementation, not copied from research.
