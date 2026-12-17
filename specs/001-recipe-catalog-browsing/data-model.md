# Data Model: Recipe Catalog Browsing

**Phase 1 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

The wire format is the contract; see [contracts/](../contracts/). This document describes the
entities and the rules that govern them, independent of either platform's type system.

---

## Catalog

The complete set of drinks shipped with one app version.

| Field | Type | Rule |
|---|---|---|
| `schemaVersion` | integer | Required. Currently `1`. A reader MUST refuse a version it does not know rather than attempt a partial read (FR-017). |
| `recipes` | array of Recipe | Required. May be empty — an empty catalog is a valid document and produces the empty state (FR-006), not the error state. |

**Catalog-level failure** (file absent, unreadable, not valid JSON, unknown `schemaVersion`)
produces the error state (FR-007). It is distinct from an empty catalog, and the two MUST NOT
be collapsed into one state.

---

## Recipe

One cocktail.

| Field | Type | Rule |
|---|---|---|
| `id` | UUID string | Required, unique within the catalog. Stable across app versions — a recipe keeps its id forever. |
| `name` | string | Required, non-empty. |
| `descriptor` | string | Required, non-empty. One short phrase, shown on the card. |
| `ingredients` | array of IngredientEntry | Required, at least one. A drink with no ingredients is malformed. |
| `steps` | array of string | Required, may be empty. Order is array order. Some drinks are genuinely build-in-glass (FR edge case). |
| `updatedAt` | ISO 8601 UTC timestamp | Required. Inert in this slice; present so sync does not force a migration (FR-016). |
| `deletedAt` | ISO 8601 UTC timestamp or null | Required, `null` for every bundled recipe. Soft-delete marker (FR-016). |
| `ownerId` | UUID string or null | Required, `null` meaning "owned by the bundled catalog" (FR-016). |

**Validation**: a Recipe failing any rule above is **skipped**, not fatal (FR-019). The decode
result records the skip (FR-020). Remaining recipes load normally.

**Ordering**: catalog order is presentation order. There is no sort key; the authored sequence
is the intended sequence.

---

## IngredientEntry

One line of a recipe — what goes in, and how much.

| Field | Type | Rule |
|---|---|---|
| `name` | string | Required, non-empty. |
| `measure` | string or null | Optional. `null` for garnishes and rinses. A null measure MUST render as absent, never as an empty row or a placeholder character. |

Order is array order. Entries have no identity of their own; they exist only within a recipe.

---

## SkipRecord

Not part of the wire format. Produced during decoding, returned alongside the valid recipes,
and reported through the injected diagnostics dependency (R2).

| Field | Type | Rule |
|---|---|---|
| `index` | integer | Required, always present. The entry's position in the source array, so an entry too corrupt to identify is still accounted for. |
| `recipeId` | UUID string or null | The id if it was readable; `null` otherwise. |
| `field` | string | The field that failed validation. |
| `reason` | string | Human-readable cause, for diagnostics only — never shown to a person. |

---

## Selection

Not persisted. Held in the state layer.

| Field | Type | Rule |
|---|---|---|
| `selectedRecipeId` | UUID string or null | `null` on launch. On a wide display, `null` renders the "choose a drink" prompt (FR-012), never an arbitrary recipe. |

**Transitions**:

- *Select* — `selectedRecipeId` becomes the chosen id. On a narrow display this also means
  navigating to detail; on a wide display the detail pane swaps in place (FR-008).
- *Deselect / back* — narrow displays return to the list with the prior scroll position
  restored (FR-009). Selection survives a width or posture change (FR-011), so folding a
  device mid-recipe does not lose the reader's place.

**Invariant**: `selectedRecipeId` MUST always be `null` or refer to a recipe that successfully
loaded. A skipped recipe can never be selected, because it is not in the loaded set.
