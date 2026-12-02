package com.alvarez.overhead.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.alvarez.overhead.R
import com.alvarez.overhead.domain.query.InvalidReason
import com.alvarez.overhead.presentation.theme.MonoText
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Radius
import com.alvarez.overhead.presentation.theme.Spacing

/**
 * Caja «Búsqueda por ICAO» (SPEC-0001 RF-9 a RF-11). Teclado en mayúsculas y sin autocorrección; la acción
 * `Search` busca sin esperar al debounce. La validación la decide `domain`: aquí solo se muestra.
 */
@Composable
fun CallsignSearchField(
    query: String,
    invalidReason: InvalidReason?,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = stringResource(R.string.search_label),
            style = MonoText.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(text = stringResource(R.string.search_placeholder)) },
            leadingIcon = { Icon(painter = painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = onClear) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = stringResource(R.string.search_clear),
                        )
                    }
                }
            },
            isError = invalidReason != null,
            supportingText = invalidReason?.let { reason ->
                @Composable { Text(text = stringResource(reason.messageRes())) }
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Search,
            ),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            shape = Radius.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
        if (isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun CallsignSearchFieldPreview() {
    OverHeadTheme {
        CallsignSearchField(
            query = "IB-3412",
            invalidReason = InvalidReason.INVALID_CHARACTERS,
            isSearching = false,
            onQueryChange = {},
            onSearch = {},
            onClear = {},
        )
    }
}
