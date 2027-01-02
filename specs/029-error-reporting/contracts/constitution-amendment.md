# Proposed Constitution Amendment

**Status: approved by Collin on 2027-01-01 and merged as #321 (5.0.0).** It went in with the words "a person can turn it
off". He dropped the switch the same day, and #323 (6.0.0), also merged, took them out. The text below is without them. The
constitution is the text that counts, not this file.

## Why it is needed

Three parts of 4.2.0 stand in the way of crash reports in V1:

1. "**Prohibited without a constitutional amendment:** … network dependencies in v1 or v2 code paths".
2. Principle VII fixes what each milestone holds, and crash reporting is recorded as v3 (`TODO(REMOTE_DIAGNOSTICS)`).
3. "**Backend (v3 only).** Supabase".

Principle IV needs no change: no feature waits for the network.

## The two questions

**A. Allow crash and error reports in any milestone?** Recommended: yes. This feature can't merge without it.

**B. Name Firebase instead of Supabase for v3?** Recommended: yes, in the same amendment. Collin chose Firebase for login,
data and sync too, and leaving Supabase there would have the app use one service while its rules name another. The change
names Firebase Authentication but not which Firebase database, because the sync spec should choose that.

If the answer to B is "not yet", drop the second replacement below. Part A stands on its own.

## Proposed text

**Principle VII**, after the three milestones:

> - Crash and error reporting belongs to no milestone and MAY ship in any of them. It reports on the app, adds nothing a
>   person uses, and MUST follow `specs/contracts/diagnostics.md`.

**Technology Stack**, replacing the "Backend (v3 only)" paragraph:

> **Crash and error reports.** Firebase Crashlytics, without Google Analytics. Only release builds send, and a report
> never holds the person's data.
>
> **Backend (v3 only).** Firebase: Authentication, and the Firebase database that the sync spec names. Its security rules
> are part of the data contract and MUST be specified and tested, not improvised. Merge and conflict-resolution rules MUST
> be specified before any sync code is written. CloudKit is prohibited: it would make the account single-platform and
> defeat the project's premise.
>
> **Firebase stays at the edge.** No Firebase type may reach a reducer, a presenter or a view. The files that may import
> it MUST be listed in `specs/contracts/diagnostics.md`, and a check MUST enforce the list.

**The prohibited list**: "network dependencies in v1 or v2 code paths" becomes

> network dependencies in v1 or v2 code paths, except sending crash and error reports, which nothing may wait for

## Version

5.0.0, then 6.0.0 for #323. It loosens a prohibition and replaces a pinned technology, and 2.0.0 and 3.0.0 set the precedent that recording a
loosening as MINOR understates it.

## What it doesn't touch

- No code uses Supabase today, so nothing needs migrating.
- Feature 016 (sign-in, #63, draft PR #92) is written for Supabase and would need changes:
  [research R11](../research.md#r11--what-016-sign-in-would-need-to-change).
