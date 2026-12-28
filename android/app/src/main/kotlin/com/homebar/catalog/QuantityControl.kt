package com.homebar.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.homebar.R
import com.homebar.theme.QuantityStyle
import com.homebar.theme.RecipeControlSize
import com.homebar.theme.rgb
import com.homebar.units.DisplayUnit

/**
 * What changes how the ingredient lines read: the unit, then the quantity, on one line where both fit
 * and wrapped where they do not (REC-049, REC-050).
 */
@Composable
internal fun RecipeDetailControlsRow(
  drink: ShadeAppearance,
  showsUnitControl: Boolean,
  unit: DisplayUnit,
  onUnit: (DisplayUnit) -> Unit,
  showsQuantityControl: Boolean,
  quantity: Int,
  canDecrease: Boolean,
  canIncrease: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  FlowRow(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = EndsApart,
    verticalArrangement = Arrangement.spacedBy(RecipeControlSize.Gap),
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    if (showsUnitControl) UnitControl(drink, unit, onUnit)
    if (showsQuantityControl) QuantityControl(drink, quantity, canDecrease, canIncrease, onDecrease, onIncrease)
  }
}

/** The unit at the leading edge and the quantity at the trailing one, never closer than the gap. */
private object EndsApart : Arrangement.Horizontal {
  override val spacing = RecipeControlSize.Gap

  override fun Density.arrange(
    totalSize: Int,
    sizes: IntArray,
    layoutDirection: LayoutDirection,
    outPositions: IntArray,
  ) {
    with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
  }
}

/**
 * Minus, the number of drinks, plus. TalkBack reads the group as "Quantity" and each button with the
 * current value ("Increase quantity, 3 drinks"); the number is not a stop of its own.
 */
@Composable
private fun QuantityControl(
  drink: ShadeAppearance,
  quantity: Int,
  canDecrease: Boolean,
  canIncrease: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  val name = stringResource(R.string.quantity_control_label)
  // ASCII digits, never a locale's (REC-047).
  val value =
    if (quantity == 1) {
      stringResource(R.string.quantity_value_one)
    } else {
      stringResource(R.string.quantity_value_many, quantity.toString())
    }
  val colors =
    IconButtonDefaults.iconButtonColors(
      containerColor = rgb(drink.header),
      contentColor = rgb(drink.text),
      disabledContainerColor = rgb(drink.card),
      disabledContentColor = rgb(drink.text).copy(alpha = DISABLED_ALPHA),
    )
  Row(
    modifier =
    Modifier.semantics {
      contentDescription = name
      stateDescription = value
      isTraversalGroup = true
    },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onDecrease,
      enabled = canDecrease,
      colors = colors,
      modifier = Modifier.size(RecipeControlSize.Target).semantics { stateDescription = value },
    ) {
      Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_remove),
        contentDescription = stringResource(R.string.quantity_decrease),
      )
    }
    Text(
      text = quantity.toString(),
      style = QuantityStyle,
      textAlign = TextAlign.Center,
      modifier = Modifier.widthIn(min = RecipeControlSize.CountWidth).clearAndSetSemantics {},
    )
    IconButton(
      onClick = onIncrease,
      enabled = canIncrease,
      colors = colors,
      modifier = Modifier.size(RecipeControlSize.Target).semantics { stateDescription = value },
    ) {
      Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.quantity_increase))
    }
  }
}

/** Material's strength for a control that can't be used. */
private const val DISABLED_ALPHA = 0.38f
