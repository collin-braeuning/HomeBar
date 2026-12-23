# Research: Ingredient Catalog & Pantry

**Phase 0 output** | **Date**: 2026-12-16 | **Spec**: [spec.md](./spec.md)

Ten questions had to be settled before this feature could be planned. Four come from the
feature itself, four from the fact that it is the first to persist anything, and two from the
contract bump it carries. Each is recorded as decision, rationale, and the alternatives that
were rejected, so a reviewer can disagree with the reasoning rather than guess at it.

Two findings below are marked **unverified**. Both are cases where the external documentation
does not settle the question and the response was to stop depending on the answer rather than
to assume one.

---

## R1 — Catalog format: one document or two

**Decision**: One document. `recipes.json` becomes `catalog.json` at `schemaVersion: 2`, with
two top-level arrays — `ingredients` and `recipes` — and recipe lines referencing ingredient
ids.

**Rationale**: FR-021 requires a build-time gate proving every recipe reference resolves. With
one document that gate is a single-file invariant, checkable without knowing how the app
assembles its inputs, and `make verify-catalog`'s byte-for-byte diff keeps working unchanged
on one path per platform. Two documents would make referential integrity a cross-file property
and would let one platform ship a mismatched pair — two files, two chances to forget one.

A single version number covering both arrays is also the honest model: the reference scheme
means the two arrays are not independently versionable. An ingredient id that `recipes` relies
on cannot change without the recipes changing too.

**Alternatives rejected**:
- *Two files, two version numbers.* Referential integrity across independently versioned
  documents is a distributed-systems problem imported for no benefit at ~80 entries.
- *Keep `recipes.json` and derive ingredients at load time.* Rejected in clarification; it
  makes matching string equality and leaves categories nowhere to live.
- *Keep the filename `recipes.json`.* Rejected because the file stops being a list of recipes.
  A name that lies is a small cost paid repeatedly by every reader.

---

## R2 — Where the contracts live

**Decision**: Move the catalog contracts and fixtures from
`specs/001-recipe-catalog-browsing/contracts/` to `specs/contracts/`, in a standalone
preparatory commit landed **before** any feature work, and update 001's spec links in the same
commit.

**Rationale**: The constitution already says this: *"Shared meaning lives in versioned,
platform-agnostic contracts under `specs/contracts/`."* Feature 001 put them under itself
because it was the only feature. That was harmless while one feature owned them. It stops being
harmless now: the v2 format, the fixtures, and the diagnostics channels are about to be shared
by two features, and a third would inherit the implication that contracts belong to whichever
feature happened to create them.

Doing it as its own commit rather than inside the feature diff is deliberate. It is a pure
move — paths change, content does not — and bundling a repo-wide path change into a feature
makes the feature's real diff unreadable. It also touches `scripts/verify-expectations.py`,
`ios/HomeBarTests/FixtureLoader.swift`, and
`android/app/src/test/kotlin/com/homebar/catalog/FixtureLoader.kt`, all of which hardcode the
001 path today.

**This is a change to the contracts' location, and the constitution reserves contract changes
for deliberate, separate acts.** It was therefore raised for decision rather than performed as a
side effect. **Approved by the owner on 2026-12-16**: `specs/` is the correct home for them. The
move is unconditional, and Phase 0 of `tasks.md` is no longer gated.

**Alternatives rejected**:
- *Extend in place.* Cheapest, and leaves the repository contradicting its own constitution.
  Rejected on the owner's decision, not merely on this document's reasoning.
- *Put only the new contracts in `specs/contracts/`.* Half the fixtures in each location is
  worse than either location chosen consistently.
- *Move it inside the feature commit.* Hides a ~15-file rename inside a feature diff.

---

## R3 — Name matching parity (**verified empirically**)

**Decision**: Define normalisation as an explicit, ordered sequence in `contracts/filtering.md`
and let each platform reach it by whatever route its standard library offers, with the shared
fixtures — not the choice of API — deciding conformance. Never a default or device locale.

The sequence: trim leading and trailing whitespace → Unicode NFD decomposition → drop combining
marks in U+0300–U+036F → expand `ß`/`ẞ` to `ss` → lowercase with the root/invariant locale →
substring containment.

In practice iOS satisfies steps 2–5 with one `folding(options:locale:)` call and Android spells
them out, which is the right division: the contract fixes the behaviour, not the keystrokes.

**Rationale**: This was initially reasoned from a documentation discrepancy, and that reasoning
was wrong. It was replaced with measurement. An earlier draft of this document claimed that
Apple's `folding(options:locale:)` and Core Foundation's `CFStringFold` document conflicting
behaviour for a nil locale, and that it could not be established which Swift implements. Both
halves of that claim were tested against Swift 6.4.4 on macOS 26 and the first is false:

1. **`folding(options:locale: nil)` is locale-invariant.** With the process locale forced to
   `tr_TR` (`-AppleLocale tr_TR -AppleLanguages '(tr)'`), `"Islay Scotch"` folded with
   `locale: nil` still produced `islay scotch`, while the same call with `locale: .current`
   produced `ıslay scotch` with the dotless ı. Apple's "system locale" wording means
   `CFLocaleGetSystem()`, which is what `CFStringFold` calls the canonical locale. The two
   documents agree; only their wording differs. **The Turkish hazard does not apply to a nil
   locale.**
2. **The Turkish hazard is real for every locale-aware variant.** `folding(locale: .current)`,
   `lowercased(with:)`, and Kotlin's default-locale `lowercase()` all turn a capital `I` into
   `ı` on a Turkish device. A catalog name containing `I` would then match differently
   depending on the person's region, with no test on either platform catching it. This is why
   step 4 of the sequence names the root locale explicitly rather than taking a default.

**The remaining question was algorithm parity, and it was settled by expanding the rule rather
than restricting the API.** Foundation's folding and a plain NFD-plus-lowercase sequence are
different algorithms. Run over twelve awkward names, eleven agreed and one did not: Foundation's
`.caseInsensitive` applies **full** Unicode case folding and maps `ß` to `ss`, where
`lowercase(Locale.ROOT)` leaves it alone. `Weißbier` → `weissbier` on iOS, `weißbier` on Android.

**Owner decision, 2026-12-16**: expanding `ß` is the better behaviour and must happen on both
platforms. `folding` is a convenience, not a capability Android lacks, so letting iOS alone have
it would ship an enhancement on one platform — which Principle VII forbids and which no platform
constraint required. Step 4 of the sequence now specifies the expansion, and iOS satisfies it
with `folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil)`.

**The obvious Android shortcut is wrong, and measurement caught it.** The first proposal was
`uppercase(Locale.ROOT).lowercase(Locale.ROOT)`, which does expand `ß`. Re-running the comparison
showed it introduced a *new* divergence: `Rakı` → `raki`, because `ı` uppercases to `I` and `I`
lowercases to `i`. Turkish raki is a real spirit, so this was not a contrived input. With a
targeted `.replace("ß","ss")` instead, all twenty-two names agree — zero divergences. The
contract prohibits the round-trip by name.

The lesson recorded for the next person: each of the three times this normalisation was reasoned
about rather than measured, the reasoning was wrong — first about the nil locale, then about
Android's capability, then about the shortcut. The fixtures exist because the reasoning does not
hold up.

**Known limitation, accepted and documented rather than solved**: `ß` is not folded to `ss`, and
`ø`, `ł`, and `æ` are not canonically decomposable, so NFD-plus-strip does not reduce them.
`Rødgrød` normalises to `rødgrød` on both platforms and a query of `rodgrod` does not match it.
Both platforms agree, which is what the contract requires; what they agree on is that such a name
is not reachable by its ASCII spelling. Tracked as **TODO(ASCII_NAME_REACHABILITY)** in
[filtering.md](./contracts/filtering.md#what-the-sequence-deliberately-does-not-do), unscheduled
because no shipped ingredient has such a name — the two names that do are fixture regression
tests for the implementation choice, not product data.

The fixtures must therefore include: a diacritic name (`Crème de Cassis`), its undecorated
near-twin (`Creme Fraiche`), a Turkish-hazard name (`Islay Scotch` — capital I), an eszett name
(`Weißbier`), a dotless-ı name (`Rakı`), a non-decomposable name (`Rødgrød Cordial`), a mixed-case
query, a whitespace-padded query, and an empty query. Each of the last three additions exists
because a proposed implementation failed it. A platform that passes all but one is a release
blocker, not a known issue.

**Alternatives rejected**:
- *`folding` on iOS with a plain root-locale lowercase on Android, documented as a per-platform
  UX difference.* Proposed and withdrawn once measurement showed Android could expand `ß` in one
  extra step. The asymmetry was not platform-imposed, so it would have been an enhancement
  shipped on one platform — Principle VII's partial-platform clause — and a documented exception
  to a MUST in Principle III would have required a constitutional amendment, not a spec note.
- *`uppercase(Locale.ROOT).lowercase(Locale.ROOT)` on Android.* Expands `ß` correctly and
  destroys the dotless `ı`. Measured, prohibited by name in the contract.
- *`folding(locale: .current)` / `lowercase(Locale.getDefault())`.* Makes behaviour depend on
  the device's region setting. Demonstrated above.
- *ASCII-only normalisation.* Would mis-handle `Crème`, and the catalog has accented names.
- *A precomputed normalised form stored in the catalog.* Moves work to authoring time, but the
  query still has to be normalised at runtime by the same rules, so the risky code exists either
  way and now there are two representations that can disagree.

**How this was established**: a standalone Swift probe, not a repository test. If the sequence
is ever revisited, the measurement is cheap to repeat and should be repeated rather than trusted
from this document — the original claim here was confidently wrong for exactly one draft.

## R4 — iOS persistence: SwiftData behind a dependency boundary

**Decision**: SwiftData, as the constitution requires, confined entirely behind a
`PantryClient` `@Dependency`. The reducer never sees a `ModelContext`, a `ModelContainer`, or a
`@Model` type. The live client owns a `@ModelActor`; the test client is an in-memory value with
no SwiftData involvement at all.

**Rationale**: The constitution pins SwiftData ("Local persistence is SwiftData, used strictly
as a cache"), so the question was not whether but how to keep it testable under Principle V and
compilable under `SWIFT_STRICT_CONCURRENCY: complete`, which this project sets.

The research found the friction is real and well documented: SwiftData's `@Model` types are not
`Sendable` and should not be made so; returning a model from an actor warns under complete
checking; and `@ModelActor` is the documented path for Swift 6. Practitioner reports describe
genuine rough edges, including background-actor changes not refreshing the UI and assertion
crashes on re-entrant saves.

Every one of those problems is a problem about moving `@Model` instances across isolation
boundaries. The boundary chosen here never moves one: `PantryClient` is defined in terms of
plain `Sendable` value types — ingredient ids and a pantry snapshot — and the `@Model` type
exists only inside the actor. This is the same shape `CatalogClient` already has in 001, which
means it is the reference slice's pattern applied to a new dependency rather than a new pattern.

**TCA's `@Dependency` plus SwiftData is not a combination with authoritative published
guidance**; the search found none. **Status: unverified as an established pattern.** This is
treated as a reason to keep the boundary narrow and the test double trivial, not as a blocker:
if the live implementation proves awkward, only one file changes, and no test changes at all.

**Alternatives rejected**:
- *`@Query` in the view.* Directly prohibited by Principle II — it is a view holding state the
  state layer does not own — and it is untestable at the reducer level.
- *Pass a `ModelContext` into the reducer.* Puts a non-`Sendable`, non-deterministic object in
  the state layer and makes every test need a container.
- *GRDB or raw SQLite.* Would need a constitutional amendment. Nothing found in this research
  justifies one; the friction is containable at the boundary.
- *`UserDefaults`.* Would work for ~80 booleans and is the wrong shape: FR-019 requires records
  with identity, timestamps, and soft deletion, which is a table, not a preference.

---

## R5 — Android persistence, and reopening TODO(ANDROID_DI_MECHANISM)

**Decision**: Room for the pantry store. Dependency injection stays **manual constructor
injection** — no Koin, no Hilt, no Metro — with an explicit trigger condition for revisiting.

Room version: **2.8.5** is the most recent stable release found (listed on the androidx release
page as 2026-09-09; the stable-channel page still showed 2.8.4 as of 2026-07-29, so the exact
line should be confirmed against the release page when the dependency is added rather than
copied from here). Room's compiler runs through KSP, so a KSP plugin matching Kotlin 2.4.21
must be added to the version catalog; the exact KSP version is to be pinned at implementation
time against the Kotlin version, not guessed here.

**Rationale for revisiting at all**: 001's plan resolved the DI question as "not yet" on the
grounds that constructor injection satisfied Principle V. This feature's spec required that
answer be re-examined rather than inherited, because adding a database is exactly the kind of
growth that usually earns a container.

**Rationale for the same answer**: Circuit's own documentation describes the manual path —
factories aggregated and added to a `Circuit` instance via `Circuit.Builder()` and
`addPresenterFactory(...)` — as a first-class option, with codegen (Anvil, Dagger/Hilt,
kotlin-inject, Metro) as an alternative rather than a prerequisite. After this feature the
object graph is: one `RoomDatabase`, one DAO, one `PantryRepository`, one `CatalogRepository`,
two presenter factories. That is six constructions in the `Application`, all of them
test-overridable already, which is the whole of what the constitution asks for. Hilt would add
a KSP processor, an `@HiltAndroidApp` entry point, and test-time rules to replace six lines of
`val`. Principle VII's complexity clause says the simpler approach is required when it finishes
the milestone to standard.

Noting honestly: Hilt's compile-time graph verification is a genuine advantage over runtime
resolution, and it is the advantage this project is declining. At six constructions in one
file, a missing dependency is a compile error anyway.

**Trigger condition for reopening** (recorded so the next revisit is evidence-based rather
than habitual): when any one of these becomes true —
- the `Application` wiring exceeds roughly fifteen constructions, or needs ordering comments;
- a dependency needs a scope narrower than the whole application and wider than one presenter;
- two presenters need the same non-trivial object and it starts being constructed twice;
- test setup starts duplicating production wiring rather than replacing one object.

**Alternatives rejected**: Koin (runtime resolution with no compile-time check, and the project
gains nothing it does not already have); Hilt/Metro (justified at the trigger conditions above,
not before); a hand-rolled service locator (all of a container's indirection, none of its
tooling).

---

## R6 — Where the local owner identifier lives

**Decision**: Generate once on first launch and store it in the platform's small-value store —
`UserDefaults` on iOS, `SharedPreferences` on Android (not `DataStore`: the graph needs the id synchronously, and one string key does not earn an async API) — read through its own injectable
dependency, not through the pantry store.

**Rationale**: It is a single opaque value with no identity, no history, and no relationships —
a preference, not a record. Putting it in the database would mean a one-row table whose only
purpose is to be read before any other query, and a bootstrapping order the migration has to
respect. Keeping it outside means the pantry store has exactly one table and no startup
sequence.

It is read through a dependency rather than directly so that a test can pin it to a fixed UUID,
which FR-020's "one undeleted record per ingredient per owner" invariant needs in order to be
asserted at all.

**Known consequence, accepted**: on iOS, `UserDefaults` survives app update but not
uninstall-reinstall, while the SwiftData store is also removed on uninstall — so the two stay
consistent. A restored-from-backup device could in principle present a store whose records
carry an owner id the preference no longer matches. The behaviour chosen is to treat an
unrecognised owner id as not-mine and leave the records alone rather than adopt or delete them,
which is the conservative choice and is what FR-019's soft deletion exists to make safe. This
is noted rather than solved; it becomes a real question at v3 and is recorded for that plan.

**Alternatives rejected**: Keychain (survives reinstall, which sounds better until the pantry
it owns does not, leaving records owned by nobody present); a row in the database (bootstrapping
order for no benefit); deriving from a device identifier (vendor identifiers are not stable
across reinstall and are a privacy-sensitive input for something that only needs to be unique).

---

## R7 — Wide displays without a detail pane

**Decision**: A width-responsive multi-column grid on both platforms — `LazyVGrid` with an
adaptive column specification on iOS, `LazyVerticalGrid` with `GridCells.Adaptive` on Android —
sized from the window, never from device identity. No `ListDetailPaneScaffold`, no
`NavigationSplitView`.

**Rationale**: FR-030 removed detail navigation, which removes the thing a list-detail
arrangement exists to arrange. Adopting one anyway would mean a permanently empty or
placeholder-filled second pane. An adaptive grid satisfies FR-027's actual requirement — use the
width rather than centring one narrow column — with a column count that is a function of
available width, which is what Principle III asks for.

Hinge avoidance still applies and is unchanged from 001: the same `reservedRegions` and
`FoldingFeature` consultation, now applied to grid insets instead of pane boundaries. This is
the part most likely to regress, because the 001 implementation reads geometry for a two-pane
split that no longer exists here.

**Alternatives rejected**:
- *One column at every width.* Simplest, and fails FR-027.
- *`ListDetailPaneScaffold` with an empty detail pane.* Inherits 001's structure at the cost of
  a pane with nothing in it.
- *A width breakpoint switching between two hand-written layouts.* Two layouts to keep in sync
  where one adaptive specification does the job.

---

## R8 — Search input: no debouncing

**Decision**: Filter synchronously on every keystroke, in memory, with no debounce and no clock
dependency.

**Rationale**: The catalog is ~80 entries held in memory. Filtering is a normalisation plus a
substring test per entry — work measured in microseconds, against a 16 ms frame budget. A
debounce would add a clock dependency to the state layer, which under Principle V means every
filter test must control time, turning a pure assertion into an asynchronous one for no
measured benefit. TCA and Circuit both make debouncing easy, which is the trap: it is easy to
add and invisible to remove.

**Reopen if** the catalog grows past a few thousand entries or filtering moves off the
in-memory set — neither is in prospect before v3.

**Alternatives rejected**: a 150–300 ms debounce (standard for network-backed search, which
this is not); filtering on submit (FR-011 requires results as the person types).

---

## R9 — What actually needs migrating

**Decision**: The bundled catalog format migrates 1 → 2 at authoring time, as a rewritten
file plus rewritten fixtures. There is **no user-data migration**, because this feature creates
the first user-data store; its schema is version 1 on both platforms and ships with its
versioning mechanism in place and tested, not with a migration.

**Rationale**: The constitution requires every schema change to ship with a versioned, tested
migration. Read literally against a store that does not yet exist, that would mean writing a
migration from nothing to something. What the principle is actually protecting is that the
mechanism exists and is exercised before there is data to lose. So the obligation is discharged
as: declare an explicit schema version on both stores from the first commit, and commit a test
that opens a store written at version 1 and reads it back — which is the thing that will fail
loudly later if version 2 forgets its migration.

The catalog rewrite is the larger piece of work and it is not a runtime migration at all: the
bundled file is read-only, so v1 is simply replaced. Every fixture under
`contracts/fixtures/` must be rewritten to v2, and `unknown-schema-version.json` must change
its sentinel so it still names a version no reader knows.

**Alternatives rejected**: shipping a v1→v2 runtime catalog reader (the catalog is bundled per
app version, so no device ever holds a v1 file and a v2 binary — dead code by construction);
deferring store versioning to the first real migration (which is how the first real migration
becomes the one that discovers the mechanism does not exist).

---

## R10 — Top-level navigation

**Decision**: Two top-level destinations using each platform's own idiom — `TabView` on iOS,
`NavigationSuiteScaffold` on Android — with each destination owning its own navigation state so
that switching away and back preserves scroll position and recipe selection (FR-025).

**Rationale**: Principle III: shared information architecture, platform-specific chrome. Two
destinations is the architecture; a tab bar and a navigation suite are the chrome, and
`NavigationSuiteScaffold` additionally moves to a rail on wide windows, which is correct
Material behaviour and explicitly not something to replicate on iOS.

The non-obvious consequence is on state ownership. What must survive a switch is each
destination's state, not necessarily its composition. On iOS, both stores exist under a parent
feature from launch, and `TabView` keeps each tab's view hierarchy alive, so the platform already
keeps each list's scroll position. On Android, each destination has its own saveable navigation
stack rather than a single back stack, and the inactive destination leaves composition with its
saveable state (its list's scroll position included) held by a `SaveableStateHolder` keyed by
destination, then restored on return. On both platforms scroll position is view state that the
platform's own navigation preserves; it is not mirrored into the state layer. This is the first
place in the project where state composition has more than one branch, and it will be copied — so
it is also the first point where the reference slice must be updated rather than merely followed
(Principle VI).

One cost was accepted rather than hidden: an Android destination's presenter restarts when the
reader returns to it, so until both destinations shared one catalog load, returning re-read the
bundled catalog, showed the loading state for a moment, and re-reported every skip. That is a
data-loading concern with its own fix, and it is not solved here by keeping UI alive. Feature 006
(issue #6) is that fix: every reader takes one shared load per process, the shared load reports
the read's problems once, and a presenter that restarts after the read starts in its final state,
so the re-read, the loading flash and the duplicate reports are gone
(`contracts/catalog-loading.md`).

**Alternatives rejected**: a segmented control inside one screen (not a top-level destination on
either platform, and it would put both lists under one scroll container); a navigation drawer on
Android (Material reserves drawers for more destinations than two); recreating each destination
on switch without saving its state (fails FR-025 outright); mirroring each list's scroll position
into the iOS stores (duplicates what `TabView` already keeps, and ties view state to the reducer);
keeping the inactive Android destination composed but not placed (it kept presenters alive only
so the catalog was not read twice, which binds a data-loading concern to UI composition).
