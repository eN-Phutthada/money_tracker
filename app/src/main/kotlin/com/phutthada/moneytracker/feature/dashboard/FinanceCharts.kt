package com.phutthada.moneytracker.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phutthada.moneytracker.R
import com.phutthada.moneytracker.core.common.CurrencyFormatter
import com.phutthada.moneytracker.core.designsystem.theme.NothingColors
import com.phutthada.moneytracker.core.designsystem.theme.NothingThemeTokens
import com.phutthada.moneytracker.core.designsystem.theme.NothingTypographyHelper
import com.phutthada.moneytracker.domain.model.CategoryShare
import com.phutthada.moneytracker.domain.model.MonthlyTrendPoint
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun NothingSplineAreaChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    if (points.isEmpty()) return

    val maxVal = points.maxOfOrNull { maxOf(it.income, it.expenses) }?.coerceAtLeast(100.0) ?: 100.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LegendChip(color = colors.income, label = stringResource(R.string.pillar_income))
            LegendChip(color = colors.expense, label = stringResource(R.string.pillar_expense))
        }
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val leftPad = 8.dp.toPx()
            val rightPad = 8.dp.toPx()
            val topPad = 10.dp.toPx()
            val bottomPad = 10.dp.toPx()
            val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            // Horizontal dashed hairline grid
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            for (i in 0..3) {
                val y = topPad + (chartH / 3f) * i
                drawLine(
                    color = colors.divider,
                    start = Offset(leftPad, y),
                    end = Offset(size.width - rightPad, y),
                    strokeWidth = 1f,
                    pathEffect = dash,
                )
            }

            fun mapPoints(values: List<Double>): List<Offset> {
                val count = values.size.coerceAtLeast(2)
                return values.mapIndexed { idx, v ->
                    val x = leftPad + (chartW * idx / (count - 1).toFloat())
                    val ratio = (v / maxVal).coerceIn(0.0, 1.0).toFloat()
                    val y = topPad + chartH * (1f - ratio)
                    Offset(x, y)
                }
            }

            fun drawSpline(offsets: List<Offset>, lineColor: Color) {
                if (offsets.size < 2) return
                val strokePath = Path().apply {
                    moveTo(offsets.first().x, offsets.first().y)
                    for (i in 0 until offsets.lastIndex) {
                        val p0 = offsets[i]
                        val p1 = offsets[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(offsets.last().x, topPad + chartH)
                    lineTo(offsets.first().x, topPad + chartH)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.22f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + chartH,
                    ),
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )
                offsets.forEach { pt ->
                    drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = pt)
                }
            }

            drawSpline(mapPoints(points.map { it.income }), colors.income)
            drawSpline(mapPoints(points.map { it.expenses }), colors.expense)
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val locale = Locale.getDefault()
            points.forEach { pt ->
                val label = Month.of(pt.month).getDisplayName(TextStyle.SHORT, locale)
                Text(
                    text = label,
                    color = colors.textTertiary,
                    style = NothingTypographyHelper.monoStyle(fontSize = 10.sp),
                )
            }
        }
    }
}

@Composable
fun NothingCategoryDonutChart(
    shares: List<CategoryShare>,
    totalAmount: Double,
    isBalanceHidden: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = NothingThemeTokens.colors
    if (shares.isEmpty()) {
        Text(
            text = stringResource(R.string.dashboard_empty_chart),
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = stringResource(R.string.dashboard_empty_chart),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
            ),
        )
        return
    }

    val palette = listOf(
        NothingColors.NothingRed,
        NothingColors.NothingBlueLight,
        NothingColors.NothingAmber,
        NothingColors.NothingGreen,
        colors.textSecondary,
        colors.textTertiary,
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            modifier = Modifier.size(132.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(124.dp)) {
                val strokeWidth = 18.dp.toPx()
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                var startAngle = -90f
                shares.take(6).forEachIndexed { idx, share ->
                    val sweep = ((share.percentage / 100.0) * 360.0).toFloat().coerceAtLeast(3f)
                    drawArc(
                        color = palette[idx % palette.size],
                        startAngle = startAngle,
                        sweepAngle = (sweep - 3f).coerceAtLeast(1f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )
                    startAngle += sweep
                }
            }
            Text(
                text = if (isBalanceHidden) {
                    stringResource(R.string.dashboard_hidden_amount)
                } else {
                    CurrencyFormatter.formatThb(totalAmount, decimals = 0)
                },
                color = colors.textPrimary,
                style = NothingTypographyHelper.monoStyle(fontSize = 13.sp),
                maxLines = 1,
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            shares.take(5).forEachIndexed { idx, share ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(palette[idx % palette.size], CircleShape),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = share.categoryName,
                            color = colors.textPrimary,
                            style = NothingTypographyHelper.groteskStyle(
                                text = share.categoryName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${share.percentage.toInt()}%",
                        color = colors.textSecondary,
                        style = NothingTypographyHelper.monoStyle(fontSize = 11.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    val colors = NothingThemeTokens.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = colors.textSecondary,
            style = NothingTypographyHelper.groteskStyle(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}
