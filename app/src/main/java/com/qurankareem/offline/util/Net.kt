package com.qurankareem.offline.util

import org.json.JSONObject
import java.io.BufferedReader
import java.net.HttpURLConnection
import java.net.URL

const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) QuranKareem/1.0"

/** Small blocking GET helper. Never throws; returns null on error. */
fun httpGet(url: String, timeoutMs: Int = 20000): String? {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(url).openConnection() as HttpURLConnection)
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", USER_AGENT)
        conn.setRequestProperty("Accept-Language", "ar,en;q=0.8")
        if (conn.responseCode !in 200..299) {
            null
        } else {
            conn.inputStream.bufferedReader(Charsets.UTF_8).use(BufferedReader::readText)
        }
    } catch (_: Exception) {
        null
    } finally {
        try {
            conn?.disconnect()
        } catch (_: Exception) {
        }
    }
}

fun httpGetJson(url: String, timeoutMs: Int = 20000): JSONObject? {
    val body = httpGet(url, timeoutMs) ?: return null
    return try {
        JSONObject(body)
    } catch (_: Exception) {
        null
    }
}
