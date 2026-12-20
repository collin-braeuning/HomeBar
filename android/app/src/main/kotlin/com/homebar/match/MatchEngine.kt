package com.homebar.match

import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.IngredientCategory
import com.homebar.ingredients.normalizeIngredientName
import java.util.Locale

/** The constitution's three tiers, and only these (constitution, Matching semantics). */
enum class MatchTier { READY, MISSING_ONE, UNAVAILABLE }

/**
 * Presentation groups, in display order. [TWO_AWAY] and [NOT_YET] both hold [MatchTier.UNAVAILABLE]
 * results, split by how many ingredients are missing; they are not tiers.
 */
enum class MatchGroup { READY, ONE_AWAY, TWO_AWAY, NOT_YET }

/**
 * One recipe's match. [missing] and [optionalMissing] are ingredient ids in display order.
 * [unlockScore] is the number of non-ready recipes this recipe's missing ingredients would finish
 * (itself included); it is reported for near-miss groups and is 0 otherwise.
 */
data class MatchResult(
  val recipeId: String,
  val tier: MatchTier,
  val missing: List<String>,
  val optionalMissing: List<String>,
  val unlockScore: Int,
)

/** An unowned ingredient that would finish [readyUnlocks] recipes and appears in [recipesCloser]. */
data class NextBottle(val ingredientId: String, val readyUnlocks: Int, val recipesCloser: Int)

/** Every decoded recipe in exactly one group, each group already ordered. Callers must not re-sort. */
data class MatchOutcome(
  val ready: List<MatchResult>,
  val oneAway: List<MatchResult>,
  val twoAway: List<MatchResult>,
  val notYet: List<MatchResult>,
  val nextBottles: List<NextBottle>,
) {
  fun group(group: MatchGroup): List<MatchResult> =
    when (group) {
      MatchGroup.READY -> ready
      MatchGroup.ONE_AWAY -> oneAway
      MatchGroup.TWO_AWAY -> twoAway
      MatchGroup.NOT_YET -> notYet
    }

  /** The group and result a recipe landed in, if any (mirrors iOS's `MatchOutcome.group(of:)`). */
  fun resultFor(recipeId: String): Pair<MatchGroup, MatchResult>? =
    MatchGroup.entries.firstNotNullOfOrNull { g -> group(g).find { it.recipeId == recipeId }?.let { g to it } }
}

/**
 * The match engine, implementing `specs/004-match-tiers/contracts/match-engine.md`
 * (matchContractVersion 1). Pure: no I/O, no clock, no state. The shared fixture
 * `specs/contracts/fixtures/match/match-cases.json` is its executable specification.
 */
object MatchEngine {
  const val MAX_NEXT_BOTTLES = 3

  fun match(
    ingredients: List<Ingredient>,
    recipes: List<Recipe>,
    owned: Set<String>,
    policy: MatchPolicy = MatchPolicy.DEFAULT,
  ): MatchOutcome {
    // Ids compare case-insensitively (002 catalog-format-v2): the catalog is already lower case.
    val ownedIds = owned.mapTo(HashSet()) { it.lowercase(Locale.ROOT) }
    val byId = ingredients.associateBy { it.id }
    val normalized = HashMap<String, String>()
    fun norm(id: String): String =
      normalized.getOrPut(id) { normalizeIngredientName(byId[id]?.name ?: id) }
    val nameOrder = compareBy<String>({ norm(it) }, { it.lowercase(Locale.ROOT) })

    fun isOptional(line: RecipeIngredientLine): Boolean =
      policy.garnishesOptional &&
        byId[line.ingredientId]?.category == IngredientCategory.GARNISH &&
        line.measure == null

    // Acceptable ids for a line. Exactly the line's own ingredient in this contract version;
    // a substitution feature widens this and nothing else (FR-016).
    fun satisfied(line: RecipeIngredientLine): Boolean = line.ingredientId in ownedIds

    class Evaluated(val index: Int, val recipe: Recipe, val required: Set<String>, val missing: List<String>, val optionalMissing: List<String>)

    val evaluated = recipes.mapIndexed { index, recipe ->
      val required = recipe.ingredients.filterNot(::isOptional).map { it.ingredientId }.toSet()
      val missing = recipe.ingredients
        .filter { !isOptional(it) && !satisfied(it) }
        .map { it.ingredientId }
        .distinct()
        .sortedWith(nameOrder)
      val optionalMissing = recipe.ingredients
        .filter { isOptional(it) && !satisfied(it) && it.ingredientId !in required }
        .map { it.ingredientId }
        .distinct()
        .sortedWith(nameOrder)
      Evaluated(index, recipe, required, missing, optionalMissing)
    }

    val missingSets = evaluated.map { it.missing.toSet() }.filter { it.isNotEmpty() }
    fun unlockScore(missing: List<String>): Int {
      if (missing.isEmpty()) return 0
      val set = missing.toSet()
      return missingSets.count { set.containsAll(it) }
    }

    fun result(e: Evaluated, score: Int) =
      MatchResult(
        recipeId = e.recipe.id,
        tier = when (e.missing.size) {
          0 -> MatchTier.READY
          1 -> MatchTier.MISSING_ONE
          else -> MatchTier.UNAVAILABLE
        },
        missing = e.missing,
        optionalMissing = e.optionalMissing,
        unlockScore = score,
      )

    val scored = evaluated.map { it to unlockScore(it.missing) }
    val nearMissOrder = Comparator<Pair<Evaluated, Int>> { a, b ->
      if (a.second != b.second) return@Comparator b.second.compareTo(a.second)
      val an = a.first.missing.map(::norm)
      val bn = b.first.missing.map(::norm)
      for (i in 0 until minOf(an.size, bn.size)) {
        val c = an[i].compareTo(bn[i])
        if (c != 0) return@Comparator c
      }
      if (an.size != bn.size) return@Comparator an.size.compareTo(bn.size)
      a.first.index.compareTo(b.first.index)
    }

    fun groupOf(size: Int) = scored.filter { it.first.missing.size == size }

    val ready = groupOf(0).map { result(it.first, 0) }
    val oneAway = groupOf(1).sortedWith(nearMissOrder).map { result(it.first, it.second) }
    val twoAway = groupOf(2).sortedWith(nearMissOrder).map { result(it.first, it.second) }
    val notYet = scored.filter { it.first.missing.size >= 3 }.map { result(it.first, 0) }

    val candidates = evaluated.flatMap { it.required }.toSet() - ownedIds
    val nextBottles = candidates
      .map { id ->
        NextBottle(
          ingredientId = id,
          readyUnlocks = evaluated.count { it.missing.size == 1 && it.missing[0] == id },
          recipesCloser = evaluated.count { id in it.missing },
        )
      }
      .filter { it.readyUnlocks >= 1 }
      .sortedWith(
        compareByDescending<NextBottle> { it.readyUnlocks }
          .thenByDescending { it.recipesCloser }
          .thenBy { norm(it.ingredientId) }
          .thenBy { it.ingredientId.lowercase(Locale.ROOT) }
      )
      .take(MAX_NEXT_BOTTLES)

    return MatchOutcome(ready, oneAway, twoAway, notYet, nextBottles)
  }
}
