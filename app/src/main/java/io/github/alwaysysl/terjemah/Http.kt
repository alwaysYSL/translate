package io.github.alwaysysl.terjemah

import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class HttpException(val code: Int, message: String) : IOException(message)

object Http {
    private const val TIMEOUT_MS = 8_000

    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): String =
        request("POST", url, body, headers)

    fun get(url: String): String = request("GET", url, null, emptyMap())

    private fun request(method: String, url: String, body: String?, headers: Map<String, String>): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw HttpException(code, describe(code, text))
            return text
        } finally {
            conn.disconnect()
        }
    }

    /** Short, human-readable error. Never includes request headers (API keys). */
    private fun describe(code: Int, body: String): String {
        val apiMessage = runCatching {
            // Some Google endpoints wrap the error object in an array.
            val json = body.trim().let { if (it.startsWith("[")) JSONArray(it).getJSONObject(0) else JSONObject(it) }
            json.optJSONObject("error")?.optString("message")
        }.getOrNull()
        val hint = when (code) {
            400 -> "permintaan ditolak"
            401, 403 -> "API key tidak valid"
            404 -> "model tidak ditemukan"
            429 -> "kuota habis atau terlalu sering"
            in 500..599 -> "server sedang bermasalah"
            else -> "HTTP $code"
        }
        return if (apiMessage.isNullOrBlank()) "$hint ($code)" else "$hint ($code): ${apiMessage.take(160)}"
    }
}
