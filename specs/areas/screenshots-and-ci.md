# Screenshots and CI

**Area**: `screenshots-and-ci` · **Rule prefix**: `SCI`
**Covers**: Screenshot scenarios and their file names, what merge gate 6 needs in practice, the iPhone Duo captures; the tests workflow, its path rules, the linked-issue check, lint, keeping stacked pull requests up to date, and what each `make verify-*` check guards.
**Last checked against the code**: 2026-12-26, at ead837c, on iOS and Android

This document says what the repository's screenshot tooling and continuous integration do now, and
it is the source of truth for them (constitution, Principle I). The feature folders it names
explain why a rule changed: [005](../005-state-driven-screenshots/) for scenarios and rendering,
[012](../012-ci-path-filters/) for the path rules, and the pull requests in the History table for
the rest.

## Scope

In this area:

- The screenshot scenario contract (`specs/contracts/screenshots/scenarios.json` and the format it
  follows), how a platform applies a scenario, how images are rendered, named, copied into
  `docs/screenshots/` and recorded in its `manifest.json`.
- What merge gate 6 asks for in practice: which screens, which sizes, which images, and which
  images are device captures (the iPhone Duo fold postures) and how those are taken.
- The debug launch arguments the Duo captures use.
- `.github/workflows/tests.yml` (its jobs, runners and steps), the path rules that decide which
  jobs a pull request runs, `.github/workflows/linked-issue.yml`, lint (SwiftLint, ktlint, the
  pre-commit hook), the pre-push hook and `make stack-sync`, and each `make verify-*` target: what
  it guards and which files it reads.

Neighbouring topics and where they live:

- What each screen shows in a scenario's state (lists, detail, empty, failed and loading states,
  copy): [recipes](./recipes.md), [pantry](./pantry.md) and [app-shell](./app-shell.md). A scenario
  only supplies inputs; the screen's own rules decide the picture.
- What the scenario inputs mean to the app (favorites, the saved unit, the quantity, the owned
  filter, filter normalisation): [recipes](./recipes.md) and [pantry](./pantry.md).
- Fold postures, hinges and the layout every screen follows: [app-shell](./app-shell.md).
- The rules the verify checks enforce: the shipped catalog, its references, the IBA conversion,
  skip reporting and `expectations.md` in [catalog-format](./catalog-format.md); copy tables in
  [app-shell](./app-shell.md), [recipes](./recipes.md) and [pantry](./pantry.md); the pantry store
  rows in [pantry](./pantry.md); the recipe preferences rows in [recipes](./recipes.md); the match
  fixture in [matching](./matching.md); the unit fixture in [units](./units.md).
- The merge gates themselves: the constitution (`.specify/memory/constitution.md`, Development
  Workflow and Quality Gates). This area says how gate 6 is met, not what it is.

## Rules

### Gate 6 in practice

- **SCI-001** Merge gate 6 applies to the four screens the scenario contract names:
  the recipe list (`recipe-list`), the recipe detail (`recipe-detail`), the ingredient list
  (`ingredient-list`) and Settings (`settings`). A change that touches one of them re-renders every
  scenario of that screen on both platforms and commits the result under `docs/screenshots/`; a
  change that alters no screen's rendering, copy or layout retakes nothing. *(changed in 029)*
- **SCI-002** `docs/screenshots/` holds two kinds of image. **Rendered images** are drawn from a
  named scenario by each platform's real reducer or presenter, at both size classes, on both
  platforms, and are the gate 6 record for compact and expanded windows; they replaced the
  running-app captures. **Device captures** are the nine iPhone Duo fold-posture images
  and its twelve store listing images (SCI-040), which no renderer produces, because iOS reports a fold from hardware geometry that a
  rendered view cannot fake. Fold postures are not rendered on either platform; Android's foldable
  and `tablet-wide` sizes (SCI-009) are plain windows. *(changed in #331)*
- **SCI-003** Images are evidence only. Nothing in the repository fails a build because a rendered
  image differs from a committed one, and nothing records reference images to compare against
  (constitution, Principle V: snapshot tests are not required). A reviewer sees which images
  changed, were added or were removed in the pull request's diff of `docs/screenshots/`.
  *(changed in 005)*
- **SCI-004** Screenshots are rendered and refreshed on a contributor's machine. Continuous
  integration does not render, upload, compare, report on or pull images; it runs only the
  scenario contract check (SCI-024) and the state-layer tests that load every scenario (SCI-022).
  *(changed in 005)*
- **SCI-005** Each platform renders on the machine with its toolchain: iOS renders, and the
  iPhone Duo captures are taken, on a Mac with Xcode (the owner's MacBook Air); Android renders on
  any machine with the Android SDK and no emulator (in practice the owner's Windows PC, where the
  Makefile cannot run, so the Gradle and copy commands are run directly; see SCI-033). The two
  platforms may be refreshed on different machines and in different commits. *(changed in 005)*

### The scenario file

- **SCI-006** Scenarios are defined once, in `specs/contracts/screenshots/scenarios.json`, which
  both platforms' renderers and scenario loaders read. Neither platform defines a scenario of its
  own. The file is the source of truth for which rendered images exist; the table in
  `docs/screenshots/README.md` and SCI-015 below are summaries of it. *(changed in 005)*
- **SCI-007** The file's top level, *(changed in #331)*:

  | Key | Type | Rule |
  |---|---|---|
  | `schemaVersion` | integer | `8`. A reader MUST refuse any other value, `1` to `7` included, and fail the run, as catalog readers do. |
  | `note` | string | Free text. Ignored by readers. |
  | `sizes` | object | Exactly the six size classes of SCI-009. |
  | `pantries` | object | Named sets of owned ingredient ids (SCI-013). Keys are lowercase kebab-case. |
  | `scenarios` | array | One or more scenarios (SCI-010). Order is not significant. |

- **SCI-008** An unknown key at any level (top level, a size entry, a scenario, a scenario's
  `catalog`, `filters`, `recipeFilter` or `filterSheet`) MUST fail the contract check and both platforms' readers, so that a
  misspelt key cannot silently render the default. *(changed in 015)*
- **SCI-009** There are six size classes. `compact` and `expanded` carry one entry per platform.
  `tablet-wide`, `foldable-square`, `foldable-wide` and `foldable-closed` carry only an Android entry, and iOS
  renders nothing at them: the iPhone Duo's images come from the simulator (SCI-040). A scenario
  gets one of these four only by naming it in its `sizes`; the default stays `compact` and `expanded`.
  The keys of an entry, *(changed in #331)*:

  | Key | iOS | Android |
  |---|---|---|
  | `width`, `height` | points | dp |
  | `scale` (iOS) | display scale the image is drawn at | not present |
  | `density` (Android) | not present | Android density qualifier the image is drawn at (`xxhdpi`, `xhdpi`, `hdpi`, `420dpi`) |
  | `horizontalSizeClass` (iOS) | `compact` or `regular`, applied as a trait | not present |
  | `device` | the device the values come from; documentation only | same |

  The values of `compact` and `expanded` are those of the devices the first gate 6 captures were
  taken on:

  | Size class | iOS | Android |
  |---|---|---|
  | `compact` | 402 x 874 pt, scale 3, `compact` (iPhone 18 Pro) | 411 x 891 dp, `xxhdpi` (phone emulator) |
  | `expanded` | 1032 x 1376 pt, scale 2, `regular` (iPad Pro 13-inch (M5)) | 1333 x 800 dp, `hdpi` (phone emulator at 2000x1200, density 240) |
  | `tablet-wide` | none | 1440 x 810 dp, `xhdpi` (no device) |
  | `foldable-square` | none | 802 x 802 dp, `420dpi` (`foldable_1_1` emulator, open) |
  | `foldable-wide` | none | 1024 x 768 dp, `420dpi` (`foldable_4_3` emulator, open) |
  | `foldable-closed` | none | 480 x 768 dp, `420dpi` (`foldable_4_3` emulator, closed) |

  The foldable sizes are for the Google Play listing, which takes only exact 1:1, 4:3 and 10:16
  images with each side from 960 to 3,840 pixels. The pixel sizes follow
  [Google's own capture sizes](https://developer.android.com/google/play/requirements/screenshots-android-cli)
  for those emulators: 2106 x 2106 (2105 x 2105 here, since a window is a whole number of dp),
  2688 x 2016 and 1260 x 2016. Google doesn't give the density; `420dpi` is this project's choice.
  A render has no fold, as SCI-002 says.

  `tablet-wide` is for the same listing's tablet images, which
  [Google asks to be 16:9](https://support.google.com/googleplay/android-developer/answer/9866151);
  `expanded` is 5:3 on Android. It gives 2880 x 1620 pixels.

- **SCI-010** A scenario's keys, *(changed in 029)*:

  | Key | Required | Type | Default | Rule |
  |---|---|---|---|---|
  | `id` | yes | string | none | Equals `screen`, or `screen` + `-` + `variant`. Unique. |
  | `screen` | yes | enum | none | `recipe-list`, `recipe-detail`, `ingredient-list`, `settings`. The screen the image documents. |
  | `variant` | no | string | none | Lowercase kebab-case. Distinguishes states of one screen, and names what the image shows, not only which inputs it sets (`marked`, not `owned`, for a pantry with no filter). |
  | `destination` | yes | enum | none | `recipes`, `ingredients` or `settings`: the top-level destination selected at start. |
  | `catalog` | no | see SCI-011 | `"bundled"` | Where the state layer's catalog comes from. |
  | `pantry` | no | string | none (nothing owned) | A key of `pantries`. |
  | `filters` | no | object | none | Ingredient list filters (SCI-012). Only valid with `destination: ingredients`. |
  | `filtersApplied` | no | enum | `"initially"` | `"initially"`: the filters are part of the starting state. `"afterLoad"`: they are delivered after the screen has settled with no filter (SCI-020). Only valid with `filters` that set at least one criterion away from its default (a non-empty `query`, a non-empty `categories`, or `ownedOnly: true`), and not with a `pending` catalog. |
  | `openRecipe` | no | uuid | none | A recipe whose detail is open. Only valid with `destination: recipes`, and required when `screen` is `recipe-detail`. |
  | `favorites` | no | array of recipe uuids | `[]` | The favorites in the in-memory recipe preferences store. No duplicates. Only valid with `destination: recipes`. |
  | `unit` | no | enum | none (nothing chosen) | `ml`, `oz` or `parts`: the unit saved in that store. Only valid with `destination: recipes`. |
  | `recipeFilter` | no | object | none | The recipe list's filters at the start, each key optional: `favoritesOnly` (boolean), `liquors` (liquor names), `ingredients` (ingredient uuids) and `search` (the list's search, a string). Only valid with `destination: recipes`. |
  | `filterSheet` | no | object | none (closed) | The filter sheet is open with the filters that are on, its ingredient search holding `query` (string, optional). Only valid with `destination: recipes` and no `openRecipe`. |
  | `quantity` | no | integer | `1` | The recipe detail's quantity when it opens, 1 to 4. Only valid with `openRecipe`. |
  | `appearance` | no | enum | `"light"` | `light` or `dark`: the appearance the scenario is shown in (SCI-027). Any other value or type, `null` included, is a failure. |
  | `sizes` | no | array | `["compact", "expanded"]` | A non-empty subset of the size classes, without repeats. |

- **SCI-011** A scenario's `catalog` is one of: `"bundled"`, the catalog the app ships;
  `{ "fixture": "<file>" }`, a file at the top level of `specs/contracts/fixtures/`, whose outcome
  (loaded, empty, failed, with skips) is whatever `specs/contracts/expectations.md` contracts for
  that file, the scenario adding no expectations of its own; or `"pending"`, a source whose load
  never completes, so the state layer stays in its loading state for as long as the render waits.
  *(changed in 005)*
- **SCI-012** A scenario's `filters` object, *(changed in 005)*:

  | Key | Type | Default | Meaning |
  |---|---|---|---|
  | `query` | string | `""` | The search text, as typed. Normalised by the platform as the ingredient list's search rules say ([pantry](./pantry.md)). |
  | `categories` | array of category values | `[]` | The selected category set. Empty means no category restriction. Each value is one of the eight ingredient categories. |
  | `ownedOnly` | boolean | `false` | The owned-only filter. |

  Any combination is valid, including one that leaves nothing visible: a `query` no ingredient
  contains gives the ingredient list's "No matches" presentation, and `ownedOnly: true` with no
  `pantry` gives "Your bar is empty". The contract check MUST NOT reject either; which
  presentation results is the state layer's to decide.
- **SCI-013** `pantries` maps a kebab-case name to a list of owned ingredient ids. The file has
  two. `home-shelf`, with nine ingredients, is used by every gate 6 scenario that owns anything, so
  the owned pictures stay comparable. `store-shelf`, with twelve, is used only by the store listing
  scenarios (`store`, `store-ready`, `store-ready-dark`): more of it is early in the alphabet, so
  more checks show without scrolling, and the names under "Worth buying next" are short enough for
  one line. *(changed in #331)*
- **SCI-014** Versioning. Adding a scenario or a pantry, or renaming a scenario, is not a version
  change: it uses only keys the readers already understand, and ids are values, not keys. Adding a
  key, a screen, a destination or a catalog kind, or changing a default, is a `schemaVersion`
  bump, applied to the file, both platforms' readers and the contract check in the same change;
  each reader then accepts exactly the new version and refuses the one before. Version 2 added
  `filtersApplied` (005), version 3 added `favorites`, `unit` and `favoritesOnly` (008), version 4
  added `quantity` (014), version 5 added `appearance` (021), version 6 added `recipeFilter` and
  `filterSheet` in place of the top-level `favoritesOnly` (015), version 7 added the `settings`
  screen and destination (029), and version 8 added `tablet-wide` and the three foldable sizes (#331).
  *(changed in #331)*

### The scenario list

- **SCI-015** `scenarios.json` holds 39 scenarios: 62 rendered images on iOS and 82 on Android,
  144 in all. Every scenario renders the bundled catalog unless its row names another, owns nothing
  unless it names a pantry, and is light unless its row says dark. In the table, "both" is `compact`
  and `expanded`, and "foldables" is the three foldable sizes, on Android only. *(changed in #331)*

  | Scenario | Sizes | Inputs | Added by |
  |---|---|---|---|
  | `recipe-list` | both | none | 005 |
  | `recipe-detail` | both | Old Fashioned open | 005 |
  | `recipe-detail-brand` | both | Dark 'n' Stormy open | 028 |
  | `recipe-list-matched` | both | `home-shelf` | 004 |
  | `recipe-detail-matched` | both | `home-shelf`, Dry Martini open | 004 |
  | `recipe-list-matched-dark` | both | `home-shelf`, dark | 021 |
  | `recipe-detail-matched-dark` | both | `home-shelf`, Dry Martini open, dark | 021 |
  | `recipe-detail-ml` | both | `home-shelf`, Daiquiri open, unit `ml` | 008 |
  | `recipe-detail-parts` | both | `home-shelf`, Daiquiri open, unit `parts` | 008 |
  | `recipe-detail-quantity` | both | `home-shelf`, Old Fashioned open, quantity 2 | 014 |
  | `recipe-list-favorites` | both | `home-shelf`, favorites Daiquiri and Negroni, `recipeFilter` favorites only | 008 |
  | `recipe-list-favorites-empty` | both | `home-shelf`, no favorites, `recipeFilter` favorites only | 008 |
  | `recipe-list-filtered` | both | `home-shelf`, Whiskey, Gin and Lemon juice chosen | 015 |
  | `recipe-list-filter-sheet` | both, foldables | The same, the sheet open | 015 |
  | `recipe-list-filter-sheet-dark` | compact | The same, dark | 015 |
  | `recipe-list-filter-sheet-search` | compact | The same, the sheet's search `rum` | 015 |
  | `recipe-list-search` | compact | `home-shelf`, search `sour` | 015 |
  | `recipe-list-no-matches` | compact | `home-shelf`, search `zzz` | 015 |
  | `ingredient-list` | both | none | 005 |
  | `ingredient-list-marked` | both | `home-shelf`, no filter | 005 |
  | `ingredient-list-marked-dark` | both | `home-shelf`, no filter, dark | 021 |
  | `ingredient-list-owned-only` | both | `home-shelf`, owned filter on | 005 |
  | `recipe-list-empty` | compact | catalog fixture `empty-catalog.json` | 005 |
  | `recipe-list-failed` | compact | catalog fixture `not-json.json` | 005 |
  | `recipe-list-loading` | compact | catalog `pending` | 005 |
  | `ingredient-list-empty` | compact | catalog fixture `empty-catalog.json` | 005 |
  | `ingredient-list-failed` | compact | catalog fixture `not-json.json` | 005 |
  | `ingredient-list-loading` | compact | catalog `pending` | 005 |
  | `ingredient-list-search` | compact | query `rum` | 005 |
  | `ingredient-list-category` | compact | category `liqueur`, applied after load | 005 |
  | `ingredient-list-search-empty` | compact | query `zzz` | 005 |
  | `ingredient-list-bar-empty` | compact | owned filter on, nothing owned | 005 |
  | `settings` | both | none | 029 |
  | `settings-dark` | compact | dark | 029 |
  | `ingredient-list-store` | both, `tablet-wide`, foldables | `store-shelf`, no filter | #331 |
  | `recipe-list-store` | compact, `foldable-closed` | `store-shelf` | #331 |
  | `recipe-detail-store` | both, `tablet-wide`, foldables | `store-shelf`, Old Fashioned open | #331 |
  | `recipe-detail-store-ready` | both, `tablet-wide`, foldables | `store-shelf`, Manhattan open | #331 |
  | `recipe-detail-store-ready-dark` | both, `tablet-wide`, foldables | `store-shelf`, Manhattan open, dark | #331 |

- **SCI-016** Every id a scenario names resolves in the bundled catalog: the Old Fashioned, Dry
  Martini, Daiquiri, Negroni, Dark 'n' Stormy and Manhattan, Lemon juice and the ingredients of both
  pantries. A catalog change that would drop one of them must change the
  scenario in the same pull request, and the contract check (SCI-024) fails until it does.
  *(changed in #331)*

### Applying a scenario

- **SCI-017** A platform applies a scenario by supplying its inputs to the state layer, never by
  writing the resulting state, so a screenshot can only depict a state the app can reach. In order,
  *(changed in 029)*:

  1. Substitute the catalog source dependency with the scenario's `catalog`.
  2. Substitute the pantry dependency with an in-memory pantry holding exactly the scenario's owned
     ids, each as a live (not soft-deleted) record for the current owner. Substitute the recipe
     preferences dependency the same way, with an in-memory store holding exactly the scenario's
     `favorites` and `unit` for the current owner, for every scenario. The device's stored pantry
     and saved preferences are neither read nor written.
  3. Start at `destination`.
  4. Set the input fields the state layer already exposes for an initial selection (`openRecipe`,
     `quantity`, `recipeFilter`, `filterSheet`) and for filters. `quantity` seeds only the detail the scenario
     opens: a recipe opened after going back starts at 1. Values the state layer derives from
     these (the filtered list, the narrowed banner, the detail content) are computed by the state
     layer, not supplied.
     On both platforms, Settings shows version `1.0.0`, not the app's own, so that its images don't
     go out of date with every release.
  5. Let the state layer settle: the catalog load has finished (or, for `pending`, has started and
     not finished) and no effect is still in flight.

- **SCI-018** The inputs go in through each platform's existing seams, an intended asymmetry: on
  iOS the scenario loader builds an initial `RootFeature.State` holding only input fields
  (`destination`, `catalog.pendingSelectionID`, `catalog.pendingQuantity`,
  the recipe list's filters and filter sheet, `ingredients.criteria`) and overrides the shared catalog load, pantry
  and recipe preferences dependencies; on Android it returns the inputs `HomeBarGraph` takes (the
  catalog source, an in-memory pantry repository, an in-memory preferences repository, the start
  destination, the initial recipe id, criteria, recipe filters, quantity and filter sheet search).
  *(changed in 015)*
- **SCI-019** A `pending` catalog keeps both features in their loading state. iOS starts both
  features as already loading, so no load is ever requested; Android supplies a source whose read
  never returns. *(changed in 005)*
- **SCI-020** When `filtersApplied` is `"afterLoad"`, step 4 sets no filters. After step 5, and
  after the screen has completed a layout pass, each criterion that differs from its default is
  delivered as the action or event the screen's own control sends, settling as in step 5 after
  each, and the image is rendered only after the last has settled, *(changed in 005)*:

  | Order | Criterion | Delivered when | iOS (`IngredientsFeature.Action`) | Android (`IngredientsScreen.Event`) |
  |---|---|---|---|---|
  | 1 | `query` | non-empty | `queryChanged(query)`, once, with the whole text | `QueryChanged(query)`, once |
  | 2 | each of `categories` | listed | `categoryToggled(category)`, in contract order | `CategoryToggled(category)`, in contract order |
  | 3 | `ownedOnly` | `true` | `ownedOnlyChanged(true)` | `OwnedOnlyChanged(true)` |

  A layout pass is complete when the renderer's settle condition holds and the first frame has been
  laid out (iOS: the post-settle wait and the window's `layoutIfNeeded()`; Android: Compose idle
  with no "Loading" content description). This is still an input to the state layer, not interface
  driving, and adds no code path to release builds.
- **SCI-021** A reference the state layer cannot satisfy (an `openRecipe` or a favorite absent from
  the loaded catalog, an owned id the catalog does not contain) MUST fail the render with the
  scenario id, never fall back to a default screen. *(changed in 008)*
- **SCI-022** Both platforms' ordinary test suites (`make ios-test`, `make android-test`) load
  every scenario through the real state layer and assert that it settles into the state its
  variant names, with the owned set, the preferences store and the quantity the scenario gives,
  and that every after-load scenario settles to the same criteria, visible ingredient ids in
  order, narrowed and total counts, emptiness presentation and owned set as the same filters given
  initially. Both also assert that a schema version other than 8, a wrong preference, quantity
  or appearance value and a favorite the catalog lacks are refused; iOS also asserts an unknown key, an unknown
  pantry and an owned id the catalog lacks (`ios/HomeBarTests/ScenarioLoaderTests.swift`,
  `ScenarioQuantityTests.swift`; `android/app/src/test/kotlin/com/homebar/scenario/ScenarioLoaderTest.kt`,
  `ScenarioContractTest.kt`). This is why a change under `specs/contracts/`, other than to
  a `.md` file, runs both platform jobs (path rule 1). *(changed in #331)*
- **SCI-023** Scenario code exists only in debug builds: iOS compiles it under `#if DEBUG`
  (`ios/HomeBar/Sources/App/Scenario/`), Android keeps it in the `debug` source set
  (`android/app/src/debug/kotlin/com/homebar/scenario/`). No release build contains the scenario
  file or code that reads it. *(changed in 005)*

### The contract check

- **SCI-024** `make verify-screenshot-scenarios` (`scripts/verify-screenshot-scenarios.py`) reads
  `specs/contracts/screenshots/scenarios.json`, the file list of `specs/contracts/fixtures/` and
  the iOS copy of the bundled catalog, and fails, naming the scenario and the value, when: the
  `schemaVersion` is not 8; a key is unknown at any level; `sizes` is not exactly the six classes of
  SCI-009, each with exactly its platforms, an Android-only size is not exactly its aspect ratio, or a size has a missing or non-positive width,
  height or iOS scale, an iOS size class other than `compact` or `regular`, or an Android density
  that is not a string; a pantry name is not kebab-case or its value is not an array; there are no
  scenarios; a `screen`, `destination` or `variant` is not allowed; an `id` is not `screen[-variant]`
  or is repeated; `sizes` is empty, repeats or names an unknown size; two scenarios would produce
  the same file name; a fixture is not a top-level file of the fixtures folder, or a catalog value
  is not one of the three kinds; a `pantry` is not a key of `pantries`; `filters` appear without
  the ingredients destination, or carry a wrong type or an unknown category; `filtersApplied` is
  not one of its values, has no filters, has filters that set nothing, or has a `pending` catalog;
  `openRecipe` appears without the recipes destination or is not a uuid, or a `recipe-detail`
  scenario has none; `quantity` is not a whole number from 1 to 4 (a JSON `true` included) or has
  no `openRecipe`; a preference key appears without the recipes destination; `favorites` is not an
  array of uuids or repeats one; `unit` is not `ml`, `oz` or `parts`; `recipeFilter` or `filterSheet`
  is not an object, appears without the recipes destination or has a value of the wrong type;
  `filterSheet` appears with `openRecipe`; `appearance` is not `light` or `dark`. For a `bundled` scenario it also fails when an
  owned id, the `openRecipe`, a favorite, or a liquor or ingredient of `recipeFilter` is not in the
  bundled catalog. On success it prints the
  scenario and image counts. It runs in the catalog parity job, in `make test`, and before every
  render and copy. *(changed in #331)*
- **SCI-025** The contract check does not check whether a scenario's filters leave anything
  visible, and it does not check ids a fixture catalog would need (those fail at render time,
  SCI-021). *(changed in 005)*

### Rendering

- **SCI-026** Each platform renders every scenario at each of its sizes that the platform has (SCI-009) with one command, without
  driving the app's interface (no taps, navigation scripts or window resizing) and without an
  Android emulator or device, *(changed in #331)*:

  | Platform | Command | What runs | Writes to |
  |---|---|---|---|
  | iOS | `make ios-screenshots` | The `HomeBarScreenshots` scheme's test target, hosted by the app on the `iPhone 18 Pro` simulator (`SHOTS_SIMULATOR`), not the iPhone Duo, whose unfolded hinge would put a fold gutter in a no-fold image | `.build/screenshots/ios/` |
  | Android | `make android-screenshots` | `:app:testDebugUnitTest -Pscreenshots --tests 'com.homebar.screenshots.*'`: Robolectric at API 35 with Roborazzi's native graphics | `.build/screenshots/android/` |

  Both targets run the contract check first and empty their output folder before rendering. The
  renders are kept out of the ordinary test runs: on iOS they are a separate target and scheme, and
  Android excludes `com/homebar/screenshots/**` from every test task unless the `screenshots`
  Gradle property is set. With the filter sheet open, Android captures the screen, since the sheet has
  a window of its own. *(changed in #331)*
- **SCI-027** A rendered image shows the app's root at the scenario's destination, including the
  top-level navigation each app uses at that width, drawn in a window of the scenario's size at its
  initial scroll position, after the state layer has settled (SCI-017 step 5), with animations
  disabled. It draws no device chrome (status bar, home indicator, hardware frame). Anything that
  varies between runs MUST be fixed by the scenario or the render: on both platforms the scenario
  sets the appearance, light by default (SCI-010), and on iOS the render uses the default text
  size, the `en_US` locale and UTC. The iOS expanded size applies the regular horizontal size class
  with the pad idiom, because regular width alone leaves the tab bar in its phone form on a phone
  host. *(changed in 021)*
- **SCI-028** Two renders of the same commit in the same environment produce identical images.
  Renders from different machines may differ slightly in fonts and anti-aliasing with no change to
  the screen; the manifest's `host` and toolchain fields (SCI-036) tell a reviewer which machine
  produced each platform's images. *(changed in 005)*
- **SCI-029** File names. A rendered image is named
  `<platform>_<width><unit>_<screen>-<size>[-<variant>].png`, where the unit is `pt` on iOS and
  `dp` on Android and the size class sits before the variant: `ios_402pt_recipe-detail-compact.png`,
  `android_1333dp_ingredient-list-expanded-owned-only.png`. *(changed in 005)*
- **SCI-030** A file in `docs/screenshots/` is a **rendered image** if its device field (the part
  between the first and second underscore) matches `^[0-9]+(pt|dp)$`, and a **device capture**
  otherwise (`ios_iphone-duo_…`). Refreshing rendered images never touches device captures.
  *(changed in 005)*
- **SCI-031** Each render writes a toolchain record beside its images: iOS writes
  `manifest-ios.json` with the Xcode version, the simulator name and runtime, the scenario schema
  version and the contract's images present in the folder; Android writes `manifest-android.json`
  with the Robolectric SDK (35), the Roborazzi version and the PNG files in the folder.
  *(changed in 005)*

### Refreshing `docs/screenshots/`

- **SCI-032** One command per platform copies a render into `docs/screenshots/`:
  `make screenshots-copy PLATFORM=ios` or `PLATFORM=android` (both platforms that have a render
  folder when `PLATFORM` is empty). The target runs the contract check, then
  `scripts/copy-screenshots.py`, which is standard-library Python and also runs without `make`.
  *(changed in 005)*
- **SCI-033** On Windows, where the Makefile cannot run, Android is rendered from `android\` with
  `gradlew.bat :app:testDebugUnitTest -Pscreenshots --tests "com.homebar.screenshots.*"` and copied
  with `python -I scripts\copy-screenshots.py android` from the repository root. A direct Gradle
  run does not empty the output folder first. *(changed in 005)*
- **SCI-034** The copy checks every requested platform before it copies any. It refuses, copying
  nothing for any platform and naming the missing files, when a render folder lacks any image the
  contract lists for that platform, or lacks its renderer's `manifest-<platform>.json`. Extra files
  in a render folder (left from an older contract) are ignored. *(changed in 005)*
- **SCI-035** For each platform it copies, the copy removes that platform's rendered images in
  `docs/screenshots/` whose names the contract no longer lists, copies every listed image (printing
  which were added and which changed), and leaves the other platform's images and every device
  capture untouched. *(changed in 005)*
- **SCI-036** `docs/screenshots/manifest.json` is written only by the copy. It holds the contract's
  `scenarioSchemaVersion` at the top level and one entry per platform under `platforms`; a refresh
  rewrites only its own platform's entry. An entry records: `commit`, the full sha HEAD was at when
  the render was copied; `uncommittedChanges`, true when the working tree had changes outside
  `docs/screenshots/`, untracked files included, so the commit alone does not reproduce the images;
  `host`, the operating system and architecture; the renderer's toolchain fields from SCI-031 (iOS
  `xcode`, `simulator`, `runtime`; Android `robolectricSdk`, `roborazzi`); and `files`, the
  platform's rendered file names. Device captures are not listed. *(changed in 005)*
- **SCI-037** A refresh is committed as its own commit. `docs/screenshots/README.md` describes how
  images are produced and refreshed, which images are rendered and which are device captures, and
  that renders from different machines can differ slightly; to add a screenshot, a contributor adds
  a scenario to `scenarios.json`, then renders and copies on both platforms. *(changed in 005)*

### iPhone Duo device captures

- **SCI-038** The debug launch arguments. A debug build accepts, on iOS, `-startDestination
  recipes|ingredients|settings` and `-startRecipe <uuid>`, and on Android the intent extras
  `startDestination` and `startRecipe`. The start recipe implies the recipes destination and wins
  over a disagreeing destination; its detail opens once the catalog has loaded, if the id is in it.
  A value that is not a known destination, or not UUID-shaped, is ignored. Release builds ignore
  both (`ios/HomeBar/Sources/App/LaunchArguments.swift`, `android/app/src/main/kotlin/com/homebar/MainActivity.kt`).
  These arguments start the app with its own stored data; they supply no scenario.
  On iOS only, `-startScenario <id>` with `-scenarioFile <absolute path of scenarios.json>` starts the
  app in that scenario instead, and wins over the other two: the scenario loader supplies the inputs
  as in SCI-017, so the stored pantry and preferences are neither read nor written, with the
  scenario's appearance. The file is read from that path, never bundled (SCI-023). A missing file, an
  unknown id or any other loader failure ends the app with the reason, never a default screen
  (SCI-021). *(changed in #331)*
- **SCI-039** `make ios-screenshots-duo` fails at once, saying how to install it, unless `hinge`
  (from the `Brewfile`, or `HINGE=/path`) is on the path; otherwise it builds the app for the
  `iPhone Duo` simulator and runs `scripts/capture-duo-screenshots.sh` with that build.
  *(changed in #16)*
- **SCI-040** The capture script installs the app on the `iPhone Duo` simulator (booting it if
  needed) and, for each pose in the order Closed, Partially Open, Open, folds the simulator with
  `hinge` (`close`, `half`, `open`, waiting up to 5 s for the new angle to be confirmed and failing
  if it is not), waits up to `FOLD_TIMEOUT` (20) seconds for the pose's display to show something,
  then, for each of the recipe list, the recipe detail and the ingredient list, relaunches the app
  with that screen's debug launch arguments (SCI-038), waits `LAUNCH_SECONDS` (4), and screenshots
  the pose's display (the cover, simctl display 1, for Closed; the inner screen, display 3,
  otherwise), retrying a black image for up to `SHOT_TIMEOUT` (10) seconds. It writes nine files
  named `ios_iphone-duo_<screen>-<posture>.png`, with posture `closed`, `partially-open` or `open`,
  to `docs/screenshots/` (`OUT_DIR`), and exits non-zero naming any image still black. The detail
  opens `RECIPE_ID`, or the catalog's first recipe when it is unset. `--driver manual` waits for a
  person to click each pose in Device Hub instead of using `hinge`, and `--list-displays` prints
  the simulator's displays. The device stays in portrait.
  `make ios-screenshots-duo-store` runs the same script with `--store`, which captures the store
  listing's six scenarios (`ingredient-list-store`, `recipe-list-store`, `recipe-detail-store`,
  `recipe-detail-store-ready`, `recipe-detail-store-ready-dark` and `recipe-list-filter-sheet`)
  through `-startScenario`, Closed and Open only, as twelve files named
  `ios_iphone-duo_<scenario id>-<posture>.png`. While it runs, the status bar shows 9:41 with full
  battery and signal; the script clears that when it ends, failures included. The twelve files
  have no alpha channel, because App Store Connect refuses one. *(changed in #331)*
- **SCI-041** The committed Duo captures are taken with `RECIPE_ID` set to the Old Fashioned and
  `LAUNCH_SECONDS=9`, on a simulator whose stored pantry is empty, and each image is looked at
  before it is committed, because the blank check does not catch a loading screen or a transition.
  Their provenance (date, Xcode, runtime, the commit built) is recorded in
  `docs/screenshots/README.md`, not in `manifest.json`. A change that alters any of the three
  screens retakes the affected Duo captures. The twelve store captures need no stored pantry and no
  `RECIPE_ID`, and are only retaken when the store listing needs them. *(changed in #331)*

### The tests workflow

- **SCI-042** `.github/workflows/tests.yml` (workflow `Tests`) runs on `pull_request` events
  of the types `opened`, `synchronize`, `reopened` and `ready_for_review`, and on every push to
  `main`. A newer run for the same ref cancels the older
  one. It has read-only access to the repository contents. It has no `paths:` filter, because a
  workflow filtered out reports nothing and a required check that never reports blocks a merge; a
  job skipped by its own `if:` does report, as skipped, which GitHub counts as passing.
  *(changed in #167)*
- **SCI-043** Its jobs, *(changed in #167)*. On a draft pull request only `Changed areas` runs
  (SCI-053):

  | Job (check name) | Runner | Runs | What it does |
  |---|---|---|---|
  | `Changed areas` | `ubuntu-latest`, 5 min timeout | always | Works out the `ios`, `android` and `lint` answers (SCI-047). |
  | `Catalog parity` | `ubuntu-latest` | whatever files change | The verify steps in SCI-044. |
  | `Lint` | `ubuntu-latest` | when the path rules mark `lint`, or the answer is unknown | SwiftLint and ktlint (SCI-055). |
  | `iOS state-layer tests` | `xcode-27` | when the path rules mark `ios`, or the answer is unknown | SCI-045. |
  | `Android state-layer tests` | `ubuntu-latest` | when the path rules mark `android`, or the answer is unknown | SCI-046. |

  The three filtered jobs run when `Changed areas` did not succeed or when its answer for them is
  anything other than `false` (an empty answer included), unless the run was cancelled or the pull
  request is a draft.
- **SCI-044** `Catalog parity` runs, in order: `make verify-catalog`, `make verify-drawings`,
  `make verify-conversion`, `make verify-references`, `make verify-copy`, `make verify-rule-coverage`,
  `make verify-expectations`, `make verify-match-coverage`, `make verify-unit-coverage`,
  `make verify-screenshot-scenarios`, `make verify-ci-paths` (SCI-058). It is its own job because
  the platform jobs call `make ios-test` and `make android-test` directly, which skips the verify
  prerequisites of `make test`. *(changed in 025)*
- **SCI-045** `iOS state-layer tests` selects Xcode 27.1 (the image's only SDK with iOS 27.1 and an
  iPhone Duo simulator), boots the `iPhone Duo` simulator in the background, turns on Xcode's
  prebuilt swift-syntax, restores a cache of third-party Swift package build products only (never
  the app's own build) keyed on Xcode 27.1 and `Package.resolved`, builds the tests once with
  `make ios-build-for-testing` with code signing off, waits up to 300 s for the simulator, then runs
  the suite twice from that build: `make ios-test-without-building`, and
  `make ios-test-turkish-without-building` with the process locale forced to Turkish. It uploads
  the xcresult bundle (kept 7 days) whether or not the tests pass. *(changed in #38)*
- **SCI-046** `Android state-layer tests` installs Temurin JDK 25, sets up Gradle, restores a cache
  of Robolectric's Android jars keyed on `android/gradle/libs.versions.toml`, runs
  `make android-test` (`:app:testDebugUnitTest`), then, if the tests pass,
  `make android-release-build` (`:app:assembleRelease`), and uploads the test reports and results
  (kept 7 days) whether or not either passes. *(changed in #186)*
- **SCI-047** `Changed areas` checks out the commit under test with its parents (`fetch-depth: 2`)
  and lists the changed files with `git -c core.quotePath=false diff --name-only --no-renames
  <base> HEAD`, so added, modified and deleted files and both paths of a rename count. On a pull
  request `<base>` is `HEAD^1`, the current tip of its base branch; if the checkout is not a merge
  commit it warns and answers `true` for all three areas. On a push to `main` `<base>` is the commit
  `main` was at before the push (`github.event.before`), which it fetches. It passes the list to
  `scripts/ci-changed-areas.py`, whose answers become the job's outputs. The step runs in bash
  with `pipefail`, so a failure anywhere in it fails the job, and a failed job runs every
  filtered job (SCI-043). *(changed in 012)*
- **SCI-048** `main`'s ruleset requires `Catalog parity`, `iOS state-layer tests`,
  `Android state-layer tests` and `Linked issue`, with branches required to be up to date with
  `main`. `Lint` and `Changed areas` are not required. Renaming a required job drops its
  requirement, so a rename changes the ruleset in the same change. *(changed in 012)*
- **SCI-049** Every job runs on a GitHub-hosted runner. The iOS job uses the hosted `xcode-27`
  image, which `.github/actionlint.yaml` declares only because actionlint's list of hosted labels
  predates it; there is no self-hosted runner. Only `Changed areas` and `Linked issue` set a
  timeout (5 minutes). *(changed in 012)*

### Path rules

- **SCI-050** Which jobs of `.github/workflows/tests.yml` a pull request, or a push to `main`, runs
  is decided from the files it changes. `scripts/ci-changed-areas.py` is the executable form; if the rule table below
  and the script disagree, the table is right and the script is the bug. This is a CI contract, not
  an app contract, so the constitution's `schemaVersion` rule does not apply; it carries its own
  `pathRulesVersion` (see Contract versions), bumped in the table and in `path-cases.json` together
  when a rule changes. *(changed in 012)*
- **SCI-051** Input: one path per line, relative to the repository root, as
  `git diff --name-only --no-renames` prints them. Empty lines are ignored. Paths are compared
  case-sensitively. Output: three lines, in this order, each `true` or `false`, in the `key=value`
  form `$GITHUB_OUTPUT` takes (`ios=<bool>`, `android=<bool>`, `lint=<bool>`). Each value is `true`
  when at least one changed file marks that area; with no files, all three are `false`.
  *(changed in 012)*
- **SCI-052** The rules. Each file is matched against the rules in order and takes the first rule
  that matches. "`X/`" matches a path that starts with `X/` (a whole folder name, so `iosx/a` is not
  under `ios/`). A name without a slash matches that exact path at the root. Seven rules,
  `pathRulesVersion` 3, *(changed in #219)*:

| # | Path | ios | android | lint | Why |
|---|---|---|---|---|---|
| 1 | `specs/contracts/`, except files ending in `.md` | yes | yes | no | Both test suites read the shared fixtures and scenarios here at test time. No app test reads the `.md` files, so they fall to rule 6. |
| 2 | `ios/` | yes | no | yes | iOS app, tests, project and catalog copy. |
| 3 | `android/` | no | yes | yes | Android app, tests, Gradle files, `.editorconfig` and catalog copy. |
| 4 | `.swiftlint.yml` | no | no | yes | Read only by SwiftLint. |
| 5 | `scripts/ci-changed-areas.py` | yes | yes | yes | The rules themselves: a change to them runs everything once. |
| 6 | `docs/`, `specs/` (anything not matched by rule 1), `.specify/`, `.claude/`, `scripts/`, `.githooks/`, `Brewfile`, `.gitignore`, `.gitattributes`, `.github/workflows/linked-issue.yml`, `.github/actionlint.yaml`, and any root file ending in `.md` | no | no | no | Docs, specs, the constitution, agent skills, local tooling and the verify scripts. Catalog parity, which no path rule skips, covers the verify scripts. |
| 7 | anything else | yes | yes | yes | Fail-safe. Includes `Makefile`, `.github/workflows/tests.yml`, any other workflow, and any new top-level path. |

- **SCI-053** Around the rules: a push to `main` follows them like a pull request, for every file
  that differs between `main` before the push and after it. Merging a stack is one push, so all of
  its pull requests count, not only the last. If the rules cannot be applied (a pull request's
  checkout has no merge commit, `main`'s earlier commit cannot be fetched, git fails, the script
  fails, or an answer is empty) every job runs. Catalog parity and linked issue are never filtered
  by path. A draft pull request skips catalog parity, lint, iOS and Android whatever it changes, even
  when the rules cannot be applied; they run when it is marked ready for review. Linked issue still
  runs on a draft, and pushes to `main` are unaffected. A platform job the rules skip still reports under its own name, as skipped. There is no label or
  manual switch that forces a full run on a pull request: editing `tests.yml` or the `Makefile`, or
  `make test` locally, runs everything. A stacked pull request is compared with its own base branch;
  once retargeted to `main`, the up-to-date rule forces a new push and so a new run against `main`.
  *(changed in #167)*
- **SCI-054** The path rules are checked against the recorded cases in
  [`specs/data/ci/path-cases.json`](../data/ci/path-cases.json) (39 cases at
  `pathRulesVersion` 3) by `make verify-ci-paths` (`ci-changed-areas.py --self-test`) in
  catalog parity (SCI-053 says when that runs). A case whose answer differs fails the run and names the case,
  and the run also fails when the script's, `path-cases.json`'s and this area's
  `pathRulesVersion` differ, or when there are no cases. *(changed in #219)*

### Lint

- **SCI-055** The `Lint` job runs SwiftLint 0.65.1 (the `ghcr.io/realm/swiftlint:0.65.1` image)
  as `swiftlint lint --strict` with GitHub annotations, then installs Temurin JDK 25 and ktlint
  2.0.0 and runs `make lint-android`. Both versions are pinned so a new release cannot fail a pull
  request that changed nothing. Any violation fails the job. *(changed in #54)*
- **SCI-056** SwiftLint reads `.swiftlint.yml`: it lints `ios/` with SwiftLint's default rules plus
  the opt-in rules `multiline_arguments_brackets`, `multiline_literal_brackets`,
  `multiline_parameters_brackets` and `multiline_parameters` (a declaration's parameters go on one
  line, or each on its own line). ktlint reads `android/.editorconfig`: `intellij_idea` code style,
  2-space indent, 120-character lines, function naming not enforced on `@Composable` functions,
  and `parameter-list-wrapping` named as enabled, matching SwiftLint's `multiline_parameters`.
  Locally, `make lint` runs `make lint-ios` (`swiftlint lint --strict --quiet`) and
  `make lint-android` (ktlint over the tracked and new `.kt` and `.kts` files under `android/`, so
  build output is never linted); `make format-android` lets ktlint fix what it can; the `Brewfile`
  installs unpinned `swiftlint` and `ktlint`. *(changed in #81)*
- **SCI-057** `make hooks` sets `core.hooksPath` to `.githooks`, enabling `.githooks/pre-commit` in
  that clone. On a commit whose staged files include a Swift file or `.swiftlint.yml`, or a Kotlin
  file or `android/.editorconfig`, the hook copies the index (what is staged, not the working tree)
  to a temporary folder and runs SwiftLint (`--strict --quiet --no-cache`) or ktlint over the whole
  of that copy for the platform touched; any violation, or a missing linter, rejects the commit.
  `git commit --no-verify` bypasses it. *(changed in #54)*

### Stacked pull requests

- **SCI-061** `make hooks` also enables `.githooks/pre-push`, which runs `scripts/stack.py check`.
  It rejects a push after which an open pull request's branch would lack commits from the branch it
  is based on, and names each such pull request. It looks only at pull requests whose branch or base
  is being pushed, counts every branch in the same push, and ignores a base of `main`. If `python3`,
  `gh` or GitHub is unavailable it warns and lets the push through. It cannot see a change made on
  GitHub, such as a new base, until the next push. `git push --no-verify` bypasses it.
  *(changed in #200)*
- **SCI-062** `make stack-sync` works on the stack of open pull requests that holds the current
  branch. It merges each branch into the ones based on it, from the lowest up, and pushes every
  changed branch in one atomic push, never a forced one. That includes commits not pushed yet on any
  branch of the stack. `MAIN=1` merges `main` into the lowest branch first. It refuses to start with
  uncommitted changes, or when a branch and its copy on GitHub have diverged. On a conflict it pushes
  nothing, keeps the merges made so far in the local branches, and says which merge to make by hand.
  *(changed in #200)*

### The verify checks

- **SCI-058** Each `make verify-*` target guards one thing and reads fixed files. The rules each
  enforces belong to the area named, not here. Every one runs in `Catalog parity` and in
  `make test`. *(changed in 024)*

  | Target | Fails when | Reads | Rules in |
  |---|---|---|---|
  | `verify-catalog` | The two `catalog.json` copies are not byte-identical, or either app's third-party notices copy differs from `THIRD_PARTY_NOTICES.md` | `ios/HomeBar/Resources/catalog.json`, `android/app/src/main/assets/catalog.json`, `THIRD_PARTY_NOTICES.md`, `ios/HomeBar/Resources/ThirdPartyNotices.txt`, `android/app/src/main/assets/third-party-notices.txt` | [catalog-format](./catalog-format.md) |
  | `verify-drawings` | The drawings' source has a fault, or either copy differs from what it gives (`scripts/build-drawings.py --check`) | `specs/data/drawings.json`, `ios/HomeBar/Resources/drawings.json`, `android/app/src/main/assets/drawings.json` | [drawings](./drawings.md) |
  | `verify-conversion` | Either catalog copy differs from what the committed IBA data files produce (`scripts/convert-iba-catalog.py --check`) | `specs/data/iba/`, both catalog copies | [catalog-format](./catalog-format.md) |
  | `verify-references` | A catalog copy breaks referential or structural integrity (unresolved ingredient, duplicate id or normalised name, unknown category, malformed line, amount, unit or source) | both catalog copies | [catalog-format](./catalog-format.md) |
  | `verify-copy` | A string in a copy table is missing from either platform's sources, apart from a section marked not yet met | the `## Copy` sections of `specs/areas/app-shell.md`, `recipes.md` and `pantry.md`; `ios/HomeBar/Sources/` (`.swift`, `.strings`); `android/app/src/main/res/values/strings.xml` | [app-shell](./app-shell.md), [recipes](./recipes.md), [pantry](./pantry.md) |
  | `verify-rule-coverage` | A skip-reporting rule names no fixture, or names one that does not exist | the skip-reporting table in `specs/areas/catalog-format.md`; `specs/contracts/fixtures/` | [catalog-format](./catalog-format.md) |
  | `verify-expectations` | A catalog fixture lacks a mention in either platform's catalog state-layer suite (four non-catalog fixtures excluded with printed reasons), or a pantry store row (`P<n>`) or recipe preferences row (`F<n>`, `U<n>`, `B<n>`) lacks a mention in either platform's store suite | `specs/contracts/expectations.md`, `specs/contracts/fixtures/`, the `P` rows of `specs/areas/pantry.md`, the `F`/`U`/`B` rows of `specs/areas/recipes.md`, `CatalogFeatureTests.swift`, `CatalogPresenterTest.kt`, `PantryStoreTests.swift`, `PantryRepositoryTest.kt`, `RecipePreferencesStoreTests.swift`, `RecipePreferencesRepositoryTest.kt` | [catalog-format](./catalog-format.md), [pantry](./pantry.md), [recipes](./recipes.md) |
  | `verify-match-coverage` | A case in the match fixture is not named in either platform's match engine suite, or the fixture's and the contract's `matchContractVersion` differ | `specs/contracts/fixtures/match/match-cases.json`, `specs/areas/matching.md`, `MatchEngineTests.swift`, `MatchEngineTest.kt` | [matching](./matching.md) |
  | `verify-unit-coverage` | A case in the unit fixture is not named in either platform's measure formatter suite, or the fixture's and the contract's `unitContractVersion` differ | `specs/contracts/fixtures/units/unit-cases.json`, `specs/areas/units.md`, `MeasureFormatterTests.swift`, `MeasureFormatterTest.kt` | [units](./units.md) |
  | `verify-screenshot-scenarios` | The scenario file breaks its contract (SCI-024) | `specs/contracts/screenshots/scenarios.json`, `specs/contracts/fixtures/`, the iOS catalog copy | this area |
  | `verify-ci-paths` | A recorded path case gives another answer, or the path rule versions differ (SCI-054) | `specs/data/ci/path-cases.json`, this area's `pathRulesVersion` line | this area |

  Every check is run with `python3 -I`, except `verify-catalog`, which is shell in the `Makefile`.
  The coverage checks are deliberately crude: they look for a fixture name, case id or row id in a
  test source, not for a correct assertion.
- **SCI-059** `make test` runs every verify target, then `ios-test`, `ios-test-turkish` and
  `android-test`. *(changed in 012)*

### The linked-issue check

- **SCI-060** `.github/workflows/linked-issue.yml` (check `Linked issue`, required on `main`) runs
  on a pull request's `opened`, `edited`, `synchronize`, `reopened` and `ready_for_review` events,
  with read-only access to contents, pull requests and issues, a 5-minute timeout, and a newer run
  for the same pull request cancelling the older. It passes when GitHub itself links an issue to
  the pull request (a closing keyword in a pull request to the default branch, or a link from the
  Development sidebar), or when the description, read from the API with HTML comments removed,
  holds a closing keyword (`close`, `closes`, `closed`, `fix`, `fixes`, `fixed`, `resolve`,
  `resolves`, `resolved`, any case, optionally followed by a colon) naming `#N`, `owner/repo#N` or a
  full issue address that is an existing issue, not a pull request. A keyword is what lets a
  stacked pull request, whose base is not `main`, pass. `Refs #N` and `Part of #N` do not pass.
  On failure it writes an error and a summary saying how to fix it. A link added from the sidebar
  fires no event, so the job is re-run by hand after linking that way. *(changed in #40)*

### Removed

None. (Merge gate 7 and `make verify-commit-order` were removed before these ids existed; see
History.)

## Copy

None. This area has no screens.

## Contract versions

The scenario file's version is the `schemaVersion` value inside
`specs/contracts/screenshots/scenarios.json` itself. No script matches a bold line for it: the
contract check (`scripts/verify-screenshot-scenarios.py`), the iOS reader (`Scenario.swift`) and
the Android reader (`Scenario.kt`, `SUPPORTED_SCHEMA_VERSION`) each hard-code the one version they
accept and compare it with the file's value, and the copy writes the file's value into
`manifest.json` as `scenarioSchemaVersion`. It is written here for readers:

**Scenario schemaVersion**: 8

The path rules carry their own version. `ci-changed-areas.py --self-test` matches this line with
`^\*\*pathRulesVersion\*\*: (\d+)$` in this file and compares it with the script's own constant and
`path-cases.json`'s value:

**pathRulesVersion**: 3

## Shared fixtures

- `specs/contracts/screenshots/scenarios.json`: the scenario list and window sizes (SCI-006 to
  SCI-016); read by the contract check, both renderers and both state-layer suites (SCI-022).
- `specs/contracts/fixtures/empty-catalog.json` and `not-json.json`: the catalogs of the empty and
  failed scenarios (SCI-015). Their outcomes are contracted in `specs/contracts/expectations.md`
  ([catalog-format](./catalog-format.md)), not here.
- `specs/data/ci/path-cases.json` (not under `specs/contracts/`, because no app test reads it, so
  rule 6 applies and an edit starts only catalog parity): the recorded path cases (SCI-050 to
  SCI-054).

## Differences from the code

| Rule | What the rule says | iOS | Android | Found |
|---|---|---|---|---|
| SCI-038 | The debug launch arguments start the app with its own stored data. | Uses the person's stored pantry and recipe preferences (`App/LaunchArguments.swift`). | Uses the stored pantry, but a launch with `startRecipe` or `startDestination` rebuilds the graph with in-memory recipe preferences, so favorites and the unit start empty (`HomeBarApplication.rebuildGraph`, `MainActivity.kt`). | 2026-12-26, found during #117 |
| SCI-021 | A render MUST fail, naming the scenario, when `openRecipe`, a favorite or an owned id is absent from the loaded catalog. | Fails for all three after settling (`ScenarioLoader.verify`, called from `ScreenshotRenderer.settle`). | Fails only for a favorite (`ScenarioLoader.requireInCatalog`). An `openRecipe` the catalog lacks renders the list, because `CatalogPresenter` opens the start recipe only if it is loaded; an owned id the catalog lacks is not checked (`ScenarioScreenshotTest.kt`). For `bundled` scenarios the contract check catches both before any render; a fixture-catalog scenario would not be caught. | 2026-12-26 |
| SCI-017 step 5, SCI-027 | The render waits for the state layer to settle; only a `pending` catalog is captured while loading. | Decides by the scenario's catalog source (`ScreenshotRenderer.settle`). | Decides by the variant name: a scenario whose `variant` is `loading` is captured at the first frame, any other waits up to 10 s for no "Loading" description (`ScenarioScreenshotTest.kt`). The same for today's file, where every `pending` scenario is named `loading`; a `pending` scenario with another variant would time out, and a `loading` variant with a real catalog would be captured unsettled. | 2026-12-26 |

## Not built yet

- **029 crash and error reports** (#314, `specs/029-error-reporting/`): a `verify-firebase-boundary`
  check, a test build for reports, and no symbol upload from CI. Would change SCI-044, SCI-046 and
  SCI-058.
- **005 User Story 3, the scenario debug launch** (tasks T029 to T033, unticked): a debug launch
  argument `-scenario <id>` (iOS) and the matching extra (Android) that starts the running app in a
  scenario's state, applying after-load filters after load, never reading or writing the stored
  pantry, with the scenario file bundled into debug builds only; it would remove the
  `-startDestination` / `-startRecipe` arguments and extras and switch the Duo capture script to it.
  Would change SCI-038 and SCI-040, and SCI-041's note that captures use the stored pantry.
- **005 User Story 2's checks** (T026 to T028, unticked): negative cases in a `--self-test` for the
  scenario contract check, and a recorded trial of adding and removing a scenario. Would extend
  SCI-024.
- **016 sign-in** (PR #92, branch `016-sign-in`): a scenario key seeding the account state (next
  `schemaVersion`), a `verify-merge-coverage` check, and a Deno test job for `supabase/**`, which
  would need a path rule. Would change SCI-010, SCI-014, SCI-043, SCI-044, SCI-052 and SCI-058.
- **017 custom cocktails** (PR #93, branch `017-custom-cocktails`): scenario keys `userRecipes`,
  `yoursOnly` and `editor`, a screen `recipe-editor`, a catalog kind `userStoreUnavailable` (next
  `schemaVersion`), seven new scenarios, and checks `verify-body-coverage` and
  `verify-draft-coverage`, with `verify-unit-coverage` also reading an authoring fixture. Would
  change SCI-001, SCI-010, SCI-011, SCI-014, SCI-015, SCI-024, SCI-044 and SCI-058.
- **003 UI components** (PRs #18 and #27): the recipe-list and ingredient-list images and their
  six Duo captures retaken. Its tasks still name the withdrawn CI pull (`make screenshots-pull`)
  and the old device-named files; under SCI-004 they would be rendered and copied locally instead.
- **007 pantry save-failure notice** (PR #26): four store-notice images of the ingredient list,
  through a debug switch (`-simulatePantryFailure`) or, as its research prefers once 005 is built,
  a scenario input; either would add to SCI-010 or SCI-038.
- **Issue #46, a self-hosted Mac runner for the iOS job**: its PR #47 was closed without merging
  (branch `ci/self-hosted-ios-runner`). If revived, it would change SCI-045 and SCI-049, and its
  fork guard would have to be combined with the iOS job's path-rule condition.

## History

| Change | What it changed here | Record |
|---|---|---|
| #331 | Scenarios and a pantry for the store listings, three Android foldable sizes and a 16:9 tablet size, `schemaVersion` 8, and iPhone Duo captures of a scenario, so 39 scenarios, 62 iOS and 82 Android images (SCI-002, SCI-007, SCI-009, SCI-013 to SCI-016, SCI-022, SCI-024, SCI-026, SCI-038, SCI-040, SCI-041) | issue #331 |
| 029 | The `settings` screen and destination, `schemaVersion` 7 and two scenarios of Settings, so 34 scenarios and 53 images per platform (SCI-001, SCI-007, SCI-010, SCI-014, SCI-015, SCI-017, SCI-022, SCI-024, SCI-038) | [specs/029-error-reporting](../029-error-reporting/) |
| 015 | Scenario keys `recipeFilter` and `filterSheet` in place of `favoritesOnly`, and `schemaVersion` 6 and six scenarios of the filtered list, the sheet, the search and "No matches", so 32 scenarios and 50 images per platform (SCI-007, SCI-008, SCI-010, SCI-014 to SCI-018, SCI-024, SCI-026) | [specs/015-recipe-list-filters](../015-recipe-list-filters/) |
| 028 | A scenario that opens a drink with a brand, so 26 scenarios and 42 images per platform (SCI-015, SCI-016) | [specs/028-recipe-lines](../028-recipe-lines/) |
| 024 | `verify-expectations` excludes four fixtures that are not catalog documents, with `garnish-cases.json` (SCI-058) | [specs/024-drink-looks](../024-drink-looks/) |
| 025 | The `verify-drawings` check, in catalog parity and `make test` (SCI-044, SCI-058) | [specs/025-shared-drawings](../025-shared-drawings/) |
| #219 | A change to `.gitattributes` no longer runs lint or the iOS and Android jobs; `pathRulesVersion` 3 | Issue #219 |
| 021 | Scenario key `appearance` and `schemaVersion` 5; three dark scenarios, so 25 scenarios and 40 images per platform | [specs/021-visual-design](../021-visual-design/) |
| #200 | The pre-push hook and `make stack-sync`, which keep stacked pull requests up to date with each other (SCI-061, SCI-062) | Issue #200 |
| #198 | A change to only the `.md` files in `specs/contracts/` no longer runs the iOS and Android jobs; `pathRulesVersion` 2 | Issue #198 |
| #186 | The Android job also builds the release app after the tests; `make android-release-build` | Issue #186 |
| 019 | Every expanded recipe image and the six Duo recipe captures retaken with the list beside the recipe; no rule or scenario changed | [specs/019-two-pane-recipes](../019-two-pane-recipes/) |
| 018 | The verify checks read the area specs; path cases moved to `specs/data/ci/` with three cases for the new folders | [specs/018-living-specs](../018-living-specs/) |
| #167 | Draft pull requests skip catalog parity, lint, iOS and Android until marked ready for review | PR #167, issue #166 |
| 014 | Scenario key `quantity` and `schemaVersion` 4; the `recipe-detail-quantity` scenario; every recipe-detail image and the three Duo detail captures retaken | [specs/014-recipe-quantity](../014-recipe-quantity/) |
| 012 | The path rules, the `Changed areas` job, filtered `Lint`, iOS and Android jobs, `make verify-ci-paths` | [specs/012-ci-path-filters](../012-ci-path-filters/) |
| 010 | `verify-conversion` in catalog parity, the notices copies in `verify-catalog`; scenario ids carried over to the IBA catalog; Duo captures retaken | [specs/010-iba-catalog](../010-iba-catalog/) |
| 009 | Every recipe-detail image and the Duo detail captures retaken for the source line; no new scenario | [specs/009-recipe-source](../009-recipe-source/) |
| #81 | SwiftLint `multiline_parameters`; ktlint `parameter-list-wrapping` named | PR #81, issue #78 |
| 008 | Scenario keys `favorites`, `unit` and `favoritesOnly`, `schemaVersion` 3, an in-memory preferences store for every scenario; four new scenarios; `verify-unit-coverage` in catalog parity | [specs/008-recipe-options](../008-recipe-options/) |
| #54 | The `Lint` job, `make lint`, `make format-android`, the pre-commit hook and `make hooks` | PR #54, issue #52 |
| 004 | The two matched scenarios; `verify-match-coverage` in catalog parity; Duo captures retaken | [specs/004-match-tiers](../004-match-tiers/) |
| 006 | Both scenario loaders moved onto the shared catalog load; no images retaken | [specs/006-shared-catalog-load](../006-shared-catalog-load/) |
| #43 | Constitution 4.0.0: merge gate 7 (commit order) removed, with `scripts/verify-commit-order.py`, the `verify-commit-order` target and its catalog parity step and full-history checkout | PR #43, issue #42 |
| #40 | The `Linked issue` check | PR #40 |
| #38 | iOS job builds once and runs twice, boots the simulator early, uses prebuilt swift-syntax | PR #38 |
| #45 | Android job caches Robolectric's jars | PR #45 |
| 005 | Scenario contract (versions 1 and 2, `filtersApplied`), local rendering on both platforms, the copy script and `manifest.json`; rendered images replaced the running-app captures; CI rendering added and then withdrawn | [specs/005-state-driven-screenshots](../005-state-driven-screenshots/), PRs #35 and #23 |
| #16 | `make ios-screenshots-duo` and the Duo capture script, folding with `hinge` | PR #16 |
| 002 | The debug launch arguments (PR #4); the Turkish-locale iOS run in CI and `make test` (PR #17) | [specs/002-ingredient-pantry](../002-ingredient-pantry/) |
| 001 | The tests workflow, catalog parity and the first verify checks (PRs #1 and #3) | [specs/001-recipe-catalog-browsing](../001-recipe-catalog-browsing/) |
| Constitution 2.0.0 | Gate 6 became committed screenshots at both sizes on both platforms, replacing automated snapshot coverage | `.specify/memory/constitution.md` |
