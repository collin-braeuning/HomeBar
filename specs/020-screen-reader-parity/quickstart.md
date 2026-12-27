# Quickstart: Checking Screen Reader Parity (020)

What to expect in each case is in [spec.md](./spec.md).

## Automated

| Command | Where | Expect |
|---|---|---|
| `make ios-test` | Mac | Passes, `StateAnnouncementTests` included |
| `make android-test` | PC | Passes, `SpokenListTest` and `AccessibilityGateTest` included |
| `make verify-*` and lint | CI | Pass |

## By ear

Tests record what is posted, not what is spoken. These need a person and a device.

1. **VoiceOver, ingredient list**: search for `zzz`. Hear the count, then "No matches". Type another `z`:
   the message isn't repeated.
2. **VoiceOver, ingredient list**: clear the search and turn on `Owned only` with nothing owned. Hear the
   count, then "Your bar is empty".
3. **VoiceOver, both lists**: go to the other destination and back with a message showing. It is spoken
   again.
4. **VoiceOver, launch**: launch with an unreadable catalog. "Error. Couldn't load recipes" is heard over
   the screen's title.
5. **TalkBack, ingredient list**: swipe from the search field. "Filter by category" comes before "Spirit", and
   `Owned only` is still reachable after the last category.
6. **TalkBack, recipe list**: a card with three ingredients ends "…, and …".
7. **VoiceOver, ingredient list**: the category menu reads "Filter by category".
