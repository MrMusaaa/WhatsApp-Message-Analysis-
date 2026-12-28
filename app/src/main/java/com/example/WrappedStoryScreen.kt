package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatusAccepted
import com.example.ui.theme.StatusCanceledByMe
import com.example.ui.theme.StatusEmployerOrRescheduled
import com.example.ui.theme.StatusUnanswered
import com.example.ui.theme.StoryAmberA
import com.example.ui.theme.StoryAmberB
import com.example.ui.theme.StoryCrimsonA
import com.example.ui.theme.StoryCrimsonB
import com.example.ui.theme.StoryEmeraldA
import com.example.ui.theme.StoryEmeraldB
import com.example.ui.theme.StoryIndigoA
import com.example.ui.theme.StoryIndigoB
import com.example.ui.theme.StoryTealA
import com.example.ui.theme.StoryTealB
import com.example.ui.theme.StoryVioletA
import com.example.ui.theme.StoryVioletB
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun WrappedStoryScreen(
    report: AnalysisReport,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pageCount = 7
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val scope = rememberCoroutineScope()

    Box(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("wrapped_story_pager"),
        ) { page ->
            val bgColors = when (page) {
                0 -> listOf(StoryEmeraldA, ObsidianBg)
                1 -> listOf(StoryCrimsonA, StoryCrimsonB)
                2 -> listOf(StoryVioletA, StoryVioletB)
                3 -> listOf(StoryIndigoA, StoryIndigoB)
                4 -> listOf(StoryAmberA, StoryAmberB)
                5 -> listOf(StoryTealA, StoryTealB)
                else -> listOf(Color(0xFF0E293A), ObsidianBg, Color(0xFF331458))
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(bgColors))
            ) {
                // Soft ambient glow
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(size.width * 0.8f, size.height * 0.18f),
                            radius = size.maxDimension * 0.45f,
                        ),
                        center = Offset(size.width * 0.8f, size.height * 0.18f),
                        radius = size.maxDimension * 0.45f,
                    )
                }

                // Story tap zones (left = prev, right = next) placed behind scrollable content buttons
                if (page < 6) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .weight(0.32f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (pagerState.currentPage > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                    }
                                }
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.68f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (pagerState.currentPage < pageCount - 1) {
                                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                    }
                                }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 42.dp, bottom = 20.dp, start = 20.dp, end = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when (page) {
                        0 -> StoryTotalShiftsCard(report)
                        1 -> StoryDonutCard(report)
                        2 -> StoryWeekdayAndTrendCard(report)
                        3 -> StoryMilestonesCard(report)
                        4 -> StoryNoticeAnalysisCard(report)
                        5 -> StoryBadgesCard(report)
                        else -> StoryShareSummaryCard(report, onShowMessage)
                    }
                }
            }
        }

        // Top Story Progress Bars
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(pageCount) { index ->
                val fillFraction = when {
                    index < pagerState.currentPage -> 1f
                    index == pagerState.currentPage -> 1f
                    else -> 0.28f
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (index <= pagerState.currentPage) Color.White.copy(alpha = 0.92f)
                            else Color.White.copy(alpha = fillFraction)
                        )
                )
            }
        }

        // Subtle slide counter pill
        Text(
            text = "${pagerState.currentPage + 1} / $pageCount",
            fontFamily = MonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        )
    }
}

@Composable
private fun StoryTotalShiftsCard(report: AnalysisReport) {
    val s = report.summary
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = AuroraEmerald.copy(alpha = 0.2f),
            border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.5f)),
        ) {
            Text(
                text = "BÖLÜM 1 • GENEL TABLO",
                style = MaterialTheme.typography.labelSmall,
                color = AuroraEmerald,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        Text(
            text = report.employerName,
            style = MaterialTheme.typography.titleLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${s.totalShifts}",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 98.sp),
            color = Color.White,
        )
        Text(
            text = "toplam iş günü yazıldı",
            style = MaterialTheme.typography.headlineMedium,
            color = AuroraEmerald,
            textAlign = TextAlign.Center,
        )
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                StoryMiniMetric("Toplam Süre", DateHelper.formatHoursOneDecimal(s.totalScheduledHours), AuroraEmerald)
                StoryMiniMetric("İptal Edilen", DateHelper.formatHoursOneDecimal(s.totalCanceledHours), AuroraCoral)
            }
        }
        Text(
            text = report.dateRangeLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )
    }
}

@Composable
private fun StoryDonutCard(report: AnalysisReport) {
    val s = report.summary
    val total = s.totalShifts.coerceAtLeast(1).toFloat()
    val acceptedSweep = (s.acceptedCount / total) * 360f
    val myCancelSweep = (s.canceledByMeCount / total) * 360f
    val empOrReschSweep = ((s.canceledByEmployerCount + s.rescheduledCount) / total) * 360f
    val unansweredSweep = (s.unansweredCount / total) * 360f

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(
            text = "Kabul vs Senin İptalin",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 28.dp.toPx(), cap = StrokeCap.Butt)
                val inset = 18.dp.toPx()
                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                val topLeft = Offset(inset, inset)

                drawArc(
                    color = Color.White.copy(alpha = 0.08f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )

                var start = -90f
                val segments = listOf(
                    StatusAccepted to acceptedSweep,
                    StatusCanceledByMe to myCancelSweep,
                    StatusEmployerOrRescheduled to empOrReschSweep,
                    StatusUnanswered to unansweredSweep,
                )
                segments.forEach { (color, sweep) ->
                    if (sweep > 0.5f) {
                        drawArc(
                            color = color,
                            startAngle = start,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )
                        start += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "%${String.format(Locale.US, "%.1f", s.cancelRatePct)}",
                    style = MaterialTheme.typography.displaySmall,
                    color = AuroraCoral,
                )
                Text(
                    text = "iptal oranı",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DonutLegendRow("Kabul / Çalışıldı", s.acceptedCount, StatusAccepted)
                DonutLegendRow("Sen İptal Ettin", s.canceledByMeCount, StatusCanceledByMe)
                DonutLegendRow("İşveren İptali / Değişen", s.canceledByEmployerCount + s.rescheduledCount, StatusEmployerOrRescheduled)
                DonutLegendRow("Cevapsız / Belirsiz", s.unansweredCount, StatusUnanswered)
            }
        }
    }
}

@Composable
private fun StoryWeekdayAndTrendCard(report: AnalysisReport) {
    val s = report.summary
    val cancelsByMonth = remember(report.shifts) {
        report.shifts
            .groupBy { it.shiftDate.take(7) }
            .filterKeys { it.length == 7 }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (ym, list) ->
                DateHelper.formatYearMonthLabel(ym) to list.count { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
            }
    }
    val maxVal = (cancelsByMonth.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "En Çok İptal Ettiğin Gün",
            style = MaterialTheme.typography.titleLarge,
            color = TextSecondary,
        )
        Text(
            text = s.mostCanceledWeekday.ifBlank { "Yok" },
            style = MaterialTheme.typography.displayMedium.copy(fontSize = 46.sp),
            color = AuroraAmber,
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("En Güvenilir Ay", style = MaterialTheme.typography.labelSmall, color = AuroraEmerald)
                    Text(s.mostReliableMonth, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("En Yoğun İptal", style = MaterialTheme.typography.labelSmall, color = AuroraCoral)
                    Text(s.worstCancelMonth, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
            }
        }

        if (cancelsByMonth.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Aylık İptal Trendi", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        cancelsByMonth.forEach { (label, count) ->
                            val frac = (count.toFloat() / maxVal).coerceIn(0.08f, 1f)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.fillMaxHeight(),
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(26.dp)
                                        .fillMaxHeight(frac * 0.72f)
                                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                        .background(
                                            if (count == 0) AuroraEmerald.copy(alpha = 0.45f)
                                            else AuroraCoral
                                        )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = label.take(3),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryMilestonesCard(report: AnalysisReport) {
    val m = report.milestones
    val s = report.summary
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Dönüm Noktaları",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        MilestoneRow("🚀", "İlk Yazılan İş", DateHelper.formatIsoToTrDate(m.firstShiftDate))
        MilestoneRow("⚠️", "İlk İptal Tarihi", DateHelper.formatIsoToTrDate(m.firstCancelDate))
        MilestoneRow("🕒", "Son İptal Tarihi", DateHelper.formatIsoToTrDate(m.lastCancelDate))
        MilestoneRow(
            "🔥",
            "En Uzun Kesintisiz Seri",
            "${s.longestWorkStreak} gün" + if (m.longestStreakRange.isNotBlank() && m.longestStreakRange != "-") " (${m.longestStreakRange})" else "",
        )
        if (m.fastestCancelNote.isNotBlank() && m.fastestCancelNote != "-") {
            MilestoneRow("⚡", "En Hızlı İptal", m.fastestCancelNote)
        }
    }
}

@Composable
private fun MilestoneRow(emoji: String, title: String, value: String) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = emoji, fontSize = 26.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Text(value, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun StoryNoticeAnalysisCard(report: AnalysisReport) {
    val myCancels = remember(report.shifts) {
        report.shifts.filter { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
    }
    val notices = myCancels.mapNotNull { it.hoursNoticeBeforeShift }
    val avgNotice = if (notices.isNotEmpty()) notices.average() else null
    val lastMinuteCount = notices.count { it <= 6.0 }
    val earlyCount = notices.count { it > 6.0 }
    val totalKnown = (lastMinuteCount + earlyCount).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text(
            text = "Son Dakika vs Erken İptal",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
        )
        Text(
            text = DateHelper.formatNoticeHours(avgNotice),
            style = MaterialTheme.typography.displaySmall.copy(fontSize = 42.sp),
            color = AuroraAmber,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "ortalama iptal haber verme süresi",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.08f)),
                ) {
                    if (lastMinuteCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(lastMinuteCount.toFloat() / totalKnown)
                                .fillMaxHeight()
                                .background(AuroraCoral)
                        )
                    }
                    if (earlyCount > 0) {
                        Box(
                            modifier = Modifier
                                .weight(earlyCount.toFloat() / totalKnown)
                                .fillMaxHeight()
                                .background(AuroraEmerald)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StoryMiniMetric("Son Dakika (≤6 sa)", "$lastMinuteCount iptal", AuroraCoral)
                    StoryMiniMetric("Erken Haber (>6 sa)", "$earlyCount iptal", AuroraEmerald)
                }
            }
        }

        if (report.milestones.lastMinuteCancelNote.isNotBlank() && report.milestones.lastMinuteCancelNote != "-") {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "⏰ ${report.milestones.lastMinuteCancelNote}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun StoryBadgesCard(report: AnalysisReport) {
    val badges = report.badges.ifEmpty {
        listOf(
            BadgeItem(
                title = "Vardiya Takipçisi",
                emoji = "📊",
                description = "Tüm vardiya geçmişin detaylıca çıkarıldı.",
                type = "INFO",
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Green Flag & Red Flag",
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )
        badges.forEach { badge ->
            val accent = when (badge.type.uppercase(Locale.US)) {
                "GREEN" -> AuroraEmerald
                "RED" -> AuroraCoral
                else -> AuroraViolet
            }
            val label = when (badge.type.uppercase(Locale.US)) {
                "GREEN" -> "GREEN FLAG"
                "RED" -> "RED FLAG"
                else -> "ROZET"
            }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = accent.copy(alpha = 0.5f),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(badge.emoji.ifBlank { "✨" }, fontSize = 24.sp)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
                        Text(badge.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(badge.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StoryShareSummaryCard(
    report: AnalysisReport,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val s = report.summary

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "Tek Bakışta Vardiya Özeti",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AuroraEmerald.copy(alpha = 0.45f),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = report.employerName,
                        style = MaterialTheme.typography.titleMedium,
                        color = AuroraEmerald,
                    )
                    Text(
                        text = report.thinkingLevel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StoryMiniMetric("Toplam", "${s.totalShifts}", Color.White)
                    StoryMiniMetric("Kabul", "${s.acceptedCount}", StatusAccepted)
                    StoryMiniMetric("İptal", "${s.canceledByMeCount}", StatusCanceledByMe)
                    StoryMiniMetric("Oran", "%${String.format(Locale.US, "%.0f", s.cancelRatePct)}", AuroraAmber)
                }

                if (s.aiComment.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianBg.copy(alpha = 0.55f),
                    ) {
                        Text(
                            text = "“${s.aiComment}”",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val res = SummaryCardRenderer.renderAndShare(context, report)
                if (res.isFailure) {
                    onShowMessage("Kart oluşturulamadı: ${res.exceptionOrNull()?.localizedMessage}")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("share_summary_card_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AuroraEmerald,
                contentColor = ObsidianBg,
            ),
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.share_summary_card), fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = { CsvExporter.sharePlainSummary(context, report) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("share_text_summary_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, GlassBorder),
        ) {
            Text("Metin Olarak Paylaş", color = TextPrimary)
        }
    }
}

@Composable
private fun StoryMiniMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun DonutLegendRow(label: String, count: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
        }
        Text("$count gün", style = MaterialTheme.typography.titleSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
