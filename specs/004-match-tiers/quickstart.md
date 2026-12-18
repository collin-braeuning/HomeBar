# Quickstart: Match Tiers & the "Almost Make" List

How to check this feature works, by phase.

## Engine phase (no pantry UI needed)

```sh
make verify-match-coverage   # every fixture case is named in both engine suites
make android-test            # includes MatchEngineTest
make ios-test                # includes MatchEngineTests (needs a Mac)
```

Expected: every case in `specs/contracts/fixtures/match/match-cases.json` passes on both
platforms. To see the garnish setting matter, read the `optional-garnish-does-not-block` and
`strict-policy-garnish-blocks` cases side by side: same pantry, opposite results.

## Flipping the garnish default (decided: optional)

Change one constant per platform and nothing else:

- iOS: `MatchPolicy.default` in `ios/HomeBar/Sources/Match/MatchPolicy.swift`
- Android: `MatchPolicy.DEFAULT` in `android/app/src/main/kotlin/com/homebar/match/MatchPolicy.kt`

The fixture tests pass either way, because each case states its own policy.

## UI phase (after 002 US2 lands)

1. Launch with an empty pantry. Every recipe is listed; nothing is under Ready to make; the
   empty-pantry note shows.
2. On Ingredients, mark Gin, Campari, Sweet vermouth. Back on Recipes: Negroni under Ready to
   make; Boulevardier under One ingredient away, "Needs Bourbon".
3. Mark Bourbon. Boulevardier moves to Ready to make without a reload; if it was selected on a
   two-pane layout, its detail stays open.
4. Open the Negroni detail without owning Orange. The orange peel line reads Optional and Not in
   your bar; the status reads You can make this.
5. VoiceOver / TalkBack: each group header and each row's status is read in words.
