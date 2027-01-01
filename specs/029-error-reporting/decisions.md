# Decisions: Crash and Error Reports (029)

**Owner** is what Collin decided. **Agent** is a call made while specifying, each with its reason, and any can be
overturned. ★ changes what a person sees or what the app promises. The recommended option was taken for each ★, and all
of them are **waiting for Collin**.

## For Collin to review

| # | Call (recommended, taken) | If you pick otherwise |
|---|---|---|
| P1 ★ | **The constitution is amended** to allow crash and error reports in any milestone, and to name Firebase instead of Supabase for v3. [Proposed text](./contracts/constitution-amendment.md) | **Only the first half**: Supabase stays named until sign-in is specified again. **Neither**: this can't merge |
| P2 ★ | **Reports are on, with a switch to turn them off.** You get nearly every report, and nobody is interrupted. Read strictly, Apple's rule also asks for consent, even for anonymous data | **Ask on first launch**: the safest reading of the rules, but you hear only from people who agree, and the app's first screen becomes a question |
| P3 ★ | **A small About screen**, opened by an (i) button beside Filter on the recipe list, with the version, the switch and the privacy policy. Both stores require the policy link inside the app, so V1 needs a place for it with or without Firebase | **No switch**: About has only the version and the link. Less to build, but nobody can turn reports off, which Apple's rule asks for. **Another place**, such as the end of the list: fewer screenshots change, but it is hard to find under 105 drinks |
| P4 ★ | **The words** of About and the privacy policy, in [about.md](./contracts/about.md). The policy is your statement, and needs a contact address | Any wording, as long as it still says what is sent |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Firebase, instead of Sentry or Supabase (2027-01-01) | research R1 |
| O2 | Only error logging and crash reporting before release (2027-01-01) | spec, Out of Scope |
| O3 | Shaped so that extending it later is easy (2027-01-01) | FR-021 to FR-023, research R10 |
| O4 | It should be free (2027-01-01) | SC-006 |
| O5 | The main issue is what he looks at, with sub-issues for the stacked pull requests (2026-12-25) | #314 to #319 |

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A1 | No Google Analytics | Not required, and it collects how people use the app | FR-010, R2 |
| A2 | Reports are made from the existing diagnostics channels | Every problem already passes there once, with a test double | R4 |
| A3 | Orphaned pantry records aren't sent | They say something about what a person owns, and they aren't a fault | FR-004 |
| A4 | Each report name once per launch | Crashlytics keeps only eight per launch | FR-003, R3 |
| A5 | Names and details come from fixed lists, never free text | Free text is how personal data gets out | FR-007, R4 |
| A6 | Android's catalog reason becomes one of four fixed causes | Today it holds the parser's message, which `diagnostics.md` already rules out | FR-006, R4 |
| A7 | iOS adds the system error's domain and number, in the log too | `SwiftDataError` alone can't be acted on | FR-005, R4 |
| A8 | Debug builds and tests never start Firebase | Development would fill the dashboard, and tests must not use the network (constitution V) | FR-011 |
| A9 | Turning reports off also deletes those waiting, and so does turning them on again | Otherwise Crashlytics sends what happened while it was off | FR-015, R6 |
| A10 | The choice is kept in `UserDefaults` / `SharedPreferences`, not in a store | It is needed before any store opens, and is about the phone, like the local owner (SHL-049) | FR-016 |
| A11 | Both config files are committed | Firebase says they aren't secret, and Android doesn't build without its file | R7 |
| A12 | One Firebase project now, a second when there is a database | Debug builds send nothing, so it would be empty | R10 |
| A13 | One Firebase file per product and platform, held by a check | It keeps Firebase out of the screens, and leaving it possible | FR-021, R10 |
| A14 | A test build, never released, adds "Test crash" and "Test error" to About | The symbols and the sending can only be proved in a release build | tasks T025 |
| A15 | Symbols upload from every release build except in CI | Forgetting it makes a release's crashes unreadable | R8 |
| A16 | Five parts: spec, constitution, reports without Firebase, About, Firebase | The third needs nothing from Collin. Firebase comes last, so nothing is ever sent before the switch and the policy exist | plan |
| A17 | 016 isn't rewritten | Not asked. What it would need is in R11 | R11 |
