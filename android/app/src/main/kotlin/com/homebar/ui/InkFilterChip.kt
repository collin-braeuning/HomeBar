package com.homebar.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.homebar.R
import com.homebar.theme.HomeBarTheme
import com.homebar.theme.LocalNeutralColors

/**
 * A filter chip that is filled with ink and checked when it is on, so the state is not told by color
 * alone. Off, it is Material's outlined chip, or with [tonal] a filled one with no border.
 */
@Composable
internal fun InkFilterChip(
  selected: Boolean,
  onClick: () -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  tonal: Boolean = false,
  shape: Shape = FilterChipDefaults.shape,
  enabled: Boolean = true,
) {
  val scheme = MaterialTheme.colorScheme
  val filled =
    FilterChipDefaults.filterChipColors(
      // Off, the label is ink as the design draws it, not Material's quiet ink.
      labelColor = scheme.onSurface,
      selectedContainerColor = scheme.primary,
      selectedLabelColor = scheme.onPrimary,
      selectedLeadingIconColor = scheme.onPrimary,
    )
  FilterChip(
    selected = selected,
    onClick = onClick,
    enabled = enabled,
    shape = shape,
    label = { Text(label) },
    modifier = modifier,
    leadingIcon =
    if (selected) {
      { Icon(Icons.Filled.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
    } else {
      null
    },
    colors =
    if (tonal) {
      filled.copy(containerColor = scheme.secondaryContainer, labelColor = scheme.onSecondaryContainer)
    } else {
      filled
    },
    border =
    if (tonal) {
      null
    } else {
      FilterChipDefaults.filterChipBorder(
        enabled = enabled,
        selected = selected,
        borderColor = LocalNeutralColors.current.chipOutline,
      )
    },
  )
}

@Composable
private fun InkFilterChipStates() {
  Surface {
    Row {
      listOf(false, true).forEach { selected ->
        InkFilterChip(selected, {}, stringResource(R.string.ingredient_owned_only_label))
        InkFilterChip(selected, {}, stringResource(R.string.ingredient_owned_only_label), tonal = true)
      }
    }
  }
}

@Preview
@Composable
private fun InkFilterChipLightPreview() {
  HomeBarTheme(darkTheme = false) { InkFilterChipStates() }
}

@Preview
@Composable
private fun InkFilterChipDarkPreview() {
  HomeBarTheme(darkTheme = true) { InkFilterChipStates() }
}
