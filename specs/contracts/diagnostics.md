# Diagnostics Contract

Two things can go wrong when reading the catalog, and they are not the same event. One entry
being dropped still leaves a usable app; the file being unreadable does not. Both MUST be
recorded, through **distinct channels**, on both platforms. A dropped entry has a channel for each
kind of entry, recipe and ingredient.

This document exists because the obligation was written for only one of them. FR-020 required
recording every *skipped entry*, and both platforms did. Nothing required recording a
*catalog-level failure*, so iOS rendered the error state and logged nothing at all — and was
compliant while doing it. Android happened to log it. Neither platform was wrong; the
requirement was incomplete, and a review caught the asymmetry rather than a test.

## The catalog channels

| Channel | Fires when | Carries |
|---|---|---|
| **Recipe skipped** | One recipe entry could not be interpreted and was dropped (CAT-012) | A `SkipRecord`: position, identifier if readable, the `field` paths, and a free-text reason |
| **Ingredient skipped** | One ingredient entry could not be interpreted and was dropped (CAT-011) | An `IngredientSkipRecord`, the same shape (CAT-017) |
| **Catalog failed** | The catalog as a whole could not be read: not found, not JSON, not catalog-shaped, or an unknown format version | A reason naming the cause |

Each MUST fire **exactly once** per occurrence. Reporting a skip twice is not a cosmetic
problem: the log is the only evidence that partial loading happened, so a duplicate makes one
dropped entry look like two.

## The alternatives channel

| Channel | Fires when | Carries |
|---|---|---|
| **Alternatives dropped** | A line of a recipe that loads has more alternatives than the limit, and the rest are ignored ([CAT-075](../areas/catalog-format.md)) | A record: the recipe's position and identifier, the path `ingredients[<n>].alternatives`, and how many there were |

It fires once per line cut short, as an error, from the shared catalog load. A skipped recipe gives
none. Nothing was skipped, and the person sees no message.

## The drawings channel

| Channel | Fires when | Carries |
|---|---|---|
| **Drawings failed** | The drawings file could not be read ([DRW-009](../areas/drawings.md#reading-it)). Every recipe still shows, without its drawing | One of four reasons: not found, not JSON, unknown version or bad contents |

It fires once per process, from the shared catalog load and before the catalog's own reports, whether
or not the catalog can be read. It is apart from *Catalog failed* because the app stays usable.

## Stores that hold the person's data

These report on user data rather than the bundled catalog, so each has its own channel. The
pantry's are defined in
the pantry area spec, [Diagnostics](../areas/pantry.md#diagnostics). Recipe preferences (008) add one:

| Channel | Fires when | Carries |
|---|---|---|
| **Recipe preferences store failed** | The store holding favorites and the chosen unit could not be opened, read, observed or written ([recipes area](../areas/recipes.md#recipe-preferences-store), *When the store fails*) | Which operation failed (`open`, `read`, `observe` or `write`) and the error's type. **No user data**: never a recipe id or name, the unit, a count of favorites, or the error's message |

It fires once per failure, and a failed open is reported before the state it causes is shown.
Both values come from closed sets, so they are public in the log. A platform whose store has no
separate read or observe failure never reports those operations.

## What the channels are for

Operator output, not user-facing copy. The person using the app sees a deliberately vague
error state, because the distinction between "not JSON" and "unknown schema version" is not
something they can act on. The log carries the distinction, because whoever is diagnosing it
can.

Reason text is therefore not localized, and its wording is never asserted beyond identifying
the cause. What IS asserted is that the channel fired, once, with the right cause.

## Ordering

A catalog failure MUST be recorded **before** the resulting state is published, so the log
never trails the UI. A reader filing a report gets a log line that already exists at the
moment they saw the screen.

## Substitutability

Every channel MUST be injectable, with a real implementation and a test implementation
(Constitution Principle II). The test implementation records calls rather than writing them
anywhere, which is what makes FR-020's "observable from an automated test" true rather than
aspirational.

The channels are reported by the state layer, never by the decoder. The decoder returns
skips as data, which is what keeps it pure and lets a test assert the outcome from a returned
value rather than by intercepting a log (research R2). Within the state layer, catalog problems
are reported by the one shared catalog load, never by an individual screen, so whether a problem
is reported does not depend on which screen is shown
([app shell area, The shared catalog load](../areas/app-shell.md#the-shared-catalog-load)).

## Delivery is device-local, and that is not the finished state

Every channel currently writes to the platform log and nowhere else: `OSLog` on iOS,
`android.util.Log` on Android. **Nothing leaves the device.** There is also no crash
reporting of any kind.

In production those logs are effectively unreadable. Android's needs `adb` attached; iOS's
needs Console.app with the device connected, or a sysdiagnose the person chose to submit. A
user hitting an error produces nothing anyone can see.

This is adequate *only* while the catalog is bundled. A decode failure is then a defect
shipped in the binary, identical for every install, and three gates already block it before
release: `make verify-catalog`, `make verify-expectations`, and the shipped-catalog count
assertion. Remote delivery would report, from every install, something CI refuses to merge.

It stops being adequate at **v2**, which adds recipe authoring: failures become per-user and
unreproducible. **TODO(REMOTE_DIAGNOSTICS)** — remote delivery and crash reporting are
deferred to **v3**, alongside accounts, because v2 is defined as "with no backend" and
milestones must not absorb scope from each other (Constitution, Milestone discipline).
Revisit at the v2 → v3 boundary, or sooner if authoring ships and field reports cannot be
diagnosed.

Note that remote delivery is not a feature and does not gate one: the app stays fully usable
if reporting silently fails, so Principle IV permits it at any milestone. The constraint is
milestone scope, not offline-first.

## Privacy

Each value is annotated by what it is, not by what is convenient to read.

| Value | Visibility | Why |
|---|---|---|
| Entry position | Public | An integer offset. Structural, not content. |
| Number of alternatives a line had | Public | A count. Structural, not content. |
| `field` path | Public | A key path from a closed vocabulary fixed by the schema. |
| `recipeId` | **Private** | At v2 this names a record belonging to the person. |
| A skipped ingredient's `id` | **Private** | Bundled-catalog content, not user data, and annotated as `recipeId` is, so the two skip channels are treated alike. |
| Skip `reason` | **Private** | Free text by contract — the one field a later change could make carry content. |
| Catalog failure reason | Public | Only ever describes the bundled catalog, from a fixed set of causes. |
| Drawings failure reason | Public | Only ever describes the app's own file, from a fixed set of causes. |

Redaction is close to free on iOS: private values are still shown when reading the log from
a connected device, and withheld only from collected logs — which are exactly the ones that
travel.

### The platforms cannot honour this the same way

`OSLog` has a redaction primitive; `android.util.Log` has none. There is no annotation that
hides a value from a bug report on Android — a string passed to `Log.w` is in the buffer in
full.

So the same guarantee needs a different mechanism on each side, and this is one of the few
places where the contract fixes an *outcome* that the platforms reach by visibly different
means (Principle III):

- **iOS** marks the value `.private` and still logs it.
- **Android** must instead **not write it**, or write something non-identifying in its place.

On Android, a skipped recipe's or ingredient's log line carries its position and `field` paths and
nothing else: neither the identifier nor `reason` is written. The catalog failure reason is public
and is written.

Two standing rules:

- `reason` MUST remain a **closed vocabulary**. Every current value on both platforms is a
  static literal. Interpolating a failing value into it would put user content in a log, and
  is the specific change this rule exists to stop.
- If a user-owned store ever reports through the catalog-failure channel, its annotation MUST
  be revisited at the same time.

## Required coverage

Each platform's state-layer suite MUST assert:

- A fixture with one malformed entry reports **exactly one** skip, with the expected position
  and `field`.
- A line with more alternatives than the limit reports **exactly once**, and a skipped recipe's doesn't.
- A fixture that cannot be read at all reports **exactly one** catalog failure.
- A successful load reports **neither**.
- A drawings failure is reported **exactly once**, before the catalog's reports, and the catalog still
  loads.

Re-entering a screen MUST NOT re-report, and leaving a screen out MUST NOT stop a report: the
shared load reports once per process whichever screens are shown (SHL-012 to SHL-016). A cached or retained load that re-runs its producer
is the specific hazard: it duplicates every skip on each return, and on one platform it
already did, because the retention was keyed on a dependency the app rebuilt.
