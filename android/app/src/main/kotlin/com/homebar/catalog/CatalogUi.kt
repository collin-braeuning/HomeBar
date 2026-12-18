package com.homebar.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.theme.HomeBarTheme
import java.time.Instant

/**
 * Renders any [CatalogScreen.State]. Holds no data of its own except the list's scroll
 * position, which is hoisted here, above the Loading/Loaded switch, so it outlives the brief
 * Loading state shown when the list returns from a detail screen (FR-009) or from the other
 * destination (FR-025). It is saveable, so the navigation stack's per-screen state holder
 * restores it on back and the root's per-destination holder restores it after a switch.
 */
@Composable
fun Catalog(state: CatalogScreen.State, modifier: Modifier = Modifier) {
  val listState = rememberLazyListState()
  when (state) {
    CatalogScreen.State.Loading -> CatalogLoading(modifier)
    is CatalogScreen.State.Loaded ->
      CatalogList(state.recipes, state.ingredientNames, listState, { state.eventSink(CatalogScreen.Event.Select(it)) }, modifier)
    CatalogScreen.State.Empty -> CatalogEmpty(modifier)
    CatalogScreen.State.Error -> CatalogError(modifier)
  }
}

@Composable
private fun CatalogList(
  recipes: List<Recipe>,
  ingredientNames: Map<String, String>,
  listState: LazyListState,
  onSelect: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    state = listState,
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    items(recipes, key = { it.id }) { recipe -> RecipeCard(recipe, ingredientNames, onClick = { onSelect(recipe.id) }) }
  }
}

/**
 * FR-014 / T032: nothing here fixes a height or caps lines, so every line wraps and the card
 * grows with the text. Do not add `maxLines` or `Modifier.height` to card content.
 */
@Composable
private fun RecipeCard(
  recipe: Recipe,
  ingredientNames: Map<String, String>,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val lines = recipe.ingredients.map { it.displayText(ingredientNames) }
  val description =
    stringResource(
      R.string.catalog_card_description,
      recipe.name,
      recipe.descriptor,
      lines.joinToString(", "),
    )
  // clearAndSetSemantics drops the click action Card's `onClick` would contribute, so the
  // button role and action are re-declared on the one merged node TalkBack sees.
  Card(
    onClick = onClick,
    modifier =
      modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = description
        role = Role.Button
        onClick {
          onClick()
          true
        }
      },
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(text = recipe.name, style = MaterialTheme.typography.titleLarge)
      Text(
        text = recipe.descriptor,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Column(modifier = Modifier.padding(top = 8.dp)) {
        lines.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
      }
    }
  }
}

/**
 * `[measure] [name] [preparation]`, space-joined, each omitted when absent: "60 ml Bourbon",
 * "Orange peel", "1 Sugar cube". The name comes from the resolved catalog entry, never from the
 * line. An absent part must never leave an empty slot, a dash, or the word "null".
 */
internal fun RecipeIngredientLine.displayText(names: Map<String, String>): String =
  displayText(names.getValue(ingredientId))

internal fun RecipeIngredientLine.displayText(name: String): String =
  listOfNotNull(measure, name, preparation).joinToString(" ")

@Preview(showBackground = true)
@Composable
private fun CatalogPreview() {
  val recipe =
    Recipe(
      id = "1",
      name = "Negroni",
      descriptor = "Bitter, boozy and balanced.",
      ingredients =
        listOf(
          RecipeIngredientLine("gin", "1 oz", null),
          RecipeIngredientLine("orange", null, "peel"),
        ),
      steps = emptyList(),
      updatedAt = Instant.EPOCH,
      deletedAt = null,
      ownerId = null,
    )
  HomeBarTheme { Catalog(CatalogScreen.State.Loaded(
        listOf(recipe),
        mapOf("gin" to "Gin", "orange" to "Orange"),
        selectedRecipeId = null,
        eventSink = {},
      )) }
}
