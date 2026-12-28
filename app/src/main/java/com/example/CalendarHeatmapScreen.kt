package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusAccepted
import com.example.ui.theme.StatusCanceledByMe
import com.example.ui.theme.StatusEmployerOrRescheduled
import com.example.ui.theme.StatusEmptyDay
import com.example.ui.theme.StatusUnanswered
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CalendarHeatmapScreen(
    report: AnalysisReport,
    onOverrideStatus: (ShiftItem, ShiftStatus) -> Unit,
    onUpdateShiftDetails: (ShiftItem, ShiftStatus, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shiftsByDate = remember(report.shifts) {
        report.shifts.groupBy { it.shiftDate }
    }

    val monthsAvailable = remember(report.shifts) {
        val fromShifts = report.shifts.mapNotNull { DateHelper.parseIso(it.shiftDate) }
            .map { it.year to it.month }
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
        if (fromShifts.isNotEmpty()) fromShifts else listOf(2026 to 12)
    }

    var annualMode by remember { mutableStateOf(false) }
    var currentMonthIdx by remember(monthsAvailable) {
        mutableIntStateOf(monthsAvailable.lastIndex.coerceAtLeast(0))
    }
    var selectedDateIso by remember { mutableStateOf<String?>(null) }
    var editingShift by remember { mutableStateOf<ShiftItem?>(null) }

    val yearsAvailable = remember(monthsAvailable) {
        monthsAvailable.map { it.first }.distinct().sorted()
    }
    var activeYear by remember(yearsAvailable) { mutableIntStateOf(yearsAvailable.lastOrNull() ?: 2026) }

    AuroraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header & View Mode Toggle
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Takvim Isı Haritası",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = !annualMode,
                            onClick = { annualMode = false },
                            label = { Text("Aylık") },
                            leadingIcon = {
                                Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("calendar_monthly_chip"),
                        )
                        FilterChip(
                            selected = annualMode,
                            onClick = { annualMode = true },
                            label = { Text("Yıllık") },
                            leadingIcon = {
                                Icon(Icons.Default.GridView, null, Modifier.size(16.dp))
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("calendar_annual_chip"),
                        )
                    }
                }
            }

            // Legend
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LegendDot(StatusAccepted, "Çalışıldı")
                        LegendDot(StatusCanceledByMe, "Sen iptal")
                        LegendDot(StatusEmployerOrRescheduled, "İşveren / Değişti")
                        LegendDot(StatusUnanswered, "Belirsiz")
                        LegendDot(StatusEmptyDay, "Boş")
                    }
                }
            }

            if (!annualMode) {
                val (year, month) = monthsAvailable.getOrElse(currentMonthIdx) { 2026 to 12 }
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                IconButton(
                                    onClick = { if (currentMonthIdx > 0) currentMonthIdx-- },
                                    enabled = currentMonthIdx > 0,
                                    modifier = Modifier.testTag("calendar_prev_month"),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Önceki ay",
                                        tint = if (currentMonthIdx > 0) TextPrimary else TextMuted,
                                    )
                                }
                                Text(
                                    text = DateHelper.formatMonthYear(year, month),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary,
                                )
                                IconButton(
                                    onClick = { if (currentMonthIdx < monthsAvailable.lastIndex) currentMonthIdx++ },
                                    enabled = currentMonthIdx < monthsAvailable.lastIndex,
                                    modifier = Modifier.testTag("calendar_next_month"),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Sonraki ay",
                                        tint = if (currentMonthIdx < monthsAvailable.lastIndex) TextPrimary else TextMuted,
                                    )
                                }
                            }

                            // Weekday headers
                            Row(modifier = Modifier.fillMaxWidth()) {
                                DateHelper.WEEKDAYS_SHORT.forEach { wd ->
                                    Text(
                                        text = wd,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            val daysCount = DateHelper.daysInMonth(year, month)
                            val firstOffset = DateHelper.Ymd(year, month, 1).weekdayIndexMondayZero()
                            val totalCells = ((firstOffset + daysCount + 6) / 7) * 7
                            val rows = totalCells / 7

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (r in 0 until rows) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        for (c in 0..6) {
                                            val cellIdx = r * 7 + c
                                            val dayNum = cellIdx - firstOffset + 1
                                            if (dayNum !in 1..daysCount) {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            } else {
                                                val iso = DateHelper.Ymd(year, month, dayNum).toIso()
                                                val dayShifts = shiftsByDate[iso].orEmpty()
                                                val bgColor = resolveDayColor(dayShifts)
                                                val hasShifts = dayShifts.isNotEmpty()
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(bgColor.copy(alpha = if (hasShifts) 0.9f else 0.65f))
                                                        .border(
                                                            width = if (hasShifts) 1.dp else 0.5.dp,
                                                            color = if (hasShifts) Color.White.copy(alpha = 0.25f) else GlassBorder,
                                                            shape = RoundedCornerShape(10.dp),
                                                        )
                                                        .clickable(enabled = hasShifts) {
                                                            selectedDateIso = iso
                                                        }
                                                        .testTag("calendar_day_$iso"),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = "$dayNum",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = if (hasShifts) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (hasShifts) ObsidianBg else TextMuted,
                                                        )
                                                        if (dayShifts.size > 1) {
                                                            Text(
                                                                text = "×${dayShifts.size}",
                                                                fontSize = 8.sp,
                                                                color = ObsidianBg,
                                                                fontWeight = FontWeight.Bold,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Year in Pixels grid
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Yıl Görünümü (Pixels)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    yearsAvailable.forEach { yr ->
                                        FilterChip(
                                            selected = yr == activeYear,
                                            onClick = { activeYear = yr },
                                            label = { Text("$yr") },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        )
                                    }
                                }
                            }

                            // Month short headers across top (12 columns)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Spacer(modifier = Modifier.width(20.dp))
                                DateHelper.MONTHS_SHORT_TR.forEach { m ->
                                    Text(
                                        text = m.take(1),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (day in 1..31) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "$day",
                                            fontSize = 9.sp,
                                            fontFamily = MonoFontFamily,
                                            color = TextMuted,
                                            modifier = Modifier.width(20.dp),
                                            textAlign = TextAlign.End,
                                        )
                                        for (m in 1..12) {
                                            if (day > DateHelper.daysInMonth(activeYear, m)) {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            } else {
                                                val iso = DateHelper.Ymd(activeYear, m, day).toIso()
                                                val dayShifts = shiftsByDate[iso].orEmpty()
                                                val color = resolveDayColor(dayShifts)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(3.dp))
                                                        .background(color)
                                                        .clickable(enabled = dayShifts.isNotEmpty()) {
                                                            selectedDateIso = iso
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hint card below
            item {
                Text(
                    text = "Renkli bir güne dokunarak işverenin mesajını, iptal tarih-saatini görebilir ve durumu manuel düzeltebilirsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }

    val dayIso = selectedDateIso
    if (dayIso != null) {
        val dayShifts = shiftsByDate[dayIso].orEmpty()
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedDateIso = null },
            sheetState = sheetState,
            containerColor = ObsidianSurfaceHigh,
            contentColor = TextPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val ymd = DateHelper.parseIso(dayIso)
                Text(
                    text = if (ymd != null) "${ymd.toDisplayTr()} • ${ymd.weekdayFull()}" else dayIso,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )

                dayShifts.forEach { shift ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, shift.statusEnum.accentColor().copy(alpha = 0.5f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Schedule, null, tint = AuroraEmerald, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "${shift.startTime.ifBlank { "?" }}–${shift.endTime.ifBlank { "?" }} (${DateHelper.formatHoursOneDecimal(shift.hours)})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                    )
                                }
                                ConfidenceBadge(shift.confidenceEnum)
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                StatusPill(shift.statusEnum)
                                HotelTag(shift.hotelName)
                                if (shift.hasPenaltyRiskBadge) {
                                    PenaltyRiskBadge(shift.cancelRuleStatusEnum)
                                }
                            }

                            val deadlineText = shift.cancelDeadline.ifBlank {
                                DateHelper.computeCancelDeadline(shift.shiftDate)
                            }
                            if (shift.assignedAt.isNotBlank()) {
                                DetailLine("Yazıldığı Tarih", DateHelper.formatDateTimeDisplay(shift.assignedAt))
                            }
                            if (deadlineText.isNotBlank() && shift.statusEnum == ShiftStatus.CANCELED_BY_ME) {
                                DetailLine("İptal Limiti (1 Gün Önce 14:00)", DateHelper.formatDateTimeDisplay(deadlineText))
                            }
                            if (shift.actionAt.isNotBlank()) {
                                DetailLine(
                                    "İptal / Cevap Tarihi",
                                    DateHelper.formatDateTimeDisplay(shift.actionAt) +
                                        (shift.hoursNoticeBeforeShift?.let { " (${DateHelper.formatNoticeHours(it)})" } ?: "")
                                )
                            }
                            if (shift.employerQuote.isNotBlank()) {
                                QuoteBox("İşveren (${report.employerName})", shift.employerQuote, Color(0xFF93C5FD))
                            }
                            if (shift.myReplyQuote.isNotBlank()) {
                                QuoteBox("Sen (${report.myName})", shift.myReplyQuote, AuroraEmerald)
                            }
                            if (shift.reason.isNotBlank()) {
                                DetailLine("Gerekçe", shift.reason)
                            }
                            if (shift.cancelReasonCategory.isNotBlank() && shift.cancelReasonCategory != "Yok") {
                                DetailLine("Kategori", shift.cancelReasonCategory)
                            }

                            OutlinedButton(
                                onClick = { editingShift = shift },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("calendar_edit_hotel_time_${shift.shiftDate}"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                            ) {
                                Icon(Icons.Default.Edit, null, Modifier.size(16.dp), tint = AuroraEmerald)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Otel / Saat Düzenle", color = TextPrimary)
                            }

                            // Manual Status Override
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Durumu Manuel Düzelt",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AuroraCoral,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        ShiftStatus.COMPLETED_OR_ACCEPTED to "Kabul",
                                        ShiftStatus.CANCELED_BY_ME to "İptal",
                                        ShiftStatus.RESCHEDULED to "Değişti",
                                        ShiftStatus.CANCELED_BY_EMPLOYER to "İşveren İpt.",
                                        ShiftStatus.UNANSWERED to "Belirsiz",
                                    ).forEach { (st, lbl) ->
                                        val isCurrent = shift.statusEnum == st
                                        FilterChip(
                                            selected = isCurrent,
                                            onClick = { onOverrideStatus(shift, st) },
                                            label = { Text(lbl) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("override_status_${st.name}"),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = st.accentColor().copy(alpha = 0.25f),
                                                selectedLabelColor = st.accentColor(),
                                                containerColor = GlassFill,
                                                labelColor = TextSecondary,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    val toEdit = editingShift
    if (toEdit != null) {
        ShiftEditDialog(
            shift = toEdit,
            onDismiss = { editingShift = null },
            onSave = { newStatus, hotel, start, end ->
                onUpdateShiftDetails(toEdit, newStatus, hotel, start, end)
                editingShift = null
            },
        )
    }
}

private fun resolveDayColor(shifts: List<ShiftItem>): Color {
    if (shifts.isEmpty()) return StatusEmptyDay
    return when {
        shifts.any { it.statusEnum == ShiftStatus.CANCELED_BY_ME } -> StatusCanceledByMe
        shifts.any { it.statusEnum == ShiftStatus.CANCELED_BY_EMPLOYER || it.statusEnum == ShiftStatus.RESCHEDULED } -> StatusEmployerOrRescheduled
        shifts.any { it.statusEnum == ShiftStatus.UNANSWERED } -> StatusUnanswered
        else -> StatusAccepted
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun QuoteBox(author: String, quote: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(author, style = MaterialTheme.typography.labelSmall, color = accent)
            Text("“$quote”", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
        }
    }
}
