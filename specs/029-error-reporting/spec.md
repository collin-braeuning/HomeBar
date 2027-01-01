# Feature Specification: Crash and Error Reports

**Feature Branch**: `029-error-reporting-spec`

**Created**: 2027-01-01

**Status**: Draft

**Input**: Issue #314. Collin, 2027-01-01: "Lets spec out firebase then, but i really only need error logging and crash
reporting before release. Shape it in a way that extending later is easy". Later means login, stored data and sync
between devices. None of those is part of this.

★ marks an answer that Collin hasn't confirmed. The recommended answer was taken so the spec could be finished.
They are listed in [decisions.md](./decisions.md).

## Clarifications

### Session 2027-01-01, first run

- Q: Are reports on from the start, or does the app ask first? → A: ★ On, with a switch to turn them off. The app never
  interrupts to ask.
- Q: Where are the switch and the privacy policy? → A: ★ On a new About screen, opened from the recipe list's title row.
- Q: Which of the app's own problem reports are sent? → A: All of them except *orphaned pantry records*, which is about
  what a person owns and isn't a fault.
- Q: What if the same problem keeps happening? → A: Each kind of report is sent once per launch. The phone's log still
  has every one.
- Q: Do builds made while developing send anything? → A: No. Only release builds do.

### Session 2027-01-01, second run

- Q: What happens to a problem that occurs while reports are off? → A: It is never sent, not even after the person turns
  reports back on.
- Q: After a crash, does the app say anything? → A: No. It opens as usual.
- Q: Is Google Analytics part of this? → A: No. Crash reports don't need it, and it collects how people use the app.
- Q: Does a report say who the person is? → A: No, and adding login later doesn't change that without a new decision.
- Q: iOS names a failed save only as `SwiftDataError`. Is that enough to fix one? → A: No. The report also has the system's
  error domain and number, which hold no personal data.

### Session 2027-01-01, third run

- Q: Is the switch part of the person's data, and synced later? → A: No. It is a setting of this phone, kept beside the
  local owner and outside both stores.
- Q: Can text written by the app's own code carry personal data into a crash report? → A: Yes, a crash report includes the
  message of the error that caused it. So no such message may hold anything a person entered or chose.

## Current Rules This Builds On *(mandatory)*

| Area spec | Relies on | Changes or removes | Adds |
|-----------|-----------|--------------------|------|
| [app-shell](../areas/app-shell.md) | SHL-002, SHL-007, SHL-008, SHL-011, SHL-016, SHL-021 to SHL-025, SHL-029 to SHL-036, SHL-049, SHL-055 to SHL-057 | SHL-037 and SHL-038 (a report follows the log line), SHL-039 (causes and operations are closed sets), SHL-040 (delivery is no longer only on the phone) | What is sent and when; the switch; the About screen; where Firebase may be used |
| [recipes](../areas/recipes.md) | REC-058, REC-067, REC-079 | REC-006 (About is offered in every state of the list) | none |
| [pantry](../areas/pantry.md) | PAN-049, PAN-060 to PAN-064 | PAN-059 (the error's detail on iOS; what is sent) | none |
| [screenshots-and-ci](../areas/screenshots-and-ci.md) | SCI-026 to SCI-037, SCI-042 | SCI-044, SCI-046 and SCI-058 (one more check; no symbol upload from CI) | The Firebase boundary check |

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

1. **Given** a release build with reports on, **When** the app crashes and is opened again with a connection, **Then** the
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

### User Story 3 - Know what is sent, and turn it off (Priority: P2)

A person opens About, reads what the app sends and turns it off. They can read the privacy policy from the same place.

**Before:** the app sends nothing, so it says nothing, and it has no privacy policy.

**Why this priority**: Apple and Google both require a privacy policy link inside the app, so V1 can't be released without
one. It comes after stories 1 and 2 only because it exists to explain them.

**Independent Test**: Open About, turn reports off, cause an error and a crash, and open the app again. No request to
Firebase leaves the phone.

**Acceptance Scenarios**:

1. **Given** the recipe list in any state, **When** the person presses the About button, **Then** About opens with the
   app's version, the switch, its explanation and the privacy policy link.
2. **Given** reports are on, **When** the person turns them off, **Then** nothing that happens from that moment is sent,
   and neither is anything that was still waiting to be sent.
3. **Given** reports were turned off, **When** the app is closed and opened again, **Then** they are still off.
4. **Given** reports are turned back on, **Then** only what happens from then on is sent.
5. **Given** the person presses the privacy policy link, **Then** it opens in the device's browser.

### Edge Cases

- **A crash while the app is starting**, such as a store that can't open: it is reported, because reporting starts first.
- **The pantry or preferences store can't open**: the switch still works, because it is kept outside both.
- **Firebase is unreachable, or fails to start**: the app behaves the same and no message shows.
- **A very old phone clock, or no connection for weeks**: reports wait on the phone. Nothing is retried while the person
  waits.
- **A catalog where many entries are skipped**: one report for the first one. All of them are in the log.
- **Turned off, then a crash before the app is closed**: that crash isn't sent.
- **Turned off and on again without closing the app**: an error from before it was turned off may still be sent. Reports
  were on when it happened.
- **No browser on the phone**: the privacy policy link does nothing, as a recipe's source link does (REC-058).
- **Largest text size and a half-open foldable**: About scrolls and stays clear of the hinge, as every screen does.

## Requirements *(mandatory)*

### Functional Requirements

**What is reported**

- **FR-001**: A release build MUST report every crash, and on Android every time the system says the app stopped
  responding, with the app version, device model, system version and readable code lines.
- **FR-002**: Each diagnostics channel in the [reports table](./contracts/error-reports.md#the-reports) MUST produce the
  report the table gives, with the same name and details on both platforms.
- **FR-003**: Each report name MUST be sent at most once per launch. The phone's log MUST still have every occurrence.
- **FR-004**: The *orphaned pantry record* channel MUST NOT produce a report.
- **FR-005**: A store failure's report MUST name the operation and the error's type and, on iOS, the system error's domain
  and number. The log line gains the same detail.
- **FR-006**: A catalog failure MUST name one of four fixed causes on both platforms. It MUST NOT carry text from the file
  or from a parser's message. *(Android's reason carries the parser's message today.)*

**What is never reported**

- **FR-007**: A report MUST NOT hold anything a person entered, owns or chose, an entry's identifier, a skip's reason, an
  error's message, or the local owner.
- **FR-008**: No crash or error report may be tied to a person. The app MUST NOT give the reporting service a user
  identifier.
- **FR-009**: The text of any error, assertion or precondition in the app's code MUST NOT include anything a person
  entered, owns or chose, because a crash report carries it.
- **FR-010**: The app MUST NOT include Google Analytics or any advertising identifier.

**When it is sent**

- **FR-011**: Only release builds MUST send. A debug build, a test, a preview and a screenshot render MUST NOT start the
  reporting service.
- **FR-012**: Reporting MUST start before the app opens a store or reads the catalog.
- **FR-013**: No screen, store or catalog read may wait for reporting. With no connection, or with the service failing,
  the app MUST behave exactly as it does today.

**The switch and About**

- **FR-014**: ★ Reports MUST be on until the person turns them off.
- **FR-015**: Turning the switch off MUST stop reports at once. Those not sent yet MUST be discarded, at the latest when
  the app next starts with it off. Anything that happens while it is off MUST never be sent.
- **FR-016**: The choice MUST last through closing and updating the app. It is kept outside the stores of the person's
  data, and it is not a record with an owner.
- **FR-017**: ★ The recipe list's title row MUST have an About button in every state of the list: loading, loaded, empty
  and failed.
- **FR-018**: About MUST show the app's version, the switch, what the switch does and a link to the privacy policy, in the
  words of [about.md](./contracts/about.md).
- **FR-019**: The privacy policy link MUST open the published policy in the device's browser.
- **FR-020**: The privacy policy MUST say what is sent, to whom, for how long it is kept and how to turn it off, and MUST
  be published before any build that sends reports is released.

**Shape for later**

- **FR-021**: No type from Firebase may appear outside the files the [boundary](./contracts/error-reports.md#the-boundary)
  lists. A check MUST fail when one does.
- **FR-022**: Starting Firebase MUST be separate from crash reporting, so that a later part can use the same Firebase
  project without changing how or when reports are sent.
- **FR-023**: Adding a new kind of report MUST need a new row in the reports table and its test on both platforms, and no
  change to the code that sends reports.

### Key Entities

- **Error report**: a name from a fixed list, and a few details, each with a fixed name. It has no free text.
- **Reporting choice**: on or off, for this phone. On until changed.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A deliberate crash in a release build of each app is in the dashboard within 10 minutes of opening the app
  again, showing the right file and line.
- **SC-002**: Every report in the table has a test on both platforms that compares its exact name and details.
- **SC-003**: With reports off, a recording of the phone's network traffic through a launch, an error, a crash and another
  launch shows no request to a Google or Firebase address.
- **SC-004**: The median of 10 cold launches of a release build, to the first recipe card, is at most 50 ms slower than
  before, on the same phone.
- **SC-005**: In airplane mode every screen works as before, and a crash from then is in the dashboard after the next
  launch with a connection.
- **SC-006**: It costs nothing at any number of users.

## Assumptions

- V1 is released through the App Store and Google Play by one developer.
- One Firebase project holds both apps. Collin creates it, because creating it means accepting Google's terms.
- The constitution is amended first ([proposed text](./contracts/constitution-amendment.md)). Without that, this can't
  merge.
- A person's choice is per phone. Sync, when it comes, doesn't carry it.

## Out of Scope

- Login, a database, sync and Firebase's other products.
- Telling the person that their pantry couldn't be saved (#22), and reporting iOS's failed pantry reads (#169).
- Counting visits, screens or taps, and measuring speed.
- Release signing, store listings and uploading the builds.
