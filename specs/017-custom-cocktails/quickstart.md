# Quickstart: Checking Custom Cocktails (017)

How to see that each part works once it is built. Each step names what it checks.

## Automated (both platforms)

1. `make test`. Runs every gate, including the new and extended ones:
   - `verify-body-coverage` (new): every case in `fixtures/user-recipes/body-cases.json` has a test
     on both platforms (FR-004, SC-003);
   - `verify-draft-coverage` (new): every case in `fixtures/authoring/draft-cases.json` (FR-013);
   - `verify-unit-coverage`: now also `fixtures/authoring/amount-cases.json` (FR-010);
   - `verify-expectations`: `user-recipes-store.md` rows S1–S14 (S15–S22 from Part 3);
   - `verify-copy`: 017's `copy.md`;
   - `verify-screenshot-scenarios`: the new keys, screen and scenarios;
   - `ios-test`, `ios-test-turkish` (amount entry with a decimal comma), `android-test`.
2. `python3 -I scripts/check-picker-prefixes.py`: every ingredient is found with at most four
   typed characters (SC-001).
3. `make lint`.

## By hand, Part 1 (iOS on the Mac, Android on the PC or emulator)

1. **Create** (US1): with gin, Campari and sweet vermouth marked owned, tap New cocktail. Name it,
   add Campari by typing `camp`, 30 ml; sweet vermouth by typing `verm`, 1 oz; gin, `1,5` oz
   (decimal comma). Steps: two lines. Save. Its recipe screen opens with `Yours` and
   `Source: Your recipe`; in the list it is under Ready to make with the `Yours` label.
2. **Units** (FR-019): switch the recipe screen to ml: `30 ml`, `30 ml`, `45 ml`. To parts:
   `1 part`, `1 part`, `1½ parts`.
3. **Validation** (FR-013): New cocktail, Save straight away: `Give your cocktail a name.` and
   `Add at least one ingredient.` beside their fields, the first announced. Type `0.3` oz:
   `Use quarter ounces, like 0.75 or 1.5.`
4. **Picker empty** (US1 scenario 3): type `yuzu`: the empty copy shows.
5. **Yours filter** (FR-018): turn on `Yours`: only custom cocktails; with favorites on as well,
   only favorite custom cocktails; with none, `You haven't made any cocktails yet.`
6. **Survives a restart** (SC-002): force-quit and reopen: everything is as saved.
7. **Discard** (FR-026): start a new cocktail, type a name, Cancel / back: `Discard changes?`.
8. **Offline** (SC-007): airplane mode on; every step above still works.
9. **Screen reader** (SC-005): steps 1 and 3 with VoiceOver / TalkBack only.

## By hand, Part 2

1. **Edit** (US2): open the cocktail, Edit: the vermouth line shows `1` oz and the Campari `30` ml,
   as typed. Move gin up twice; change Campari to 25; Save. The recipe screen shows gin first.
   Favorite it before editing: still a favorite after.
2. **No-op save** (FR-023): Edit, Save without changes: nothing changes (a store test asserts no
   write).
3. **Delete** (FR-027): Edit, Delete cocktail, confirm: gone from the list, the recipe screen is
   closed, still gone after a restart. Cancel instead: nothing changes.

## By hand, Part 3

1. **Photo** (US3): Edit, Add photo (no permission prompt), pick one, Save: it shows at the top of
   the recipe screen, not on the card. Restart: still there. Replace it, then Remove it.
2. **Bad photo** (FR-031): pick a file that isn't an image (Android: a document provider's
   non-image file where the picker allows it): `That photo couldn't be used. Try another.`

## Layout

Check the scenario screenshots at compact and expanded sizes on both platforms, and the editor on
a folded-open iPhone Duo and Android foldable emulator: one column, centred, never under the hinge.
