package com.example

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.settingsDataStore by preferencesDataStore(name = "vardiya_secure_prefs")

class ReportRepository(private val context: Context) {

    private val reportsDir: File by lazy {
        File(context.filesDir, "reports").apply { mkdirs() }
    }

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private object PrefKeys {
        val ENCRYPTED_API_KEY = stringPreferencesKey("encrypted_api_key")
        val API_KEY_IV = stringPreferencesKey("api_key_iv")
        val REMEMBER_KEY = booleanPreferencesKey("remember_api_key")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val THINKING_LEVEL = stringPreferencesKey("thinking_level")
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "vardiya_gemini_api_key_aes"
        private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun encrypt(plainText: String): Pair<String, String> {
        val cipher = Cipher.getInstance(AES_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        val encrypted = Base64.encodeToString(cipher.doFinal(plainText.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        return encrypted to iv
    }

    private fun decrypt(cipherText: String, ivBase64: String): String? {
        return runCatching {
            val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
            val data = Base64.decode(cipherText, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrNull()
    }

    data class StoredPreferences(
        val apiKey: String = "",
        val rememberKey: Boolean = true,
        val modelName: String = "gemini-helium",
        val thinkingLevel: ThinkingLevel = ThinkingLevel.XHIGH,
    )

    suspend fun loadPreferences(): StoredPreferences = withContext(Dispatchers.IO) {
        val prefs = context.settingsDataStore.data.first()
        val remember = prefs[PrefKeys.REMEMBER_KEY] ?: true
        val enc = prefs[PrefKeys.ENCRYPTED_API_KEY]
        val iv = prefs[PrefKeys.API_KEY_IV]
        val apiKey = if (remember && !enc.isNullOrBlank() && !iv.isNullOrBlank()) {
            decrypt(enc, iv).orEmpty()
        } else ""
        val model = prefs[PrefKeys.MODEL_NAME]?.takeIf { it.isNotBlank() } ?: "gemini-helium"
        val levelName = prefs[PrefKeys.THINKING_LEVEL] ?: ThinkingLevel.XHIGH.name
        val level = ThinkingLevel.entries.find { it.name == levelName } ?: ThinkingLevel.XHIGH
        StoredPreferences(apiKey, remember, model, level)
    }

    suspend fun savePreferences(
        apiKey: String,
        rememberKey: Boolean,
        modelName: String,
        thinkingLevel: ThinkingLevel,
    ) = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { prefs ->
            prefs[PrefKeys.REMEMBER_KEY] = rememberKey
            prefs[PrefKeys.MODEL_NAME] = modelName.trim().ifBlank { "gemini-helium" }
            prefs[PrefKeys.THINKING_LEVEL] = thinkingLevel.name
            if (rememberKey && apiKey.isNotBlank()) {
                val encrypted = runCatching { encrypt(apiKey.trim()) }.getOrNull()
                if (encrypted != null) {
                    prefs[PrefKeys.ENCRYPTED_API_KEY] = encrypted.first
                    prefs[PrefKeys.API_KEY_IV] = encrypted.second
                }
            } else {
                prefs.remove(PrefKeys.ENCRYPTED_API_KEY)
                prefs.remove(PrefKeys.API_KEY_IV)
            }
        }
    }

    suspend fun deleteApiKey() = withContext(Dispatchers.IO) {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(PrefKeys.ENCRYPTED_API_KEY)
            prefs.remove(PrefKeys.API_KEY_IV)
        }
    }

    suspend fun saveReport(report: AnalysisReport) = withContext(Dispatchers.IO) {
        val file = File(reportsDir, "${report.id}.json")
        file.writeText(json.encodeToString(AnalysisReport.serializer(), report), Charsets.UTF_8)
    }

    suspend fun loadReport(reportId: String): AnalysisReport? = withContext(Dispatchers.IO) {
        val file = File(reportsDir, "$reportId.json")
        if (!file.exists()) return@withContext null
        runCatching {
            json.decodeFromString(AnalysisReport.serializer(), file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    suspend fun listReports(): List<SavedReportMeta> = withContext(Dispatchers.IO) {
        val files = reportsDir.listFiles { f -> f.isFile && f.extension == "json" } ?: return@withContext emptyList()
        files.mapNotNull { file ->
            runCatching {
                val report = json.decodeFromString(AnalysisReport.serializer(), file.readText(Charsets.UTF_8))
                SavedReportMeta(
                    id = report.id,
                    createdAtMillis = report.createdAtMillis,
                    sourceFileName = report.sourceFileName,
                    employerName = report.employerName,
                    myName = report.myName,
                    totalShifts = report.summary.totalShifts,
                    canceledByMe = report.summary.canceledByMeCount,
                    dateRangeLabel = report.dateRangeLabel,
                )
            }.getOrNull()
        }.sortedByDescending { it.createdAtMillis }
    }

    suspend fun deleteReport(reportId: String) = withContext(Dispatchers.IO) {
        val file = File(reportsDir, "$reportId.json")
        if (file.exists()) file.delete()
    }
}
