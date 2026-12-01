package com.phutthada.moneytracker.core.designsystem.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper

/**
 * Procedural Nothing OS dot-matrix canvas background.
 */
@Composable
fun DotMatrixBackground(
    modifier: Modifier = Modifier,
    dotSpacing: Dp = 24.dp,
    dotRadius: Dp = 1.dp,
    content: @Composable () -> Unit,
) {
    val colors = NothingThemeTokens.colors

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = dotSpacing.toPx()
            val radiusPx = dotRadius.toPx()
            if (stepPx <= 0f) return@Canvas

            var y = stepPx / 2f
            while (y < size.height) {
                var x = stepPx / 2f
                while (x < size.width) {
                    drawCircle(
                        color = colors.dotMatrix,
                        radius = radiusPx,
                        center = Offset(x, y),
                    )
                    x += stepPx
                }
                y += stepPx
            }
        }
        content()
    }
}

/**
 * Nothing OS Squircle card with 0.8dp hairline border and zero drop-shadow elevation.
 */
@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    backgroundColor: Color = NothingThemeTokens.colors.surface,
    borderColor: Color = NothingThemeTokens.colors.border,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = backgroundColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(0.8.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

/**
 * Circular hardware-inspired LED status dot with optional pulsing radial halo.
 */
@Composable
fun NothingLedIndicator(
    modifier: Modifier = Modifier,
    color: Color = NothingColors.NothingRed,
    size: Dp = 8.dp,
    isPulsing: Boolean = false,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "led_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isPulsing) 1.9f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led_scale",
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = if (isPulsing) 0.08f else 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led_alpha",
    )

    Box(
        modifier = modifier.size(size * 2.2f),
        contentAlignment = Alignment.Center,
    ) {
        if (isPulsing) {
            Box(
                modifier = Modifier
                    .size(size * pulseScale)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = glowAlpha),
                                Color.Transparent,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            )
        }
        Box(
            modifier = Modifier
                .size(size)
                .background(color = color, shape = CircleShape),
        )
    }
}

/**
 * Discrete segmented progress meter replacing solid Material linear progress bars.
 */
@Composable
fun NothingSegmentedBar(
    progress: Float,
    modifier: Modifier = Modifier,
    segmentCount: Int = 16,
    activeColor: Color = NothingColors.NothingRed,
    inactiveColor: Color = NothingThemeTokens.colors.surfaceSecondary,
    segmentHeight: Dp = 8.dp,
    segmentSpacing: Dp = 4.dp,
) {
    val safeCount = segmentCount.coerceAtLeast(1)
    val clampedProgress = progress.coerceIn(0f, 1f)
    val filledSegments = (clampedProgress * safeCount).toInt()
        .coerceIn(0, safeCount)

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(segmentSpacing),
    ) {
        for (index in 0 until safeCount) {
            val isActive = index < filledSegments
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(segmentHeight)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isActive) activeColor else inactiveColor),
            )
        }
    }
}

/**
 * Compact 12dp Squircle pill with 0.8dp hairline border and optional LED indicator.
 */
@Composable
fun NothingBadgePill(
    text: String,
    modifier: Modifier = Modifier,
    ledColor: Color? = NothingColors.NothingRed,
    isPulsing: Boolean = false,
) {
    val colors = NothingThemeTokens.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceSecondary)
            .border(0.8.dp, colors.border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (ledColor != null) {
            NothingLedIndicator(
                color = ledColor,
                size = 6.dp,
                isPulsing = isPulsing,
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            color = colors.textPrimary,
            style = NothingTypographyHelper.groteskStyle(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class NothingNavItem(
    val labelResId: Int,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit,
)

/**
 * Floating translucent pill navigation dock for Mobile viewports.
 */
@Composable
fun NothingBottomNavDock(
    items: List<NothingNavItem>,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    val dockShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = dockShape,
            color = colors.surface.copy(alpha = if (colors.isDark) 0.92f else 0.96f),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(0.8.dp, colors.border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val label = stringResource(id = item.labelResId)
                    val itemShape = RoundedCornerShape(20.dp)
                    val bgColor = if (item.isSelected) {
                        colors.surfaceSecondary
                    } else {
                        Color.Transparent
                    }
                    val contentColor = if (item.isSelected) {
                        colors.textPrimary
                    } else {
                        colors.textSecondary
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(itemShape)
                            .background(bgColor)
                            .clickable(onClick = item.onClick)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = label,
                                tint = if (item.isSelected) NothingColors.NothingRed else contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = label,
                            color = contentColor,
                            style = NothingTypographyHelper.groteskStyle(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.3.sp,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
