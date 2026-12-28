package com.example

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val screen: AppScreen = AppScreen.Import,
    val activeTab: ReportTab = ReportTab.STORY,

    // Step 1: Chat Import
    val isLoadingFile: Boolean = false,
    val fileError: String? = null,
    val parsedChat: ParsedChat? = null,

    // Step 2: Role selection & date filter
    val myName: String = "",
    val employerName: String = "",
    val useCustomDateRange: Boolean = false,
    val startDateIso: String = "",
    val endDateIso: String = "",
    val filteredMessageCount: Int = 0,
    val estimatedChars: Int = 0,
    val estimatedTokens: Int = 0,
    val localStats: ChatStats = ChatStats(),

    // Step 3: API & Model settings
    val apiKey: String = "",
    val rememberApiKey: Boolean = true,
    val modelName: String = "gemini-helium",
    val thinkingLevel: ThinkingLevel = ThinkingLevel.XHIGH,
    val hasSavedKeyOnDisk: Boolean = false,

    // Analyzing state
    val isAnalyzing: Boolean = false,
    val elapsedSeconds: Int = 0,
    val analysisStatusMessage: String = "Sohbet hazırlanıyor...",
    val analysisError: AnalysisError? = null,

    // Reports
    val savedReports: List<SavedReportMeta> = emptyList(),
    val activeReport: AnalysisReport? = null,

    // Transient UI toast message
    val snackbarMessage: String? = null,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReportRepository(application.applicationContext)
    private val analyzer = GeminiAnalyzer()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var analyzeJob: Job? = null
    private var timerJob: Job? = null

    private val statusMessages = listOf(
        "Tarihler çapraz kontrol ediliyor...",
        "Görece ifadeler (yarın, haftaya) çözülüyor...",
        "Cevapların iş saatleriyle eşleştiriliyor...",
        "İptal zaman damgaları hesaplanıyor...",
        "Son dakika ve erken iptaller ayrıştırılıyor...",
        "Green Flag / Red Flag rozetleri hazırlanıyor...",
        "Wrapped hikâye özetin oluşturuluyor...",
    )

    init {
        viewModelScope.launch {
            val prefs = repository.loadPreferences()
            val reports = repository.listReports()
            _uiState.update {
                it.copy(
                    apiKey = prefs.apiKey,
                    rememberApiKey = prefs.rememberKey,
                    modelName = prefs.modelName,
                    thinkingLevel = prefs.thinkingLevel,
                    hasSavedKeyOnDisk = prefs.rememberKey && prefs.apiKey.isNotBlank(),
                    savedReports = reports,
                )
            }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingFile = true, fileError = null, screen = AppScreen.Import)
            }
            val result = WhatsAppParser.readChatFromUri(getApplication(), uri)
            result.fold(
                onSuccess = { chat ->
                    if (chat.messages.isEmpty()) {
                        _uiState.update {
                            it.copy(
                                isLoadingFile = false,
                                fileError = "Dosya okundu ancak geçerli WhatsApp mesaj satırı bulunamadı. Lütfen 'Medyasız' dışa aktarım dosyasını seç.",
                            )
                        }
                        return@fold
                    }
                    val autoMy = chat.senders.getOrElse(1) { chat.senders.firstOrNull().orEmpty() }
                    val autoEmp = chat.senders.firstOrNull().orEmpty()
                    val filtered = chat.messages
                    val formatted = WhatsAppParser.formatForGemini(filtered, autoMy, autoEmp)
                    val stats = WhatsAppParser.computeStats(filtered, autoMy, autoEmp)
                    _uiState.update {
                        it.copy(
                            isLoadingFile = false,
                            fileError = null,
                            parsedChat = chat,
                            myName = autoMy,
                            employerName = if (chat.senders.size >= 2) autoEmp else autoEmp,
                            useCustomDateRange = false,
                            startDateIso = chat.minDateIso,
                            endDateIso = chat.maxDateIso,
                            filteredMessageCount = filtered.size,
                            estimatedChars = formatted.length,
                            estimatedTokens = WhatsAppParser.estimateTokens(formatted.length),
                            localStats = stats,
                            snackbarMessage = "${chat.messages.size} mesaj başarıyla ayrıştırıldı.",
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingFile = false,
                            fileError = err.localizedMessage ?: "Dosya açılırken bir hata oluştu.",
                        )
                    }
                },
            )
        }
    }

    fun selectMyName(name: String) {
        _uiState.update { state ->
            val chat = state.parsedChat ?: return@update state
            val newEmployer = if (chat.senders.size == 2) {
                chat.senders.firstOrNull { it != name } ?: state.employerName
            } else if (state.employerName == name) {
                chat.senders.firstOrNull { it != name }.orEmpty()
            } else {
                state.employerName
            }
            recomputeDerivedPreview(state.copy(myName = name, employerName = newEmployer))
        }
    }

    fun selectEmployerName(name: String) {
        _uiState.update { state ->
            val chat = state.parsedChat ?: return@update state
            val newMy = if (chat.senders.size == 2) {
                chat.senders.firstOrNull { it != name } ?: state.myName
            } else if (state.myName == name) {
                chat.senders.firstOrNull { it != name }.orEmpty()
            } else {
                state.myName
            }
            recomputeDerivedPreview(state.copy(employerName = name, myName = newMy))
        }
    }

    fun setUseCustomDateRange(enabled: Boolean) {
        _uiState.update { state ->
            val chat = state.parsedChat
            val updated = state.copy(
                useCustomDateRange = enabled,
                startDateIso = if (enabled && state.startDateIso.isBlank()) chat?.minDateIso.orEmpty() else state.startDateIso,
                endDateIso = if (enabled && state.endDateIso.isBlank()) chat?.maxDateIso.orEmpty() else state.endDateIso,
            )
            recomputeDerivedPreview(updated)
        }
    }

    fun setStartDate(iso: String) {
        _uiState.update { state -> recomputeDerivedPreview(state.copy(startDateIso = iso)) }
    }

    fun setEndDate(iso: String) {
        _uiState.update { state -> recomputeDerivedPreview(state.copy(endDateIso = iso)) }
    }

    private fun recomputeDerivedPreview(state: MainUiState): MainUiState {
        val chat = state.parsedChat ?: return state
        val filtered = if (state.useCustomDateRange) {
            WhatsAppParser.filterMessages(chat.messages, state.startDateIso, state.endDateIso)
        } else {
            chat.messages
        }
        val formatted = WhatsAppParser.formatForGemini(filtered, state.myName, state.employerName)
        val stats = WhatsAppParser.computeStats(filtered, state.myName, state.employerName)
        return state.copy(
            filteredMessageCount = filtered.size,
            estimatedChars = formatted.length,
            estimatedTokens = WhatsAppParser.estimateTokens(formatted.length),
            localStats = stats,
        )
    }

    fun setApiKey(key: String) {
        _uiState.update { it.copy(apiKey = key) }
    }

    fun setRememberApiKey(remember: Boolean) {
        _uiState.update { it.copy(rememberApiKey = remember) }
        if (!remember) {
            viewModelScope.launch {
                repository.deleteApiKey()
                _uiState.update { it.copy(hasSavedKeyOnDisk = false) }
            }
        }
    }

    fun deleteSavedApiKey() {
        viewModelScope.launch {
            repository.deleteApiKey()
            _uiState.update {
                it.copy(
                    apiKey = "",
                    hasSavedKeyOnDisk = false,
                    snackbarMessage = "Kayıtlı API anahtarı cihazdan silindi.",
                )
            }
        }
    }

    fun setModelName(model: String) {
        _uiState.update { it.copy(modelName = model) }
    }

    fun setThinkingLevel(level: ThinkingLevel) {
        _uiState.update { it.copy(thinkingLevel = level) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearFile() {
        _uiState.update {
            it.copy(
                parsedChat = null,
                myName = "",
                employerName = "",
                filteredMessageCount = 0,
                estimatedChars = 0,
                estimatedTokens = 0,
                fileError = null,
            )
        }
    }

    fun startAnalysis() {
        val state = _uiState.value
        val chat = state.parsedChat ?: run {
            _uiState.update { it.copy(snackbarMessage = "Önce bir WhatsApp sohbet dosyası seç.") }
            return
        }
        if (state.apiKey.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Lütfen Google AI Studio API anahtarını gir.") }
            return
        }
        if (state.myName.isBlank() || state.employerName.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Lütfen hem 'Ben' hem 'İşveren' kişisini seç.") }
            return
        }

        val filtered = if (state.useCustomDateRange) {
            WhatsAppParser.filterMessages(chat.messages, state.startDateIso, state.endDateIso)
        } else {
            chat.messages
        }
        if (filtered.isEmpty()) {
            _uiState.update { it.copy(snackbarMessage = "Seçilen tarih aralığında mesaj bulunamadı.") }
            return
        }

        val formattedChat = WhatsAppParser.formatForGemini(filtered, state.myName, state.employerName)
        val localStats = WhatsAppParser.computeStats(filtered, state.myName, state.employerName)
        val dateRangeLabel = if (state.useCustomDateRange) {
            "${DateHelper.formatIsoToTrDate(state.startDateIso)} – ${DateHelper.formatIsoToTrDate(state.endDateIso)}"
        } else {
            "${DateHelper.formatIsoToTrDate(chat.minDateIso)} – ${DateHelper.formatIsoToTrDate(chat.maxDateIso)}"
        }

        analyzeJob?.cancel()
        timerJob?.cancel()

        _uiState.update {
            it.copy(
                screen = AppScreen.Analyzing,
                isAnalyzing = true,
                elapsedSeconds = 0,
                analysisStatusMessage = statusMessages.first(),
                analysisError = null,
            )
        }

        timerJob = viewModelScope.launch {
            var sec = 0
            while (true) {
                delay(1000)
                sec++
                val msg = statusMessages[(sec / 6) % statusMessages.size]
                _uiState.update { it.copy(elapsedSeconds = sec, analysisStatusMessage = msg) }
            }
        }

        analyzeJob = viewModelScope.launch {
            repository.savePreferences(
                apiKey = state.apiKey,
                rememberKey = state.rememberApiKey,
                modelName = state.modelName,
                thinkingLevel = state.thinkingLevel,
            )
            _uiState.update {
                it.copy(hasSavedKeyOnDisk = state.rememberApiKey && state.apiKey.isNotBlank())
            }

            val result = analyzer.analyzeChat(
                apiKey = state.apiKey,
                model = state.modelName,
                thinkingLevel = state.thinkingLevel,
                employerName = state.employerName,
                myName = state.myName,
                formattedChat = formattedChat,
            )

            timerJob?.cancel()

            when (result) {
                is GeminiAnalyzer.Result.Cancelled -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            screen = AppScreen.Import,
                            snackbarMessage = "Analiz iptal edildi.",
                        )
                    }
                }
                is GeminiAnalyzer.Result.Failure -> {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analysisError = result.error,
                        )
                    }
                }
                is GeminiAnalyzer.Result.Success -> {
                    val payload = result.payload
                    val cutoff = payload.bonusSummary.cutoffDate.takeIf { DateHelper.parseIso(it) != null } ?: "2026-09-23"
                    val dailyBonus = payload.bonusSummary.dailyBonusTl.takeIf { it > 0 } ?: 150
                    val penaltyTl = payload.bonusSummary.penaltyPerNoShowTl.takeIf { it > 0 } ?: 600
                    val normalizedShifts = payload.shifts.map { s ->
                        DateHelper.normalizeShiftRuleFields(s, cutoff)
                    }.sortedWith(compareBy({ it.shiftDate }, { it.startTime }))

                    val report = AnalysisReport(
                        sourceFileName = chat.sourceFileName,
                        myName = state.myName,
                        employerName = state.employerName,
                        modelUsed = state.modelName.trim().ifBlank { "gemini-helium" },
                        thinkingLevel = state.thinkingLevel.apiValue,
                        dateRangeLabel = dateRangeLabel,
                        chatStats = localStats,
                        summary = DateHelper.recomputeSummary(
                            shifts = normalizedShifts,
                            existingAiComment = payload.summary.aiComment,
                        ),
                        milestones = payload.milestones,
                        badges = payload.badges,
                        shifts = normalizedShifts,
                        bonusSummary = DateHelper.recomputeBonusSummary(
                            shifts = normalizedShifts,
                            cutoffDate = cutoff,
                            dailyBonusTl = dailyBonus,
                            penaltyPerNoShowTl = penaltyTl,
                        ),
                    )
                    repository.saveReport(report)
                    val list = repository.listReports()
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            analysisError = null,
                            activeReport = report,
                            savedReports = list,
                            activeTab = ReportTab.STORY,
                            screen = AppScreen.Report(report.id),
                        )
                    }
                }
            }
        }
    }

    fun cancelAnalysis() {
        analyzeJob?.cancel()
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isAnalyzing = false,
                analysisError = null,
                screen = AppScreen.Import,
            )
        }
    }

    fun openReport(reportId: String) {
        viewModelScope.launch {
            val report = repository.loadReport(reportId)
            if (report != null) {
                _uiState.update {
                    it.copy(
                        activeReport = report,
                        activeTab = ReportTab.STORY,
                        screen = AppScreen.Report(report.id),
                    )
                }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Rapor dosyası okunamadı.") }
            }
        }
    }

    fun deleteSavedReport(reportId: String) {
        viewModelScope.launch {
            repository.deleteReport(reportId)
            val list = repository.listReports()
            _uiState.update {
                it.copy(
                    savedReports = list,
                    snackbarMessage = "Rapor silindi.",
                )
            }
        }
    }

    fun selectTab(tab: ReportTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun goBackToImport() {
        _uiState.update { it.copy(screen = AppScreen.Import, analysisError = null) }
    }

    fun overrideShiftStatus(shiftIndex: Int, newStatus: ShiftStatus) {
        val current = _uiState.value.activeReport ?: return
        if (shiftIndex !in current.shifts.indices) return
        val old = current.shifts[shiftIndex]
        updateShiftAtIndex(
            shiftIndex = shiftIndex,
            newStatus = newStatus,
            newHotelName = old.hotelName,
            newStartTime = old.startTime,
            newEndTime = old.endTime,
        )
    }

    fun overrideShiftByItem(target: ShiftItem, newStatus: ShiftStatus) {
        val current = _uiState.value.activeReport ?: return
        val idx = current.shifts.indexOfFirst {
            it.shiftDate == target.shiftDate &&
                it.startTime == target.startTime &&
                it.employerQuote == target.employerQuote &&
                it.hotelName == target.hotelName
        }
        if (idx >= 0) {
            overrideShiftStatus(idx, newStatus)
        }
    }

    fun updateShiftDetails(
        target: ShiftItem,
        newStatus: ShiftStatus,
        newHotelName: String,
        newStartTime: String,
        newEndTime: String,
    ) {
        val current = _uiState.value.activeReport ?: return
        val idx = current.shifts.indexOfFirst {
            it.shiftDate == target.shiftDate &&
                it.startTime == target.startTime &&
                it.employerQuote == target.employerQuote &&
                it.hotelName == target.hotelName
        }
        if (idx >= 0) {
            updateShiftAtIndex(
                shiftIndex = idx,
                newStatus = newStatus,
                newHotelName = newHotelName,
                newStartTime = newStartTime,
                newEndTime = newEndTime,
            )
        }
    }

    private fun updateShiftAtIndex(
        shiftIndex: Int,
        newStatus: ShiftStatus,
        newHotelName: String,
        newStartTime: String,
        newEndTime: String,
    ) {
        val current = _uiState.value.activeReport ?: return
        if (shiftIndex !in current.shifts.indices) return

        val cutoff = current.bonusSummary.cutoffDate.ifBlank { "2026-09-23" }
        val dailyBonus = current.bonusSummary.dailyBonusTl.takeIf { it > 0 } ?: 150
        val penaltyTl = current.bonusSummary.penaltyPerNoShowTl.takeIf { it > 0 } ?: 600

        val updatedShifts = current.shifts.toMutableList()
        val old = updatedShifts[shiftIndex]
        val cleanStart = newStartTime.trim()
        val cleanEnd = newEndTime.trim()
        val computedHours = DateHelper.calculateHoursBetween(cleanStart, cleanEnd) ?: old.hours
        val updatedItem = DateHelper.normalizeShiftRuleFields(
            old.copy(
                status = newStatus.name,
                hotelName = newHotelName.trim().ifBlank { "Belirtilmemiş" },
                startTime = cleanStart,
                endTime = cleanEnd,
                hours = computedHours,
                manualOverride = true,
            ),
            cutoffDate = cutoff,
        )
        updatedShifts[shiftIndex] = updatedItem

        val updatedSummary = DateHelper.recomputeSummary(updatedShifts, current.summary.aiComment)
        val updatedBonus = DateHelper.recomputeBonusSummary(updatedShifts, cutoff, dailyBonus, penaltyTl)
        val updatedReport = current.copy(
            shifts = updatedShifts,
            summary = updatedSummary,
            bonusSummary = updatedBonus,
        )

        _uiState.update { it.copy(activeReport = updatedReport) }
        viewModelScope.launch {
            repository.saveReport(updatedReport)
            val list = repository.listReports()
            _uiState.update {
                it.copy(
                    savedReports = list,
                    snackbarMessage = "${DateHelper.formatIsoToTrDate(old.shiftDate)} güncellendi.",
                )
            }
        }
    }
}
