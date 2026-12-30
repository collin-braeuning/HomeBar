# Research: One Drawings File for Both Apps

## R1. Data the apps read, or code made from it

- **Decision**: both apps ship and read a JSON file.
- **Rationale**: Collin asked for a file both apps ship, as they do the catalog. It is easy to compare, and a change
  to a drawing shows in a diff as numbers.
- **Alternatives**: a script that writes Swift and Kotlin. It can't fail while the app runs, but it puts generated
  code in two languages in every review.

## R2. Shapes that depend on the glass

- **Decision**: the script works them out for each glass, and the apps' file holds the result.
- **Rationale**: today each app has the same formulas for the slice, peel, rims and celery. Left in code, they could
  still drift apart, which is the problem #247 is about. 024 changes the celery and the slices, so it would write
  them twice again. The file grows by a few hundred short shapes, which is small beside the catalog.
- **Consequence**: the source and the shipped file differ, so there are three files. The check compares them, as
  `verify-conversion` does for the catalog.
- **Alternatives**: a rule language in the file, which is more to build than the five shapes are worth.

## R3. Reading the file

- **Decision**: it is read once, the first time a drawing or the shared catalog load asks for it. Paths are made then
  and kept. The shared load (SHL-016) reports a failure, before its result is shown.
- **Rationale**: a drawing is used deep in many views, and it never changes while the app runs. Passing it down
  through every state would add nothing a test needs. Reporting stays in the state layer (SHL-039).
- **iOS**: a static value read from the app's bundle. `SVGPath.swift` reads the path data.
- **Android**: reading an asset needs the app's `AssetManager`, which `Glass.shape()` doesn't have today. So one holder
  keeps the drawings for the whole process: a composable gets them with `LocalContext`'s assets, and the plain functions
  that put a drawing together take them as a parameter. Previews and UI tests then work with no extra setup. Compose's
  `PathParser` reads the path data.
- **Order of reports**: the drawings failure comes first, then the catalog's as SHL-016 has them. The two are separate:
  a bad drawings file never makes the catalog fail.

## R4. If it can't be read

- **Decision**: drawings are empty and keep their size. The new channel is *Drawings failed*, with a reason from a
  closed list: not found, not JSON, unknown version, or bad contents.
- **Rationale**: SHL-037 records problems a person can't act on. All or nothing keeps the readers small, and the check
  and both apps' tests of the shipped file stop a bad one from shipping.
- **Alternatives**: leave out only the bad shape. A glass without its drink is worse than no picture, and it would
  need rules for what is left.

## R5. Showing that nothing changed

- **Today**: every path, and every rim, size and place, is the same number in both apps (compared 2026-12-30).
- **Decision**: on each platform, draw all 154 pairs in light and dark before the change and after it, and compare
  the images. Keep neither: the comparison is a step of the pull request, not a test that stays.
- **Rationale**: the shared numbers are rounded to 4 decimals, far under a pixel. An image could still differ by a
  shade at an edge, so a difference of up to 2 in 255 in a channel counts as the same.
- **Alternatives**: a snapshot test. The constitution removed snapshot tests in 2.0.0.

## R6. An area of its own

- **Decision**: a new area spec, `drawings` (`DRW`).
- **Rationale**: the catalog format says which glasses and garnishes exist; how they are drawn is only in 021's
  records, which are not kept up to date. 024 adds rules about layers and places, and they go here too.
- **Consequence**: 024 planned CAT-071 and CAT-072 for those. They become DRW-011 and DRW-012, and this pull request
  corrects 024's plan, contract and tasks.
