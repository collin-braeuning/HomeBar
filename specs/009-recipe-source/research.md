# Research: Recipe Source (009)

Findings behind the spec's decisions. Each section names the decision it supports in
[decisions.md](./decisions.md).

## R1 — Which shipped recipes are IBA recipes

Supports ★ A6.

Issue #49 planned to give the shipped IBA drinks an IBA source now and the rest a HomeBar source.
Checked against the IBA list (rasmusab/iba-cocktails, `iba-web/iba-cocktails-web.json`, the
March 2023 snapshot of the IBA's own site):

- **21 of 24 are on the IBA list**, some under another name: Martini is the IBA's Dry Martini,
  Aperol Spritz is Spritz, Mai Tai is Mai-Tai, Dark and Stormy is "Dark 'n' Stormy".
- **3 are not**: Gin and Tonic, Gimlet and Tom Collins (the IBA lists the John Collins). The issue
  missed Tom Collins; #49 and #50 were corrected on 2026-12-24.
- **7 of the 21 use the IBA's volumes** (comparing the sorted ml amounts of each recipe):
  Negroni, Martini, Cosmopolitan, Dark and Stormy, Boulevardier, Last Word, Sidecar. The other 14
  differ, some a lot: Old Fashioned 60 ml here against 45 ml; Manhattan 60 / 30 against 50 / 20;
  Paper Plane four 22 ml lines against four 30 ml lines; Penicillin and Mai Tai have different
  ingredient lists.

So the shipped recipes are HomeBar's own versions of mostly IBA drinks. A line reading
`Source: IBA Official Cocktails` under a 60 ml Old Fashioned would tell a person something false
about the recipe in front of them. Marking only the 7 that match would be true but would change
again as soon as #50 lands, which replaces all of them with the IBA's recipes anyway.

**Decision**: every shipped recipe is `HomeBar` until #50. The collection and edition paths are
exercised by fixtures, not by the shipped catalog.

## R2 — Inline object or a top-level list of sources

Supports A10.

Catalog v2 gave ingredients identity: a top-level `ingredients` array and lines that reference
it, so that one ingredient has one spelling "by construction". The same shape was considered for
sources: a top-level `sources` array (id, name, edition, collections) and a `sourceId` on each
recipe.

| | Inline object on each recipe | Top-level list with references |
|---|---|---|
| One spelling per source | By the build gate (FR-004) | By construction |
| New failure level | None; recipe-level faults only | Source entries, their own skip record and channel use, and a cascade to recipes like ingredients |
| New fixtures | One (`source-fields.json`) | At least four (malformed source, dangling `sourceId`, duplicate id, cascade) |
| Decoder change | One nested object in the recipe pass | A new pass before recipes, plus resolution |
| Size | 90 repeated names after #50, about 5 KB | Smaller |

Ingredients needed identity because the pantry stores ingredient ids and matching compares them;
a spelling difference there produced a wrong answer. Nothing stores or compares a source: it is
display text. The one property identity would buy, one spelling per source, a build-time check
gives just as surely, since the catalog only ships through the build. The reference design adds a
failure level, a cascade and four fixtures to protect a property nothing depends on at runtime.

**Decision**: inline object. If a later feature filters or groups by source, or user data starts
referring to sources, a version bump can introduce identity then.

## R3 — Where the line goes on recipe detail

Supports ★ A8.

Detail today is: name (heading), descriptor, match status (004), Ingredients section, Steps
section when there are steps; 008 adds a unit control under the Ingredients heading and a
favorite button in the navigation bar.
Options considered:

- **Under the descriptor**: most visible, but pushes the ingredients down on every recipe for a
  line most people read once.
- **A "Source" section with its own heading**: consistent with Ingredients and Steps, but a heading
  over a single short line is heavy, and adds a heading to the VoiceOver rotor on every recipe.
- **A footnote after the last section** (chosen): where printed recipes and cookbooks credit a
  recipe, out of the way of making the drink, found by anyone who scrolls to the end.

Secondary text style (iOS `.footnote` with `.secondary`; Android `bodySmall` with
`onSurfaceVariant`), top spacing equal to the gap between sections.

## R4 — Format version and the constitution

Supports ★ A1.

The constitution's *Contract changes* rule: a change to anything under `specs/contracts/` MUST bump
the contract's `schemaVersion`, with both decoders and fixtures updated in the same milestone.
008 already bumps the catalog to 3 and rewrites every fixture; none of 008's code exists yet. If
this field rides in the same bump, the fixtures are rewritten once and no device ever sees a v3
catalog without `source`. If 008's format code merges to `main` first, a v3 without `source`
exists on `main` and the field was first planned as required, a breaking change, so it took 4.
It became optional later (O6). The version stays 4, because the decoders, fixtures and catalogs
already use it.

**Outcome (2026-12-24)**: 008's format code merged first (#72), so this feature is **format 4**. v3 is
refused, the 12 v3 fixtures move to 4, `v3-document.json` is added beside `v2-document.json`, and
the unknown-version sentinel (99) stays unknown.

## R5 — Spoken form

Supports A9.

The visible line uses a middle dot and brackets. VoiceOver reads `·` as "middle dot" in some
voices and nothing in others; TalkBack reads it inconsistently by engine. Brackets are read as
pauses or not at all. Giving the element an explicit label with commas makes both platforms read
the same thing: "Source, IBA Official Cocktails, 2023, The Unforgettables". The label is built
from the same fields, so it can't drift from the visible text.

## R6 — Screenshots (merge gate 6)

`scenarios.json` has four recipe-detail scenarios (`recipe-detail`, `-matched`, `-ml`, `-parts`: the
Old Fashioned, the Martini and the Daiquiri twice), each at two sizes. All are regenerated on both
platforms (Mac and PC), with the three iPhone Duo detail shots. No new scenario: the shipped catalog
has only the name-only form, and the full form is covered by state tests over the fixture. #50
re-renders every detail anyway.
