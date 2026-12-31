# Quickstart: Checking the Twist Wording

1. **Generated, not edited**: `make verify-conversion` and `make verify-catalog` pass, with every other
   `verify-*` check.
2. **No "zest"** (SC-002): the new test passes in both shipped-catalog suites. It fails against the catalog from
   before.
3. **The table** (SC-001): the 19 drinks' garnish lines and garnish steps read exactly as in
   [the spec](./spec.md#the-new-wording).
4. **Nothing else** (SC-003): compared with the catalog before, only 20 `preparation` values, 19 steps and every
   recipe's `updatedAt` differ.
5. **Not copied** (CAT-050):
   `python -I -X utf8 scripts/convert-iba-catalog.py --check-text --dataset <checkout> --pages <saved pages>`.
6. **On screen**: the images in the plan's *Screenshots* table show "twist", and no other image changed.
