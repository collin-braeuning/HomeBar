package com.homebar.catalog

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.homebar.R

/** A heart, filled for a favorite. [label] says what tapping it does; the state is spoken too. */
@Composable
internal fun FavoriteButton(isFavorite: Boolean, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val state = stringResource(if (isFavorite) R.string.favorite_state_on else R.string.favorite_state_off)
  IconButton(onClick = onClick, modifier = modifier.size(48.dp).semantics { stateDescription = state }) {
    Icon(
      imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
      contentDescription = label,
      tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
