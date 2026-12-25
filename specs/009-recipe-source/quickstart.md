# Quickstart: Checking Recipe Source (009)

## Automated (both platforms)

```sh
make verify-catalog verify-references verify-expectations verify-match-coverage \
     verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios   # cloud gates
make lint            # SwiftLint and ktlint
make ios-test        # Mac: decoder fixtures, formatter cases, detail state
make android-test    # PC: the same
```

Expected: `source-fields.json` loads three recipes and records the five skips in
`contracts/catalog-format-v4.md` on both platforms; `v3-document.json` is refused; the formatter tests pass the four rows
in `contracts/copy.md`; every shipped recipe decodes with source `HomeBar`.

Gate check by hand: change one shipped recipe's source to `Homebar` in a scratch copy and run
`python3 scripts/verify-references.py <copy>` (T004 adds the path argument; without one it checks the
two shipped copies); it fails and names the recipes. Delete the scratch copy.

## By hand, iOS (Mac) and Android (PC or emulator)

1. Open the Daiquiri. Scroll to the end: the last line reads `Source: HomeBar` in small
   secondary text, after the steps.
2. Open a recipe with no steps (Old Fashioned, Negroni): the line comes straight after the
   ingredients.
3. Turn on VoiceOver / TalkBack and move to the end: one element, "Source, HomeBar".
4. Largest accessibility text size: the line wraps, nothing truncates.
5. Unfold or use a wide window: the detail pane shows the same line.
6. Recipe list rows and cards show no source.
7. With a `url` added to one recipe in a local build only: the line is underlined, a tap on any part
   of it opens the browser at that address, and VoiceOver / TalkBack announces a link. In airplane
   mode the browser reports the problem and HomeBar is unaffected on return.

## Screenshots (merge gate 6)

Regenerate the four recipe-detail scenarios (`recipe-detail`, `-matched`, `-ml`, `-parts`) at both
sizes on both platforms (`make ios-screenshots` on the Mac, `make android-screenshots` on the PC),
and the iPhone Duo detail shots (`make ios-screenshots-duo`). Check the new last line in each image
that reaches the end of the recipe.
