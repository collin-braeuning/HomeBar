# Quickstart: Checking Plural Counts

1. `make verify-unit-coverage` passes: 69 cases, version 4, each named in both suites.
2. The unit suites pass on both platforms (`MeasureFormatterTests`, `MeasureFormatterTest`).
3. **The approved plurals** (FR-006). Take `Limes` off the list, and both shipped-catalog suites fail.
4. **The 90 don't change** (SC-001). Over the shipped catalog, no count above 1 has a last word that doesn't end
   in "s". Checked on 2026-12-29: none does. Check it again before merging.
5. The other shipped-catalog tests on both platforms pass unchanged.
