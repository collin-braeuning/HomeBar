package com.homebar.catalog

import android.graphics.Rect
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.drawing.STEP_SCALLOP
import com.homebar.match.MatchGroup
import com.homebar.match.MatchPolicy
import com.homebar.theme.ACCESSIBILITY_FONT_SCALE
import com.homebar.theme.BrandStyle
import com.homebar.theme.DarkNeutral
import com.homebar.theme.HeaderBeside
import com.homebar.theme.HeaderOnePane
import com.homebar.theme.HeaderShared
import com.homebar.theme.HeaderWide
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.RecipeControlSize
import com.homebar.theme.RecipeHeadingStyle
import com.homebar.theme.RecipeLineStyle
import com.homebar.theme.RecipeRowSize
import com.homebar.theme.SourceStyle
import com.homebar.theme.StepNumberStyle
import com.homebar.theme.StepStyle
import com.homebar.theme.UnitStyle
import com.homebar.theme.rgb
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
  val neutral = LocalNeutralColors.current
  val drink = shadesOf(open.recipe.look)
  val header = rgb(drink.header)
  val scrolled by remember(scrollState) { derivedStateOf { scrollState.value > 0 } }
  CompositionLocalProvider(LocalContentColor provides neutral.ink) {
    BoxWithConstraints(modifier.background(neutral.page).semantics { isTraversalGroup = true }) {
      val density = LocalDensity.current
      // Where the area starts in the window, to place the fold within the content.
      var originX by remember { mutableIntStateOf(0) }
      val padding = 16.dp
      val contentLeft = originX + with(density) { padding.roundToPx() }
      val layout =
        recipeDetailLayout(
          areaWidthDp = maxWidth.value,
          foldMinXDp = fold?.let { with(density) { (it.left - contentLeft).toDp().value } },
          foldMaxXDp = fold?.let { with(density) { (it.right - contentLeft).toDp().value } },
          hasSteps = open.recipe.steps.isNotEmpty(),
          paddingDp = padding.value,
        )
      // At a hinge the header ends where the leading column does, and so does what is below the columns.
      val leading = (layout as? RecipeDetailLayout.Split)?.takeIf { it.atHinge }?.leading?.dp
      val headerSize =
        when {
          showsBack -> HeaderOnePane
          (leading ?: maxWidth) >= HeaderShared.WideFrom -> HeaderWide
          else -> HeaderBeside
        }
      val margin = if (showsBack) 0.dp else HeaderShared.PanelMargin
      val headerWidth = leading?.let { it + padding } ?: (maxWidth - margin)

      RecipeDetailContent(
        open.recipe,
        state.ingredientNames,
        state.alwaysOwnedIds,
        open.owned,
        drink,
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
        scrollState,
        layout,
        Modifier.onGloballyPositioned { originX = it.positionInWindow().x.roundToInt() },
      ) {
        RecipeHeader(
          open.recipe,
          open.group?.let { statusText(it) },
          drink,
          headerSize,
          besideList = !showsBack,
          width = headerWidth,
          modifier = Modifier.padding(top = margin),
          nameModifier =
          rememberNameModifier(
            open.recipe.id,
            takesFocus = state.focusRequest == open.recipe.id,
            onFocusTaken = { state.eventSink(CatalogScreen.Event.FocusTaken) },
          ),
        )
      }

      // Read before the recipe, as a bar is, though it is drawn over it (REC-083).
      val first =
        Modifier.semantics {
          isTraversalGroup = true
          traversalIndex = -1f
        }
      val heart: @Composable (Modifier) -> Unit = {
        FavoriteButton(
          isFavorite = isFavorite,
          label = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
          outline = rgb(drink.text),
          filled = rgb(drink.strong),
          onClick = onFavorite,
          modifier = it,
        )
      }
      if (showsBack) {
        // Clear at rest, and the header's color once something passes beneath it.
        Row(
          modifier =
          first
            .fillMaxWidth()
            .background(if (scrolled) header else Color.Transparent)
            .height(HeaderShared.BarHeight)
            .padding(horizontal = HeaderShared.BarInset),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = { state.eventSink(CatalogScreen.Event.Deselect) }) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(R.string.recipe_detail_back),
              tint = rgb(drink.text),
            )
          }
          heart(Modifier)
        }
      } else {
        Box(first.width(headerWidth), contentAlignment = Alignment.TopEnd) {
          val inset = headerSize.heartInset
          heart(
            Modifier
              .padding(top = margin + inset, end = inset)
              .background(if (scrolled) header else Color.Transparent, CircleShape),
          )
        }
      }
    }
  }
}

/** The drink's shades for the current appearance. */
@Composable
private fun shadesOf(look: Look): ShadeAppearance =
  if (LocalNeutralColors.current == DarkNeutral) look.shades.dark else look.shades.light

/**
 * The header's color behind the status bar, for a recipe that fills the window (021). The root keeps
 * its content below the status bar, so this draws above its own bounds; it goes on a node that nothing
 * between it and the window clips.
 */
@Composable
internal fun Modifier.behindStatusBar(look: Look?): Modifier {
  if (look == null) return this
  val color = rgb(shadesOf(look).header)
  val height = WindowInsets.safeDrawing.getTop(LocalDensity.current).toFloat()
  return drawBehind { drawRect(color, Offset(0f, -height), Size(size.width, height)) }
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
  alwaysOwnedIds: Set<String>,
  /** `null` while the pantry is unread: every line then renders with no ownership at all. */
  owned: Set<String>?,
  drink: ShadeAppearance,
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
  scrollState: ScrollState,
  layout: RecipeDetailLayout,
  modifier: Modifier = Modifier,
  header: @Composable () -> Unit,
) {
  val ingredients: @Composable () -> Unit = {
    Section(title = stringResource(R.string.recipe_detail_ingredients)) {
      // Left out altogether when empty, so it adds no spacing.
      if (showsUnitControl || showsQuantityControl) {
        RecipeDetailControlsRow(
          drink,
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
      val measures = recipe.ingredients.map { MeasureFormatter.text(it, unit, base, quantity) }
      val measureWidth = widestMeasure(measures.filterNotNull())
      Column(verticalArrangement = Arrangement.spacedBy(RecipeRowSize.Gap)) {
        recipe.ingredients.zip(measures).forEach { (it, measure) ->
          IngredientLine(
            text = it.displayText(ingredientNames, unit, base, quantity),
            measure = measure,
            measureWidth = measureWidth,
            spoken = it.spokenText(ingredientNames, unit, base, quantity),
            isOwned = owned?.let { ids -> MatchPolicy.isSettled(it, ids, alwaysOwnedIds) },
            isOptional = MatchPolicy.isOptional(it),
            brands = it.choices.mapNotNull { choice -> choice.brand },
            drink = drink,
          )
        }
      }
    }
  }
  // A build-in-glass drink has no steps: the header is omitted with the body, so the screen
  // never shows a title over nothing.
  val steps: @Composable () -> Unit = {
    if (recipe.steps.isNotEmpty()) {
      Section(title = stringResource(R.string.recipe_detail_steps)) {
        Column(verticalArrangement = Arrangement.spacedBy(RecipeControlSize.StepRows)) {
          recipe.steps.forEachIndexed { index, step -> StepRow(number = index + 1, text = step, drink = drink) }
        }
      }
    }
  }

  val outsideColumns =
    if (layout is RecipeDetailLayout.Split && layout.atHinge) Modifier.widthIn(max = layout.leading.dp) else Modifier
  // Beside the side rail nothing else keeps the last line clear of the system's bottom bar.
  val bottomInset = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
  Column(modifier = modifier.fillMaxWidth().verticalScroll(scrollState).then(bottomInset)) {
    header()
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(RecipeControlSize.Sections),
    ) {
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

/** The name's heading and focus: a newly selected recipe's name takes focus, once (REC-032, REC-073). */
@Composable
private fun rememberNameModifier(recipeId: String, takesFocus: Boolean, onFocusTaken: () -> Unit): Modifier {
  val nameFocus = remember { FocusRequester() }
  val context = LocalContext.current
  LaunchedEffect(recipeId, takesFocus) {
    if (takesFocus) {
      delay(SCREEN_READER_FOCUS_DELAY_MILLIS)
      if (context.isScreenReaderOn()) nameFocus.requestFocus()
      // Taken either way, so that no request is left waiting for a screen reader to be turned on.
      onFocusTaken()
    }
  }
  return Modifier
    .focusRequester(nameFocus)
    .focusProperties { canFocus = context.isScreenReaderOn() }
    .focusable()
    .semantics { heading() }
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
    style = SourceStyle,
    color = LocalNeutralColors.current.quietInk,
    textDecoration = if (linked) TextDecoration.Underline else null,
    modifier = modifier.then(link).semantics { contentDescription = spoken },
  )
}

/**
 * The unit for every recipe, offered where a recipe has volumes to show in it. Each segment is as wide
 * as its label needs, so that the quantity fits beside them on a phone; at an accessibility text size
 * they share the full width. They are one group of radio buttons, as a segmented button row is.
 */
@Composable
internal fun UnitControl(drink: ShadeAppearance, selected: DisplayUnit, onSelect: (DisplayUnit) -> Unit) {
  val name = stringResource(R.string.unit_control_label)
  val neutral = LocalNeutralColors.current
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  Row(
    modifier =
    Modifier
      .then(if (largeText) Modifier.fillMaxWidth() else Modifier)
      .height(IntrinsicSize.Min)
      .selectableGroup()
      .semantics { contentDescription = name },
    horizontalArrangement = Arrangement.spacedBy(RecipeControlSize.SegmentGap),
  ) {
    DisplayUnit.entries.forEachIndexed { index, unit ->
      val (label, spoken) =
        when (unit) {
          DisplayUnit.ML -> R.string.unit_ml to R.string.unit_ml_spoken
          DisplayUnit.OZ -> R.string.unit_oz to R.string.unit_oz_spoken
          DisplayUnit.PARTS -> R.string.unit_parts to R.string.unit_parts_spoken
        }
      val description = stringResource(spoken)
      val isSelected = unit == selected
      val outer = RecipeControlSize.SegmentOuterCorner
      val inner = RecipeControlSize.SegmentInnerCorner
      Surface(
        selected = isSelected,
        onClick = { onSelect(unit) },
        shape =
        when {
          index == 0 -> RoundedCornerShape(outer, inner, inner, outer)
          index == DisplayUnit.entries.lastIndex -> RoundedCornerShape(inner, outer, outer, inner)
          else -> RoundedCornerShape(inner)
        },
        color = rgb(if (isSelected) drink.strong else drink.card),
        contentColor = if (isSelected) neutral.onInk else rgb(drink.text),
        modifier =
        Modifier
          .then(if (largeText) Modifier.weight(1f) else Modifier)
          .fillMaxHeight()
          .sizeIn(minWidth = RecipeControlSize.SegmentMinWidth, minHeight = RecipeControlSize.Target)
          .semantics {
            role = Role.RadioButton
            contentDescription = description
          },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = RecipeControlSize.SegmentInset),
          horizontalArrangement =
          Arrangement.spacedBy(RecipeControlSize.CheckGap, Alignment.CenterHorizontally),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (isSelected) {
            Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(RecipeControlSize.Check))
          }
          // The button speaks the whole word; the abbreviation is only drawn.
          Text(
            text = stringResource(label),
            style = UnitStyle,
            fontWeight = if (isSelected) FontWeight.Bold else null,
            modifier = Modifier.clearAndSetSemantics {},
          )
        }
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

/** The width of the widest of [measures] as a row draws them, so that every name starts at one place (REC-084). */
@Composable
private fun widestMeasure(measures: List<String>): Dp {
  val measurer = rememberTextMeasurer()
  val style = RecipeLineStyle.copy(fontWeight = FontWeight.Bold)
  val density = LocalDensity.current
  return remember(measures, measurer, style, density) {
    with(density) { (measures.maxOfOrNull { measurer.measure(it, style).size.width } ?: 0).toDp() }
  }
}

/**
 * One ingredient line in its row (REC-084), showing [text], which starts with its [measure], and read
 * as [spoken]. An optional line is labelled whatever the pantry state (REC-034), and the [brands] its
 * choices name are suggested under its text (REC-089). While [isOwned] is
 * `null` (the pantry has not been read) there is no mark and nothing is said about ownership.
 */
@Composable
private fun IngredientLine(
  text: String,
  measure: String?,
  /** The width of the recipe's widest measure, which every row's measure takes. */
  measureWidth: Dp,
  spoken: String,
  isOwned: Boolean?,
  isOptional: Boolean,
  brands: List<String>,
  drink: ShadeAppearance,
) {
  // The optional label comes from the catalog, so it shows whether or not the pantry has been read.
  // Ownership is marked and spoken only once it has.
  val optionalLabel = stringResource(R.string.match_optional_line)
  val ownershipLabel =
    isOwned?.let {
      stringResource(if (it) R.string.match_line_owned else R.string.match_line_not_owned)
    }
  val suggested =
    brands.takeIf { it.isNotEmpty() }?.let {
      stringResource(R.string.recipe_line_brand, MeasureFormatter.choiceText(it))
    }
  val description =
    listOfNotNull(spoken, suggested, optionalLabel.takeIf { isOptional }, ownershipLabel).joinToString(", ")
  val neutral = LocalNeutralColors.current
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  val amount = measure?.takeIf { text.startsWith(it) }
  val rest = if (amount == null) text else text.removePrefix(amount).trim()
  val optional = stringResource(R.string.match_optional_line_shown)
  val measureText: @Composable (Modifier) -> Unit = {
    if (amount != null) {
      Text(text = amount, style = RecipeLineStyle, fontWeight = FontWeight.Bold, softWrap = false, modifier = it)
    }
  }
  val words: @Composable () -> Unit = {
    Text(text = rest, style = RecipeLineStyle)
    if (isOptional) Text(text = optional, style = StepStyle, color = neutral.quietInk)
  }
  val brandText: @Composable () -> Unit = {
    if (suggested != null) Text(text = suggested, style = BrandStyle, color = neutral.quietInk)
  }
  Row(
    modifier =
    Modifier
      .fillMaxWidth()
      // The whole row is the element, so TalkBack outlines all of it.
      .clearAndSetSemantics { contentDescription = description }
      .background(rgb(if (isOwned == true) drink.header else drink.card), RoundedCornerShape(RecipeRowSize.Corner))
      .heightIn(min = RecipeRowSize.MinHeight)
      .padding(start = RecipeRowSize.Start, end = RecipeRowSize.End)
      .padding(vertical = RecipeRowSize.Vertical),
    horizontalArrangement = Arrangement.spacedBy(RecipeRowSize.PartGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (largeText) {
      Column(Modifier.weight(1f)) {
        measureText(Modifier)
        words()
        brandText()
      }
    } else {
      // The measure has its column, and the name wraps inside the rest of the row.
      Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(RecipeRowSize.PartGap)) {
        if (amount != null) measureText(Modifier.width(measureWidth))
        Column(Modifier.weight(1f)) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(RecipeRowSize.PartGap)) { words() }
          brandText()
        }
      }
    }
    if (isOwned != null) {
      Icon(
        imageVector =
        if (isOwned) Icons.Filled.CheckCircle else ImageVector.vectorResource(R.drawable.ic_circle_outline),
        contentDescription = null,
        tint = if (isOwned) rgb(drink.strong) else neutral.ring,
        modifier = Modifier.testTag(if (isOwned) OWNED_MARK_TAG else NOT_OWNED_MARK_TAG),
      )
    }
  }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(text = title, style = RecipeHeadingStyle, modifier = Modifier.semantics { heading() })
    content()
  }
}

/** A step behind its number on a small scalloped shape; at an accessibility text size, under it. */
@Composable
private fun StepRow(number: Int, text: String, drink: ShadeAppearance) {
  val label = stringResource(R.string.recipe_detail_step_description, number, text)
  val largeText = LocalDensity.current.fontScale >= ACCESSIBILITY_FONT_SCALE
  val scallop = remember { PathParser().parsePathString(STEP_SCALLOP).toPath() }
  val fill = rgb(drink.header)
  val numeral: @Composable () -> Unit = {
    Box(
      // The shape grows with the text, so it stays behind its numeral.
      Modifier.size(RecipeControlSize.StepShape * LocalDensity.current.fontScale.coerceAtLeast(1f)).drawBehind {
        scale(size.minDimension / SCALLOP_BOX, pivot = Offset.Zero) { drawPath(scallop, fill) }
      },
      contentAlignment = Alignment.Center,
    ) {
      // The step reads as one, so its numeral is only drawn.
      Text("$number", style = StepNumberStyle, color = rgb(drink.text), modifier = Modifier.clearAndSetSemantics {})
    }
  }
  val words: @Composable (Modifier) -> Unit = {
    Text(text = text, style = StepStyle, modifier = it.padding(top = RecipeControlSize.StepTextTop))
  }
  val merged = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = label }
  if (largeText) {
    Column(merged) {
      numeral()
      words(Modifier)
    }
  } else {
    Row(merged, horizontalArrangement = Arrangement.spacedBy(RecipeControlSize.StepGap)) {
      numeral()
      words(Modifier.weight(1f))
    }
  }
}

private const val SCALLOP_BOX = 100f
internal const val OWNED_MARK_TAG = "row-mark-owned"
internal const val NOT_OWNED_MARK_TAG = "row-mark-empty"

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
