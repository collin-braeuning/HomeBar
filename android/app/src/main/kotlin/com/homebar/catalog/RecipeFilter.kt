package com.homebar.catalog

import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.Liquor
import com.homebar.ingredients.normalizeIngredientName

// What the recipe list lists (015 FR-004 to FR-008). Pure, so both apps assert `recipe-filter-cases.json`,
// and the list, its count line, the "Show" number, "No matches" and REC-026 can't disagree.

/** The choices of the filter sheet. Never saved. */
data class RecipeFilter(
  val favoritesOnly: Boolean = false,
  /** Liquors by name (CAT-076). A drink passes with any of them. */
  val liquors: Set<String> = emptySet(),
  /** Ingredients by id. A drink passes with all of them. */
  val ingredients: Set<String> = emptySet(),
) {
  /** How many filters are on: each liquor and ingredient, and one for Favorites. */
  val count: Int get() = liquors.size + ingredients.size + if (favoritesOnly) 1 else 0

  val isOn: Boolean get() = count > 0
}

/** Why the list lists nothing (FR-017). */
enum class NothingListed { NO_FAVORITES, NO_MATCHES }

/** The ingredients a drink uses: every choice of every line, optional or not. */
private fun Recipe.uses(): Set<String> =
  ingredients.flatMapTo(HashSet()) { line -> line.choices.map { it.ingredientId } }

/** Whether the list shows this drink. [liquorOf] is each spirit's liquor by ingredient id. */
internal fun Recipe.isListed(
  filter: RecipeFilter,
  search: String,
  favorites: Set<String>,
  liquorOf: Map<String, String>,
): Boolean {
  val needle = normalizeIngredientName(search)
  if (needle.isNotEmpty() && needle !in normalizeIngredientName(name)) return false
  if (filter.favoritesOnly && id !in favorites) return false
  val uses = uses()
  return (filter.liquors.isEmpty() || uses.any { liquorOf[it] in filter.liquors }) &&
    uses.containsAll(filter.ingredients)
}

/** What to say when [isListed] passed none of [recipes]. */
internal fun nothingListed(filter: RecipeFilter, recipes: List<Recipe>, favorites: Set<String>): NothingListed =
  if (filter.favoritesOnly && recipes.none { it.id in favorites }) {
    NothingListed.NO_FAVORITES
  } else {
    NothingListed.NO_MATCHES
  }

/** The liquors of the ingredients that [recipes] use, by name (FR-003). */
internal fun offeredLiquors(recipes: List<Recipe>, ingredients: List<Ingredient>, liquors: List<Liquor>): List<Liquor> {
  val used = recipes.flatMapTo(HashSet()) { it.uses() }
  val names = ingredients.filter { it.id in used }.mapNotNullTo(HashSet()) { it.liquor }
  return liquors.filter { it.name in names }.sortedBy { normalizeIngredientName(it.name) }
}

/** The ingredients that [recipes] use, without the always owned ones, by name (FR-012). */
internal fun offeredIngredients(recipes: List<Recipe>, ingredients: List<Ingredient>): List<Ingredient> {
  val used = recipes.flatMapTo(HashSet()) { it.uses() }
  return ingredients.filter { it.id in used && !it.alwaysOwned }.sortedBy { normalizeIngredientName(it.name) }
}

/** The sheet's own search, by name (FR-013). */
internal fun List<Ingredient>.named(query: String): List<Ingredient> {
  val needle = normalizeIngredientName(query)
  return if (needle.isEmpty()) this else filter { needle in normalizeIngredientName(it.name) }
}
