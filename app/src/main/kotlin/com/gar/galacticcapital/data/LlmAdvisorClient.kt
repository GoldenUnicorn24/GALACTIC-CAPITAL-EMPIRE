package com.gar.galacticcapital.data

import com.gar.galacticcapital.sim.model.LlmEndpointConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.ByteArrayOutputStream
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI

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

    fun validEndpoint(config: LlmEndpointConfig): Boolean = runCatching {
        val uri = URI(config.baseUrl)
        uri.host != null && uri.userInfo == null && uri.fragment == null && uri.query == null &&
            (uri.scheme == "https" || (config.allowLocalHttp && uri.scheme == "http" &&
                uri.host in setOf("localhost", "127.0.0.1", "10.0.2.2")))
    }.getOrDefault(false)

    suspend fun queryAdvisor(
        config: LlmEndpointConfig,
        systemPrompt: String,
        userMessage: String,
        apiKey: String,
        timeoutMs: Int = 15_000
    ): LlmResult = withContext(Dispatchers.IO) {
        if (!config.enabled || config.baseUrl.isBlank()) {
            return@withContext LlmResult.Error("Externes Sprachmodell ist nicht aktiviert. Offline-Berater aktiv.")
        }
        if (!validEndpoint(config)) return@withContext LlmResult.Error("Ungültiger oder nicht freigegebener Endpunkt.")
        var conn: HttpURLConnection? = null
        try {
            val url = URI(config.baseUrl).toURL()
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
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

            if (code !in 200..299) {
                return@withContext LlmResult.Error("LLM-Endpunkt antwortete mit HTTP $code. Offline-Modus bleibt verfügbar.")
            }

            val bytes = conn.inputStream.use { stream ->
                val output = ByteArrayOutputStream()
                val block = ByteArray(4096)
                while (true) {
                    val count = stream.read(block)
                    if (count < 0) break
                    if (output.size() + count > 65_536) {
                        return@withContext LlmResult.Error("Antwort des Sprachmodells ist zu groß.")
                    }
                    output.write(block, 0, count)
                }
                output.toByteArray()
            }
            val parsed = Json.parseToJsonElement(bytes.toString(Charsets.UTF_8)).jsonObject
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
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            LlmResult.Error("Verbindung zum Sprachmodell fehlgeschlagen (${e.javaClass.simpleName}). Offline-KI bleibt aktiv.")
        } finally {
            conn?.disconnect()
        }
    }
}
