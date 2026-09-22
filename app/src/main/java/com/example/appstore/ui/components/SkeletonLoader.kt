package com.example.appstore.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.appstore.ui.theme.AppBorder
import com.example.appstore.ui.theme.AppSurface
import com.example.appstore.ui.theme.AppSurfaceVariant

@Composable
fun rememberShimmerBrush(): Brush {
    val shimmerColors = listOf(
        AppSurfaceVariant.copy(alpha = 0.6f),
        AppBorder.copy(alpha = 0.8f),
        AppSurfaceVariant.copy(alpha = 0.6f)
    )

    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateAnimation = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnimation.value - 300f, translateAnimation.value - 300f),
        end = Offset(translateAnimation.value, translateAnimation.value)
    )
}

fun Modifier.shimmerBackground(
    brush: Brush,
    shape: Shape = RoundedCornerShape(4.dp)
): Modifier = this
    .clip(shape)
    .background(brush)

@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    height: Dp,
    shape: Shape = RoundedCornerShape(6.dp),
    brush: Brush = rememberShimmerBrush()
) {
    val mod = if (width != null) modifier.width(width) else modifier.fillMaxWidth()
    Box(
        modifier = mod
            .height(height)
            .shimmerBackground(brush, shape)
    )
}

@Composable
fun SkeletonAppCard(
    modifier: Modifier = Modifier,
    brush: Brush = rememberShimmerBrush()
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AppSurface),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, AppBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .testTag("app_card_skeleton")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header Row: Icon + Title/Repo + Action Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Icon skeleton
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )

                // Title & Subtitle skeleton
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SkeletonBox(
                            width = 130.dp,
                            height = 18.dp,
                            shape = RoundedCornerShape(4.dp),
                            brush = brush
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                    }
                    SkeletonBox(
                        width = 170.dp,
                        height = 13.dp,
                        shape = RoundedCornerShape(4.dp),
                        brush = brush
                    )
                }

                // Status badge placeholder
                SkeletonBox(
                    width = 64.dp,
                    height = 24.dp,
                    shape = RoundedCornerShape(12.dp),
                    brush = brush
                )
            }

            // Description lines skeleton
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                SkeletonBox(
                    height = 13.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
                SkeletonBox(
                    width = 220.dp,
                    height = 13.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
            }

            // Bottom metadata badges skeleton
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SkeletonBox(
                    width = 46.dp,
                    height = 18.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
                SkeletonBox(
                    width = 54.dp,
                    height = 18.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
                SkeletonBox(
                    width = 48.dp,
                    height = 18.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
                SkeletonBox(
                    width = 62.dp,
                    height = 18.dp,
                    shape = RoundedCornerShape(4.dp),
                    brush = brush
                )
            }
        }
    }
}

@Composable
fun SkeletonLoaderList(
    count: Int = 4,
    modifier: Modifier = Modifier
) {
    val brush = rememberShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_loader_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            SkeletonAppCard(brush = brush)
        }
    }
}
