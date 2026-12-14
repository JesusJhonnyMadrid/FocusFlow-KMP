package com.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.app.domain.model.AreaFocusMetrics
import com.app.domain.model.DashboardMetrics
import com.app.domain.model.EisenhowerBalance
import com.app.domain.model.HourlyFocus
import com.app.ui.theme.FocusColors
import kotlin.math.roundToInt

@Composable
fun DashboardContent(
    metrics: DashboardMetrics,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                text = "Dashboard de Productividad Real",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Métricas agregadas en SQLite · Renderizadas nativamente en Canvas",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KpiCard(
                    title = "Foco Hoy",
                    value = "${metrics.totalFocusMinutesToday} min",
                    accent = FocusColors.Primary,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "Foco 7 días",
                    value = "${metrics.totalFocusMinutesWeek} min",
                    accent = FocusColors.Secondary,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "Tasa Arrastre",
                    value = "${metrics.carryOver.carryOverRatePercent.roundToInt()}%",
                    accent = FocusColors.Warning,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            CalibrationCard(
                estimatedMin = metrics.calibration.totalEstimatedMinutes,
                actualMin = metrics.calibration.totalActualMinutes,
                deviationPercent = metrics.calibration.deviationPercent,
            )
        }

        item {
            FocusByAreaCard(metrics.focusByArea)
        }

        item {
            EisenhowerBalanceCard(metrics.eisenhowerBalance)
        }

        item {
            PeakHoursHeatmapCard(metrics.peakHours)
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun CalibrationCard(
    estimatedMin: Long,
    actualMin: Long,
    deviationPercent: Double,
) {
    val maxVal = maxOf(estimatedMin, actualMin, 1L).toFloat()
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Calibración (Estimado vs. Real)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = "Desviación: ${deviationPercent.roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = FocusColors.Primary,
                )
            }
            Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                val barHeight = 18.dp.toPx()
                val estWidth = (estimatedMin / maxVal) * size.width
                val actWidth = (actualMin / maxVal) * size.width
                drawRoundRect(
                    color = FocusColors.Muted.copy(alpha = 0.5f),
                    topLeft = Offset(0f, 4f),
                    size = Size(estWidth.coerceAtLeast(8f), barHeight),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                drawRoundRect(
                    color = FocusColors.Primary,
                    topLeft = Offset(0f, barHeight + 14f),
                    size = Size(actWidth.coerceAtLeast(8f), barHeight),
                    cornerRadius = CornerRadius(8f, 8f),
                )
            }
            Text(
                text = "Estimado: ${estimatedMin}m  ·  Real ejecutado: ${actualMin}m",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FocusByAreaCard(items: List<AreaFocusMetrics>) {
    val maxMinutes = (items.maxOfOrNull { it.focusMinutes } ?: 1L).coerceAtLeast(1L).toFloat()
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Horas de Foco Neto por Área", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (items.isEmpty()) {
                Text("Sin sesiones registradas aún.", style = MaterialTheme.typography.bodySmall)
            } else {
                items.forEach { area ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(area.areaName, style = MaterialTheme.typography.bodyMedium)
                            Text("${area.focusMinutes} min", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                            val ratio = (area.focusMinutes / maxMinutes).coerceIn(0.05f, 1f)
                            drawRoundRect(
                                color = Color(area.colorHex),
                                size = Size(size.width * ratio, size.height),
                                cornerRadius = CornerRadius(6f, 6f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EisenhowerBalanceCard(balance: EisenhowerBalance) {
    val slices = listOf(
        Triple("Hacer ya", balance.doNowMinutes, FocusColors.Danger),
        Triple("Planificar (Estratégico)", balance.scheduleMinutes, FocusColors.Primary),
        Triple("Delegar", balance.delegateMinutes, FocusColors.Warning),
        Triple("Eliminar", balance.eliminateMinutes, FocusColors.Muted),
    )
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            val donut: @Composable () -> Unit = {
                Canvas(modifier = Modifier.size(104.dp)) {
                    val total = balance.totalMinutes.coerceAtLeast(1L).toFloat()
                    var startAngle = -90f
                    val stroke = Stroke(width = 22f, cap = StrokeCap.Butt)
                    if (balance.totalMinutes == 0L) {
                        drawArc(FocusColors.Muted.copy(alpha = 0.25f), 0f, 360f, false, style = stroke)
                    } else {
                        slices.forEach { (_, mins, color) ->
                            val sweep = (mins / total) * 360f
                            if (sweep > 0f) {
                                drawArc(color, startAngle, sweep, false, style = stroke)
                                startAngle += sweep
                            }
                        }
                    }
                }
            }
            val legend: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Balance de Eisenhower", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "Trabajo estratégico: ${balance.strategicRatioPercent.roundToInt()}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = FocusColors.Primary,
                    )
                    slices.forEach { (label, mins, _) ->
                        Text("$label: ${mins}m", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (maxWidth < 380.dp) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    donut()
                    legend()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    donut()
                    legend()
                }
            }
        }
    }
}

@Composable
private fun PeakHoursHeatmapCard(peakHours: List<HourlyFocus>) {
    val byHour = peakHours.associate { it.hourOfDay to it.focusMinutes }
    val maxMin = (peakHours.maxOfOrNull { it.focusMinutes } ?: 1L).coerceAtLeast(1L).toFloat()
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Mapa de Calor (Peak Hours 00h – 23h)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                val gap = 4.dp.toPx()
                val cellWidth = (size.width - gap * 23) / 24f
                for (hour in 0 until 24) {
                    val mins = byHour[hour] ?: 0L
                    val intensity = if (mins == 0L) 0.10f else (0.25f + 0.75f * (mins / maxMin)).coerceIn(0.25f, 1f)
                    drawRoundRect(
                        color = FocusColors.Secondary.copy(alpha = intensity),
                        topLeft = Offset(hour * (cellWidth + gap), 0f),
                        size = Size(cellWidth, size.height),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("00:00", style = MaterialTheme.typography.labelSmall)
                Text("06:00", style = MaterialTheme.typography.labelSmall)
                Text("12:00", style = MaterialTheme.typography.labelSmall)
                Text("18:00", style = MaterialTheme.typography.labelSmall)
                Text("23:00", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
