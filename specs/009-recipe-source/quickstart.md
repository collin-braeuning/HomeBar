# Quickstart: Checking Recipe Source (009)

## Automated (both platforms)

```sh
make verify-catalog verify-references verify-expectations verify-rule-coverage verify-copy   # cloud gates
make ios-test        # Mac: decoder fixtures, formatter cases, detail state
make android-test    # PC: the same
```

Expected: `source-fields.json` loads two recipes and records the five skips in
`contracts/catalog-format-v3-source.md` on both platforms; the formatter tests pass the four rows
in `contracts/copy.md`; every shipped recipe decodes with source `HomeBar`.

Gate check by hand: change one shipped recipe's source to `Homebar` in a scratch copy and run
`python3 scripts/verify-references.py <copy>`; it fails and names the recipe. Revert.

## By hand, iOS (Mac) and Android (PC or emulator)

1. Open the Daiquiri. Scroll to the end: the last line reads `Source: HomeBar` in small
   secondary text, after the steps.
2. Open a recipe with no steps (Old Fashioned, Negroni): the line comes straight after the
   ingredients.
3. Turn on VoiceOver / TalkBack and move to the end: one element, "Source, HomeBar".
4. Largest accessibility text size: the line wraps, nothing truncates.
5. Unfold or use a wide window: the detail pane shows the same line.
6. Recipe list rows and cards show no source.

## Screenshots (merge gate 6)

Regenerate the Old Fashioned detail baselines on both platforms (`make ios-screenshots` on the Mac,
`make android-screenshots` on the PC) and check the new last line in each.
