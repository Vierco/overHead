package com.alvarez.overhead.presentation.about

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alvarez.overhead.R
import com.alvarez.overhead.presentation.components.OverHeadLogo
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing

/** Bienvenida / «Acerca de» conectada a su ViewModel. Lo visual está en [AboutContent]. */
@Composable
fun AboutScreen(onStarted: () -> Unit, onBack: () -> Unit, viewModel: AboutViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.started) {
        if (state.started) onStarted()
    }
    AboutContent(
        firstLaunch = state.firstLaunch,
        onPrimaryAction = if (state.firstLaunch) viewModel::onStart else onBack,
    )
}

/**
 * Pantalla sin estado (SPEC-0003, DESIGN.md §Bienvenida): logotipo, título con IBERIA resaltada (solo texto,
 * sin logos), explicación con scroll y un botón fijo abajo, «Comenzar» o «Volver».
 */
@Composable
fun AboutContent(firstLaunch: Boolean, onPrimaryAction: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Box(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.lg, vertical = Spacing.md),
            ) {
                Button(
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Sizes.minTouchTarget),
                ) {
                    Text(text = stringResource(if (firstLaunch) R.string.about_start else R.string.detail_back))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.xl, vertical = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            OverHeadLogo()
            AboutTitle()
            AboutParagraph(AnnotatedString(stringResource(R.string.about_intro)))
            AboutParagraph(titled(R.string.about_radar_title, R.string.about_radar_body))
            AboutParagraph(titled(R.string.about_search_title, R.string.about_search_body))
            AboutParagraph(titled(R.string.about_detail_title, R.string.about_detail_body))
            AboutParagraph(AnnotatedString(stringResource(R.string.about_location)))
            AboutParagraph(AnnotatedString(stringResource(R.string.about_mvp)))
            Text(
                text = stringResource(R.string.about_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** «Aplicación MVP para la prueba técnica de **IBERIA**», con la marca resaltada en `primary`. */
@Composable
private fun AboutTitle() {
    val brand = MaterialTheme.colorScheme.primary
    Text(
        text = buildAnnotatedString {
            append(stringResource(R.string.about_title_prefix))
            withStyle(SpanStyle(color = brand, fontWeight = FontWeight.Black)) {
                append(stringResource(R.string.about_title_brand))
            }
        },
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun AboutParagraph(text: AnnotatedString) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
}

/** «**Radar.** Cada avión aparece…»: la palabra clave en negrita y el resto normal. */
@Composable
private fun titled(title: Int, body: Int): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(stringResource(title)) }
    append(" ")
    append(stringResource(body))
}

@Preview(showSystemUi = true)
@Composable
private fun AboutFirstLaunchPreview() {
    OverHeadTheme { AboutContent(firstLaunch = true, onPrimaryAction = {}) }
}

@Preview(showSystemUi = true)
@Composable
private fun AboutFromHelpPreview() {
    OverHeadTheme { AboutContent(firstLaunch = false, onPrimaryAction = {}) }
}
