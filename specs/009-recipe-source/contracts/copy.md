# Contract: Screen Copy — Recipe Source (009)

Every new string, written once. `scripts/verify-copy.py` checks the fixed strings here on both
platforms once this file is added to its list, which happens with the strings themselves (tasks T012, T014).

## Recipe detail, source line

The last element of recipe detail (spec FR-006). Built from the recipe's `source`; each part in
square brackets is left out, with its punctuation, when the field is absent. A recipe with no
`source` has no line.

```text
Visible:  Source: <name>[ (<edition>)][ · <collection>]
Spoken:   Source, <name>[, <edition>][, <collection>]
```

Written as a block rather than a table row on purpose: `verify-copy.py` checks two-column table
rows, and these are formats a formatter produces, asserted by the cases below, not literal strings
to find in the source.

The separator is U+00B7 MIDDLE DOT with one space either side. Field text is shown exactly as the
catalog has it: no trimming beyond what the decoder already refuses, no case change.

| `source` | Visible | Spoken |
|---|---|---|
| `{ "name": "HomeBar" }` | `Source: HomeBar` | `Source, HomeBar` |
| `{ "name": "IBA Official Cocktails", "edition": "2023" }` | `Source: IBA Official Cocktails (2023)` | `Source, IBA Official Cocktails, 2023` |
| `{ "name": "IBA Official Cocktails", "collection": "New Era Drinks" }` | `Source: IBA Official Cocktails · New Era Drinks` | `Source, IBA Official Cocktails, New Era Drinks` |
| all three | `Source: IBA Official Cocktails (2023) · The Unforgettables` | `Source, IBA Official Cocktails, 2023, The Unforgettables` |

These four rows are the cases each platform's formatter test asserts.

A `url` never changes these words. It makes the whole line a link: iOS adds the link trait, which
VoiceOver announces. Android announces it as a link too, or, if Compose offers no way to do that for
the whole line, uses the click label `open link`, so TalkBack says "double tap to open link".

## Fixed strings

| Key | String |
|---|---|
| iOS `Copy.Source.label`, Android `recipe_detail_source_label` | `Source` |

The visible `: ` and spoken `, ` after the label, the brackets and the middle dot are formatting,
written in the one formatter per platform, not translated strings. The app is English only.
