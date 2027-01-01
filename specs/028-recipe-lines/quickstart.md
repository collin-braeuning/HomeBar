# Quickstart: Checking 028

## Automatic

- `make verify-catalog verify-conversion verify-references verify-match-coverage verify-unit-coverage verify-rule-coverage`
- Both platforms' test suites, which run the shared fixtures and load the shipped catalog: 105 drinks, 136 ingredients,
  none skipped, 55 lines with a choice, 4 with water or ice, 21 with a brand.
- Set `MAX_ALTERNATIVES` to 0: `verify-references` fails, names the lines, and says the apps' numbers differ. Set it back.

## By hand, on both platforms

1. **Update over the current app** with a few ingredients marked, a favorite, and oz chosen. All are kept (SC-006).
2. **A small bar**: mark Dark rum, Campari, Pineapple juice, Lime juice and Simple syrup. The Jungle Bird is ready. On its recipe screen the
   lines read "Blackstrap rum or Dark rum" and "Demerara syrup or Simple syrup", both marked as owned.
3. **A near miss**: unmark Dark rum. Its card says "Needs Blackstrap rum".
4. **Worth buying next**: no two suggestions finish exactly the same drinks.
5. **Water**: open the Canchanchara at quantity 3: "150 ml Water", owned. Switch to oz and parts. Open the Zombie:
   "510 g Cracked ice" in all three units.
6. **My Ingredients**: search "water" and "ice". Water and Cracked ice aren't there. The count says 134.
7. **A brand**: the Dark 'n' Stormy shows "Goslings suggested" under the dark rum. Its card doesn't.
8. **VoiceOver and TalkBack** on the same three recipes, and the largest text size on the IBA Tiki.
