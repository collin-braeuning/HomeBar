# Contract: Custom Cocktail Persistence

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) (FR-001 to FR-006, FR-021, FR-025,
FR-027, FR-029) | **Model**: [../data-model.md](../data-model.md) | **Research**:
[R2](../research.md#r2--where-custom-cocktails-are-stored), [R9](../research.md#r9--photos),
[R10](../research.md#r10--when-the-store-fails)

Every expectation here MUST hold on **both** platforms. Written as behaviour, not schema, like
002's `pantry.md` and 008's `recipe-preferences.md`.

## The boundary

`UserRecipesClient` on iOS, `UserRecipesRepository` on Android. Plain values only: no `@Model`,
`ModelContext`, entity or DAO crosses it, and a state-layer test MUST be able to substitute an
in-memory implementation (Principle V).

| Operation | Effect |
|---|---|
| Open | Opens the store, removes photo files no live record names, and reports whether it is available |
| Read | The current owner's live custom cocktails (decoded), ordered by `createdAt`, then `id` |
| Observe | Emits the same list now and after every change |
| Save (draft value, now) | Creates a cocktail (no id) or updates a live one (id). Returns its id. Idempotent for an unchanged value |
| Delete (id) | Soft-deletes a live cocktail and removes its photo file afterwards |
| Save photo (image data) | Downscales and writes a JPEG under a new photo id; returns the id. Not linked to any record until a Save names it |
| Discard photo (photo id) | Removes a photo file no record names (a cancelled editor) |

The store doesn't validate drafts beyond refusing a body it can't encode; validation is the state
layer's (`contracts/editor.md`). It does not read or write the pantry, preferences or catalog.

## Expectations

| # | Given | When | Then |
|---|---|---|---|
| S1 | An empty store | Read | Empty list. Not an error, not null |
| S2 | An empty store | Save a new cocktail | One record: new id, owner = current, `createdAt` = `updatedAt` = now, `deletedAt` null, `body` canonical |
| S3 | A live cocktail | Save it with a changed name | Same id; `name` changed; `updatedAt` advanced; `createdAt` unchanged. Still one record |
| S4 | A live cocktail | Save it unchanged (same name, descriptor, body, photo) | No write. `updatedAt` unchanged |
| S5 | A live cocktail | Delete | Same id; `deletedAt` set; `updatedAt` advanced; `photoId` null. Record count unchanged |
| S6 | A deleted cocktail | Save or delete it | Refused as not found. Nothing written |
| S7 | Live A, deleted B | Read | `[A]` only |
| S8 | Cocktails A (created first) and B | Read | `[A, B]`, whatever order they were updated in |
| S9 | Several cocktails | Close the store and reopen it | Identical list, field for field (SC-002) |
| S10 | Any write | Inspect the record | `ownerId` non-null and equal to the injected owner identity |
| S11 | Records owned by another owner id | Read for the current owner | Invisible. Not deleted, not adopted |
| S12 | A store written at schema version 1 | Open it with the current app | Reads successfully (the round-trip that makes a missing future migration fail) |
| S13 | A record whose body has an unknown `bodyVersion` or doesn't decode | Read | Left out of the list, **not** deleted or rewritten, reported once per open on the store channel (operation `read`) |
| S14 | Save the same cocktail twice without awaiting | Both complete | One record with the second value |
| S15 | Save photo, then save the cocktail naming it | Both complete | The record's `photoId` is the new id; the file exists |
| S16 | A cocktail with photo P | Save it with a new photo Q | `photoId` = Q; file P removed after the write; file Q kept |
| S17 | A cocktail with photo P | Save it with no photo | `photoId` null; file P removed after the write |
| S18 | A save that names photo Q fails | — | File Q removed; the record and file P unchanged |
| S19 | A photo file no live record names | Open | The file is removed |
| S20 | Image data that can't be decoded | Save photo | Fails; no file written |
| S21 | A 6000 × 4000 image with location metadata | Save photo | The file is 1600 × 1067 (aspect kept, long edge 1600), JPEG, with no location or other metadata |
| S22 | A live cocktail with photo P whose file is missing | Read | The cocktail is listed with `photoId` P; showing it shows no photo (FR-030). Nothing is rewritten |

As in 002 and 008, the state layer keeps only the latest save of one cocktail in flight; S14
asserts that the store converges, the feature tests that the last action wins.

## When the store fails

| Failure | Behaviour |
|---|---|
| Can't be opened | Report once (operation `open`); the boundary reports unavailable; no in-memory fallback (★ D17) |
| Read or observe fails | Report; the list keeps what it last had |
| Save or delete fails | Report once (operation `write`); the error is returned to the caller, which keeps the editor open (FR-015). Nothing is retried |
| Photo processing or file write fails | Report once (operation `photo`); the editor keeps its previous photo (FR-031) |

The channel, "User recipes store failed", carries the operation (`open`, `read`, `observe`,
`write`, `photo`) and the error's type only: never a name, id, count, photo dimension or message.
It is added to `specs/contracts/diagnostics.md` under "Stores that hold the person's data".

## What this contract does not cover

- Merge and conflict rules for v3 sync (the record and its single body make cocktail-level
  last-write-wins possible; the rules are v3's to specify).
- Purging tombstones.
- Sharing (a share file reuses the body shape; the share format is its own spec).

## Coverage

Each row S1–S22 MUST be covered by a store-level test on each platform. `verify-expectations.py`
gains this table, as 002 and 008 extended it.
