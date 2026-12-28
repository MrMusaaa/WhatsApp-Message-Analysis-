package com.example

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import java.util.zip.ZipInputStream

object WhatsAppParser {

    // Invisible directional / BOM Unicode markers commonly emitted by WhatsApp exports
    private val INVISIBLE_CHARS_REGEX = Regex("[\\u200E\\u200F\\u202A-\\u202E\\u202F\\u2066-\\u2069\\uFEFF]")

    // Android Turkish/EU: "28.12.2026 14:35 - Sender: Msg" or "28/12/2026, 14:35 - Sender: Msg"
    // Also supports 2-digit years and optional AM/PM (ÖÖ/ÖS)
    private val ANDROID_LINE_REGEX = Regex(
        """^(\d{1,2})[./-](\d{1,2})[./-](\d{2,4})[,\s]+(\d{1,2}):(\d{2})(?::(\d{2}))?(?:\s*([AaPp][Mm]|ÖÖ|ÖS|öö|ös))?\s*[-–—]\s*(.+)$"""
    )

    // iPhone: "[28.12.2026 14:35:10] Sender: Msg" or "[28/12/26, 14:35:10] Sender: Msg"
    private val IPHONE_LINE_REGEX = Regex(
        """^\[(\d{1,2})[./-](\d{1,2})[./-](\d{2,4})[,\s]+(\d{1,2}):(\d{2})(?::(\d{2}))?(?:\s*([AaPp][Mm]|ÖÖ|ÖS|öö|ös))?]\s*(.+)$"""
    )

    private val SYSTEM_PATTERNS = listOf(
        "uçtan uca şifrelidir",
        "end-to-end encrypted",
        "grubu oluşturdu",
        "created group",
        "bu gruba katıldınız",
        "sizi ekledi",
        "kişisini ekledi",
        "kişisini çıkardı",
        "gruptan ayrıldı",
        "güvenlik kodunuz değişti",
        "security code changed",
        "mesajlar artık",
        "disappearing messages",
        "süreli mesajlar",
        "konu değiştirildi",
        "simgesini değiştirdi",
        "açıklamasını değiştirdi",
        "grup ayarlarını değiştirdi",
        "işletme hesabı",
        "business account",
        "arama kaydı",
        "görüntülü arama",
        "sesli arama",
        "cevapsız sesli arama",
        "cevapsız görüntülü arama",
        "missed voice call",
        "missed video call",
        "bu sohbet artık",
        "numara değiştirildi",
        "changed their phone number",
    )

    private val MEDIA_PATTERNS = listOf(
        "<medya dahil edilmedi>",
        "<media omitted>",
        "görüntü dahil edilmedi",
        "video dahil edilmedi",
        "ses dahil edilmedi",
        "belge dahil edilmedi",
        "çıkartma dahil edilmedi",
        "gif dahil edilmedi",
        "image omitted",
        "video omitted",
        "audio omitted",
        "sticker omitted",
        "document omitted",
    )

    private val DELETED_PATTERNS = listOf(
        "bu mesaj silindi",
        "bu mesajı sildiniz",
        "this message was deleted",
        "you deleted this message",
    )

    fun readChatFromUri(context: Context, uri: Uri): Result<ParsedChat> {
        return runCatching {
            val fileName = queryDisplayName(context, uri) ?: "whatsapp_sohbet.txt"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IllegalArgumentException("Dosya okunamadı.")

            val text = if (isZipData(fileName, bytes)) {
                extractTextFromZip(ByteArrayInputStream(bytes))
                    ?: throw IllegalArgumentException("ZIP arşivinin içinde .txt sohbet dosyası bulunamadı.")
            } else {
                bytes.toString(Charsets.UTF_8)
            }

            parseText(text, fileName)
        }
    }

    private fun isZipData(fileName: String, bytes: ByteArray): Boolean {
        if (fileName.lowercase(Locale.US).endsWith(".zip")) return true
        return bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte())
    }

    private fun extractTextFromZip(input: InputStream): String? {
        ZipInputStream(input).use { zis ->
            var fallbackText: String? = null
            var entry = zis.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase(Locale.US)
                if (!entry.isDirectory && lower.endsWith(".txt")) {
                    val content = zis.readBytes().toString(Charsets.UTF_8)
                    if (lower.contains("_chat") || lower.contains("whatsapp")) {
                        return content
                    }
                    if (fallbackText == null || content.length > fallbackText.length) {
                        fallbackText = content
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
            return fallbackText
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment
    }

    fun parseText(rawText: String, sourceFileName: String = "sohbet.txt"): ParsedChat {
        val cleaned = rawText.replace("\r\n", "\n").replace("\r", "\n")
        val reader = BufferedReader(InputStreamReader(ByteArrayInputStream(cleaned.toByteArray(Charsets.UTF_8)), Charsets.UTF_8))

        val messages = mutableListOf<ParsedMessage>()
        val senderCounts = linkedMapOf<String, Int>()
        var skippedSystem = 0
        var mediaCount = 0
        var deletedCount = 0

        // First quick pass to guess day-first vs month-first date ordering
        val preferDayFirst = detectDayFirst(cleaned)

        var line: String?
        while (reader.readLine().also { line = it } != null) {
            val sanitized = cleanInvisible(line ?: "")
            val trimmed = sanitized.trimStart()

            val headerMatch = ANDROID_LINE_REGEX.matchEntire(trimmed)
                ?: IPHONE_LINE_REGEX.matchEntire(trimmed)

            if (headerMatch != null) {
                val p1 = headerMatch.groupValues[1].toIntOrNull() ?: continue
                val p2 = headerMatch.groupValues[2].toIntOrNull() ?: continue
                var year = headerMatch.groupValues[3].toIntOrNull() ?: continue
                if (year < 100) year += 2000

                val (day, month) = resolveDayMonth(p1, p2, preferDayFirst)
                if (month !in 1..12 || day !in 1..31) continue

                var hour = headerMatch.groupValues[4].toIntOrNull() ?: continue
                val minute = headerMatch.groupValues[5].toIntOrNull() ?: continue
                val second = headerMatch.groupValues[6].toIntOrNull() ?: 0
                val amPm = headerMatch.groupValues[7].lowercase(Locale.US)

                if (amPm == "pm" || amPm == "ös") {
                    if (hour < 12) hour += 12
                } else if (amPm == "am" || amPm == "öö") {
                    if (hour == 12) hour = 0
                }
                if (hour !in 0..23 || minute !in 0..59) continue

                val body = headerMatch.groupValues[8]
                val colonIdx = body.indexOf(": ")
                if (colonIdx <= 0) {
                    // System message without "Sender: Message"
                    skippedSystem++
                    continue
                }

                val sender = cleanInvisible(body.substring(0, colonIdx)).trim()
                val text = cleanInvisible(body.substring(colonIdx + 2)).trim()

                if (sender.isEmpty() || isSystemMessage(sender, text)) {
                    skippedSystem++
                    continue
                }

                val lowerText = text.lowercase(Locale.forLanguageTag("tr"))
                val isMedia = MEDIA_PATTERNS.any { lowerText.contains(it) }
                val isDeleted = DELETED_PATTERNS.any { lowerText.contains(it) }
                if (isMedia) mediaCount++
                if (isDeleted) deletedCount++

                val ymd = DateHelper.Ymd(year, month, day)
                val epochMillis = DateHelper.toUtcEpochMillis(year, month, day, hour, minute, second)
                val timeHm = String.format(Locale.US, "%02d:%02d", hour, minute)

                messages.add(
                    ParsedMessage(
                        epochMillis = epochMillis,
                        dateIso = ymd.toIso(),
                        timeHm = timeHm,
                        weekdayShort = ymd.weekdayShort(),
                        weekdayIndex = ymd.weekdayIndexMondayZero(),
                        hourOfDay = hour,
                        sender = sender,
                        text = text,
                        isMediaOmitted = isMedia,
                        isDeleted = isDeleted,
                    )
                )
                senderCounts[sender] = (senderCounts[sender] ?: 0) + 1
            } else {
                // Multi-line continuation of previous message
                if (messages.isNotEmpty() && sanitized.isNotBlank()) {
                    val prev = messages.last()
                    messages[messages.lastIndex] = prev.copy(text = "${prev.text}\n$sanitized")
                }
            }
        }

        val sortedSenders = senderCounts.entries
            .sortedByDescending { it.value }
            .map { it.key }

        val minDate = messages.minByOrNull { it.dateIso }?.dateIso ?: ""
        val maxDate = messages.maxByOrNull { it.dateIso }?.dateIso ?: ""

        return ParsedChat(
            sourceFileName = sourceFileName,
            messages = messages,
            senders = sortedSenders,
            skippedSystemLines = skippedSystem,
            mediaCount = mediaCount,
            deletedCount = deletedCount,
            minDateIso = minDate,
            maxDateIso = maxDate,
        )
    }

    private fun cleanInvisible(input: String): String =
        INVISIBLE_CHARS_REGEX.replace(input, "")

    private fun isSystemMessage(sender: String, text: String): Boolean {
        val combined = "$sender $text".lowercase(Locale.forLanguageTag("tr"))
        if (combined.contains("uçtan uca şifrelidir") || combined.contains("end-to-end encrypted")) {
            return true
        }
        return SYSTEM_PATTERNS.any { text.lowercase(Locale.forLanguageTag("tr")).contains(it) }
    }

    private fun detectDayFirst(text: String): Boolean {
        val sampleLines = text.lineSequence().take(400)
        var dayFirstHits = 0
        var monthFirstHits = 0
        for (raw in sampleLines) {
            val line = cleanInvisible(raw).trimStart()
            val m = ANDROID_LINE_REGEX.matchEntire(line) ?: IPHONE_LINE_REGEX.matchEntire(line) ?: continue
            val a = m.groupValues[1].toIntOrNull() ?: continue
            val b = m.groupValues[2].toIntOrNull() ?: continue
            if (a > 12 && b <= 12) dayFirstHits++
            if (b > 12 && a <= 12) monthFirstHits++
        }
        return dayFirstHits >= monthFirstHits
    }

    private fun resolveDayMonth(p1: Int, p2: Int, preferDayFirst: Boolean): Pair<Int, Int> {
        return when {
            p1 > 12 && p2 <= 12 -> p1 to p2
            p2 > 12 && p1 <= 12 -> p2 to p1
            preferDayFirst -> p1 to p2
            else -> p2 to p1
        }
    }

    fun filterMessages(
        messages: List<ParsedMessage>,
        startDateIso: String?,
        endDateIso: String?,
    ): List<ParsedMessage> {
        val start = startDateIso?.takeIf { it.isNotBlank() }
        val end = endDateIso?.takeIf { it.isNotBlank() }
        return messages.filter { msg ->
            val afterStart = start == null || msg.dateIso >= start
            val beforeEnd = end == null || msg.dateIso <= end
            afterStart && beforeEnd
        }
    }

    fun computeStats(
        messages: List<ParsedMessage>,
        myName: String,
        employerName: String,
    ): ChatStats {
        if (messages.isEmpty()) return ChatStats()

        val bySender = messages.groupingBy { it.sender }.eachCount()
        val hourly = IntArray(24)
        val weekday = IntArray(7)

        var mediaCount = 0
        var deletedCount = 0

        val myReplies = mutableListOf<Double>()
        val empReplies = mutableListOf<Double>()
        var longestSilenceMillis = 0L
        var silenceStartDate = "-"
        var silenceEndDate = "-"

        val sorted = messages.sortedBy { it.epochMillis }
        var prev: ParsedMessage? = null

        for (msg in sorted) {
            if (msg.hourOfDay in 0..23) hourly[msg.hourOfDay]++
            if (msg.weekdayIndex in 0..6) weekday[msg.weekdayIndex]++
            if (msg.isMediaOmitted) mediaCount++
            if (msg.isDeleted) deletedCount++

            if (prev != null) {
                val diffMillis = msg.epochMillis - prev.epochMillis
                if (diffMillis > longestSilenceMillis) {
                    longestSilenceMillis = diffMillis
                    silenceStartDate = prev.dateIso
                    silenceEndDate = msg.dateIso
                }

                // Reply time only counted when sender flips and gap is <= 48 hours
                val diffMin = diffMillis / 60_000.0
                if (prev.sender != msg.sender && diffMin in 0.0..2880.0) {
                    if (msg.sender == myName && prev.sender == employerName) {
                        myReplies.add(diffMin)
                    } else if (msg.sender == employerName && prev.sender == myName) {
                        empReplies.add(diffMin)
                    }
                }
            }
            prev = msg
        }

        val peakWeekdayIdx = weekday.indices.maxByOrNull { weekday[it] } ?: 0
        val peakHour = hourly.indices.maxByOrNull { hourly[it] } ?: 0
        val peakHourRange = String.format(Locale.US, "%02d:00–%02d:00", peakHour, (peakHour + 1) % 24)

        val silenceHours = longestSilenceMillis / 3_600_000.0
        val silenceRange = if (silenceStartDate != "-" && silenceEndDate != "-") {
            "${DateHelper.formatIsoToTrDate(silenceStartDate)} → ${DateHelper.formatIsoToTrDate(silenceEndDate)}"
        } else "-"

        return ChatStats(
            totalMessages = sorted.size,
            messagesBySender = bySender,
            mediaCount = mediaCount,
            deletedCount = deletedCount,
            avgReplyMinutesMe = if (myReplies.isNotEmpty()) myReplies.average() else 0.0,
            avgReplyMinutesEmployer = if (empReplies.isNotEmpty()) empReplies.average() else 0.0,
            peakWeekdayTr = DateHelper.WEEKDAYS_FULL[peakWeekdayIdx],
            peakHourRange = peakHourRange,
            hourlyDistribution = hourly.toList(),
            weekdayDistribution = weekday.toList(),
            firstMessageDate = sorted.first().dateIso,
            lastMessageDate = sorted.last().dateIso,
            longestSilenceHours = silenceHours,
            longestSilenceRange = silenceRange,
        )
    }

    /**
     * Normalizes messages for Gemini with exact ISO date, Turkish weekday short name, HH:mm, and role tag.
     * Example: [2026-12-28 Pzt 14:35] [ISVEREN] Patron: Yarın 10-18 yazıyorum
     */
    fun formatForGemini(
        messages: List<ParsedMessage>,
        myName: String,
        employerName: String,
    ): String {
        val sb = StringBuilder(messages.size * 80)
        for (msg in messages) {
            val role = when (msg.sender) {
                employerName -> "ISVEREN"
                myName -> "BEN"
                else -> "DIGER"
            }
            val marker = when {
                msg.isDeleted -> " [SILINMIS]"
                msg.isMediaOmitted -> " [MEDYA]"
                else -> ""
            }
            sb.append('[')
                .append(msg.dateIso)
                .append(' ')
                .append(msg.weekdayShort)
                .append(' ')
                .append(msg.timeHm)
                .append("] [")
                .append(role)
                .append("] ")
                .append(msg.sender)
                .append(':')
                .append(marker)
                .append(' ')
                .append(msg.text.replace('\n', ' '))
                .append('\n')
        }
        return sb.toString()
    }

    fun estimateTokens(charCount: Int): Int =
        if (charCount <= 0) 0 else kotlin.math.ceil(charCount / 3.5).toInt()
}
