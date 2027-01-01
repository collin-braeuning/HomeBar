package com.homebar.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.homebar.R

/**
 * "Showing n of m", with the one action that turns every narrowing off. Announced whenever the count
 * changes while it shows (PAN-033, REC-094).
 */
@Composable
internal fun NarrowingLine(text: String, onClear: () -> Unit, modifier: Modifier = Modifier) {
  Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodySmall,
      modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
    )
    TextButton(onClick = onClear) { Text(stringResource(R.string.ingredient_clear_filters)) }
  }
}
