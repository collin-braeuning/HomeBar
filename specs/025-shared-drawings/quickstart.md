# Quickstart: Checking the Drawings File

## Both pull requests

1. Before changing app code, draw all 154 pairs in light and dark from the all-pairs preview, on each platform, and
   keep the images outside the repository. Draw them again after, and compare: no channel differs by more than 2.
2. Render the screenshots. None differs from `docs/screenshots/`.
3. `make drawings` twice changes nothing the second time, and `make verify-drawings` passes.
4. In a copy of the repository, break the source in each way
   [the contract](./contracts/drawings-file.md#faults) lists, and edit one app's copy by hand. The check fails each
   time and names the problem.
5. Start each app with a broken `drawings.json`. The list and a recipe work, the drawing's space is empty, and the log
   has one *Drawings failed* line.
6. Scroll the recipe list from top to bottom on a phone. It is as smooth as on `main`.

## Pull request 2

1. Change the cherry's place on the rocks glass in the source and run `make drawings`. The Old Fashioned's cherry moves
   in both apps. Undo it.
2. Search both apps' code for hex colors and path data in `Glasses` and `Garnishes`. There are none.
