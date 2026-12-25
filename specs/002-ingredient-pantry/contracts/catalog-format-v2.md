# Contract: Catalog Format, Version 2

> **Superseded by version 3** (`specs/008-recipe-options/contracts/catalog-format-v3.md`): lines
> gain `optional` and a structured `amount` and `unit` in place of `measure`. Everything version 3
> does not change still holds, so this document stays the reference for the rest of the format.

**Status**: Superseded by 008's catalog-format-v3.md | **Supersedes**: version 1, defined by
[001](../../contracts/) | **Spec**: [../spec.md](../spec.md)

Every rule here MUST hold on **both** platforms. One that holds on one and not the other is a
release blocker, not a known issue (Principle III).

> **Location note.** Research [R2](../research.md#r2--where-the-contracts-live) moves the shared
> catalog contracts and fixtures to `specs/contracts/`, where the constitution says they belong,
> in a standalone commit before this feature's work. Every path below resolves there.

## What changed, and why

Version 1 stored recipe ingredients as free-text name/measure pairs. Version 2 gives ingredients
identity: a top-level `ingredients` array, and recipe lines that reference an entry in it.

The reason is the pantry. A person marks "Bourbon" as owned, and the app must later decide
whether an Old Fashioned is makeable. Under v1 that decision is string comparison between a
pantry entry and a recipe line, and every spelling difference between two hand-authored recipes
becomes a wrong answer. Under v2 it is an id comparison, which cannot be wrong.

The secondary reason is display. FR-006 requires one spelling of each ingredient everywhere in
the app. Under v2 that is true by construction, because a recipe line has no name of its own to
disagree with.

**Preparations moved to the line.** v1 encoded the form in the name — `Orange peel`, `Lime wheel`,
`Sugar cube` — which made a lime wedge and a lime wheel two different things to own. v2 collapses
those into the base ingredient and carries the form in the line's optional `preparation` field.
Juice does not collapse: `Lime juice` stays its own ingredient, because a bottle of it is a
separate purchase from a bag of limes.

A line renders as `measure`, `name`, `preparation`, each omitted when absent. That ordering is
not cosmetic — it is what reproduces every v1 line exactly and satisfies FR-008, which requires
the recipe screens to be unchanged by this feature. Folding the form into `measure` instead would
render "1 peel Orange".

## The document

One file per platform, byte-for-byte identical, asserted by `make verify-catalog`:

- iOS: `ios/HomeBar/Resources/catalog.json`
- Android: `android/app/src/main/assets/catalog.json`

Renamed from `recipes.json`, because the document is no longer a list of recipes.

```jsonc
{
  "schemaVersion": 2,
  "ingredients": [
    {
      "id": "0f7c1a02-5e3b-4d8a-9f21-6b0c4e8a1d33",
      "name": "Bourbon",
      "category": "spirit"
    }
  ],
  "recipes": [
    {
      "id": "6aa052e5-d35d-5d5e-8e77-8abaa15963e9",
      "name": "Old Fashioned",
      "descriptor": "Whiskey, sugar, bitters, and the patience to stir.",
      "ingredients": [
        { "ingredientId": "0f7c1a02-5e3b-4d8a-9f21-6b0c4e8a1d33", "measure": "60 ml" },
        { "ingredientId": "8c1d4f90-2a76-4e13-b5c8-9d0e3a7f62b1", "preparation": "peel" }
      ],
      "steps": [],
      "updatedAt": "2026-12-16T00:00:00Z",
      "deletedAt": null,
      "ownerId": null
    }
  ]
}
```

Field rules are in [../data-model.md](../data-model.md). This document fixes the wire shape, the
failure semantics, and the fixtures.

## Version handling

| `schemaVersion` | Required behaviour |
|---|---|
| `2` | Decode normally |
| `1` | **Refuse the document.** Error state, not a partial read |
| Anything else, absent, or not an integer | **Refuse the document.** Error state |

A v1 document MUST be refused rather than upgraded. No device ever holds a v1 file and a v2
binary — the catalog ships inside the app — so an in-app upgrade path would be dead code whose
only effect is to make a genuine authoring mistake look like a success
([R9](../research.md#r9--what-actually-needs-migrating)).

## Failure semantics

Three levels, three outcomes, and they MUST NOT be collapsed:

| Level | Condition | Outcome |
|---|---|---|
| Document | Absent, unreadable, not valid JSON, unknown `schemaVersion` | Error state (001 FR-007). Nothing loads |
| Ingredient entry | Any field rule violated, or an unknown `category` value | Skip that ingredient, load the rest (FR-023), record on the ingredient channel |
| Recipe entry | Any 001 rule violated, **or** any line naming an unresolvable `ingredientId` | Skip that recipe, load the rest (001 FR-019), record on the recipe channel |

A skipped ingredient cascades: every recipe referencing it is skipped too. Both skips are
recorded. A single malformed ingredient can therefore cost several recipes, which is why FR-021
gates it at build time — at runtime this path should be unreachable.

## Referential integrity (FR-021)

A build-time gate, `scripts/verify-references.py`, wired into `make test` and CI. It MUST fail
the build when, in either platform's copy:

- a recipe line names an `ingredientId` absent from `ingredients`;
- two ingredients share an `id`;
- two ingredients share a `name` after the normalisation in [filtering.md](./filtering.md);
- an ingredient's `category` is outside the eight-value set.

It MUST NOT fail when an ingredient is referenced by no recipe. That is valid (FR-029), and the
check is one-way containment by deliberate decision — the cost accepted is that a dead catalog
entry can accumulate without anything complaining.

## Identifier comparison

Identifiers are **UUIDs and are compared case-insensitively on both platforms**. A decoder MUST
canonicalise every identifier it reads — ingredient `id`, recipe `id`, a line's `ingredientId` —
to lower case before it is compared, stored or used as a key, and `scripts/verify-references.py`
MUST do the same. Hexadecimal digits are case-insensitive in the UUID grammar, so a reference
that differs from a declaration only in case is the *same* reference.

This was not always stated, and the omission produced a split no gate caught: iOS parses ids with
`UUID(uuidString:)`, which is case-insensitive, and Android compared the raw strings. A line
naming `ABCD…` for an ingredient declared `abcd…` resolved on iOS and was skipped on Android, and
duplicate detection split the same way. `mixed-case-ids.json` pins it.

## Fixtures

Under `contracts/fixtures/`, read directly by both platforms' test suites. Each row MUST be
covered by a state-layer test on **each** platform; `scripts/verify-expectations.py` enforces
that, and its hardcoded path and suite list both need updating for this feature.

### Rewritten from v1

Every v1 fixture is rewritten to v2. The behaviour each asserts is unchanged; only the shape is.

| Fixture | Recipes loaded | Ingredients loaded | Skips | Resulting state |
|---|---|---|---|---|
| `valid-minimal.json` | 2 | 7 | none | Loaded |
| `empty-catalog.json` | 0 | 0 | none | **Empty** — not an error |
| `mixed-case-ids.json` | 1 | 2 | 1 ingredient | Loaded. Identifiers compare case-insensitively (see *Identifier comparison*): a recipe line naming an ingredient in upper case resolves to the one declared in lower, and a second ingredient differing from a loaded id only by case is skipped as a duplicate (`["id"]`) |
| `one-malformed-entry.json` | 2 of 3 | 7 | 1 recipe | Loaded (001 FR-019) |
| `unknown-schema-version.json` | — | — | — | **Error**. Sentinel changes from `99` to a value no reader knows; it MUST NOT be `1`, which is now a *known* refused version and a different test |
| `not-json.json` | — | — | — | **Error** (001 FR-007) |

`valid-minimal.json` keeps both shapes that trip naive decoders — a `null` measure, and an empty
`steps` array — and gains a third: an ingredient referenced by both recipes, proving the same id
renders with a different measure in each.

### New

| Fixture | Asserts |
|---|---|
| `v1-document.json` | A well-formed version 1 document. MUST produce the error state, **not** a successful read of its `recipes` array |
| `dangling-reference.json` | Two recipes; the second names an `ingredientId` not in `ingredients`. Recipe 1 loads, recipe 2 is skipped, `field` is `ingredients[0].ingredientId`, all ingredients load, and no error is shown |
| `malformed-ingredient.json` | Three ingredients, the second with an unknown `category`. Two load, one skip on the ingredient channel, and every recipe referencing the skipped ingredient is skipped and recorded |
| `unreferenced-ingredient.json` | An ingredient no recipe uses. Loads normally, appears in the list, is markable as owned, and `verify-references` passes (FR-029) |
| `empty-ingredients.json` | `recipes` populated, `ingredients` empty. Every recipe has a dangling reference and is therefore skipped — the recipe list is empty *and* the ingredient list is empty, and neither is an error state. The uncomfortable but correct outcome of the cascade rule, pinned here so it cannot be "fixed" by accident |
| `multiple-failures.json` | Three recipes. The first loads. **Three Faults** has a dangling reference on line 0, a whitespace `measure` on line 1, and a whitespace step at index 1, and MUST report all three: `["ingredients[0].ingredientId", "ingredients[1].measure", "steps[1]"]`. **Index Order** has eleven lines with blank measures at 2 and 10, and MUST report `["ingredients[10].measure", "ingredients[2].measure"]` — in that order, pinning that lexicographic sorting puts `[10]` before `[2]`. No other fixture carries more than one fault in an entry, so without this one the whole accumulate-and-sort rule is unasserted |
| `absent-metadata-key.json` | Three recipes. The first loads. The second omits `deletedAt` and reports `["deletedAt"]`; the third omits both and reports `["deletedAt", "ownerId"]`. An **absent** key is a fault even where `null` is a legal value — `null` means "not deleted", an absent key means something dropped it. Pins a rule that was previously enforced only by the decoder |
| `accumulation-edges.json` | The three cases two implementations disagreed on, none of which any other fixture distinguishes. An ingredient with a blank `name` and an unknown `category` reports `["category", "name"]`, proving ingredient skips accumulate. An ingredient duplicating a **loaded** id and also carrying a bad `category` reports `["category", "id"]`, proving duplication accumulates rather than being withheld. A recipe with a non-array `ingredients` and a blank `name` reports `["ingredients", "name"]`, proving a structural failure suppresses nested checks but not sibling ones. Two ingredients and one recipe load |

## Reporting every failure

A skipped entry records **every** field that failed, not the first one. `field` is therefore a
**list**, not a string.

This is a deliberate reversal. An earlier draft of this contract named one field per skip, which
forced a question nobody could answer from the document: a recipe whose line 0 names a missing
ingredient and whose line 1 has a blank `measure` could report either, depending on whether
references resolved inside the per-line pass or in a sweep afterwards. Two independent
implementations guessed, both guessed alike, and both asked whether the other had. Reporting all
of them removes the question instead of arbitrating it, and a catalog author with three mistakes
in one recipe learns about all three in one run rather than across three.

### What counts as a bad string

Stated once, for every string-valued field in the document rather than field by field.

A **required** string field is a fault when it is absent, not a string, empty, or
**whitespace-only**. An **optional** one — a line's `measure` and `preparation` — is a fault
only when present and failing those tests; absent and `null` both mean "none".

Whitespace-only counts because the rendered output is what the rule protects, and whitespace
renders as a defect rather than as nothing. A blank `descriptor` makes a catalog card read
`"Negroni. . Ingredients: …"`, which a screen reader stumbles over. A blank step renders an
empty row in a numbered list. A blank `name` leaves a heading with nothing in it.

This is written as one rule because it arrived three times as three separate questions — on
`steps`, then `name`, then `descriptor` — each found by a fixture using whitespace where the
decoder only checked for emptiness, and each settled identically. The fourth instance should not
need a conversation.

### Ordering

The list is **sorted lexicographically by Unicode code point** before it is recorded, so both
platforms emit the same list for the same input and the assertion can compare it directly.

Sorting is what makes this safe. An unsorted list moves the parity hazard rather than removing
it -- "which field" becomes "in what order" -- and the natural emission order is whatever the
decoder's control flow happens to be.

It MUST NOT use a locale-aware collator. Swift's `sorted()` and Kotlin's `sorted()` agree on the
field vocabulary because every field name is ASCII; this was measured, not assumed. **Field names
MUST stay ASCII** for that to keep holding — a non-ASCII field name would put Swift's canonical
ordering against Kotlin's ordinal comparison, and the orders can differ.

A consequence worth stating so it does not get "fixed" on one platform: lexicographic ordering
puts `ingredients[10].measure` **before** `ingredients[2].measure`, and `steps[12]` before
`steps[3]`, because `'1'` sorts before `'2'`. Both platforms do this identically. It reads oddly
and it is correct. Do not zero-pad indices or sort numerically on one side only.

### How far down to look

"Every failure" means every **independently checkable** failure at the deepest level the decoder
could reach. A structural failure suppresses only the checks **nested inside it**, never its
siblings. If a recipe's `ingredients` is absent, empty, or not an array, the list contains
`"ingredients"` and no `ingredients[<n>]...` entries, because there are no lines to examine — but
`name`, `steps`, `updatedAt`, `deletedAt` and `ownerId` are still checked and still contribute.
A recipe with a non-array `ingredients` and a blank `name` reports `["ingredients", "name"]`.

An earlier wording of this paragraph said such a recipe reports "exactly `["ingredients"]`",
which two implementations read two different ways: one suppressed the siblings, the other kept
them. The siblings are independent faults and a reader wants both, so they are kept. Depth is
what a structural failure blocks, not breadth.

Ingredients are decoded **before** any recipe, because a recipe cannot be checked against a
catalog that does not yet exist. A skipped ingredient is therefore absent when recipes resolve,
which is the mechanism behind the cascade in `malformed-ingredient.json`.

### Duplicates

An `id` or `name` is **reserved only by an entry that loads**. A malformed entry reserves
nothing, so it can never cost a later valid entry its identity.

Given that, duplication is a fault like any other and **accumulates with the rest**: an entry
that both duplicates a loaded id and carries a bad `category` reports `["category", "id"]`.

This reverses an earlier rule in this contract, which checked duplicates only for otherwise-valid
entries so that a duplicate never appeared beside other faults. That rule protected the right
invariant by the wrong means. What matters is that a malformed entry does not *reserve* an
identity, and reserving is a separate question from reporting — withholding the duplicate from
the report only hides information from whoever has to fix the file.

### Ingredient skips accumulate too

Everything in this section applies to the ingredient channel as well as the recipe channel.
`IngredientSkipRecord.field` is a list, sorted the same way. An ingredient with a blank `name`
and an unknown `category` reports `["category", "name"]`.

This was left implicit and the two platforms split on it — one made both record types lists, the
other only the recipe one. There is no reason for the channels to differ.

### Cascades

A recipe skipped because an ingredient it needs was itself skipped reports **only** the
unresolvable reference — `ingredients[<n>].ingredientId`. It does not carry the ingredient's own
failure. That reason is already on the ingredient channel, and copying it onto every affected
recipe would state one fault many times and invite the two copies to drift.

### Skip reporting

The `field` naming rules from
[001's expectations](../../contracts/expectations.md#field-names-a-path-not-a-field)
apply unchanged, extended with:

Every row names the fixture that asserts it. A rule with no fixture is a rule two
implementations will read two different ways, so `scripts/verify-rule-coverage.py` fails when a
row's fixture is missing or names a file that does not exist. The column is not documentation;
it is the gate's input.

| Failure | contributes to `field` | Asserted by |
|---|---|---|
| Line names an unresolvable ingredient | `ingredients[<n>].ingredientId` | `dangling-reference.json` |
| Line's `preparation` present but empty or whitespace | `ingredients[<n>].preparation` | `multiple-failures.json` |
| Ingredient `category` outside the set | `category` | `malformed-ingredient.json` |
| Ingredient `category` present but blank | `category` | `accumulation-edges.json` |
| Ingredient `id` unreadable | `id` | `malformed-ingredient.json` |
| Ingredient `id` duplicating a **loaded** entry | `id` | `accumulation-edges.json` |
| Ingredient `name` blank, or duplicating another after normalisation | `name` | `accumulation-edges.json` |
| Line's `measure` present but empty or whitespace | `ingredients[<n>].measure` | `multiple-failures.json` |
| Line's `ingredientId` absent or not a well-formed UUID | `ingredients[<n>].ingredientId` | `dangling-reference.json` |
| An entry in the top-level `ingredients` array is not an object | `ingredient` | `malformed-ingredient.json` |
| A line in a recipe's `ingredients` array is not an object | `ingredients[<n>]` | `malformed-ingredient.json` |
| Recipe `ingredients` absent, empty, or not an array | `ingredients` | `accumulation-edges.json` |
| Recipe `id` duplicating a **loaded** recipe | `id` | `accumulation-edges.json` |
| Recipe `name` blank | `name` | `accumulation-edges.json` |
| Recipe `descriptor` blank | `descriptor` | `accumulation-edges.json` |
| Step at index *n* blank or not a string | `steps[<n>]` | `multiple-failures.json` |
| `updatedAt` absent or ill-formed | `updatedAt` | `one-malformed-entry.json` |
| `deletedAt` absent | `deletedAt` | `absent-metadata-key.json` |
| `ownerId` absent | `ownerId` | `absent-metadata-key.json` |

`measure` and `preparation` are both **optional on a line**: an absent key and an explicit
`null` mean the same thing, no measure or no preparation. A key that is *present* but empty or
whitespace-only is a failure, because it is a value somebody wrote rather than one nobody wrote.

This reverses v1, where `measure` was a required key and `null` was how a garnish said "no
measure". That rule was right for v1 -- it let a decoder tell "no measure" apart from a field an
authoring tool had dropped. It does not survive v2, where a line carries two optional fields and
requiring both keys on every line would mean writing `"preparation": null` on every non-garnish
line in the catalog. `specs/contracts/expectations.md` has been corrected to match.

A non-object entry in the **top-level** array reports `ingredient`, by analogy with the
recipe-level `recipe`, and deliberately not `ingredients[<n>]`, which already means a line
inside a recipe. The two arrays share a name and must not share a `field` value.

Ingredient skips use a channel distinct from recipe skips (FR-023), for the reason 001 separated
its two channels: one leaves a usable app and the other changes what the app contains.
