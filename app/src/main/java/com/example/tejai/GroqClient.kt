package com.example.tejai

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Minimal streaming client for Groq's OpenAI-compatible Chat Completions API.
 * Uses OkHttp for cancellable streaming requests.
 */
object GroqClient {

    private const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    const val TEXT_MODEL = "openai/gpt-oss-120b"
    const val VISION_MODEL = "qwen/qwen3.8-27b"
    private val streamingClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    data class ToolCall(val name: String, val args: Map<String, String?>)
    data class StreamResult(val text: String, val toolCalls: List<ToolCall>)

    private class ToolCallBuilder {
        var name: String = ""
        val arguments = StringBuilder()
    }

    /**
     * Streams a chat completion from Groq, invoking [onText] on [Dispatchers.Main] as chunks arrive.
     */
    suspend fun streamChat(
        apiKey: String,
        systemPrompt: String,
        turns: List<ChatTurn>,
        tools: JSONArray? = null,
        onText: (String) -> Unit
    ): StreamResult = withContext(Dispatchers.IO) {
        val hasImage = turns.any { it.image != null }
        val model = if (hasImage) VISION_MODEL else TEXT_MODEL
        val keptImageTurns = turns.indices.filter { turns[it].image != null }.takeLast(3).toSet()

        val body = JSONObject()
            .put("model", model)
            .put("messages", buildMessages(systemPrompt, turns, keptImageTurns))
            .put("stream", true)
        if (model == TEXT_MODEL) {
            body.put("reasoning_effort", "low")
        }
        if (tools != null && !hasImage) {
            body.put("tools", tools)
            body.put("tool_choice", "auto")
        }

        withStreamingResponse(apiKey, body) { reader ->
            val fullText = StringBuilder()
            val toolBuilders = linkedMapOf<Int, ToolCallBuilder>()

            while (true) {
                coroutineContext.ensureActive()
                val line = reader.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload == "[DONE]") break
                if (payload.isEmpty()) continue

                val json = JSONObject(payload)
                val choices = json.optJSONArray("choices") ?: continue
                if (choices.length() == 0) continue
                val delta = choices.getJSONObject(0).optJSONObject("delta") ?: continue

                val content = if (delta.isNull("content")) "" else delta.optString("content", "")
                if (content.isNotEmpty()) {
                    fullText.append(content)
                    val snapshot = fullText.toString()
                    withContext(Dispatchers.Main) { onText(snapshot) }
                }

                val calls = delta.optJSONArray("tool_calls")
                if (calls != null) {
                    for (i in 0 until calls.length()) {
                        val item = calls.getJSONObject(i)
                        val index = item.optInt("index", i)
                        val builder = toolBuilders.getOrPut(index) { ToolCallBuilder() }
                        val fn = item.optJSONObject("function") ?: continue
                        val fnName = if (fn.isNull("name")) "" else fn.optString("name", "")
                        if (fnName.isNotEmpty()) builder.name = fnName
                        val fnArgs = if (fn.isNull("arguments")) "" else fn.optString("arguments", "")
                        if (fnArgs.isNotEmpty()) builder.arguments.append(fnArgs)
                    }
                }
            }

            val parsedCalls = toolBuilders.values
                .filter { it.name.isNotBlank() }
                .map { ToolCall(it.name, parseArgs(it.arguments.toString())) }

            StreamResult(fullText.toString(), parsedCalls)
        }
    }

    private suspend fun <T> withStreamingResponse(
        apiKey: String,
        body: JSONObject,
        read: suspend (java.io.BufferedReader) -> T
    ): T = coroutineScope {
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("Authorization", "Bearer $apiKey")
            .header("User-Agent", "TejAI/1.0 (Android)")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .build()
        val call = streamingClient.newCall(request)
        // Closing the call also unblocks a socket that is waiting for the next chunk.
        val cancelCall = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                call.cancel()
            }
        }
        try {
            call.execute().use { response ->
                val responseBody = response.body ?: error("Groq returned an empty response.")
                if (!response.isSuccessful) {
                    val details = responseBody.string()
                    val message = runCatching {
                        JSONObject(details).optJSONObject("error")?.optString("message")
                    }.getOrNull()?.takeIf { it.isNotBlank() }
                    error(message ?: "Groq returned HTTP ${response.code}")
                }
                responseBody.charStream().buffered().use { read(it) }
            }
        } catch (error: IOException) {
            ensureActive()
            throw error
        } finally {
            cancelCall.cancel()
        }
    }

    /** Sends a single non-streaming prompt (used for short follow-up suggestions). */
    suspend fun generateText(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
        val messages = JSONArray().put(
            JSONObject().put("role", "user").put("content", prompt)
        )
        val body = JSONObject()
            .put("model", TEXT_MODEL)
            .put("messages", messages)
            .put("reasoning_effort", "low")
            .put("stream", false)

        val conn = openPost(apiKey, body)
        try {
            val responseText = conn.inputStream.bufferedReader().use { it.readText() }
            val choices = JSONObject(responseText).optJSONArray("choices")
            if (choices == null || choices.length() == 0) {
                ""
            } else {
                choices.getJSONObject(0).optJSONObject("message")?.optString("content", "").orEmpty()
            }
        } finally {
            conn.disconnect()
        }
    }

    private fun openPost(apiKey: String, body: JSONObject): HttpURLConnection {
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5_000
            readTimeout = 8_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("User-Agent", "TejAI/1.0 (Android)")
        }
        conn.outputStream.bufferedWriter().use { it.write(body.toString()) }

        if (conn.responseCode !in 200..299) {
            val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            conn.disconnect()
            val message = runCatching {
                JSONObject(errBody).optJSONObject("error")?.optString("message")
            }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: "Groq returned HTTP ${conn.responseCode}"
            error(message)
        }
        return conn
    }

    private fun buildMessages(
        systemPrompt: String,
        turns: List<ChatTurn>,
        keptImageTurns: Set<Int>
    ): JSONArray {
        val array = JSONArray()
        if (systemPrompt.isNotBlank()) {
            array.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        turns.forEachIndexed { index, turn ->
            val role = if (turn.isUser) "user" else "assistant"
            val image = turn.image?.takeIf { index in keptImageTurns }
            if (image != null) {
                val parts = JSONArray()
                    .put(JSONObject().put("type", "text").put("text", turn.text))
                    .put(
                        JSONObject()
                            .put("type", "image_url")
                            .put("image_url", JSONObject().put("url", encodeJpegDataUrl(image)))
                    )
                array.put(JSONObject().put("role", role).put("content", parts))
            } else {
                array.put(JSONObject().put("role", role).put("content", turn.text))
            }
        }
        return array
    }

    private fun encodeJpegDataUrl(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun parseArgs(raw: String): Map<String, String?> {
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, if (obj.isNull(key)) null else obj.optString(key))
                }
            }
        }.getOrDefault(emptyMap())
    }
}
