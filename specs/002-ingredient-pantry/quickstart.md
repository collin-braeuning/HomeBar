# Quickstart: Ingredient Catalog & Pantry

**Phase 1 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

How to verify this feature works, in the order the evidence is worth collecting. Mechanical
checks first, because they fail fastest and because a failing gate makes the manual passes
meaningless.

> **Build protocol.** The automated checks below run from the command line through the
> `Makefile`, which encodes the isolated derived-data and Gradle cache paths that keep a CLI run
> from colliding with an open IDE session. App builds, installs, and simulator or emulator runs
> are done from Xcode and Android Studio.

## Prerequisites

- Both platforms building at `main`, with the preparatory contract move
  ([R2](./research.md#r2--where-the-contracts-live)) landed if it was accepted.
- No device or network setup. Everything in this feature is offline by requirement (FR-028).

## 1 — The gates

```bash
make verify-catalog        # the two catalog.json copies are byte-identical
make verify-references     # NEW: no dangling reference, no duplicate id or name, no bad category
make verify-expectations   # every contract fixture has a state-layer test on both platforms
make test                  # the above, plus both platforms' suites
```

**Expected**: all pass. Each is a merge gate, not advice.

Deliberately break each one once and confirm it fails — a gate nobody has seen fail is a gate
nobody knows works:

| Break | Expected failure |
|---|---|
| Change one byte in `android/app/src/main/assets/catalog.json` | `verify-catalog` fails, naming the diff |
| Point a recipe line at a random UUID | `verify-references` fails, naming the recipe and the line |
| Add a ninth `category` value to one ingredient | `verify-references` fails, naming the category |
| Delete a filter fixture's test from one platform only | `verify-expectations` fails, naming the platform and the fixture |

## 2 — Parity of behaviour, not just data

```bash
make ios-test
make android-test
```

**Expected**: every case in [contracts/filtering.md](./contracts/filtering.md) and every row of
[contracts/pantry.md](./contracts/pantry.md) passes on both platforms, with the same expected
results.

Read the counts rather than trusting a quiet exit — `-quiet` hides pass and fail counts, and a
silent run is not evidence:

```bash
xcrun xcresulttool get test-results tests --path .build/derived-data/Logs/Test/*.xresult
cat android/app/build/test-results/testDebugUnitTest/*.xml | grep -o 'tests="[0-9]*"'
```

The case to look for by name is `turkish-hazard`. It is the one that fails if either platform
reached for a locale-aware lowercasing API, and it is the reason the normalisation sequence is
spelled out rather than delegated
([R3](./research.md#r3--name-matching-parity-partly-unverified)).

## 3 — The walkthrough, per platform

Run on a phone-sized window first, then an expanded one, then folded.

**Story 1 — the list.**
1. Launch with no network. The ingredient destination shows every ingredient within a second.
2. Scroll to the end. Every row has a name and a category; no name appears twice.
3. Open a recipe. The ingredient names there match the ingredient list exactly (FR-006).
4. Raise system text size to maximum. Nothing clips, and the ownership control stays reachable.

**Story 2 — the pantry.**
1. Mark five ingredients. Each shows as owned immediately, with no confirmation.
2. Force-quit. Reopen. All five are still marked (FR-018).
3. Unmark one, force-quit, reopen. It is still unmarked.
4. Re-mark it. Confirm one record, not two — assert in the store test, not by eye (P4).
5. Double-tap a row quickly. The end state matches the last tap (P11).
5a. Restart the device, reopen the app. Every mark is as it was left (SC-003). A test cannot
    drive this, so it is walked rather than asserted.
5b. Install a build over the existing one without uninstalling, reopen. Every mark survives the
    update (SC-003, FR-018). Uninstalling first tests a fresh install, not an update, and is the
    easy way to walk this step and learn nothing.
6. With a screen reader: each row announces name, category, and owned state, and the control
   announces what it will do.

**Story 3 — filtering.**
1. Type a partial name. The list narrows per keystroke, with no lag and no debounce.
2. Clear it. The full list returns, minus any category or ownership filter still set.
3. Select two categories. Only those remain.
4. Combine a query with a category. The result is the intersection.
5. Filter to something that matches nothing. The message says *nothing matched* and offers to
   clear — it does not say the catalog is empty.
6. With an empty bar, filter to owned only. The message says the bar is empty — a different
   message from the one above (FR-010).
7. With filters active, rotate, resize, and fold. Filters and query survive unchanged (FR-016).

## 4 — The states that are not reachable by hand

Four of the five list states are reachable by using the app. The rest are reachable only through
fixtures, which is why they are contracted:

| State | How |
|---|---|
| Empty catalog | `empty-catalog.json` fixture, state-layer test |
| Unreadable catalog | `not-json.json` fixture |
| Refused v1 document | `v1-document.json` fixture — must error, not partially read |
| Cascade from a dangling reference | `dangling-reference.json`, `empty-ingredients.json` |
| Orphaned pantry record | Store-level test P13; cannot be produced without shipping two catalog versions |

## 5 — Merge gate 6

This feature adds a screen and changes top-level navigation, so **every** existing screenshot
under `docs/screenshots/` is stale, not merely incomplete. Recapture all three screens — recipe
list, recipe detail, ingredient list — at compact and expanded window sizes, on both platforms.
Twelve screenshots: three screens × two window sizes × two platforms. A screenshot that no
longer matches its screen is a failing gate.

## Done when

- [ ] All four `make` gates pass, and each has been seen to fail when broken
- [ ] Every filtering and pantry contract row passes on both platforms, counts read from the result files
- [ ] All three stories walk through cleanly on both platforms, at both window sizes, folded and unfolded
- [ ] Screen reader passes on both platforms, with no element announced unlabelled
- [ ] `docs/screenshots/` recaptured for all three screens on both platforms
- [ ] The reference slice (Principle VI) updated to carry the persistence, filtering, and multi-branch composition patterns this feature introduced — or each deviation justified in `plan.md`
