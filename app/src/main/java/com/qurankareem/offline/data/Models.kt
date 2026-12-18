package com.qurankareem.offline.data

import com.qurankareem.offline.util.toArabicDigits
import kotlinx.serialization.Serializable

@Serializable
data class Surah(
    val number: Int,
    val name: String,
    val ayahs: Int,
    val makki: Boolean
)

/** An explicit track (used for Nourelquran recordings and user added files). */
@Serializable
data class CatalogTrack(
    val id: String,
    val title: String,
    val surah: Int? = null,
    val label: String? = null,
    val url: String? = null
)

@Serializable
data class Recitation(
    val id: String,
    val label: String,
    val style: String = "murattal",
    val riwayah: String = "حفص عن عاصم",
    val base: String? = null,
    val pattern: String? = null,
    val patternLow: String? = null,
    val available: List<Int> = emptyList(),
    val tracks: List<CatalogTrack> = emptyList()
) {
    fun urlFor(number: Int, low: Boolean = false): String? {
        val b = base ?: return null
        val p = if (low && patternLow != null) patternLow else (pattern ?: return null)
        return b + p.replace("{surah:03d}", number.toString().padStart(3, '0'))
    }

    val isUser: Boolean get() = style == "user"
}

@Serializable
data class Reciter(
    val id: String,
    val name: String,
    val source: String,
    val ref: String = "",
    val note: String? = null,
    val recitations: List<Recitation> = emptyList()
) {
    val isUser: Boolean get() = source == "user"
    val isFullMushaf: Boolean get() = recitations.any { it.available.size >= 114 }
    val totalTracks: Int get() = recitations.maxOfOrNull { if (it.tracks.isNotEmpty()) it.tracks.size else it.available.size } ?: 0
}

@Serializable
data class Catalog(
    val version: Int = 1,
    val surahs: List<Surah> = emptyList(),
    val reciters: List<Reciter> = emptyList()
)

/** One playable / downloadable item (a surah or a recording). */
@Serializable
data class TrackItem(
    val key: String,
    val title: String,
    val surah: Int? = null,
    val url: String? = null,
    val urlLow: String? = null,
    val pageUrl: String? = null,
    val nqId: String? = null,
    val reciterId: String,
    val reciterName: String,
    val recitationId: String,
    val recitationLabel: String,
    val subtitle: String = ""
)

fun Recitation.buildTracks(surahs: List<Surah>, reciter: Reciter): List<TrackItem> {
    if (tracks.isNotEmpty()) {
        return tracks.map { t ->
            val nq = if (t.id.startsWith("nourelquran:")) t.id.removePrefix("nourelquran:") else null
            TrackItem(
                key = t.id,
                title = t.title,
                surah = t.surah,
                url = t.url,
                urlLow = null,
                pageUrl = if (nq != null) "https://www.nourelquran.com/play-$nq.html?ref=site" else null,
                nqId = nq,
                reciterId = reciter.id,
                reciterName = reciter.name,
                recitationId = id,
                recitationLabel = label,
                subtitle = t.label ?: ""
            )
        }
    }
    return available.sorted().map { n ->
        val s = surahs.firstOrNull { it.number == n }
        val nm = s?.name ?: ""
        TrackItem(
            key = "$id#$n",
            title = "سورة $nm",
            surah = n,
            url = urlFor(n, false),
            urlLow = if (patternLow != null) urlFor(n, true) else null,
            reciterId = reciter.id,
            reciterName = reciter.name,
            recitationId = id,
            recitationLabel = label,
            subtitle = if (s != null) "${s.ayahs.toArabicDigits()} آية · ${if (s.makki) "مكية" else "مدنية"}" else ""
        )
    }
}

fun Catalog.reciterFor(id: String): Reciter? = reciters.firstOrNull { it.id == id }

fun Catalog.recitationFor(recitationId: String): Pair<Reciter, Recitation>? {
    for (r in reciters) for (rec in r.recitations) if (rec.id == recitationId) return r to rec
    return null
}
