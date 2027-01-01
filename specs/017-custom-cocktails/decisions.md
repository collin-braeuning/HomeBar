# Decisions: Custom Cocktails (017)

Every decision made while specifying this feature, in one place for review. Nobody could be asked
overnight (2026-12-25), so every call below was made by the agent under the agreed split
(Collin, 2026-12-18: implementation calls made and recorded; product calls brought to him, or,
when he's away, made with a recommendation and recorded clearly for review). **★ marks a product
call**: what a person sees, what the spec promises, or scope. All of them are **pending Collin's
review**; each says what would change if he picks otherwise.

D-numbers are the calls in spec.md's Clarifications; A-numbers are implementation calls from the
plan and research.

## For Collin to review (★ product calls, most consequential first)

| # | Call (recommended, taken) | Why | If you pick otherwise |
|---|---|---|---|
| D1 ★ | **Build custom cocktails now, local-first, without waiting for #63.** Each cocktail is owned by the device's local owner id (the pantry's and favorites'); #63 later claims those records for an account. "Tie custom cocktails to a user account" moves to #63 / v3 sync. | Your issue says "#63 must be done first", but the constitution puts authoring in v2 (no backend) and accounts in v3, and Principle IV's owner reference exists so accounts can arrive later without a migration. Waiting would block the v2 milestone on the least settled item on the board. The trade: until #63, cocktails live on one device, like the pantry today. | "Wait for #63": nothing in this spec changes (the store asks the owner boundary either way); Part 1 just starts after #63 merges, and v2 waits with it. |
| D2 ★ | Custom cocktails sit in the recipe list's match groups like any recipe, and count toward "Worth buying next". | Someone who writes their own drink wants to know if they can make it tonight; one list keeps "what can I make" the main view. | A separate "Your cocktails" section or tab: a new list state and screenshots, and they'd stop appearing in Ready / One away. |
| D5 ★ | Three parts, one per user story, each its own PR: US1 create, US2 edit and delete, US3 photo. Custom ingredients, sharing and the account tie are later work. | Matches your "sub issues revolving around user stories"; each part is finishable on both platforms (Principle VII). Ingredient selection and handwritten steps are inside US1 because a cocktail can't be saved without them. | More parts (picker and steps as their own) would leave half an editor on `main`; fewer would make one very large PR. |
| D6 ★ | Ingredients only from HomeBar's list in this feature; the empty search says "You can only use ingredients from HomeBar's list for now." | Keeps matching and the pantry unchanged. A person's own ingredients touch the pantry, the ingredient list, matching and the catalog's id rules, so they deserve their own spec. | Allowing free-text ingredients now: a new user-owned ingredient record, pantry marks for it, and the match engine taking user ingredients; roughly doubles Part 1. |
| D7 ★ | Type-to-search with each platform's own control: a searchable picker sheet on iOS, a text field with a drop-down of matches on Android (Material's exposed drop-down, the "dropdown with typing search" you named). | Principle III: same behaviour, native chrome. A drop-down menu over a long list is not idiomatic on iOS. | A drop-down on both: an iOS `Menu` with a search field is awkward and fights VoiceOver; or a full-screen picker on both. |
| D8 ★ | Measures: `ml` (whole), `oz` (quarter steps), `dashes`, `count`, or none; `parts` isn't an entry unit. Stored in ml; every quarter ounce reads back exactly. | Fits 008's units and #82's quantity with no change; `parts` is a way of reading a recipe. | Allow parts entry: needs a base line and changes how a custom cocktail stores amounts. Allow 010's bar spoons / `top`: wait for #50 or widen this feature's body. |
| D9 ★ | Steps are one free-text box; each non-empty line is a numbered step. | The "handwritten" feel you asked for, and reordering steps is just editing text. | A list of step fields with add / remove / reorder: more controls, more accessibility work, same stored data. |
| D17 ★ | If the custom-cocktail store can't be opened, the list says `Your cocktails can't be opened right now.` and New cocktail isn't offered for the session. No in-memory fallback. | A cocktail typed for two minutes that silently vanishes at the end of the session is worse than not offering it. Differs from the pantry and favorites, which fall back. | An in-memory fallback like the other stores, plus a warning in the editor. |
| D4 ★ | A `Yours` filter beside the favorites filter (screen state, off at launch). Folds into #62's filters if those land first. | With 90 drinks (#50) a custom cocktail is hard to find; sorting yours first would break 004's order. | Sort custom cocktails first in each group, or no filter. |
| D20 ★ | When an ingredient a custom cocktail uses leaves the catalog (#50 drops eight), the line keeps its saved name with `(no longer in HomeBar's list)`, counts as missing, is never suggested to buy, and editing asks for a replacement. | Honest, keeps the person's data, and needs no engine change. | Silently drop the line (could make a drink wrongly Ready), or hide the cocktail. |
| D3 ★ | Custom cocktails carry a `Yours` label on card and recipe screen; the source line reads `Source: Your recipe`. | Tells them apart from a catalog drink of the same name (D12) and fits #49's source line. | Another word (`Mine`, `Custom`), or an icon only (needs a spoken label anyway). |
| D16 ★ | A failed save keeps the editor open with everything typed and says `Couldn't save your cocktail. Try again.` | It's work the person did; never silent. | Silent retry: hides a real failure. |
| D18 ★ | Delete from the editor with a confirmation naming the cocktail; no undo; soft delete. | Simple and clear; the soft-delete tombstone is for sync, not an undo. | An undo snackbar / toast: needs a revive transition (S6 would change) and a timer. |
| D22 ★ | One photo per cocktail, from the photo library only (no camera), shown at the top of its recipe screen and not on list cards. | No permission prompts; least plumbing; the list stays uniform. | Camera too: Info.plist / FileProvider work per platform. Photos on cards: catalog cards have none, so the list mixes styles. |
| D10 ★ | Required: a name and one ingredient. Description and steps optional. | The catalog already allows a recipe with no steps. | Require steps: one more validation rule. |
| D11 ★ | Each line can be marked `Optional` and given a short preparation (`peel`, `leaves`). | Same meaning as 008's optional lines; preparation is how the catalog says "Orange peel". | Drop preparation: lines like "Mint leaves" can't be written. |
| D12 ★ | Duplicate names are allowed, including a catalog drink's name. | The `Yours` label tells them apart. | Refuse duplicates: a uniqueness check and copy for it. |
| D13 ★ | Limits: name 60, description 80, preparation 30, 20 lines, 30 steps of 300 characters; amounts 1–10000 ml, ¼–330 oz, 1–100 dashes or count. | Generous for real drinks, bounded for layout. | Any number can change; copy and fixtures follow. |
| D14 ★ | Lines can be moved up and down (US2); US1 keeps the order added. | Named actions work with screen readers on both platforms; drag-to-reorder doesn't, equally. | Drag handles: different on each platform, and need accessible alternatives anyway. |
| D19 ★ | Leaving with unsaved changes asks `Discard changes?`; with no changes, asks nothing. | Protects typed work without nagging. | Auto-save drafts: a draft store and more states. |
| D21 ★ | After saving a new cocktail, its recipe screen opens. | Shows the person what they made and where it landed. | Return to the list. |
| D24 ★ | Catalog recipes can't be edited or copied ("make it my own") in this feature. | The catalog is read-only (Principle IV). Copying is a good, small later addition. | Add "Make it my own" to US1: prefill the editor from a catalog recipe (about a day per platform). |

## Owner input used

| # | What Collin said | Where it went |
|---|---|---|
| O1 | Issue #64's text: stories for ingredient selection ("dropdown with typing search?"), handwritten steps, pictures, tying to an account; "#63 must be done first". | D1, D5, D7, D9, D22 |
| O2 | "when I ask for a feature to be speced out I mean the entire flow with an artifact about the decisions made" (2026-12-18). | This file |
| O3 | "each spec would be a PR"; a plan a Sonnet agent can follow goes on the issue (2026-12-19). | The PR; the plan comment |
| O4 | Don't tie UI and data layers together to fix data issues (2026-12-18). | No view reads the store; the merge happens in state (research R5) |
| O5 | 008: oz until a person chooses; 30 ml to the ounce; favorites filter as screen state (2026-12-23/24). | D8, D4, editor default unit (A11) |

## Agent decisions (implementation)

| # | Decision | Why | Where |
|---|---|---|---|
| D15 | Custom cocktails follow catalog recipes in the engine's input, oldest created first. | 004's "catalog order" for Ready and Not yet stays meaningful; the engine is unchanged. | research R5, FR-016 |
| D23 | Photos downscaled to a long edge of 1600 px, JPEG, metadata (including location) dropped by re-encoding, stored on the device only. | Sharp on any phone or tablet screen, a few hundred KB each; dropping location is a privacy default nobody should have to ask for. | research R9, FR-029 |
| A1 | A new store per platform (`UserRecipes.store`, `user-recipes.db`) at schema version 1. | As 008 A22: a new store migrates nothing; the S12 round-trip makes a missing future migration fail. | research R2 |
| A2 | One row per cocktail, lines and steps as one canonical JSON body. | One merge unit for v3; identical bytes on both platforms, so one fixture proves both; reusable by sharing. | research R2, R3 |
| A3 | `bodyVersion` separate from the store's schema version; an unknown body version is left out and reported, never rewritten. | The body can grow (010 measures) without a database migration; an old app never half-reads a newer body. | `user-recipe-body.md`, S13 |
| A4 | Each volume line stores `entryUnit` (`ml` / `oz`). | So opening and saving never changes an amount (25 ml would otherwise reopen as 0.75 oz and save as 23 ml). | research R3, FR-023 |
| A5 | Amount parsing is defined on characters and integers, accepts `.` and `,` in every locale, fractions and `¼ ½ ¾`; a shared fixture. | Platform number parsers disagree by locale; the Turkish test run would catch it late. | `amount-entry.md`, research R4 |
| A6 | Orphaned lines get a display-only ingredient (saved name + suffix, category `other`) for the engine and detail; next bottles filtered to catalog ids. | No engine or fixture change; never suggests an unbuyable bottle. | research R6 |
| A7 | iOS editor is its own reducer presented with `@Presents` as a sheet; Android editor is its own Circuit screen pushed on the stack. | Principle II; keeps catalog files under lint limits; each platform's idiom. | research R7 |
| A8 | Validation is a pure function with a shared fixture; it runs on Save, then live on each edit until valid. | One rule set and one copy table for both platforms; no errors shouting while the person is still typing. | `editor.md` |
| A9 | "Has changes" compares the normalised draft with what was opened. | Typing and deleting a character isn't a change. | `editor.md` *Leaving* |
| A10 | Picker shows at most 50 results, ordered by normalised name then id, with the count announced. | 76 ingredients today, 114 with #50; 50 keeps the drop-down usable. | research R8 |
| A11 | New lines default to `oz`, or `ml` for someone who reads in ml. | Matches what they read (008 O11's oz default). | `editor.md` |
| A12 | Character limits count user-perceived characters (Swift `Character`, Android `BreakIterator`). | `Piña` must be 4 on both platforms. | `editor.md` |
| A13 | SC-006's 16 ms is measured by hand with a 100-cocktail scenario; tests check correctness at 100. | Timing assertions on CI runners are flaky. | tasks T071, T072 |
| A14 | New folders `UserRecipes/`, `Editor/` (iOS) and `userrecipes/`, `editor/` (Android). | As 008's `Preferences/`, `Units/`; keeps lint limits. | plan Structure |
| A15 | A new `photoId` per photo; the replaced file is deleted after the record write; unreferenced files removed on open. | A sync can tell a changed photo by id; no orphan files after a crash. | research R9, S15–S19 |
| A16 | New diagnostics channel "User recipes store failed" (`open`, `read`, `observe`, `write`, `photo`; error type only); `diagnostics.md` not version-bumped. | Same shape as the pantry and preferences channels; 008 A31 precedent. | `user-recipes-store.md` |
| A17 | `scenarios.json` takes the next `schemaVersion` with `userRecipes`, `yoursOnly`, `editor`, screen `recipe-editor`, catalog kind `userStoreUnavailable`. | New keys are a bump under 005 and 008 A32. | research R13, T038 |
| A18 | Only the latest save of one cocktail is in flight (iOS cancel id; Android `Mutex`-serialised writes). | Same pattern as 002 / 008; S14. | `user-recipes-store.md` |
| A19 | Part 1 may be split into 1a (store and display, no entry point) and 1b (editor). | Review size; 1a is invisible without New cocktail, which satisfies merge gate 3. | plan Summary, tasks |
| A20 | A deleted record is never revived; saving or deleting it is refused. | No undo (D18); keeps tombstones final for sync. | data-model, S6 |
| A21 | On Android, the detail presenter pops itself when its custom cocktail is deleted (present before, gone now). | The editor is a separate screen on the stack; this keeps FR-027 without the editor knowing about the detail. | tasks T048 |
| A22 | Any fault refuses the whole body, and unknown keys are faults. | A person's own recipe is never shown partly; an older app never half-reads a newer body. | `user-recipe-body.md` |
| A23 | Android parses the body with `kotlinx.serialization`'s JSON tree but writes it with a hand-written canonical writer. | `encodeToString` doesn't promise key order or escaping that match iOS. | tasks T011 |
| A24 | No `source` field is stored for custom cocktails; `Your recipe` follows from ownership. | One fact, one place. | research R12 |
| A25 | The editor column is at most 640 pt / dp, centred, avoiding the hinge. | Forms stretched across a tablet are hard to read; Principle III's hinge rule. | `editor.md` *Layout* |

## Analyze findings (2026-12-25)

Cross-checked spec, plan, research, data model, contracts and tasks.

| Finding | Severity | Resolution |
|---|---|---|
| Opening an oz reader's editor would reconvert ml lines and save a changed amount | High | A4 `entryUnit`; FR-023, US2 scenario 2, store S4 test in T045 |
| US2 scenario 7 (flag on open) vs T047 (problem only on Save) disagreed | Medium | Flag (suffix) shown on open, problem on Save; T047 reworded |
| SC-006 asked for a timing test nobody could run reliably on CI | Medium | A13: by-hand measurement T071/T072; correctness test at 100 in T018/T019 |
| Research referred to calls by numbers decisions.md didn't define | Low | Renumbered to D15, D23, A13 |
| Every FR maps to at least one task; every SC to a task or a quickstart step | — | None needed |
| `Yours` vs #62's filters could produce two filter UIs | Medium | FR-018 and T026 say which path applies; note for #62 |
| `scenarios.json` version may be bumped by #82 / #62 too | Medium | T038 takes the next free number; Related items |
| `tests.yml` also changes in #61 (path filters) | Low | T007 adds two verify steps to the always-run `verify` job; note in Related items |
| Constitution: no conflict found. Principle VII v2 and Principle IV cover this as written | — | No amendment proposed |

## Noticed, not changed

- Principle IV says every user-owned *record* carries the four fields. Photos are files, not
  records; this spec ties each to its record by `photoId` and gives files no fields of their own.
  If Collin wants files covered explicitly, that's a PATCH clarification to the constitution, not
  proposed here.
- 001's FR-020 note said to revisit whether a person is told about skipped entries "if
  user-authored recipes in v2 make this a condition people can cause themselves". They can't here:
  the editor validates before saving, and a body that fails to decode (S13) is reported on the
  store channel. No user-facing notice is added.
- `specs/contracts/recipes.schema.json` is stale (issue #86); custom cocktails don't use it.

## Related items

| Item | Relation | What to watch for |
|---|---|---|
| **#63** user login with SSO (spec 016) | Collin said it comes first; D1 recommends building this first instead | 016 must say what signing in and out does with the local owner's records (custom cocktails, pantry, favorites): claim them for the account, or keep them per device. This store needs only the owner boundary to return the current owner. |
| **#50** IBA catalog (spec 010, PR #55) | Rebuilds ingredient ids, drops eight ingredients, adds measures | Custom-cocktail lines store catalog ingredient ids (D20). Ask 010 to state that an ingredient id is never reused for a different thing. If 010's half-ml / bar spoon / `top` measures land first, the editor still offers only D8's kinds; adding theirs is a small follow-up (a `bodyVersion` bump). Run T037 on 010's ingredient list. |
| **#49** recipe source (spec 009; #84, #85 / PR #88) | Source line | Custom cocktails show `Source: Your recipe` through #85's view if it's on `main`; otherwise Part 1 adds the line in 009's position and style. No `source` stored (A24). |
| **#62** recipe list filters (spec 015) | Filters beside favorites | `Yours` is one of 015's filters if it's on `main` first; otherwise a toggle beside favorites. 015 should treat custom cocktails as ordinary recipes in every filter (by spirit, by ingredient). |
| **#82** recipe quantity (spec 014) | Recipe screen | Custom cocktails store ml, dash and count exactly as catalog v3, so 014's multiplication works unchanged; T034 checks it. Both may bump `scenarios.json`. |
| **#7** two-pane (PR #24) | Selection and layout | After save the new cocktail is selected; after delete the selection clears (FR-014, FR-027). The editor is presented over both panes (sheet / full screen), not inside the detail pane. |
| **#14** UI components (PRs #18, #27) | Card and detail styling | The `Yours` label and source line sit on whichever card and detail are on `main`; the copper accent decision affects the label's colour only. |
| **#22** pantry save-failure notice (spec 007, PR #26) | Similar notice | D17's store notice is a list notice like 007's; if 007 lands first, reuse its notice style. |
| **#61** CI path filters (spec 012) | `.github/workflows/tests.yml` | T007 adds `verify-body-coverage` and `verify-draft-coverage` to the `verify` job; whichever merges second rebases its edit. |
| **#86** retire `recipes.schema.json` (spec 013) | None directly | Custom cocktails don't use the schema file. |
| Sharing by link or file (no issue yet) | The other half of v2 | Its own spec. `user-recipe-body.md` is designed so a share file can carry the body unchanged. |
