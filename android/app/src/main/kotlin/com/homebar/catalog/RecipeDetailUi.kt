package com.homebar.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.match.MatchGroup
import com.homebar.theme.HomeBarTheme
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import java.time.Instant

/**
 * Renders any [RecipeDetailScreen.State]. Stateless.
 *
 * The bar carries a back arrow and no title: the drink's name is the first thing in the
 * content, as it is on iOS, so repeating it in the bar would have a screen reader announce
 * it twice. The arrow is present in every state, including Loading and Unavailable, so a
 * reader is never stranded on a screen with nothing to read and no visible way out. System
 * back and the back gesture continue to work regardless.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetail(state: RecipeDetailScreen.State, modifier: Modifier = Modifier) {
  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {},
        navigationIcon = {
          IconButton(onClick = { state.eventSink(RecipeDetailScreen.Event.Back) }) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.recipe_detail_back),
            )
          }
        },
      )
    },
  ) { padding ->
    when (state) {
      is RecipeDetailScreen.State.Loading -> CatalogLoading(Modifier.padding(padding))

      is RecipeDetailScreen.State.Loaded ->
        RecipeDetailContent(
          state.recipe,
          state.ingredientNames,
          state.owned,
          state.optionalIngredientIds,
          state.group,
          Modifier.padding(padding),
        )

      is RecipeDetailScreen.State.Unavailable -> RecipeUnavailable(Modifier.padding(padding))
    }
  }
}

/**
 * TalkBack reads: the name (a heading) with its descriptor, the match status line if present
 * (004 FR-017), an "Ingredients" heading, each ingredient as one element ("2 oz Gin, In your
 * bar"), then, if there are steps, a "Steps" heading and each step as one element ("Step 1.
 * ..."). The visible numeral is folded into the step's label rather than read separately.
 * Nothing here fixes a height, so text wraps at any font scale.
 */
@Composable
private fun RecipeDetailContent(
  recipe: Recipe,
  ingredientNames: Map<String, String>,
  /** `null` while the pantry is unread: every line then renders with no ownership at all. */
  owned: Set<String>?,
  optionalIngredientIds: Set<String>,
  group: MatchGroup?,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(24.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Text(
        text = recipe.name,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.semantics { heading() },
      )
      Text(
        text = recipe.descriptor,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (group != null) {
      Text(text = statusText(group), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    }

    Section(title = stringResource(R.string.recipe_detail_ingredients)) {
      // Everything shows in ml until the unit control arrives (008 US2).
      val unit = DisplayUnit.ML
      val base = MeasureFormatter.base(recipe.ingredients)
      recipe.ingredients.forEach {
        IngredientLine(
          text = it.displayText(ingredientNames, unit, base),
          spoken = it.spokenText(ingredientNames, unit, base),
          isOwned = owned?.contains(it.ingredientId),
          isOptional = it.ingredientId in optionalIngredientIds,
        )
      }
    }

    // A build-in-glass drink has no steps: the header is omitted with the body, so the screen
    // never shows a title over nothing.
    if (recipe.steps.isNotEmpty()) {
      Section(title = stringResource(R.string.recipe_detail_steps)) {
        recipe.steps.forEachIndexed { index, step -> StepRow(number = index + 1, text = step) }
      }
    }
  }
}

@Composable
private fun statusText(group: MatchGroup): String = stringResource(
  when (group) {
    MatchGroup.READY -> R.string.match_status_ready
    MatchGroup.ONE_AWAY -> R.string.match_status_one_away
    MatchGroup.TWO_AWAY -> R.string.match_status_two_away
    MatchGroup.NOT_YET -> R.string.match_status_not_yet
  },
)

/**
 * One ingredient line, showing [text] and read as [spoken]. While [isOwned] is `null` (the pantry
 * has not been read) this renders the line alone, with no checkmark and no optional label,
 * matching iOS (RecipeDetailView).
 */
@Composable
private fun IngredientLine(text: String, spoken: String, isOwned: Boolean?, isOptional: Boolean) {
  if (isOwned == null) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
    )
    return
  }
  val optionalLabel = stringResource(R.string.match_optional_line)
  val ownershipLabel =
    stringResource(if (isOwned) R.string.match_line_owned else R.string.match_line_not_owned)
  val description =
    listOfNotNull(spoken, optionalLabel.takeIf { isOptional }, ownershipLabel).joinToString(", ")
  Row(
    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Icon(
      imageVector = if (isOwned) Icons.Filled.CheckCircle else ImageVector.vectorResource(R.drawable.ic_circle_outline),
      contentDescription = null,
      tint = if (isOwned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
    if (isOptional) {
      Text(
        text = stringResource(R.string.match_optional_line_shown),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.outline,
      )
    }
  }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.semantics { heading() },
    )
    content()
  }
}

@Composable
private fun StepRow(number: Int, text: String) {
  val label = stringResource(R.string.recipe_detail_step_description, number, text)
  Row(
    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "$number.",
      style = MaterialTheme.typography.bodyLarge,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
  }
}

private val previewNames = mapOf("tequila" to "Tequila", "lime" to "Lime")

private fun previewRecipe(steps: List<String>) = Recipe(
  id = "1",
  name = "Margarita",
  descriptor = "Bright and salty",
  ingredients = listOf(
    RecipeIngredientLine("tequila", 60, LineUnit.ML, null),
    RecipeIngredientLine("lime", null, null, "wheel"),
  ),
  steps = steps,
  updatedAt = Instant.EPOCH,
  deletedAt = null,
  ownerId = null,
)

@Preview(showBackground = true)
@Composable
private fun WithStepsPreview() {
  HomeBarTheme {
    RecipeDetail(
      RecipeDetailScreen.State.Loaded(
        previewRecipe(listOf("Shake with ice.", "Strain into a salted glass.")),
        previewNames,
        owned = setOf("tequila"),
        optionalIngredientIds = setOf("lime"),
        group = MatchGroup.ONE_AWAY,
        eventSink = {},
      ),
    )
  }
}

@Preview(showBackground = true)
@Composable
private fun BuildInGlassPreview() {
  HomeBarTheme {
    RecipeDetail(
      RecipeDetailScreen.State.Loaded(
        previewRecipe(emptyList()),
        previewNames,
        owned = null,
        optionalIngredientIds = emptySet(),
        group = null,
        eventSink = {},
      ),
    )
  }
}
