# Feature Specification: Ice and Several Garnishes in a Drink's Drawing

**Feature Branch**: `236-drink-looks`

**Created**: 2026-12-30

**Status**: Draft

**Input**: Issue #236: problems with how drinks are described and drawn, best settled before people can make a
cocktail (#64, #159).

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [catalog-format](../areas/catalog-format.md) | CAT-004, CAT-007, CAT-012, CAT-066 to CAT-068 | CAT-005 and CAT-006 (a new format version), CAT-020 and CAT-022 (the paths of the new faults), CAT-052 (what `looks.json` holds), CAT-061 to CAT-063 (ice, a list of garnishes, peels and slices by fruit), CAT-064 (the default look has no ice), CAT-065 (the keys and values the build check accepts) | The kinds of ice; what a look with no ice choice shows; which garnishes can't go together |
| drawings (`DRW`, added by [025](../025-shared-drawings/spec.md)) | DRW-001, DRW-003, DRW-004, DRW-009 | DRW-002 (the version), DRW-005 to DRW-008 (ice, several places, fruits, layers, sizes), DRW-010 (the check covers ice) | Where each garnish goes and its layer; the shared cases |
| [recipes](../areas/recipes.md) | REC-020, REC-022, REC-075, REC-077, REC-081 to REC-083 | REC-018 (a drawing has its ice and every garnish), REC-080 (the header's bottom edge) | How a card's favorite heart is drawn |
| [app-shell](../areas/app-shell.md) | SHL-056, SHL-057 | none | none |

No app string changes, and nothing assistive technology reads changes.

[021's design contract](../021-visual-design/contracts/design.md) and
[look contract](../021-visual-design/contracts/look.md) also describe the heart, the header, the garnishes and
the ice. They are the record of a merged feature, so the new rules go in the area specs, and those two files
only gain a note pointing there.

## Clarifications

### Session 2026-12-30

- Q: Which drinks get all their garnishes? → A: Every shipped drink with more than one that can be drawn, not
  only the ones the issue names (Collin).
- Q: What color are juices? → A: Ideally every ingredient is colored like the real thing, not only juices, and
  the category colors might go altogether (Collin). That is more than this feature, so it gets an issue and a
  spec of its own, and lemon juice's color is settled there.
- Q: Does Irish Coffee show its cream? → A: No, it stays one creamy brown (Collin).
- Q: How is a pineapple garnish drawn? → A: As a pineapple slice, with a drawing of its own because it doesn't
  look like an orange slice. Today's drawing is the top of a pineapple and looks weird on the Piña Colada
  (Collin).
- Q: What is wrong with the Bloody Mary? → A: It has no ice, its celery should touch the bottom of the glass, and
  it should probably be in a different glass (Collin). The highball is the other glass its steps name.
- Q: Is a peel in front of the glass or behind it? → A: In front, on every glass (Collin). Today it is behind on
  the rocks glass, mug, julep cup and tiki mug.
- Q: The Tipperary's orange slice is a full circle in front of the glass. Is that right? → A: No, it should look
  like the other drinks' slices, which are partly hidden by the glass (Collin).
- Q: Where does a slice sit? → A: Centered at the edge of the glass, as on the Moscow Mule. The Negroni's is too far
  in (Collin).
- Q: When a drink has more than one slice, where do the second and third go? → A: They fan out from the same edge,
  overlapping, with the first in front (Collin, from a mockup of the IBA Tiki).
- Q: Are cherries and mint in front of the glass or behind it? → A: In front, on every glass (Collin). Today they are
  behind on the rocks glass, mug and tiki mug.
- Q: Which pineapple slice does the app use? → A: The quarter slice, with green and brown rind along its curve
  (Collin, from a mockup of three).
- Q: Is one large cube included now, though no shipped drink uses it? → A: Yes, so it is ready for the cocktails
  people make (Collin).
- Q: How does the passion fruit half sit on the glass? → A: On the rim like a slice, its cut side facing the person
  and its lower part hidden by the glass (Collin, from a mockup of three).
- Q: On the julep cup, mint and a cherry would float above the rim when there is no ice. Can they sit lower? → A: Yes,
  though it moves the mint on the Mint Julep (Collin).
- Q: Is the passion fruit's skin the same in dark? → A: No, it is lighter, because the dark purple disappears on a dark
  card (Collin).
- Q: In light, ice above the rim is faint on pale drinks, such as the Caipirinha. Does its color change? → A: No, it
  keeps today's rule, as the Mint Julep shows now (Collin).
- Q: In dark, berries nearly disappear on the Bramble and the Russian Spring Punch. Does their color change? → A: Yes,
  they are lighter in dark only (Collin).
- Q: With a slice, the design puts the cherry further left than today. Is that right for the Old Fashioned and the
  Whiskey Sour? → A: Yes, 10 further left (Collin).
- Q: One large cube hides too much of some garnishes on the julep cup and the tiki mug. What changes? → A: The cube
  sits lower on both, and is slightly smaller on the julep cup (Collin).

### Session 2026-12-31

- Q: A cherry in front of the glass floats above the drink. Should it sit in it, or go behind the glass? → A: It
  stays in front and sits a little in the drink. This moves it on the rocks, highball, wine, goblet, mug and hurricane
  glasses. The cocktail, martini and flute glasses already look that way, and the drink can't be seen through the
  julep cup and tiki mug, so those five stay (Collin).
- Q: Mint stops above the drink on the same glasses. Does it sit in it too? → A: Yes, it is lowered the same way on
  those six glasses, and the other five stay (Collin).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - The ice in the drawing is the ice in the drink (Priority: P1)

A person opens Irish Coffee and sees a hot drink with no ice. A Bramble shows crushed ice, a Negroni shows
cubes, and a Spritz has ice in its wine glass.

**Why this priority**: Ice cubes in a hot coffee are plainly wrong, and saved cocktails need this choice from
the start.

**Independent Test**: Compare the drawing of each drink in [The ice](#the-ice) with its steps.

**Acceptance Scenarios**:

1. **Given** Irish Coffee, **When** its card or its recipe is shown, **Then** its drawing has no ice.
2. **Given** a drink served over crushed, cracked or pebble ice, **Then** its drawing shows crushed ice,
   whatever its glass.
3. **Given** a look that doesn't say which ice it has, **Then** it is drawn as it is today: cubes in a rocks
   glass, highball or mug, crushed ice in a julep cup, and none in the other seven.
4. **Given** the Champagne Cocktail, which has no ice, **Then** the bubbles in its flute are still drawn.

---

### User Story 2 - A drink shows all its garnishes (Priority: P2)

A person looks at a Grand Margarita and sees its salt rim and its lime slice, not only one of them.

**Why this priority**: It makes the drawings match the recipes, and it replaces a special case that would
otherwise be repeated for every pair.

**Independent Test**: Compare each drink in [The garnishes](#the-garnishes) with its garnish lines, and Old
Fashioned and Whiskey Sour with their drawings before the change.

**Acceptance Scenarios**:

1. **Given** the IBA Tiki, **Then** its drawing shows an orange slice, a lime slice and a pineapple slice,
   fanned from one edge of the mug with the pineapple in front, and each can be told apart.
2. **Given** Old Fashioned and Whiskey Sour, **Then** they show the same slice and cherry as before, with the slice
   moved to the glass's edge (FR-023) and the cherry in front and a little in the drink (FR-025), 9 further left
   (FR-013).
3. **Given** a look with a grapefruit peel, **Then** it is the same curl as a lemon peel, in grapefruit's color.
4. **Given** Don's Special Daiquiri or the Passion Fruit Martini, **Then** its drawing shows a passion fruit half
   on the rim, its cut side facing the person, as A in [the mockup](./design/passion-fruit.png).
5. **Given** the Piña Colada, **Then** its pineapple is a quarter slice on the rim, with no leaves, and can't be taken
   for an orange slice.
6. **Given** the Bloody Mary, **Then** it is in a highball with no ice, and its celery stands on the bottom of the
   glass.

---

### User Story 3 - Android's heart and header match the rest of the app (Priority: P3)

On Android, a person sees a favorite's heart filled in the drink's color with no box behind it, and a recipe
header that ends in a straight edge on a phone.

**Why this priority**: It is cosmetic. It depends on none of the other stories, so it can ship first.

**Independent Test**: Mark a favorite and open it on an Android phone, in light and dark.

**Acceptance Scenarios**:

1. **Given** a favorite on Android, **When** its card is shown, **Then** its heart is filled in the drink's
   strong shade, with nothing drawn behind it.
2. **Given** a recipe with one pane on Android, **Then** the header's bottom edge is straight across the
   screen, and the match status pill still sits across it.
3. **Given** a recipe beside the list on Android, **Then** the header is still a panel with every corner round.

### Edge Cases

- **Two garnishes that want the same place**, such as a cherry and a peel: the first in the list keeps the
  place and the later one moves (FR-011). Slices fan out instead (FR-024).
- **Two rims, the same garnish twice, or more than three garnishes**: a fault, so the recipe is skipped like
  any other with a bad look (FR-009).
- **An empty list of garnishes**: the same as no garnish, and not a fault.
- **A glass that can't be seen through**, such as the tiki mug: only ice above the rim shows.
- **A very pale or very dark drink**: ice uses the shade it has today (CAT-066), so it stands out as much as now.
- **Accessibility text sizes**: there is still no drawing on a card or in a header (REC-077).

## Requirements *(mandatory)*

### Functional Requirements

**Ice**

- **FR-001**: A look MUST be able to say which ice its drink has: none, cubes, one large cube or crushed. Any
  of them MUST work in any of the 11 glasses. No shipped drink has the large cube, so it is checked by drawing every
  glass with every kind of ice.
- **FR-002**: A look that doesn't say MUST be drawn with the ice its glass shows today: cubes in `rocks`,
  `highball` and `mug`, crushed in `julep`, none in the others. This is not a fault.
- **FR-003**: Each kind of ice MUST be drawn once and placed by the glass, with no drawing for any one pair of
  glass and ice. Adding a kind MUST NOT mean drawing a glass again.
- **FR-004**: The flute's bubbles are part of its glass, not ice. They MUST be drawn whatever the ice.
- **FR-005**: Every shipped drink MUST have the ice its steps serve it with, as in [The ice](#the-ice).

**Garnishes**

- **FR-006**: A look MUST be able to hold a list of up to three garnishes.
- **FR-007**: The garnishes MUST be: a peel of a fruit, a slice of a fruit, `cherry`, `pineapple`, `berry`,
  `mint`, `celery`, `salt-rim`, `sugar-rim`, and a passion fruit half, which is new. The fruits for a peel or a
  slice MUST be lemon, lime, orange and grapefruit. `orange-cherry`, `lemon-peel`, `orange-peel`, `lemon`,
  `lime` and `orange` are removed as garnishes of their own.
- **FR-008**: A look MUST name the fruit, never its color. Each fruit's colors MUST be kept in one place, so
  every lemon matches.
- **FR-009**: Each of these MUST be a fault that skips the recipe and is reported by its path, as a bad garnish
  is today: a kind of ice, garnish or fruit that isn't listed; a peel or slice with no fruit; a fruit on any
  other garnish; more than three garnishes; the same garnish twice (two slices of different fruits are not the
  same); and a salt rim with a sugar rim. Any other combination MUST be accepted.
- **FR-010**: Both apps MUST draw every garnish in the list, with no drawing, position or rule for one
  particular pair of garnishes.
- **FR-011**: When two garnishes other than slices want the same place, the first in the list MUST keep it and
  the later one MUST move to a free place. A slice always has the glass's edge (FR-023), so a garnish in front
  that would sit there moves instead, wherever it is in the list. Each garnish MUST stay recognizable: of what
  the glass leaves visible of it, at least 40% shows in every shipped drink, and at least an eighth in any other
  accepted list, on every glass with every kind of ice. The same list MUST be drawn the same way in both apps.
- **FR-012**: `pineapple` MUST be drawn as a quarter slice of pineapple on the rim, with green and brown rind
  along its curve, its point hidden by the glass and no leaves, so its shape can't be taken for a citrus slice.
  It is number 3 in [the mockup](./design/pineapple-slices.png). It is the only pineapple drawing: today's is
  removed, and a recipe that says wedge, spear or chunk gets the slice too. The drinks with it are Barracuda, IBA
  Tiki, Jungle Bird, Mai Tai, Missionary's Downfall, Piña Colada, Singapore Sling and Three Dots and a Dash.
- **FR-013**: Old Fashioned and Whiskey Sour MUST look the same as before, except that FR-023 moves their slice,
  FR-025 puts their cherry in front and a little in the drink, and the cherry sits 9 further left.
- **FR-014**: The shipped drinks MUST show the garnishes in [The garnishes](#the-garnishes).
- **FR-019**: A celery stalk MUST reach the bottom of the inside of its glass, on every glass, and still stick out
  of the top. In the martini glass, whose inside ends in a point, it stands where the glass is first as wide as the
  stalk. Where the glass can't be seen through, only the part above the rim shows.
- **FR-020**: The Bloody Mary MUST be drawn in a `highball`, not a `rocks` glass. No other shipped drink's glass
  changes.
- **FR-021**: A peel of any fruit MUST be drawn in front of the glass, on every glass. Of the drinks that show a
  peel today, this changes Planter's Punch, Rabo de Galo, Rusty Nail, Sazerac and Ve.N.To.
- **FR-022**: A slice, citrus or pineapple, and a passion fruit half MUST be drawn behind the glass, on every glass,
  so the glass hides its lower part and it looks set on the rim. Of the drinks that show a citrus slice today, this
  changes the Spritz and the Tipperary; the others already look this way.
- **FR-023**: The center of a drink's first slice, or the middle of a pineapple's quarter slice, or a passion fruit
  half, MUST be level with the rim and the same distance from the rim's end on every glass, the distance the mug has
  today (6 on the 120-wide grid). Today it is 18 on the rocks, cocktail, martini and goblet glasses, and outside the
  rim on the flute. A slice MUST NOT be cut off, or be shrunk until it is hard to recognize, to fit there. Of the
  drinks that show a slice today, this moves the Americano's, Canchanchara's, Negroni's, Old Fashioned's,
  Tipperary's, Tommy's Margarita's and Whiskey Sour's.
- **FR-024**: A drink's second and third slices, a passion fruit half counted as one, MUST fan out from the first
  toward the middle of the glass, each behind the one before it. They MUST be spread far enough that the fruit of
  each can be told at the size a card draws it, about as in [the mockup](./design/iba-tiki-fan.png).
- **FR-025**: A cherry and mint MUST be drawn in front of the glass, on every glass. Of the drinks that show one
  today, this changes the Casino, Mai Tai, New York Sour, Old Fashioned and Whiskey Sour. On the julep cup both MUST
  touch the cup with or without ice, which moves the Mint Julep's mint down by 10. On the rocks, highball, wine,
  goblet, mug and hurricane glasses a cherry and mint MUST sit a little in the drink, not above it. The cocktail,
  martini and flute glasses keep their places.
- **FR-026**: Berries MUST be `#C2407F` in dark, so they stand out from the card and the ice. In light they keep today's
  color. This changes every drink with berries: Bramble, Clover Club, Russian Spring Punch and Sherry Cobbler.

**Android's cards and recipe header**

- **FR-015**: On Android, a favorite's heart on a card MUST be filled in the drink's strong shade with nothing
  drawn behind it, as on iOS and on Android's recipe screen. Its tap target, its label and its spoken state
  MUST NOT change.
- **FR-016**: On Android with one pane, the recipe header MUST end in a straight edge across the screen, with
  the match status where REC-081 puts it. Beside the list, the header MUST keep every corner round.

**For all of it**

- **FR-017**: Except where this spec says otherwise, no drink's drawing, card or recipe may change. Irish
  Coffee's drink stays one color, with no band for its cream.
- **FR-018**: Marks, favorites and the chosen unit MUST survive the update.

### The ice

A drink has the ice its steps serve it with, not the ice it is shaken with. Cracked and pebble ice are drawn as
crushed. A drink blended smooth has none. These 14 change; the others keep what they show today.

| Ice | Drinks that change to it |
|---|---|
| None | Bloody Mary, Gin Fizz, Irish Coffee, Ramos Fizz, Sazerac |
| Cubes | Spritz |
| Crushed | Bramble, Caipirinha, Canchanchara, Chartreuse Swizzle, Don's Special Daiquiri, IBA Tiki, Three Dots and a Dash, Zombie |

No shipped recipe asks for one large cube. It is there for the cocktails people make.

### The garnishes

These 26 drinks change. The first garnish is the one shown today. It keeps its place, unless a slice
needs the edge (FR-011).

| Drink | Will show |
|---|---|
| Americano | Orange slice, lemon peel |
| Barracuda | Pineapple, cherry, mint |
| Bloody Mary, now in a highball | Celery, lemon slice |
| Boulevardier | Orange peel, lemon peel |
| Bramble | Berries, lemon slice |
| Brandy Crusta | Sugar rim, orange peel |
| Casino | Cherry, lemon peel |
| Champagne Cocktail | Cherry, orange peel |
| Don's Special Daiquiri | Passion fruit half (nothing today) |
| Grand Margarita | Salt rim, lime slice |
| IBA Tiki | Pineapple, orange slice, lime slice |
| John Collins | Lemon slice, cherry |
| Mai Tai | Mint, pineapple, lime peel |
| Missionary's Downfall | Mint, pineapple |
| Mojito | Mint, lime slice |
| New York Sour | Cherry, lemon peel |
| Passion Fruit Martini | Passion fruit half (nothing today) |
| Piña Colada | Pineapple, cherry |
| Russian Spring Punch | Berries, lemon slice |
| Sea Breeze | Cherry, orange peel |
| Sherry Cobbler | Berries, orange slice, lemon slice |
| Singapore Sling | Pineapple, cherry |
| Suffering Bastard | Mint, orange slice |
| Three Dots and a Dash | Cherry, pineapple |
| Tuxedo | Cherry, lemon peel |
| Vieux Carré | Cherry, orange peel |

The Jungle Bird keeps its one garnish, pineapple, in the new drawing.

### Key Entities

- **Look**: how a drink is drawn: its glass, its ice, up to three garnishes and one color.
- **Ice**: none, or one of three kinds. It takes its color from the drink.
- **Garnish**: one shape. A peel or a slice also has a fruit.
- **Fruit**: the colors its peel and its slice share.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All 105 drinks load on both platforms, with none skipped.
- **SC-002**: For all 105 drinks, the ice in the drawing agrees with the recipe's steps.
- **SC-003**: Every accepted list of garnishes meets FR-011's limits on all 11 glasses with every kind of ice,
  and the garnishes of every shipped drink can be told apart in light and dark.
- **SC-004**: The drawings of drinks this spec doesn't name are the same before and after.
- **SC-005**: A new fruit for peels and slices needs only its name and colors, and no new shape.

## Delivery

The work is four slices, each a pull request that leaves both apps complete.

| Slice | Covers | Needs |
|---|---|---|
| 1. Ice | FR-001 to FR-005 | #247 |
| 2. A list of garnishes, and peels and slices by fruit | FR-006 to FR-011, with the passion fruit half drawn but on no drink yet. Today's positions stay | #247, slice 1 |
| 3. The pineapple slice, the celery, where garnishes sit and the drinks' garnishes | FR-012 to FR-014, FR-019 to FR-026, and the check that every garnish stays recognizable (FR-011) | Slice 2 |
| 4. Android's heart and header | FR-015, FR-016 | Nothing. Android only: iOS already does this |

FR-017 and FR-018 hold for every slice.

## Assumptions

- #247, one drawings file for both apps ([025](../025-shared-drawings/spec.md)), is built first, so each new shape and
  position is added once.
- Naming the fruit, sharing one slice as well as one peel, drawing a passion fruit half, and leaving Android's
  header panel beside the list alone are the issue's own suggestions.
- Three garnishes is the most any shipped drink needs.
- The Chartreuse Swizzle stays mint only. Its nutmeg is grated on top, and what floats or is grated on top isn't
  drawn (021, O16). The passion fruit half is drawn on the rim, so it shows from the side.
- The Whiskey Sour keeps its cubes, because the rocks glass it is drawn in is its steps' version over ice. The
  Mai Tai and Planter's Punch keep theirs because their steps allow ice in the glass.
- The Bloody Mary's steps pour it into a rocks glass and name a highball for serving it over ice. The drawing uses
  the highball without ice, because the tall glass suits the celery. The steps don't change.
- The three drinks drawn beside the recipe list, when none is chosen, follow the same rules, so the Old Fashioned
  there changes with the one in the list.
- No one has saved a look yet, so there is nothing of the person's to migrate.

## Out of Scope

- The words for a peel garnish: "zest" becomes "twist" in #274.
- The colors of ingredients, lemon juice's included, and whether category colors stay (Clarifications).
- Giving more drinks a color of their own. The issue notes that the drinks share few colors but decides nothing.
- Strong blues turning slightly purple when lightened, which means changing the shade rule (CAT-066). It is best
  settled before people can pick any color (#159).
- Choosing a look when making a cocktail (#159).
- New glasses, and ice as a measured ingredient (#164).
