# Feature Specification: Crash and Error Reports

**Feature Branch**: `029-error-reporting-spec`

**Created**: 2027-01-01

**Status**: Draft

**Input**: Issue #314. Collin, 2027-01-01: "Lets spec out firebase then, but i really only need error logging and crash
reporting before release. Shape it in a way that extending later is easy". Later means login, stored data and sync
between devices. None of those is part of this.

Who decided what is in [decisions.md](./decisions.md).

## Clarifications

### Session 2027-01-01, first run

- Q: Are reports on from the start, or does the app ask first? → A: On for everyone. The app never asks, and it has no
  switch to turn them off.
- Q: Where is the privacy policy? → A: On a new Settings screen, a third tab beside Recipes and Ingredients.
  More can go there later.
- Q: Which of the app's own problem reports are sent? → A: All of them except *orphaned pantry records*, which is about
  what a person owns and isn't a fault.
- Q: What if the same problem keeps happening? → A: Each kind of report is sent once per launch. The phone's log still
  has every one.
- Q: Do builds made while developing send anything? → A: No. Only release builds do.

### Session 2027-01-01, second run

- Q: After a crash, does the app say anything? → A: No. It opens as usual.
- Q: Is Google Analytics part of this? → A: No. Crash reports don't need it, and it collects how people use the app.
- Q: Does a report say who the person is? → A: No, and adding login later doesn't change that without a new decision.
- Q: iOS names a failed save only as `SwiftDataError`. Is that enough to fix one? → A: No. The report also has the system's
  error domain and number, which hold no personal data.

### Session 2027-01-01, third run

- Q: Can text written by the app's own code carry personal data into a crash report? → A: Yes, a crash report includes the
  message of the error that caused it. So no such message may hold anything a person entered or chose.

### Session 2027-01-01, after analyze

- Q: Is the same information sent from both platforms? → A: The report names and the names of the details are the same. Only
  the value of `error` differs, because the two systems raise different errors.
- Q: May a report or a log line have the catalog's version number when the app doesn't know that version? → A: Yes. It is a
  whole number from the app's own file, and it helps with finding the cause.

### Session 2027-01-01, after the Settings tab

- Q: What does the privacy policy say to someone who asks for their reports to be deleted? → A: That reports can't be matched
  to a person, so one person's can't be picked out, and that Google starts deleting all of them after 90 days.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [app-shell](../areas/app-shell.md) | SHL-002, SHL-007, SHL-008, SHL-011, SHL-016, SHL-021 to SHL-025, SHL-029 to SHL-036, SHL-049, SHL-055 to SHL-057 | SHL-001, SHL-004 and SHL-005 (a third destination), SHL-009 (its debug start value), SHL-037 and SHL-038 (a report follows the log line), SHL-039 (causes and operations are closed sets), SHL-040 (delivery is no longer only on the phone) | What is sent and when; the Settings screen; where Firebase may be used |
| [recipes](../areas/recipes.md) | REC-058 | none | none |
| [pantry](../areas/pantry.md) | PAN-049, PAN-060 to PAN-064 | PAN-059 (the error's detail on iOS; what is sent) | none |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | SCI-026 to SCI-037, SCI-040 to SCI-042 | SCI-001, SCI-007, SCI-010, SCI-014 and SCI-015 (the Settings screen and its scenarios), SCI-044, SCI-046 and SCI-058 (one more check; no symbol upload from CI) | The Firebase boundary check |

The shared contract [diagnostics.md](../contracts/diagnostics.md) changes too: its section "Delivery is device-local",
its privacy table, and `TODO(REMOTE_DIAGNOSTICS)`, which this closes.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Find out about a crash (Priority: P1)

Collin opens one dashboard and sees that HomeBar crashed on someone's phone, which version and phone it was, and the line
of code.

**Before:** he finds out only if the person tells him, and then he has no details.

**Why this priority**: A crash is the worst thing the app can do to a person, and today it leaves no trace.

**Independent Test**: Crash a release build of each app on purpose, open it again, and find the crash in the dashboard
with its file and line.

**Acceptance Scenarios**:

1. **Given** a release build, **When** the app crashes and is opened again with a connection, **Then** the
   crash is in the dashboard with the app version, the phone's model and system version, and readable code lines.
2. **Given** a crash with no connection, **When** the app is later opened with one, **Then** the crash is sent then.
3. **Given** a debug build or a test run, **When** it crashes, **Then** nothing is sent.

---

### User Story 2 - Find out about a problem that isn't a crash (Priority: P1)

Collin sees that someone's ingredients couldn't be saved, and what the system said, although the app kept working.

**Before:** the app writes this to the phone's log, which he can't read.

**Why this priority**: These are the failures that lose a person's data without them knowing why.

**Independent Test**: Make each store fail to open in a test. Exactly one report is recorded, with the operation and the
error, and nothing else.

**Acceptance Scenarios**:

1. **Given** a problem in the [reports table](./contracts/error-reports.md#the-reports), **When** it happens, **Then** the
   log line is written as it is today, and one report with that table's name and details follows.
2. **Given** the same kind of problem happens again before the app is closed, **Then** the log has both and no second
   report is sent.
3. **Given** any report, **Then** it holds no ingredient, recipe, favorite, unit, name, identifier or count of them.
4. **Given** a pantry record for an ingredient the catalog no longer has, **Then** it is logged as today and not sent.

---

### User Story 3 - Know what is sent (Priority: P2)

A person opens Settings, reads what the app sends and can open the privacy policy.

**Before:** the app sends nothing, so it says nothing, and it has no privacy policy.

**Why this priority**: Apple and Google both require a privacy policy link inside the app, so V1 can't be released without
one. It comes after stories 1 and 2 only because it exists to explain them.

**Independent Test**: Open Settings from the tab bar and press the link. The published policy opens in the browser.

**Acceptance Scenarios**:

1. **Given** the app on Recipes or Ingredients, in any state, **When** the person chooses Settings in the app's navigation,
   **Then** Settings shows the app's version, what is sent and the privacy policy link.
2. **Given** the person presses the privacy policy link, **Then** it opens in the device's browser.

### Edge Cases

- **A crash while the app is starting**, such as a store that can't open: it is reported, because reporting starts first.
- **The catalog can't be read**: Settings looks and works the same, because it shows nothing from the catalog.
- **Firebase is unreachable, or fails to start**: the app behaves the same and no message shows.
- **A very old phone clock, or no connection for weeks**: reports wait on the phone. Nothing is retried while the person
  waits.
- **A catalog where many entries are skipped**: one report for the first one. All of them are in the log.
- **No browser on the phone**: the privacy policy link does nothing, as a recipe's source link does (REC-058).
- **Largest text size and a half-open foldable**: Settings scrolls and stays clear of the hinge, as every screen does.

## Requirements *(mandatory)*

### Functional Requirements

**What is reported**

- **FR-001**: A release build MUST report every crash, and on Android every time the system says the app stopped
  responding, with the app version, device model, system version and readable code lines.
- **FR-002**: Each diagnostics channel in the [reports table](./contracts/error-reports.md#the-reports) MUST produce the
  report the table gives, with the same report name and the same names of details on both platforms. Each value MUST be the
  same too, except `error`, which is the platform's own (FR-005).
- **FR-003**: Each report name MUST be sent at most once per launch. The phone's log MUST still have every occurrence.
- **FR-004**: The *orphaned pantry record* channel MUST NOT produce a report.
- **FR-005**: A store failure's report MUST name the operation and the error's type and, on iOS, the system error's domain
  and number. The log line gains the same detail.
- **FR-006**: A catalog failure MUST name one of four fixed causes on both platforms, in the log and in the report. An
  unknown version also carries that version, which is always a whole number. Nothing else from the file, and nothing from a
  parser's message, may be in either. *(Android's reason carries the parser's message today.)*

**What is never reported**

- **FR-007**: A report MUST NOT hold anything a person entered, owns or chose, an entry's identifier, a skip's reason, an
  error's message, or the local owner.
- **FR-008**: No crash or error report may be tied to a person. The app MUST NOT give the reporting service a user
  identifier.
- **FR-009**: The text of any error, assertion or precondition that can end the app MUST NOT include anything a person
  entered, owns or chose, or an entry's identifier, because a crash report carries it. This includes text a library makes
  from a value the app gives it, such as the missing key in the error from Kotlin's `getValue`.
- **FR-010**: The app MUST NOT include Google Analytics or any advertising identifier.

**When it is sent**

- **FR-011**: Only release builds MUST send. A debug build, a test, a preview and a screenshot render MUST NOT start the
  reporting service.
- **FR-012**: Reporting MUST start before the app opens a store or reads the catalog.
- **FR-013**: No screen, store or catalog read may wait for reporting. With no connection, or with the service failing or
  not started, the app MUST behave exactly as it does today. With no connection a report waits on the phone. Only when the
  service hasn't started is it dropped, after its log line.

**Settings**

- **FR-014**: Every release build MUST send reports. The app has no switch for it and doesn't ask.
- **FR-015, FR-016**: Removed on 2027-01-01 with the switch they described (decision O7).
- **FR-017**: Settings MUST be the app's third top-level destination, after Recipes and Ingredients, reachable in one press
  from either. Going to it and back MUST keep what the other two hold, as SHL-004 says. The app still opens on Recipes.
- **FR-018**: Settings MUST show the app's version, a short text on what is sent and a link to the privacy policy, in the words
  of [settings.md](./contracts/settings.md).
- **FR-019**: The privacy policy link MUST open the published policy in the device's browser.
- **FR-020**: The privacy policy MUST say what is sent, to whom, for how long it is kept, how to stop it, and that one
  person's reports can't be picked out to delete them (FR-008). It MUST be published before any build that sends reports is
  released.

**Shape for later**

- **FR-021**: No type from Firebase may appear outside the files the [boundary](./contracts/error-reports.md#the-boundary)
  lists. A check MUST fail when one does.
- **FR-022**: Starting Firebase MUST be separate from crash reporting, so that a later part can use the same Firebase
  project without changing how or when reports are sent.
- **FR-023**: Adding a new kind of report MUST need a new row in the reports table and its test on both platforms, and no
  change to the code that sends reports.

### Key Entities

- **Error report**: a name from a fixed list, and a few details, each with a fixed name. It has no free text.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A deliberate crash in a release build of each app is in the dashboard within 10 minutes of opening the app
  again, showing the right file and line.
- **SC-002**: Every report in the table has a test on both platforms that compares its exact name and details. How each
  platform builds the value of `error` has a test of its own there.
- **SC-003**: A recording of the phone's network traffic while a debug build starts, has an error, crashes and starts again
  shows no request to a Google or Firebase address.
- **SC-004**: The median of 10 cold launches of a release build, to the first recipe card, is at most 50 ms slower than
  before, on the same phone.
- **SC-005**: In airplane mode every screen works as before, and a crash from then is in the dashboard after the next
  launch with a connection.
- **SC-006**: It costs nothing at any number of users.

## Assumptions

- V1 is released through the App Store and Google Play by one developer.
- One Firebase project holds both apps. Collin creates it, because creating it means accepting Google's terms.
- The constitution allows it since 5.0.0 ([text](./contracts/constitution-amendment.md)).

## Out of Scope

- A switch to turn reports off, and asking on first launch ([research R5 and R6](./research.md)).
- Login, a database, sync and Firebase's other products.
- Telling the person that their pantry couldn't be saved (#22), and reporting iOS's failed pantry reads (#169).
- Counting visits, screens or taps, and measuring speed.
- Release signing, store listings and uploading the builds.
