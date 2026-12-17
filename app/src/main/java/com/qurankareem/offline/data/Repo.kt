package com.qurankareem.offline.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

data class FavoriteItem(val track: TrackItem, val createdAt: Long)

data class DownloadRow(
    val track: TrackItem,
    val fileName: String,
    val total: Long,
    val done: Long,
    val status: String,
    val error: String? = null,
    val createdAt: Long
) {
    val progress: Float
        get() = if (total > 0L) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    companion object {
        const val QUEUED = "queued"
        const val DOWNLOADING = "downloading"
        const val WAITING = "waiting"
        const val DONE = "done"
        const val FAILED = "failed"
    }
}

data class UserAudioRow(
    val id: Long,
    val groupName: String,
    val surah: Int,
    val title: String,
    val fileName: String,
    val size: Long,
    val createdAt: Long
)

private class DbHelper(context: Context) : SQLiteOpenHelper(context, "quran.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE favorites (track_key TEXT PRIMARY KEY, payload TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL(
            "CREATE TABLE downloads (track_key TEXT PRIMARY KEY, payload TEXT NOT NULL, file_name TEXT NOT NULL, " +
                "total INTEGER NOT NULL DEFAULT 0, done INTEGER NOT NULL DEFAULT 0, status TEXT NOT NULL, error TEXT, created_at INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE user_audio (id INTEGER PRIMARY KEY AUTOINCREMENT, group_name TEXT NOT NULL, surah INTEGER NOT NULL, " +
                "title TEXT NOT NULL, file_name TEXT NOT NULL, size INTEGER NOT NULL, created_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // no migrations yet (version 1)
    }
}

/**
 * Simple persistent store for favorites, download tasks and user-added audio.
 * State is exposed as StateFlows so Compose updates instantly.
 */
class Repo(context: Context) {
    private val appContext = context.applicationContext
    private val db = DbHelper(appContext)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val _favorites = MutableStateFlow<List<FavoriteItem>>(emptyList())
    val favorites: StateFlow<List<FavoriteItem>> = _favorites.asStateFlow()

    private val _downloads = MutableStateFlow<List<DownloadRow>>(emptyList())
    val downloads: StateFlow<List<DownloadRow>> = _downloads.asStateFlow()

    private val _userAudio = MutableStateFlow<List<UserAudioRow>>(emptyList())
    val userAudio: StateFlow<List<UserAudioRow>> = _userAudio.asStateFlow()

    init {
        reloadAll()
    }

    @Synchronized
    fun reloadAll() {
        loadFavorites()
        loadDownloads()
        loadUserAudio()
    }

    // ---------------- favorites ----------------

    @Synchronized
    fun loadFavorites() {
        val list = mutableListOf<FavoriteItem>()
        db.readableDatabase.rawQuery("SELECT payload, created_at FROM favorites ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val t = runCatching { json.decodeFromString<TrackItem>(c.getString(0)) }.getOrNull() ?: continue
                list.add(FavoriteItem(t, c.getLong(1)))
            }
        }
        _favorites.value = list
    }

    @Synchronized
    fun addFavorite(track: TrackItem) {
        val cv = ContentValues().apply {
            put("track_key", track.key)
            put("payload", json.encodeToString(track))
            put("created_at", System.currentTimeMillis())
        }
        db.writableDatabase.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        loadFavorites()
    }

    @Synchronized
    fun removeFavorite(key: String) {
        db.writableDatabase.delete("favorites", "track_key = ?", arrayOf(key))
        loadFavorites()
    }

    @Synchronized
    fun toggleFavorite(track: TrackItem): Boolean {
        val exists = _favorites.value.any { it.track.key == track.key }
        if (exists) removeFavorite(track.key) else addFavorite(track)
        return !exists
    }

    // ---------------- downloads ----------------

    private fun downloadValues(row: DownloadRow): ContentValues = ContentValues().apply {
        put("track_key", row.track.key)
        put("payload", json.encodeToString(row.track))
        put("file_name", row.fileName)
        put("total", row.total)
        put("done", row.done)
        put("status", row.status)
        if (row.error == null) putNull("error") else put("error", row.error)
        put("created_at", row.createdAt)
    }

    @Synchronized
    fun loadDownloads() {
        val list = mutableListOf<DownloadRow>()
        db.readableDatabase.rawQuery(
            "SELECT payload, file_name, total, done, status, error, created_at FROM downloads ORDER BY created_at ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val t = runCatching { json.decodeFromString<TrackItem>(c.getString(0)) }.getOrNull() ?: continue
                list.add(
                    DownloadRow(
                        track = t,
                        fileName = c.getString(1),
                        total = c.getLong(2),
                        done = c.getLong(3),
                        status = c.getString(4),
                        error = if (c.isNull(5)) null else c.getString(5),
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
        _downloads.value = list
    }

    @Synchronized
    fun enqueueDownloads(rows: List<DownloadRow>) {
        val w = db.writableDatabase
        for (r in rows) w.insertWithOnConflict("downloads", null, downloadValues(r), SQLiteDatabase.CONFLICT_REPLACE)
        loadDownloads()
    }

    @Synchronized
    fun updateProgress(key: String, done: Long, total: Long) {
        val cv = ContentValues().apply {
            put("done", done)
            if (total > 0) put("total", total)
        }
        db.writableDatabase.update("downloads", cv, "track_key = ?", arrayOf(key))
        loadDownloads()
    }

    @Synchronized
    fun updateStatus(key: String, status: String, error: String? = null) {
        val cv = ContentValues().apply {
            put("status", status)
            if (error == null) putNull("error") else put("error", error)
        }
        db.writableDatabase.update("downloads", cv, "track_key = ?", arrayOf(key))
        loadDownloads()
    }

    @Synchronized
    fun resetInFlightToQueued() {
        db.writableDatabase.execSQL("UPDATE downloads SET status = ?, error = NULL WHERE status = ?", arrayOf(DownloadRow.QUEUED, DownloadRow.DOWNLOADING))
        loadDownloads()
    }

    @Synchronized
    fun requeueWaiting() {
        db.writableDatabase.execSQL("UPDATE downloads SET status = ?, error = NULL WHERE status = ?", arrayOf(DownloadRow.QUEUED, DownloadRow.WAITING))
        loadDownloads()
    }

    @Synchronized
    fun deleteDownload(key: String) {
        val row = _downloads.value.firstOrNull { it.track.key == key }
        if (row != null) File(appContext.filesDir, row.fileName).delete()
        db.writableDatabase.delete("downloads", "track_key = ?", arrayOf(key))
        loadDownloads()
    }

    fun downloadFile(row: DownloadRow): File = File(appContext.filesDir, row.fileName)

    // ---------------- user added audio ----------------

    @Synchronized
    fun loadUserAudio() {
        val list = mutableListOf<UserAudioRow>()
        db.readableDatabase.rawQuery(
            "SELECT id, group_name, surah, title, file_name, size, created_at FROM user_audio ORDER BY group_name ASC, surah ASC, id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    UserAudioRow(
                        id = c.getLong(0),
                        groupName = c.getString(1),
                        surah = c.getInt(2),
                        title = c.getString(3),
                        fileName = c.getString(4),
                        size = c.getLong(5),
                        createdAt = c.getLong(6)
                    )
                )
            }
        }
        _userAudio.value = list
    }

    @Synchronized
    fun addUserAudio(groupName: String, surah: Int, title: String, fileName: String, size: Long): Long {
        val cv = ContentValues().apply {
            put("group_name", groupName)
            put("surah", surah)
            put("title", title)
            put("file_name", fileName)
            put("size", size)
            put("created_at", System.currentTimeMillis())
        }
        val id = db.writableDatabase.insert("user_audio", null, cv)
        loadUserAudio()
        return id
    }

    @Synchronized
    fun deleteUserAudio(id: Long) {
        val row = _userAudio.value.firstOrNull { it.id == id }
        if (row != null) File(appContext.filesDir, row.fileName).delete()
        db.writableDatabase.delete("user_audio", "id = ?", arrayOf(id.toString()))
        loadUserAudio()
    }

    fun userFile(row: UserAudioRow): File = File(appContext.filesDir, row.fileName)
}
