package com.qurankareem.offline.playback

import android.content.ComponentName
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.data.Repo
import com.qurankareem.offline.data.SettingsStore
import com.qurankareem.offline.data.TrackItem
import com.qurankareem.offline.util.AudioResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class PlayerState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val subtitle: String = "",
    val trackKey: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val sleepRemainingMs: Long = 0L,
    val error: String? = null
)

/**
 * UI-facing wrapper around the Media3 session. It resolves local files first,
 * then remote URLs, and keeps the "continue where you stopped" state.
 */
class PlayerController(
    private val context: Context,
    private val repo: Repo,
    private val settings: SettingsStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val cm = context.getSystemService(ConnectivityManager::class.java)

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private val tracks = ConcurrentHashMap<String, TrackItem>()
    private var tickJob: Job? = null
    private var sleepJob: Job? = null
    private var lastSavedAt = 0L

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFrom(player)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            controller?.let {
                syncFrom(it)
                if (!isPlaying) saveNow(it)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isLoading = false,
                    error = "تعذر تشغيل التلاوة. تحقق من الاتصال أو حمّل السورة أولًا."
                )
            }
        }
    }

    fun connect() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            try {
                val c = future.get()
                controller = c
                c.addListener(listener)
                syncFrom(c)
                tickJob?.cancel()
                tickJob = scope.launch {
                    while (isActive) {
                        delay(500)
                        controller?.let {
                            syncFrom(it)
                            maybeSave(it)
                        }
                    }
                }
            } catch (_: Exception) {
                _state.update { it.copy(connected = false) }
            }
        }, MoreExecutors.directExecutor())
    }

    private fun syncFrom(p: Player) {
        val item = p.currentMediaItem
        val key = item?.mediaId ?: _state.value.trackKey
        val known = key?.let { tracks[it] }
        val dur = p.duration.let { if (it > 0L && it != C.TIME_UNSET) it else 0L }
        _state.update { old ->
            old.copy(
                connected = true,
                isPlaying = p.isPlaying,
                title = known?.title ?: item?.mediaMetadata?.title?.toString() ?: old.title,
                subtitle = known?.let { "${it.reciterName} · ${it.recitationLabel}" } ?: old.subtitle,
                trackKey = key,
                positionMs = if (item != null) p.currentPosition.coerceAtLeast(0L) else old.positionMs,
                durationMs = dur,
                repeatMode = p.repeatMode,
                hasNext = p.hasNextMediaItem(),
                hasPrevious = p.hasPreviousMediaItem(),
                isLoading = old.isLoading && p.playbackState != Player.STATE_READY &&
                    p.playbackState != Player.STATE_IDLE && p.playbackState != Player.STATE_ENDED
            )
        }
    }

    private fun maybeSave(p: Player) {
        val item = p.currentMediaItem ?: return
        if (p.playbackState == Player.STATE_IDLE) return
        val now = System.currentTimeMillis()
        if (now - lastSavedAt < 4000L) return
        lastSavedAt = now
        saveNow(p)
    }

    private fun saveNow(p: Player) {
        val key = p.currentMediaItem?.mediaId ?: return
        val track = tracks[key] ?: return
        val pos = p.currentPosition.coerceAtLeast(0L)
        scope.launch { settings.saveLast(track, pos) }
    }

    private suspend fun resolve(track: TrackItem): String? {
        if (track.key.startsWith("user:")) {
            val id = track.key.removePrefix("user:").toLongOrNull() ?: return null
            val row = repo.userAudio.value.firstOrNull { it.id == id } ?: return null
            val file = File(context.filesDir, row.fileName)
            return if (file.exists()) Uri.fromFile(file).toString() else null
        }
        val dl = repo.downloads.value.firstOrNull { it.track.key == track.key && it.status == DownloadRow.DONE }
        if (dl != null) {
            val file = File(context.filesDir, dl.fileName)
            if (file.exists() && file.length() > 0L) return Uri.fromFile(file).toString()
        }
        // Only keep remote tracks in the queue while there is a network, so offline
        // playback of a downloaded surah ends cleanly instead of failing on the next one.
        if (!hasInternet()) return null
        if (track.url != null) return track.url
        return AudioResolver.resolveOnlineUrl(track)
    }

    private fun hasInternet(): Boolean {
        val caps = try {
            cm?.getNetworkCapabilities(cm.activeNetwork)
        } catch (_: Exception) {
            null
        } ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun mediaItem(track: TrackItem, uri: String): MediaItem =
        MediaItem.Builder()
            .setMediaId(track.key)
            .setUri(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.reciterName)
                    .setAlbumTitle(track.recitationLabel)
                    .build()
            )
            .build()

    /** Replaces the queue and starts playing at [startIndex]. */
    fun playTracks(queue: List<TrackItem>, startIndex: Int, startPositionMs: Long = 0L) {
        if (queue.isEmpty()) return
        val start = queue.getOrNull(startIndex) ?: queue.first()
        _state.update {
            it.copy(
                isLoading = true,
                error = null,
                title = start.title,
                subtitle = "${start.reciterName} · ${start.recitationLabel}",
                trackKey = start.key,
                positionMs = startPositionMs,
                durationMs = 0L,
                isPlaying = false
            )
        }
        scope.launch {
            val resolved = queue.mapIndexed { idx, t -> async(Dispatchers.IO) { idx to resolve(t) } }.awaitAll()
            val built = mutableListOf<Pair<Int, MediaItem>>()
            for ((idx, uri) in resolved) {
                if (uri != null) {
                    val t = queue[idx]
                    tracks[t.key] = t
                    built.add(idx to mediaItem(t, uri))
                }
            }
            val c = controller
            if (built.isEmpty() || c == null) {
                _state.update {
                    it.copy(
                        isLoading = false,
                        error = "هذه التلاوة تحتاج اتصالًا بالإنترنت مرة واحدة على الأقل."
                    )
                }
                return@launch
            }
            val targetPos = built.indexOfFirst { it.first == startIndex }.let { if (it >= 0) it else 0 }
            val items = built.map { it.second }
            c.setMediaItems(items, targetPos, startPositionMs.coerceAtLeast(0L))
            c.prepare()
            c.play()
            lastSavedAt = 0L
            scope.launch { settings.saveLast(start, startPositionMs.coerceAtLeast(0L)) }
        }
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0, 0L)
            if (c.mediaItemCount == 0) return
            c.play()
        }
    }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem()
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3500L) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
        } else {
            c.seekTo(0L)
        }
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms.coerceAtLeast(0L))
    }

    /** OFF -> ALL -> ONE -> OFF */
    fun cycleRepeatMode() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepRemainingMs = 0L) }
            return
        }
        val endAt = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepRemainingMs = minutes * 60_000L) }
        sleepJob = scope.launch {
            while (isActive) {
                val remaining = endAt - System.currentTimeMillis()
                if (remaining <= 0L) {
                    controller?.pause()
                    _state.update { it.copy(sleepRemainingMs = 0L) }
                    break
                }
                _state.update { it.copy(sleepRemainingMs = remaining) }
                delay(1000L)
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
