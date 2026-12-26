# Contract: Screen Copy — Recipe Quantity (014)

Every new string, written once, in 008's tone. `scripts/verify-copy.py` checks every string here on
both platforms once this file is added to its `COPY_FILES` list (task T012). Measure text and its
spoken forms are computed (008's `units.md`, version 3), not here.

## Recipe detail: quantity

| Element | String |
|---|---|
| Quantity control, accessible name | `Quantity` |
| Decrease button, accessible name | `Decrease quantity` |
| Increase button, accessible name | `Increase quantity` |
| Quantity value, spoken, one | `1 drink` |
| Quantity value, spoken, more than one | `<n> drinks` |

One string per row, because `verify-copy.py` skips a row holding more than one. `<n>` is the
quantity in ASCII digits, never a locale-aware formatter.

**What is drawn**: the two buttons are icons with no visible text (iOS SF Symbols `minus` and
`plus`; Android a drawable minus, `ic_remove.xml`, and Material `Add`), and between them only the number, `1` to `4`, in
ASCII digits. The number is not read on its own: assistive technology gets it as the control's
value in the spoken form above.

**What is announced** (FR-009):

- The control as a whole: `Quantity`, value `2 drinks`.
- Each button: its name, the current value (`Increase quantity, 3 drinks`), so activating it
  announces the new value; at a limit, the platform's own unavailable state (iOS "dimmed", Android
  "disabled").

## Unchanged

008's unit control strings (`Units`, `ml`/`oz`/`parts`, `Milliliters`/`Ounces`/`Parts`), 004's
`(Optional)`, and 001's `Ingredients` and `Steps` headings are reused as they are.
