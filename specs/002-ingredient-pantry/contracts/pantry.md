# Contract: Pantry Persistence

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) |
**Model**: [../data-model.md](../data-model.md#pantryrecord-new--user-owned-tier)

Every expectation here MUST hold on **both** platforms. This is the project's first user-owned
data, so it is also the first time Principle IV's record-shape requirements bind to real rows
rather than to inert fields in a bundled file.

The contract is written as behaviour, not as schema. SwiftData and Room will produce different
schemas from the same rules, and that is the intent — parity lives in what the store does, not in
what it looks like.

## The boundary

Each platform exposes the pantry to its state layer through one injectable abstraction —
`PantryClient` on iOS, `PantryRepository` on Android — whose entire surface is plain value types.
No `@Model` instance, no `ModelContext`, no entity, and no DAO may cross it. A state-layer test
MUST be able to substitute an in-memory implementation without touching SwiftData or Room
([R4](../research.md#r4--ios-persistence-swiftdata-behind-a-dependency-boundary)).

Required operations, stated by effect rather than by signature:

| Operation | Effect |
|---|---|
| Read owned set | Returns the `ingredientId`s with an undeleted record for the current owner. Order is not part of the contract |
| Mark owned | Applies the *Mark* transitions in the model. Idempotent |
| Mark not owned | Applies the *Unmark* transitions. Idempotent |
| Observe | Emits the owned set on every change, so the list reflects a write without re-reading on a timer |
| Report durability | `persistent` if the on-disk store opened, `sessionOnly` if the session fell back to a temporary store. Opens the store if it has not been used yet. Never throws, and never changes for the life of the process. Added by [007](../../007-pantry-store-failure-notice/contracts/store-failure-notice.md#the-boundary-gains-durability), which owns its expectations (D1–D3) |

## Expectations

Each row MUST be covered by a store-level test on **each** platform. `verify-expectations.py`
enforces per-fixture coverage for the catalog; extending it to cover this table is part of this
feature's work, or the obligation reverts to review vigilance — which is the gap that script
exists because of.

| # | Given | When | Then |
|---|---|---|---|
| P1 | An empty store | Read owned set | Empty. Not an error, not null |
| P2 | An empty store | Mark ingredient X | One record: new id, `ingredientId` X, owner = current, `deletedAt` null, `updatedAt` set |
| P3 | X is owned | Unmark X | Same record id. `deletedAt` set, `updatedAt` advanced. **Record count unchanged** — no row is removed |
| P4 | X was marked then unmarked | Mark X again | Same record id revived: `deletedAt` null, `updatedAt` advanced. **Still exactly one record for X** (FR-020) |
| P5 | X is owned | Mark X again | No write. `updatedAt` **unchanged** — a no-op must not win a later last-write-wins merge |
| P6 | X is soft-deleted | Unmark X again | No write. `updatedAt` unchanged |
| P7 | X owned, Y soft-deleted, Z never touched | Read owned set | `{X}` only |
| P8 | Several ingredients marked | Close the store and reopen it | Identical owned set. This is the durability claim in FR-018, asserted rather than assumed |
| P9 | A store written at schema version 1 | Open it with the current app | Reads successfully. The round-trip that makes a future migration's absence fail loudly ([R9](../research.md#r9--what-actually-needs-migrating)) |
| P10 | Records owned by a different owner id | Read owned set for the current owner | Those records are invisible. Not deleted, not adopted (FR-019a, R6) |
| P11 | Mark X twice in immediate succession, without awaiting the first | Both complete | One record for X, owned. The end state matches the last action and no duplicate exists |
| P12 | Mark X then unmark X without awaiting | Both complete | One record for X, soft-deleted. Ordering is preserved, not raced |
| P13 | A record whose `ingredientId` is absent from the catalog | Read for display | The ingredient list omits it entirely, no nameless row appears, the record is **not** deleted, and the orphan is reported on its own diagnostic channel (FR-018) |
| P14 | Any write | Inspect the record | `ownerId` is non-null, and equals the injected owner identity. A null owner is a contract violation, not a default (FR-019a) |

**Where P11 and P12 are asserted.** The store applies each call in the order it is received, and
its operations set a *desired state* (`owned: true/false`) rather than toggling, so repeating a
call converges. The ordering of two taps in one frame is owned by the state layer: it applies the
change to state immediately and keeps only the **latest** write per ingredient in flight, cancelling
a superseded one before it reaches the store. The store-level tests therefore assert convergence
(P11, and P12 for calls received in order), and the feature-level tests assert that the last action
wins.

P5 and P6 are the two most likely to be skipped, because "marking what is already marked" looks
like a no-op worth no test. It is the opposite: it is the only place where a careless
implementation writes a timestamp that a future sync will trust over a real change made on
another device.

P11 and P12 exist because FR-017 requires the toggle to take effect immediately and without
confirmation, which invites a fire-and-forget write. Two taps in one frame is not a hypothetical
on a list row.

## Diagnostics

Three new channels, distinct from each other and from 001's two
([001 diagnostics](../../contracts/diagnostics.md)):

| Channel | Carries | Privacy |
|---|---|---|
| Ingredient skip | The skipped ingredient's `index`, its `id` if readable, the failing `field`, and the reason | Bundled-catalog content. Not user data; loggable as 001's recipe channel is |
| Orphaned pantry record | The orphaned `ingredientId` and the count of orphans found | **User-scoped.** The fact that a person owns a particular bottle is their data. This channel MUST be redacted on the same terms 001 established when it redacted user-scoped values from the iOS catalog log |
| Pantry store failed | Which operation failed (`open`, `read`, `observe` or `write`) and the error's type. Fires once per failure | **No user data.** Never an `ingredientId`, never a count of marks; the operation and the error type say what broke without saying what the person owns |

The orphan channel is the first diagnostic in this project that reports on user data rather than
on bundled content, and it MUST be treated as such from the first line written. `TODO(REMOTE_DIAGNOSTICS)`
stays open and is not reopened here; delivery remains device-local, so this is a
test-observability guarantee rather than a production one — stated plainly because a redacted
log nobody can read is not observability.

## When the store fails

The pantry is local, so it fails rarely (a full disk, a corrupt file), but a failure MUST NOT
crash the list or quietly rewrite what the person sees. Each case is reported on the *Pantry
store failed* channel before the state it causes is shown.

| Failure | What the person sees |
|---|---|
| The on-disk store cannot be opened | The list works on an in-memory store for the session. Marks made then do not survive termination, which is the one place FR-018's durability is knowingly not met, so it MUST be reported rather than absorbed. The store reports its durability as `sessionOnly`, and the ingredient list shows the **store notice** for the rest of the session ([007](../../007-pantry-store-failure-notice/spec.md) FR-001, FR-002) |
| A write fails | That one ingredient returns to the store's state. If the store cannot be read either, it returns to its state before the tap. Other marks are never cleared to fill the gap. The list shows the **write notice** naming that ingredient for ten seconds, or until the next mark or unmark (007 FR-005) |
| A read or the observation fails | The list keeps the last owned set it had. It does not empty. No notice is shown (007 FR-007) |

A failed write MUST NOT leave its change staged in the store, where a later write could save it.

## What this contract does not cover

- **Merge and conflict resolution.** v3's problem. The record shape exists so that v3 has
  something to merge; the rules for merging are explicitly not specified here, and the
  constitution requires they be specified before any sync code is written.
- **Quantities.** Out of scope by decision; ownership is binary.
- **Purge of soft-deleted records.** Nothing deletes a tombstone in v2. At ~80 ingredients the
  table cannot grow large enough to matter, and a purge policy before sync exists would be
  guessing at what sync needs.
