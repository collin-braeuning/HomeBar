# Feature Specification: The 15 IBA Drinks HomeBar Doesn't Have

**Feature Branch**: `211-iba-2026-drinks`

**Created**: 2026-12-28

**Status**: Draft

**Input**: Issue #211: the IBA's site lists 102 drinks, and 15 of them aren't in HomeBar.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [catalog-format](../areas/catalog-format.md) | CAT-034 to CAT-040, CAT-047, CAT-055, CAT-056, CAT-060 to CAT-063, CAT-065 | CAT-045 (90 recipes and 119 ingredients become 105 and 132), CAT-046 (two editions), CAT-048, CAT-052 and CAT-053 (lines also come from the IBA's site), CAT-049 (the ids of the 15), CAT-050 (the 15 are compared with the site's text), CAT-051 (the shared `updatedAt`), CAT-054 (what the notice covers), CAT-057 (one source may have several editions) | none |
| [recipes](../areas/recipes.md) | REC-018, REC-034 to REC-037, REC-056 | none | none |
| [matching](../areas/matching.md) | none | MAT-026 (its 16 ms is for the median match), measured again on 105 recipes | none |
| [units](../areas/units.md) | Every measure the 15 use, and UNT-023 and UNT-031 as #263 writes them | UNT-023's list of the shipped counts of 1 gains one | none |

The catalog format stays at version 6. No app string changes, and no screen changes except for what the
catalog puts on it.

## Clarifications

### Session 2026-12-28

- Q: Where do the 15 come from? → A: The IBA's site (Collin).
- Q: What edition do they show? → A: `2026`, the year they were read, because the site shows none. The 90
  keep `2023` (Collin).
- Q: Do Barracuda, Golden Dream and Yellow Bird stay, though the IBA dropped them? → A: Yes (Collin).
- Q: What is the Porn Star Martini called? → A: `Passion Fruit Martini` (Collin).
- Q: Are ingredients brands or general types? → A: General types. #256 shows the brands later (Collin).
- Q: Which types are IBA Tiki's rums? → A: Profundo is White rum and Smoky is Dark rum (Collin).
- Q: How are a missing unit and "on the side" handled? → A: The unit is ml where that is clear, and "on the
  side" goes in the steps (Collin).
- Q: Is Blackstrap rum its own ingredient? → A: Yes. #96 looks later at whether Dark rum can stand in for it
  (Collin).
- Q: What is the Jungle Bird's Demerara sugar syrup? → A: Simple syrup, and the steps suggest making it with
  Demerara sugar. #96 looks at it later (Collin).
- Q: What is Missionary's Downfall's Peach Brandy? → A: Peach schnapps. #96 looks at it later (Collin).

### Session 2026-12-29

- Q: A build check fails when one source has two editions. Does it go? → A: Yes, that part of it (Collin).
- Q: How do the Three Dots and a Dash's three cherries read? → A: `3 Cocktail cherries`. The plural rule changes
  first, in a spec and pull request of its own, #263 (Collin).
- Q: Is MAT-026's 16 ms for the median match or the worst one? → A: The median (Collin).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Find and make the new drinks (Priority: P1)

A person looks for a Jungle Bird or a Gin Basil Smash, finds it in the recipe list, and opens it to see what
goes in and how to make it, as they can for any other drink.

**Why this priority**: It is the feature. The other stories depend on it.

**Independent Test**: Open each of the 15 from the recipe list and compare it with the tables below.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** it loads, **Then** it holds 105 drinks, with each of the 15 in
   the group and place the match engine gives it.
2. **Given** one of the 15, **When** it is opened, **Then** it shows a descriptor, its ingredient lines, its
   steps and its own drawing, and never the default look.
3. **Given** one of the 15, **When** its source line is read, **Then** it says `Source: IBA Official Cocktails
   (2026)`. The other 90 still say `(2023)`.

---

### User Story 2 - See what the bar can make (Priority: P2)

A person who has marked their bottles sees the new drinks they can already make, without marking anything
again.

**Why this priority**: Matching is why the lines use general ingredients.

**Independent Test**: Mark Campari and Orange juice only. The Garibaldi is ready.

**Acceptance Scenarios**:

1. **Given** Campari and Orange juice are owned, **Then** the Garibaldi is in the group that can be made now.
2. **Given** Cachaça and Sweet vermouth are owned, **Then** the Rabo de Galo is missing one ingredient, Cynar.
3. **Given** marks, favorites and a unit saved before the update, **When** the app updates, **Then** all of
   them are kept.

---

### User Story 3 - Mark the new ingredients (Priority: P3)

A person with a bottle of Cynar or a jar of cloves finds it in the ingredient list and marks it.

**Why this priority**: Without it, some of the 15 could never become ready.

**Independent Test**: Search the ingredient list for each new ingredient and mark it.

**Acceptance Scenarios**:

1. **Given** the ingredient list, **When** a person searches `passion`, **Then** all four passion fruit
   ingredients are found.
2. **Given** a new ingredient, **Then** it is in the category this spec gives it.

### Edge Cases

- **A half wheel**: counts are whole numbers (CAT-038), so the Sherry Cobbler's half wheels of orange and
  lemon have no amount, and `half wheel` is their preparation.
- **A range**: Missionary's Downfall asks for 3 to 4 chunks of pineapple. It becomes 3, as CAT-048 says.
- **A garnish that is also an ingredient**: Missionary's Downfall has mint and pineapple in the drink and on
  top. Each garnish is an optional line of its own, as the format allows.
- **Two lines run together on the site**: the Three Dots and a Dash's `7.5 ml Allspice Saint Elizabeth15 ml
  Fresh Lime Juice` is two lines.

## Requirements *(mandatory)*

### Functional Requirements

**The drinks**

- **FR-001**: The catalog MUST hold the 90 drinks it has and these 15, 105 in all: Cardinale, Chartreuse
  Swizzle, Don's Special Daiquiri, Garibaldi, Gin Basil Smash, Grand Margarita, IBA Tiki, Jungle Bird,
  Missionary's Downfall, Passion Fruit Martini, Pisco Punch, Rabo de Galo, Remember the Maine, Sherry Cobbler
  and Three Dots and a Dash.
- **FR-002**: Nothing about the 90 may change, except their shared `updatedAt` (CAT-051).
- **FR-003**: Each of the 15 MUST have the lines in [The lines](#the-lines), in that order, followed by its
  garnish lines.
- **FR-004**: Each of the 15 MUST have a descriptor and steps written for HomeBar, which meet CAT-050 against
  the IBA's method and garnish text, and CAT-060.
- **FR-005**: Each of the 15 MUST have a look from the existing glasses and garnishes (CAT-062). Its glass is
  the one its steps name, or the nearest.
- **FR-006**: Each of the 15 MUST carry the source `IBA Official Cocktails`, edition `2026`, with the same
  link as the 90.

**The ingredients**

- **FR-007**: A line MUST use a general ingredient the catalog already has when it is the same thing under
  another name or a brand of it. A bottle bought separately is an ingredient of its own (010, A6 and A25).
- **FR-008**: The catalog MUST gain the ingredients in [New ingredients](#new-ingredients) and no others. The
  119 it has keep their names, categories and ids.

**The record**

- **FR-009**: The repository MUST record, for each of the 15, the address of its page, the date it was read and
  the IBA's own ingredient wording, brands included, so that #256 can use it. It MUST NOT hold the IBA's
  method, garnish or descriptive text.
- **FR-010**: The build checks MUST cover the 15 as they cover the 90: a missing look, text, source or mapping
  fails, and the shipped catalog is still generated from the committed files with no network.
- **FR-011**: The project's credits MUST say that 90 drinks come from the 2023 dataset, which its MIT notice
  covers, and 15 from the IBA's site.

### The lines

Amounts are the IBA's. A line in *italics* is an ingredient the catalog doesn't have.

| Drink | Lines | Garnish, all optional |
|---|---|---|
| Cardinale | Gin 40 ml, Dry vermouth 20 ml, Campari 10 ml | Lemon zest |
| Chartreuse Swizzle | Green Chartreuse 45 ml, Pineapple juice 30 ml, Lime juice 22.5 ml, Falernum 15 ml | Mint leaves, Nutmeg |
| Don's Special Daiquiri | Jamaican rum 30 ml, White rum 15 ml, *Passion fruit syrup* 15 ml, Lime juice 15 ml, Honey syrup 15 ml | *Passion fruit* half |
| Garibaldi | Campari 45 ml, Orange juice 120 ml | Orange wedge |
| Gin Basil Smash | Gin 60 ml, Lemon juice 22.5 ml, Simple syrup 22.5 ml, *Basil* 10 leaves | None |
| Grand Margarita | Tequila blanco 45 ml, Grand Marnier 30 ml, Lime juice 15 ml | Salt rim, Lime slice |
| IBA Tiki | White rum 30 ml, Dark rum 30 ml, Amaretto 15 ml, *Hazelnut liqueur* 5 ml, Maraschino liqueur 5 drops, *Passion fruit purée* 30 ml, Pineapple juice 90 ml, Lime juice 30 ml, Fresh ginger 1 slice | Orange slice, Lime slice, Pineapple slice |
| Jungle Bird | *Blackstrap rum* 45 ml, Campari 22.5 ml, Pineapple juice 45 ml, Lime juice 15 ml, Simple syrup 15 ml | Pineapple wedge |
| Missionary's Downfall | White rum 30 ml, Peach schnapps 15 ml, Lime juice 15 ml, Honey syrup 30 ml, Mint 10 leaves, Pineapple 3 chunks | Mint sprig, Pineapple slice |
| Passion Fruit Martini | Vanilla vodka 50 ml, *Passion fruit liqueur* 20 ml, *Passion fruit purée* 50 ml, *Vanilla sugar* 2 barspoons, Champagne 50 ml (on the side) | *Passion fruit* half |
| Pisco Punch | Pisco 60 ml, Pineapple juice 22.5 ml, Simple syrup 15 ml, Lemon juice 15 ml, Dry white wine 30 ml, *Cloves* 3 | None |
| Rabo de Galo | Cachaça 60 ml, Sweet vermouth 20 ml, *Cynar* 15 ml, Angostura bitters 2 drops (optional) | Orange twist |
| Remember the Maine | Rye whiskey 60 ml, Sweet vermouth 22.5 ml, Cherry liqueur 15 ml, Absinthe 7.5 ml | Lemon zest |
| Sherry Cobbler | *Amontillado sherry* 45 ml, *Palo Cortado sherry* 45 ml, Sugar 1 teaspoon, Orange half wheel, Lemon half wheel | Raspberries, Blackberries, Orange slice, Lemon slice |
| Three Dots and a Dash | Rhum agricole 45 ml, Aged rum 15 ml, Falernum 7.5 ml, *Allspice dram* 7.5 ml, Lime juice 15 ml, Orange juice 15 ml, Honey syrup 15 ml, Angostura bitters 2 dashes | Cocktail cherry 3, Pineapple chunk |

### New ingredients

| Ingredient | Category | The IBA's words |
|---|---|---|
| Allspice dram | Liqueur | Allspice Saint Elizabeth |
| Amontillado sherry | Other | Amontillado sherry |
| Basil | Garnish | Italian Basil leaves |
| Blackstrap rum | Spirit | Blackstrap rum |
| Cloves | Other | Cloves |
| Cynar | Liqueur | Cynar |
| Hazelnut liqueur | Liqueur | Licor Frangelico |
| Palo Cortado sherry | Other | Palo Cortado |
| Passion fruit | Garnish | passion fruit |
| Passion fruit liqueur | Liqueur | Passion Fruit Liqueur |
| Passion fruit purée | Other | Passion Fruit Puree |
| Passion fruit syrup | Syrup | Passion Fruit Syrup |
| Vanilla sugar | Syrup | Vanilla Sugar |

These 13 make 132 ingredients.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All 105 drinks load on both platforms, with none skipped.
- **SC-002**: Every drink on the IBA's list on the day the 15 were read is in HomeBar, one under another name.
- **SC-003**: Someone who marked their bar before the update keeps every mark and favorite.
- **SC-004**: Each of the 15 becomes ready when its required ingredients are marked, and not before.
- **SC-005**: The median match on 105 drinks takes under MAT-026's 16 ms.

## Assumptions

- The IBA's pages were read on 2026-12-28. Later changes to them aren't followed.
- `Cherry Brandy Luxardo` is Cherry liqueur, `Cuban Rum` is White rum and `Gold Jamaican Rum` is Jamaican rum,
  as 010 mapped the like. `Tequila 100% agave` is Tequila blanco.
- Cynar and Campari are types of their own, not brands of something more general, as Fernet-Branca is today.
- The two sherries taste different and are bought separately, so they are two ingredients.
- Dry white wine and port are in Other today, so sherry is too. Basil goes with Mint, in Garnish.
- Every garnish is optional, the Grand Margarita's salt rim included, as the Margarita's is today.
- IBA Tiki's "citruses" are an orange slice and a lime slice.
- The recipe list, next-bottle and ingredient screenshots change, because there are more drinks and
  ingredients to show.

## Out of Scope

- The plural rule itself (#263), which this needs before it is built.
- Changes the IBA has made to the 90 since 2023.
- Showing brands (#256) and substitutions (#96).
- New glasses or garnishes for the drawings.
- Search on the recipe list (#153).
