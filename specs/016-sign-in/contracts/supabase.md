# Contract: Supabase Project and Server Code (016)

The constitution says row-level security policies "are part of the data contract and MUST be
specified, not improvised". This spec adds no data tables (FR-025), so it specifies the
conventions every later table must follow, and the one server function it does add.

## Project settings (set by Collin in the dashboard; research R6)

| Setting | Value |
|---|---|
| Auth providers enabled | Apple, Google. Everything else off (email, phone, anonymous). |
| Apple client IDs | the Services ID first, then `com.homebar.HomeBar` (Supabase: a native App ID before the Services ID breaks web sign-in) |
| Google client IDs | Web client ID first, then iOS, then Android |
| Google "Skip nonce check" | On (the iOS Google SDK can't pass a nonce; research R3) |
| Redirect URLs | `com.homebar://login-callback` (Android Apple browser flow) |
| Automatic identity linking | Supabase default (A14) |
| Public schema tables | none in this spec |

## Owner and row-level security conventions (for the sync spec and every later table)

1. Every table holding user data has `owner_id uuid not null references auth.users (id) on delete cascade`
   (FR-024). The app writes the same UUID it stores as `ownerId` (FR-022).
2. Row-level security is enabled on every such table, with exactly these policies unless that
   table's spec says otherwise and why:
   - select: `using (owner_id = auth.uid())`
   - insert: `with check (owner_id = auth.uid())`
   - update: `using (owner_id = auth.uid()) with check (owner_id = auth.uid())`
   - delete: none. Clients soft-delete with `deleted_at`; rows go only with the account.
3. Columns mirror the local record: `id uuid primary key`, `updated_at timestamptz not null`,
   `deleted_at timestamptz null`, plus the record's own fields.
4. Supabase Storage objects (for example #64's pictures) block deleting their owner (research
   R4); any spec that adds them must also make `delete-account` remove them first.
5. Each table, its policies and its migration live under `supabase/migrations/` in the spec that
   adds it.

## Function: `delete-account`

`supabase/functions/delete-account/index.ts` (Deno, Supabase Edge Functions).

**Request**: `POST`, `Authorization: Bearer <the caller's access token>`, JSON body
`{ "appleAuthorizationCode": string | null, "appleClient": "ios" | "web" | null }`.

**Behaviour**:

1. Resolve the caller from the token. No valid user → `401`, nothing changed.
2. If the user has an Apple identity: require `appleAuthorizationCode` (missing → `400`,
   nothing changed); exchange it at Apple's token endpoint using a client secret signed with the
   Apple key from the function's secrets, then call Apple's revoke endpoint for the returned
   token. Any Apple failure → `502`, nothing deleted.
3. Delete the user with the admin API (service role, available only inside Supabase). Failure →
   `500`.
4. Success → `200 {}`.

Steps 2 and 3 are ordered so that a failure never leaves a deleted account with live Apple
tokens. A crash between them leaves tokens revoked and the account intact; the person can try
again (Apple will ask once more).

**Secrets** (set with `supabase secrets set`, never committed): `APPLE_TEAM_ID`,
`APPLE_KEY_ID`, `APPLE_PRIVATE_KEY` (the .p8 contents), `APPLE_CLIENT_ID` (the App ID, for codes
from iOS) and `APPLE_SERVICES_ID` (for codes from Android's browser flow). The function picks the
client ID by the code's origin, which the app sends as `appleClient: "ios" | "web"`.

**Tests**: Deno tests of the decision logic with Apple and the admin API faked
(`supabase/functions/delete-account/index.test.ts`): the four outcomes above, Apple-first
ordering, no deletion on any Apple failure, and no token or email in any log line (FR-028).

**Not verified tonight**: Apple's exact token and revoke request shapes, and whether a current
Supabase release revokes Apple tokens itself; task T046 checks both before writing the call.
