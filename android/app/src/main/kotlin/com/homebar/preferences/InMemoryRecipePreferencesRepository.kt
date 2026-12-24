package com.homebar.preferences

import com.homebar.units.DisplayUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Preferences that live only as long as the object: the fallback when the store can't be opened,
 * and what a scripted or scenario launch uses so it never touches the person's own.
 */
class InMemoryRecipePreferencesRepository(initial: RecipePreferences = RecipePreferences()) :
  RecipePreferencesRepository {
  private val state = MutableStateFlow(initial)

  override fun observe(): Flow<RecipePreferences> = state.asStateFlow()

  override fun current(): RecipePreferences = state.value

  override suspend fun favorites(): Set<String> = state.value.favorites

  override suspend fun unit(): DisplayUnit? = state.value.unit

  override suspend fun setFavorite(recipeId: String, favorite: Boolean): Boolean = change {
    it.copy(favorites = if (favorite) it.favorites + recipeId else it.favorites - recipeId)
  }

  override suspend fun setUnit(unit: DisplayUnit): Boolean = change { it.copy(unit = unit) }

  private fun change(transform: (RecipePreferences) -> RecipePreferences): Boolean {
    val before = state.getAndUpdate(transform)
    return transform(before) != before
  }
}
