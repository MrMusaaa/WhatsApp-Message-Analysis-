package com.example

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

class GeminiAnalyzer {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(2, TimeUnit.MINUTES)
        .readTimeout(15, TimeUnit.MINUTES)
        .callTimeout(17, TimeUnit.MINUTES)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    sealed interface Result {
        data class Success(val payload: GeminiAnalysisPayload) : Result
        data class Failure(val error: AnalysisError) : Result
        data object Cancelled : Result
    }

    suspend fun analyzeChat(
        apiKey: String,
        model: String,
        thinkingLevel: ThinkingLevel,
        employerName: String,
        myName: String,
        formattedChat: String,
    ): Result = withContext(Dispatchers.IO) {
        val cleanModel = model.trim().ifBlank { "gemini-helium" }
            .removePrefix("models/")
        val encodedModel = URLEncoder.encode(cleanModel, "UTF-8")
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$encodedModel:generateContent?key=$encodedKey"

        val requestBodyJson = buildRequestBody(
            thinkingLevel = thinkingLevel,
            employerName = employerName,
            myName = myName,
            formattedChat = formattedChat,
        )

        val request = Request.Builder()
            .url(url)
            .post(requestBodyJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        val call = client.newCall(request)

        val rawResult = suspendCancellableCoroutine<CallOutcome> { continuation ->
            continuation.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (call.isCanceled()) {
                        continuation.resume(CallOutcome.Cancelled)
                    } else if (e is SocketTimeoutException) {
                        continuation.resume(CallOutcome.Error(AnalysisError.Timeout()))
                    } else {
                        continuation.resume(
                            CallOutcome.Error(
                                AnalysisError.Network(
                                    message = e.localizedMessage
                                        ?: "İnternet bağlantısı kurulamadı. Ağ durumunu kontrol edip tekrar dene."
                                )
                            )
                        )
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val bodyString = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                        if (!res.isSuccessful) {
                            continuation.resume(CallOutcome.HttpFailure(res.code, bodyString))
                        } else {
                            continuation.resume(CallOutcome.Success(bodyString))
                        }
                    }
                }
            })
        }

        when (rawResult) {
            is CallOutcome.Cancelled -> Result.Cancelled
            is CallOutcome.Error -> Result.Failure(rawResult.error)
            is CallOutcome.HttpFailure -> Result.Failure(mapHttpError(rawResult.code, rawResult.body))
            is CallOutcome.Success -> parseResponse(rawResult.body)
        }
    }

    private sealed interface CallOutcome {
        data class Success(val body: String) : CallOutcome
        data class HttpFailure(val code: Int, val body: String) : CallOutcome
        data class Error(val error: AnalysisError) : CallOutcome
        data object Cancelled : CallOutcome
    }

    private fun mapHttpError(code: Int, body: String): AnalysisError.Http {
        val apiMsg = runCatching {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull
        }.getOrNull()

        return when (code) {
            400 -> AnalysisError.Http(
                code = 400,
                title = "Geçersiz İstek (HTTP 400)",
                message = buildString {
                    append("API anahtarı, model adı veya düşünme seviyesi (thinkingLevel) desteklenmiyor olabilir.")
                    if (!apiMsg.isNullOrBlank()) append("\nDetay: $apiMsg")
                },
                rawResponse = body,
            )
            401, 403 -> AnalysisError.Http(
                code = code,
                title = "Yetki Hatası (HTTP $code)",
                message = "API anahtarın geçersiz veya bu modele erişim iznin yok. Google AI Studio anahtarını kontrol et.",
                rawResponse = body,
            )
            404 -> AnalysisError.Http(
                code = 404,
                title = "Model Bulunamadı (HTTP 404)",
                message = "Belirtilen model adı bulunamadı. Model alanını kontrol edip tekrar dene.",
                rawResponse = body,
            )
            429 -> AnalysisError.Http(
                code = 429,
                title = "Kota / Hız Sınırı (HTTP 429)",
                message = "Google AI Studio API kotan veya dakikalık istek sınırın doldu. Biraz bekleyip yeniden dene.",
                rawResponse = body,
            )
            in 500..599 -> AnalysisError.Http(
                code = code,
                title = "Sunucu Hatası (HTTP $code)",
                message = "Gemini sunucularında geçici bir sorun oluştu. Birkaç saniye sonra tekrar dene.",
                rawResponse = body,
            )
            else -> AnalysisError.Http(
                code = code,
                title = "API Hatası (HTTP $code)",
                message = apiMsg ?: "Beklenmeyen bir sunucu hatası oluştu.",
                rawResponse = body,
            )
        }
    }

    private fun parseResponse(rawBody: String): Result {
        if (rawBody.isBlank()) {
            return Result.Failure(
                AnalysisError.Parse(
                    title = "Boş Yanıt",
                    message = "Sunucudan boş yanıt döndü. Yeniden dene.",
                    rawResponse = rawBody,
                )
            )
        }
        return try {
            val root = json.parseToJsonElement(rawBody).jsonObject
            val candidates = root["candidates"]?.jsonArray
            if (candidates.isNullOrEmpty()) {
                val blockReason = root["promptFeedback"]?.jsonObject?.get("blockReason")?.jsonPrimitive?.contentOrNull
                return Result.Failure(
                    AnalysisError.Parse(
                        title = "Yanıt Üretilemedi",
                        message = if (blockReason != null) {
                            "İçerik güvenlik filtresine takıldı: $blockReason"
                        } else {
                            "Modelden candidate dönmedi."
                        },
                        rawResponse = rawBody,
                    )
                )
            }

            val firstCandidate = candidates[0].jsonObject
            val finishReason = firstCandidate["finishReason"]?.jsonPrimitive?.contentOrNull
            val parts = firstCandidate["content"]?.jsonObject?.get("parts")?.jsonArray
                ?: return Result.Failure(
                    AnalysisError.Parse(
                        title = "Eksik İçerik",
                        message = "Yanıt içinde metin parçaları bulunamadı.",
                        rawResponse = rawBody,
                    )
                )

            // Skip thinking parts (thought == true) and concatenate real output JSON text
            val jsonTextBuilder = StringBuilder()
            for (partEl in parts) {
                val partObj = partEl.jsonObject
                val isThought = partObj["thought"]?.jsonPrimitive?.booleanOrNull == true
                if (!isThought) {
                    val text = partObj["text"]?.jsonPrimitive?.contentOrNull
                    if (!text.isNullOrEmpty()) {
                        jsonTextBuilder.append(text)
                    }
                }
            }

            val extractedText = stripCodeFences(jsonTextBuilder.toString().trim())
            if (extractedText.isBlank()) {
                return Result.Failure(
                    AnalysisError.Parse(
                        title = "JSON Çıktısı Bulunamadı",
                        message = "Model yalnızca düşünme adımı döndürdü veya yanıt kesildi (finishReason: ${finishReason ?: "-"}).",
                        rawResponse = rawBody,
                    )
                )
            }

            val payload = json.decodeFromString(GeminiAnalysisPayload.serializer(), extractedText)
            Result.Success(payload)
        } catch (e: Exception) {
            Result.Failure(
                AnalysisError.Parse(
                    message = "JSON ayrıştırılamadı: ${e.localizedMessage ?: "biçim hatası"}. Ham yanıtı inceleyebilirsin.",
                    rawResponse = rawBody,
                )
            )
        }
    }

    private fun stripCodeFences(text: String): String {
        var t = text
        if (t.startsWith("```json")) t = t.removePrefix("```json")
        else if (t.startsWith("```")) t = t.removePrefix("```")
        if (t.endsWith("```")) t = t.removeSuffix("```")
        return t.trim()
    }

    private fun buildRequestBody(
        thinkingLevel: ThinkingLevel,
        employerName: String,
        myName: String,
        formattedChat: String,
    ): String {
        val systemInstructionText = """
Sen kıdemli bir Türkçe sohbet ve vardiya analistisin. Görevin WhatsApp sohbetinden işverenin ($employerName - [ISVEREN]) kullanıcıya ($myName - [BEN]) yazdığı TÜM iş/vardiya tekliflerini, programlarını, değişikliklerini ve iptallerini eksiksiz ve kronolojik olarak çıkarmaktır.

TEMEL KURALLAR:
1. Tarih ayrımı çok kritiktir:
   - Her vardiya satırındaki mesaj zaman etiketi [YYYY-MM-DD Gün HH:mm] biçimindedir.
   - shift_date: İşin YAPILACAĞI tarih (YYYY-MM-DD). Örn: [2026-05-08 Cum 22:00] "yarın 10-18 yazıyorum" -> shift_date = "2026-05-09".
   - assigned_at: İşverenin bu vardiyayı yazdığı tarih-saat (YYYY-MM-DD HH:mm).
   - Görece tarihleri ("bugün", "yarın", "öbür gün", "pazar", "haftaya salı", "2 gün sonra") mesajın haftanın günü bilgisine göre kesin tarihe çevir.
2. Bir mesajda birden fazla gün/saat yazıldıysa her günü AYRI bir kayıt olarak oluştur.
3. Kullanıcının ([BEN]) sonraki mesajlarını (gecikmeli cevaplar dahil) ve bağlamı inceleyerek durumu sınıflandır:
   - COMPLETED_OR_ACCEPTED: Kabul etti ("ok", "tamam", "gelirim", "olur", "👍") veya aksi iptal gelmeden çalışıldı.
   - CANCELED_BY_ME: Kullanıcı iptal etti veya gelemeyeceğini bildirdi ("gelemem", "iş çıktı", "hastayım", "sınavım var", "iptal", "ben çıkamıyorum" vb.).
   - CANCELED_BY_EMPLOYER: İşveren iptal etti veya "bugün gelme", "kapalıyız", "dükkan iptal" dedi.
   - RESCHEDULED: Tarih veya saat değiştirildi (örn. "saati kaydıralım", "salı yerine çarşamba").
   - UNANSWERED: Net onay/ret yok ("belki", "bakarım", cevapsız, belirsiz).
4. İptal/değişiklik tarihini KESİNLİKLE ayrı tut:
   - action_at: İptal, ret, değişiklik veya onayın yazıldığı tam tarih-saat (YYYY-MM-DD HH:mm).
   - hours_notice_before_shift: action_at ile vardiyanın başlangıç saati (shift_date start_time) arasındaki saat farkı (sayı; vardiya başlamadan 3 saat önce yazıldıysa 3.0, başladıktan 1 saat sonra yazıldıysa -1.0, bilinmiyorsa null).
5. Her kayıt için sohbetten birebir alıntı (employer_quote, my_reply_quote), kısa net Türkçe gerekçe (reason), güven seviyesi (HIGH / MEDIUM / LOW) ve cancel_reason_category (ör: "Hastalık", "Kişisel iş", "Okul/Sınav", "Saat çakışması", "İşveren kararı", "Ulaşım", "Belirtilmemiş", "Yok") üret.
6. Belirsiz, çelişkili veya "belki/bakarım" yanıtlarını UNANSWERED ve LOW güvenle işaretle.
7. Saat belirtilmemişse hours değerini 0.0 (veya mesaj bağlamında açık süre varsa o değer) olarak yaz.
8. summary.ai_comment alanında sevgili/Wrapped analiz uygulamaları tarzında hafif esprili, samimi ve veriye dayalı 2-3 cümlelik Türkçe özet yorum yaz.
9. badges listesinde 4-6 adet yaratıcı Green Flag / Red Flag / Info rozeti üret ("Sadakat Skoru", "Pazar Kaçağı", "Son Dakika İptalcisi", "Hızlı Yanıtlayan" vb.).
10. Türkçe ay ve gün adları kullan. Tüm sayısal özetleri shifts listesiyle birebir tutarlı hesapla.
11. Otel Adı Eşleştirme (hotel_name):
    - İşveren otel adını bazen aynı satırda ("24 Eylül X Otel 09-18"), bazen bir önceki mesajda veya başlıkta ("X Otel haftalık liste:" altında günler) yazar.
    - Her iş gününün otel adını bağlamdan doğru yakala ve hotel_name alanına yaz. Bulunamazsa "Belirtilmemiş" yaz.
    - Aynı otel için küçük yazım farklarını (ör. "Divan", "Divan Otel", "divan oteli") tek tutarlı isimde birleştir.
12. 23 Eylül ve Sonrası Prim Takibi (bonus_summary):
    - Şirket duyurusuna göre 23 Eylül itibarıyla çalışılan her gün için 150₺ prim birikir (daily_bonus_tl = 150).
    - Duyuru metni sohbette geçiyorsa tarihini ayrıca kontrol et; varsayılan başlangıç tarihini "2026-09-23" kabul et (cutoff_date).
    - cutoff_date ve sonrasında COMPLETED_OR_ACCEPTED olan kayıtlarda is_bonus_eligible = true, diğerlerinde false işaretle.
    - worked_days_since_cutoff: cutoff_date ve sonrasında çalışılan gün sayısı. gross_bonus_tl = worked_days_since_cutoff * 150.
13. 1 Gün Önce Saat 14:00 İptal Kuralı:
    - Her kayıt için cancel_deadline değerini shift_date tarihinden 1 gün önce saat 14:00 olarak "YYYY-MM-DD 14:00" formatında hesapla.
    - Her CANCELED_BY_ME kaydında iptalin yazıldığı tarih-saati (action_at) cancel_deadline ile karşılaştır:
      * action_at <= cancel_deadline ise: cancel_rule_status = "COMPLIANT_BEFORE_14", is_penalty_risk = false.
      * action_at > cancel_deadline ise: cancel_rule_status = "LATE_AFTER_14", is_penalty_risk = true.
      * Mesajla bildirmeden işe gidilmediyse: cancel_rule_status = "NO_SHOW", is_penalty_risk = true.
    - Diğer durumlarda (COMPLETED_OR_ACCEPTED, CANCELED_BY_EMPLOYER, RESCHEDULED, UNANSWERED) cancel_rule_status = "NOT_APPLICABLE", is_penalty_risk = false.
    - Duyuruda sağlık sorunu olsa dahi primin sıfırlanacağı ve +600₺ kesinti (penalty_per_no_show_tl = 600) uygulanacağı belirtildiği için, mazeret hastalık bile olsa zamanında iptal edilmediyse is_penalty_risk = true işaretle ve gerekçesini reason alanına not düş.
    - rule_violation_count: LATE_AFTER_14 ve NO_SHOW toplamı; violation_dates: bu ihlal günlerinin YYYY-MM-DD listesi; bonus_at_risk: rule_violation_count > 0.
14. Temiz Mesaj Kuralı (bonus_summary.clean_message_text):
    - ASLA "Merhaba", "Çalıştığım günler aşağıdadır", toplam tutar, iptal/ceza bilgisi, emoji veya ekstra yorum yazma.
    - Yalnızca cutoff_date ve sonrasında COMPLETED_OR_ACCEPTED olan günleri kronolojik olarak, her satırda tek bir iş günü olacak şekilde "Tarih Gün | Saat | Otel Adı" formatında üret.
        """.trimIndent()

        val root = buildJsonObject {
            putJsonObject("systemInstruction") {
                putJsonArray("parts") {
                    add(buildJsonObject { put("text", systemInstructionText) })
                }
            }
            putJsonArray("contents") {
                add(buildJsonObject {
                    put("role", "user")
                    putJsonArray("parts") {
                        add(
                            buildJsonObject {
                                put(
                                    "text",
                                    "Aşağıdaki WhatsApp sohbetini analiz et. İşveren: $employerName, Kullanıcı (Ben): $myName.\n\nSOHBET:\n$formattedChat"
                                )
                            }
                        )
                    }
                })
            }
            putJsonObject("generationConfig") {
                put("maxOutputTokens", 65536)
                put("responseMimeType", "application/json")
                putJsonObject("thinkingConfig") {
                    put("thinkingLevel", thinkingLevel.apiValue)
                }
                put("responseSchema", buildResponseSchema())
            }
        }
        return root.toString()
    }

    /**
     * OpenAPI 3.0 subset schema for Gemini structured JSON output.
     * Deliberately flat and clean without repeating schema text in prompts.
     */
    private fun buildResponseSchema(): JsonObject {
        fun strProp() = buildJsonObject { put("type", "STRING") }
        fun numProp() = buildJsonObject { put("type", "NUMBER") }
        fun intProp() = buildJsonObject { put("type", "INTEGER") }
        fun nullableNumProp() = buildJsonObject {
            put("type", "NUMBER")
            put("nullable", true)
        }
        fun enumProp(values: List<String>) = buildJsonObject {
            put("type", "STRING")
            put("enum", JsonArray(values.map { JsonPrimitive(it) }))
        }

        return buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("summary") {
                    put("type", "OBJECT")
                    putJsonObject("properties") {
                        put("total_shifts", intProp())
                        put("accepted_count", intProp())
                        put("canceled_by_me_count", intProp())
                        put("canceled_by_employer_count", intProp())
                        put("rescheduled_count", intProp())
                        put("unanswered_count", intProp())
                        put("total_scheduled_hours", numProp())
                        put("total_canceled_hours", numProp())
                        put("cancel_rate_pct", numProp())
                        put("most_canceled_weekday", strProp())
                        put("longest_work_streak", intProp())
                        put("most_reliable_month", strProp())
                        put("worst_cancel_month", strProp())
                        put("ai_comment", strProp())
                    }
                    put(
                        "required",
                        buildJsonArray {
                            listOf(
                                "total_shifts", "accepted_count", "canceled_by_me_count",
                                "canceled_by_employer_count", "rescheduled_count", "unanswered_count",
                                "total_scheduled_hours", "total_canceled_hours", "cancel_rate_pct",
                                "most_canceled_weekday", "longest_work_streak", "most_reliable_month",
                                "worst_cancel_month", "ai_comment"
                            ).forEach { add(JsonPrimitive(it)) }
                        }
                    )
                }
                putJsonObject("milestones") {
                    put("type", "OBJECT")
                    putJsonObject("properties") {
                        put("first_shift_date", strProp())
                        put("first_cancel_date", strProp())
                        put("last_cancel_date", strProp())
                        put("fastest_cancel_note", strProp())
                        put("last_minute_cancel_note", strProp())
                        put("longest_streak_range", strProp())
                    }
                    put(
                        "required",
                        buildJsonArray {
                            listOf(
                                "first_shift_date", "first_cancel_date", "last_cancel_date",
                                "fastest_cancel_note", "last_minute_cancel_note", "longest_streak_range"
                            ).forEach { add(JsonPrimitive(it)) }
                        }
                    )
                }
                putJsonObject("badges") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            put("title", strProp())
                            put("emoji", strProp())
                            put("description", strProp())
                            put("type", enumProp(listOf("GREEN", "RED", "INFO")))
                        }
                        put(
                            "required",
                            buildJsonArray {
                                listOf("title", "emoji", "description", "type").forEach { add(JsonPrimitive(it)) }
                            }
                        )
                    }
                }
                putJsonObject("shifts") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            put("shift_date", strProp())
                            put("weekday", strProp())
                            put("start_time", strProp())
                            put("end_time", strProp())
                            put("hours", numProp())
                            put("assigned_at", strProp())
                            put(
                                "status",
                                enumProp(
                                    listOf(
                                        "COMPLETED_OR_ACCEPTED",
                                        "CANCELED_BY_ME",
                                        "CANCELED_BY_EMPLOYER",
                                        "RESCHEDULED",
                                        "UNANSWERED",
                                    )
                                )
                            )
                            put("action_at", strProp())
                            put("hours_notice_before_shift", nullableNumProp())
                            put("employer_quote", strProp())
                            put("my_reply_quote", strProp())
                            put("reason", strProp())
                            put("confidence", enumProp(listOf("HIGH", "MEDIUM", "LOW")))
                            put("cancel_reason_category", strProp())
                            put("hotel_name", strProp())
                            put("cancel_deadline", strProp())
                            put(
                                "cancel_rule_status",
                                enumProp(
                                    listOf(
                                        "COMPLIANT_BEFORE_14",
                                        "LATE_AFTER_14",
                                        "NO_SHOW",
                                        "NOT_APPLICABLE",
                                    )
                                )
                            )
                            put("is_bonus_eligible", buildJsonObject { put("type", "BOOLEAN") })
                            put("is_penalty_risk", buildJsonObject { put("type", "BOOLEAN") })
                        }
                        put(
                            "required",
                            buildJsonArray {
                                listOf(
                                    "shift_date", "weekday", "start_time", "end_time",
                                    "hours", "assigned_at", "status", "action_at",
                                    "employer_quote", "my_reply_quote", "reason",
                                    "confidence", "cancel_reason_category",
                                    "hotel_name", "cancel_deadline", "cancel_rule_status",
                                    "is_bonus_eligible", "is_penalty_risk"
                                ).forEach { add(JsonPrimitive(it)) }
                            }
                        )
                    }
                }
                putJsonObject("bonus_summary") {
                    put("type", "OBJECT")
                    putJsonObject("properties") {
                        put("cutoff_date", strProp())
                        put("daily_bonus_tl", intProp())
                        put("penalty_per_no_show_tl", intProp())
                        put("worked_days_since_cutoff", intProp())
                        put("gross_bonus_tl", intProp())
                        put("rule_violation_count", intProp())
                        putJsonObject("violation_dates") {
                            put("type", "ARRAY")
                            put("items", strProp())
                        }
                        put("bonus_at_risk", buildJsonObject { put("type", "BOOLEAN") })
                        put("clean_message_text", strProp())
                    }
                    put(
                        "required",
                        buildJsonArray {
                            listOf(
                                "cutoff_date", "daily_bonus_tl", "penalty_per_no_show_tl",
                                "worked_days_since_cutoff", "gross_bonus_tl",
                                "rule_violation_count", "violation_dates",
                                "bonus_at_risk", "clean_message_text"
                            ).forEach { add(JsonPrimitive(it)) }
                        }
                    )
                }
            }
            put(
                "required",
                buildJsonArray {
                    listOf("summary", "milestones", "badges", "shifts", "bonus_summary").forEach { add(JsonPrimitive(it)) }
                }
            )
        }
    }
}
