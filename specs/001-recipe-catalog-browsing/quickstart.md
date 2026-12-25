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

The count assertion is the one to watch: delete a recipe from `catalog.json` and confirm the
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

Run on the iPhone Duo simulator (and an iPad, for a non-folding wide window) and on an Android
emulator either resized (`adb shell wm size 2000x1200 && adb shell wm density 240`; undo with
`wm size reset` / `wm density reset`) or a foldable AVD.

| Check | Expected |
|---|---|
| Launch unfolded / wide | List and recipe pane side by side (FR-008) |
| Before selecting anything | Recipe pane shows "Choose a drink" — not blank, not an arbitrary recipe (FR-012) |
| Select a drink, then a second | Recipe pane swaps; list stays put and keeps its scroll position (FR-008) |
| Select the drink already showing | Nothing happens |
| Content near the hinge | Nothing beneath the hinge; the pane boundary sits on it, wherever it is (FR-010) |
| Fold the device mid-recipe | One pane, **showing that recipe** (FR-011); back returns to the list |
| Fold with nothing selected | One pane, the list |
| Unfold again | Two panes, same selection |
| Partially Open | Not broken: nothing under the hinge, nothing clipped, selection kept. The pane arrangement is the platform's |
| Android: system back with two panes | Not consumed by the catalog; behaves as back from the list |
| Switch to Ingredients and back, wide and narrow | Selection kept (002 FR-025) |
| Wide window with the empty or unreadable fixture (section 5) | The state fills the width; no recipe pane, no prompt |
| Debug start recipe (`-startRecipe <uuid>` / `--es startRecipe <uuid>`) on a wide window | That recipe in the recipe pane beside the list |
| VoiceOver / TalkBack on the prompt | Reads "Choose a drink. Pick a recipe from the list to see how to make it." once, as one element |

Folding on the iPhone Duo simulator: Device Hub app poses (PR #16 scripts them). On Android: the
emulator's fold control in the extended controls panel.

Scroll position is view state (owner, 2026-12-18): it is checked here, by hand, and not by a
state-layer test.

## 5. Error and empty states

Both must be reachable, and they must look and sound different from each other (FR-006, FR-007).

Temporarily swap the bundled `catalog.json` for a fixture:

- `contracts/fixtures/empty-catalog.json` → empty state, worded as "no drinks yet"
- `contracts/fixtures/not-json.json` → error state, worded as something being wrong
- `contracts/fixtures/one-malformed-entry.json` → **neither**; the app shows the two valid
  drinks and no error at all, while the skip appears in the diagnostic channel

Restore `catalog.json` afterwards and re-run `make verify-catalog`.

## 6. Accessibility

With VoiceOver (iOS) or TalkBack (Android):

- Every card is reachable and announces the drink name and descriptor
- Recipe detail announces each ingredient with its measure, and each step in order
- Nothing announces as "unlabelled"

## 7. Screenshot evidence

Merge gate 6 requires current screenshots at both window sizes, on both platforms, committed
under `docs/screenshots/`, named by the schema in `docs/screenshots/README.md`. User Story 3
changes the recipe list and recipe detail screens, so every recipe shot is retaken:

- the four compact and four expanded recipe shots (`*_recipe-list-*`, `*_recipe-detail-*`) —
  expanded list now shows the prompt beside the list, expanded detail shows list and recipe;
- the six iPhone Duo recipe shots at Open, Partially Open and Closed, with
  `make ios-screenshots-duo` once PR #16 has merged, or by hand in Device Hub before then;
- `docs/screenshots/known-gaps/` is removed if it still exists, and the "two of them look wrong"
  section of `docs/screenshots/README.md` is rewritten to say what the panes show.

If spec 005 (PR #21) has landed by then, the compact and expanded shots are rendered by its
scenarios instead and only the Duo posture shots are device captures.

**Done when** all seven sections pass on both platforms and the screenshots in the README match
what the app currently renders. A screenshot that no longer matches is a failing gate.
