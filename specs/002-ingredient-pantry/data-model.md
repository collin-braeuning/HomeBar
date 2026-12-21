# Data Model: Ingredient Catalog & Pantry

**Phase 1 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

The wire format is the contract; see [contracts/catalog-format-v2.md](./contracts/catalog-format-v2.md).
This document describes the entities and the rules governing them, independent of either
platform's type system. It extends [001's data model](../001-recipe-catalog-browsing/data-model.md)
rather than replacing it; entities unchanged from v1 are not restated.

Two tiers appear here and MUST NOT be conflated (Principle IV). **Catalog** entities are
bundled, read-only, and never written. **Pantry** entities are user-owned, written locally, and
carry sync-ready identity from the first write.

---

## Catalog (changed)

| Field | Type | Rule |
|---|---|---|
| `schemaVersion` | integer | Required. Now `2`. A reader MUST refuse a version it does not know rather than attempt a partial read (FR-007). |
| `ingredients` | array of Ingredient | **New.** Required. May be empty, which produces the ingredient empty state (FR-010), not an error. |
| `recipes` | array of Recipe | Required. Unchanged in meaning; ingredient lines changed in shape. |

**Referential integrity** is a property of the document, enforced at build time (FR-021): every
`ingredientId` in every recipe line MUST name an entry in `ingredients`. The converse does
**not** hold — an ingredient no recipe references is valid (FR-029), and the gate MUST NOT fail
on one.

---

## Ingredient (new)

One thing that goes in a drink, named once for the whole app.

| Field | Type | Rule |
|---|---|---|
| `id` | UUID string | Required, unique within the catalog. Stable across app versions forever — a pantry record written today references it next year. |
| `name` | string | Required, non-empty. The canonical display name, used everywhere the ingredient appears (FR-006). Unique within the catalog after normalisation, so the catalog cannot contain "Bourbon" and "bourbon" as two entries. |
| `category` | IngredientCategory | Required. Exactly one. |

**Validation**: an Ingredient failing any rule is **skipped**, not fatal (FR-023), on the same
terms 001 established for recipes. The skip is recorded on a channel distinct from recipe skips.

**Consequence of a skip**: a skipped ingredient leaves every recipe referencing it with a
dangling reference, so those recipes are skipped too (see Recipe below). This cascade is
intentional and is why FR-021's build-time gate exists — at runtime it should be unreachable.

**Ordering**: catalog order is authored order. Presentation order is by `name`, ascending, under
the same normalisation the filter uses, so that the list reads alphabetically regardless of how
the file is authored.

---

## IngredientCategory (new)

A closed set of eight values. Adding a ninth is a format change, not a data change.

| Value | Covers |
|---|---|
| `spirit` | Base distillates — whiskey, gin, rum, tequila, brandy, vodka |
| `liqueur` | Sweetened, flavoured spirits — Campari, Chartreuse, curaçao, amaro |
| `mixer` | Non-alcoholic liquids that are not juice or syrup — soda water, tonic, cola |
| `juice` | Pressed fruit and vegetable juices |
| `syrup` | Sweeteners in any form — simple syrup, orgeat, grenadine, sugar, honey |
| `bitters` | Aromatic bitters and tinctures, dashed rather than poured |
| `garnish` | Things placed on or in the drink rather than mixed — peels, cherries, mint |
| `other` | Everything else — egg white, salt, cream, ice when a recipe names it |

A value outside this set makes the ingredient malformed, and it is skipped (FR-023). Unknown
values are **not** coerced to `other`: silently reclassifying an ingredient the authoring tool
got wrong is how a category filter starts lying.

---

## Recipe (changed)

Unchanged from [001](../001-recipe-catalog-browsing/data-model.md#recipe) except for
`ingredients`.

| Field | Change |
|---|---|
| `ingredients` | Now an array of **RecipeIngredientLine** (below) rather than an array of name/measure pairs. |

**Validation, extended**: in addition to 001's rules, a Recipe is **skipped** if any of its
ingredient lines names an `ingredientId` not present in the catalog's `ingredients` array. The
`SkipRecord` for this case sets `field` to `ingredients[<n>].ingredientId`, naming the offending
line, so the diagnostic identifies the dangling reference rather than merely the recipe.

Rendering the recipe with the unresolvable line omitted was considered and rejected: a cocktail
presented with a missing ingredient is a wrong recipe shown as a right one, which is worse than
a recipe that is absent.

---

## RecipeIngredientLine (new — replaces IngredientEntry)

One line of a recipe: which ingredient, how much, and where in the order.

| Field | Type | Rule |
|---|---|---|
| `ingredientId` | UUID string | Required. MUST resolve to an entry in `ingredients`. |
| `measure` | string or null | Optional, unchanged from v1. `null` for garnishes and rinses, and MUST render as absent — never an empty row, a dash, or the string "null". |
| `preparation` | string or null | Optional. The form the ingredient takes in *this* recipe — `peel`, `wedge`, `wheel`, `twist`, `slice`, `leaves`, `sprig`, `cube`, `rim`. `null` when the ingredient goes in as itself. Renders as absent when null, on the same terms as `measure`. |

Order is array order. Lines have no identity of their own; they exist only within a recipe.

**The measure belongs to the line, not the ingredient** (FR-005). 60 ml of bourbon is a fact
about an Old Fashioned. The same ingredient carries a different measure in every recipe that
uses it, which is precisely why the name was worth normalising and the measure was not.

**Display**: a line renders as `measure`, then the resolved ingredient's canonical `name`, then
`preparation` — each omitted when absent, separated by single spaces. `60 ml Bourbon`,
`Orange peel`, `1 Sugar cube`, `8 Mint leaves`. The name shown on a recipe therefore comes from
the ingredient catalog, which is what makes FR-006 true by construction rather than by authoring
discipline, while the preparation stays with the recipe that calls for it.

**Why `preparation` is not folded into `measure`**: the render order is measure-then-name, so
`Orange` with a measure of `1 peel` would read "1 peel Orange". FR-008 requires the recipe
screens to be unchanged by this feature, and three fields in this order reproduce every v1 line
exactly. The field exists to satisfy a requirement, not to add expressiveness.

---

## PantryRecord (new — user-owned tier)

The record that a person owns an ingredient. The first user-owned data in this project, and the
first place Principle IV's requirements bind to real rows.

| Field | Type | Rule |
|---|---|---|
| `id` | UUID | Required, primary key, generated at creation and never reused. Distinct from `ingredientId` — see the invariant below. |
| `ingredientId` | UUID | Required. References exactly one Ingredient. Not a foreign key the store enforces: the catalog is not in the database, and a record may outlive the ingredient it names (FR-018). |
| `ownerId` | UUID | Required, **never null** (FR-019a). The local owner identifier, generated once on first launch. |
| `updatedAt` | timestamp, UTC | Required. Set on creation and on every subsequent change, including soft deletion and revival. |
| `deletedAt` | timestamp, UTC, or null | Required. `null` means owned. Non-null means the person unmarked it (FR-019). |

**Owned** is defined as: a record exists for this `(ownerId, ingredientId)` with `deletedAt` null.
Absence of a record and a soft-deleted record are both "not owned" to the person, and MUST be
indistinguishable in the interface. They differ only to a future sync, which is the entire reason
the distinction is stored.

### Invariant

**At most one record per `(ownerId, ingredientId)` where `deletedAt` is null** (FR-020). Enforced
by the store, not by the caller.

This is why `id` is its own column rather than `ingredientId` serving as the key. A re-marked
ingredient MUST revive its existing record — clear `deletedAt`, bump `updatedAt` — rather than
insert a second one, so that a later sync sees one row with a history instead of two rows
disagreeing. A toggle tapped twice quickly must converge on the last action and leave one record;
this is a correctness requirement on the store's write path, not a UI concern.

### Transitions

| From | Action | To |
|---|---|---|
| No record | Mark | Insert: new `id`, `deletedAt` null, `updatedAt` now |
| Record, `deletedAt` null | Unmark | Same `id`, `deletedAt` now, `updatedAt` now |
| Record, `deletedAt` non-null | Mark | Same `id`, `deletedAt` null, `updatedAt` now — **revival, never insert** |
| Record, `deletedAt` null | Mark (no-op) | No write, no `updatedAt` bump. Marking what is already marked is not a change |
| Record, `deletedAt` non-null | Unmark (no-op) | No write |

The two no-op rows matter for sync: bumping `updatedAt` without a state change would make a
no-op win a last-write-wins merge against a real change from another device.

### Orphaned records

A record whose `ingredientId` is no longer in the catalog (the app updated and the ingredient
was removed). Required behaviour (FR-018): it MUST NOT appear in the list, MUST NOT be rendered
as a nameless row, MUST NOT be deleted, and MUST be reported through diagnostics on its own
channel. It is retained because deleting it would destroy information a future catalog version,
or a future sync, could still reconcile — and because an app update is not a user action, so it
must not silently discard what the person recorded.

---

## LocalOwner (new)

| Field | Type | Rule |
|---|---|---|
| `ownerId` | UUID | Generated once, on first launch, stored outside the pantry store (research R6). Never null, never shared across installations, never regenerated while the app remains installed. |

Read through its own injectable dependency so a test can pin it; FR-020's invariant cannot be
asserted without a fixed owner.

---

## FilterCriteria (new — transient)

Not persisted (FR-016). Held in the state layer and reset on launch.

| Field | Type | Rule |
|---|---|---|
| `query` | string | The raw text as typed, stored unnormalised. Normalisation happens at comparison time, per [contracts/filtering.md](./contracts/filtering.md), so the field always reflects exactly what is in the text box. |
| `categories` | set of IngredientCategory | Empty means no category restriction — **not** "no categories match". |
| `ownedOnly` | boolean | `false` means no ownership restriction. |

**Composition**: an ingredient is shown when it satisfies *every* active criterion (FR-015).
An empty `query`, an empty `categories`, and `ownedOnly` false each impose no restriction, so the
default state shows the whole catalog.

**Derived state, not stored**: the visible ingredient list is computed from the catalog, the
pantry, and these criteria. It MUST NOT be stored as a second source of truth — Principle II.

### The five distinguishable presentations (FR-010, SC-008)

| State | Condition | Must say |
|---|---|---|
| Populated | Catalog loaded, at least one ingredient visible | — |
| Empty catalog | Catalog loaded, `ingredients` empty | The app knows no ingredients |
| Unreadable catalog | Catalog-level decode failure | A clear, non-fatal error, never presented as emptiness |
| Nothing matched | Catalog non-empty, filters active, nothing visible | Nothing matched the filters, with a way to clear them |

The fifth is the owned filter over an empty pantry: when `ownedOnly` is the reason nothing is
visible and the person owns nothing at all, the message says their bar is empty rather than that
nothing matched. The condition is `ownedOnly && pantry is empty`.

Modelling it as a distinct message rather than a distinct state is still correct here — it is a
branch of *Nothing matched*, not a sixth row in the table above. What FR-010 and SC-008 require is
that its **presentation** be distinct and that an automated test assert it, which a branch
satisfies as well as a state does. The count of five is a count of presentations a person can
distinguish, not of enum cases.
