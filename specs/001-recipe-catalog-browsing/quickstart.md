# Quickstart: Validating Recipe Catalog Browsing

**Phase 1 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

How to prove this feature works end to end. Run top to bottom; each step builds on the last.

## Prerequisites

- Xcode 27.3+ with the iPhone Duo simulator
- Android SDK platform 37.2 and an emulator (no `JAVA_HOME` needed — see README)
- `xcodegen` on `PATH` if you change `ios/project.yml`

## 1. Catalog parity

The two resource copies must be byte-identical. This is the check that makes the
"per-platform copies" delivery model safe.

```sh
make verify-catalog
```

**Expected**: exits 0 silently. Then prove it actually fails — append a character to one copy,
re-run, and confirm a non-zero exit naming both paths. Restore the file. A parity check nobody
has seen fail is not known to work.

## 2. State-layer tests

```sh
make test
```

**Expected**: green on both platforms. Between them they must cover every row of
[contracts/expectations.md](../contracts/expectations.md) — valid, empty, one-malformed,
unknown-version, and unparseable — plus selection and the shipped-catalog count assertion.

The count assertion is the one to watch: delete a recipe from `recipes.json` and confirm the
test fails. That is the mechanism preventing FR-019's partial loading from silently losing
drinks.

## 3. Compact layout

Run on a phone-sized device: iPhone 17 simulator, or the Android emulator in portrait.

| Check | Expected |
|---|---|
| Launch with no network (enable airplane mode) | Full catalog lists; no spinner, no error (FR-005) |
| Scroll to the end | Every card shows name, descriptor, principal ingredients (FR-002) |
| Select a drink | Detail opens with all ingredients, measures, ordered steps (FR-004) |
| Go back | List returns **at the prior scroll position** (FR-009) |
| A null-measure ingredient | Renders as a bare name, no empty row or dash |
| Maximum system text size | Nothing clipped; content wraps (FR-014) |

## 4. Expanded layout and posture

Run on the iPhone Duo simulator and an Android foldable emulator or tablet.

| Check | Expected |
|---|---|
| Launch unfolded | List and detail pane side by side (FR-008) |
| Before selecting anything | Detail pane invites a choice — not blank, not an arbitrary recipe (FR-012) |
| Select a second drink | Detail swaps; list keeps scroll position (FR-008) |
| Content near the hinge | Nothing rendered beneath the hinge division (FR-010) |
| Fold the device mid-recipe | Single pane, **selection preserved** (FR-011) |
| Unfold again | Two panes, same selection |

Folding on the iPhone Duo simulator: **Device → Fold**. On Android: the emulator's fold control
in the extended controls panel.

## 5. Error and empty states

Both must be reachable, and they must look and sound different from each other (FR-006, FR-007).

Temporarily swap the bundled `recipes.json` for a fixture:

- `contracts/fixtures/empty-catalog.json` → empty state, worded as "no drinks yet"
- `contracts/fixtures/not-json.json` → error state, worded as something being wrong
- `contracts/fixtures/one-malformed-entry.json` → **neither**; the app shows the two valid
  drinks and no error at all, while the skip appears in the diagnostic channel

Restore `recipes.json` afterwards and re-run `make verify-catalog`.

## 6. Accessibility

With VoiceOver (iOS) or TalkBack (Android):

- Every card is reachable and announces the drink name and descriptor
- Recipe detail announces each ingredient with its measure, and each step in order
- Nothing announces as "unlabelled"

## 7. Screenshot evidence

Merge gate 6 requires current screenshots at both window sizes, on both platforms, committed
under `docs/screenshots/`. Capture after the UI is final:

```sh
xcrun simctl io <duo-udid> screenshot --display=1 docs/screenshots/ios-catalog-expanded.png
adb exec-out screencap -p > docs/screenshots/android-catalog-expanded.png
```

**Done when** all seven sections pass on both platforms and the screenshots in the README match
what the app currently renders. A screenshot that no longer matches is a failing gate.
