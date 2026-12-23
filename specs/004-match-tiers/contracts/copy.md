# Contract: Screen Copy — Match Tiers

Every new string, written once. Inherits 002's tone: empty is a calm statement of fact; an error
is assertive and prefixed with `Error. ` in its announcement.

`scripts/verify-copy.py` checks that every string here is present on both platforms.

## Group headers

| Element | String |
|---|---|
| Ready header | `Ready to make` |
| One away header | `One ingredient away` |
| Two away header | `Two ingredients away` |
| Not yet header | `Not yet` |

## Row status (near-miss groups)

| Element | String |
|---|---|
| One missing | `Needs <name>` |
| Two missing | `Needs <name> and <name2>` |

`<name>` and `<name2>` are catalog names, in the engine's missing order.

## Recipe detail

| Element | String |
|---|---|
| Line owned (accessibility) | `In your bar` |
| Line not owned (accessibility) | `Not in your bar` |
| Optional line label, shown | `(Optional)` |
| Optional line label, spoken | `Optional` |
| Status, ready | `You can make this` |
| Status, one away | `You need one more ingredient` |
| Status, two away | `You need two more ingredients` |
| Status, not yet | `You need three or more ingredients` |

## Empty pantry note

| Element | String |
|---|---|
| Body | `Mark what you own on the Ingredients screen to see what you can make.` |

## Pantry cannot be read

| Element | String |
|---|---|
| Body | `Couldn't read your bar, so drinks aren't grouped right now.` |
| Announcement | `Error. Couldn't read your bar, so drinks aren't grouped right now.` |

## Pantry cannot be refreshed

Shown above the groups when a read fails after the owned set has already been read (FR-015).

| Element | String |
|---|---|
| Body | `Couldn't refresh your bar, so these groups may be out of date.` |
| Announcement | `Error. Couldn't refresh your bar, so these groups may be out of date.` |

## Next bottle (US3, cuttable)

| Element | String |
|---|---|
| Header | `Worth buying next` |
| Row, one drink | `Finishes 1 drink` |
| Row, many drinks | `Finishes %1$s drinks` |
