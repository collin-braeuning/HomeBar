package com.homebar.catalog

import android.graphics.Rect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.match.MatchGroup
import com.homebar.match.MatchPolicy
import com.homebar.theme.HomeBarTheme
import com.homebar.ui.rememberFoldBounds
import com.homebar.units.DisplayUnit
import com.homebar.units.MeasureFormatter
import kotlinx.coroutines.delay
import java.time.Instant
import kotlin.math.roundToInt

/**
 * How long a focus request waits (REC-073). Compose sends accessibility changes in batches, and TalkBack
 * ignores focus moving to something it has not been told about yet.
 */
internal const val SCREEN_READER_FOCUS_DELAY_MILLIS = 250L

/**
 * The open recipe, drawn from the catalog's state. Stateless.
 *
 * The bar carries no title: the drink's name is the first thing in the content, as it is on iOS, so
 * repeating it in the bar would have a screen reader announce it twice. It carries a back arrow only
 * when the recipe fills the window; beside the list there is nothing to go back to.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeDetail(
  state: CatalogScreen.State.Loaded,
  modifier: Modifier = Modifier,
  /** The fold that splits columns, in window pixels. A test passes one; no device in it has a hinge. */
  fold: Rect? = rememberFoldBounds(),
  /** The recipe to draw: the pane leaving after back still draws the one the state has dropped. */
  open: OpenRecipe = requireNotNull(state.openRecipe),
  showsBack: Boolean = true,
  /** Where the recipe is scrolled to, held by the caller so that each recipe starts at its top. */
  scrollState: ScrollState = rememberScrollState(),
  onFavorite: () -> Unit = { state.eventSink(CatalogScreen.Event.FavoriteTapped(open.recipe.id)) },
) {
  val isFavorite = open.recipe.id in state.favorites
  Scaffold(
    modifier = modifier,
    topBar = {
      TopAppBar(
        title = {},
        navigationIcon = {
          if (showsBack) {
            IconButton(onClick = { state.eventSink(CatalogScreen.Event.Deselect) }) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.recipe_detail_back),
              )
            }
          }
        },
        actions = {
          FavoriteButton(
            isFavorite = isFavorite,
            label = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
            onClick = onFavorite,
          )
        },
      )
    },
  ) { padding ->
    RecipeDetailContent(
      open.recipe,
      state.ingredientNames,
      open.owned,
      open.group,
      state.unit,
      open.showsUnitControl,
      open.quantity,
      open.showsQuantityControl,
      open.canDecrease,
      open.canIncrease,
      onDecrease = { state.eventSink(CatalogScreen.Event.QuantityDecreased) },
      onIncrease = { state.eventSink(CatalogScreen.Event.QuantityIncreased) },
      onUnit = { state.eventSink(CatalogScreen.Event.UnitChosen(it)) },
      onSource = { state.eventSink(CatalogScreen.Event.SourceTapped) },
      takesFocus = state.focusRequest == open.recipe.id,
      onFocusTaken = { state.eventSink(CatalogScreen.Event.FocusTaken) },
      scrollState,
      fold,
      Modifier.padding(padding),
    )
  }
}

/**
 * TalkBack reads: the name (a heading) with its descriptor, the match status line if present
 * (REC-033), an "Ingredients" heading, the unit control, the quantity control (REC-047: "Quantity",
 * then each button with the current value), each ingredient as one element for that many drinks
 * ("2 ounces Gin, In your bar"), then, if there are steps, a "Steps" heading and each step as one element ("Step 1.
 * ..."). The visible numeral is folded into the step's label rather than read separately. Last is
 * the source, if the recipe has one: one element ("Source, HomeBar") with no symbol read aloud,
 * which opens the source's address if it has one (REC-056 to REC-058).
 * On a wide area (REC-051 to REC-055) the ingredients and the steps are side by side, split at a
 * hinge where there is one; the whole ingredients column is read before the steps.
 * Nothing here fixes a height, so text wraps at any font scale.
 */
@Composable
private fun RecipeDetailContent(
  recipe: Recipe,
  ingredientNames: Map<String, String>,
  /** `null` while the pantry is unread: every line then renders with no ownership at all. */
  owned: Set<String>?,
  group: MatchGroup?,
  unit: DisplayUnit,
  showsUnitControl: Boolean,
  quantity: Int,
  showsQuantityControl: Boolean,
  canDecrease: Boolean,
  canIncrease: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
  onUnit: (DisplayUnit) -> Unit,
  onSource: () -> Unit,
  /** A newly selected recipe's name takes focus, once. */
  takesFocus: Boolean,
  onFocusTaken: () -> Unit,
  scrollState: ScrollState,
  fold: Rect?,
  modifier: Modifier = Modifier,
) {
  val ingredients: @Composable () -> Unit = {
    Section(title = stringResource(R.string.recipe_detail_ingredients)) {
      // Left out altogether when empty, so it adds no spacing.
      if (showsUnitControl || showsQuantityControl) {
        RecipeDetailControlsRow(
          showsUnitControl,
          unit,
          onUnit,
          showsQuantityControl,
          quantity,
          canDecrease,
          canIncrease,
          onDecrease,
          onIncrease,
        )
      }
      val base = MeasureFormatter.base(recipe.ingredients)
      recipe.ingredients.forEach {
        IngredientLine(
          text = it.displayText(ingredientNames, unit, base, quantity),
          spoken = it.spokenText(ingredientNames, unit, base, quantity),
          isOwned = owned?.contains(it.ingredientId),
          isOptional = MatchPolicy.isOptional(it),
        )
      }
    }
  }
  // A build-in-glass drink has no steps: the header is omitted with the body, so the screen
  // never shows a title over nothing.
  val steps: @Composable () -> Unit = {
    if (recipe.steps.isNotEmpty()) {
      Section(title = stringResource(R.string.recipe_detail_steps)) {
        recipe.steps.forEachIndexed { index, step -> StepRow(number = index + 1, text = step) }
      }
    }
  }

  val nameFocus = remember { FocusRequester() }
  val context = LocalContext.current
  LaunchedEffect(recipe.id, takesFocus) {
    if (takesFocus) {
      delay(SCREEN_READER_FOCUS_DELAY_MILLIS)
      if (context.isScreenReaderOn()) nameFocus.requestFocus()
      // Taken either way, so that no request is left waiting for a screen reader to be turned on.
      onFocusTaken()
    }
  }

  val density = LocalDensity.current
  // Where the area starts in the window, to place the fold within the content.
  var originX by remember { mutableIntStateOf(0) }
  BoxWithConstraints(
    modifier = modifier.fillMaxWidth().onGloballyPositioned { originX = it.positionInWindow().x.roundToInt() },
  ) {
    val padding = 16.dp
    val contentLeft = originX + with(density) { padding.roundToPx() }
    val layout =
      recipeDetailLayout(
        areaWidthDp = maxWidth.value,
        foldMinXDp = fold?.let { with(density) { (it.left - contentLeft).toDp().value } },
        foldMaxXDp = fold?.let { with(density) { (it.right - contentLeft).toDp().value } },
        hasSteps = recipe.steps.isNotEmpty(),
        paddingDp = padding.value,
      )
    // At a hinge the lines above and below the columns stop at the leading one (REC-054; why: 014 A29).
    val outsideColumns =
      if (layout is RecipeDetailLayout.Split && layout.atHinge) Modifier.widthIn(max = layout.leading.dp) else Modifier
    Column(
      modifier = Modifier.fillMaxWidth().verticalScroll(scrollState).padding(padding),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      Column(modifier = outsideColumns, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = recipe.name,
          style = MaterialTheme.typography.headlineLarge,
          fontWeight = FontWeight.Bold,
          modifier =
          Modifier
            .focusRequester(nameFocus)
            .focusProperties { canFocus = context.isScreenReaderOn() }
            .focusable()
            .semantics { heading() },
        )
        Text(
          text = recipe.descriptor,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (group != null) {
        Text(
          text = statusText(group),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          modifier = outsideColumns,
        )
      }

      when (layout) {
        RecipeDetailLayout.Single -> {
          ingredients()
          steps()
        }

        // Each column is read through before the other, never across by visual row (REC-055).
        is RecipeDetailLayout.Split ->
          Row(Modifier.fillMaxWidth()) {
            Column(Modifier.width(layout.leading.dp).semantics { isTraversalGroup = true }) { ingredients() }
            Spacer(Modifier.width(layout.gutter.dp))
            Column(Modifier.width(layout.trailing.dp).semantics { isTraversalGroup = true }) { steps() }
          }
      }

      recipe.source?.let { source ->
        SourceLine(source, onTap = onSource, modifier = outsideColumns)
      }
    }
  }
}

/**
 * Where the recipe comes from: shown with its punctuation, read without it. A source with an
 * address makes the whole line a link. Compose has no link role for an element, so TalkBack is
 * told what a double tap does instead (REC-058).
 */
@Composable
private fun SourceLine(source: RecipeSource, onTap: () -> Unit, modifier: Modifier = Modifier) {
  val label = stringResource(R.string.recipe_detail_source_label)
  val spoken = source.spokenText(label)
  val linked = source.url != null
  val link =
    if (linked) {
      Modifier
        .clickable(onClickLabel = stringResource(R.string.recipe_detail_source_open_link), onClick = onTap)
        .heightIn(min = 48.dp)
        .wrapContentHeight()
    } else {
      Modifier
    }
  Text(
    text = source.displayText(label),
    style = MaterialTheme.typography.bodySmall,
    color = if (linked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    textDecoration = if (linked) TextDecoration.Underline else null,
    modifier = modifier.then(link).semantics { contentDescription = spoken },
  )
}

/** The unit for every recipe, offered where a recipe has volumes to show in it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UnitControl(selected: DisplayUnit, onSelect: (DisplayUnit) -> Unit) {
  val name = stringResource(R.string.unit_control_label)
  SingleChoiceSegmentedButtonRow(Modifier.semantics { contentDescription = name }) {
    DisplayUnit.entries.forEachIndexed { index, unit ->
      val (label, spoken) =
        when (unit) {
          DisplayUnit.ML -> R.string.unit_ml to R.string.unit_ml_spoken
          DisplayUnit.OZ -> R.string.unit_oz to R.string.unit_oz_spoken
          DisplayUnit.PARTS -> R.string.unit_parts to R.string.unit_parts_spoken
        }
      val description = stringResource(spoken)
      SegmentedButton(
        selected = unit == selected,
        onClick = { onSelect(unit) },
        shape = SegmentedButtonDefaults.itemShape(index, DisplayUnit.entries.size),
        modifier = Modifier.semantics { contentDescription = description },
      ) {
        // The button speaks the whole word; the abbreviation is only drawn.
        Text(text = stringResource(label), modifier = Modifier.clearAndSetSemantics {})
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
 * One ingredient line, showing [text] and read as [spoken]. An optional line is labelled whatever
 * the pantry state (REC-034). While [isOwned] is `null` (the pantry has not been read)
 * there is no checkmark and nothing is said about ownership.
 */
@Composable
private fun IngredientLine(text: String, spoken: String, isOwned: Boolean?, isOptional: Boolean) {
  // The optional label comes from the catalog, so it shows whether or not the pantry has been read.
  // Ownership is marked and spoken only once it has.
  val optionalLabel = stringResource(R.string.match_optional_line)
  val ownershipLabel =
    isOwned?.let {
      stringResource(if (it) R.string.match_line_owned else R.string.match_line_not_owned)
    }
  val description =
    listOfNotNull(spoken, optionalLabel.takeIf { isOptional }, ownershipLabel).joinToString(", ")
  Row(
    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (isOwned != null) {
      Icon(
        imageVector =
        if (isOwned) Icons.Filled.CheckCircle else ImageVector.vectorResource(R.drawable.ic_circle_outline),
        contentDescription = null,
        tint = if (isOwned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
    if (isOptional) {
      Text(
        text = stringResource(R.string.match_optional_line_shown),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
  source = RecipeSource("HomeBar", null, null),
  ingredients = listOf(
    RecipeIngredientLine("tequila", 240, LineUnit.ML, null),
    RecipeIngredientLine("lime", null, null, "wheel", optional = true),
  ),
  steps = steps,
  updatedAt = Instant.EPOCH,
  deletedAt = null,
  ownerId = null,
)

private fun previewState(recipe: Recipe, owned: Set<String>?, group: MatchGroup?) = CatalogScreen.State.Loaded(
  recipes = listOf(recipe),
  ingredientNames = previewNames,
  selectedRecipeId = recipe.id,
  match = null,
  pantryNotice = false,
  emptyPantry = false,
  openRecipe = OpenRecipe(recipe, owned, group),
  eventSink = {},
)

@Preview(showBackground = true)
@Composable
private fun WithStepsPreview() {
  HomeBarTheme {
    val recipe = previewRecipe(listOf("Shake with ice.", "Strain into a salted glass."))
    RecipeDetail(previewState(recipe, owned = setOf("tequila"), group = MatchGroup.ONE_AWAY))
  }
}

@Preview(showBackground = true)
@Composable
private fun BuildInGlassPreview() {
  HomeBarTheme { RecipeDetail(previewState(previewRecipe(emptyList()), owned = null, group = null)) }
}
