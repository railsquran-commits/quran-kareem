package com.qurankareem.offline.download

import android.app.Application
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.data.Repo
import com.qurankareem.offline.data.SettingsStore
import com.qurankareem.offline.data.TrackItem
import com.qurankareem.offline.util.AudioResolver
import com.qurankareem.offline.util.USER_AGENT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads surah files to app-private storage with a queue, resumable Range requests,
 * retries and an optional "Wi‑Fi only" rule.
 */
class DownloadEngine(
    private val app: Application,
    private val repo: Repo,
    private val settings: SettingsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var workerJob: Job? = null
    private var currentJob: Job? = null

    @Volatile
    private var currentKey: String? = null

    private val cm = app.getSystemService(ConnectivityManager::class.java)

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = onNetworkChanged()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = onNetworkChanged()
    }

    init {
        try {
            cm.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Exception) {
        }
    }

    /** Called at app start: resumes tasks that were interrupted by a process kill. */
    fun recover() {
        scope.launch {
            repo.resetInFlightToQueued()
            if (repo.downloads.value.any { it.status == DownloadRow.QUEUED }) {
                if (canDownloadNow()) ensureWorker()
            }
        }
    }

    fun enqueue(tracks: List<TrackItem>) {
        if (tracks.isEmpty()) return
        scope.launch {
            val s = settings.current()
            val existing = repo.downloads.value.associateBy { it.track.key }
            val now = System.currentTimeMillis()
            val rows = tracks.mapIndexedNotNull { index, t ->
                val ex = existing[t.key]
                if (ex != null && ex.status != DownloadRow.FAILED) return@mapIndexedNotNull null
                val url = if (s.lowQuality) (t.urlLow ?: t.url) else t.url
                DownloadRow(
                    track = t.copy(url = url),
                    fileName = fileNameFor(t),
                    total = 0L,
                    done = 0L,
                    status = DownloadRow.QUEUED,
                    error = null,
                    createdAt = now + index
                )
            }
            if (rows.isEmpty()) return@launch
            repo.enqueueDownloads(rows)
            if (canDownloadNow()) {
                DownloadService.start(app)
                ensureWorker()
            } else {
                repo.updateStatus(rows.first().track.key, DownloadRow.WAITING, waitingMessage())
                // Wait for the network callback; the rest stay queued.
            }
        }
    }

    fun cancel(key: String) {
        scope.launch {
            if (currentKey == key) currentJob?.cancel()
            repo.deleteDownload(key)
        }
    }

    fun delete(key: String) = cancel(key)

    fun deleteAll() {
        scope.launch {
            currentJob?.cancel()
            repo.downloads.value.filter { it.status == DownloadRow.DONE || it.status == DownloadRow.FAILED }.forEach {
                repo.deleteDownload(it.track.key)
            }
        }
    }

    fun deleteKeys(keys: List<String>) {
        scope.launch {
            keys.forEach { key ->
                if (currentKey == key) currentJob?.cancel()
                repo.deleteDownload(key)
            }
        }
    }

    fun retry(key: String) {
        scope.launch {
            val row = repo.downloads.value.firstOrNull { it.track.key == key } ?: return@launch
            if (row.status == DownloadRow.FAILED || row.status == DownloadRow.WAITING) {
                repo.updateStatus(key, DownloadRow.QUEUED, null)
                if (canDownloadNow()) {
                    DownloadService.start(app)
                    ensureWorker()
                }
            }
        }
    }

    private fun fileNameFor(track: TrackItem): String {
        val folder = sanitize(track.recitationId)
        return "audio/$folder/${sanitize(track.key)}.mp3"
    }

    private fun sanitize(value: String): String = value.replace(Regex("[^A-Za-z0-9]+"), "_").trim('_').ifEmpty { "track" }

    @Synchronized
    private fun ensureWorker() {
        if (workerJob?.isActive == true) return
        workerJob = scope.launch { processQueue() }
    }

    private suspend fun processQueue() {
        try {
            while (true) {
                val next = repo.downloads.value
                    .filter { it.status == DownloadRow.QUEUED }
                    .minByOrNull { it.createdAt } ?: break
                if (!canDownloadNow()) {
                    repo.updateStatus(next.track.key, DownloadRow.WAITING, waitingMessage())
                    continue
                }
                val job = scope.async { downloadOne(next) }
                currentJob = job
                try {
                    job.await()
                } catch (_: CancellationException) {
                    // single item cancelled by the user (row already removed)
                } finally {
                    currentJob = null
                }
            }
        } finally {
            currentKey = null
            DownloadService.stop(app)
            synchronized(this) { workerJob = null }
            // If something was queued just as the loop ended, run again.
            if (repo.downloads.value.any { it.status == DownloadRow.QUEUED } && canDownloadNow()) ensureWorker()
        }
    }

    private suspend fun downloadOne(row: DownloadRow) {
        val key = row.track.key
        currentKey = key
        repo.updateStatus(key, DownloadRow.DOWNLOADING, null)
        DownloadService.update(app, row.track.title, row.track.reciterName, row.done, row.total)

        var attempt = 0
        while (attempt < 5) {
            if (!canDownloadNow()) {
                repo.updateStatus(key, DownloadRow.WAITING, waitingMessage())
                currentKey = null
                return
            }
            var conn: HttpURLConnection? = null
            try {
                val url = row.track.url ?: AudioResolver.resolveOnlineUrl(row.track)
                    ?: throw IOException("no_url")
                val file = File(app.filesDir, row.fileName)
                file.parentFile?.mkdirs()
                var existing = if (file.exists()) file.length() else 0L

                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 20000
                    readTimeout = 30000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", USER_AGENT)
                    setRequestProperty("Accept-Encoding", "identity")
                    if (existing > 0L) setRequestProperty("Range", "bytes=$existing-")
                }
                val code = conn.responseCode

                if (code == 416) {
                    val total = conn.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: -1L
                    conn.disconnect()
                    if (total > 0L && existing >= total) {
                        repo.updateProgress(key, existing, total)
                        repo.updateStatus(key, DownloadRow.DONE, null)
                        currentKey = null
                        DownloadService.update(app, null, null, 0, 0)
                        return
                    }
                    file.delete()
                    throw IOException("range_416")
                }
                if (code != 200 && code != 206) {
                    conn.disconnect()
                    if (code == 404 || code == 403) {
                        repo.updateStatus(key, DownloadRow.FAILED, "الملف غير متوفر على المصدر")
                        currentKey = null
                        return
                    }
                    throw IOException("http_$code")
                }
                if (code == 200 && existing > 0L) {
                    // Server ignored the Range header: start over.
                    FileOutputStream(file, false).close()
                    existing = 0L
                }
                val contentLength = conn.contentLengthLong
                val total = when {
                    code == 206 -> conn.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: (existing + contentLength)
                    else -> contentLength
                }
                var done = existing
                conn.inputStream.use { input ->
                    FileOutputStream(file, existing > 0L && code == 206).use { out ->
                        val buffer = ByteArray(64 * 1024)
                        var lastUpdate = 0L
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            out.write(buffer, 0, n)
                            done += n
                            val now = System.currentTimeMillis()
                            if (now - lastUpdate > 350L) {
                                lastUpdate = now
                                repo.updateProgress(key, done, total)
                                DownloadService.update(app, row.track.title, row.track.reciterName, done, total)
                            }
                        }
                    }
                }
                conn.disconnect()
                if (total > 0L && done < total) throw IOException("incomplete")
                if (done <= 0L) throw IOException("empty_file")
                repo.updateProgress(key, done, if (total > 0L) total else done)
                repo.updateStatus(key, DownloadRow.DONE, null)
                currentKey = null
                DownloadService.update(app, row.track.title, row.track.reciterName, done, done)
                return
            } catch (e: CancellationException) {
                try {
                    conn?.disconnect()
                } catch (_: Exception) {
                }
                currentKey = null
                throw e
            } catch (_: Exception) {
                try {
                    conn?.disconnect()
                } catch (_: Exception) {
                }
                attempt++
                if (!canDownloadNow()) {
                    repo.updateStatus(key, DownloadRow.WAITING, waitingMessage())
                    currentKey = null
                    return
                }
                if (attempt >= 5) {
                    repo.updateStatus(key, DownloadRow.FAILED, "تعذر إكمال التحميل — تحقق من الاتصال وأعد المحاولة")
                    currentKey = null
                    DownloadService.update(app, null, null, 0, 0)
                    return
                }
                delay(1500L * attempt)
            }
        }
    }

    private fun onNetworkChanged() {
        scope.launch {
            if (!canDownloadNow()) return@launch
            val hasWaiting = repo.downloads.value.any { it.status == DownloadRow.WAITING }
            if (hasWaiting) {
                repo.requeueWaiting()
                DownloadService.start(app)
                ensureWorker()
            }
        }
    }

    private fun canDownloadNow(): Boolean {
        val caps = try {
            cm.getNetworkCapabilities(cm.activeNetwork)
        } catch (_: Exception) {
            null
        } ?: return false
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false
        return if (settings.current().wifiOnly) {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else true
    }

    private fun waitingMessage(): String =
        if (settings.current().wifiOnly) "بانتظار اتصال الواي فاي" else "بانتظار عودة الإنترنت"
}
