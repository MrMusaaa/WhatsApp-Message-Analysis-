package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object SummaryCardRenderer {

    fun renderAndShare(context: Context, report: AnalysisReport): Result<Unit> {
        return runCatching {
            val bitmap = renderSummaryBitmap(context, report)
            val shareDir = File(context.cacheDir, "shares").apply { mkdirs() }
            val file = File(shareDir, "vardiya_ozeti_kart.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
            }
            bitmap.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Vardiya Özeti Kartım")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Özet Kartını Paylaş"))
        }
    }

    private fun renderSummaryBitmap(context: Context, report: AnalysisReport): Bitmap {
        val w = 1080
        val h = 1920
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayTf = ResourcesCompat.getFont(context, R.font.space_grotesk) ?: Typeface.DEFAULT_BOLD
        val bodyTf = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT

        // Deep obsidian + emerald/violet aurora gradient background
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#0B1B2B"), Color.parseColor("#09090F"), Color.parseColor("#2A124C")),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle emerald top glow orb
        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 52, 211, 153)
        }
        canvas.drawCircle(920f, 260f, 340f, orbPaint)
        val orbViolet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 139, 92, 246)
        }
        canvas.drawCircle(160f, 1580f, 380f, orbViolet)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 36f
            typeface = Typeface.create(displayTf, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("VARDİYA ÖZETİ", 84f, 138f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B4B7C9")
            textSize = 34f
            typeface = bodyTf
        }
        canvas.drawText("${report.employerName}  •  ${report.dateRangeLabel}", 84f, 198f, subPaint)

        val s = report.summary
        val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 168f
            typeface = Typeface.create(displayTf, Typeface.BOLD)
        }
        canvas.drawText("${s.totalShifts}", 84f, 430f, heroNumPaint)

        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F6FA")
            textSize = 52f
            typeface = Typeface.create(displayTf, Typeface.BOLD)
        }
        canvas.drawText("toplam iş günü yazıldı", 84f, 500f, heroLabelPaint)

        val hoursPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399")
            textSize = 42f
            typeface = Typeface.create(bodyTf, Typeface.BOLD)
        }
        canvas.drawText(
            "Toplam ${DateHelper.formatHoursOneDecimal(s.totalScheduledHours)} vardiya",
            84f, 570f, hoursPaint
        )

        // Glass stat grid (2x2)
        val stats = listOf(
            Triple("Kabul / Çalışılan", "${s.acceptedCount}", Color.parseColor("#10B981")),
            Triple("Senin İptalin", "${s.canceledByMeCount}", Color.parseColor("#EF4444")),
            Triple("İptal Oranı", "%${String.format(Locale.US, "%.1f", s.cancelRatePct)}", Color.parseColor("#FB7185")),
            Triple("En Çok İptal Günü", s.mostCanceledWeekday.ifBlank { "-" }, Color.parseColor("#FBBF24")),
        )
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 255, 255)
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(58, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }

        val gridTop = 650f
        val gap = 36f
        val cardW = (w - 168f - gap) / 2f
        val cardH = 260f
        stats.forEachIndexed { i, (label, value, accent) ->
            val col = i % 2
            val row = i / 2
            val left = 84f + col * (cardW + gap)
            val top = gridTop + row * (cardH + gap)
            val rect = RectF(left, top, left + cardW, top + cardH)
            canvas.drawRoundRect(rect, 36f, 36f, cardPaint)
            canvas.drawRoundRect(rect, 36f, 36f, strokePaint)

            val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B4B7C9")
                textSize = 30f
                typeface = bodyTf
            }
            canvas.drawText(label, left + 36f, top + 74f, lp)

            val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = if (value.length > 7) 50f else 78f
                typeface = Typeface.create(displayTf, Typeface.BOLD)
            }
            canvas.drawText(value, left + 36f, top + 186f, vp)
        }

        // Streak & badges pill
        val pillRect = RectF(84f, 1246f, w - 84f, 1380f)
        canvas.drawRoundRect(pillRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(pillRect, 32f, 32f, strokePaint)
        val pillText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(bodyTf, Typeface.BOLD)
        }
        canvas.drawText(
            "🔥 En uzun kesintisiz seri: ${s.longestWorkStreak} gün   •   En güvenilir ay: ${s.mostReliableMonth}",
            124f, 1326f, pillText
        )

        // AI Comment quote box
        val quoteRect = RectF(84f, 1430f, w - 84f, 1730f)
        canvas.drawRoundRect(quoteRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(quoteRect, 36f, 36f, strokePaint)

        val comment = s.aiComment.ifBlank { "Tüm vardiya kayıtların ve iptal tarihlerin detaylıca analiz edildi." }
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5F6FA")
            textSize = 38f
            typeface = bodyTf
        }
        val staticLayout = StaticLayout.Builder.obtain(comment, 0, comment.length, tp, (w - 260))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(8f, 1.15f)
            .setMaxLines(5)
            .build()
        canvas.save()
        canvas.translate(130f, 1490f)
        staticLayout.draw(canvas)
        canvas.restore()

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#777B94")
            textSize = 28f
            typeface = bodyTf
        }
        canvas.drawText("Vardiya Özeti • ${report.modelUsed} (${report.thinkingLevel})", 84f, 1840f, footerPaint)

        return bitmap
    }
}
