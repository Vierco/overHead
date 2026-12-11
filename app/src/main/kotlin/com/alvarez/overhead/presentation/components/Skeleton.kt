package com.alvarez.overhead.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alvarez.overhead.presentation.theme.OverHeadTheme
import com.alvarez.overhead.presentation.theme.Radius
import com.alvarez.overhead.presentation.theme.Sizes
import com.alvarez.overhead.presentation.theme.Spacing

private const val SHIMMER_PERIOD_MS = 1_200
private const val SHIMMER_WIDTH_PX = 600f
private const val PHOTO_ASPECT = 16f / 9f
private const val CARD_TELEMETRY_ITEMS = 4
private const val DETAIL_TELEMETRY_ROWS = 4

@Composable
fun rememberShimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant
    if (!rememberAnimationsEnabled()) return SolidColor(base)
    val highlight = MaterialTheme.colorScheme.surface
    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SHIMMER_PERIOD_MS, easing = LinearEasing)),
        label = "shimmer",
    )
    val start = progress * SHIMMER_WIDTH_PX * 2 - SHIMMER_WIDTH_PX
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(start, 0f),
        end = Offset(start + SHIMMER_WIDTH_PX, 0f),
    )
}

@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, brush: Brush = rememberShimmerBrush(), shape: Shape = Radius.small) {
    Box(modifier = modifier.background(brush, shape))
}

@Composable
fun LoadingCards(description: String, count: Int, modifier: Modifier = Modifier, label: String? = null) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = label ?: description
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        LoadingLabel(label)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            repeat(count) { FlightCardSkeleton(brush) }
        }
    }
}

@Composable
private fun LoadingLabel(label: String?) {
    val animated = rememberAnimationsEnabled()
    AnimatedContent(
        targetState = label,
        transitionSpec = {
            if (animated) fadeIn() togetherWith fadeOut() else EnterTransition.None togetherWith ExitTransition.None
        },
        label = "loadingLabel",
    ) { text ->
        if (text != null) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Spacing.md),
            )
        }
    }
}

@Composable
fun FlightCardSkeleton(brush: Brush = rememberShimmerBrush()) {
    SkeletonCard {
        Row(
            modifier = Modifier.padding(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBlock(Modifier.size(Sizes.cardTypeBoxWidth, Sizes.cardTypeBoxHeight), brush)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SkeletonBlock(Modifier.size(width = 120.dp, height = 22.dp), brush)
                SkeletonBlock(Modifier.size(width = 80.dp, height = 14.dp), brush)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                    repeat(CARD_TELEMETRY_ITEMS) { SkeletonBlock(Modifier.size(width = 44.dp, height = 28.dp), brush) }
                }
            }
        }
    }
}

@Composable
fun RouteSkeleton(height: Dp, modifier: Modifier = Modifier) {
    SkeletonBlock(modifier.size(width = 110.dp, height = height))
}

@Composable
fun DetailSkeleton(description: String, modifier: Modifier = Modifier) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        SkeletonBlock(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PHOTO_ASPECT),
            brush = brush,
            shape = Radius.medium,
        )
        SkeletonCard {
            Row(
                modifier = Modifier.padding(Spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBlock(Modifier.size(52.dp), brush)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SkeletonBlock(Modifier.size(width = 140.dp, height = 26.dp), brush)
                    SkeletonBlock(Modifier.size(width = 180.dp, height = 14.dp), brush)
                }
            }
        }
        SkeletonCard {
            Column(modifier = Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
                repeat(DETAIL_TELEMETRY_ROWS) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        SkeletonBlock(Modifier.size(36.dp), brush, CircleShape)
                        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            SkeletonBlock(Modifier.size(width = 120.dp, height = 12.dp), brush)
                            SkeletonBlock(
                                Modifier
                                    .width(160.dp)
                                    .height(22.dp),
                                brush,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = Radius.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(Sizes.border, MaterialTheme.colorScheme.outlineVariant),
    ) {
        content()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun LoadingCardsPreview() {
    OverHeadTheme { LoadingCards(description = "Buscando aviones", count = 2, modifier = Modifier.padding(16.dp)) }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun LoadingCardsSlowPreview() {
    OverHeadTheme {
        LoadingCards(
            description = "Buscando aviones",
            count = 1,
            modifier = Modifier.padding(16.dp),
            label = "Recibiendo datos…",
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF8F7F4)
@Composable
private fun DetailSkeletonPreview() {
    OverHeadTheme { DetailSkeleton(description = "Cargando el vuelo", modifier = Modifier.padding(16.dp)) }
}
