package com.homebar.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.homebar.R
import com.homebar.theme.LocalNeutralColors
import com.homebar.theme.SearchFieldHeight

/** The disabled search field is the field color at half strength, as the loading drawing has it. */
private const val DISABLED_FIELD_ALPHA = 0.5f

/**
 * A pill filled with the field color, with no outline or underline. While it has any text, spaces
 * included, an X empties it and nothing else; the field keeps focus (PAN-070).
 */
@Composable
internal fun SearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val fill = LocalNeutralColors.current.field
  val ink = MaterialTheme.colorScheme.onSurface
  TextField(
    value = query,
    onValueChange = onQueryChange,
    modifier = modifier.fillMaxWidth().heightIn(min = SearchFieldHeight),
    enabled = enabled,
    placeholder = { Text(placeholder) },
    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
    trailingIcon =
    if (query.isEmpty()) {
      null
    } else {
      {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.ingredient_search_clear))
        }
      }
    },
    singleLine = true,
    shape = CircleShape,
    colors =
    TextFieldDefaults.colors(
      focusedContainerColor = fill,
      unfocusedContainerColor = fill,
      disabledContainerColor = fill.copy(alpha = DISABLED_FIELD_ALPHA),
      focusedLeadingIconColor = ink,
      unfocusedLeadingIconColor = ink,
      focusedTrailingIconColor = ink,
      unfocusedTrailingIconColor = ink,
      focusedIndicatorColor = Color.Transparent,
      unfocusedIndicatorColor = Color.Transparent,
      disabledIndicatorColor = Color.Transparent,
    ),
  )
}
