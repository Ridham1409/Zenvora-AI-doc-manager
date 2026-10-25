package com.zenvora.app.core.ai.openrouter

import android.util.Log
import com.zenvora.app.core.util.DispatcherProvider
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OpenRouterClient @Inject constructor(
    private val config: OpenRouterConfig,
    private val dispatchers: DispatcherProvider
) {

    companion object {
        private const val TAG = "OpenRouterClient"
    }

    suspend fun chatCompletion(
        messages: List<OpenRouterMessage>,
        modelOverride: String? = null,
        temperature: Double = 0.1,
        jsonMode: Boolean = false
    ): OpenRouterResult<OpenRouterResponse> = withContext(dispatchers.io) {
        if (!config.isConfigured) {
            return@withContext OpenRouterResult.Error(
                message = "OpenRouter API key is not configured.",
                code = 401
            )
        }

        val primaryModel = modelOverride ?: config.model
        val fallbackModel = config.fallbackModel

        var attemptsWithDifferentKeys = 0
        val maxKeyAttempts = OpenRouterConfig.API_KEYS.size

        while (attemptsWithDifferentKeys < maxKeyAttempts) {
            val currentApiKey = config.getActiveApiKey()
            val currentKeyIndex = config.getActiveKeyIndex()

            // Attempt 1: Primary Model
            val firstAttempt = executeRequest(
                apiKey = currentApiKey,
                model = primaryModel,
                messages = messages,
                temperature = temperature,
                jsonMode = jsonMode
            )

            val attemptResult = when (firstAttempt) {
                is OpenRouterResult.Success -> firstAttempt
                is OpenRouterResult.Error -> {
                    // If primary failed due to rate limit, model availability, or server error, try fallback if different
                    val shouldTryFallback = primaryModel != fallbackModel &&
                            (firstAttempt.isRateLimit || firstAttempt.code in listOf(404, 500, 502, 503, 504) || firstAttempt.code == null)

                    if (shouldTryFallback) {
                        executeRequest(
                            apiKey = currentApiKey,
                            model = fallbackModel,
                            messages = messages,
                            temperature = temperature,
                            jsonMode = jsonMode
                        )
                    } else {
                        firstAttempt
                    }
                }
            }

            when (attemptResult) {
                is OpenRouterResult.Success -> return@withContext attemptResult
                is OpenRouterResult.Error -> {
                    val isQuotaOrAuthExhausted = attemptResult.code == 402 || // Insufficient credits
                            attemptResult.code == 401 || // Unauthorized / Invalid key
                            attemptResult.code == 429 || // Rate limit / Quota exceeded
                            attemptResult.message.contains("insufficient", ignoreCase = true) ||
                            attemptResult.message.contains("credit", ignoreCase = true) ||
                            attemptResult.message.contains("balance", ignoreCase = true) ||
                            attemptResult.message.contains("quota", ignoreCase = true)

                    if (isQuotaOrAuthExhausted && attemptsWithDifferentKeys < maxKeyAttempts - 1) {
                        attemptsWithDifferentKeys++
                        val reason = "HTTP ${attemptResult.code}: ${attemptResult.message.take(80)}"
                        Log.w(TAG, "OpenRouter Key #${currentKeyIndex + 1} exhausted. Failing over to next key. Reason: $reason")
                        config.switchToNextKey(reason = reason)
                        // Seamless loop continues with new active key!
                        continue
                    } else {
                        return@withContext attemptResult
                    }
                }
            }
        }

        OpenRouterResult.Error(
            message = "All OpenRouter API keys in pool have exhausted their credits or encountered errors.",
            code = 402
        )
    }

    private fun executeRequest(
        apiKey: String,
        model: String,
        messages: List<OpenRouterMessage>,
        temperature: Double,
        jsonMode: Boolean
    ): OpenRouterResult<OpenRouterResponse> {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = "${config.apiBaseUrl.trimEnd('/')}/chat/completions"
            val url = URL(endpoint)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = config.connectTimeoutMs
                readTimeout = config.readTimeoutMs
                doInput = true
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("HTTP-Referer", "https://zenvora.app")
                setRequestProperty("X-Title", "Zenvora AI Document Manager")
            }

            // Build Request JSON
            val requestJson = JSONObject().apply {
                put("model", model)
                put("temperature", temperature)
                put("max_tokens", 1024)

                val messagesArray = JSONArray()
                for (msg in messages) {
                    val mObj = JSONObject().apply {
                        put("role", msg.role)
                        put("content", msg.content)
                    }
                    messagesArray.put(mObj)
                }
                put("messages", messagesArray)

                if (jsonMode) {
                    val formatObj = JSONObject().apply {
                        put("type", "json_object")
                    }
                    put("response_format", formatObj)
                }
            }

            // Write Body
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(requestJson.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            val isSuccess = responseCode in 200..299

            val inputStream = if (isSuccess) connection.inputStream else connection.errorStream
            val responseBody = inputStream?.let { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            } ?: ""

            if (!isSuccess) {
                val errorMsg = extractErrorMessage(responseBody, responseCode)
                val isRateLimit = responseCode == 429
                return OpenRouterResult.Error(
                    message = errorMsg,
                    code = responseCode,
                    isRateLimit = isRateLimit
                )
            }

            // Parse response
            val respObj = JSONObject(responseBody)
            val choices = respObj.optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                return OpenRouterResult.Error("Empty choices returned from OpenRouter.", code = responseCode)
            }

            val firstChoice = choices.getJSONObject(0)
            val messageObj = firstChoice.optJSONObject("message")
            val content = messageObj?.optString("content") ?: ""
            val finishReason = if (firstChoice.has("finish_reason") && !firstChoice.isNull("finish_reason")) firstChoice.optString("finish_reason") else null
            val modelUsed = respObj.optString("model", model)

            OpenRouterResult.Success(
                data = OpenRouterResponse(
                    content = content.trim(),
                    model = modelUsed,
                    finishReason = finishReason
                ),
                modelUsed = modelUsed
            )
        } catch (e: SocketTimeoutException) {
            OpenRouterResult.Error("OpenRouter request timed out (${config.readTimeoutMs}ms).", code = 408)
        } catch (e: Exception) {
            OpenRouterResult.Error(e.message ?: "Failed to connect to OpenRouter.", code = null)
        } finally {
            try {
                connection?.disconnect()
            } catch (_: Exception) {}
        }
    }

    private fun extractErrorMessage(responseBody: String, responseCode: Int): String {
        return try {
            val json = JSONObject(responseBody)
            val errObj = json.optJSONObject("error")
            val message = errObj?.optString("message")
            if (!message.isNullOrBlank()) {
                message
            } else {
                "OpenRouter API returned HTTP $responseCode"
            }
        } catch (_: Exception) {
            "OpenRouter API returned HTTP $responseCode"
        }
    }
}
