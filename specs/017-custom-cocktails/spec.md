# Feature Specification: Custom Cocktails

**Feature Branch**: `017-custom-cocktails` (spec and plan only, PR into `main`)

**Created**: 2026-12-25

**Status**: Draft (spec and plan only; no platform code yet)

**Input**: Issue #64, Collin: "Users should be able to create their own cocktails. This is likely
a larger issue that will need sub issues revolving around user stories such as - Ingredient
selection - dropdown with typing search? - Handwritten steps - Pictures - Tying custom cocktails
to a user account. Issue #63 must be done first." Planned in the overnight pass of 2026-12-25,
with the issue's suggestions used wherever a question was open and every product call recorded
for Collin's review.

**Builds on**: `001-recipe-catalog-browsing` (recipe list and detail, and the recipe record's
`ownerId`, which 001 reserved for exactly this: "`nil` means owned by the bundled catalog"),
`002-ingredient-pantry` (ingredient identity, name search, the pantry store pattern),
`004-match-tiers` (groups and next bottles), `008-recipe-options` (catalog format v3 lines,
units, favorites, the preferences store and its filter pattern), `011-keep-unsaved-choice`.

**Milestone**: the constitution's **v2 — submittable** is "recipe authoring and recipe sharing by
link or file, with no backend". This feature is the authoring half. Sharing is the other half and
gets its own spec (Out of Scope).

**Decisions**: every decision made while writing this spec, with its reason, is in
[decisions.md](./decisions.md). Product calls made without Collin's answer are marked ★ there and
here.

## Clarifications

Nobody could answer questions overnight, so each answer below was chosen as the recommended one.
Answers marked ★ are product calls (what a person sees, what the spec promises, scope), made on
Collin's behalf and listed first in [decisions.md](./decisions.md) for him to confirm or overturn.
Unmarked answers are implementation-level calls, each with its reason in decisions.md.

### Session 2026-12-25, run 1 (milestone, scope and where they show)

- **Q: The issue says "#63 must be done first". The constitution puts authoring in v2 (no backend)
  and accounts in v3, and Principle IV already makes every user record carry an owner reference
  from its first write. Build now, local-first, or wait for sign-in?** → ★ Build now, local-first.
  A custom cocktail is owned by the device's local owner id (the one the pantry and favorites
  already use). When #63 lands, signing in claims that owner's records for the account; "tie custom
  cocktails to a user account" becomes part of #63 and v3 sync, not of this feature. Nothing here
  needs a network, and nothing here blocks #63 (D1). Plan works either way: if #63 merges first,
  the store asks the same owner boundary and gets whatever owner #63 says is current.
- **Q: Do custom cocktails appear in the recipe list among the catalog's, and do they match the
  pantry?** → ★ Yes. They sit in 004's groups like any recipe, can be favorited, follow the chosen
  unit, and count toward "Worth buying next" (D2). A person who writes their own drink wants to know
  whether they can make it tonight.
- **Q: How is a custom cocktail told apart from the catalog's?** → ★ A `Yours` label on its card and
  on its detail, and the detail's source line reads `Source: Your recipe` (D3, matches #49's source
  line when that lands).
- **Q: How does someone find their own cocktails in a list of 24 (or 90 with #50)?** → ★ A `Yours`
  filter beside the favorites filter, working exactly like it: it narrows 004's groups, is screen
  state, off at launch, never saved (D4). If #62's filters (spec 015) are on `main` first, `Yours`
  becomes one of its filter options instead of a second toggle.
- **Q: Which user stories are in this feature?** → ★ Three, each a separate part with its own PR:
  US1 create a cocktail (name, ingredients, amounts, optional lines, steps), US2 edit and delete,
  US3 a photo. Custom ingredients, sharing, and the account tie are later work (D5, Out of Scope).

### Session 2026-12-25, run 2 (the editor)

- **Q: Can a cocktail use ingredients that aren't in HomeBar's ingredient list?** → ★ Not in this
  feature. Ingredients are chosen from the catalog's list, so a custom cocktail can be matched
  against the pantry with no change to how the pantry works. A person's own ingredients are a
  later spec; the empty search result says so plainly (D6).
- **Q: How is an ingredient chosen ("dropdown with typing search?")?** → ★ Type to search, on both
  platforms, with each platform's own control: a searchable picker sheet on iOS, a text field with a
  drop-down list of matches on Android. Matching is 002's name search (contains, ignoring case and
  accents), results in name order (D7).
- **Q: What measures can a line have?** → ★ An amount in `ml` (whole numbers) or `oz` (quarter
  ounces), a number of dashes, a plain count (`8` mint leaves), or no measure. `parts` is a way of
  reading a recipe, not of writing one, so it isn't offered (D8). Volumes are saved in ml, so 008's
  ml/oz/parts control and #82's quantity control work on custom cocktails unchanged; the line also
  remembers whether it was typed in ml or oz, so the editor reopens it exactly as typed.
- **Q: Are steps a list of fields, or free text?** → ★ One free-text box, written like a note. Each
  non-empty line becomes one numbered step on the recipe screen (D9). That is the "handwritten"
  feel the issue asks for, and reordering is just editing text.
- **Q: What must be filled in before saving?** → ★ A name and at least one ingredient. A short
  description and steps are optional, as the catalog already allows a recipe with no steps (D10).

### Session 2026-12-25, run 3 (lines, limits and names)

- **Q: Can a line be marked optional, and carry a preparation such as "peel" or "leaves"?** → ★
  Yes to both: an `Optional` switch per line (008's meaning: it doesn't count for matching) and a
  short optional preparation (D11).
- **Q: Can a custom cocktail have the same name as another, or as a catalog drink?** → ★ Yes. The
  `Yours` label tells them apart, and refusing "Negroni" for someone's own Negroni would be odd
  (D12).
- **Q: What are the limits?** → ★ Name 1–60 characters, description up to 80, preparation up to
  30, up to 20 ingredient lines, up to 30 steps of up to 300 characters each, amounts 1–10000 ml,
  ¼–330 oz, 1–100 dashes or count (D13). Generous for real drinks, small enough to lay out.
- **Q: Can ingredient lines be reordered?** → ★ Yes, in US2, with `Move up` and `Move down`
  actions on each line (reachable by screen readers on both platforms). US1 keeps lines in the
  order they were added (D14).
- **Q: What does the cocktail list order look like?** → Custom cocktails come after the catalog's
  in input order, oldest first, so 004's "catalog order" for Ready and Not yet reads as "catalog,
  then yours". 004's near-miss ordering is unchanged (D15).

### Session 2026-12-25, run 4 (failure, deletion and the catalog changing underneath)

- **Q: What happens if a save fails?** → ★ The editor stays open with everything typed, and says
  `Couldn't save your cocktail. Try again.` Unlike favorites, this is work the person did, so a
  failure is never silent (D16).
- **Q: What if the store holding custom cocktails can't be opened?** → ★ The recipe list shows the
  catalog as usual plus one quiet line, `Your cocktails can't be opened right now.`, and the New
  cocktail button is not offered for the session. There is no in-memory fallback: making a cocktail
  that silently vanishes at the end of the session would be worse than not offering it (D17).
- **Q: How does delete work?** → ★ From the editor (US2), with a confirmation that names the
  cocktail. No undo. The record is soft-deleted (Principle IV) and disappears from the list at
  once (D18).
- **Q: Leaving the editor with unsaved changes?** → ★ Asks `Discard changes?` with `Discard` and
  `Keep editing`. Leaving with no changes asks nothing (D19).
- **Q: An ingredient a custom cocktail uses leaves the catalog (#50 drops eight). What then?** →
  ★ The line keeps the name it had when it was saved and reads `Tonic water (no longer in
  HomeBar's list)`. It still counts as missing for matching if it is required, it is never
  suggested in "Worth buying next", and editing the cocktail asks the person to choose another
  ingredient or remove the line before saving (D20). Ingredient ids are never reused for something
  else (a rule asked of #50, Related items).

### Session 2026-12-25, run 5 (after saving, photos)

- **Q: What happens after saving a new cocktail?** → ★ Its recipe screen opens, so the person sees
  what they made and where it landed (D21).
- **Q: Photos: how many, from where, and shown where?** → ★ One photo per cocktail, picked from the
  photo library with the system picker (no camera in this feature, and no permission prompt is
  needed on either platform). Shown at the top of its recipe screen only, not on list cards, so
  the list doesn't turn half-picture, half-text (D22).
- **Q: How big is a stored photo?** → Downscaled so its long edge is at most 1600 pixels, saved as
  a JPEG on the device only, with its metadata (including location) dropped by re-encoding (D23).
- **Q: Can catalog recipes be edited, or copied into a custom cocktail?** → ★ No, neither. The
  catalog is read-only (Principle IV); "make it my own" is a good later addition and is listed in
  Out of Scope (D24).

### Session 2026-12-25, run 6 (second pass over the taxonomy)

- **Q: What does a card show for a custom cocktail with no description?** → The name and the
  `Yours` label; the description line is left out rather than shown empty (an implementation call,
  matching how 001's card treats a missing value). Edge Cases.
- **Q: Two windows (iPad, Android multi-window) editing the same cocktail?** → The last save wins
  and there is still one record (store row S14). No locking. Edge Cases.
- **Q: Does an analyze pass change anything a person sees?** → One thing: a volume line remembers
  whether it was typed in ml or oz, so reopening never changes an amount (A4). US2 scenario 2.

### Session 2026-12-25, run 7

- No questions left that would change the data model, the tests or what a person sees. Coverage:
  scope, data, flows, failure, accessibility, adaptive layout, versioning and cross-item effects
  are Clear. Performance is covered by 004 SC-002 with a bound on how many custom cocktails it is
  measured with (SC-006).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Make my own cocktail (Priority: P1)

A person who makes a drink HomeBar doesn't have writes it down: a name, the ingredients picked
from HomeBar's list by typing, each with an amount, any optional lines, and the steps as they'd
scribble them. It is saved on their device and shows up in the recipe list among the others,
labelled as theirs, in whichever group their bar puts it.

**Why this priority**: It is the authoring half of the v2 milestone, and nothing else in this
feature means anything without it. It also establishes the store every later part uses.

**Independent Test**: With a pantry holding gin, Campari and sweet vermouth, create "Negroni
Sbagliato-ish" with 30 ml Campari, 30 ml sweet vermouth and 30 ml gin, steps "Stir with ice" and
"Strain over a big cube". It opens on its recipe screen, labelled `Yours`, under Ready to make.
Close and reopen the app: it is still there.

**Acceptance Scenarios**:

1. **Given** the recipe list, **When** the person taps New cocktail, **Then** an empty editor opens
   with the name field focused.
2. **Given** the editor, **When** the person adds an ingredient and types `verm`, **Then** only
   ingredients whose names contain "verm" (ignoring case and accents) are offered, in name order,
   and choosing one adds a line for it.
3. **Given** a search that matches nothing, **When** the person types `yuzu`, **Then** the picker
   says `No ingredient called “yuzu”. You can only use ingredients from HomeBar's list for now.`
4. **Given** a line, **When** the person sets its measure, **Then** they can choose `ml`, `oz`,
   `dashes`, `count` or `no measure`, and an oz amount accepts quarter steps (`0.75`, `1.5`,
   `1 1/2`, `¾`).
5. **Given** the editor, **When** the person types steps on separate lines, **Then** each non-empty
   line becomes one step, numbered in order, on the recipe screen.
6. **Given** the editor has no name or no ingredient, **When** the person taps Save, **Then**
   nothing is saved and each problem is shown next to its field and announced.
7. **Given** a valid cocktail, **When** the person taps Save, **Then** it is saved, the editor
   closes and its recipe screen opens, labelled `Yours`, with `Source: Your recipe` at the end.
8. **Given** a saved custom cocktail, **When** the recipe list shows, **Then** its card carries
   the `Yours` label and sits in the group the pantry puts it in; its missing ingredients count
   toward "Worth buying next".
9. **Given** custom cocktails exist, **When** the person turns on the `Yours` filter, **Then** only
   their cocktails are listed, in their groups; with none, the list says `You haven't made any
   cocktails yet.` and how to start.
10. **Given** a custom cocktail, **When** the person favorites it or changes the unit, **Then** it
    behaves exactly as a catalog recipe does (008).
11. **Given** the app is closed and reopened, **When** the list shows, **Then** every custom
    cocktail is still there with the same content.
12. **Given** a save fails, **When** the person taps Save, **Then** the editor stays open with
    everything they typed and shows `Couldn't save your cocktail. Try again.`

---

### User Story 2 - Change or delete my cocktail (Priority: P2)

A person fixes a measure, reorders the lines, rewrites the steps, or deletes a cocktail they no
longer make.

**Why this priority**: Without it a typo is permanent, but a person can already make and use
cocktails with US1 alone.

**Independent Test**: Open a custom cocktail, tap Edit, change 30 ml gin to 45 ml, move gin to the
top and save: the recipe screen shows 45 ml gin first. Tap Edit, Delete, confirm: it is gone from
the list, and stays gone after relaunch.

**Acceptance Scenarios**:

1. **Given** a custom cocktail's recipe screen, **When** it shows, **Then** it offers Edit; a
   catalog recipe's screen does not.
2. **Given** the editor for an existing cocktail, **When** it opens, **Then** every field holds
   what was saved, each volume in the unit it was typed in (`25 ml` stays `25 ml` for someone who
   reads in oz, so opening and saving never changes an amount).
3. **Given** a line, **When** the person uses Move up or Move down, **Then** the line moves one
   place, and the action is offered to screen readers as a named action.
4. **Given** changes, **When** the person saves, **Then** the recipe screen and list show the
   changes at once and the record keeps its identity (favorites stay).
5. **Given** unsaved changes, **When** the person tries to leave the editor, **Then** they are asked
   `Discard changes?` with `Discard` and `Keep editing`; with no changes, nothing is asked.
6. **Given** the editor, **When** the person taps Delete cocktail and confirms, **Then** the
   cocktail leaves the list and its recipe screen closes; cancelling the confirmation changes
   nothing.
7. **Given** a line whose ingredient is no longer in HomeBar's list, **When** the editor opens,
   **Then** that line is flagged and saving is refused until it is changed or removed.

---

### User Story 3 - Add a photo (Priority: P3)

A person adds a photo of their drink from their photo library, sees it at the top of its recipe
screen, and can replace or remove it.

**Why this priority**: It makes a custom cocktail feel like theirs, but it is the most separable
part and the one with the most platform plumbing, so it comes last and can be cut without touching
US1 or US2.

**Independent Test**: Edit a custom cocktail, Add photo, pick one, save: the recipe screen opens
with the photo above the name. Relaunch: the photo is still there. Edit, Remove photo, save: it is
gone.

**Acceptance Scenarios**:

1. **Given** the editor, **When** the person taps Add photo, **Then** the system photo picker opens
   with no permission prompt, and choosing a photo shows it in the editor.
2. **Given** a cocktail with a photo, **When** its recipe screen shows, **Then** the photo is at
   the top, scaled to fit the width without cropping more than its aspect needs, and is described
   to screen readers as `Photo of <name>`.
3. **Given** a cocktail with a photo, **When** the person replaces or removes it and saves, **Then**
   the new photo (or none) shows, and the old one is no longer kept on the device.
4. **Given** a photo that can't be read, **When** the person picks it, **Then** the editor says
   `That photo couldn't be used. Try another.` and keeps any photo it had.
5. **Given** a cocktail with a photo, **When** the list shows, **Then** its card shows no photo.

---

### Edge Cases

- **Catalog loaded with no recipes, custom cocktails exist**: the list shows the custom cocktails,
  not the empty state.
- **Catalog can't be read**: the list shows 001's error state, as today; custom cocktails are not
  shown, because their ingredient names come from the catalog. New cocktail is not offered.
- **Pantry not read yet**: custom cocktails appear in 004's ungrouped list like the rest.
- **A custom cocktail whose every line is optional**: Ready for everyone, as 008 says for any
  recipe.
- **The same ingredient on two lines**: allowed, as the catalog allows it; matching follows 008.
- **An amount that doesn't parse, is zero, or is outside the limits**: refused at Save with
  `Enter an amount from 1 to 10000 ml.` (or the oz / dash / count wording in `contracts/copy.md`).
- **An oz amount that isn't a quarter step (`0.3`)**: refused, `Use quarter ounces, like 0.75 or 1.5.`
- **A decimal comma (`1,5`)**: accepted as `1.5` in every locale, including Turkish.
- **Steps with blank lines, or spaces around a line**: blank lines are dropped and each line is
  trimmed; a box of only blank lines means no steps.
- **A name that is only spaces**: counts as no name.
- **An ingredient that leaves the catalog** after a cocktail used it: see Clarifications run 4; the
  ingredient is never offered for new lines.
- **An ingredient renamed in the catalog**: the line shows the catalog's new name (001 FR-006: one
  name per ingredient, everywhere).
- **A favorite on a deleted custom cocktail**: ignored and not deleted, as 008 B4 treats any
  favorite whose recipe isn't listed.
- **Selected custom cocktail deleted where list and detail show side by side (#7)**: the selection
  clears and the list shows; on a phone the recipe screen closes.
- **`Yours` filter on and the last custom cocktail is deleted**: the filter's empty note shows.
- **The store can't be opened**: see Clarifications run 4. Reported on its own diagnostics channel.
- **A photo file missing on disk** for a cocktail that has one (deleted outside the app): the
  recipe screen shows no photo and the cocktail is otherwise unchanged.
- **Very large photo** (a 48-megapixel image): downscaled before it is saved; the editor stays
  responsive while it is processed.
- **Two saves of the same cocktail in quick succession**: the last one wins and there is one record.
- **The same cocktail open in two windows' editors**: the last save wins; there is one record.
- **No description**: the card shows the name and `Yours`, with no empty description line.

## Requirements *(mandatory)*

### Functional Requirements

**Saved data (all stories)**

- **FR-001**: A custom cocktail MUST be saved on the device in a store of its own, separate from
  the bundled catalog, the pantry store and the recipe-preferences store. The bundled catalog MUST
  NOT be written to.
- **FR-002**: Every custom cocktail record MUST carry a stable UUID, an `updatedAt` timestamp, a
  soft-delete marker and an owner reference from its first write (Principle IV), and the owner
  MUST be the same owner identity the pantry and preferences use, behind one injectable boundary
  per platform. The store MUST behave as `contracts/user-recipes-store.md` says, on both platforms.
- **FR-003**: The store's schema MUST start at version 1 with a round-trip test, and every later
  schema change MUST ship a versioned, tested migration (Principle IV).
- **FR-004**: A cocktail's ingredient lines and steps MUST be stored in the shape
  `contracts/user-recipe-body.md` defines, which both platforms encode and decode identically,
  proven by a shared fixture.
- **FR-005**: A write that changes nothing MUST NOT write or advance `updatedAt`.
- **FR-006**: Every feature MUST work with no network connection.

**Creating (US1)**

- **FR-007**: The recipe list MUST offer New cocktail whenever the catalog has loaded and the
  custom-cocktail store is open.
- **FR-008**: The editor MUST have a name, an optional short description, ingredient lines and a
  steps box, with the limits in `contracts/editor.md`.
- **FR-009**: Ingredients MUST be chosen from the loaded catalog's ingredient list by typing, using
  002's name normalisation and containment (`filtering.md`), results in name order (normalised
  name, then id), and the empty result copy in `contracts/copy.md`.
- **FR-010**: Each line MUST have one measure kind (`ml`, `oz`, `dashes`, `count`, `none`), an
  optional preparation and an `Optional` switch. Amount entry MUST follow `contracts/amount-entry.md`
  exactly on both platforms, proven by a shared fixture.
- **FR-011**: Volumes MUST be stored in whole millilitres: ml as typed, oz converted as
  `contracts/amount-entry.md` says, so that every quarter-ounce amount reads back as typed in 008's
  oz view.
- **FR-012**: Steps MUST be stored as the trimmed, non-empty lines of the steps box, in order.
- **FR-013**: Saving MUST be refused with every problem shown beside its field, worded as in
  `contracts/copy.md`, and the first problem announced to assistive technology, whenever the name
  is empty, there is no ingredient line, an amount is invalid, a limit is exceeded, or a line names
  an ingredient no longer in the catalog. Validation MUST follow the shared draft fixture.
- **FR-014**: After a successful save of a new cocktail, its recipe screen MUST open.
- **FR-015**: A failed save MUST keep the editor open with every field as typed and show the save
  error copy. It MUST NOT be retried by itself.

**Showing (US1)**

- **FR-016**: Custom cocktails MUST appear in the recipe list together with the catalog's, in
  004's groups and order, with custom cocktails after catalog recipes in input order, oldest
  created first. Matching and next bottles MUST include them (004's engine unchanged).
- **FR-017**: A custom cocktail's card and recipe screen MUST show the `Yours` label, and its
  recipe screen MUST end with `Source: Your recipe`. Both MUST be exposed to assistive technology.
- **FR-018**: The recipe list MUST offer a `Yours` filter that behaves as 008's favorites filter
  (FR-016 to FR-018 there): it narrows the groups, is off at launch and never saved, and with no
  custom cocktails shows the empty note in `contracts/copy.md`. With both filters on, only
  favorite custom cocktails show. It MUST NOT change matching or next bottles.
- **FR-019**: A custom cocktail MUST work with every recipe feature on `main` exactly as a catalog
  recipe does: favorites (008), the unit control (008) and, once merged, the quantity control
  (#82), list filters (#62) and the two-pane layout (#7).
- **FR-020**: A line whose ingredient id is not in the loaded catalog MUST show its saved name with
  the not-in-list suffix, count as missing when required, and MUST NOT appear in next bottles.
- **FR-021**: If the store can't be opened, the list MUST show the catalog, the store notice from
  `contracts/copy.md`, no custom cocktails, and no New cocktail button, and report once on the
  "User recipes store failed" diagnostics channel. A read or observe failure MUST keep what was
  last shown.

**Editing and deleting (US2)**

- **FR-022**: A custom cocktail's recipe screen MUST offer Edit; a catalog recipe's MUST NOT.
- **FR-023**: The editor for an existing cocktail MUST open with every saved value, each volume in
  the unit it was typed in. Opening and saving with no edits MUST change nothing (FR-005).
- **FR-024**: Each line MUST offer Move up and Move down (not shown where they can't apply), each
  exposed as a named accessibility action.
- **FR-025**: Saving an edit MUST keep the record's id, so favorites and selection survive.
- **FR-026**: Leaving the editor with changes MUST ask to discard; leaving with none MUST NOT.
- **FR-027**: Delete MUST ask for confirmation naming the cocktail, then soft-delete the record;
  the cocktail MUST leave the list, its recipe screen MUST close and the selection MUST clear.

**Photo (US3)**

- **FR-028**: The editor MUST offer Add photo, and Replace photo and Remove photo when there is
  one, using each platform's system photo picker, with no permission request.
- **FR-029**: A picked photo MUST be downscaled to a long edge of at most 1600 pixels, re-encoded as
  JPEG without its metadata, and stored on the device only, as `contracts/user-recipes-store.md`
  says. A replaced or removed photo's file MUST be deleted once the save succeeds.
- **FR-030**: The recipe screen MUST show the photo at the top, described as `Photo of <name>`;
  list cards MUST NOT show it. A missing file MUST show no photo and no error.
- **FR-031**: A photo that can't be decoded MUST leave the editor's photo unchanged and show the
  photo error copy.

**Everywhere**

- **FR-032**: Every new screen and control MUST have the copy in `contracts/copy.md` on both
  platforms, work at the largest text size, expose labels, values, errors and actions to VoiceOver
  and TalkBack, and adapt to compact and expanded windows and to the fold as `contracts/editor.md`
  says (Principle III).
- **FR-033**: Every new state transition MUST have a state-layer test on both platforms, and every
  store row in `contracts/user-recipes-store.md` a store-level test on both (Principle V).

### Key Entities

- **Custom cocktail (user recipe record)**: one per cocktail; id, owner, name, description, body,
  optional photo id, created and updated times, deleted marker. User data.
- **Recipe body**: the cocktail's lines and steps, in one versioned shape shared by both platforms
  (and, later, by sharing).
- **Line**: catalog ingredient id, the ingredient's name when saved, measure (amount in ml with
  the unit it was typed in, dash or count, or none), preparation, optional flag.
- **Draft**: what the editor holds before saving; never stored.
- **Photo**: one JPEG file per cocktail, named by its photo id. Lives beside the store, never in it.
- **Recipe (existing)**: a custom cocktail is shown as a `Recipe` whose `ownerId` is set; every
  catalog recipe's is `nil`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A person can make a three-ingredient cocktail with two steps in under two minutes,
  and finding an ingredient takes at most four typed characters for every ingredient in the
  catalog (checked by a script over the ingredient list: the shortest unique-enough prefix of
  each name narrows the results to ten or fewer).
- **SC-002**: Every custom cocktail saved before a restart is still there, identical, after it, on
  both platforms, asserted by store-level tests.
- **SC-003**: Both platforms pass every case of the shared body, amount-entry and draft fixtures
  with identical results.
- **SC-004**: Every quarter-ounce amount from ¼ to 330 oz entered in oz reads back identically in
  008's oz view (checked over the whole range in each platform's tests).
- **SC-005**: With VoiceOver and TalkBack, a person can create, edit and delete a cocktail using
  only the screen reader, with every field, error and line action announced in words.
- **SC-006**: With 100 custom cocktails, the recipe list still re-matches within 004's 16 ms
  budget.
- **SC-007**: No path in this feature makes a network request.

## Assumptions

- English copy only, as everywhere else in the app.
- The owner identity is the device's local owner until #63 defines accounts; the store never
  decides who the owner is.
- 30 ml to the ounce (008 A3).
- The catalog's ingredient list is the only source of ingredients in this feature.
- Photos are small enough on disk (a few hundred kilobytes each after downscaling) that no storage
  limit is needed beyond the 1600-pixel cap.

## Dependencies

- **Constitution v4.0.1**: no amendment needed. Principle VII's v2 milestone is exactly this
  feature plus sharing; Principle IV's record rules apply as written.
- **008 (on `main`)**: units, favorites, preferences store pattern.
- **#63 (spec 016)**: not a dependency (D1). It must say what happens to the local owner's records
  when someone signs in and out; this feature's records need nothing more than the owner reference
  they already carry.
- **#50 / PR #55 (spec 010)**: rebuilds the ingredient list and drops eight ingredients. Handled by
  FR-020; 010 is asked to state that ingredient ids are never reused. If 010's new measures
  (half ml, bar spoons, `top`) land first, the editor still offers only this spec's measure kinds;
  adding theirs is a small follow-up (Out of Scope).
- **#49 (spec 009, parts #84, #85)**: the `Source:` line. If #85 is on `main`, custom cocktails use
  its line with the text `Your recipe`; if not, US1 adds the line for custom cocktails only, in
  009's position and style.
- **#62 (spec 015)**: if on `main` first, `Yours` is one of its filters (FR-018).
- **#82 (spec 014)**, **#7 (PR #24)**, **#14 (PRs #18, #27)**: must work for custom cocktails
  (FR-019); whichever lands first sets the layout the others fit into.

## Out of Scope

- **Sharing by link or file** (the other half of v2): its own spec, building on this feature's
  body shape (`contracts/user-recipe-body.md` is written so a share file can reuse it).
- **Tying cocktails to an account and sync**: #63 and v3.
- **Ingredients the person adds themselves**: a later spec (pantry and matching would need them).
- **Copying a catalog recipe into a custom cocktail ("make it my own")**.
- **Taking a photo with the camera**, more than one photo, and photos on list cards.
- **Undo after delete**, and a trash or "recently deleted" list.
- **010's new measures** (half ml, bar spoons, `top`, ranges) in the editor.
- **Editing or hiding catalog recipes**.
