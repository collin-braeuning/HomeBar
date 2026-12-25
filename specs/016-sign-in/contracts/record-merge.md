# Contract: Moving Device Records Into an Account (016)

**Status**: proposed by spec 016. On implementation (task T010) the cases move to
`specs/contracts/fixtures/record-merge.json` at `schemaVersion` 1, and both platforms test every
case by name. FR-023 makes this the rule the sync spec starts from.

## Terms

- **L**: the local owner (002 FR-019a). **A**: the signed-in account's user id.
- **Key**: what makes two records "the same item" within a store, for one owner.

| Store | Record | Key | Value carried |
|---|---|---|---|
| Pantry (002) | pantry record | `ingredientId` | `deletedAt` (owned when null) |
| Recipe preferences (008) | favorite record | `recipeId` | `deletedAt` (a favorite when null) |
| Recipe preferences (008) | unit preference record | none: one per owner | `unit`, `deletedAt` |
| Custom cocktails (#64, when it exists) | authored recipe | record `id` | the whole record |

A store added later declares its key here, in its own spec, and joins the move (FR-010).

## The rule

Run per store, in one transaction, whenever the active owner becomes A and records owned by L
exist (FR-010, FR-012).

1. **Collapse L per key.** For each key, L's *representative* is the record with the greatest
   `updatedAt`; on a tie, a live record (`deletedAt` null) before a deleted one, then the smaller
   `id` (lower-case string order). Every other L record with that key is deleted outright.
2. **No A record for the key**: the representative's `ownerId` becomes A. Its `id`, `updatedAt`,
   `deletedAt` and value are unchanged.
3. **An A record exists for the key** (if several, A's own representative by step 1's ordering):
   - if the L representative's `updatedAt` is **strictly later**, copy its `deletedAt`, value and
     `updatedAt` onto A's record;
   - otherwise A's record is unchanged (**a tie keeps A**);
   - in both cases the L representative is deleted outright.
4. Records of any other owner are never read or written.

**Why `updatedAt` is not bumped on a move**: it records when the person made the choice. A later
sync compares those times across devices; the moment of signing in says nothing about which
choice is newer.

**Why L records are deleted outright, not soft-deleted**: L never syncs, so a soft-delete marker
on an L record could never be read by anyone. A's records keep their soft-delete markers, which a
sync will need.

**Invariant afterwards**: no L records remain in the store; for each key, A has at most one live
record (002 FR-020, 008's favorite invariant, one unit record per owner).

**Idempotent**: running the rule again with no L records changes nothing.

**Clock skew**: `updatedAt` is the device's clock. A wrong clock can make an old choice win.
Accepted (decisions A20); the sync spec decides whether server time replaces it.

## Cases

Times are `t1 < t2 < t3`. `live` = `deletedAt` null, `gone@tN` = soft-deleted at tN. Record ids
are short names here; the fixture uses UUIDs.

| Case | Before (L) | Before (A) | After (A) | After (L) |
|---|---|---|---|---|
| `move-into-empty` | gin `p1` live t1 | — | gin `p1` live t1 | — |
| `local-newer-owned-wins` | gin `p1` live t2 | gin `p2` gone@t1 | gin `p2` live, updatedAt t2 | — |
| `account-newer-wins` | gin `p1` live t1 | gin `p2` gone@t2 | gin `p2` gone@t2 | — |
| `tie-keeps-account` | gin `p1` live t2 | gin `p2` gone@t2 | gin `p2` gone@t2 | — |
| `local-newer-unmark-wins` | gin `p1` gone@t2 | gin `p2` live t1 | gin `p2` gone@t2 | — |
| `move-deleted-record` | gin `p1` gone@t1 | — | gin `p1` gone@t1 | — |
| `unit-local-newer-wins` | unit `u1` oz t2 | unit `u2` ml t1 | unit `u2` oz, updatedAt t2 | — |
| `unit-account-newer-wins` | unit `u1` oz t1 | unit `u2` ml t2 | unit `u2` ml t2 | — |
| `favorites-several-keys` | Negroni `f1` live t1; Daiquiri `f2` live t2 | Daiquiri `f3` gone@t3; Martini `f4` live t1 | Negroni `f1` live t1; Daiquiri `f3` gone@t3; Martini `f4` live t1 | — |
| `collapse-local-duplicates` | gin `p1` gone@t1; gin `p3` live t3 | gin `p2` live t2 | gin `p2` live, updatedAt t3 | — |
| `other-owner-untouched` | gin `p1` live t1 | — ; owner B has gin `p9` live t2 | gin `p1` live t1 | — ; B's `p9` unchanged |
| `second-run-no-change` | — | gin `p2` live t2 | gin `p2` live t2 | — |

## Sign-out and deletion (for completeness)

- **Sign-out** rewrites nothing: the active owner becomes L again (FR-014).
- **Account deletion** deletes outright every record owned by A in every store on the device
  (FR-017, FR-019). Records of L and of other owners are untouched.
