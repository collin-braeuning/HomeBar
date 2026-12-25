# Quickstart: Checking the IBA Catalog (010)

## Automated

```sh
python3 scripts/convert-iba-catalog.py --check     # catalog matches what the data files produce
make verify-catalog verify-references verify-expectations verify-rule-coverage verify-unit-coverage verify-copy
make ios-test        # Mac
make android-test    # PC
```

## By hand, both platforms

1. The recipe list has 90 drinks, A to Z under Ready and Not yet; no Gin and Tonic, Gimlet or Tom Collins.
2. Old Fashioned: `45 ml Bourbon`, `1 Sugar cube`, `A few dashes of Angostura bitters`, Orange
   (slice) and Cocktail cherry marked Optional; steps mention rye; source line reads
   `Source: IBA Official Cocktails (2023)`, and a tap on it opens the IBA's cocktail list in the browser.
3. Last Word in oz: four `¾ oz` lines. In parts: four `1 part`.
4. Tuxedo: `½ barspoon Maraschino liqueur`, `¼ barspoon Absinthe`, the same in oz and parts.
5. Mojito: `Top with Soda water`.
6. VoiceOver / TalkBack on the Penicillin: `22.5 ml` read as "22 and a half milliliters".
7. With a pantry from before the update: marked ingredients that carry over are still marked.
8. The app bundle contains the third-party notices file, with the line saying HomeBar isn't
   affiliated with the IBA.

## Screenshots

Re-render every recipe scenario on both platforms (`make ios-screenshots`,
`make android-screenshots`, `make screenshots-copy`).
