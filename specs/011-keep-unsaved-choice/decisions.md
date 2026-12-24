# Decisions: Keep a Choice That Can't Be Saved (011)

**Owner** means Collin decided it. **Agent** means an implementation-level call that can be
overturned. ★ marks agent calls that change what a person sees.

## Owner decisions

| # | Decision | Where |
|---|---|---|
| O1 | A control must not flip back by itself without saying why. The choice stays on screen (2026-12-24). 008 records it as O12. | spec FR-001 |
| O2 | Hearts follow the same rule as the unit (2026-12-24, plan accepted for #79). | spec FR-008 |
| O3 | A short follow-up PR on top of the 008 stack, with no notice and no automatic retry (2026-12-24, plan accepted for #79). | spec Out of Scope |
| O4 | Build every feature assuming a backend comes later (2026-12-24). | spec FR-007, Assumptions |
| O5 | Run the full Spec Kit flow for this change (2026-12-24). | this folder |

## Agent decisions

| # | Decision | Why | Where |
|---|---|---|---|
| A1 ★ | "Until the app closes" means until its process ends, so rotating or folding an Android phone keeps the choice. | The process holds the choice; recreating a screen isn't closing the app. | spec Edge Cases |
| A2 ★ | A choice made while saved preferences can't be read still shows. | Otherwise the control would ignore the tap, which is worse than flipping back. | spec Edge Cases, research R3 |
| A3 | The unsaved choice uses each platform's existing tracking of choices in flight. | It already protects a choice from older values. | research R1 |
| A4 | 008's preferences contract is amended in place instead of getting a new contract file. | One contract describes the store. | plan Project Structure |

## Order of work

The iOS code and 008's amendments were written from the plan on #79 before this spec. They were
checked against the spec afterwards; what that found is in tasks T005 and T008.
