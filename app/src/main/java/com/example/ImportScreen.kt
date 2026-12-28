package com.example

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.AuroraCoral
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    state: MainUiState,
    onFilePicked: (Uri) -> Unit,
    onClearFile: () -> Unit,
    onSelectMyName: (String) -> Unit,
    onSelectEmployerName: (String) -> Unit,
    onToggleCustomDate: (Boolean) -> Unit,
    onStartDateSelected: (String) -> Unit,
    onEndDateSelected: (String) -> Unit,
    onApiKeyChanged: (String) -> Unit,
    onRememberKeyChanged: (Boolean) -> Unit,
    onDeleteApiKey: () -> Unit,
    onModelChanged: (String) -> Unit,
    onThinkingLevelChanged: (ThinkingLevel) -> Unit,
    onStartAnalysis: () -> Unit,
    onOpenSavedReport: (String) -> Unit,
    onDeleteSavedReport: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showApiKey by remember { mutableStateOf(false) }
    var pickingStartDate by remember { mutableStateOf(false) }
    var pickingEndDate by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onFilePicked(uri)
    }

    AuroraBackground(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Banner
            item {
                HeroHeaderCard()
            }

            // STEP 1: Chat Upload
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StepHeader(
                            stepNumber = "1",
                            title = stringResource(R.string.step_chat_title),
                            done = state.parsedChat != null,
                        )

                        // Visual WhatsApp export guide
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBg.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, GlassBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "WhatsApp dışa aktarma rehberi",
                                    tint = AuroraEmerald,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = stringResource(R.string.whatsapp_export_guide),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }

                        if (state.isLoadingFile) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = AuroraEmerald,
                                    strokeWidth = 2.5.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Sohbet dosyası okunuyor...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        } else if (state.parsedChat == null) {
                            Button(
                                onClick = {
                                    filePicker.launch(
                                        arrayOf(
                                            "text/plain",
                                            "application/zip",
                                            "application/x-zip-compressed",
                                            "application/octet-stream",
                                            "*/*",
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("pick_file_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraEmerald,
                                    contentColor = ObsidianBg,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.UploadFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.pick_file_button),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        } else {
                            val chat = state.parsedChat
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = AuroraEmerald.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = chat.sourceFileName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${chat.messages.size} mesaj • ${chat.senders.size} kişi • ${chat.mediaCount} medya • ${chat.deletedCount} silinen",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                        )
                                        Text(
                                            text = "${DateHelper.formatIsoToTrDate(chat.minDateIso)} → ${DateHelper.formatIsoToTrDate(chat.maxDateIso)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AuroraEmerald,
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearFile,
                                        modifier = Modifier.testTag("clear_file_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Dosyayı kaldır",
                                            tint = TextSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        if (!state.fileError.isNullOrBlank()) {
                            Text(
                                text = state.fileError,
                                style = MaterialTheme.typography.bodySmall,
                                color = AuroraCoral,
                            )
                        }
                    }
                }
            }

            // STEP 2: People & Date Range
            item {
                AnimatedVisibility(visible = state.parsedChat != null) {
                    val chat = state.parsedChat ?: return@AnimatedVisibility
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            StepHeader(
                                stepNumber = "2",
                                title = stringResource(R.string.step_people_title),
                                done = state.myName.isNotBlank() && state.employerName.isNotBlank() && state.myName != state.employerName,
                            )

                            // Who am I?
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = AuroraEmerald,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.who_am_i),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    chat.senders.forEach { sender ->
                                        val selected = state.myName == sender
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectMyName(sender) },
                                            label = { Text(sender, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("my_sender_chip_$sender"),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AuroraEmerald.copy(alpha = 0.24f),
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
                            }

                            // Who is employer?
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.WorkOutline,
                                        contentDescription = null,
                                        tint = AuroraViolet,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.who_is_employer),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    chat.senders.forEach { sender ->
                                        val selected = state.employerName == sender
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onSelectEmployerName(sender) },
                                            label = { Text(sender, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("employer_sender_chip_$sender"),
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = AuroraViolet.copy(alpha = 0.28f),
                                                selectedLabelColor = Color(0xFFDCC6FF),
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
                            }

                            // Optional date range
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !state.useCustomDateRange,
                                        onClick = { onToggleCustomDate(false) },
                                        label = { Text(stringResource(R.string.date_range_all)) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("date_range_all_chip"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassFillStrong,
                                            selectedLabelColor = TextPrimary,
                                        ),
                                    )
                                    FilterChip(
                                        selected = state.useCustomDateRange,
                                        onClick = { onToggleCustomDate(true) },
                                        label = { Text(stringResource(R.string.date_range_custom)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("date_range_custom_chip"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = GlassFillStrong,
                                            selectedLabelColor = TextPrimary,
                                        ),
                                    )
                                }

                                AnimatedVisibility(visible = state.useCustomDateRange) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        OutlinedButton(
                                            onClick = { pickingStartDate = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("start_date_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, GlassBorder),
                                        ) {
                                            Text(
                                                text = "Baş: ${DateHelper.formatIsoToTrDate(state.startDateIso)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { pickingEndDate = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("end_date_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, GlassBorder),
                                        ) {
                                            Text(
                                                text = "Bit: ${DateHelper.formatIsoToTrDate(state.endDateIso)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }

                            // Instant local deterministic preview stats
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBg.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, GlassBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    MiniStat("Mesaj", "${state.filteredMessageCount}")
                                    MiniStat("Yoğun Gün", state.localStats.peakWeekdayTr.take(3))
                                    MiniStat("Yoğun Saat", state.localStats.peakHourRange.take(5))
                                    MiniStat("Cevap (Ben)", DateHelper.formatDurationMinutes(state.localStats.avgReplyMinutesMe))
                                }
                            }
                        }
                    }
                }
            }

            // STEP 3: API Key & Model Settings
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StepHeader(
                            stepNumber = "3",
                            title = stringResource(R.string.step_api_title),
                            done = state.apiKey.isNotBlank(),
                        )

                        OutlinedTextField(
                            value = state.apiKey,
                            onValueChange = onApiKeyChanged,
                            label = { Text(stringResource(R.string.api_key_label)) },
                            placeholder = { Text("AIza...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = AuroraEmerald,
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showApiKey = !showApiKey },
                                    modifier = Modifier.testTag("toggle_api_key_visibility"),
                                ) {
                                    Icon(
                                        imageVector = if (showApiKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = if (showApiKey) "Anahtarı gizle" else "Anahtarı göster",
                                        tint = TextSecondary,
                                    )
                                }
                            },
                            visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AuroraEmerald,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = AuroraEmerald,
                                unfocusedLabelColor = TextSecondary,
                            ),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.remember_key_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                            Switch(
                                checked = state.rememberApiKey,
                                onCheckedChange = onRememberKeyChanged,
                                modifier = Modifier.testTag("remember_key_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = AuroraEmerald,
                                ),
                            )
                        }

                        if (state.hasSavedKeyOnDisk || state.apiKey.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(
                                    onClick = onDeleteApiKey,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("delete_key_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = AuroraCoral,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.delete_key_button),
                                        color = AuroraCoral,
                                    )
                                }
                            }
                        }

                        // Editable Model name
                        OutlinedTextField(
                            value = state.modelName,
                            onValueChange = onModelChanged,
                            label = { Text(stringResource(R.string.model_label)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("model_name_input"),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AuroraViolet,
                                unfocusedBorderColor = GlassBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedLabelColor = AuroraViolet,
                                unfocusedLabelColor = TextSecondary,
                            ),
                        )

                        // Thinking level chips
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.thinking_level_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ThinkingLevel.entries.forEach { level ->
                                    val selected = state.thinkingLevel == level
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onThinkingLevelChanged(level) },
                                        label = {
                                            Text(
                                                text = level.label,
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("thinking_level_${level.name}"),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = AuroraViolet.copy(alpha = 0.28f),
                                            selectedLabelColor = TextPrimary,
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
                            Text(
                                text = state.thinkingLevel.hint,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                            )
                        }

                        // Estimated tokens indicator
                        if (state.parsedChat != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AuroraViolet.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, AuroraViolet.copy(alpha = 0.35f)),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Tahmini Girdi Boyutu",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TextSecondary,
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%,d", state.estimatedChars)} karakter",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted,
                                        )
                                    }
                                    Text(
                                        text = "~${String.format(Locale.US, "%,d", state.estimatedTokens)} token",
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFDCC6FF),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onStartAnalysis,
                            enabled = state.parsedChat != null && state.apiKey.isNotBlank() && state.myName.isNotBlank() && state.employerName.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .testTag("start_analysis_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuroraEmerald,
                                contentColor = ObsidianBg,
                                disabledContainerColor = GlassFillStrong,
                                disabledContentColor = TextMuted,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.start_analysis_button),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Saved Reports History
            if (state.savedReports.isNotEmpty()) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = AuroraEmerald,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.saved_reports_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                }

                items(state.savedReports, key = { it.id }) { report ->
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenSavedReport(report.id) }
                            .testTag("saved_report_card_${report.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${report.employerName} ↔ ${report.myName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${report.totalShifts} vardiya • ${report.canceledByMe} iptal • ${report.dateRangeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateHelper.formatMillisToTrDateTime(report.createdAtMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteSavedReport(report.id) },
                                modifier = Modifier.testTag("delete_report_${report.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Raporu sil",
                                    tint = TextMuted,
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (pickingStartDate) {
        IsoDatePickerDialog(
            initialIso = state.startDateIso,
            onDismiss = { pickingStartDate = false },
            onConfirm = { iso ->
                onStartDateSelected(iso)
                pickingStartDate = false
            },
        )
    }

    if (pickingEndDate) {
        IsoDatePickerDialog(
            initialIso = state.endDateIso,
            onDismiss = { pickingEndDate = false },
            onConfirm = { iso ->
                onEndDateSelected(iso)
                pickingEndDate = false
            },
        )
    }
}

@Composable
private fun HeroHeaderCard() {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_aurora_hero_1798482006563)
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 7.5f)
            .clip(RoundedCornerShape(26.dp))
    ) {
        AsyncImage(
            model = R.drawable.img_aurora_hero_1798482006563,
            contentDescription = stringResource(R.string.hero_banner_desc),
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianBg.copy(alpha = 0.15f),
                            ObsidianBg.copy(alpha = 0.85f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = AuroraEmerald.copy(alpha = 0.22f),
            ) {
                Text(
                    text = "WHATSAPP WRAPPED • İŞ & İPTAL ANALİZİ",
                    style = MaterialTheme.typography.labelSmall,
                    color = AuroraEmerald,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
            Text(
                text = stringResource(R.string.import_title),
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
            )
            Text(
                text = stringResource(R.string.import_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun StepHeader(
    stepNumber: String,
    title: String,
    done: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (done) AuroraEmerald else AuroraViolet.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = ObsidianBg,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = stepNumber,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IsoDatePickerDialog(
    initialIso: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val initialMillis = remember(initialIso) {
        DateHelper.parseIso(initialIso)?.let {
            DateHelper.toUtcEpochMillis(it.year, it.month, it.day, 12, 0, 0)
        }
    }
    val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = millis
                        }
                        val iso = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH) + 1,
                            cal.get(Calendar.DAY_OF_MONTH),
                        )
                        onConfirm(iso)
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("Seç", color = AuroraEmerald)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Vazgeç", color = TextSecondary)
            }
        },
    ) {
        DatePicker(state = pickerState)
    }
}
