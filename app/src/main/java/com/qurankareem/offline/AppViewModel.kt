package com.qurankareem.offline

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.qurankareem.offline.data.AppSettings
import com.qurankareem.offline.data.Catalog
import com.qurankareem.offline.data.CatalogTrack
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.data.FavoriteItem
import com.qurankareem.offline.data.Recitation
import com.qurankareem.offline.data.Reciter
import com.qurankareem.offline.data.TrackItem
import com.qurankareem.offline.data.UserAudioRow
import com.qurankareem.offline.data.buildTracks
import com.qurankareem.offline.data.recitationFor
import com.qurankareem.offline.playback.PlayerState
import com.qurankareem.offline.update.UpdateState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PendingAudio(val uri: Uri, val name: String, val size: Long, val surah: Int?)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val qApp = app as QuranApp
    private val repo = qApp.repo
    private val settingsStore = qApp.settings
    private val catalogRepo = qApp.catalogRepo
    private val engine = qApp.downloads
    private val playerCtl = qApp.player

    val catalog: StateFlow<Catalog> = catalogRepo.catalog
    val downloads: StateFlow<List<DownloadRow>> = repo.downloads
    val favorites: StateFlow<List<FavoriteItem>> = repo.favorites
    val userAudio: StateFlow<List<UserAudioRow>> = repo.userAudio
    val settings: StateFlow<AppSettings> = settingsStore.state
    val player: StateFlow<PlayerState> = playerCtl.state
    val updates: StateFlow<UpdateState> = qApp.updates.state
    val versionName: String get() = qApp.updates.currentVersion

    private val _pending = MutableStateFlow<List<PendingAudio>>(emptyList())
    val pending: StateFlow<List<PendingAudio>> = _pending.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    init {
        refreshCatalogIfStale()
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun refreshCatalogIfStale() {
        viewModelScope.launch {
            if (_refreshing.value) return@launch
            _refreshing.value = true
            try {
                catalogRepo.refreshIfStale()
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun refreshCatalog(manual: Boolean = false) {
        viewModelScope.launch {
            _refreshing.value = true
            val ok = catalogRepo.refreshNow()
            _refreshing.value = false
            if (manual) showMessage(if (ok) "تم تحديث قائمة القراء من المصدر" else "تعذّر التحديث — تحقق من الاتصال")
        }
    }

    /** Bundled reciters + the user's own added audio shown as independent reciters. */
    fun allReciters(catalog: Catalog, userAudio: List<UserAudioRow>): List<Reciter> {
        val users = userAudio.groupBy { it.groupName }.map { (name, items) ->
            val rid = "user:$name"
            Reciter(
                id = rid,
                name = name,
                source = "user",
                ref = name,
                note = "تلاواتك المضافة — محفوظة داخل التطبيق وتعمل بدون إنترنت",
                recitations = listOf(
                    Recitation(
                        id = "$rid/all",
                        label = "ملفاتي الصوتية",
                        style = "user",
                        riwayah = "",
                        tracks = items.sortedWith(compareBy({ it.surah }, { it.id })).map { u ->
                            CatalogTrack(id = "user:${u.id}", title = u.title, surah = u.surah)
                        }
                    )
                )
            )
        }
        return catalog.reciters + users
    }

    fun tracksFor(reciter: Reciter, recitation: Recitation): List<TrackItem> =
        recitation.buildTracks(catalog.value.surahs, reciter)

    private fun queueFor(track: TrackItem): Pair<List<TrackItem>, Int> {
        if (track.reciterId.startsWith("user:")) {
            val rec = allReciters(catalog.value, userAudio.value).firstOrNull { it.id == track.reciterId }
            val recitation = rec?.recitations?.firstOrNull()
            if (rec != null && recitation != null) {
                val tracks = recitation.buildTracks(catalog.value.surahs, rec)
                val idx = tracks.indexOfFirst { it.key == track.key }.let { if (it >= 0) it else 0 }
                if (tracks.isNotEmpty()) return tracks to idx
            }
            return listOf(track) to 0
        }
        val pair = catalog.value.recitationFor(track.recitationId)
        if (pair != null) {
            val tracks = pair.second.buildTracks(catalog.value.surahs, pair.first)
            val idx = tracks.indexOfFirst { it.key == track.key }.let { if (it >= 0) it else 0 }
            if (tracks.isNotEmpty()) return tracks to idx
        }
        return listOf(track) to 0
    }

    fun findTrack(key: String?): TrackItem? {
        if (key == null) return null
        if (key.startsWith("user:")) {
            val id = key.removePrefix("user:").toLongOrNull() ?: return null
            val row = userAudio.value.firstOrNull { it.id == id } ?: return null
            val rid = "user:${row.groupName}"
            return TrackItem(
                key = key, title = row.title, surah = row.surah, reciterId = rid, reciterName = row.groupName,
                recitationId = "$rid/all", recitationLabel = "ملفاتي الصوتية", subtitle = ""
            )
        }
        val c = catalog.value
        for (r in c.reciters) {
            for (rec in r.recitations) {
                if (!key.startsWith(rec.id)) continue
                val t = rec.buildTracks(c.surahs, r).firstOrNull { it.key == key }
                if (t != null) return t
            }
        }
        return null
    }

    fun playTrack(track: TrackItem, startPositionMs: Long = 0L) {
        val (queue, idx) = queueFor(track)
        playerCtl.playTracks(queue, idx, startPositionMs)
    }

    fun playFromList(tracks: List<TrackItem>, index: Int) {
        playerCtl.playTracks(tracks, index)
    }

    fun playReciter(reciter: Reciter) {
        val rec = reciter.recitations.firstOrNull() ?: return
        val tracks = tracksFor(reciter, rec)
        if (tracks.isEmpty()) {
            showMessage("لا توجد تلاوات متاحة")
            return
        }
        playerCtl.playTracks(tracks, 0)
    }

    fun resumeLast() {
        val s = settings.value
        val track = s.lastTrack ?: return
        playTrack(track, s.lastPosition)
    }

    // ---------------- favorites ----------------

    fun toggleFavorite(track: TrackItem) {
        val added = repo.toggleFavorite(track)
        showMessage(if (added) "أُضيفت إلى المفضلة" else "أُزيلت من المفضلة")
    }

    fun removeFavorite(key: String) = repo.removeFavorite(key)

    // ---------------- downloads ----------------

    fun download(track: TrackItem) = engine.enqueue(listOf(track))
    fun downloadAll(tracks: List<TrackItem>) = engine.enqueue(tracks)
    fun cancelDownload(key: String) = engine.cancel(key)
    fun deleteDownload(key: String) = engine.delete(key)
    fun deleteDownloads(keys: List<String>) = engine.deleteKeys(keys)
    fun deleteAllDownloads() = engine.deleteAll()
    fun retryDownload(key: String) = engine.retry(key)

    fun setWifiOnly(value: Boolean) {
        viewModelScope.launch { settingsStore.setWifiOnly(value) }
    }

    fun setLowQuality(value: Boolean) {
        viewModelScope.launch { settingsStore.setLowQuality(value) }
    }

    // ---------------- player facade ----------------

    fun togglePlayPause() = playerCtl.togglePlayPause()
    fun next() = playerCtl.next()
    fun previous() = playerCtl.previous()
    fun seekTo(ms: Long) = playerCtl.seekTo(ms)
    fun cycleRepeatMode() = playerCtl.cycleRepeatMode()
    fun setSleepTimer(minutes: Int?) = playerCtl.setSleepTimer(minutes)
    fun clearError() = playerCtl.clearError()

    // ---------------- user added audio ----------------

    fun addPendingFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    var name = "ملف صوتي"
                    var size = 0L
                    try {
                        ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (ni >= 0) name = c.getString(ni) ?: name
                                val si = c.getColumnIndex(OpenableColumns.SIZE)
                                if (si >= 0) size = c.getLong(si)
                            }
                        }
                    } catch (_: Exception) {
                    }
                    PendingAudio(uri, name, size, null)
                }
            }
            _pending.value = _pending.value + added
        }
    }

    fun setPendingSurah(index: Int, surah: Int) {
        _pending.update { list -> list.mapIndexed { i, p -> if (i == index) p.copy(surah = surah) else p } }
    }

    fun removePending(index: Int) {
        _pending.update { list -> list.filterIndexed { i, _ -> i != index } }
    }

    fun saveUserAudio(name: String, onDone: () -> Unit) {
        val group = name.trim().ifEmpty { "صوتي" }
        val items = _pending.value
        if (items.isEmpty() || items.any { it.surah == null }) {
            showMessage("اختر ملفات MP3 وحدد السورة لكل ملف")
            return
        }
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                File(ctx.filesDir, "user_audio").mkdirs()
                var count = 0
                items.forEachIndexed { i, p ->
                    try {
                        val ext = p.name.substringAfterLast('.', "mp3").filter { it.isLetterOrDigit() }.ifEmpty { "mp3" }
                        val fileName = "user_audio/${System.currentTimeMillis()}_${i}.$ext"
                        val out = File(ctx.filesDir, fileName)
                        ctx.contentResolver.openInputStream(p.uri)?.use { input ->
                            out.outputStream().use { o -> input.copyTo(o) }
                        }
                        if (out.exists() && out.length() > 0L) {
                            val surah = p.surah!!
                            val sName = catalog.value.surahs.firstOrNull { it.number == surah }?.name ?: ""
                            repo.addUserAudio(group, surah, "سورة $sName", fileName, out.length())
                            count++
                        }
                    } catch (_: Exception) {
                    }
                }
                count
            }
            if (saved > 0) {
                _pending.value = emptyList()
                showMessage("تمت إضافة $saved تلاوة إلى «$group»")
                onDone()
            } else {
                showMessage("تعذّر حفظ الملفات")
            }
        }
    }

    fun deleteUserAudio(id: Long) = repo.deleteUserAudio(id)

    // ---------------- app updates ----------------

    fun checkUpdates() = qApp.updates.check(manual = true)
    fun startUpdate() = qApp.updates.downloadAndInstall()
    fun openUpdatePage() = qApp.updates.openReleasePage()
    fun onAppResumed() = qApp.updates.onAppResumed()

    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val ctx = getApplication<Application>()
                ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                File(ctx.filesDir, "catalog_cache.json").delete()
            }
            showMessage("تم مسح الكاش")
        }
    }
}
