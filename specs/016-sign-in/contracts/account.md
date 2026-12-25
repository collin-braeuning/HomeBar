# Contract: Account Boundary and Account Screen (016)

How the state layer sees sign-in, on both platforms. Only value types cross the boundary; no
Supabase, Google or Apple type reaches a reducer or presenter (Principle V: every dependency
injectable and fakeable).

## Values

```text
Provider      = apple | google
AccountState  = notConfigured            // build has no sign-in config (FR-020)
              | signedOut
              | signedIn(userId: UUID, provider: Provider, email: String?)
SignInResult  = success | cancelled | failed
DeleteResult  = success | failed
SessionEvent  = invalidated(reason: signedOutElsewhere | accountDeleted)
```

`userId` is the Supabase user id, a UUID; it is the owner reference of every record written while
signed in (FR-009, FR-022).

## The boundary

iOS `AccountClient` (TCA `@Dependency`), Android `AccountRepository` (interface, injected through
`HomeBarGraph`). Same operations:

| Operation | Contract |
|---|---|
| `observe()` | Emits the current `AccountState` immediately (restored from the device, no network, FR-008), then on every change, including `SessionEvent`-driven sign-outs. |
| `signIn(provider)` | Runs the provider flow and the Supabase exchange. Returns `cancelled` when the person closed the provider UI, `failed` for any other failure, `success` once a session exists. Never throws to the caller. |
| `signOut()` | Ends the session on the device at once (FR-013); tells the server best effort. Always ends signed out. |
| `deleteAccount()` | For Apple, first obtains a fresh authorization code (Apple's sheet on iOS, the browser on Android). Calls the `delete-account` function (`supabase.md`). On `success`, the session is ended. On `failed`, nothing changed. |
| `sessionEvents()` | Emits `invalidated` when a refresh is rejected by the server (FR-015). A network failure never emits. |

## Active owner

`ActiveOwner` (iOS dependency / Android interface): `current() -> UUID` and `observe()`.

- `signedIn(userId, ...)` → `userId`; anything else → the local owner (002 FR-019a).
- When the switch is off (FR-021), it always returns the local owner and never reads the session.
- Stores read `current()` on every call and switch observations on change (research R2).

## Account screen state

```text
AccountScreenState {
  account: AccountState
  busy: none | signingIn(Provider) | signingOut | deleting
  confirm: none | signOut | delete
  notice: none | signInFailed | deleteFailed | deleted | signedOutElsewhere
}
```

`notice` and `confirm` are screen state, reset when the person leaves the destination.

## Transitions (each one tested on both platforms, Principle V)

| # | From | Event | To | Effect |
|---|---|---|---|---|
| T1 | signedOut, busy none | tap Apple / Google | busy signingIn(p) | `signIn(p)` |
| T2 | signingIn | result success | account signedIn, busy none, notice none | the move runs (record-merge.md) |
| T3 | signingIn | result cancelled | busy none, notice none | — |
| T4 | signingIn | result failed | busy none, notice signInFailed | — |
| T5 | signingIn | tap a sign-in button again | unchanged | none (FR-005, buttons disabled) |
| T6 | signedIn | tap Sign out | confirm signOut | — |
| T7 | confirm signOut | Cancel | confirm none | — |
| T8 | confirm signOut | confirm | busy signingOut → account signedOut, busy none | `signOut()` |
| T9 | signedIn | tap Delete account | confirm delete | — |
| T10 | confirm delete | Cancel | confirm none | — |
| T11 | confirm delete | confirm | busy deleting | `deleteAccount()` |
| T12 | deleting | result success | account signedOut, busy none, notice deleted | delete the account's records on the device |
| T13 | deleting | result failed | busy none, notice deleteFailed, still signedIn | — |
| T14 | signedIn | session invalidated (signedOutElsewhere) | account signedOut, notice signedOutElsewhere | — |
| T15 | signedIn | session invalidated (accountDeleted) | account signedOut, notice signedOutElsewhere | delete the account's records on the device (FR-019) |
| T16 | any | leave the destination | notice none, confirm none | — |
| T17 | notConfigured | — | no buttons, the not-set-up message | — |

**Telling T15 from T14**: only a server answer that says the user no longer exists maps to
`accountDeleted`; every other rejection maps to `signedOutElsewhere`, which keeps the records.
When unsure, keep them: hidden records cost only space, while deleting a live account's only
copy cannot be undone (decisions A21). The exact Supabase error codes are checked in task T028.

T14 and T15 run whether or not the Account screen is showing: the root owns the session
observation, the screen only renders it. A notice set while the screen isn't showing is shown
the next time the person opens Account and cleared when they leave it (T16).

## Launch

1. Read the switch. Off → local owner, no Account destination, stop.
2. Read `AccountState` from the device (no network). Signed in → active owner = `userId`; if any
   local-owner records remain, run the move (FR-012).
3. The first screen renders without waiting for any network call (FR-001).
