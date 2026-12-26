package com.homebar.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import com.homebar.R
import com.homebar.units.DisplayUnit

/**
 * What changes how the ingredient lines read: the unit, then the quantity, on one line where both fit
 * and wrapped where they do not (014 `detail-layout.md`, "The controls row").
 */
@Composable
internal fun RecipeDetailControlsRow(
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
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    itemVerticalAlignment = Alignment.CenterVertically,
  ) {
    if (showsUnitControl) UnitControl(unit, onUnit)
    if (showsQuantityControl) QuantityControl(quantity, canDecrease, canIncrease, onDecrease, onIncrease)
  }
}

/**
 * Minus, the number of drinks, plus. TalkBack reads the group as "Quantity" and each button with the
 * current value ("Increase quantity, 3 drinks"); the number is not a stop of its own.
 */
@Composable
private fun QuantityControl(
  quantity: Int,
  canDecrease: Boolean,
  canIncrease: Boolean,
  onDecrease: () -> Unit,
  onIncrease: () -> Unit,
) {
  val name = stringResource(R.string.quantity_control_label)
  // ASCII digits, never a locale's (014 `copy.md`).
  val value =
    if (quantity == 1) {
      stringResource(R.string.quantity_value_one)
    } else {
      stringResource(R.string.quantity_value_many, quantity.toString())
    }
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
      modifier = Modifier.semantics { stateDescription = value },
    ) {
      Icon(
        imageVector = ImageVector.vectorResource(R.drawable.ic_remove),
        contentDescription = stringResource(R.string.quantity_decrease),
      )
    }
    Text(
      text = quantity.toString(),
      style = MaterialTheme.typography.titleMedium,
      modifier = Modifier.clearAndSetSemantics {},
    )
    IconButton(
      onClick = onIncrease,
      enabled = canIncrease,
      modifier = Modifier.semantics { stateDescription = value },
    ) {
      Icon(imageVector = Icons.Filled.Add, contentDescription = stringResource(R.string.quantity_increase))
    }
  }
}
