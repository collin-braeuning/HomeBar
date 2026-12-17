# Known gaps

These are not merge gate 6 screenshots. Gate 6 asks for current screenshots of each
*shipped* screen; the images here record work that has **not** been done, so that an
issue can point at evidence instead of prose.

- `android-expanded-recipes.png` — the recipe list at 1333dp. It renders as a single
  full-width column with most of the window empty, because 001's US3 (the adaptive
  two-pane layout) was never built: tasks T043–T053 were left unchecked when 001
  merged. Compare `../android-expanded-ingredients.png`, the same window width, where
  the ingredient grid uses four columns. Tracked as issue #7.
