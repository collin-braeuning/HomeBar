# Quickstart: Checking the New Look (021)

What to expect is in [spec.md](./spec.md); the components are in [contracts/design.md](./contracts/design.md).

## Automated

| Command | Where | Expect |
|---|---|---|
| `make test` halves: `make ios-test`, `make android-test` | Mac, PC, or CI | Pass, contrast and fixture tests included |
| `make verify-conversion verify-copy verify-screenshot-scenarios verify-rule-coverage` | anywhere, or CI | Pass. `verify-copy` needs no change, because no string changes |
| `make lint` | anywhere with the tools | Passes |

## After each phase, on both platforms

1. Open every screen in light, then switch the system to dark. Colors change and nothing moves.
2. Set the largest text size. Nothing is cut off, and every control works.
3. Use VoiceOver or TalkBack on each changed screen. It reads what it read before.
4. Compare each changed screen with its file in [design/](./design/README.md), and list the differences in the
   pull request.
5. Open the screens this phase didn't change. They still look finished beside the new ones.

## Phase 1: the app's own colors

- Android: change the wallpaper. The app's colors stay the same.
- iOS: no copper is left, and owned checks aren't green.
- Turn on each filter. Its control is filled with ink.
- `docs/screenshots/` has six dark images per platform.

## Phase 2: ingredient tiles

- A phone in portrait shows two columns, with 10 whole ingredients on
  iPhone and 12 on Android (SC-002).
- At an accessibility text size a phone shows one column.
- Mark an ingredient. Its fill and check change at once and nothing moves.
- In a greyscale copy of the marked list, every owned ingredient can be picked out (SC-007).
- Partly fold a foldable. No tile, title, search field or filter crosses the hinge.

## Phase 3: every drink's look

- All 90 cards show their own glass, garnish and color (SC-001).
- A recipe opens under a header in its color. On a tablet, selecting another drink changes the header, rows,
  controls and step numbers together.
- Break a look in a test copy of `looks.json`. The conversion check fails and names the recipe.
- The quantity buttons are at least 44 by 44 on iOS and 48 by 48 on Android.

## Phase 4: loading and messages

- Compare the loading and loaded ingredient images. No tile is more than a pixel from its placeholder (SC-005).
- A screen reader hears the loading label once and can't reach a placeholder.
- On Android, search for `zzz`. `Clear filters` shows under the message, at the largest text size too (#202).
