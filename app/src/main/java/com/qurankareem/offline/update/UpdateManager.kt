package com.qurankareem.offline.update

import android.app.Application
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.qurankareem.offline.data.SettingsStore
import com.qurankareem.offline.util.httpGetJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val size: Long,
    val releaseUrl: String,
    val notes: String
)

data class UpdateState(
    val checking: Boolean = false,
    val available: UpdateInfo? = null,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val readyToInstall: Boolean = false,
    val error: String? = null,
    val message: String? = null
) {
    val hasUpdate: Boolean get() = available != null
}

/**
 * Checks GitHub Releases for a newer APK, downloads it into cache/updates and opens the
 * system installer. Falls back to opening the release page in the browser if needed.
 */
class UpdateManager(
    private val app: Application,
    private val settings: SettingsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    val currentVersion: String
        get() = try {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "0"
        } catch (_: Exception) {
            "0"
        }

    private val cm = app.getSystemService(ConnectivityManager::class.java)

    private fun hasInternet(): Boolean {
        val caps = try {
            cm?.getNetworkCapabilities(cm.activeNetwork)
        } catch (_: Exception) {
            null
        } ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /** Silent background check at app start (at most every 6 hours, never shows errors). */
    fun checkIfStale() {
        scope.launch {
            val now = System.currentTimeMillis()
            if (now - settings.current().lastUpdateCheck < 6L * 3600 * 1000) return@launch
            if (!hasInternet()) return@launch
            checkInternal(manual = false)
        }
    }

    fun check(manual: Boolean = true) {
        scope.launch { checkInternal(manual) }
    }

    private suspend fun checkInternal(manual: Boolean) {
        if (_state.value.checking || _state.value.downloading) return
        _state.update { it.copy(checking = true, message = null, error = if (manual) null else it.error) }
        try {
            if (!hasInternet()) {
                _state.update {
                    it.copy(
                        checking = false,
                        message = if (manual) "تعذّر فحص التحديثات — تحقق من الاتصال بالإنترنت" else null
                    )
                }
                return
            }
            val root = httpGetJson(RELEASES_API) ?: throw IllegalStateException("no_response")
            val tag = root.optString("tag_name").trim()
            val releaseUrl = root.optString("html_url")
            val notes = root.optString("body").trim()
            val latestVersion = normalizeVersion(tag)
            var apkUrl: String? = null
            var apkSize = 0L
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url")
                        apkSize = a.optLong("size")
                        break
                    }
                }
            }
            settings.setLastUpdateCheck(System.currentTimeMillis())
            if (latestVersion.isNotEmpty() && apkUrl != null && isNewer(latestVersion, currentVersion)) {
                _state.update {
                    it.copy(
                        checking = false,
                        available = UpdateInfo(latestVersion, apkUrl, apkSize, releaseUrl, notes),
                        message = null,
                        error = null,
                        progress = 0f,
                        readyToInstall = false
                    )
                }
            } else {
                _state.update {
                    it.copy(
                        checking = false,
                        available = null,
                        downloading = false,
                        readyToInstall = false,
                        error = null,
                        message = if (manual) "لا يوجد تحديث جديد — أنت تستخدم أحدث إصدار ($currentVersion)" else null
                    )
                }
            }
        } catch (_: Exception) {
            _state.update {
                it.copy(
                    checking = false,
                    message = if (manual) "تعذّر فحص التحديثات — تحقق من الاتصال بالإنترنت" else null
                )
            }
        }
    }

    /** Downloads the new APK (with progress) then opens the system installer. */
    fun downloadAndInstall() {
        val info = _state.value.available ?: run {
            openReleasePage()
            return
        }
        if (_state.value.downloading) return
        if (_state.value.readyToInstall) {
            installDownloaded(info)
            return
        }
        scope.launch {
            _state.update { it.copy(downloading = true, progress = 0f, error = null, message = null) }
            var conn: HttpURLConnection? = null
            try {
                val dir = File(app.cacheDir, "updates").apply { mkdirs() }
                val file = File(dir, "update-${info.version}.apk")
                val expected = info.size
                if (!(file.exists() && file.length() > 0L && (expected <= 0L || file.length() >= expected))) {
                    conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20000
                        readTimeout = 30000
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "QuranKareem-Updater")
                        setRequestProperty("Accept-Encoding", "identity")
                    }
                    val code = conn.responseCode
                    if (code != 200) throw IllegalStateException("http_$code")
                    val total = conn.contentLengthLong.takeIf { it > 0L } ?: expected
                    conn.inputStream.use { input ->
                        FileOutputStream(file, false).use { out ->
                            val buf = ByteArray(64 * 1024)
                            var done = 0L
                            var last = 0L
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                done += n
                                val now = System.currentTimeMillis()
                                if (now - last > 250L) {
                                    last = now
                                    _state.update {
                                        it.copy(progress = if (total > 0L) (done.toFloat() / total).coerceIn(0f, 1f) else 0f)
                                    }
                                }
                            }
                        }
                    }
                    conn.disconnect()
                    if (file.length() <= 0L) throw IllegalStateException("empty_file")
                }
                _state.update { it.copy(downloading = false, progress = 1f) }
                installDownloaded(info)
            } catch (_: Exception) {
                try {
                    conn?.disconnect()
                } catch (_: Exception) {
                }
                _state.update {
                    it.copy(
                        downloading = false,
                        error = "تعذّر تنزيل التحديث تلقائيًا. اضغط «تحديث» لفتح صفحة التحميل."
                    )
                }
            }
        }
    }

    private fun installDownloaded(info: UpdateInfo) {
        val file = File(File(app.cacheDir, "updates"), "update-${info.version}.apk")
        if (!file.exists() || file.length() <= 0L) {
            _state.update { it.copy(error = "ملف التحديث غير موجود. اضغط «تحديث» لفتح صفحة التحميل.", available = info) }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !app.packageManager.canRequestPackageInstalls()) {
            _state.update {
                it.copy(
                    readyToInstall = true,
                    message = "اسمح لدولة التلاوة بتثبيت التطبيقات ثم ارجع للتطبيق لإكمال التحديث"
                )
            }
            try {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                app.startActivity(intent)
            } catch (_: Exception) {
                openReleasePage()
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            app.startActivity(intent)
            _state.update { it.copy(message = "سيظهر لك مربع تثبيت التحديث — اضغط «تثبيت»") }
        } catch (_: Exception) {
            _state.update {
                it.copy(error = "تعذّر فتح التثبيت تلقائيًا. اضغط «تحديث» لفتح صفحة التحميل.", readyToInstall = false)
            }
        }
    }

    /** Called when the activity resumes, to continue installing after the user granted permission. */
    fun onAppResumed() {
        val s = _state.value
        if (s.readyToInstall && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val granted = try {
                app.packageManager.canRequestPackageInstalls()
            } catch (_: Exception) {
                false
            }
            if (granted) installDownloaded(s.available ?: return)
        }
    }

    /** Opens the GitHub release page in the browser (fallback path). */
    fun openReleasePage() {
        val info = _state.value.available
        val url = info?.releaseUrl?.takeIf { it.isNotEmpty() } ?: RELEASES_PAGE
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun normalizeVersion(v: String): String =
        v.trim().removePrefix("v").removePrefix("V").substringBefore(' ').substringBefore('-')

    private fun isNewer(latest: String, current: String): Boolean {
        fun parts(s: String): List<Int> =
            s.split('.').map { it.toIntOrNull() ?: 0 }
        val a = parts(normalizeVersion(latest))
        val b = parts(normalizeVersion(current))
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    companion object {
        private const val RELEASES_API = "https://api.github.com/repos/railsquran-commits/quran-kareem/releases/latest"
        private const val RELEASES_PAGE = "https://github.com/railsquran-commits/quran-kareem/releases/latest"
    }
}
