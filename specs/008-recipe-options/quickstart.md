# Quickstart: Checking Recipe Options (008)

How to see that the feature works once it is built. Each step names the requirement it checks.

## Automated (both platforms)

1. `make test`. Runs every gate, including the new ones:
   - `verify-catalog` (both catalog copies identical, now v3),
   - `verify-references` (reads v3 lines),
   - `verify-expectations` (fixtures, `pantry.md` and `recipe-preferences.md` rows),
   - `verify-match-coverage` (15 cases, `matchContractVersion` 2),
   - `verify-unit-coverage` (new: every unit case named in each platform's suite),
   - `verify-rule-coverage` (v3 fault rows),
   - `verify-copy` (008's `copy.md`),
   - `verify-screenshot-scenarios` (new scenarios).
2. `python3 scripts/convert-catalog-v3.py --check` (new, from task T005): renders every line of
   the v2 catalog and of the v3 catalog in ml and fails on any difference (SC-001).

## By hand, iOS (Mac) and Android (PC or emulator)

1. **Optional rim** (US1): mark tequila, triple sec and lime juice owned and nothing else. The
   Margarita is under *Ready to make*; its detail shows `Salt rim (Optional)`, not in your bar.
2. **Units** (US2): open the Daiquiri. It reads `60 ml`, `25 ml`, `20 ml`. Choose `oz`: `2 oz`,
   `¾ oz`, `¾ oz`. Choose `parts`: `3 parts`, `1½ parts`, `1 part`. The lime wheel line reads the
   same in all three. Open the Negroni: it shows `ml`. Back in the list, the
   Daiquiri's card reads in the unit you left it in and the Negroni's in `ml`.
3. **Unit remembered** (FR-012): leave the Daiquiri on `oz`, force-quit, reopen: Daiquiri `oz`,
   Negroni `ml`.
4. **Favorites** (US3): tap the heart on the Negroni row and on the Daiquiri detail. Turn on
   *Favorites*: only those two, each in its group. Unfavorite one with the filter on: it leaves
   the list (side by side: its detail closes). On a phone, unfavorite one from its detail: the
   detail stays open and the recipe is gone when you go back. Unfavorite both: *No favorites yet*.
5. **Favorites remembered, filter not** (FR-015, FR-016): favorite two recipes, turn the filter
   on, force-quit, reopen: both still favorites, filter off.
6. **Screen reader** (FR-013, FR-019, SC-006): with VoiceOver / TalkBack, the Daiquiri in oz reads
   "three quarters of an ounce"; a row heart reads "Add Negroni to favorites"; the filter reads
   its state.
7. **Store failure** (FR-023): on Android, a debug build pointed at an unopenable preferences file
   (the pantry tests' approach) still lists recipes, in ml, with no favorites, and logs once on
   "Recipe preferences store failed".

## Screenshots (merge gate 6)

`make ios-screenshots` (Mac) and `make android-screenshots` (PC) render the new scenarios
`recipe-detail-oz`, `recipe-detail-parts`, `recipe-list-favorites`,
`recipe-list-favorites-empty`, and the re-rendered list and detail scenarios. Copy into
`docs/screenshots/` with `make screenshots-copy`.
