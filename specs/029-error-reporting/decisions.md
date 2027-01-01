# Decisions: Crash and Error Reports (029)

**Owner** is what Collin decided. **Agent** is a call made while specifying, each with its reason, and any can be
overturned. ★ changes what a person sees or what the app promises. The recommended option was taken for each ★, and all
of them are **waiting for Collin**.

## For Collin to review

| # | Call (recommended, taken) | If you pick otherwise |
|---|---|---|
| P3 ★ | **A small About screen**, opened by an (i) button beside Filter on the recipe list, with the version, a short text on what is sent and the privacy policy. Both stores require the policy link inside the app, so V1 needs a place for it with or without Firebase | **Only a link at the end of the recipe list**: no new screen and fewer screenshots change, but it is hard to find under 105 drinks |
| P4 ★ | **The words** of About and the privacy policy, in [about.md](./contracts/about.md). The policy is your statement, and needs a contact address | Any wording, as long as it still says what is sent |

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | Firebase, instead of Sentry or Supabase (2027-01-01) | research R1 |
| O2 | Only error logging and crash reporting before release (2027-01-01) | spec, Out of Scope |
| O3 | Shaped so that extending it later is easy (2027-01-01) | FR-021 to FR-023, research R10 |
| O4 | It should be free (2027-01-01) | SC-006 |
| O5 | The main issue is what he looks at, with sub-issues for the stacked pull requests (2026-12-25) | #314 to #319 |
| O6 | The constitution is amended: crash and error reports in any milestone, and Firebase instead of Supabase for v3 (2027-01-01) | #321, #323, [text](./contracts/constitution-amendment.md) |
| O7 | Reports are on for everyone: no switch, and no question on first launch (2027-01-01, was P2). First chosen with a switch, then "Yes, drop the switch" | FR-014, research R5 and R6 |
| O8 | Both platforms use the same report names and names of details. Only the value of `error` is the platform's own (2027-01-01) | FR-002 |
| O9 | An unknown catalog version's number is in the log and the report (2027-01-01) | FR-006 |
| O10 | Parts 4 and 5 merge together, so About never says something untrue on `main` (2027-01-01) | plan |

## Agent decisions

A9 and A10 were about the switch and went with it.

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
| A11 | Both config files are committed | Firebase says they aren't secret, and Android doesn't build without its file | R7 |
| A12 | One Firebase project now, a second when there is a database | Debug builds send nothing, so it would be empty | R10 |
| A13 | One Firebase file per product and platform, held by a check | It keeps Firebase out of the screens, and leaving it possible | FR-021, R10 |
| A14 | A test build, never released, adds "Test crash" and "Test error" to About | The symbols and the sending can only be proved in a release build | tasks T025 |
| A15 | Symbols upload from every release build except in CI | Forgetting it makes a release's crashes unreadable | R8 |
| A16 | Five parts: spec, constitution, reports without Firebase, About, Firebase | The third needs nothing from Collin. Firebase comes last, so nothing is ever sent before the policy exists | plan |
| A17 | 016 isn't rewritten | Not asked. What it would need is in R11 | R11 |
