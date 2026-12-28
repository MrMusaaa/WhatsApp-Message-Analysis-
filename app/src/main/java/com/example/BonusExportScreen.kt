package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.StatusAccepted
import com.example.ui.theme.StatusCanceledByMe
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private fun shiftRowKey(shift: ShiftItem): String =
    "${shift.shiftDate}|${shift.startTime}|${shift.endTime}|${shift.hotelName}|${shift.employerQuote.hashCode()}"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BonusExportScreen(
    report: AnalysisReport,
    onUpdateShiftDetails: (ShiftItem, ShiftStatus, String, String, String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val initialCutoff = report.bonusSummary.cutoffDate.takeIf { DateHelper.parseIso(it) != null } ?: "2026-09-23"
    val dailyBonusTl = report.bonusSummary.dailyBonusTl.takeIf { it > 0 } ?: 150
    val penaltyTl = report.bonusSummary.penaltyPerNoShowTl.takeIf { it > 0 } ?: 600

    var cutoffDateIso by remember(report.id) { mutableStateOf(initialCutoff) }
    var selectedFormat by remember { mutableStateOf(ExportLineFormat.DATE_TIME_HOTEL) }
    var includeTotalFooter by remember { mutableStateOf(false) }
    var pickingCutoffDate by remember { mutableStateOf(false) }
    var editingShift by remember { mutableStateOf<ShiftItem?>(null) }
    val excludedKeys = remember(report.id) { mutableStateListOf<String>() }

    // Only COMPLETED_OR_ACCEPTED shifts on or after cutoffDateIso
    val eligibleShifts = remember(report.shifts, cutoffDateIso) {
        report.shifts
            .filter {
                it.statusEnum == ShiftStatus.COMPLETED_OR_ACCEPTED &&
                    it.shiftDate.isNotBlank() &&
                    it.shiftDate >= cutoffDateIso
            }
            .sortedWith(compareBy({ it.shiftDate }, { it.startTime }))
    }

    val includedShifts = remember(eligibleShifts, excludedKeys.size) {
        eligibleShifts.filterNot { shiftRowKey(it) in excludedKeys }
    }

    val violationsSinceCutoff = remember(report.shifts, cutoffDateIso) {
        report.shifts
            .filter {
                it.shiftDate >= cutoffDateIso &&
                    (it.cancelRuleStatusEnum == CancelRuleStatus.LATE_AFTER_14 ||
                        it.cancelRuleStatusEnum == CancelRuleStatus.NO_SHOW ||
                        it.isPenaltyRisk)
            }
            .sortedBy { it.shiftDate }
    }

    val cleanExportText = remember(includedShifts, selectedFormat, includeTotalFooter) {
        DateHelper.buildCleanExportText(
            shifts = includedShifts,
            format = selectedFormat,
            includeTotalFooter = includeTotalFooter,
        )
    }

    val workedCount = includedShifts.size
    val grossBonusTl = workedCount * dailyBonusTl
    val hasRisk = violationsSinceCutoff.isNotEmpty()

    AuroraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = "Gönderilecek Liste",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                )
            }

            // In-app ONLY summary card (strictly excluded from copied text)
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (hasRisk) StatusCanceledByMe.copy(alpha = 0.55f) else StatusAccepted.copy(alpha = 0.45f),
                ) {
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
                                text = "Prim & Kural Özeti",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.08f),
                            ) {
                                Text(
                                    text = "Sadece uygulama içi",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Cutoff date quick chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = cutoffDateIso == "2026-09-23",
                                onClick = { cutoffDateIso = "2026-09-23" },
                                label = { Text("23 Eylül Dahil") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cutoff_sep23_chip"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraEmerald.copy(alpha = 0.24f),
                                    selectedLabelColor = AuroraEmerald,
                                ),
                            )
                            FilterChip(
                                selected = cutoffDateIso == "2026-09-24",
                                onClick = { cutoffDateIso = "2026-09-24" },
                                label = { Text("24 Eylül'den İtibaren") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cutoff_sep24_chip"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AuroraEmerald.copy(alpha = 0.24f),
                                    selectedLabelColor = AuroraEmerald,
                                ),
                            )
                            OutlinedButton(
                                onClick = { pickingCutoffDate = true },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("cutoff_custom_date_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GlassBorder),
                            ) {
                                Icon(Icons.Default.CalendarMonth, null, Modifier.size(16.dp), tint = TextSecondary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(DateHelper.formatIsoToDotDate(cutoffDateIso), color = TextPrimary)
                            }
                        }

                        // Days & Gross Bonus metrics
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBg.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, GlassBorder),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Gidilen Gün", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        text = "$workedCount gün",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = AuroraEmerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBg.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, GlassBorder),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Biriken Prim ($dailyBonusTl₺/gün)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        text = "${String.format(Locale.US, "%,d", grossBonusTl)}₺",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }

                        // Rule Warning Banner
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (hasRisk) StatusCanceledByMe.copy(alpha = 0.16f) else StatusAccepted.copy(alpha = 0.16f),
                            border = BorderStroke(
                                1.dp,
                                if (hasRisk) StatusCanceledByMe.copy(alpha = 0.65f) else StatusAccepted.copy(alpha = 0.55f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (hasRisk) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (hasRisk) StatusCanceledByMe else StatusAccepted,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (!hasRisk) {
                                        Text(
                                            text = "Sorunsuz",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = StatusAccepted,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "14:00 sonrası iptal veya haber vermeden gelmeme tespit edilmedi.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                    } else {
                                        Text(
                                            text = "Dikkat: ${violationsSinceCutoff.size} gün 14:00 sonrası iptal / ${penaltyTl}₺ kesinti ve prim riski",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = AuroraCoral,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        val datesText = violationsSinceCutoff
                                            .map { DateHelper.formatIsoToDotDate(it.shiftDate) }
                                            .distinct()
                                            .joinToString(", ")
                                        Text(
                                            text = "Riskli tarihler: $datesText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pure / Clean copyable text box
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Kopyalanacak Sade Metin",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )

                        // Format selector chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ExportLineFormat.entries.forEach { fmt ->
                                val selected = selectedFormat == fmt
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.labelTr) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("export_format_${fmt.name}"),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AuroraViolet.copy(alpha = 0.28f),
                                        selectedLabelColor = Color(0xFFEDE9FE),
                                        containerColor = GlassFill,
                                        labelColor = TextSecondary,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = GlassBorder,
                                        selectedBorderColor = AuroraViolet,
                                    ),
                                )
                            }
                        }

                        // Live plain text preview (strictly NO headers, greetings, or bonus math)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(ObsidianBg.copy(alpha = 0.78f))
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = cleanExportText.ifBlank {
                                    "Seçilen tarih ve sonrasında dahil edilmiş çalışılan gün bulunamadı."
                                },
                                fontFamily = MonoFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp,
                                color = if (cleanExportText.isNotBlank()) TextPrimary else TextMuted,
                                modifier = Modifier.testTag("clean_export_preview_text"),
                            )
                        }

                        // Optional total footer toggle (default OFF)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Son satıra toplam gün ekle",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            Switch(
                                checked = includeTotalFooter,
                                onCheckedChange = { includeTotalFooter = it },
                                modifier = Modifier.testTag("include_total_footer_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = AuroraEmerald,
                                ),
                            )
                        }

                        // Copy & Share buttons
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Vardiya Listesi", cleanExportText))
                                onShowMessage("${includedShifts.size} satır panoya kopyalandı.")
                            },
                            enabled = cleanExportText.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("copy_clean_list_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraEmerald,
                                contentColor = ObsidianBg,
                            ),
                        ) {
                            Icon(Icons.Default.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Metni Kopyala", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { shareToWhatsApp(context, cleanExportText) },
                            enabled = cleanExportText.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("share_whatsapp_list_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.6f)),
                        ) {
                            Icon(Icons.Default.Share, null, Modifier.size(18.dp), tint = AuroraEmerald)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp'ta Paylaş", color = AuroraEmerald)
                        }
                    }
                }
            }

            // Editable rows list (exclude/include or quick edit hotel/time)
            item {
                Text(
                    text = "Satırları Düzenle (${includedShifts.size}/${eligibleShifts.size} dahil)",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )
            }

            if (eligibleShifts.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${DateHelper.formatIsoToDotDate(cutoffDateIso)} ve sonrası için kabul edilmiş/çalışılan vardiya bulunamadı.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(eligibleShifts, key = { shiftRowKey(it) }) { shift ->
                    val key = shiftRowKey(shift)
                    val isExcluded = key in excludedKeys
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (isExcluded) excludedKeys.remove(key)
                                else excludedKeys.add(key)
                            },
                        borderColor = if (isExcluded) GlassBorder else AuroraEmerald.copy(alpha = 0.35f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = !isExcluded,
                                onCheckedChange = { checked ->
                                    if (checked) excludedKeys.remove(key)
                                    else if (key !in excludedKeys) excludedKeys.add(key)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = AuroraEmerald,
                                    checkmarkColor = ObsidianBg,
                                ),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val dotDate = DateHelper.formatIsoToDotDate(shift.shiftDate)
                                val wd = shift.weekday.ifBlank { DateHelper.parseIso(shift.shiftDate)?.weekdayFull().orEmpty() }
                                Text(
                                    text = "$dotDate $wd",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isExcluded) TextMuted else TextPrimary,
                                    textDecoration = if (isExcluded) TextDecoration.LineThrough else TextDecoration.None,
                                )
                                Text(
                                    text = "${shift.startTime.ifBlank { "?" }}-${shift.endTime.ifBlank { "?" }} • ${shift.hotelName.ifBlank { "Belirtilmemiş" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isExcluded) TextMuted else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { editingShift = shift },
                                modifier = Modifier.testTag("bonus_edit_row_${shift.shiftDate}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Otel ve saati düzenle",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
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

    if (pickingCutoffDate) {
        val initialMillis = remember(cutoffDateIso) {
            DateHelper.parseIso(cutoffDateIso)?.let {
                DateHelper.toUtcEpochMillis(it.year, it.month, it.day, 12, 0, 0)
            }
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickingCutoffDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            cutoffDateIso = String.format(
                                Locale.US,
                                "%04d-%02d-%02d",
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH),
                            )
                        }
                        pickingCutoffDate = false
                    }
                ) {
                    Text("Seç", color = AuroraEmerald)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingCutoffDate = false }) {
                    Text("Vazgeç", color = TextSecondary)
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun shareToWhatsApp(context: Context, plainText: String) {
    val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, plainText)
    }
    try {
        context.startActivity(whatsappIntent)
    } catch (_: Exception) {
        val chooserIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, plainText)
        }
        context.startActivity(Intent.createChooser(chooserIntent, "Listeyi Paylaş"))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ShiftEditDialog(
    shift: ShiftItem,
    onDismiss: () -> Unit,
    onSave: (ShiftStatus, String, String, String) -> Unit,
) {
    var hotel by remember(shift) { mutableStateOf(shift.hotelName.ifBlank { "Belirtilmemiş" }) }
    var startTime by remember(shift) { mutableStateOf(shift.startTime) }
    var endTime by remember(shift) { mutableStateOf(shift.endTime) }
    var status by remember(shift) { mutableStateOf(shift.statusEnum) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = {
            Text(
                text = "${DateHelper.formatIsoToDotDate(shift.shiftDate)} Düzenle",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hotel,
                    onValueChange = { hotel = it },
                    label = { Text("Otel Adı") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_hotel_name_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AuroraEmerald,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Başlangıç") },
                        placeholder = { Text("09:00") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_start_time_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuroraEmerald,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("Bitiş") },
                        placeholder = { Text("18:00") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_end_time_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuroraEmerald,
                            unfocusedBorderColor = GlassBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                    )
                }
                Text(
                    text = "Durum",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ShiftStatus.entries.forEach { st ->
                        val selected = status == st
                        FilterChip(
                            selected = selected,
                            onClick = { status = st },
                            label = { Text(st.shortTr) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = st.accentColor().copy(alpha = 0.25f),
                                selectedLabelColor = st.accentColor(),
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, hotel, startTime, endTime) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuroraEmerald,
                    contentColor = ObsidianBg,
                ),
                modifier = Modifier.testTag("save_shift_edit_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = TextSecondary)
            }
        },
    )
}
