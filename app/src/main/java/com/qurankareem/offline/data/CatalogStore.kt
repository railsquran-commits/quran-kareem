package com.qurankareem.offline.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/** Loads the bundled catalog and keeps a refreshed copy in the app's private storage. */
class CatalogStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val cacheFile = File(context.filesDir, "catalog_cache.json")

    fun load(): Catalog {
        val bundled = asset()
        val cached = if (cacheFile.exists()) runCatching { json.decodeFromString<Catalog>(cacheFile.readText()) }.getOrNull() else null
        // A new bundled catalog (higher version) replaces older refreshed caches so new
        // reciters and collections appear right after an app update.
        return if (cached != null && cached.version >= bundled.version) cached else bundled
    }

    fun asset(): Catalog =
        context.assets.open("catalog.json").use { json.decodeFromString<Catalog>(it.readBytes().decodeToString()) }

    fun save(catalog: Catalog) {
        try {
            cacheFile.writeText(json.encodeToString(catalog))
        } catch (_: Exception) {
        }
    }
}

/**
 * Holds the app catalog. When online (and at most once every 3 days) it refreshes the
 * MP3Quran recitations (audio base URL, pattern and surah coverage) from the official v4 API.
 */
class CatalogRepository(private val store: CatalogStore, private val settings: SettingsStore) {
    private val _catalog = MutableStateFlow(store.load())
    val catalog: StateFlow<Catalog> = _catalog.asStateFlow()

    suspend fun refreshIfStale() {
        val s = settings.current()
        if (System.currentTimeMillis() - s.lastRefreshAt < 3L * 24 * 3600 * 1000) return
        refreshNow()
    }

    suspend fun refreshNow(): Boolean = withContext(Dispatchers.IO) {
        try {
            val current = _catalog.value
            var changed = false
            val reciters = current.reciters.map { r ->
                if (r.source != "mp3quran") return@map r
                val recs = r.recitations.map { rec ->
                    val updated = refreshRecitation(rec)
                    if (updated != null && updated != rec) {
                        changed = true
                        updated
                    } else rec
                }
                r.copy(recitations = recs)
            }
            if (changed) {
                val merged = current.copy(reciters = reciters)
                store.save(merged)
                _catalog.value = merged
            }
            settings.setLastRefreshAt(System.currentTimeMillis())
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun refreshRecitation(rec: Recitation): Recitation? {
        val root = com.qurankareem.offline.util.httpGetJson("https://api.mp3quran.net/v4/recitations/${rec.id}?locale=ar") ?: return null
        val data = root.optJSONObject("data") ?: return null
        val audio = data.optJSONObject("audio") ?: return null
        val files = audio.optJSONObject("files")
        val apiBase = audio.optString("base").takeIf { it.isNotEmpty() }
        // The official CDN path is more stable than the per-reciter server hosts.
        val base = if (rec.base?.startsWith("https://cdn.mp3quran.net/") == true) "https://cdn.mp3quran.net/audio/${rec.id}/" else (apiBase ?: rec.base ?: return null)
        val pattern = files?.optString("original")?.takeIf { it.isNotEmpty() } ?: rec.pattern ?: return null
        val low = files?.optString("mp3_64")?.takeIf { it.isNotEmpty() && it != pattern } ?: rec.patternLow
        val cov = data.optJSONObject("coverage")?.optJSONArray("surahs")
        val available = if (cov != null && cov.length() > 0) {
            (0 until cov.length()).map { cov.getInt(it) }
        } else rec.available
        return rec.copy(base = base, pattern = pattern, patternLow = low, available = available)
    }
}
