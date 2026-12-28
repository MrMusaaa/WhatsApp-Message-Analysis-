package com.example

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraIndigo
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusAccepted
import com.example.ui.theme.StatusCanceledByMe
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ChartsScreen(
    report: AnalysisReport,
    modifier: Modifier = Modifier,
) {
    val monthlyData = remember(report.shifts) {
        report.shifts
            .groupBy { it.shiftDate.take(7) }
            .filterKeys { it.length == 7 }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(8)
            .map { (ym, list) ->
                Triple(
                    DateHelper.formatYearMonthLabel(ym),
                    list.size,
                    list.count { it.statusEnum == ShiftStatus.CANCELED_BY_ME },
                )
            }
    }

    val weekdayCancels = remember(report.shifts) {
        val counts = IntArray(7)
        report.shifts
            .filter { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
            .forEach { shift ->
                val idx = DateHelper.parseIso(shift.shiftDate)?.weekdayIndexMondayZero()
                    ?: DateHelper.WEEKDAYS_FULL.indexOfFirst { it.equals(shift.weekday, ignoreCase = true) }
                        .takeIf { it >= 0 }
                if (idx != null && idx in 0..6) counts[idx]++
            }
        counts.toList()
    }

    val cancelReasons = remember(report.shifts) {
        report.shifts
            .filter {
                it.statusEnum == ShiftStatus.CANCELED_BY_ME ||
                    it.statusEnum == ShiftStatus.CANCELED_BY_EMPLOYER
            }
            .groupingBy { it.cancelReasonCategory.ifBlank { "Belirtilmemiş" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(6)
    }

    val stats = report.chatStats

    AuroraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Grafikler & Trendler",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }

            // Monthly Scheduled vs Canceled Bar Chart
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Aylık Yazılan vs İptal",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                ChartLegendItem(StatusAccepted, "Yazılan")
                                ChartLegendItem(StatusCanceledByMe, "İptal")
                            }
                        }

                        if (monthlyData.isEmpty()) {
                            Text(
                                text = "Henüz aylık vardiya verisi yok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        } else {
                            val maxCount = (monthlyData.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(170.dp)
                            ) {
                                val groupW = size.width / monthlyData.size
                                val barW = (groupW * 0.28f).coerceAtMost(24.dp.toPx())
                                val gap = 4.dp.toPx()
                                val bottomY = size.height - 6.dp.toPx()
                                val maxBarH = size.height - 18.dp.toPx()

                                // Baseline
                                drawLine(
                                    color = Color.White.copy(alpha = 0.14f),
                                    start = Offset(0f, bottomY),
                                    end = Offset(size.width, bottomY),
                                    strokeWidth = 1.dp.toPx(),
                                )

                                monthlyData.forEachIndexed { idx, (_, scheduled, canceled) ->
                                    val centerX = groupW * idx + groupW / 2f
                                    val hSched = (scheduled.toFloat() / maxCount) * maxBarH
                                    val hCanc = (canceled.toFloat() / maxCount) * maxBarH

                                    drawRoundRect(
                                        color = StatusAccepted,
                                        topLeft = Offset(centerX - barW - gap / 2f, bottomY - hSched),
                                        size = Size(barW, hSched.coerceAtLeast(2.dp.toPx())),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                    drawRoundRect(
                                        color = StatusCanceledByMe,
                                        topLeft = Offset(centerX + gap / 2f, bottomY - hCanc),
                                        size = Size(barW, hCanc.coerceAtLeast(if (canceled > 0) 4.dp.toPx() else 2.dp.toPx())),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                monthlyData.forEach { (label, sched, canc) ->
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "$sched/$canc",
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                        Text(
                                            text = label.take(3),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Weekday cancellations distribution
            item {
                val maxWd = (weekdayCancels.maxOrNull() ?: 1).coerceAtLeast(1)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Haftanın Günlerine Göre İptaller",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            DateHelper.WEEKDAYS_SHORT.forEachIndexed { i, wd ->
                                val count = weekdayCancels[i]
                                val frac = (count.toFloat() / maxWd).coerceIn(0.06f, 1f)
                                val isMax = count > 0 && count == maxWd
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMax) AuroraAmber else TextSecondary,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(22.dp)
                                            .fillMaxHeight(frac * 0.68f)
                                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                            .background(
                                                when {
                                                    count == 0 -> Color.White.copy(alpha = 0.1f)
                                                    isMax -> AuroraAmber
                                                    else -> AuroraCoral.copy(alpha = 0.85f)
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = wd,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isMax) AuroraAmber else TextMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Cancel reasons horizontal bars
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "İptal Nedenleri Dağılımı",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        if (cancelReasons.isEmpty()) {
                            Text(
                                text = "İptal kaydı bulunmuyor. Tebrikler!",
                                style = MaterialTheme.typography.bodySmall,
                                color = AuroraEmerald,
                            )
                        } else {
                            val totalReasons = cancelReasons.sumOf { it.value }.coerceAtLeast(1)
                            val palette = listOf(AuroraCoral, AuroraViolet, AuroraAmber, AuroraIndigo, AuroraEmerald, TextSecondary)
                            cancelReasons.forEachIndexed { idx, (reason, count) ->
                                val frac = count.toFloat() / totalReasons
                                val barColor = palette[idx % palette.size]
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(reason, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                        Text(
                                            text = "$count (%${(frac * 100).toInt()})",
                                            fontFamily = MonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = barColor,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White.copy(alpha = 0.08f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac.coerceIn(0.05f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(barColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Messaging density & avg response time cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Ort. Cevabın (Ben)", style = MaterialTheme.typography.labelSmall, color = AuroraEmerald)
                            Text(
                                text = DateHelper.formatDurationMinutes(stats.avgReplyMinutesMe),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${stats.messagesBySender[report.myName] ?: 0} mesaj",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text("Ort. Cevap (İşveren)", style = MaterialTheme.typography.labelSmall, color = AuroraViolet)
                            Text(
                                text = DateHelper.formatDurationMinutes(stats.avgReplyMinutesEmployer),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${stats.messagesBySender[report.employerName] ?: 0} mesaj",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }
                    }
                }
            }

            // Hourly activity chart (00 - 23)
            item {
                val hourly = stats.hourlyDistribution
                val maxH = (hourly.maxOrNull() ?: 1).coerceAtLeast(1)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Mesajlaşma Yoğunluğu (Saatlik)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(stats.peakHourRange, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, color = AuroraEmerald)
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                        ) {
                            val step = size.width / 24f
                            val barW = (step * 0.68f).coerceAtLeast(2f)
                            hourly.forEachIndexed { h, count ->
                                val barH = (count.toFloat() / maxH) * (size.height - 6f)
                                drawRoundRect(
                                    color = if (count == maxH && count > 0) AuroraEmerald else AuroraViolet.copy(alpha = 0.72f),
                                    topLeft = Offset(h * step + (step - barW) / 2f, size.height - barH),
                                    size = Size(barW, barH.coerceAtLeast(2f)),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            listOf("00", "06", "12", "18", "23").forEach { lbl ->
                                Text(lbl, fontFamily = MonoFontFamily, style = MaterialTheme.typography.labelSmall, color = TextMuted, textAlign = TextAlign.Center)
                            }
                        }
                        Text(
                            text = "En yoğun gün: ${stats.peakWeekdayTr}  •  En uzun sessizlik: ${DateHelper.formatDurationMinutes(stats.longestSilenceHours * 60.0)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
