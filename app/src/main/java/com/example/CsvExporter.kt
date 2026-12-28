package com.example

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.util.Locale

object CsvExporter {

    fun buildCsvContent(report: AnalysisReport): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel / Numbers open Turkish characters correctly
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "Vardiya Tarihi",
                "Gün",
                "Otel Adı",
                "Başlangıç",
                "Bitiş",
                "Süre (Saat)",
                "Yazıldığı Tarih",
                "Durum",
                "İptal/Cevap Tarihi",
                "İptal Limiti (14:00)",
                "Kural Durumu",
                "Prim Kapsamında mı",
                "Kaç Saat Önce",
                "İptal Nedeni Kategorisi",
                "Güven",
                "İşveren Alıntısı",
                "Senin Cevabın",
                "Gerekçe",
                "Manuel Düzeltme"
            ).joinToString(";") { escapeCsv(it) }
        )

        report.shifts
            .sortedWith(compareBy({ it.shiftDate }, { it.startTime }))
            .forEach { shift ->
                val noticeText = shift.hoursNoticeBeforeShift?.let {
                    String.format(Locale.US, "%.1f", it)
                } ?: ""
                val deadline = shift.cancelDeadline.ifBlank {
                    DateHelper.computeCancelDeadline(shift.shiftDate)
                }
                sb.appendLine(
                    listOf(
                        shift.shiftDate,
                        shift.weekday.ifBlank { DateHelper.parseIso(shift.shiftDate)?.weekdayFull() ?: "" },
                        shift.hotelName.ifBlank { "Belirtilmemiş" },
                        shift.startTime,
                        shift.endTime,
                        String.format(Locale.US, "%.1f", shift.hours),
                        shift.assignedAt,
                        shift.statusEnum.labelTr,
                        shift.actionAt,
                        deadline,
                        shift.cancelRuleStatusEnum.labelTr,
                        if (shift.isBonusEligible) "Evet" else "Hayır",
                        noticeText,
                        shift.cancelReasonCategory,
                        shift.confidenceEnum.labelTr,
                        shift.employerQuote,
                        shift.myReplyQuote,
                        shift.reason,
                        if (shift.manualOverride) "Evet" else "Hayır"
                    ).joinToString(";") { escapeCsv(it) }
                )
            }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r\n", " ").replace('\n', ' ').replace("\"", "\"\"")
        return "\"$clean\""
    }

    fun shareCsv(context: Context, report: AnalysisReport): Result<Unit> {
        return runCatching {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = report.employerName
                .replace(Regex("[^a-zA-Z0-9çğıöşüÇĞİÖŞÜ_-]"), "_")
                .take(24)
                .ifBlank { "vardiya" }
            val file = File(exportDir, "vardiya_rapor_${safeName}.csv")
            file.writeText(buildCsvContent(report), Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Vardiya Özeti Raporu - ${report.employerName}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "CSV Raporunu Paylaş"))
        }
    }

    fun sharePlainSummary(context: Context, report: AnalysisReport) {
        val s = report.summary
        val text = buildString {
            appendLine("📊 Vardiya Özeti — ${report.employerName}")
            appendLine("Tarih aralığı: ${report.dateRangeLabel}")
            appendLine("• Toplam yazılan vardiya: ${s.totalShifts} (${DateHelper.formatHoursOneDecimal(s.totalScheduledHours)})")
            appendLine("• Kabul / çalışılan: ${s.acceptedCount}")
            appendLine("• Senin iptalin: ${s.canceledByMeCount} (%${String.format(Locale.US, "%.1f", s.cancelRatePct)})")
            appendLine("• İşveren iptali: ${s.canceledByEmployerCount}")
            appendLine("• Değişen: ${s.rescheduledCount}")
            appendLine("• En çok iptal günü: ${s.mostCanceledWeekday}")
            if (s.aiComment.isNotBlank()) {
                appendLine()
                appendLine("💬 \"${s.aiComment}\"")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Özeti Paylaş"))
    }
}
