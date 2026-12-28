package com.example

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Locale
import java.util.UUID

enum class ThinkingLevel(val apiValue: String, val label: String, val hint: String) {
    XHIGH("XHIGH", "XHIGH", "En derin muhakeme (Önerilen)"),
    HIGH("HIGH", "HIGH", "Yüksek doğruluk"),
    MEDIUM("MEDIUM", "MEDIUM", "Dengeli hız"),
    LOW("LOW", "LOW", "Hızlı analiz"),
}

@Serializable
enum class ShiftStatus(val labelTr: String, val shortTr: String) {
    @SerialName("COMPLETED_OR_ACCEPTED")
    COMPLETED_OR_ACCEPTED("Kabul / Çalışıldı", "Kabul"),

    @SerialName("CANCELED_BY_ME")
    CANCELED_BY_ME("Sen İptal Ettin", "Senin İptalin"),

    @SerialName("CANCELED_BY_EMPLOYER")
    CANCELED_BY_EMPLOYER("İşveren İptal Etti", "İşveren İptali"),

    @SerialName("RESCHEDULED")
    RESCHEDULED("Tarih/Saat Değişti", "Değişti"),

    @SerialName("UNANSWERED")
    UNANSWERED("Cevapsız / Belirsiz", "Belirsiz");

    companion object {
        fun fromRaw(raw: String): ShiftStatus {
            return when (raw.trim().uppercase(Locale.US)) {
                "COMPLETED_OR_ACCEPTED", "ACCEPTED", "COMPLETED" -> COMPLETED_OR_ACCEPTED
                "CANCELED_BY_ME", "CANCELLED_BY_ME" -> CANCELED_BY_ME
                "CANCELED_BY_EMPLOYER", "CANCELLED_BY_EMPLOYER" -> CANCELED_BY_EMPLOYER
                "RESCHEDULED" -> RESCHEDULED
                else -> UNANSWERED
            }
        }
    }
}

@Serializable
enum class ConfidenceLevel(val labelTr: String) {
    @SerialName("HIGH")
    HIGH("Yüksek Güven"),

    @SerialName("MEDIUM")
    MEDIUM("Orta Güven"),

    @SerialName("LOW")
    LOW("Düşük Güven");

    companion object {
        fun fromRaw(raw: String): ConfidenceLevel = when (raw.trim().uppercase(Locale.US)) {
            "HIGH" -> HIGH
            "MEDIUM" -> MEDIUM
            else -> LOW
        }
    }
}

@Serializable
enum class CancelRuleStatus(val labelTr: String, val shortTr: String) {
    @SerialName("COMPLIANT_BEFORE_14")
    COMPLIANT_BEFORE_14("14:00 Öncesi (Uygun)", "Uygun"),

    @SerialName("LATE_AFTER_14")
    LATE_AFTER_14("14:00 Sonrası / Riskli", "14:00 Sonrası"),

    @SerialName("NO_SHOW")
    NO_SHOW("Haber Vermeden Gelmedi", "No-Show"),

    @SerialName("NOT_APPLICABLE")
    NOT_APPLICABLE("Geçerli Değil", "-");

    companion object {
        fun fromRaw(raw: String): CancelRuleStatus = when (raw.trim().uppercase(Locale.US)) {
            "COMPLIANT_BEFORE_14" -> COMPLIANT_BEFORE_14
            "LATE_AFTER_14" -> LATE_AFTER_14
            "NO_SHOW" -> NO_SHOW
            else -> NOT_APPLICABLE
        }
    }
}

enum class ExportLineFormat(val labelTr: String, val example: String) {
    DATE_TIME_HOTEL("Tarih - Saat - Otel", "24.09.2026 Perşembe 09:00-18:00 Otel Adı"),
    HOTEL_DATE_TIME("Otel - Tarih - Saat", "Otel Adı | 24.09.2026 | 09:00-18:00"),
    HOTEL_DATE_ONLY("Otel - Tarih (Saatsiz)", "Otel Adı - 24.09.2026"),
}

@Serializable
data class ParsedMessage(
    val epochMillis: Long,
    val dateIso: String,       // YYYY-MM-DD
    val timeHm: String,        // HH:mm
    val weekdayShort: String,  // Pzt, Sal, Çar, Per, Cum, Cmt, Paz
    val weekdayIndex: Int,     // 0=Pzt .. 6=Paz
    val hourOfDay: Int,        // 0..23
    val sender: String,
    val text: String,
    val isMediaOmitted: Boolean = false,
    val isDeleted: Boolean = false,
)

@Serializable
data class ChatStats(
    val totalMessages: Int = 0,
    val messagesBySender: Map<String, Int> = emptyMap(),
    val mediaCount: Int = 0,
    val deletedCount: Int = 0,
    val avgReplyMinutesMe: Double = 0.0,
    val avgReplyMinutesEmployer: Double = 0.0,
    val peakWeekdayTr: String = "-",
    val peakHourRange: String = "-",
    val hourlyDistribution: List<Int> = List(24) { 0 },
    val weekdayDistribution: List<Int> = List(7) { 0 },
    val firstMessageDate: String = "-",
    val lastMessageDate: String = "-",
    val longestSilenceHours: Double = 0.0,
    val longestSilenceRange: String = "-",
)

data class ParsedChat(
    val sourceFileName: String,
    val messages: List<ParsedMessage>,
    val senders: List<String>,
    val skippedSystemLines: Int,
    val mediaCount: Int,
    val deletedCount: Int,
    val minDateIso: String,
    val maxDateIso: String,
)

@Serializable
data class ShiftSummary(
    @SerialName("total_shifts") val totalShifts: Int = 0,
    @SerialName("accepted_count") val acceptedCount: Int = 0,
    @SerialName("canceled_by_me_count") val canceledByMeCount: Int = 0,
    @SerialName("canceled_by_employer_count") val canceledByEmployerCount: Int = 0,
    @SerialName("rescheduled_count") val rescheduledCount: Int = 0,
    @SerialName("unanswered_count") val unansweredCount: Int = 0,
    @SerialName("total_scheduled_hours") val totalScheduledHours: Double = 0.0,
    @SerialName("total_canceled_hours") val totalCanceledHours: Double = 0.0,
    @SerialName("cancel_rate_pct") val cancelRatePct: Double = 0.0,
    @SerialName("most_canceled_weekday") val mostCanceledWeekday: String = "-",
    @SerialName("longest_work_streak") val longestWorkStreak: Int = 0,
    @SerialName("most_reliable_month") val mostReliableMonth: String = "-",
    @SerialName("worst_cancel_month") val worstCancelMonth: String = "-",
    @SerialName("ai_comment") val aiComment: String = "",
)

@Serializable
data class Milestones(
    @SerialName("first_shift_date") val firstShiftDate: String = "-",
    @SerialName("first_cancel_date") val firstCancelDate: String = "-",
    @SerialName("last_cancel_date") val lastCancelDate: String = "-",
    @SerialName("fastest_cancel_note") val fastestCancelNote: String = "-",
    @SerialName("last_minute_cancel_note") val lastMinuteCancelNote: String = "-",
    @SerialName("longest_streak_range") val longestStreakRange: String = "-",
)

@Serializable
data class BadgeItem(
    val title: String = "",
    val emoji: String = "✨",
    val description: String = "",
    val type: String = "INFO", // GREEN, RED, INFO
)

@Serializable
data class ShiftItem(
    @SerialName("shift_date") val shiftDate: String = "",
    val weekday: String = "",
    @SerialName("start_time") val startTime: String = "",
    @SerialName("end_time") val endTime: String = "",
    val hours: Double = 0.0,
    @SerialName("assigned_at") val assignedAt: String = "",
    val status: String = ShiftStatus.UNANSWERED.name,
    @SerialName("action_at") val actionAt: String = "",
    @SerialName("hours_notice_before_shift") val hoursNoticeBeforeShift: Double? = null,
    @SerialName("employer_quote") val employerQuote: String = "",
    @SerialName("my_reply_quote") val myReplyQuote: String = "",
    val reason: String = "",
    val confidence: String = ConfidenceLevel.MEDIUM.name,
    @SerialName("cancel_reason_category") val cancelReasonCategory: String = "Belirtilmemiş",
    @SerialName("hotel_name") val hotelName: String = "Belirtilmemiş",
    @SerialName("cancel_deadline") val cancelDeadline: String = "",
    @SerialName("cancel_rule_status") val cancelRuleStatus: String = CancelRuleStatus.NOT_APPLICABLE.name,
    @SerialName("is_bonus_eligible") val isBonusEligible: Boolean = false,
    @SerialName("is_penalty_risk") val isPenaltyRisk: Boolean = false,
    val manualOverride: Boolean = false,
) {
    val statusEnum: ShiftStatus
        get() = ShiftStatus.fromRaw(status)

    val confidenceEnum: ConfidenceLevel
        get() = ConfidenceLevel.fromRaw(confidence)

    val cancelRuleStatusEnum: CancelRuleStatus
        get() = CancelRuleStatus.fromRaw(cancelRuleStatus)

    val hasPenaltyRiskBadge: Boolean
        get() = isPenaltyRisk ||
            cancelRuleStatusEnum == CancelRuleStatus.LATE_AFTER_14 ||
            cancelRuleStatusEnum == CancelRuleStatus.NO_SHOW
}

@Serializable
data class BonusSummary(
    @SerialName("cutoff_date") val cutoffDate: String = "2026-09-23",
    @SerialName("daily_bonus_tl") val dailyBonusTl: Int = 150,
    @SerialName("penalty_per_no_show_tl") val penaltyPerNoShowTl: Int = 600,
    @SerialName("worked_days_since_cutoff") val workedDaysSinceCutoff: Int = 0,
    @SerialName("gross_bonus_tl") val grossBonusTl: Int = 0,
    @SerialName("rule_violation_count") val ruleViolationCount: Int = 0,
    @SerialName("violation_dates") val violationDates: List<String> = emptyList(),
    @SerialName("bonus_at_risk") val bonusAtRisk: Boolean = false,
    @SerialName("clean_message_text") val cleanMessageText: String = "",
)

@Serializable
data class GeminiAnalysisPayload(
    val summary: ShiftSummary = ShiftSummary(),
    val milestones: Milestones = Milestones(),
    val badges: List<BadgeItem> = emptyList(),
    val shifts: List<ShiftItem> = emptyList(),
    @SerialName("bonus_summary") val bonusSummary: BonusSummary = BonusSummary(),
)

@Serializable
data class AnalysisReport(
    val id: String = UUID.randomUUID().toString(),
    val createdAtMillis: Long = System.currentTimeMillis(),
    val sourceFileName: String = "",
    val myName: String = "",
    val employerName: String = "",
    val modelUsed: String = "gemini-helium",
    val thinkingLevel: String = "XHIGH",
    val dateRangeLabel: String = "Tüm sohbet",
    val chatStats: ChatStats = ChatStats(),
    val summary: ShiftSummary = ShiftSummary(),
    val milestones: Milestones = Milestones(),
    val badges: List<BadgeItem> = emptyList(),
    val shifts: List<ShiftItem> = emptyList(),
    @SerialName("bonus_summary") val bonusSummary: BonusSummary = BonusSummary(),
)

data class SavedReportMeta(
    val id: String,
    val createdAtMillis: Long,
    val sourceFileName: String,
    val employerName: String,
    val myName: String,
    val totalShifts: Int,
    val canceledByMe: Int,
    val dateRangeLabel: String,
)

enum class ReportTab(val title: String) {
    STORY("Hikâye"),
    CALENDAR("Takvim"),
    CHARTS("Grafikler"),
    LOG("Kayıtlar"),
    BONUS("Liste"),
}

sealed interface AppScreen {
    data object Import : AppScreen
    data object Analyzing : AppScreen
    data class Report(val reportId: String) : AppScreen
}

sealed interface AnalysisError {
    val title: String
    val message: String
    val rawResponse: String?

    data class Http(
        val code: Int,
        override val title: String,
        override val message: String,
        override val rawResponse: String? = null,
    ) : AnalysisError

    data class Timeout(
        override val title: String = "Zaman Aşımı",
        override val message: String = "Derin düşünme (XHIGH) 15 dakikayı aştı. Daha dar bir tarih aralığı veya HIGH/MEDIUM seviyesi deneyebilirsin.",
        override val rawResponse: String? = null,
    ) : AnalysisError

    data class Parse(
        override val title: String = "JSON Ayrıştırma Hatası",
        override val message: String = "Modelden dönen yanıt beklenen formatta değil. Ham yanıtı inceleyebilir veya yeniden deneyebilirsin.",
        override val rawResponse: String? = null,
    ) : AnalysisError

    data class Network(
        override val title: String = "Bağlantı Hatası",
        override val message: String,
        override val rawResponse: String? = null,
    ) : AnalysisError
}

/**
 * API 24+ safe date helper using pure integer Julian Day calculations (no java.time desugaring required).
 */
object DateHelper {
    val WEEKDAYS_SHORT = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
    val WEEKDAYS_FULL = listOf("Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi", "Pazar")
    val MONTHS_TR = listOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"
    )
    val MONTHS_SHORT_TR = listOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"
    )

    data class Ymd(val year: Int, val month: Int, val day: Int) : Comparable<Ymd> {
        override fun compareTo(other: Ymd): Int {
            if (year != other.year) return year - other.year
            if (month != other.month) return month - other.month
            return day - other.day
        }

        fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

        fun toDisplayTr(): String {
            val mName = MONTHS_SHORT_TR.getOrElse(month - 1) { month.toString() }
            return "$day $mName $year"
        }

        fun toEpochDay(): Long = toJulianDay(year, month, day)

        fun weekdayIndexMondayZero(): Int {
            // Julian day 0 is Monday in (jd % 7) offset check: 2026-12-28 is Monday
            val jd = toJulianDay(year, month, day)
            return ((jd % 7 + 7) % 7).toInt()
        }

        fun weekdayShort(): String = WEEKDAYS_SHORT[weekdayIndexMondayZero()]
        fun weekdayFull(): String = WEEKDAYS_FULL[weekdayIndexMondayZero()]
    }

    fun toJulianDay(y: Int, m: Int, d: Int): Long {
        val a = (14 - m) / 12
        val yr = y + 4800 - a
        val mo = m + 12 * a - 3
        return (d + (153 * mo + 2) / 5 + 365 * yr + yr / 4 - yr / 100 + yr / 400 - 32045).toLong()
    }

    fun parseIso(iso: String): Ymd? {
        val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})").find(iso.trim()) ?: return null
        val y = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        val d = match.groupValues[3].toIntOrNull() ?: return null
        if (m !in 1..12 || d !in 1..31) return null
        return Ymd(y, m, d)
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val m = MONTHS_TR.getOrElse(month - 1) { month.toString() }
        return "$m $year"
    }

    fun formatYearMonthKey(year: Int, month: Int): String =
        String.format(Locale.US, "%04d-%02d", year, month)

    fun formatYearMonthLabel(ym: String): String {
        val parts = ym.split("-")
        if (parts.size != 2) return ym
        val y = parts[0].toIntOrNull() ?: return ym
        val m = parts[1].toIntOrNull() ?: return ym
        return "${MONTHS_SHORT_TR.getOrElse(m - 1) { parts[1] }} ${y % 100}"
    }

    fun toUtcEpochMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 0): Long {
        // Epoch day offset from 1970-01-01 (JD = 2440588)
        val daysSinceEpoch = toJulianDay(year, month, day) - 2440588L
        return daysSinceEpoch * 86_400_000L + (hour * 3600L + minute * 60L + second) * 1000L
    }

    fun formatIsoToTrDate(iso: String): String {
        val ymd = parseIso(iso) ?: return iso.ifBlank { "-" }
        return "${ymd.day} ${MONTHS_SHORT_TR.getOrElse(ymd.month - 1) { "" }} ${ymd.year}"
    }

    fun formatDurationMinutes(minutes: Double): String {
        if (minutes <= 0.0) return "-"
        return when {
            minutes < 60.0 -> "${minutes.toInt()} dk"
            minutes < 1440.0 -> {
                val h = (minutes / 60.0).toInt()
                val m = (minutes % 60.0).toInt()
                if (m == 0) "${h} sa" else "${h} sa ${m} dk"
            }
            else -> {
                val d = (minutes / 1440.0).toInt()
                val h = ((minutes % 1440.0) / 60.0).toInt()
                if (h == 0) "${d} gün" else "${d} gün ${h} sa"
            }
        }
    }

    fun formatNoticeHours(hours: Double?): String {
        if (hours == null) return "Bilinmiyor"
        return when {
            hours < 0 -> "${String.format(Locale.US, "%.1f", -hours)} sa geç"
            hours < 1.0 -> "${(hours * 60).toInt()} dk önce"
            hours < 48.0 -> "${String.format(Locale.US, "%.1f", hours)} sa önce"
            else -> "${String.format(Locale.US, "%.1f", hours / 24.0)} gün önce"
        }
    }

    fun formatDateTimeDisplay(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed == "-") return "-"
        val m = Regex("(\\d{4}-\\d{2}-\\d{2})[T ](\\d{2}:\\d{2})").find(trimmed)
        if (m != null) {
            val d = parseIso(m.groupValues[1])
            return if (d != null) "${d.toDisplayTr()} ${d.weekdayShort()}, ${m.groupValues[2]}" else trimmed
        }
        val dOnly = parseIso(trimmed)
        return if (dOnly != null) "${dOnly.toDisplayTr()} ${dOnly.weekdayShort()}" else trimmed
    }

    fun formatMillisToTrDateTime(millis: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(java.util.Calendar.YEAR)
        val mo = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
        val min = cal.get(java.util.Calendar.MINUTE)
        return String.format(
            Locale.US,
            "%d %s %d, %02d:%02d",
            d,
            MONTHS_SHORT_TR.getOrElse(mo - 1) { mo.toString() },
            y,
            h,
            min,
        )
    }

    fun formatHoursOneDecimal(h: Double): String {
        return if (h % 1.0 == 0.0) "${h.toInt()} sa"
        else String.format(Locale.US, "%.1f sa", h)
    }

    fun recomputeSummary(shifts: List<ShiftItem>, existingAiComment: String): ShiftSummary {
        val total = shifts.size
        val accepted = shifts.count { it.statusEnum == ShiftStatus.COMPLETED_OR_ACCEPTED }
        val canceledMe = shifts.count { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
        val canceledEmp = shifts.count { it.statusEnum == ShiftStatus.CANCELED_BY_EMPLOYER }
        val rescheduled = shifts.count { it.statusEnum == ShiftStatus.RESCHEDULED }
        val unanswered = shifts.count { it.statusEnum == ShiftStatus.UNANSWERED }

        val totalHours = shifts.sumOf { it.hours.coerceAtLeast(0.0) }
        val canceledHours = shifts
            .filter { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
            .sumOf { it.hours.coerceAtLeast(0.0) }
        val rate = if (total > 0) (canceledMe * 100.0 / total) else 0.0

        val weekdayCancels = shifts
            .filter { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
            .groupingBy {
                parseIso(it.shiftDate)?.weekdayFull() ?: it.weekday.ifBlank { "Bilinmiyor" }
            }
            .eachCount()
        val mostCanceledWeekday = weekdayCancels.maxByOrNull { it.value }?.key ?: "-"

        // Longest accepted streak
        val acceptedDays = shifts
            .filter { it.statusEnum == ShiftStatus.COMPLETED_OR_ACCEPTED }
            .mapNotNull { parseIso(it.shiftDate)?.toEpochDay() }
            .distinct()
            .sorted()
        var bestStreak = 0
        var curStreak = 0
        var prevDay: Long? = null
        for (day in acceptedDays) {
            curStreak = if (prevDay != null && day == prevDay + 1) curStreak + 1 else 1
            if (curStreak > bestStreak) bestStreak = curStreak
            prevDay = day
        }

        val byMonth = shifts.groupBy { it.shiftDate.take(7) }.filterKeys { it.length == 7 }
        val mostReliableMonth = byMonth
            .filter { it.value.isNotEmpty() }
            .minByOrNull { (_, list) ->
                list.count { it.statusEnum == ShiftStatus.CANCELED_BY_ME }.toDouble() / list.size
            }?.key?.let { formatYearMonthLabel(it) } ?: "-"
        val worstCancelMonth = byMonth
            .filter { (_, list) -> list.any { it.statusEnum == ShiftStatus.CANCELED_BY_ME } }
            .maxByOrNull { (_, list) ->
                list.count { it.statusEnum == ShiftStatus.CANCELED_BY_ME }
            }?.key?.let { formatYearMonthLabel(it) } ?: "-"

        return ShiftSummary(
            totalShifts = total,
            acceptedCount = accepted,
            canceledByMeCount = canceledMe,
            canceledByEmployerCount = canceledEmp,
            rescheduledCount = rescheduled,
            unansweredCount = unanswered,
            totalScheduledHours = totalHours,
            totalCanceledHours = canceledHours,
            cancelRatePct = rate,
            mostCanceledWeekday = mostCanceledWeekday,
            longestWorkStreak = bestStreak,
            mostReliableMonth = mostReliableMonth,
            worstCancelMonth = worstCancelMonth,
            aiComment = existingAiComment,
        )
    }

    fun fromJulianDay(jd: Long): Ymd {
        val f = jd + 1401 + (((4 * jd + 274277) / 146097) * 3) / 4 - 38
        val e = 4 * f + 3
        val g = (e % 1461) / 4
        val h = 5 * g + 2
        val d = ((h % 153) / 5 + 1).toInt()
        val m = (((h / 153 + 2) % 12) + 1).toInt()
        val y = (e / 1461 - 4716 + (12 + 2 - m) / 12).toInt()
        return Ymd(y, m, d)
    }

    fun previousDayIso(iso: String): String? {
        val ymd = parseIso(iso) ?: return null
        return fromJulianDay(ymd.toEpochDay() - 1).toIso()
    }

    fun computeCancelDeadline(shiftDateIso: String): String {
        val prev = previousDayIso(shiftDateIso) ?: return ""
        return "$prev 14:00"
    }

    fun formatIsoToDotDate(iso: String): String {
        val ymd = parseIso(iso) ?: return iso
        return String.format(Locale.US, "%02d.%02d.%04d", ymd.day, ymd.month, ymd.year)
    }

    private fun extractDateTimeComparable(raw: String): String? {
        val m = Regex("(\\d{4}-\\d{2}-\\d{2})[T ](\\d{2}:\\d{2})").find(raw.trim()) ?: return null
        return "${m.groupValues[1]} ${m.groupValues[2]}"
    }

    fun calculateHoursBetween(startHm: String, endHm: String): Double? {
        val sm = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(startHm.trim()) ?: return null
        val em = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(endHm.trim()) ?: return null
        val startMin = sm.groupValues[1].toInt() * 60 + sm.groupValues[2].toInt()
        var endMin = em.groupValues[1].toInt() * 60 + em.groupValues[2].toInt()
        if (endMin < startMin) endMin += 24 * 60
        return (endMin - startMin) / 60.0
    }

    fun evaluateCancelRule(shift: ShiftItem): CancelRuleStatus {
        // Keep NO_SHOW if model or user explicitly detected no-show
        if (shift.cancelRuleStatusEnum == CancelRuleStatus.NO_SHOW &&
            shift.statusEnum == ShiftStatus.CANCELED_BY_ME
        ) {
            return CancelRuleStatus.NO_SHOW
        }
        if (shift.statusEnum != ShiftStatus.CANCELED_BY_ME) {
            return CancelRuleStatus.NOT_APPLICABLE
        }
        val deadline = shift.cancelDeadline.ifBlank { computeCancelDeadline(shift.shiftDate) }
        val actionComparable = extractDateTimeComparable(shift.actionAt)
        val deadlineComparable = extractDateTimeComparable(deadline)
        return when {
            actionComparable != null && deadlineComparable != null -> {
                if (actionComparable <= deadlineComparable) CancelRuleStatus.COMPLIANT_BEFORE_14
                else CancelRuleStatus.LATE_AFTER_14
            }
            shift.cancelRuleStatusEnum != CancelRuleStatus.NOT_APPLICABLE -> shift.cancelRuleStatusEnum
            else -> CancelRuleStatus.NOT_APPLICABLE
        }
    }

    fun normalizeShiftRuleFields(shift: ShiftItem, cutoffDate: String = "2026-09-23"): ShiftItem {
        val deadline = shift.cancelDeadline.ifBlank { computeCancelDeadline(shift.shiftDate) }
        val resolvedRule = evaluateCancelRule(shift.copy(cancelDeadline = deadline))
        val eligible = shift.statusEnum == ShiftStatus.COMPLETED_OR_ACCEPTED &&
            shift.shiftDate.isNotBlank() && shift.shiftDate >= cutoffDate
        val penaltyRisk = shift.statusEnum == ShiftStatus.CANCELED_BY_ME &&
            (resolvedRule == CancelRuleStatus.LATE_AFTER_14 || resolvedRule == CancelRuleStatus.NO_SHOW)
        val hotel = shift.hotelName.trim().ifBlank { "Belirtilmemiş" }
        val weekday = shift.weekday.ifBlank { parseIso(shift.shiftDate)?.weekdayFull().orEmpty() }
        return shift.copy(
            weekday = weekday,
            hotelName = hotel,
            cancelDeadline = deadline,
            cancelRuleStatus = resolvedRule.name,
            isBonusEligible = eligible,
            isPenaltyRisk = penaltyRisk,
        )
    }

    fun buildCleanExportText(
        shifts: List<ShiftItem>,
        format: ExportLineFormat,
        includeTotalFooter: Boolean = false,
    ): String {
        val sorted = shifts.sortedWith(compareBy({ it.shiftDate }, { it.startTime }))
        val lines = sorted.map { shift ->
            val dotDate = formatIsoToDotDate(shift.shiftDate)
            val weekday = shift.weekday.ifBlank { parseIso(shift.shiftDate)?.weekdayFull().orEmpty() }
            val timeRange = when {
                shift.startTime.isNotBlank() && shift.endTime.isNotBlank() -> "${shift.startTime.trim()}-${shift.endTime.trim()}"
                shift.startTime.isNotBlank() -> shift.startTime.trim()
                shift.endTime.isNotBlank() -> shift.endTime.trim()
                else -> "-"
            }
            val hotel = shift.hotelName.trim().ifBlank { "Belirtilmemiş" }

            when (format) {
                ExportLineFormat.DATE_TIME_HOTEL -> "$dotDate $weekday $timeRange $hotel".trim()
                ExportLineFormat.HOTEL_DATE_TIME -> "$hotel | $dotDate | $timeRange"
                ExportLineFormat.HOTEL_DATE_ONLY -> "$hotel - $dotDate"
            }
        }
        return if (includeTotalFooter && lines.isNotEmpty()) {
            (lines + "Toplam: ${lines.size} gün").joinToString("\n")
        } else {
            lines.joinToString("\n")
        }
    }

    fun recomputeBonusSummary(
        shifts: List<ShiftItem>,
        cutoffDate: String = "2026-09-23",
        dailyBonusTl: Int = 150,
        penaltyPerNoShowTl: Int = 600,
    ): BonusSummary {
        val normalizedCutoff = cutoffDate.takeIf { parseIso(it) != null } ?: "2026-09-23"
        val workedEligible = shifts
            .filter { it.statusEnum == ShiftStatus.COMPLETED_OR_ACCEPTED && it.shiftDate >= normalizedCutoff }
            .sortedWith(compareBy({ it.shiftDate }, { it.startTime }))

        val violations = shifts
            .filter {
                it.shiftDate >= normalizedCutoff &&
                    (it.cancelRuleStatusEnum == CancelRuleStatus.LATE_AFTER_14 ||
                        it.cancelRuleStatusEnum == CancelRuleStatus.NO_SHOW ||
                        it.isPenaltyRisk)
            }
            .sortedBy { it.shiftDate }

        val workedCount = workedEligible.size
        val violationDates = violations.map { it.shiftDate }.distinct()
        return BonusSummary(
            cutoffDate = normalizedCutoff,
            dailyBonusTl = dailyBonusTl,
            penaltyPerNoShowTl = penaltyPerNoShowTl,
            workedDaysSinceCutoff = workedCount,
            grossBonusTl = workedCount * dailyBonusTl,
            ruleViolationCount = violations.size,
            violationDates = violationDates,
            bonusAtRisk = violations.isNotEmpty(),
            cleanMessageText = buildCleanExportText(
                shifts = workedEligible,
                format = ExportLineFormat.DATE_TIME_HOTEL,
                includeTotalFooter = false,
            ),
        )
    }
}
