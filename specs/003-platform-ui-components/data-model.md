# Data Model: Platform-Native UI Components

**Phase 1 output** | **Date**: 2026-12-20 | **Spec**: [spec.md](./spec.md)

This feature stores nothing, adds no state to any reducer or presenter, and changes no contract
under `specs/contracts/`. There is no persisted entity, no migration and no schema version.

What it does have is a small set of **values**: each component's inputs and the plain value each
derives its semantics and state treatment from (FR-014, research R3/R4). They are listed here
because the tests are written against them.

## State the components read (existing, unchanged)

| Read | iOS | Android | Used for |
|---|---|---|---|
| Selected recipe | `CatalogFeature.State.selectedRecipeID` | `CatalogScreen.State.Loaded.selectedRecipeId` | `isSelected` on the matching card (research R9) |
| Owned ingredients | `IngredientsFeature.State.owned` | `IngredientsScreen.State.Loaded.owned` | `isOwned` on each row |
| Emptiness | `IngredientsFeature.State.emptiness` | `IngredientsScreen.State.Loaded.emptiness` | Which state-message variant shows |
| Load status | `status` on both features | the sealed `State` types | Empty and error messages |

No new field, action or event. Principle V's "every state transition has a test" is therefore
discharged by the existing suites, which must pass unchanged (FR-002).

## Recipe card

**Inputs**: `name`, `descriptor`, `status?`, `lines[]`, `accessibilityLabel`, `isSelected`, `action`
([contracts/components.md](./contracts/components.md#recipe-card)).

**Derived value** (`RecipeCard.Presentation` on iOS, `RecipeCardAppearance` on Android):

| Field | Resting | Selected | Rule |
|---|---|---|---|
| accessibility label | input | input | Never altered by the component |
| selected accessibility state | absent | present | Only when selected (R9) |
| stroke width | 0 | `Stroke.selected` | Non-colour cue (FR-005) |
| container role | `cardContainer` | `cardContainerSelected` | Colour cue, never the only one |
| shows status line | `status != nil` | same | FR-018 |

Pressed (iOS only, in `PressFeedbackStyle.Presentation`): `opacity` = `Press.opacity` while held
else 1; `scale` = `Press.scale` while held **and** motion not reduced, else 1.

## Ingredient row

**Inputs**: `name`, `category`, `isOwned`, `accessibilityLabel`, `actionLabel`, `onToggle`.

**Derived value** (`IngredientRow.Presentation` / `IngredientRowAppearance`):

| Field | Not owned | Owned | Rule |
|---|---|---|---|
| accessibility label | input | input | Never altered |
| action label (hint / click label) | input | input | Never altered |
| indicator | empty glyph | filled glyph | Shape cue (FR-005, FR-019) |
| container role | `rowContainer` | `rowContainerOwned` | Colour cue, never the only one |
| indicator colour role | `indicatorNotOwned` | `indicatorOwned` | |

## State message

**Inputs**: `variant`, `heading`, `body`, `announcement`, `action?` (icon from `variant`).

**Derived value** (`StateMessage.Presentation` / `StateMessageAppearance`):

| Variant | icon | icon role | heading role | semantics mode | live region (Android) | static-text trait (iOS) | action allowed |
|---|---|---|---|---|---|---|---|
| empty | R10 table | `messageIcon` | normal | combine | polite | no | no |
| error | warning | `messageIconError` | `messageHeadingError` | combine | assertive | yes | no |
| noMatches | search | `messageIcon` | normal | contain | polite | no | yes |
| emptyBar | R10 table | `messageIcon` | normal | contain | polite | no | yes |

Validation: an `action` passed with `empty` or `error` is a programming error (iOS
`assertionFailure`, Android `require`), because no shipped message of those kinds has one and
copy.md defines none.

## Tokens

Names, per-platform values and the contrast pairs are in [contracts/tokens.md](./contracts/tokens.md).
Tokens are constants, not state.
