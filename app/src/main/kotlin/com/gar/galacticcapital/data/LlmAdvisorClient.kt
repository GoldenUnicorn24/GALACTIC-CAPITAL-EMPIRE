package com.gar.galacticcapital.data

import com.gar.galacticcapital.sim.model.LlmEndpointConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Optional asynchronous OpenAI-compatible / local Ollama LLM client.
 * Never sends any network request unless explicitly enabled and configured by the user.
 * Always provides safe error handling and graceful fallback to the offline AI staff engine.
 */
object LlmAdvisorClient {

    sealed class LlmResult {
        data class Success(val replyText: String) : LlmResult()
        data class Error(val messageDe: String) : LlmResult()
    }

    suspend fun queryAdvisor(
        config: LlmEndpointConfig,
        systemPrompt: String,
        userMessage: String,
        timeoutMs: Int = 15_000
    ): LlmResult = withContext(Dispatchers.IO) {
        if (!config.enabled || config.baseUrl.isBlank()) {
            return@withContext LlmResult.Error("Externes Sprachmodell ist nicht aktiviert. Offline-Berater aktiv.")
        }
        var conn: HttpURLConnection? = null
        try {
            val url = URL(config.baseUrl.trim())
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (config.apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
                }
            }

            val bodyJson = buildJsonObject {
                put("model", config.modelName.ifBlank { "llama3.1" })
                put("temperature", 0.4)
                putJsonArray("messages") {
                    addJsonObject {
                        put("role", "system")
                        put("content", systemPrompt)
                    }
                    addJsonObject {
                        put("role", "user")
                        put("content", userMessage)
                    }
                }
            }.toString()

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(bodyJson) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                return@withContext LlmResult.Error("LLM-Endpunkt antwortete mit HTTP $code. Offline-Modus bleibt verfügbar.")
            }

            val parsed = Json.parseToJsonElement(raw).jsonObject
            val content = parsed["choices"]
                ?.jsonArray
                ?.firstOrNull()
                ?.jsonObject
                ?.get("message")
                ?.jsonObject
                ?.get("content")
                ?.jsonPrimitive
                ?.contentOrNull
                ?.trim()

            if (content.isNullOrBlank()) {
                LlmResult.Error("Leere Antwort vom LLM-Endpunkt erhalten.")
            } else {
                LlmResult.Success(content)
            }
        } catch (e: Exception) {
            LlmResult.Error("Verbindung zum Sprachmodell fehlgeschlagen (${e.javaClass.simpleName}). Offline-KI bleibt aktiv.")
        } finally {
            conn?.disconnect()
        }
    }
}
