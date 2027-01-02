package com.homebar.match

import com.homebar.catalog.Recipe
import com.homebar.catalog.RecipeIngredientLine
import com.homebar.ingredients.Ingredient
import com.homebar.ingredients.alwaysOwnedIds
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
 * What one unsettled line still needs: any one of these ingredient ids, in the line's order (MAT-009).
 */
typealias Need = List<String>

/**
 * One recipe's match. [missing] and [optionalMissing] are needs in display order.
 * [unlockScore] is the number of non-ready recipes that buying for this recipe's needs would also finish
 * (itself included); it is reported for near-miss groups and is 0 otherwise.
 */
data class MatchResult(
  val recipeId: String,
  val tier: MatchTier,
  val missing: List<Need>,
  val optionalMissing: List<Need>,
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
  fun group(group: MatchGroup): List<MatchResult> = when (group) {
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
 * The match engine, implementing MAT-001 to MAT-025 in specs/areas/matching.md
 * (matchContractVersion 4). Pure: no I/O, no clock, no state. The shared fixture
 * `specs/contracts/fixtures/match/match-cases.json` is its executable specification.
 */
object MatchEngine {
  const val MAX_NEXT_BOTTLES = 3

  fun match(ingredients: List<Ingredient>, recipes: List<Recipe>, owned: Set<String>): MatchOutcome {
    // Ids compare case-insensitively (MAT-002, CAT-026): the catalog is already lower case.
    val ownedIds = owned.mapTo(HashSet()) { it.lowercase(Locale.ROOT) }
    val byId = ingredients.associateBy { it.id }
    val alwaysOwned = ingredients.alwaysOwnedIds()
    val normalized = HashMap<String, String>()
    fun norm(id: String): String = normalized.getOrPut(id) { normalizeIngredientName(byId[id]?.name ?: id) }
    // Name keys (MAT-012), then needs and lists of needs element by element, the shorter first.
    val nameOrder = compareBy<String>({ norm(it) }, { it.lowercase(Locale.ROOT) })
    val needOrder = lexicographic(nameOrder)
    val needsOrder = lexicographic(needOrder)

    /**
     * The needs of [lines], none of them settled (MAT-013): each set of choices once, shown in the order of
     * its first line, and none that another is a proper subset of.
     */
    fun needs(lines: List<RecipeIngredientLine>): List<Need> {
      val distinct = lines.map { line -> line.choices.map { it.ingredientId } }.distinctBy { it.toSet() }
      return distinct
        .filterNot { need -> distinct.any { it.size < need.size && need.containsAll(it) } }
        .sortedWith(needOrder)
    }

    class Evaluated(val index: Int, val recipe: Recipe, val missing: List<Need>, val optionalMissing: List<Need>)

    val evaluated = recipes.mapIndexed { index, recipe ->
      val (optional, required) = recipe.ingredients.partition(MatchPolicy::isOptional)
      val requiredChoices = required.map { line -> line.choices.map { it.ingredientId } }
      val missing = needs(required.filterNot { MatchPolicy.isSettled(it, ownedIds, alwaysOwned) })
      // Owning what settles a required line would settle these too (MAT-014).
      val optionalMissing = needs(optional.filterNot { MatchPolicy.isSettled(it, ownedIds, alwaysOwned) })
        .filterNot { need -> requiredChoices.any(need::containsAll) }
      Evaluated(index, recipe, missing, optionalMissing)
    }

    val missingLists = evaluated.map { it.missing }.filter { it.isNotEmpty() }

    // Another recipe counts when each of its needs holds every choice of one of these (MAT-019).
    fun unlockScore(missing: List<Need>): Int =
      missingLists.count { other -> other.all { theirs -> missing.any(theirs::containsAll) } }

    fun result(e: Evaluated, score: Int) = MatchResult(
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

    // Only the near-miss groups report a score (MAT-019), so only they pay for one.
    val scored = evaluated.map { it to if (it.missing.size in 1..2) unlockScore(it.missing) else 0 }
    val nearMissOrder = Comparator<Pair<Evaluated, Int>> { a, b ->
      if (a.second != b.second) return@Comparator b.second.compareTo(a.second)
      val byName = needsOrder.compare(a.first.missing, b.first.missing)
      if (byName != 0) byName else a.first.index.compareTo(b.first.index)
    }

    fun groupOf(size: Int) = scored.filter { it.first.missing.size == size }

    val ready = groupOf(0).map { result(it.first, it.second) }
    val oneAway = groupOf(1).sortedWith(nearMissOrder).map { result(it.first, it.second) }
    val twoAway = groupOf(2).sortedWith(nearMissOrder).map { result(it.first, it.second) }
    val notYet = scored.filter { it.first.missing.size >= 3 }.map { result(it.first, it.second) }

    return MatchOutcome(ready, oneAway, twoAway, notYet, nextBottles(missingLists, nameOrder))
  }

  /** MAT-022, MAT-023 and MAT-031, from the needs of every recipe that is not ready. */
  private fun nextBottles(missingLists: List<List<Need>>, nameOrder: Comparator<String>): List<NextBottle> {
    // A need holds only unowned ids, so every id in one is a candidate.
    val candidates = missingLists.flatten().flatten().toSet()
    // The recipes, by position, that each candidate alone would make ready.
    val finishes = candidates.associateWith { id ->
      missingLists.indices.filter { i -> missingLists[i].all { id in it } }.toSet()
    }

    // Not getValue, whose error names the missing ingredient's id, which a crash report would carry.
    fun finishedBy(id: String) = checkNotNull(finishes[id]) { "not a candidate" }
    val ranked = candidates
      .map { id ->
        NextBottle(
          ingredientId = id,
          readyUnlocks = finishedBy(id).size,
          recipesCloser = missingLists.count { needs -> needs.any { id in it } },
        )
      }
      .filter { it.readyUnlocks >= 1 }
      .sortedWith(
        compareByDescending<NextBottle> { it.readyUnlocks }
          .thenByDescending { it.recipesCloser }
          .thenBy(nameOrder) { it.ingredientId },
      )
    val suggested = mutableListOf<NextBottle>()
    for (bottle in ranked) {
      val mine = finishedBy(bottle.ingredientId)
      if (suggested.none { finishedBy(it.ingredientId).containsAll(mine) }) suggested += bottle
      if (suggested.size == MAX_NEXT_BOTTLES) break
    }
    return suggested
  }

  private fun <T> lexicographic(order: Comparator<in T>) = Comparator<List<T>> { a, b ->
    for (i in 0 until minOf(a.size, b.size)) {
      val c = order.compare(a[i], b[i])
      if (c != 0) return@Comparator c
    }
    a.size.compareTo(b.size)
  }
}
