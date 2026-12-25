# Contract: The Cocktail Editor

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) (FR-007 to FR-015, FR-022 to FR-028,
FR-032) | **Research**: [R7](../research.md#r7--the-editors-state),
[R8](../research.md#r8--choosing-an-ingredient), [R14](../research.md#r14--accessibility-and-layout)

Behaviour shared by both platforms. Chrome is each platform's own (Principle III): iOS presents
the editor as a sheet with Cancel and Save in its navigation bar; Android pushes a full-screen
destination with a `TopAppBar` (back arrow, Save action).

## Fields and limits

| Field | Required | Limit | Notes |
|---|---|---|---|
| Name | yes | 1–60 characters after trimming | Focused when a new editor opens |
| Description | no | 0–80 characters after trimming | One line. Shown on the card under the name |
| Ingredient lines | at least 1 | at most 20 | Add ingredient is hidden at 20 |
| Line: ingredient | yes | from the catalog | Chosen with the picker; can be changed by tapping it |
| Line: measure kind | yes | `ml`, `oz`, `dashes`, `count`, `none` | New lines start at `oz` for someone who reads in oz or parts, `ml` for someone who reads in ml |
| Line: amount | unless `none` | `amount-entry.md` | Decimal keypad that also allows `/` and space where the platform can (otherwise the full keyboard) |
| Line: preparation | no | 1–30 characters after trimming | Placeholder `peel, wheel, leaves…` |
| Line: optional | no | switch | Off by default |
| Steps | no | at most 30 non-empty lines, each at most 300 characters after trimming | Multi-line box, grows with its text |
| Photo (US3) | no | one | Add / Replace / Remove |

Character counts are of user-perceived characters (Swift `Character`, Android
`BreakIterator` grapheme count), so `Piña` is 4 on both platforms.

## Validation

`validate(draft, catalogIngredientIds) -> [DraftProblem]`, a pure function on both platforms,
cases in `specs/contracts/fixtures/authoring/draft-cases.json` (`draftContractVersion: 1`). It
runs when Save is tapped; problems show beside their fields and the first is announced. After a
failed Save, each problem clears as soon as its field is edited into a valid state (re-validated
on every change from then on). Problems in field order: name, description, lines (in order: the
ingredient, then the amount, then the preparation), the line count, steps.

## Ingredient picker

- Candidates: the loaded catalog's ingredients, never a display-only orphan ingredient.
- Query: matched with 002's `normalizeIngredientName` and containment; empty query lists all.
- Order: normalised name, then id. At most 50 shown, with `Keep typing to see more` beneath when
  more match.
- Each result shows the name and its category's display name; spoken `Gin, Spirit`.
- The result count is announced when it changes (`12 ingredients`, `1 ingredient`) and the empty
  copy when none match.
- Choosing a result sets the line's ingredient (a new line, or the one being changed) and returns
  focus to that line's amount field.

## Leaving

| Situation | Result |
|---|---|
| Cancel / back with no changes | Closes. No question |
| Cancel / back with changes | `Discard changes?` — `Discard` closes and throws away the draft (and any unsaved photo file); `Keep editing` stays |
| Save, valid, new cocktail | Saves; closes; opens the new cocktail's recipe screen (selected in two-pane) |
| Save, valid, existing cocktail | Saves; closes; the recipe screen shows the change |
| Save, invalid | Stays; problems shown; first announced |
| Save fails | Stays; every field as typed; save error copy shown and announced; Save can be tapped again |
| Delete cocktail (US2) | Confirmation naming the cocktail: `Delete cocktail` / `Cancel`. Confirmed: soft-deletes, closes the editor and the recipe screen, clears the selection |

"Changes" means the normalised draft differs from what was opened (a new editor compares against
an empty draft), so typing a character and deleting it is not a change.

While a save is in flight, Save is disabled and shows progress; a second tap does nothing.

## Accessibility

- Every field has a visible label used as its accessible name; required fields say so in their
  label (`Name (required)`).
- An error is attached to its field and read with it; the first error after a failed Save is
  announced (iOS `AccessibilityNotification.Announcement`, Android `liveRegion` / announce).
- Each line is a group named `<ingredient>, <amount and unit spoken as 008's units.md>,
  Optional` with custom actions `Move up`, `Move down` (US2, only where applicable) and `Remove`.
- The measure kind control announces its selected value (`Measure, ounces`).
- The steps box is announced as `Steps, one per line`.
- Everything works at the largest text size: the line's controls wrap onto further rows, never
  truncate the ingredient name.

## Layout

- One column, at most 640 pt / dp wide, centred when the window is wider (never stretched across
  an expanded window).
- On a foldable open flat with a vertical hinge, the column sits in one pane and never under the
  hinge or a reserved region (iOS `ReservedRegion` / `onHingeChange`; Android `FoldingFeature`).
  Layout decisions follow window size and posture, never device identity.
- iOS: on regular width the sheet uses page sizing; the picker is a sheet over the editor.
- Android: the picker's drop-down sits under its field and is limited to the space above the
  keyboard.
