package com.aistudio.nescoffee.kasirpos.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

/**
 * Klien REST ringan langsung ke Gemini API menggunakan BYO API key pengguna dari Android Keystore.
 * Menggunakan HttpURLConnection murni pada Dispatchers.IO dengan timeout eksplisit.
 */
object GeminiScriptClient {
    const val DEFAULT_MODEL = "gemini-2.5-flash"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 20_000

    suspend fun generateOverrides(
        apiKey: String,
        style: VoiceScriptStyle,
        storeName: String,
        customTokens: List<CustomVoiceToken>
    ): Result<Map<String, String>> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("API key Gemini belum diatur."))
        }
        val prompt = VoiceScriptGenerator.buildCombinedPrompt(style, storeName, customTokens)
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$DEFAULT_MODEL:generateContent"
        var conn: HttpURLConnection? = null
        try {
            val requestBody = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().apply {
                        put("temperature", 0.6)
                        put("maxOutputTokens", 512)
                        put("responseMimeType", "application/json")
                    }
                )
            }.toString()

            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("x-goog-api-key", cleanKey)
            }
            conn.outputStream.use { os ->
                os.write(requestBody.toByteArray(Charsets.UTF_8))
                os.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val bodyText = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()

            if (code !in 200..299) {
                val msg = when (code) {
                    400 -> "Permintaan ditolak API Gemini (400). Periksa kunci atau coba template offline."
                    401, 403 -> "API key Gemini tidak valid atau akses ditolak ($code)."
                    404 -> "Model Gemini tidak ditemukan ($code)."
                    429 -> "Kuota API Gemini habis sementara (429). Gunakan Mode Offline atau coba lagi nanti."
                    else -> "Server Gemini mengembalikan error HTTP $code."
                }
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val root = JSONObject(bodyText)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()

            if (text.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Respons Gemini kosong. Gunakan Mode Offline atau Salin Prompt."))
            }
            VoiceScriptGenerator.parseAndSanitizeOverrides(
                rawResponse = text,
                allowedCustomKeys = customTokens.map { it.tokenKey }.toSet()
            )
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("Koneksi ke Gemini timeout. Gunakan Mode Offline."))
        } catch (_: UnknownHostException) {
            Result.failure(IllegalStateException("Tidak ada koneksi internet. Gunakan Mode Offline."))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Gagal menghubungi Gemini API."))
        } finally {
            conn?.disconnect()
        }
    }
}
