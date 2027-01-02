# Decisions: Crash and Error Reports (029)

**Owner** is what Collin decided. **Agent** is a call made while specifying, each with its reason, and any can be
overturned. Nothing is waiting for Collin except reading the privacy policy before it is published (T018).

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
| O10 | Parts 4 and 5 merge together, so Settings never says something untrue on `main` (2027-01-01) | plan |
| O11 | A Settings tab, the third destination, with the privacy policy, what is sent and the version (2027-01-01, was P3). An (i) button or a gear opening a sheet was offered. He expects more to go there later | FR-017 |
| O12 | The policy's contact is an e-mail address, the one in [settings.md](./contracts/settings.md), "for now" (2027-01-01, was P4; changed to his development address the same day). The drafted words stand until he changes them | FR-018, FR-020 |
| O13 | The policy doesn't offer to delete one person's reports, because they can't be matched to a person (2027-01-01). Showing the installation's number in Settings was offered | FR-020, FR-008 |
| O14 | Firebase's two config files stay out of the repository. A clone and CI build without them, and without reports (2027-01-01, was A11) | research R7 |

## Agent decisions

A9 and A10 were about the switch and went with it. A11 committed the config files, and O14 replaced it.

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
| A12 | One Firebase project now, a second when there is a database | Debug builds send nothing, so it would be empty | R10 |
| A13 | One Firebase file per product and platform, held by a check | It keeps Firebase out of the screens, and leaving it possible | FR-021, R10 |
| A14 | A test build, never released, adds "Test crash" and "Test error" to Settings | The symbols and the sending can only be proved in a release build | tasks T025 |
| A15 | Symbols upload from every release build except in CI | Forgetting it makes a release's crashes unreadable | R8 |
| A16 | Five parts: spec, constitution, reports without Firebase, Settings, Firebase | The third needs nothing from Collin. Firebase comes last, so nothing is ever sent before the policy exists | plan |
| A17 | 016 isn't rewritten | Not asked. What it would need is in R11 | R11 |
