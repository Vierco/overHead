package com.alvarez.overhead.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.alvarez.overhead.R

/** Logotipo de texto «overHEAD»: «over» en `onSurface` y «HEAD» en `primary` (DESIGN.md §Identidad). */
@Composable
fun OverHeadLogo(modifier: Modifier = Modifier) {
    val head = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(stringResource(R.string.logo_over))
            withStyle(SpanStyle(color = head)) { append(stringResource(R.string.logo_head)) }
        },
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}
