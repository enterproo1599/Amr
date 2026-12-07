package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.DeliverySection
import com.example.domain.RoadAxis
import com.example.domain.WorkWeekBar
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.LocalAlRifVisualConfig
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.max

/**
 * Custom Vector/Canvas emblem for Al-Rif Al-Masry (شركة تنمية الريف المصري الجديد):
 * Features agricultural green leaves, Nile irrigation blue ribbon, and a golden desert corridor.
 * If Admin configures a custom logo URI via Android Photo Picker, displays it inside the medallion frame.
 */
@Composable
fun AlRifLogoMark(
    customLogoUri: String = "",
    size: Dp = 64.dp,
    modifier: Modifier = Modifier,
) {
    val visualConfig = LocalAlRifVisualConfig.current
    val gold = if (visualConfig.isDark) CreatorGold else MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF162C52),
                        Color(0xFF0B162C),
                    ),
                ),
            )
            .border(1.5.dp, gold.copy(alpha = 0.85f), CircleShape)
            .testTag("alrif_logo_mark"),
        contentAlignment = Alignment.Center,
    ) {
        if (customLogoUri.isNotBlank()) {
            AsyncImage(
                model = customLogoUri,
                contentDescription = "Al-Rif Al-Masry Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                val w = this.size.width
                val h = this.size.height

                // Outer golden engineering orbit arc
                drawArc(
                    color = Color(0xFFFFD700),
                    startAngle = -205f,
                    sweepAngle = 250f,
                    useCenter = false,
                    style = Stroke(width = w * 0.055f, cap = StrokeCap.Round),
                )

                // Rising desert sun glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD700), Color(0xFFFF8000).copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.34f),
                        radius = w * 0.30f,
                    ),
                    radius = w * 0.30f,
                    center = Offset(w * 0.50f, h * 0.34f),
                )

                // Nile / irrigation turquoise ribbon wave across center-bottom
                val waterPath = Path().apply {
                    moveTo(w * 0.10f, h * 0.62f)
                    cubicTo(w * 0.32f, h * 0.50f, w * 0.62f, h * 0.76f, w * 0.90f, h * 0.56f)
                    lineTo(w * 0.90f, h * 0.68f)
                    cubicTo(w * 0.62f, h * 0.86f, w * 0.32f, h * 0.62f, w * 0.10f, h * 0.72f)
                    close()
                }
                drawPath(path = waterPath, color = Color(0xFF38BDF8))

                // Left & right green agricultural leaves (1.5M Feddan Reclamation symbol)
                val leftLeaf = Path().apply {
                    moveTo(w * 0.48f, h * 0.56f)
                    cubicTo(w * 0.28f, h * 0.54f, w * 0.18f, h * 0.38f, w * 0.22f, h * 0.24f)
                    cubicTo(w * 0.38f, h * 0.26f, w * 0.48f, h * 0.38f, w * 0.48f, h * 0.56f)
                    close()
                }
                drawPath(path = leftLeaf, color = Color(0xFF22C55E))

                val rightLeaf = Path().apply {
                    moveTo(w * 0.52f, h * 0.56f)
                    cubicTo(w * 0.72f, h * 0.54f, w * 0.82f, h * 0.38f, w * 0.78f, h * 0.24f)
                    cubicTo(w * 0.62f, h * 0.26f, w * 0.52f, h * 0.38f, w * 0.52f, h * 0.56f)
                    close()
                }
                drawPath(path = rightLeaf, color = Color(0xFF16A34A))

                // Desert road perspective corridor rising toward horizon
                val roadPath = Path().apply {
                    moveTo(w * 0.24f, h * 0.92f)
                    lineTo(w * 0.44f, h * 0.56f)
                    lineTo(w * 0.56f, h * 0.56f)
                    lineTo(w * 0.76f, h * 0.92f)
                    close()
                }
                drawPath(path = roadPath, color = Color(0xFFFF8000))

                // Center road dashed meridian stripe
                drawLine(
                    color = Color.White,
                    start = Offset(w * 0.50f, h * 0.88f),
                    end = Offset(w * 0.50f, h * 0.61f),
                    strokeWidth = w * 0.04f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Circular donut KPI ring gauge matching the Minya_Roads_App HTML dashboard aesthetic.
 */
@Composable
fun ProgressRingGauge(
    progressPct: Double,
    centerLabel: String,
    ringColor: Color,
    trackColor: Color,
    textColor: Color,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier,
) {
    val clamped = progressPct.coerceIn(0.0, 100.0).toFloat()
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = this.size.minDimension * 0.13f
            val inset = strokeW / 2f
            val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (clamped / 100f) * 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}

fun buildWorkWeekBars(
    sections: List<DeliverySection>,
    roads: List<RoadAxis>,
    maxWeeks: Int = 14,
): List<WorkWeekBar> {
    if (sections.isEmpty()) return emptyList()
    val validRoads = roads.map { it.code.uppercase() }.toSet()
    val grouped = sortedMapOf<String, Triple<Double, Double, Double>>()
    for (s in sections) {
        if (validRoads.isNotEmpty() && !validRoads.contains(s.roadCode.uppercase())) continue
        val dateStr = s.date.trim()
        if (dateStr.length < 10) continue
        val weekKey = runCatching {
            val d = LocalDate.parse(dateStr.substring(0, 10))
            d.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)).toString()
        }.getOrNull() ?: continue
        val len = kotlin.math.abs(s.toM - s.fromM)
        val cur = grouped[weekKey] ?: Triple(0.0, 0.0, 0.0)
        grouped[weekKey] = when (s.layerCode.lowercase()) {
            "form" -> cur.copy(first = cur.first + len)
            "g1" -> cur.copy(second = cur.second + len)
            "g2" -> cur.copy(third = cur.third + len)
            else -> cur
        }
    }
    return grouped.entries.toList().takeLast(maxWeeks).map { (k, v) ->
        WorkWeekBar(weekStartIso = k, formM = v.first, g1M = v.second, g2M = v.third)
    }
}

/**
 * Stacked Saturday-start weekly delivery chart (matching drawWeekly() from Minya_Roads_App.html).
 */
@Composable
fun WeeklyStackedDeliveryChart(
    bars: List<WorkWeekBar>,
    isArabic: Boolean,
    formatNumber: (String) -> String,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalAlRifVisualConfig.current.semanticColors
    val maxVal = remember(bars) { max(1.0, bars.maxOfOrNull { it.totalM } ?: 1.0) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isArabic) "أعلى أسبوع: ${formatNumber(maxVal.toInt().toString())} م.ط"
                else "Peak week: ${formatNumber(maxVal.toInt().toString())} m",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (isArabic) "(بداية الأسبوع سبت)" else "(Week starts Sat)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (bars.isEmpty()) {
            Text(
                text = if (isArabic) "لا توجد بيانات تسليم أسبوعية مسجلة بعد." else "No weekly delivery entries yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
            ) {
                val n = bars.size
                val gap = 6.dp.toPx()
                val bw = ((size.width - gap * (n - 1)) / n).coerceAtLeast(6f)
                val chartH = size.height
                bars.forEachIndexed { idx, bar ->
                    val x = idx * (bw + gap)
                    var yBottom = chartH
                    val segments = listOf(
                        bar.formM to semantic.layerForm,
                        bar.g1M to semantic.layerG1,
                        bar.g2M to semantic.layerG2,
                    )
                    segments.forEach { (value, color) ->
                        if (value > 0.0) {
                            val h = ((value / maxVal) * (chartH - 6f)).toFloat().coerceAtLeast(3f)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(x, yBottom - h),
                                size = Size(bw, h),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                            yBottom -= h
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatNumber(bars.first().weekStartIso.takeLast(5)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = formatNumber(bars.last().weekStartIso.takeLast(5)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LegendChip(color = semantic.layerForm, label = if (isArabic) "فرمة" else "Forma")
                LegendChip(color = semantic.layerG1, label = if (isArabic) "زلطية 1" else "Subbase 1")
                LegendChip(color = semantic.layerG2, label = if (isArabic) "زلطية 2" else "Subbase 2")
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.size(2.dp))
    }
}
