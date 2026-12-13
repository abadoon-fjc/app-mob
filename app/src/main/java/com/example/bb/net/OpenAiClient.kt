package com.example.bb.net

import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

data class AiConfig(val apiKey: String, val baseUrl: String, val model: String)

data class ChatTurn(val role: String, val content: String)

object OpenAiClient {

    enum class ErrorKind { NO_KEY, UNAUTHORIZED, RATE_LIMIT, NETWORK, SERVER, EMPTY, OTHER }

    sealed class Result {
        data class Success(val text: String) : Result()
        data class Failure(val kind: ErrorKind, val details: String? = null) : Result()
    }

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun requestChat(config: AiConfig, messages: List<ChatTurn>, callback: (Result) -> Unit) {
        executor.execute {
            val result = execute(config, messages)
            mainHandler.post { callback(result) }
        }
    }

    private fun execute(config: AiConfig, messages: List<ChatTurn>): Result {
        if (config.apiKey.isBlank()) return Result.Failure(ErrorKind.NO_KEY)

        var connection: HttpURLConnection? = null
        return try {
            val url = URL(config.baseUrl.trim().trimEnd('/') + "/chat/completions")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 60_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer ${config.apiKey.trim()}")
            }

            val array = JSONArray()
            messages.forEach { turn ->
                array.put(JSONObject().put("role", turn.role).put("content", turn.content))
            }
            val body = JSONObject()
                .put("model", config.model)
                .put("messages", array)

            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code in 200..299) parseSuccess(text) else mapError(code, text)
        } catch (e: IOException) {
            Result.Failure(ErrorKind.NETWORK, e.message)
        } catch (e: Exception) {
            Result.Failure(ErrorKind.OTHER, e.message)
        } finally {
            connection?.disconnect()
        }
    }

    private fun parseSuccess(json: String): Result {
        val content = JSONObject(json)
            .optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?.trim()
            .orEmpty()
        return if (content.isEmpty()) Result.Failure(ErrorKind.EMPTY) else Result.Success(content)
    }

    private fun mapError(code: Int, body: String): Result {
        val message = try {
            JSONObject(body).optJSONObject("error")?.optString("message")
        } catch (e: Exception) {
            null
        }?.takeIf { it.isNotBlank() }

        return when (code) {
            401, 403 -> Result.Failure(ErrorKind.UNAUTHORIZED, message)
            429 -> Result.Failure(ErrorKind.RATE_LIMIT, message)
            in 500..599 -> Result.Failure(ErrorKind.SERVER, message)
            else -> Result.Failure(ErrorKind.OTHER, message ?: "HTTP $code")
        }
    }
}
