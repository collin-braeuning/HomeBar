# Feature Specification: Choices, Water and Ice, and Brands on a Recipe Line

**Feature Branch**: `299-recipe-lines-spec`

**Created**: 2026-12-31

**Status**: Built

**Input**: Issues #96, #164 and #256, grouped under #298: finish what a drink stores before people can save their
own (#64), so that saved drinks don't need migrating. Decided by Collin, 2026-12-31.

## Clarifications

### Session 2026-12-31

- Q: Should swaps that the IBA doesn't offer count, such as dark rum for the Jungle Bird's blackstrap rum? → A: Yes,
  as equal choices with no note (Collin). Most people own a few common bottles and want to see what they can make. The
  recipe's own ingredient comes first on the line, so someone who wants the specialty bottle still sees it.
- Q: Only those three swaps, or every drink that asks for a specialty bottle? → A: Every one in the wider list (Collin).
- Q: How many alternatives can a line have? → A: Up to two for now, and easy to change later (Collin).
- Q: What does an app do with a line that has more? → A: It keeps the first two, records an error in the log and loads
  the drink as normal, so a person's own drink can't make the recipe screen unreadable (Collin, on review).
- Q: Do HomeBar's swaps apply to every drink? → A: No, only to the built-in ones. A swap isn't right for every drink, so
  whoever creates a drink decides (Collin, on review).

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [catalog-format](../areas/catalog-format.md) | CAT-007, CAT-012, CAT-018, CAT-025 to CAT-027, CAT-040, CAT-041, CAT-046, CAT-049, CAT-055, CAT-056 | CAT-005 and CAT-006 (the format version), CAT-028 (an ingredient can be always owned), CAT-034 and CAT-035 (a line's keys), CAT-037 and CAT-038 (grams), CAT-045 (the counts), CAT-048 (water is no longer dropped), CAT-050 (a choice is on the line too), CAT-051 (the `updatedAt` value), CAT-052 and CAT-053 (what the data files hold, and how they are read), CAT-057 (the checks), CAT-060 (its four exceptions go), CAT-071 (always-owned ingredients have no color) | A line's other choices; a brand |
| [matching](../areas/matching.md) | MAT-001 to MAT-004, MAT-007, MAT-008, MAT-010 to MAT-012, MAT-016 to MAT-018, MAT-021, MAT-024 to MAT-027, MAT-029 | MAT-005 (choices), MAT-006 (measured water and ice are listed), MAT-009, MAT-013 to MAT-015, MAT-019, MAT-020, MAT-022, MAT-023 and MAT-030's version (what "missing" holds), MAT-028 (the fixture's shape) | Always-owned ingredients |
| [units](../areas/units.md) | UNT-003 to UNT-010, UNT-015, UNT-017, UNT-025 | UNT-002, UNT-011, UNT-012, UNT-014 and UNT-020 (grams), UNT-021 to UNT-023 (a line with choices) | none |
| [recipes](../areas/recipes.md) | REC-008, REC-010, REC-012, REC-033, REC-036, REC-037, REC-044, REC-046, REC-084 | REC-011 (two bottles can finish one drink), REC-018 (a card shows no brand, and only a line's own ingredient), REC-019 and REC-020 (cards name each line and need by its own or first ingredient), REC-034 and REC-035 (choices and brands) | none |
| [pantry](../areas/pantry.md) | PAN-005, PAN-017, PAN-048 | PAN-001, PAN-031 and PAN-035 (always-owned ingredients are left out), PAN-049 and PAN-059 (a mark for one isn't an orphan) | none |

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Either bottle will do (Priority: P1)

A person who owns rye but no bourbon sees the Old Fashioned as ready, because its recipe accepts either.

**Before:** the Old Fashioned lists Bourbon, and only its steps mention rye. Someone with rye is told they need
one more ingredient.

**After:** the line reads "45 ml Bourbon or Rye whiskey", and owning either one is enough.

**Why this priority**: Today the app gives a wrong answer about what someone can make.

**Independent Test**: Mark everything for the Old Cuban except Champagne, plus Prosecco. It is in "Ready to make".

**Acceptance Scenarios**:

1. **Given** every other required ingredient of a drink in the [choices table](#lines-with-a-choice) is owned,
   **When** any one of the line's choices is owned, **Then** the drink is ready and its line is marked as owned.
2. **Given** the same drink with neither choice owned, **Then** it is one ingredient away, not two, and its card says
   "Needs Bourbon".
3. **Given** drinks that are missing only the same choice, **Then** "Worth buying next" suggests one of its bottles,
   not both, and counts all of those drinks for it.
4. **Given** the recipe is open, **Then** the line shows every choice, on screen and to VoiceOver and TalkBack.

---

### User Story 2 - Water and ice are measured like everything else (Priority: P2)

A person making three Canchancharas sees "150 ml Water" in the ingredients, instead of working it out from
"50 ml of water per drink" in a step.

**Why this priority**: It fixes amounts that ignore the quantity, in four drinks. Nothing is wrong about what
can be made today.

**Independent Test**: Open the four drinks in the [water and ice table](#measured-water-and-ice), set the quantity to
3, and compare. Then search for "water" on My Ingredients: only Soda water and Orange flower water show.

**Acceptance Scenarios**:

1. **Given** one of the four drinks at any quantity, **Then** its water or ice line shows the amount for that
   quantity, and its step names the water or ice without an amount.
2. **Given** a person with an empty bar, **Then** water and ice are never missing, never worth buying next, and never
   change a drink's group.
3. **Given** My Ingredients with any search or filter, **Then** Water and Cracked ice are not listed or counted.
4. **Given** a person who has marked nothing, **Then** the empty-bar messages still show.

---

### User Story 3 - Which bottle the recipe had in mind (Priority: P3)

A person making a Dark 'n' Stormy sees "Goslings suggested" with the dark rum, and that any dark rum still counts.

**Why this priority**: It is extra information. Nothing depends on it.

**Independent Test**: Open the drinks in the [brands table](#brands) and compare their lines. The groups and
"Worth buying next" are the same as without brands.

**Acceptance Scenarios**:

1. **Given** a line in the brands table, **When** its recipe is open, **Then** the brand shows with the line as
   "<brand> suggested", and assistive technology reads it as part of that line.
2. **Given** the recipe list, **Then** no card shows or speaks a brand.
3. **Given** any owned ingredients, **Then** a brand changes no group, near miss or suggestion.

### Edge Cases

- **Two missing, one of them a choice**: the near-miss text names each by its first choice:
  "Needs Bourbon and Campari".
- **A drink needs Bourbon on one line and accepts Bourbon or Rye whiskey on another**: Bourbon settles both, so only
  Bourbon is missing.
- **An optional line with a choice**: owning any one of them counts as having it. It never blocks the drink.
- **Both choices owned**: the line is owned, and says nothing about which to use.
- **A choice the catalog doesn't contain, or the same ingredient twice on one line**: the recipe is skipped and
  reported, as for any bad line.
- **A line with more than two alternatives**: the drink loads with the first two, and the log says so. A mistake in a
  later one doesn't matter, because it isn't read.
- **A recipe that needs only water or ice**: it is ready for everyone.
- **A saved mark for an always-owned ingredient**: it changes nothing, isn't shown and isn't deleted.
- **Two missing, both choices**: "Needs Cognac and Cointreau".
- **Largest text size**: a line with choices and a brand wraps. Nothing is cut off.

## Requirements *(mandatory)*

### Functional Requirements

**Choices**

- **FR-001**: A recipe line MUST be able to accept more than one ingredient, in a stated order, starting with the one
  the source asks for. All of a line's choices share its measure, its preparation and whether it is optional.
- **FR-002**: Owning any one of a line's choices MUST satisfy the line. The drink is then ready like any other, with
  no note about which was used.
- **FR-003**: Choices belong to one line of one recipe. A swap works one way: Vodka counts in the Cosmopolitan,
  which asks for Vodka citron, and Vodka citron MUST NOT count in the Moscow Mule, which asks for Vodka.
- **FR-004**: A missing choice MUST count as one missing ingredient. When owning what settles one missing line always
  settles another, only the first is counted.
- **FR-005**: A line's text MUST name every choice in order, joined by "or" (`45 ml Bourbon or Rye whiskey`;
  `A, B or C` for three), on the recipe screen, shown and spoken. A card MUST name only the first.
- **FR-006**: Near-miss text MUST name only the first choice of each missing line.
- **FR-007**: "Worth buying next" MUST count a drink for each bottle that would finish it, but MUST leave out a
  bottle that finishes no drink beyond those of one bottle already suggested. Brandy and Cognac never take two places
  for the same drinks. The limit of three suggestions and how they are ordered stay as they are.
- **FR-008**: The order of near misses MUST count another drink as unlocked when buying what this drink misses,
  whichever choice is bought, also settles everything the other one misses.
- **FR-009**: The lines in the [choices table](#lines-with-a-choice) MUST accept the ingredients it lists, and no other
  shipped line has a choice. A choice is either one the IBA offers or HomeBar's own swap for a more common bottle.
  HomeBar's swaps cover only the built-in drinks. The app MUST NOT add them to a person's own drink: whoever creates a
  drink decides what it accepts (#64).
- **FR-025**: Demerara syrup and Peach brandy MUST become ingredients of their own, listed on My Ingredients like any
  other.

- **FR-026**: A line MUST have at most two alternatives beside its first ingredient. Both apps MUST enforce this when
  they read a drink: they keep the first two, ignore the rest, record an error once for that line, and load the drink as
  normal. The person sees no message. A built-in line with more than two MUST fail the catalog checks.
- **FR-027**: The limit MUST be one named number in each app, the same in both and in the catalog checks, and a check
  MUST fail when they differ. Changing it needs no new catalog format. The custom cocktail editor (#64) uses the same
  number.

**Water and ice**

- **FR-010**: The catalog MUST be able to mark an ingredient as always owned. Water and Cracked ice are the only two.
- **FR-011**: An always-owned ingredient MUST satisfy its line for everyone, and never be missing or suggested.
- **FR-012**: Always-owned ingredients MUST be left out of My Ingredients, its search, filters and counts. They are
  never saved as the person's own, and never stop a message about an empty bar.
- **FR-013**: On the recipe screen their lines MUST carry the same owned mark and words as any owned ingredient.
- **FR-014**: A line MUST be able to hold a whole number of grams. Grams multiply with the quantity, and read the same
  in ml, oz and parts, because "6 oz" of ice could be read as fluid ounces.
- **FR-015**: Water in ml MUST convert to oz and parts like any other volume.
- **FR-016**: The four drinks in the [water and ice table](#measured-water-and-ice) MUST have the lines and steps it
  gives. Water or ice that a recipe doesn't measure stays in the step only.

**Brands**

- **FR-017**: A line MUST be able to name one brand for each ingredient it accepts.
- **FR-018**: The recipe screen MUST show a brand with its line as "<brand> suggested", less prominent than the
  ingredient, and assistive technology MUST read it right after the line's text. Cards show and speak no brand.
- **FR-019**: A brand MUST NOT change matching, near misses, suggestions or their order.
- **FR-020**: The lines in the [brands table](#brands) MUST carry the brand it gives, and no other shipped line has
  one. An ingredient that is itself a brand, such as Campari, doesn't repeat it.

**All three**

- **FR-021**: The catalog format MUST change version once for all of this.
- **FR-022**: Existing ingredient and recipe ids MUST stay the same, and an update MUST keep every owned mark,
  favorite and chosen unit.
- **FR-023**: Both apps MUST give the same groups, order, text and spoken text, proven by the shared fixtures.
- **FR-024**: Drinks in none of the tables below MUST read as they do today.

### Lines with a choice

73 lines in 56 drinks. Each keeps its measure and preparation.

**The IBA's own choices.** Their steps already name the second one, as in "pour in the bourbon (or rye)", and stay as
they are.

| Drink | Line today | Line after |
|---|---|---|
| Boulevardier | 45 ml Bourbon | 45 ml Bourbon or Rye whiskey |
| New York Sour | 60 ml Rye whiskey | 60 ml Rye whiskey or Bourbon |
| Old Cuban | 60 ml Champagne | 60 ml Champagne or Prosecco |
| Old Fashioned | 45 ml Bourbon | 45 ml Bourbon or Rye whiskey |
| Suffering Bastard | 30 ml Cognac | 30 ml Cognac or Brandy |

**HomeBar's swaps.** Their steps name only what the recipe asks for, because the line already gives the choice.

| The recipe asks for | Also accepts | Drinks |
|---|---|---|
| Bourbon | Rye whiskey | Mint Julep, Paper Plane, Whiskey Sour |
| Rye whiskey | Bourbon | Manhattan, Remember the Maine, Trinidad Sour, Vieux Carré |
| Cognac | Brandy | Alexander, Between the Sheets, Champagne Cocktail, French Connection, Horse's Neck, Sazerac, Sidecar, Stinger, Vieux Carré |
| Brandy | Cognac | Brandy Crusta, Porto Flip |
| Cointreau | Triple sec | Corpse Reviver #2, Cosmopolitan, Long Island Iced Tea, Singapore Sling |
| Triple sec | Cointreau | Between the Sheets, Golden Dream, Lemon Drop Martini, Margarita, Sidecar, White Lady, Yellow Bird |
| Gold rum | Aged rum | Barracuda, Zombie |
| Aged rum | Gold rum | Old Cuban, Three Dots and a Dash |
| Champagne | Prosecco | Champagne Cocktail, French 75, Passion Fruit Martini |
| Jamaican rum | Dark rum | Don's Special Daiquiri, Mai Tai, Planter's Punch |
| Demerara rum | Dark rum | Zombie |
| Blackstrap rum | Dark rum | Jungle Bird |
| Cuban aguardiente | White rum | Canchanchara |
| Old Tom gin | Gin | Casino, Tuxedo |
| Tequila reposado | Tequila blanco | Tommy's Margarita |
| Simple syrup | Demerara syrup | Bramble, Brandy Crusta, Espresso Martini, French 75, Gin Basil Smash, Gin Fizz, Illegal, John Collins, Long Island Iced Tea, Mai Tai, New York Sour, Old Cuban, Pisco Punch, Pisco Sour, Ramos Fizz, Russian Spring Punch, Southside, Whiskey Sour |
| Vodka citron | Vodka | Cosmopolitan, Lemon Drop Martini |
| Pernod | Absinthe | Zombie |
| Demerara syrup (today Simple syrup) | Simple syrup | Jungle Bird |
| Peach brandy (today Peach schnapps) | Peach schnapps | Missionary's Downfall |

Two drinks' steps change, because their line's first ingredient does:

- **Jungle Bird**: "Shake the blackstrap rum, Campari, pineapple juice, lime juice and Demerara syrup with ice." Its
  first step, which suggests making the simple syrup with Demerara sugar, goes.
- **Missionary's Downfall**: "Put the white rum, peach brandy, lime juice, honey syrup, mint leaves and pineapple
  chunks in a blender."

A swap is a common bottle of the same kind. A bottle that gives a drink its flavor has none: mezcal, Islay Scotch,
Campari, vanilla vodka and the Chartreuses, for example.

### Measured water and ice

| Drink | New line | At quantity 3 | Step today | Step after |
|---|---|---|---|---|
| Canchanchara | 50 ml Water | 150 ml Water | Stir the honey with 50 ml of water per drink and the lime juice. | Stir the honey with the water and the lime juice. |
| Mint Julep | 2 teaspoons Water | 6 teaspoons Water | In a steel julep cup, gently muddle the mint sprigs with the powdered sugar and 2 teaspoons of water per drink. | In a steel julep cup, gently muddle the mint sprigs with the powdered sugar and water. |
| Old Fashioned | 2 dashes Water | 6 dashes Water | Add a splash of water and muddle until the sugar dissolves. | Add the water and muddle until the sugar dissolves. |
| Zombie | 170 g Cracked ice | 510 g Cracked ice | Add about 170 g of cracked ice per drink and pulse for a few seconds. | Add the cracked ice and pulse for a few seconds. |

The Planter's Punch ("water or ice to dilute to taste") and Tommy's Margarita (a ratio for its syrup) don't measure
their water, so they stay as they are.

### Brands

21 lines in 18 drinks. The names are the IBA's, spelled as the brand spells them.

| Drink | Ingredient | Brand |
|---|---|---|
| Aviation, Brandy Crusta, Casino, Hemingway Special, IBA Tiki, Illegal, Last Word, Mary Pickford, Tuxedo | Maraschino liqueur | Luxardo |
| Cuba Libre | Cola | Coca-Cola |
| Dark 'n' Stormy | Dark rum | Goslings |
| Espresso Martini | Coffee liqueur | Kahlúa |
| IBA Tiki | White rum | Havana Club Profundo |
| IBA Tiki | Dark rum | Havana Club Smoky |
| IBA Tiki | Hazelnut liqueur | Frangelico |
| Moscow Mule | Vodka | Smirnoff |
| Penicillin | Islay Scotch | Lagavulin 16 |
| Rabo de Galo | Sweet vermouth | Cinzano Rosso |
| Remember the Maine | Cherry liqueur | Luxardo |
| Spicy Fifty | Honey (syrup) | Monin |
| Three Dots and a Dash | Allspice dram | St. Elizabeth |

### Key Entities

- **Recipe line**: a measure, a preparation and whether it is optional, with one or more accepted ingredients in
  order. Each accepted ingredient can name a brand.
- **Ingredient**: as today, and can be marked as always owned.
- **Missing ingredient**: what a drink still needs: one ingredient, or a choice of several where any one will do.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: For each of the 73 lines with a choice, in 56 drinks, owning either one gives the same group.
- **SC-002**: No step in the catalog gives an amount of water or ice "per drink", and all 4 drinks show the right
  amount at quantities 1 to 4.
- **SC-003**: Someone with an empty bar sees no water or ice as missing or on My Ingredients, which lists 134
  ingredients: today's 132, Demerara syrup and Peach brandy.
- **SC-004**: All 21 brand lines show their brand, and removing every brand changes no match result.
- **SC-005**: Both apps pass every shared fixture case, and load all 105 drinks with none skipped.
- **SC-006**: After updating over the current app, every owned mark, favorite and chosen unit is still there.

## Assumptions

- **Following the tickets' suggestions**: choices belong to a recipe line (#96), a drink made with either choice is
  simply ready (#96), near misses and cards name only the line's own ingredient (Collin, on review), grams don't convert (#164), water
  and ice carry the normal owned mark (#164), and brands show only on the recipe screen (#256).
- **"Cracked ice", not "Ice"**: it is what the Zombie measures, and a preparation would read "170 g Ice cracked".
- **The Old Fashioned's water is 2 dashes**: the IBA says "few dashes", and the catalog already reads "few" as 2.
- **What counts as a brand**: a maker's or product's name. A style or a place, such as London Dry gin or Jamaican
  rum, doesn't.
- **Water and Cracked ice need no color**: a color is only seen in places they never appear.
- **Not included**: people defining their own swaps, a setting that prefers one choice, and what the custom cocktail
  editor offers. #158 decides whether people can add choices and brands to their own drinks; the format allows both.
