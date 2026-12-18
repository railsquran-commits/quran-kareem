package com.qurankareem.offline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.data.TrackItem
import com.qurankareem.offline.util.toArabicDigits

@Composable
fun ReciterScreen(
    vm: AppViewModel,
    reciterId: String,
    onBack: () -> Unit
) {
    val catalog by vm.catalog.collectAsState()
    val userAudio by vm.userAudio.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val settings by vm.settings.collectAsState()
    val player by vm.player.collectAsState()

    val all = remember(catalog, userAudio) { vm.allReciters(catalog, userAudio) }
    val reciter = all.firstOrNull { it.id == reciterId }

    if (reciter == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar(title = "القارئ", onBack = onBack)
            EmptyState(title = "لم يعد هذا القارئ متاحًا", subtitle = "ارجع إلى قائمة القرّاء")
        }
        return
    }

    var recIndex by remember(reciterId) { mutableStateOf(0) }
    val recitation = reciter.recitations.getOrNull(recIndex) ?: reciter.recitations.firstOrNull()
    if (recitation == null) {
        Column(Modifier.fillMaxSize()) {
            TopBar(title = reciter.name, onBack = onBack)
            EmptyState(title = "لا توجد تلاوات متاحة")
        }
        return
    }

    val tracks = remember(reciter, recitation, catalog) { vm.tracksFor(reciter, recitation) }
    val dlByKey = remember(downloads) { downloads.associateBy { it.track.key } }
    val favKeys = remember(favorites) { favorites.map { it.track.key }.toSet() }
    var showAllDialog by remember { mutableStateOf(false) }
    val remaining = tracks.count { t ->
        val s = dlByKey[t.key]?.status
        s != DownloadRow.DONE && s != DownloadRow.DOWNLOADING && s != DownloadRow.QUEUED && s != DownloadRow.WAITING
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(title = reciter.name, subtitle = reciterSubtitle(reciter), onBack = onBack)

        if (!reciter.note.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = CardNavy2,
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.2f))
            ) {
                Text(
                    text = reciter.note,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        if (reciter.recitations.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(reciter.recitations, key = { _, r -> r.id }) { i, r ->
                    ChoiceChip(text = r.label, selected = i == recIndex, onClick = { recIndex = i })
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${tracks.size.toArabicDigits()} ${if (reciter.source == "nourelquran" || reciter.source == "abdullah" || reciter.source == "nawadir") "تسجيلًا" else "سورة/تلاوة"}",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.weight(1f))
            if (!reciter.isUser) {
                Button(
                    onClick = {
                        if (remaining == 0) vm.showMessage("كل التلاوات المتاحة محمّلة بالفعل")
                        else showAllDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (reciter.isFullMushaf) "تحميل كل القرآن" else "تحميل الكل", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (tracks.isEmpty()) {
            EmptyState(title = "لا توجد تلاوات متاحة", subtitle = "اختر تلاوة أخرى إن وجدت")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tracks, key = { _, t -> t.key }) { index, track ->
                    val dl = dlByKey[track.key]
                    if (dl != null) {
                        // keep downloaded items in sync while the list recomposes
                        TrackRow(
                            index = index,
                            track = track,
                            dl = dl,
                            isFavorite = track.key in favKeys,
                            isCurrent = player.trackKey == track.key,
                            isPlaying = player.trackKey == track.key && player.isPlaying,
                            isUser = reciter.isUser,
                            onClick = { vm.playTrack(track) },
                            onToggleFavorite = { vm.toggleFavorite(track) },
                            onDownload = { vm.download(track) },
                            onCancel = { vm.cancelDownload(track.key) },
                            onRetry = { vm.retryDownload(track.key) },
                            onDelete = { vm.deleteDownload(track.key) }
                        )
                    } else {
                        TrackRow(
                            index = index,
                            track = track,
                            dl = null,
                            isFavorite = track.key in favKeys,
                            isCurrent = player.trackKey == track.key,
                            isPlaying = player.trackKey == track.key && player.isPlaying,
                            isUser = reciter.isUser,
                            onClick = { vm.playTrack(track) },
                            onToggleFavorite = { vm.toggleFavorite(track) },
                            onDownload = { vm.download(track) },
                            onCancel = { vm.cancelDownload(track.key) },
                            onRetry = { vm.retryDownload(track.key) },
                            onDelete = { vm.deleteDownload(track.key) }
                        )
                    }
                }
            }
        }
    }

    if (showAllDialog) {
        AlertDialog(
            onDismissRequest = { showAllDialog = false },
            containerColor = CardNavy,
            title = {
                Text(if (reciter.isFullMushaf) "تحميل كل القرآن" else "تحميل الكل", fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, color = Gold)
            },
            text = {
                Text(
                    text = "سيتم تحميل ${remaining.toArabicDigits()} تلاوة غير محمّلة للقارئ «${reciter.name}».\n\n" +
                        "الحجم قد يصل إلى 600 ميجا – 2 جيجا للقارئ الواحد. تأكد من وجود مساحة كافية على جهازك، ويُفضّل استخدام الواي فاي.\n\n" +
                        if (settings.wifiOnly) "خيار «الواي فاي فقط» مفعّل: لن يبدأ التحميل قبل الاتصال بالواي فاي."
                        else "يمكنك تفعيل «الواي فاي فقط» من الإعدادات.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showAllDialog = false
                    vm.downloadAll(tracks)
                    vm.showMessage("أُضيفت التلاوات إلى قائمة التحميل")
                }) { Text("تحميل", color = Gold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showAllDialog = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun TrackRow(
    index: Int,
    track: TrackItem,
    dl: DownloadRow?,
    isFavorite: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isUser: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    var confirmDelete by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrent) CardNavy2 else CardNavy,
        border = BorderStroke(1.dp, if (isCurrent) Gold.copy(alpha = 0.55f) else Gold.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCurrent) Gold else CardNavy2),
                contentAlignment = Alignment.Center
            ) {
                if (isCurrent && isPlaying) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Navy, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = (track.surah ?: (index + 1)).toArabicDigits(),
                        color = if (isCurrent) Navy else Gold,
                        fontFamily = AmiriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isCurrent) Gold else TextPrimary,
                    fontFamily = AmiriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val failed = dl?.status == DownloadRow.FAILED
                val waiting = dl?.status == DownloadRow.WAITING
                val sub = when {
                    failed -> dl?.error ?: "تعذّر التحميل"
                    waiting -> dl?.error ?: "بانتظار الشبكة"
                    dl?.status == DownloadRow.DOWNLOADING -> "جاري التحميل… ${(dl.progress * 100).toInt().toArabicDigits()}٪"
                    dl?.status == DownloadRow.QUEUED -> "في قائمة الانتظار"
                    else -> track.subtitle
                }
                if (sub.isNotEmpty()) {
                    Text(
                        text = sub,
                        color = if (failed) ErrorRed else TextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "المفضلة",
                    tint = if (isFavorite) Gold else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (!isUser) {
                when (dl?.status) {
                    null -> IconButton(onClick = onDownload, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.Download, contentDescription = "تحميل", tint = Gold, modifier = Modifier.size(22.dp))
                    }
                    DownloadRow.DONE -> IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "محمّلة — حذف التحميل", tint = Gold, modifier = Modifier.size(22.dp))
                    }
                    DownloadRow.DOWNLOADING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            progress = { dl.progress },
                            modifier = Modifier.size(24.dp),
                            color = Gold,
                            trackColor = CardNavy2,
                            strokeWidth = 2.5.dp
                        )
                        IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "إلغاء التحميل", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    DownloadRow.QUEUED, DownloadRow.WAITING -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Schedule, contentDescription = "في الانتظار", tint = Gold, modifier = Modifier.size(20.dp))
                        IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "إلغاء التحميل", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                    else -> Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRetry, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "إعادة المحاولة", tint = Gold, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = { confirmDelete = true }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = TextSecondary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = CardNavy,
            title = { Text("حذف التحميل", fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, color = Gold) },
            text = { Text("هل تريد حذف «${track.title}» من تخزين الجهاز؟", color = TextPrimary) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("حذف", color = Gold, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }
}
