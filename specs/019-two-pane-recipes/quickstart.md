# Quickstart: Checking the Recipe List Beside a Recipe (019)

What to expect in each case is in [spec.md](./spec.md); the state rules are in
[data-model.md](./data-model.md).

## Automated

| Command | Where | Expect |
|---|---|---|
| `make verify-copy` | anywhere | Passes with nothing listed as not yet met |
| `make test` halves: `make ios-test`, `make android-test` | Mac, PC | Pass, with a test for every row of the transitions table on both platforms |
| `make lint` | anywhere with the tools | Passes |

## By hand

1. **Wide window** (iPad in portrait and landscape; Android at 1333 dp): the prompt shows first. Select
   two recipes in turn; the list doesn't move and the card is marked. A
   recipe pane under 600 wide shows one column, even in a wider window.
2. **600 dp Android window**: both panes show and nothing is clipped, at the default and largest text sizes.
3. **iPhone Duo**: select a recipe, set the quantity to 2, then close, partly open and flatten. The recipe
   and quantity stay. Partly open, compare both pane frames with the reported hinge, allowing one pixel.
4. **Android foldable emulator**, half open: the same, then end the process in the background and return.
   The recipe is still selected at a quantity of 1.
5. **Filter**: with two panes and a recipe that isn't a favorite, turn the filter on. The prompt returns.
6. **VoiceOver and TalkBack**: selecting a card moves to the recipe's name. Folding and returning from
   Ingredients don't. The selected card says it is selected, and the whole list is reached before the
   recipe. With the filter on, unfavorite the open recipe: focus moves to the prompt.
7. **Loading, empty and error** with an active hinge: the message is on one side, scrollable at the
   largest text size.
8. **Android back**: with two panes it doesn't clear the recipe; with one it returns to the list.
9. **FR-017**: look for any state where an active hinge crosses the recipe. Record the answer in
   [decisions.md](./decisions.md).

## Screenshots

Retake every expanded recipe image on both platforms and the six iPhone Duo recipe captures
(`make ios-screenshots-duo`). Compact recipe images must come out unchanged.
