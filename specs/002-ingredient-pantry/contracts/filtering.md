# Contract: Ingredient Filtering

**Status**: Proposed | **Spec**: [../spec.md](../spec.md) |
**Research**: [R3](../research.md#r3--name-matching-parity-partly-unverified)

Every rule here MUST hold identically on **both** platforms, and parity is asserted by the
fixtures at the end rather than assumed from each platform's string APIs.

This document exists because of two measured hazards, one of them about locale and one about
algorithm. Both were established by running Swift 6.4.4 rather than by reading documentation, and
[R3](../research.md#r3--name-matching-parity-verified-empirically) records the measurements.

1. **Locale.** Any locale-aware lowercasing — `folding(locale: .current)`, `lowercased(with:)`,
   Kotlin's default-locale `lowercase()` — turns a capital `I` into `ı` on a Turkish device. A
   catalog name containing `I` would match differently depending on where the person is. Note
   that `folding(options:locale: nil)` is **not** affected: it was verified locale-invariant with
   the process locale forced to Turkish. An earlier draft of this contract claimed otherwise and
   was wrong.
2. **Algorithm.** Foundation's `.caseInsensitive` folding applies *full* Unicode case folding,
   mapping `ß` to `ss`; Kotlin's `lowercase(Locale.ROOT)` leaves `ß` alone. Measured divergence:
   `Weißbier` folded to `weissbier` on iOS and `weißbier` on Android.

   **Resolved by specifying the mapping rather than forbidding the API.** Expanding `ß` is the
   better behaviour — someone who thinks of the drink as "weissbier" should find it — and it is
   reachable on both platforms, so it is required on both (step 4 below). `folding` is a
   convenience, not a capability Android lacks; treating it as one would have shipped an
   enhancement on a single platform, which Principle VII forbids.

This is why the contract specifies an ordered sequence rather than naming an API: the sequence is
the agreement, and each platform may reach it by whatever route its standard library offers.
Conformance is decided by the fixtures, not by which calls were used.

## Normalisation

Applied to both the ingredient name and the query, in exactly this order:

1. **Trim** leading and trailing whitespace (Unicode whitespace, not just U+0020).
2. **Decompose** to Unicode NFD.
3. **Strip** combining marks in U+0300–U+036F.
4. **Expand the eszett**: `ß` (U+00DF) and `ẞ` (U+1E9E) each become `ss`. No other ligature or
   non-decomposable letter is expanded — see the table below.
5. **Lowercase** using the root/invariant locale: `lowercase(Locale.ROOT)` on Android — never
   the no-argument `lowercase()`, which takes the default locale — and `lowercased()` on iOS,
   which was measured to be locale-invariant (`"Islay".lowercased()` stays `islay` even with the
   process locale forced to `tr_TR`, while `lowercased(with:)` gives `ıslay`). Never
   `lowercased(with:)`.

### Conforming implementations

Both of these were measured to produce identical output for every name in the fixture catalog.
Either is acceptable; anything else must be proven against the fixtures.

| Platform | Implementation |
|---|---|
| iOS | `folding(options: [.caseInsensitive, .diacriticInsensitive], locale: nil)` after trimming. Covers steps 2–5 in one call, including the eszett expansion |
| Android | `Normalizer.normalize(trimmed, NFD)`, strip `U+0300–U+036F`, `.replace("ß","ss").replace("ẞ","ss")`, then `lowercase(Locale.ROOT)` |

**Prohibited on Android: `uppercase(Locale.ROOT).lowercase(Locale.ROOT)` as a shortcut to step 4.**
It does expand `ß`, and it also destroys the Turkish dotless `ı` — `Rakı` becomes `raki`, because
`ı` uppercases to `I` and `I` lowercases to `i`. Measured; it diverges from iOS on exactly that
input, and `Rakı` is a real spirit, not a hypothetical. The eszett replacement must be targeted.

Interior whitespace is **not** collapsed, and punctuation is **not** removed. Both were
considered and left out: `crème de cassis` and `creme  de  cassis` differing is acceptable, while
silently dropping an apostrophe makes the rule harder to reason about than the problem it solves.

Step 4 explicitly forbids the device locale. A device set to Turkish must produce the same result
as one set to English. The fixtures below include a name chosen to fail if it does not.

### What the sequence deliberately does not do

These are contract, not oversights. An implementation that "fixes" any of them breaks parity.

| Input | Normalises to | Note |
|---|---|---|
| `Rødgrød` | `rødgrød` | `ø` is not canonically decomposable, so step 3 does not reduce it. A query of `rodgrod` does **not** match |
| `Piołunówka` | `piołunowka` | `ó` reduces, `ł` does not. Partial reduction within one word is expected |
| `Æblerov` | `æblerov` | `æ` is a ligature, not a decomposable letter. Note the asymmetry with `ß`, which *is* expanded — `ß` earned a rule because a real name needed it; `æ` has not |
| `Rakı` | `rakı` | The dotless `ı` is preserved, not normalised to `i` |

These are a known limitation rather than a defect. Both platforms agree, which is what parity
requires; what they agree on is that such a name is not reachable by its ASCII spelling.

**TODO(ASCII_NAME_REACHABILITY)** — open, deliberately unscheduled, and now narrower than it
was. `ß` has been handled: step 4 expands it on both platforms, so `weiss` finds `Weißbier`. What
remains is the non-decomposable letters — `ø`, `ł`, `æ` — where someone typing `rodgrod` will not
find `Rødgrød`.

Extending step 4 to cover them is the same kind of change: a small mapping table, applied on both
platforms, pinned by fixtures. It is not scheduled because **no ingredient in the shipped catalog
has such a name** — the 24 bundled recipes use `Bourbon`, `Campari`, `Lime Juice` and the like,
and the FR-029 superset is authored by the same hand. `Rødgrød Cordial` exists in the fixture
catalog as a regression test for the *rule*, not because the product needs it.

`ß` was handled and these were not for one reason worth stating plainly: the eszett divergence
was discovered because the two platforms' default behaviours disagreed, which forced a decision.
Nothing forces one here. The triggers that would: an ingredient with a non-decomposable letter
authored into the shipped catalog, or v2's user-authored ingredients putting spelling in someone
else's hands.

`non-decomposable-ascii` asserts the current behaviour — no match. If this TODO is taken up that
case inverts, and the inversion is a contract version bump rather than a bug fix.

## Matching

- **Name matching is substring containment** on the normalised forms — anywhere in the name, not
  only at its start (FR-012). `old` matches `Old Tom Gin`; `tom` matches it too.
- **An empty query, or a query that normalises to empty**, imposes no restriction. It MUST NOT
  match nothing, and it MUST NOT be treated as an error.
- **Category restriction** is membership in the selected set. An **empty set imposes no
  restriction** — it means "no category filter", never "no categories match" (a mistake that
  renders an empty list and looks like a data problem).
- **Ownership restriction**, when active, keeps only ingredients with an undeleted pantry record
  for the current owner. Soft-deleted records do not count as owned
  ([../data-model.md](../data-model.md#pantryrecord-new--user-owned-tier)).
- **Composition is conjunction** (FR-015): an ingredient is visible only if it satisfies every
  active criterion. With nothing active, the whole catalog is visible.

## Ordering

Results are ordered by normalised `name`, ascending, and the order MUST NOT change when a filter
narrows the list — filtering removes entries, it never reorders the ones that remain. Ordering on
the normalised form rather than the raw name is what keeps `Ávila` beside `Aviation` instead of
after `Zucca`.

## Fixtures

`contracts/fixtures/filter-cases.json`, read by `IngredientFilterTests.swift` and
`IngredientFilterTest.kt`. Both platforms MUST produce the same visible-id list for every case.
A platform passing some and not others is a release blocker.

The file carries the fixture catalog, one `pantry` block giving the owned and soft-deleted
ingredient ids every case assumes, and the cases themselves. Two cases need a different pantry
than the rest — `owned-only-empty` and `all-owned` — and carry a `pantryOverride` that replaces
the shared block for that case only. Each case states `expectedNames` **in order**; the order is
part of the assertion, not a convenience.

**At least one run of each suite MUST force the process locale to Turkish** — on iOS by passing
`-AppleLocale tr_TR -AppleLanguages '(tr)'`, on Android by setting the default locale in the test
— because every case below passes under an English locale whether or not step 4 was implemented
correctly. A suite that only ever runs in one locale cannot detect the hazard it was written for.

The fixture catalog, deliberately small and deliberately awkward:

| Name | Category | Why it is here |
|---|---|---|
| `Bourbon` | spirit | Ordinary baseline |
| `Islay Scotch` | spirit | **Capital I.** Fails if lowercasing uses a Turkish locale |
| `Crème de Cassis` | liqueur | Diacritic, and an interior space |
| `Creme Fraiche` | other | Undecorated near-twin of the above; proves diacritic stripping matches both ways |
| `Angostura Bitters` | bitters | Contains `an` at the start; category coverage |
| `Orange Peel` | garnish | Contains `an` in the interior (`Or-an-ge`). With the row above, one query matches a prefix and an interior occurrence, so a word-prefix implementation fails while a containment one passes |
| `Simple Syrup` | syrup | Category coverage |
| `Lime Juice` | juice | Category coverage |
| `Weißbier` | other | **The eszett rule.** Must normalise to `weissbier` on both platforms. An Android implementation that stops at `lowercase(Locale.ROOT)` yields `weißbier` and fails |
| `Rakı` | spirit | **The dotless-ı regression.** Must normalise to `rakı`. An Android implementation using `uppercase(ROOT).lowercase(ROOT)` to expand the eszett yields `raki` and fails |
| `Rødgrød Cordial` | syrup | Non-decomposable `ø`. Pins that step 3 reduces only combining marks, and that both platforms leave it alone identically |

| Case | Query | Categories | Owned only | Expected |
|---|---|---|---|---|
| `empty-query` | `""` | — | no | All eleven, name order |
| `whitespace-query` | `"   "` | — | no | All eleven. Normalises to empty, imposes nothing |
| `case-insensitive` | `"BOURBON"` | — | no | `Bourbon` |
| `substring-interior` | `"ourbo"` | — | no | `Bourbon`. Not anchored at the start |
| `turkish-hazard` | `"islay"` | — | no | `Islay Scotch`. **The locale test** — must pass with the device set to any region |
| `turkish-hazard-upper` | `"ISLAY"` | — | no | `Islay Scotch` |
| `diacritic-query-plain` | `"creme"` | — | no | `Crème de Cassis` **and** `Creme Fraiche`, in name order |
| `diacritic-query-marked` | `"crème"` | — | no | Both again. The query's marks are stripped too, not only the name's |
| `padded-query` | `"  bourbon  "` | — | no | `Bourbon`. Trimmed, not treated as no-match |
| `multi-match-order` | `"an"` | — | no | `Angostura Bitters`, `Orange Peel`, in that order. Matches a prefix and an interior occurrence in one query, and pins result ordering |
| `eszett-literal` | `"weiß"` | — | no | `Weißbier`. The query's own `ß` expands too, so both sides reach `weiss…` |
| `eszett-expanded` | `"weiss"` | — | no | `Weißbier`. **The enhancement.** Fails on any platform that stops at a plain root-locale lowercase |
| `dotless-i-preserved` | `"rakı"` | — | no | `Rakı`. The dotless form survives normalisation |
| `dotless-i-not-dotted` | `"raki"` | — | no | **Empty.** `ı` is not normalised to `i`. The case that fails if the eszett expansion was done with an uppercase round-trip |
| `non-decomposable` | `"rødgrød"` | — | no | `Rødgrød Cordial` |
| `non-decomposable-ascii` | `"rodgrod"` | — | no | **Empty.** Documented limitation, pinned so it cannot be "fixed" on one platform only |
| `no-match` | `"zzz"` | — | no | Empty, with the *nothing matched* message, not the empty-catalog message |
| `single-category` | `""` | `{spirit}` | no | `Bourbon`, `Islay Scotch` |
| `multi-category` | `""` | `{juice, syrup}` | no | `Lime Juice`, `Simple Syrup` |
| `empty-category-set` | `""` | `{}` | no | All eleven. **Imposes no restriction** |
| `query-and-category` | `"c"` | `{liqueur}` | no | `Crème de Cassis` only — the intersection, never the union |
| `owned-only` | `""` | — | yes | Whatever the case's pantry declares; fixture pins `Bourbon`, `Lime Juice` |
| `owned-only-empty` | `""` | — | yes | Empty, with the *bar is empty* message, distinct from *nothing matched* |
| `owned-and-query` | `"lime"` | — | yes | `Lime Juice` |
| `owned-excludes-deleted` | `""` | — | yes | An ingredient with a soft-deleted record is **absent**. Pins that soft deletion is not ownership |
| `all-owned` | `""` | — | yes | All eleven. Correct, and must not be mistaken for no filter applied |

`owned-excludes-deleted` is the case most likely to be got wrong by a store query that filters on
record existence rather than on `deletedAt`, which is exactly the kind of defect 001's history
says will otherwise pass on one platform and fail on the other.
