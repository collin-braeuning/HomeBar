# Diagnostics Contract

Two things can go wrong when reading the catalog, and they are not the same event. One entry
being dropped still leaves a usable app; the file being unreadable does not. Both MUST be
recorded, through **two distinct channels**, on both platforms.

This document exists because the obligation was written for only one of them. FR-020 required
recording every *skipped entry*, and both platforms did. Nothing required recording a
*catalog-level failure*, so iOS rendered the error state and logged nothing at all — and was
compliant while doing it. Android happened to log it. Neither platform was wrong; the
requirement was incomplete, and a review caught the asymmetry rather than a test.

## The two channels

| Channel | Fires when | Carries |
|---|---|---|
| **Entry skipped** | One catalog entry could not be interpreted and was dropped (FR-019) | A `SkipRecord`: position, identifier if readable, the `field` path, and a free-text reason |
| **Catalog failed** | The catalog as a whole could not be read: not found, not JSON, not catalog-shaped, or an unknown format version | A reason naming the cause |

Each MUST fire **exactly once** per occurrence. Reporting a skip twice is not a cosmetic
problem: the log is the only evidence that partial loading happened, so a duplicate makes one
dropped entry look like two.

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

Both channels MUST be injectable, with a real implementation and a test implementation
(Constitution Principle II). The test implementation records calls rather than writing them
anywhere, which is what makes FR-020's "observable from an automated test" true rather than
aspirational.

The channels are reported by the state layer, never by the decoder. The decoder returns
skips as data, which is what keeps it pure and lets a test assert the outcome from a returned
value rather than by intercepting a log (research R2).

## Required coverage

Each platform's state-layer suite MUST assert:

- A fixture with one malformed entry reports **exactly one** skip, with the expected position
  and `field`.
- A fixture that cannot be read at all reports **exactly one** catalog failure.
- A successful load reports **neither**.

Re-entering a screen MUST NOT re-report. A cached or retained load that re-runs its producer
is the specific hazard: it duplicates every skip on each return, and on one platform it
already did, because the retention was keyed on a dependency the app rebuilt.
