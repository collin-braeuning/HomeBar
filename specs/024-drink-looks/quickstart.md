# Quickstart: Checking Ice and Garnishes

Run each part with its pull request. The apps' tests run on the machine for that platform; `make verify-*` runs
anywhere.

## Every pull request that changes the format

1. `make verify-catalog verify-conversion verify-references verify-expectations verify-rule-coverage` passes.
2. In a copy of the repository, break `looks.json` in each way [look.md](./contracts/look.md#faults) lists. The
   converter fails each time and names the drink.
3. Both apps load all 105 drinks with none skipped, and refuse a document in the format before.
4. Install over the app from `main`. Marks, a favorite and the unit are kept (FR-018).

## Pull request 1: ice

1. Look at the sheet of 11 glasses by 4 kinds of ice, in light and dark, on both platforms. Each kind reads as what
   it is, and the flute has its bubbles in all four.
2. Open Irish Coffee, Bramble, Spritz and IBA Tiki. They have no ice, crushed ice, cubes and crushed ice.
3. The drinks the spec's [The ice](./spec.md#the-ice) doesn't name are the same as before.

## Pull request 2: a list of garnishes

1. Every screenshot is the same as before. An image that differs is a bug.
2. Both apps pass every case in `garnish-cases.json`.
3. Look at a grapefruit peel, a grapefruit slice and the passion fruit half on the sheet of garnishes.

## Pull request 3: garnishes and where they sit

1. Compare each of the 26 drinks in [The garnishes](./spec.md#the-garnishes) with its row.
2. Compare the pineapple, the IBA Tiki and the passion fruit half with the mockups in [design](./design/).
3. The Negroni's and the Tipperary's slices sit at the glass's edge, as the Moscow Mule's does, and are partly hidden.
4. The Bloody Mary is in a highball with no ice, and its celery stands on the bottom.
5. No slice is cut off on a card or in a header: check the Jungle Bird and the Negroni on a phone, on an iPad's wide
   header and on the iPhone Duo.
6. Collin looks at the sheet of glasses and garnishes in light and dark.

## Pull request 4: Android's heart and header

1. On a phone, a favorite's heart on a card is filled in the drink's color with nothing behind it, in light and dark.
   TalkBack reads the same words as before.
2. The recipe header ends in a straight edge with the status pill across it. On a tablet, the panel's corners are
   still round.
