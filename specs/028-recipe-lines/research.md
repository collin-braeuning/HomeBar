# Research: Choices, Water and Ice, and Brands on a Recipe Line

### R1. Alternatives beside `ingredientId`, not a list in its place

**Decision**: A line keeps `ingredientId` and gains `alternatives`, a list of objects.
**Why**: Most lines have one ingredient and don't change. The first ingredient keeps a clear role: it is what the
recipe asks for. Objects, not bare ids, let each choice name a brand, so a person's own recipe can say "Maker's Mark or
Rittenhouse" later without another format.
**Not chosen**: `ingredientIds`, which rewrites every line and has nowhere for a brand.

### R2. The apps enforce the limit when they read a drink

**Decision**: Each app has one constant for the most alternatives a line keeps, 2. The decoder reads that many entries,
ignores the rest, and returns a report for the line, which the shared catalog load logs as an error. The drink loads.
`MAX_ALTERNATIVES` in `scripts/verify-references.py` still refuses a shipped line with more, and the same script fails
when the three numbers differ.
**Why**: People will write their own drinks (#64), and a line with 100 choices would make the recipe screen unreadable
(Collin). Cutting the list loses less than skipping the drink. A drink is still readable if the limit goes down.
**Later entries aren't read**: they can't be used, so a mistake in one shouldn't cost the person the drink.
**The matching engine and the text** still take any number, so the limit is only in the decoder.
**For #64**: the editor stops at the same number. If the limit ever goes down, saving an older drink again would drop
its extra choices for good, so that change needs a decision then.
**Not chosen**: only a build check, which was the first plan. It never sees a person's own drinks.

### R3. The built-in drinks' swaps are one table

**Decision**: `ingredient-map.json` gains `swaps`: each ingredient a recipe asks for, and the ones to accept instead.
The converter writes them to every required line that asks for it.
**Why**: Every swap in the spec applies to all drinks that ask for that ingredient, the IBA's five included, so 20
entries make all 73 lines. Adding a swap or a second alternative is one edit. The apps still see choices on each line
(FR-003).
**Only the built-in drinks**: the table is read when the catalog is built and isn't in the apps, so it never reaches a
person's own drink. Its creator decides what each line accepts (Collin).
**Not chosen**: listing them for each drink, 73 entries that could disagree. If one drink ever needs to differ, it can
get an exception then.

### R4. The Zombie's ice needs a file of its own

**Decision**: `method-lines.json` holds lines the source measures only in its method, with one entry: the Zombie's
170 g. They go after the source's lines and before the garnishes.
**Why**: `iba-lines.json` is regenerated from the dataset, so a line added by hand would be lost. The other three
drinks' water is already there, and only stops being dropped.

### R5. Brands come from the source's wording

**Decision**: An entry in `ingredient-map.json` can have a `brand`, written to the lines that use that wording.
**Why**: Each of the 13 wordings that name a brand always means the same one, so 13 entries make all 21 lines.

### R6. What a missing choice is

**Decision**: The missing list holds needs, each a list of ids, on both platforms and in the fixture.
**Why**: Tiers, near-miss text, unlock scores and suggestions all count "one of these". A list everywhere, even of one,
means one code path.
**Dropping a need that contains another**: The Zombie asks for Dark rum and also accepts it for its Demerara rum. One
bottle settles both, so counting two would be wrong.

### R7. Not suggesting twins

**Decision**: Skip a bottle whose finished drinks are all finished by one bottle already suggested.
**Why**: With 73 choices, "Worth buying next" would often give two of its three places to Bourbon and Rye whiskey, or
Cognac and Brandy, for the same drinks. Without choices no two bottles finish the same drink, so today's suggestions
don't change because of this rule.

### R8. Always owned stays out of the owned set

**Decision**: The engine asks the ingredient whether it's always owned. Water never joins the owned set.
**Why**: "Is the bar empty" and "which marks are orphans" both read that set.

### R9. Colors for the two new ingredients

**Decision**: Demerara syrup and Peach brandy get colors in the approved style: the real hue, light and bright, at 4.5
or more against the near-black picture, and different enough from their owned tile, as 026 did.

### R10. One format, four pull requests

**Decision**: The decoders take format 10 whole, first. Then choices, water and ice, and brands, each with its data.
**Why**: Each is finished on both apps and small enough to review. The format changes once.
**Screenshots**: Retaken once, in the last pull request, for all of them. The stack merges together, so `main` never has
an image that doesn't match its screen (merge gate 6).
