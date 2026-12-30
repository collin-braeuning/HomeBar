# Drawings

**Area**: `drawings` · **Rule prefix**: `DRW`
**Covers**: The file both apps draw a drink's glass from: where it comes from, its version, what a shape and a paint are, what a glass holds, what an app does when it can't read the file, and `make verify-drawings`.
**Last checked against the code**: 2026-12-30, on Android; not yet on iOS

This document says what the app does now and is the source of truth for this area (constitution,
Principle I). The feature folders it names explain why a rule changed: [025](../025-shared-drawings/)
moved the glasses into one file, and [021](../021-visual-design/) designed them.

## Scope

In: the drawings file, how each app reads it, and its check.

Elsewhere:

- Which glasses and garnishes a recipe can name, and the shades of a drink's color:
  [catalog-format](./catalog-format.md) (CAT-061 to CAT-068).
- Where a drink is shown: [recipes](./recipes.md) and [pantry](./pantry.md).
- The shared load that reports a failure: [app-shell](./app-shell.md#the-shared-catalog-load).

The garnishes' shapes, places and colors are still in each app's code (see "Not built yet").

## Rules

### The file

- **DRW-001** The glasses' shapes are in one source, `specs/data/drawings.json`, edited by hand.
  `make drawings` makes the file each app ships from it, `ios/HomeBar/Resources/drawings.json` and
  `android/app/src/main/assets/drawings.json`. The two are byte-identical, and making them again
  gives the same bytes. No glass's shape is in either app's code. *(changed in 025)*
- **DRW-002** The file has a `drawingsVersion`, now 1. An app MUST refuse a file with no version or
  one it doesn't know (DRW-009). A change to what the file means takes the next version, in both
  apps, in one pull request; a changed shape does not. *(changed in 025)*
- **DRW-003** Every number is on a grid 120 wide and 150 high, with (0, 0) at the top left. A shape is
  exactly one of these, and has a `paint` (DRW-004): *(changed in 025)*

  | Key | Value |
  |---|---|
  | `path` | SVG path data with the commands M, L, H, V, C, S, A and Z, in either case. It starts with a move, and an arc's two radii are the same |
  | `rect` | `[x, y, width, height]` |
  | `circle` | `[x, y, radius]` |

  It may also have:

  | Key | Means | If absent |
  |---|---|---|
  | `corner` | A rectangle's corner radius | Square corners |
  | `turn` | Degrees clockwise a rectangle is turned, about its own center or about `about` | Not turned |
  | `about` | The point `turn` goes around, `[x, y]` | The rectangle's center |
  | `stroke` | The shape is an outline this wide | Filled |
  | `round` | The outline's ends are round | Flat |

- **DRW-004** A paint is a role: `glass` is white, or in dark the mix the app works out over the
  drink's dark header shade; `liquid`, `ice` and `stem` are the drink's color and the two shades the
  drawing takes from it (CAT-066). *(changed in 025)*
- **DRW-005** The file has each of the 11 glasses of CAT-062 and no other. A glass's `shapes` are
  drawn in the file's order. A message drawing that shows a glass takes its shapes from the file too,
  in colors of its own. *(changed in 025)*

### Reading it

- **DRW-009** An app reads the file once, when a drawing or the shared catalog load (SHL-012) first
  asks for it. Any fault makes the whole file unreadable: it is not there, not JSON, of a version the
  app doesn't know, or has a glass or a shape that breaks DRW-003 to DRW-005. Then: *(changed in 025)*
  - No drink is drawn, its garnish included. Its space stays, and every word, color and control is
    there as usual.
  - A message drawing that shows a glass keeps its background and leaves out the glass and what is on
    it. The warning mark (SHL-057) stays.
  - The person sees no message. The shared load records it once, on a channel of its own (SHL-016,
    SHL-037), with one of four reasons: not found, not JSON, unknown version or bad contents.

### The check

- **DRW-010** `make verify-drawings` MUST fail, naming each fault, when an app's copy differs from
  what the source gives, when a glass of CAT-062 has no drawing or the file has one CAT-062 doesn't,
  and for every other fault in DRW-009. It also refuses a key it doesn't know, so a misspelled one is
  found. *(changed in 025)*

## Copy

None. This area has no screens.

## Contract versions

The file's `drawingsVersion` (DRW-002) is checked by both apps and by `make verify-drawings`.

## Shared fixtures

None. Both apps' tests read the shipped file, and make their own faulty ones.

## Differences from the code

None found on Android on 2026-12-30, comparing the reader, both kinds of drawing and the shared load
with every rule. iOS is compared when its half of 025's pull request 1 is built.

## Not built yet

- **025 pull request 2** (#278): the garnishes' shapes, places and colors move into the file. Adds
  DRW-006 to DRW-008, and extends DRW-001, DRW-004, DRW-005 and DRW-010.
- **[024 drink looks](../024-drink-looks/)** (#269 to #271): ice, several garnishes and their layers.
  Adds DRW-011 and DRW-012, and changes DRW-002, DRW-005 to DRW-008 and DRW-010.

## History

| Change | What it changed here | Record |
|---|---|---|
| 025 | The area, and one file for both apps' glasses, with its check | [specs/025-shared-drawings](../025-shared-drawings/) |
