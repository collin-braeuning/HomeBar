# Ingredients and pantry

**Area**: `pantry` · **Rule prefix**: `PAN`
**Covers**: The ingredient list screen (its rows, presentations and multi-column grid with its own fold decision), searching and filtering it, marking ingredients owned, and the pantry store that keeps those marks.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the app does now in this area and is the source of truth for it
(constitution, Principle I). Each rule names the feature or pull request that last changed it; the
feature folders it names, mainly [002](../002-ingredient-pantry/), explain why a rule is as it is.
Where this document and an older feature document disagree, this document describes current
behaviour.

## Scope

In this area:

- The ingredients destination's screen: what each row shows and does, the order of rows, the five
  presentations (populated, empty catalog, unreadable catalog, nothing matched, empty bar), the
  loading state, and every string the screen shows or speaks.
- Search and filters on that screen: the filter criteria, name normalisation, matching,
  composition, the narrowing banner and its announcement, and how long filter state lasts.
- The ingredient grid's column reflow and its own fold decision (the `fold-cases.json` fixture).
- Owned marks: marking and unmarking, rapid taps, orphaned marks.
- The pantry store: its boundary, record shape, transitions, invariants, local owner, schema
  version, the P1 to P14 store expectations, its diagnostics, and what happens when it fails.

Owned by other areas:

- The top-level destinations, how the app moves between them, scroll position kept across a switch, the
  shared catalog load, where a hinge is, which folds split columns, occlusions, and the diagnostics channels in general:
  [app-shell](./app-shell.md).
- What an ingredient is in the catalog document (id, name, the closed set of eight categories,
  uniqueness of names after normalisation, ingredient skips and their `field` paths), the shipped
  catalog's ingredients, and the build-time reference checks: [catalog-format](./catalog-format.md).
- How the owned set is matched against recipes, including what orphaned or unreferenced
  ingredients do to a match: [matching](./matching.md).
- Everything on the recipe destination that mentions the pantry (match groups, pantry notes,
  "In your bar" lines) and the recipe preferences store: [recipes](./recipes.md).
- Screenshot scenarios of the ingredient list, the Turkish-locale CI run, and what each
  `make verify-*` check guards: [screenshots-and-ci](./screenshots-and-ci.md).

## Rules

### The ingredient list

- **PAN-001** The ingredients destination shows every ingredient of the catalog that isn't always owned
  ([catalog-format](./catalog-format.md#ingredients), CAT-074) as one scrollable list. Every entry shows
  its canonical name and its category's display name, and every such ingredient appears exactly once.
  An always-owned one is never listed, so no search or filter finds it, nothing counts it, and a saved
  mark for it isn't shown or counted. *(changed in 028)*
- **PAN-002** Reaching the full list needs no account, no setup step, no network call and no
  permission prompt: the catalog is read from the app binary. No part of this area depends on a
  remote service. *(changed in 002)*
- **PAN-003** The list is ordered by normalised name ([PAN-022](#rules)), ascending, so that
  `Crème de Cassis` sorts before `Creme Fraiche` and `Ávila` would sit beside `Aviation`.
  Normalised names are unique in a loaded catalog, so there are no ties. *(changed in 002)*
- **PAN-004** A category is shown by its sentence-case display name (`Spirit`, `Liqueur`,
  `Mixer`, `Juice`, `Syrup`, `Bitters`, `Garnish`, `Other`; see the Row copy table). The mapping
  is presentation: the lowercase wire values in the catalog are never rewritten. *(changed in 002)*
- **PAN-005** An ingredient that no bundled recipe uses is listed, filterable and markable on the
  same terms as any other, and owning one is never presented as an error, an incomplete state or
  something needing attention. *(changed in 002)*
- **PAN-006** The ingredient list is read-only: the screen has no control to add, rename,
  recategorise or remove an ingredient, and a person cannot add an ingredient the catalog does not
  contain. *(changed in 002)*
- **PAN-007** A row has exactly one interaction, marking the ingredient owned or not owned. The
  whole row is the control. Selecting a row never navigates, and there is no ingredient detail
  view. *(changed in 002)*
- **PAN-008** Each row is one accessibility element whose label states the name, the category's
  display name and the ownership state in both states: `<name>, <category>, owned` or
  `<name>, <category>, not owned`. Its one action is labelled with what it will do, `Mark as owned`
  or `Mark as not owned`, exposed as the platform's action label for the row (VoiceOver announces
  it as the button's action, TalkBack as the click label). *(changed in 002)*
- **PAN-009** At the largest system text size every row's content and every control stays
  legible and operable: long names wrap rather than truncate, the ownership control stays
  reachable, and nothing a screen reader stops on is unlabelled. *(changed in 002)*
- **PAN-066** Each ingredient is a tile in its own color ([CAT-071](./catalog-format.md)), showing its
  category's picture with its name and its category's display name. No category has a color. The picture is decoration: assistive technology gets nothing from it
  beyond the label PAN-008 gives. *(changed in 026)*
- **PAN-067** An owned and a not-owned tile have the same picture, text, size and corners. They
  differ only in the fill, which is the `header` shade of the ingredient's color when owned and its
  lighter `card` shade when not ([CAT-066](./catalog-format.md)), and the mark: a filled check when
  owned, an empty ring when not. *(changed in 026)*
- **PAN-076** The shape behind a category's picture is the ingredient's own color, unshaded. The picture
  is near-black (`#17171B`) or white, whichever has more contrast with it. The shape has no
  outline. A picture with no shape behind it is colored as [REC-076](./recipes.md) says. These pairs have
  at least this contrast for every shipped ingredient and the default color, in light and dark, and each
  platform's tests check them: *(added in 026)*

  | Text or mark | Behind it | Needs |
  |---|---|---|
  | The ingredient's name, and its category's | The tile, owned or not | 4.5 |
  | The ring | The tile, not owned | 3 |
  | The check | The tile, owned | 3 |
  | A suggestion's name, and what it finishes | The suggestion | 4.5 |
  | The picture | Its shape | 3 |
  | A picture with no shape | The suggestion | 3 |

  The edge has no minimum, because the picture is what must be seen.
- **PAN-010** The screen takes its ingredients from the one shared catalog load
  ([app-shell](./app-shell.md)), reads no catalog file itself and reports no catalog problem. A
  screen entered after that read has finished starts in its final presentation, with no loading
  state. *(changed in 006)*
- **PAN-011** When the catalog has one ingredient entry that cannot be read, every other entry is
  listed, no error is shown to the person, and the skip is reported once by the shared load on the
  ingredient skip channel ([catalog-format](./catalog-format.md)). *(changed in 002)*

### Presentations

- **PAN-012** The ingredient list has five presentations, and none may be collapsed into another:
  a populated list; an empty catalog; an unreadable catalog; a filter that matches nothing; and
  the owned filter over an empty bar. Each is reachable and asserted as distinct by automated
  tests on both platforms. Whether a platform models the fifth as its own state or as a branch of
  the fourth is an implementation choice; its presentation is distinct either way.
  *(changed in 002)*
- **PAN-013** While the shared load is still reading, the screen shows placeholders for the tiles, as
  one element labelled `Loading ingredients`, so the wait is announced rather than heard as an empty
  screen. No placeholder is a stop for assistive technology, and none moves or shimmers.
  *(changed in 021)*
- **PAN-074** A placeholder has the size and place of the tile that replaces it, to within a pixel, for a
  tile whose text doesn't wrap: the same columns, spacing and split at a fold as the loaded grid (PAN-065,
  PAN-040). Each bar is as tall as its text's font size, centered in the full height of that line, so the
  tile keeps its height. *(changed in 021)*
- **PAN-075** While the ingredients load, the search field shows, and on Android the filter chips too. On
  iOS the field accepts text, which narrows the list when it arrives. On Android the field and the chips
  are disabled until the catalog has loaded, and are exposed as disabled. *(changed in 021)*
- **PAN-014** A catalog that loads with no ingredients shows the empty-catalog copy. It is not an
  error. *(changed in 002)*
- **PAN-015** A catalog that cannot be located or read shows the unreadable-catalog copy. The
  failure is not fatal, is never presented as emptiness, and its announcement begins `Error. `.
  *(changed in 002)*
- **PAN-016** When the catalog has ingredients, at least one criterion is active and nothing
  satisfies the criteria, the screen shows the nothing-matched copy and a `Clear filters` control,
  unless PAN-017 applies. *(changed in 002)*
- **PAN-017** When the owned-only filter is on and the pantry is empty, the screen shows the
  empty-bar copy instead of the nothing-matched copy, whatever other criteria are set.
  *(changed in 002)*
- **PAN-018** Each of the four non-list presentations is one accessibility element reading its
  announcement string. The empty catalog, nothing-matched and empty-bar messages are calm
  statements and announce politely; the unreadable-catalog message is assertive. Each is announced
  when [SHL-034](./app-shell.md#rules) says. On iOS, when one change brings both the narrowing text
  (PAN-033) and a nothing-matched or empty-bar message, both are announced, the narrowing text
  first. *(changed in 020)*
- **PAN-019** Every non-list presentation except loading scrolls, so content taller than the
  viewport stays reachable at the largest text size and in a short landscape window
  ([shared expectations](../contracts/expectations.md#content-that-outgrows-the-viewport-stays-reachable)).
  *(changed in 002)*
- **PAN-071** Each of the four messages shows one drawing above its heading: a bottle for the empty
  catalog, a cracked glass with a warning mark ([SHL-057](./app-shell.md)) for the unreadable one, a
  magnifying glass for nothing matched and a nearly empty glass for the empty bar. The drawing is
  decoration, so assistive technology skips it, and it is there at every text size. *(changed in 021)*
- **PAN-072** The `Clear filters` control under the nothing-matched and empty-bar messages is an element
  of its own to assistive technology, and scrolls with its message, so it can be seen and used at every
  text size. *(changed in 021)*
- **PAN-073** Where a hinge that counts as a boundary ([SHL-023](./app-shell.md)) crosses one of the
  screen's four messages, the whole message is laid out on one side of it, chosen as
  [REC-067](./recipes.md) does. *(changed in 021)*

### Search and filters

- **PAN-020** The filter criteria are a search term, a set of categories and an owned-only
  switch. The search term is held exactly as typed and normalised only when compared, so the field
  always shows what is in the text box. An empty term, an empty category set and owned-only off
  each impose no restriction, so the default shows the whole catalog. *(changed in 002)*
- **PAN-021** Typing narrows the list on each character entered, with no submission step and no
  debounce: filtering is synchronous, in memory, and depends on no clock. *(changed in 002)*
- **PAN-022** Name normalisation is applied to both the ingredient name and the search term, in
  exactly this order:
  1. Trim leading and trailing whitespace (Unicode whitespace, not only U+0020).
  2. Decompose to Unicode NFD.
  3. Strip combining marks in U+0300 to U+036F.
  4. Expand the eszett: `ß` (U+00DF) and `ẞ` (U+1E9E) each become `ss`. No other ligature or
     non-decomposable letter is expanded.
  5. Lowercase with the root (invariant) locale, never the device locale.

  Conformance is decided by the shared fixture, not by which library calls reach the result.
  *(changed in 002)*
- **PAN-023** Normalisation does not collapse interior whitespace, does not remove punctuation,
  and does not reduce letters that have no canonical decomposition. These results are contract,
  and a platform that "fixes" one breaks parity: *(changed in 002)*

  | Input | Normalises to | Consequence |
  |---|---|---|
  | `Rødgrød` | `rødgrød` | A query of `rodgrod` does not match |
  | `Piołunówka` | `piołunowka` | `ó` reduces, `ł` does not |
  | `Æblerov` | `æblerov` | `æ` is a ligature and is not expanded, unlike `ß` |
  | `Rakı` | `rakı` | The dotless `ı` is kept; a query of `raki` does not match |

- **PAN-024** The device locale never changes a result: a device set to Turkish produces exactly
  what one set to English does, so `islay` and `ISLAY` both find `Islay Scotch`. On Android an
  uppercase-then-lowercase round trip is not used to expand the eszett, because it turns `Rakı`
  into `raki`. *(changed in 002)*
- **PAN-025** Name matching is substring containment on the normalised forms, anywhere in the
  name: `old` and `tom` both match `Old Tom Gin`. A search term that is empty, or normalises to
  empty, imposes no restriction; it never matches nothing and is never an error.
  *(changed in 002)*
- **PAN-026** The person can restrict the list to one or more categories and clear that
  restriction. The category restriction is membership in the selected set; an empty set means no
  category filter, never "no categories match". *(changed in 002)*
- **PAN-027** The owned-only restriction, when on, keeps only ingredients with an undeleted pantry
  record for the current owner. A soft-deleted record is not ownership. *(changed in 002)*
- **PAN-028** Criteria compose by conjunction: an ingredient is visible only if it satisfies every
  active criterion, so a search term with a category shows their intersection, never their union.
  The visible list is derived from the catalog, the owned set and the criteria and is never stored
  as a second source of truth. *(changed in 002)*
- **PAN-029** The screen offers a search field with the placeholder `Search ingredients`, a
  category control labelled `Filter by category` that offers each of the eight categories by
  display name in the catalog's order (spirit, liqueur, mixer, juice, syrup, bitters, garnish,
  other), and an owned-only control labelled `Owned only`. The category label may be spoken only,
  not drawn, and the owned-only control is not part of the category control's group. On Android the
  owned-only control comes first, before the categories. Each platform uses its own idiom for these
  controls. *(changed in 021)*
- **PAN-030** A criterion is active when the search term normalises to something non-empty, when
  at least one category is selected, or when owned-only is on. *(changed in 002)*
- **PAN-031** While any criterion is active on a loaded catalog, the screen shows the narrowing
  text `Showing <n> of <total> ingredients` (`<n>` visible, `<total>` listed (PAN-001)) with a
  `Clear filters` control, above the ingredients and above a nothing-matched or empty-bar message.
  It stays in view while the list scrolls, and showing it does not move the screen's navigation
  title or search field. It is not shown when no criterion is active. *(changed in 028)*
- **PAN-032** `Clear filters`, wherever it appears, returns all three criteria to their defaults
  in one action. *(changed in 002)*
- **PAN-070** While the search field has any text, spaces included, it offers a control that clears
  it; with no text there is no such control. It empties the search term only: the categories and the
  owned-only filter stay as they are, unlike `Clear filters` (PAN-032). The field keeps focus, so the
  person can type again, except that on iPad tapping the button may also close the search, leaving the
  field without focus. Assistive technology can reach it, by the label `Clear text` on Android; on
  iOS it is the system search field's own button, with the system's label. *(changed in 021)*
- **PAN-033** The narrowing text is announced to assistive technology whenever a criterion is
  active and the visible count changes, including the first narrowing after nothing was active. No
  narrowing announcement is made when no criterion is active. *(changed in 002)*
- **PAN-034** Filter criteria survive a change of window width, a change of posture, and a move to
  another destination and back, however each platform keeps them. They are never persisted
  across launches: a new session starts with the whole list. *(changed in 029)*
- **PAN-035** Every listed ingredient of the shipped catalog is reachable by typing its own name: every
  prefix of its normalised name typed one character at a time keeps it visible while the visible
  set only shrinks, and a mid-word substring and the whole name in upper case also find it. This
  is asserted over the whole shipped catalog on both platforms. *(changed in 028)*
- **PAN-036** Both platforms produce the same visible names, in the same order, for every case in
  `filter-cases.json`; a case passing on one platform and failing on the other is a release
  blocker. At least one run of each platform's suite forces the process locale to Turkish.
  *(changed in 002)*

### The grid and its fold decision

- **PAN-037** On a display wider than a phone the list reflows into multiple columns; the column
  count follows from the width available and the text size under the column rule (PAN-065), never
  from device identity or a hardcoded dimension. The destination never adopts a list-detail
  arrangement. *(changed in 021)*
- **PAN-038** When a fold that splits columns ([app-shell](./app-shell.md)) crosses the grid's
  content, the grid is a left run of columns, a gutter exactly as wide as the fold, and a right
  run. Coordinates are in content space (x = 0 is the content's leading edge, after the grid's
  padding): `leftWidth = fold.minX`, `gutter = fold.maxX − fold.minX`,
  `rightWidth = contentWidth − fold.maxX`. *(changed in 002)*
- **PAN-039** The three widths sum to `contentWidth` exactly. Inter-cell spacing (8) applies
  only within a run of columns, never at the gutter's edges. *(changed in 021)*
- **PAN-040** Each side's column count is PAN-065's for that side's own width, on both platforms,
  except that a side narrower than 240 has zero columns. Its width is left empty, so the gutter
  stays over the hinge. *(changed in 021)*
- **PAN-041** A fold applies when it intersects the content: `maxX > 0` and
  `minX < contentWidth`. A fold entirely outside the content does not apply and the adaptive grid
  is used. A side exactly zero wide is a legitimate zero-column side, not a reason to fall back.
  *(changed in 002)*
- **PAN-042** When neither side has a column, the fold is ignored and PAN-065 applies to the full
  width. This can draw beneath the fold; it needs a window under roughly 500 units wide that also
  contains a fold, which no shipping device produces, and is a recorded limit rather than a
  designed case. *(changed in 021)*
- **PAN-043** Both platforms assert every case in `fold-cases.json`, and the sum invariant on
  every case that is not null. The tests assert the decision; that rendered content clears the
  hinge is evidenced by the committed screenshots (merge gate 6), because no unit test does real
  geometry with a synthetic fold. *(changed in 002)*

- **PAN-065** With no fold that splits columns, the grid has one column below 296 of content width
  and otherwise `max(2, floor((width + 8) / (240 + 8)))`, where `width` is the content width the
  grid lays cells out in (the window width less the grid's own padding) and 8 the spacing between
  cells, on both platforms. At an accessibility text size (iOS's accessibility sizes, Android's font
  scale of 1.5 or more) it has half that, rounded down and never under one. Both platforms assert
  the cases in `fold-cases.json`, among them 400 → 2, 600 → 2, 900 → 3, 1200 → 4 and 1333 → 5. *(changed in 021)*
- **PAN-068** The tiles of a row are as tall as the tallest of them, so a name that wraps makes its
  whole row taller. *(changed in 021)*
- **PAN-069** On Android, beside a fold that splits columns, the search field is on one side of it
  and the filters on the other. When one side has no column, both are on the other side. On iOS both
  stay in the system's bars, which put them right of the fold on a partly open iPhone Duo.
  *(changed in 021)*

### Owned marks

- **PAN-044** Marking or unmarking is a single activation of the row, with no confirmation step,
  no edit mode to enter or leave, and no navigation away from the list: marking ten ingredients
  takes ten activations. The row shows the new state at once, before the store confirms it.
  *(changed in 002)*
- **PAN-045** The owned state the list shows comes from the pantry store's observed owned set,
  overlaid with any tap whose write has not yet landed. A tap's overlay ends when the store agrees
  with it, so the row never shows the old state between a successful write and the store's
  emission. *(changed in 002)*
- **PAN-046** Two taps on one ingredient in quick succession end on the last action and leave one
  record for that ingredient. The state layer keeps only the latest write per ingredient in
  flight and cancels a superseded write before it reaches the store. *(changed in 002)*
- **PAN-047** Every mark is recorded and kept with no network connection at any point.
  *(changed in 002)*
- **PAN-048** Marks survive app termination, device restart and app update. An update to the
  bundled catalog never migrates or deletes a mark. *(changed in 002)*
- **PAN-049** A mark whose ingredient is not in the loaded catalog (an orphan) is never shown: the
  list omits it entirely, never renders a nameless row, never deletes the record, and reports it on
  the orphaned pantry record channel (PAN-059). It does not crash or corrupt the list.
  A mark for an always-owned ingredient
  is not an orphan, because the catalog has it. *(changed in 028)*

### The pantry store

- **PAN-050** Each platform exposes the pantry to its state layer through one injectable
  abstraction, `PantryClient` on iOS and `PantryRepository` on Android, whose surface is plain
  value types: no `@Model` instance, `ModelContext`, entity or DAO crosses it. A state-layer test
  can substitute an in-memory implementation without touching SwiftData or Room. Its operations,
  stated by effect: *(changed in 002)*

  | Operation | Effect |
  |---|---|
  | Read owned set | Returns the `ingredientId`s with an undeleted record for the current owner. Order is not part of the contract |
  | Mark owned | Applies the *Mark* transitions in the model. Idempotent |
  | Mark not owned | Applies the *Unmark* transitions. Idempotent |
  | Observe | Emits the owned set on every change, so the list reflects a write without re-reading on a timer |

- **PAN-051** A pantry record carries a stable UUID `id` (its primary key, distinct from the
  ingredient id), an `ingredientId` (not a foreign key the store enforces: the catalog is not in
  the database and a record may outlive its ingredient), an `ownerId` that is never null, an
  `updatedAt` UTC timestamp set on creation and on every change, and a `deletedAt` UTC timestamp
  that is null while owned. *(changed in 002)*
- **PAN-052** Owned means a record exists for `(ownerId, ingredientId)` with `deletedAt` null.
  No record and a soft-deleted record both mean not owned and are indistinguishable in the
  interface. Unmarking sets `deletedAt` rather than erasing the record. *(changed in 002)*
- **PAN-053** At most one undeleted record exists per `(ownerId, ingredientId)`, enforced by the
  store, not by callers. The store's transitions are: *(changed in 002)*

  | From | Action | To |
  |---|---|---|
  | No record | Mark | Insert: new `id`, `deletedAt` null, `updatedAt` now |
  | Record, `deletedAt` null | Unmark | Same `id`, `deletedAt` now, `updatedAt` now |
  | Record, `deletedAt` non-null | Mark | Same `id`, `deletedAt` null, `updatedAt` now. Revival, never insert |
  | Record, `deletedAt` null | Mark (no-op) | No write, no `updatedAt` bump |
  | Record, `deletedAt` non-null | Unmark (no-op) | No write |

- **PAN-054** The store applies calls in the order it receives them, one at a time, and each
  operation sets a desired state (owned true or false) rather than toggling, so repeating a call
  converges. *(changed in 002)*
- **PAN-055** The local owner identifier is a UUID generated once, on first launch, and kept
  outside the pantry store in the platform's small-value store (`UserDefaults` on iOS,
  `SharedPreferences` on Android). It is never null, never shared across installations, and never
  regenerated while it survives; a stored value that is not a UUID is replaced. It is stamped on
  every record the store writes and is read through its own injectable dependency so a test can
  pin it. Records carrying another owner's id are invisible to the current owner: not deleted and
  not adopted. *(changed in 002)*
- **PAN-056** The pantry store's schema is version 1 on both platforms, declared explicitly from
  the first record, with no migration stages yet. A store written at version 1 opens and reads
  with the current app (P9). *(changed in 002)*
- **PAN-057** The store does not merge or resolve conflicts, never purges soft-deleted records,
  and records no quantities: ownership is binary. *(changed in 002)*
- **PAN-058** Each row below is covered by a store-level test on each platform, and
  `make verify-expectations` fails when a row id is not named in both store suites. P11 and P12
  are asserted at the store as convergence for calls received in order; that the last of two taps
  wins is asserted at the state layer (PAN-046). *(changed in 002)*

| # | Given | When | Then |
|---|---|---|---|
| P1 | An empty store | Read owned set | Empty. Not an error, not null |
| P2 | An empty store | Mark ingredient X | One record: new id, `ingredientId` X, owner = current, `deletedAt` null, `updatedAt` set |
| P3 | X is owned | Unmark X | Same record id. `deletedAt` set, `updatedAt` advanced. **Record count unchanged** — no row is removed |
| P4 | X was marked then unmarked | Mark X again | Same record id revived: `deletedAt` null, `updatedAt` advanced. **Still exactly one record for X** (FR-020) |
| P5 | X is owned | Mark X again | No write. `updatedAt` **unchanged** — a no-op must not win a later last-write-wins merge |
| P6 | X is soft-deleted | Unmark X again | No write. `updatedAt` unchanged |
| P7 | X owned, Y soft-deleted, Z never touched | Read owned set | `{X}` only |
| P8 | Several ingredients marked | Close the store and reopen it | Identical owned set. This is the durability claim in FR-018, asserted rather than assumed |
| P9 | A store written at schema version 1 | Open it with the current app | Reads successfully. The round-trip that makes a future migration's absence fail loudly ([R9](../002-ingredient-pantry/research.md#r9--what-actually-needs-migrating)) |
| P10 | Records owned by a different owner id | Read owned set for the current owner | Those records are invisible. Not deleted, not adopted (FR-019a, R6) |
| P11 | Mark X twice in immediate succession, without awaiting the first | Both complete | One record for X, owned. The end state matches the last action and no duplicate exists |
| P12 | Mark X then unmark X without awaiting | Both complete | One record for X, soft-deleted. Ordering is preserved, not raced |
| P13 | A record whose `ingredientId` is absent from the catalog | Read for display | The ingredient list omits it entirely, no nameless row appears, the record is **not** deleted, and the orphan is reported on its own diagnostic channel (FR-018) |
| P14 | Any write | Inspect the record | `ownerId` is non-null, and equals the injected owner identity. A null owner is a contract violation, not a default (FR-019a) |

(The FR and R numbers in the rows are 002's: [spec](../002-ingredient-pantry/spec.md) and
[research](../002-ingredient-pantry/research.md).)

### Diagnostics

The general rules for diagnostics channels (injectable, device-local delivery, reported by the
state layer) are in [app-shell](./app-shell.md) and
[`specs/contracts/diagnostics.md`](../contracts/diagnostics.md). The pantry adds two channels.

- **PAN-059** The pantry reports on two channels of its own, distinct from each other and from
  the catalog channels. A mark for an always-owned ingredient is not an orphan and is not reported.
  A store failure is also a report; an orphaned record never is
  ([diagnostics](../contracts/diagnostics.md#the-reports)). *(changed in 029)*

  | Channel | Carries | Privacy |
  |---|---|---|
  | Orphaned pantry record | The orphaned `ingredientId` and the count of orphans found | **User-scoped.** That a person owns a particular bottle is their data, so the channel is redacted: iOS marks the values private, Android does not write them |
  | Pantry store failed | Which operation failed (`open`, `read`, `observe` or `write`) and the error's type and, on iOS, the system's domain and code | **No user data.** Never an `ingredientId`, never a count of marks |

- **PAN-060** *Pantry store failed* fires once per failure, and each failure is reported before
  the state it causes is shown. *(changed in 002)*

### When the store fails

- **PAN-061** A store failure never crashes the list or quietly rewrites what the person sees.
  *(changed in 002)*
- **PAN-062** If the on-disk store cannot be opened, `open` is reported and the list works on an
  in-memory store for the rest of the session. Marks made then do not survive termination; this is
  the one place PAN-048's durability is knowingly not met. *(changed in 002)*
- **PAN-063** If a write fails, `write` is reported and that one ingredient returns to the store's
  state; if the store cannot be read either, it returns to its state before the tap. Other marks
  are never cleared to fill the gap. A failed write is never left staged in the store, where a
  later write could save it. A write cancelled because a later tap superseded it is not a failure.
  *(changed in 002)*
- **PAN-064** If a read or the observation fails, the failure is reported and the list keeps the
  last owned set it had. It does not empty. *(changed in 002)*

### Removed

None.

## Copy

Every string the ingredient list shows or speaks, verbatim. The loading label, the four non-list
presentations, the controls and the row copy are fixed here; the destination labels (`Recipes`,
`Ingredients`) are in [app-shell](./app-shell.md) and recipe strings in
[recipes](./recipes.md). Templates use `<name>`, `<category>`, `<n>` and `<total>`; each platform
interpolates them its own way, and their shape and literal words are the contract. All rows below
are as last changed in 002.

### Loading

| Element | String |
|---|---|
| Ingredients loading | `Loading ingredients` |

### Empty ingredient catalog

| Element | String |
|---|---|
| Heading | `No ingredients yet` |
| Body | `The ingredient list is empty. Ingredients will appear here once the catalog includes some.` |
| Announcement | `No ingredients yet. The ingredient list is empty.` |

### Ingredient catalog cannot be read

| Element | String |
|---|---|
| Heading | `Couldn't load ingredients` |
| Body | `Something went wrong reading the ingredient catalog. Try closing and reopening the app.` |
| Announcement | `Error. Couldn't load ingredients. Something went wrong reading the catalog.` |

The `Error. ` prefix stops a failure being heard as an empty catalog when only the first phrase is
read.

### Filter matches nothing

| Element | String |
|---|---|
| Heading | `No matches` |
| Body | `No ingredients match the current search and filters. Try clearing one.` |
| Announcement | `No matches. No ingredients match the current search and filters.` |

### Owned filter active, pantry empty

| Element | String |
|---|---|
| Heading | `Your bar is empty` |
| Body | `Mark ingredients you own and they'll appear here.` |
| Announcement | `Your bar is empty. Mark ingredients you own and they'll appear here.` |

### Controls and announcements

| Element | String |
|---|---|
| Search field placeholder | `Search ingredients` |
| Category control label | `Filter by category` |
| Owned-only control label | `Owned only` |
| Clear-filters control | `Clear filters` |
| Row action when not owned | `Mark as owned` |
| Row action when owned | `Mark as not owned` |
| Row label when owned | `<name>, <category>, owned` |
| Row label when not owned | `<name>, <category>, not owned` |
| Narrowing announcement | `Showing <n> of <total> ingredients` |

### Row copy

| Element | Rule |
|---|---|
| An ingredient row | One accessibility element reading `"<name>, <category>, owned"` or `"<name>, <category>, not owned"` — see FR-026 |
| Category names | Rendered in sentence case: `Spirit`, `Liqueur`, `Mixer`, `Juice`, `Syrup`, `Bitters`, `Garnish`, `Other` |

### Strings only one platform has

Platform chrome, not shared copy (constitution, Principle III), so it is outside the tables: the clear
button in Android's search field is labelled `Clear text` (PAN-070; iOS uses the system search field's
button). *(changed in 021)*

## Contract versions

None. This area owns no versioned shared contract. The pantry store's own schema version (1) is a
rule, PAN-056.

## Shared fixtures

| Fixture | Asserts |
|---|---|
| [`filter-cases.json`](../contracts/fixtures/filter-cases.json) | PAN-003, PAN-020 to PAN-028, PAN-030, PAN-036: normalisation, matching, ordering, composition, soft deletion is not ownership, and which nothing-visible message applies. Its 26 cases and expected names are the assertion; each is run under the default locale and under Turkish. Every case assumes the file's `pantry` block (owned and soft-deleted ids), unless it carries a `pantryOverride`, which replaces that block for that case only |
| [`fold-cases.json`](../contracts/fixtures/fold-cases.json) | PAN-038 to PAN-043: the fold decision's column counts and widths, and the sum invariant |
| [`valid-minimal.json`](../contracts/fixtures/valid-minimal.json) | PAN-012: the populated presentation in the ingredient screens' state-layer tests |
| [`empty-catalog.json`](../contracts/fixtures/empty-catalog.json) | PAN-014: the empty-catalog presentation, not an error |
| [`not-json.json`](../contracts/fixtures/not-json.json) | PAN-015: the unreadable presentation, not the empty one |
| [`malformed-ingredient.json`](../contracts/fixtures/malformed-ingredient.json) | PAN-010, PAN-011: every other ingredient listed and the skip reported once by the shared load with the recipe list absent |

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| PAN-008 | The row's action label is exposed as the platform's action label (VoiceOver announces it as the button's action) | `Mark as owned` / `Mark as not owned` is set as the row's `accessibilityHint`, with the button trait (`IngredientsView.swift`, `IngredientRowView`) | Set as the row's `onClickLabel` with `Role.Button` (`IngredientsUi.kt`, `IngredientRow`) | 2026-12-26 |
| PAN-017 | Empty bar when owned-only is on and the pantry is empty | Owned-only shows the empty-bar copy when the person owns no ingredient that is in the catalog, so a pantry holding only orphaned marks counts as empty (`IngredientsFeature.swift`, `emptiness`) | Same: orphaned marks are dropped from the owned set before the check (`IngredientsPresenter.kt`, `visibleOwned`; `IngredientsScreen.kt`, `emptiness`) | 2026-12-26 |
| PAN-041 | A fold applies when `maxX > 0` and `minX < contentWidth` | Follows the rule; a zero-width fold inside the content applies with a zero gutter (`IngredientGridPlan.swift`, `make`) | Also returns no plan when `maxX <= minX`, so a zero-width fold falls back to the adaptive grid (`IngredientsUi.kt`, `foldGridPlan`) | 2026-12-26 |
| PAN-059 | The orphan channel carries the orphaned `ingredientId` and the count | Carries the count only, marked private (`ios/HomeBar/Sources/Catalog/DiagnosticsClient.swift`, `recordOrphanedPantry`) | The count is passed to the channel but the log line writes neither id nor count (`android/.../catalog/Diagnostics.kt`, `orphanedPantry`) | 2026-12-26 |
| PAN-064 | A failed read or observation is reported on *Pantry store failed* | Never reports `read` or `observe`: the observation's first read and the re-read after a failed write use `try?` and report nothing (`ios/HomeBar/Sources/Pantry/PantryClient.swift`, `backed`; `IngredientsFeature.swift`, `toggleOwned`) | Reports `observe` when the observation fails (`IngredientsPresenter.kt`); the screen never calls a separate read, so `read` is never reported | 2026-12-26 |
| PAN-063 | After a failed write the ingredient returns to the store's state; only if the store cannot be read does it return to its state before the tap | Re-reads the store after the failure and shows that; if the read fails, reverts only that ingredient (`IngredientsFeature.swift`, `toggleOwned`) | Does not read the store: drops the tap's overlay, so the row shows the last owned set the observation emitted (`IngredientsPresenter.kt`, `ToggleOwned`) | 2026-12-26 |

## Not built yet

- **007, pantry save-failure notice** (PR #26, branch `007-pantry-store-failure-notice`,
  `specs/007-pantry-store-failure-notice/`). Adds a store notice for the whole session when the
  pantry runs on a temporary store, and a write notice naming the ingredient for ten seconds after
  a failed write, both decided by the state layer and announced; adds a durability report to the
  store boundary (its D1 to D3 rows) and notice expectations (N1 to N14); amends 002 FR-018 and
  SC-003. Would touch PAN-048, PAN-050, PAN-062, PAN-063, PAN-064 and the Copy section.
- **003, platform UI components** (PRs #18 and #27, branches `003-ui-components` and
  `003-ui-components-plan`). One ingredient-row component per platform whose owned, not-owned and
  pressed states differ by shape as well as colour, with the category beneath the name on both
  platforms, and one state-message component for the four messages. Would touch PAN-007, PAN-008
  and PAN-012 to PAN-018; the announced copy is to stay as here.
- **016, sign-in** (PR #92, branch `016-sign-in`). Signed in, records are owned by the account's
  user id; signed out, by the local owner, so signing out shows nothing owned. Would touch PAN-027,
  PAN-055 and PAN-058's P10 and P14.
- **017, custom cocktails** (PR #93, branch `017-custom-cocktails`). Puts the owner identity the
  pantry uses behind one boundary shared with custom cocktails, and reuses this area's name search
  to pick ingredients. Would touch PAN-055, and reuses PAN-022 and PAN-025 without changing them.
- **Owed by 002, not yet due.** SC-001a: no schema migration may run on the path to first paint.
  Both platforms open the pantry store while reaching first paint, so this is owed at pantry
  schema version 2 (PAN-056), not before.
- **Deliberately unscheduled in 002.** `TODO(ASCII_NAME_REACHABILITY)`: expanding `ø`, `ł`, `æ`
  as `ß` is expanded would invert PAN-023's first, second and third rows and the
  `non-decomposable-ascii` fixture case, and is a contract change. An ingredient detail view, with
  "which cocktails use this", is out of scope (PAN-007).

## History

| Change | What it changed here | Record |
|---|---|---|
| 029 | Filter criteria are kept across a move to any other destination, now that there are three (PAN-034) | [specs/029-error-reporting](../029-error-reporting/) |
| 029 | A store failure is also a report, with the system error's domain and code on iOS; an orphaned record is not (PAN-059) | [specs/029-error-reporting](../029-error-reporting/) |
| 028 | Always-owned ingredients are left out of the list, search, filters and counts, and a mark for one is no orphan (PAN-001, PAN-031, PAN-035, PAN-049, PAN-059) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 026 | A tile takes its ingredient's own color, not its category's; the picture's color and the contrast of ingredient colors (PAN-066, PAN-067, PAN-076) | [specs/026-ingredient-colors](../026-ingredient-colors/) |
| 021 | Placeholders the size of the tiles while the ingredients load, with the search field shown and, on Android, disabled with the filter chips (PAN-013, PAN-073 to PAN-075) | [specs/021-visual-design](../021-visual-design/) |
| 021 | Each message has a drawing, errors a warning mark; `Clear filters` can be reached under both messages that have it (closes #202); the messages stay on one side of a hinge (PAN-071 to PAN-073) | [specs/021-visual-design](../021-visual-design/) |
| 021 | The search field has a control that empties the search term only (PAN-070) | [specs/021-visual-design](../021-visual-design/) |
| 021 | Two tiles to a row on a phone, by a new column rule with 8 between tiles; a row's tiles share a height; beside a fold Android's search and filters are on opposite sides (PAN-037, PAN-039, PAN-040, PAN-042, PAN-065, PAN-068, PAN-069) | [specs/021-visual-design](../021-visual-design/) |
| 021 | The ingredient row is a tile with its category's picture and color; owned and not owned differ by fill and mark (PAN-066, PAN-067); Android puts `Owned only` before the categories (PAN-029) | [specs/021-visual-design](../021-visual-design/) |
| #187 | iOS: activating an ingredient row through its accessibility element now marks it, as PAN-007 already required; hosted tests assert the row's one action (PAN-007, PAN-008). No rule changed | Issue #187 |
| 020 | Each empty, nothing-visible and error message is announced when it appears, and on iOS after the narrowing text (PAN-018), which closes its iOS difference; the category control is labelled `Filter by category`, not `Categories`; the label may be spoken only, with `Owned only` outside its group, and Android's category chips gained the label (PAN-029) | [specs/020-screen-reader-parity](../020-screen-reader-parity/) |
| 018 | PAN-065 states the adaptive column rule, which no area held after the split (found while repointing code comments) | [specs/018-living-specs](../018-living-specs/) |
| 010 | The shipped ingredient list became the IBA catalog's 118 ingredients (68 kept with their ids, 50 new; Brandy, Cointreau, Pernod and Gold rum split out in #101). Marks on kept ingredients carried over; marks on dropped ones became orphans under PAN-049. No rule here changed | [specs/010-iba-catalog](../010-iba-catalog/) |
| 006 | The list takes its ingredients from the one shared catalog load and reports no catalog problem; a screen entered after the read shows its final state with no loading state (PAN-010) | [specs/006-shared-catalog-load](../006-shared-catalog-load/) |
| #45 | Android ingredient presenter tests wait for the expected state; tests only, no behaviour change | PR #45 |
| #37 | iOS: the narrowing banner is a pinned header inside the list, so it stays in view without stranding the large title (PAN-031) | PR #37 |
| 002 | Created the area: the ingredient list, its presentations and copy, search and filters, the grid and its fold decision, owned marks, and the pantry store (PRs #4, #17) | [specs/002-ingredient-pantry](../002-ingredient-pantry/) |
