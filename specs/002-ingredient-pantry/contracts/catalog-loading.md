# Contract: Loading the Catalog

**Status**: Proposed by feature 006 | **Introduced by**: issue #6 |
**Implementation**: [`specs/006-shared-catalog-load/contracts/shared-catalog.md`](../../006-shared-catalog-load/contracts/shared-catalog.md) |
**Channels**: [`specs/contracts/diagnostics.md`](../../contracts/diagnostics.md)

This rule lives here, beside the catalog format and the pantry, because every feature that reads
the catalog starts from this folder. It exists so that the next reader does not re-derive it.

## The rule

1. **One read per process.** The bundled catalog is read and interpreted at most once per app
   process, by one shared load. Every screen that shows catalog content gets it from that load.
   No screen reads the catalog file or calls the decoder itself.
2. **Report where it is read.** The shared load reports the read's skipped ingredients, skipped
   recipes, or catalog failure, exactly once, through the channels in `diagnostics.md`, before it
   hands the outcome to anyone. **No screen reports catalog problems.** Who reports is never a
   property of which screen is shown, composed or shown first.
3. **Keep the outcome.** Success or failure, the outcome is kept for the life of the process.
   Nothing re-reads, retries or invalidates it. A screen entered after the read has finished
   starts in its final state, with no loading state.
4. **Share the wait.** A screen that asks while the read is in progress waits for that read. A
   read once started completes and is kept even if the screen that started it goes away.
5. **New readers join; they do not copy.** A feature adding a screen that shows catalog content
   (the pantry-marked ingredient list, matching, recipe authoring's preview) takes the shared
   load as an injected dependency and derives its own state from the outcome. It adds no
   catalog reporting and no read.

## Why

Until feature 006, each destination read the catalog on its own and only the recipes screen
reported, so the ingredient list stayed silent to avoid logging every skip twice. That made
ingredient-skip reporting depend on a screen the ingredient list has no relationship with:
open the app at Ingredients, make Recipes lazy, or remove it, and skips stopped being reported
with every test still passing. Two agents implementing feature 002 in parallel arrived at that
shape independently, and both flagged it; it is a reasonable local choice that is wrong
globally. On Android it was also a live duplicate: after inactive destinations began leaving
composition, each return to Recipes read the catalog again and re-reported every skip.

The fix is at the data boundary, not in the UI: keeping screens alive longer would have hidden
the duplicate read without changing who reports.

## What this rule does not cover

- **Invalidation.** The catalog is a read-only bundled asset (Principle IV), so it cannot change
  within a process. When recipe authoring (v2) makes catalog content change at runtime, this rule
  MUST be revisited before that content is read through the shared load.
- **What a channel carries.** Records, privacy annotations and ordering stay as `diagnostics.md`
  defines them.
- **User data.** The pantry store has its own reporting (`pantry.md`); this rule is about the
  bundled catalog only.

## How it is checked

Each platform's state-layer tests drive the real shared load over the shared fixtures and assert:
exactly one report per problem with the recipes screen absent; one read across destination
switches; a screen started after the read presents its final state first; concurrent askers cause
one read. The list is in `specs/006-shared-catalog-load/contracts/shared-catalog.md`, "Required
coverage".
