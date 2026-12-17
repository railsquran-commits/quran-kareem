package com.qurankareem.offline.util

import com.qurankareem.offline.data.TrackItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Nourelquran has no permanent MP3 links. Its play page embeds a signed media URL
 * (token + expiry), so we read it right before playing or downloading.
 */
object AudioResolver {
    private val MP3_RE = Regex("""https://media\.nourelquran\.com/[A-Za-z0-9_./-]+\.mp3\?token=[A-Za-z0-9_-]+(?:&amp;|&)expires=\d+""")

    suspend fun resolveOnlineUrl(track: TrackItem): String? = withContext(Dispatchers.IO) {
        val page = track.pageUrl ?: return@withContext null
        val html = httpGet(page) ?: return@withContext null
        MP3_RE.find(html)?.value?.replace("&amp;", "&")
    }
}
