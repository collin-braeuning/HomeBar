package com.homebar.ingredients

/**
 * The transient filter state (FR-016). It is held with `rememberRetained`, so it survives
 * configuration changes and a trip to another destination, and is gone when the process ends:
 * a new session starts with the whole list, as on iOS. It is deliberately not saveable, and no
 * saver exists for it. [query] is stored as
 * typed; normalisation happens at comparison time so the field always mirrors the text box.
 */
data class FilterCriteria(
  val query: String = "",
  /** Empty means no restriction, not "no categories match". */
  val categories: Set<IngredientCategory> = emptySet(),
  val ownedOnly: Boolean = false,
) {
  /** Whether anything narrows the list. A query that normalises to nothing does not. */
  val isActive: Boolean
    get() = normalizeIngredientName(query).isNotEmpty() || categories.isNotEmpty() || ownedOnly
}

/**
 * `contracts/filtering.md`: substring containment on normalised names, category membership,
 * ownership, composed as a conjunction. Input order is preserved: filtering removes entries and
 * never reorders what remains.
 */
internal fun List<Ingredient>.filtered(criteria: FilterCriteria, owned: Set<String>): List<Ingredient> {
  val needle = normalizeIngredientName(criteria.query)
  return filter { ingredient ->
    (needle.isEmpty() || normalizeIngredientName(ingredient.name).contains(needle)) &&
      (criteria.categories.isEmpty() || ingredient.category in criteria.categories) &&
      (!criteria.ownedOnly || ingredient.id in owned)
  }
}
