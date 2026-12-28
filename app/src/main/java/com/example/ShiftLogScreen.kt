package com.example

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AuroraAmber
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Locale

private enum class LogFilter(val label: String, val matchStatus: ShiftStatus?) {
    ALL("Tümü", null),
    CANCELED_BY_ME("Senin İptalin", ShiftStatus.CANCELED_BY_ME),
    CANCELED_BY_EMPLOYER("İşveren İptali", ShiftStatus.CANCELED_BY_EMPLOYER),
    ACCEPTED("Kabul", ShiftStatus.COMPLETED_OR_ACCEPTED),
    RESCHEDULED("Değişen", ShiftStatus.RESCHEDULED),
    UNANSWERED("Belirsiz", ShiftStatus.UNANSWERED),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftLogScreen(
    report: AnalysisReport,
    onUpdateShiftDetails: (ShiftItem, ShiftStatus, String, String, String) -> Unit,
    onOpenBonusList: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }
    var editingShift by remember { mutableStateOf<ShiftItem?>(null) }

    val filteredShifts = remember(report.shifts, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase(Locale.forLanguageTag("tr"))
        report.shifts
            .filter { shift ->
                val matchesStatus = selectedFilter.matchStatus == null || shift.statusEnum == selectedFilter.matchStatus
                val matchesQuery = q.isEmpty() ||
                    shift.shiftDate.lowercase(Locale.US).contains(q) ||
                    shift.weekday.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    shift.hotelName.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    shift.employerQuote.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    shift.myReplyQuote.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    shift.reason.lowercase(Locale.forLanguageTag("tr")).contains(q) ||
                    shift.cancelReasonCategory.lowercase(Locale.forLanguageTag("tr")).contains(q)
                matchesStatus && matchesQuery
            }
            .sortedWith(compareByDescending<ShiftItem> { it.shiftDate }.thenByDescending { it.startTime })
    }

    AuroraBackground(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + CSV Export Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Kayıt Defteri",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary,
                    )
                    Text(
                        text = "${filteredShifts.size} / ${report.shifts.size} kayıt",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenBonusList,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_bonus_list_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FactCheck,
                            contentDescription = null,
                            tint = Color(0xFFC4B5FD),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Liste", color = Color(0xFFEDE9FE))
                    }
                    OutlinedButton(
                        onClick = {
                            val res = CsvExporter.shareCsv(context, report)
                            if (res.isFailure) {
                                onShowMessage("CSV oluşturulamadı: ${res.exceptionOrNull()?.localizedMessage}")
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("export_csv_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.6f)),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = AuroraEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", color = AuroraEmerald)
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Tarih, otel, gün, mesaj veya neden ara...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("shift_log_search_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuroraEmerald,
                    unfocusedBorderColor = GlassBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                ),
            )

            // Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LogFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("log_filter_${filter.name}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AuroraEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = AuroraEmerald,
                            containerColor = GlassFill,
                            labelColor = TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GlassBorder,
                            selectedBorderColor = AuroraEmerald,
                        ),
                    )
                }
            }

            // Shift Cards
            if (filteredShifts.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Bu filtreye uygun kayıt bulunamadı.",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredShifts) { shift ->
                        ShiftLogCard(
                            shift = shift,
                            employerName = report.employerName,
                            myName = report.myName,
                            onEditClick = { editingShift = shift },
                        )
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShiftLogCard(
    shift: ShiftItem,
    employerName: String,
    myName: String,
    onEditClick: () -> Unit,
) {
    val statusColor = shift.statusEnum.accentColor()

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = statusColor.copy(alpha = 0.4f),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val ymd = DateHelper.parseIso(shift.shiftDate)
                    Text(
                        text = if (ymd != null) "${ymd.toDisplayTr()} • ${ymd.weekdayFull()}" else shift.shiftDate,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${shift.startTime.ifBlank { "?" }}–${shift.endTime.ifBlank { "?" }} (${DateHelper.formatHoursOneDecimal(shift.hours)})",
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }

                // Edit button opening hotel/time/status dialog (min 48dp target)
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_shift_${shift.shiftDate}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Vardiyayı düzenle",
                        tint = TextSecondary,
                    )
                }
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
                ConfidenceBadge(shift.confidenceEnum)
                if (shift.manualOverride) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AuroraAmber.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "Manuel",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (shift.employerQuote.isNotBlank()) {
                Text(
                    text = "$employerName: “${shift.employerQuote}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFBFDBFE),
                )
            }
            if (shift.myReplyQuote.isNotBlank()) {
                Text(
                    text = "$myName: “${shift.myReplyQuote}”",
                    style = MaterialTheme.typography.bodySmall,
                    color = AuroraEmerald,
                )
            }

            if (shift.actionAt.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.06f),
                ) {
                    Text(
                        text = "Cevap/İptal: ${DateHelper.formatDateTimeDisplay(shift.actionAt)}" +
                            (shift.hoursNoticeBeforeShift?.let { " • ${DateHelper.formatNoticeHours(it)}" } ?: ""),
                        fontFamily = MonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (shift.reason.isNotBlank()) {
                Text(
                    text = shift.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                )
            }
        }
    }
}
