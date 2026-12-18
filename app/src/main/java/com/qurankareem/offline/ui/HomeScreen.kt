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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.data.AppSettings
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.data.Reciter
import com.qurankareem.offline.util.formatDuration
import com.qurankareem.offline.util.normalizeArabic
import com.qurankareem.offline.util.toArabicDigits

@Composable
fun HomeScreen(
    vm: AppViewModel,
    onOpenReciter: (Reciter) -> Unit,
    onAddOwn: () -> Unit
) {
    val catalog by vm.catalog.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val userAudio by vm.userAudio.collectAsState()
    val settings by vm.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(0) }

    val reciters = remember(catalog, userAudio) { vm.allReciters(catalog, userAudio) }
    val tabReciters = remember(reciters, tab) {
        if (tab == 1) reciters.filter { it.source == "nawadir" }
        else reciters.filter { it.source != "nawadir" }
    }
    val filtered = remember(tabReciters, query) {
        val q = normalizeArabic(query.trim())
        if (q.isEmpty()) tabReciters else tabReciters.filter { normalizeArabic(it.name).contains(q) }
    }

    Column(Modifier.fillMaxSize()) {
        HomeHeader()
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChip(text = "الشيوخ", selected = tab == 0, onClick = { tab = 0 })
                    ChoiceChip(text = "نوادر", selected = tab == 1, onClick = { tab = 1 })
                }
            }
            item { UpdateBanner(vm) }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    placeholder = {
                        Text(if (tab == 1) "ابحث في النوادر…" else "ابحث باسم القارئ…", color = TextSecondary)
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = TextSecondary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold,
                        unfocusedBorderColor = Gold.copy(alpha = 0.25f),
                        focusedContainerColor = CardNavy,
                        unfocusedContainerColor = CardNavy,
                        cursorColor = Gold,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
            if (query.isBlank() && settings.lastTrack != null) {
                item { ResumeCard(settings = settings, onResume = { vm.resumeLast() }) }
            }
            item {
                OutlinedButton(
                    onClick = onAddOwn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(vertical = 11.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Gold)
                    Spacer(Modifier.width(8.dp))
                    Text("إضافة تلاوتي", color = Gold, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyState(
                        title = if (tab == 1) "لا توجد نتائج" else "لا يوجد قارئ بهذا الاسم",
                        subtitle = if (tab == 1) "جرّب كلمة بحث أخرى" else "جرّب اسمًا آخر، أو أضف تلاوتك من زر «إضافة تلاوتي»"
                    )
                }
            }
            items(filtered, key = { it.id }) { reciter ->
                ReciterCard(
                    reciter = reciter,
                    downloads = downloads,
                    onClick = { onOpenReciter(reciter) },
                    onPlay = { vm.playReciter(reciter) },
                    onDownload = { onOpenReciter(reciter) }
                )
            }
        }
    }
}

@Composable
private fun HomeHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(CardNavy, Navy)))
            .padding(top = 18.dp, bottom = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Ornament(modifier = Modifier.width(220.dp), height = 18.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "دولة التلاوة",
                color = Gold,
                fontFamily = AmiriFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 44.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "تلاوات القرآن الكريم — بدون إنترنت ولا إعلانات",
                color = TextSecondary,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

@Composable
private fun ResumeCard(settings: AppSettings, onResume: () -> Unit) {
    val track = settings.lastTrack ?: return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = CardNavy2,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Gold, GoldDark))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = Navy)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "كمّل من حيث وقفت",
                    color = Gold,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = track.title,
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.reciterName} · عند ${formatDuration(settings.lastPosition)}",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onResume) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Gold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "متابعة", tint = Navy)
                }
            }
        }
    }
}

@Composable
private fun ReciterCard(
    reciter: Reciter,
    downloads: List<DownloadRow>,
    onClick: () -> Unit,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    val active = downloads.firstOrNull {
        it.track.reciterId == reciter.id && it.status == DownloadRow.DOWNLOADING
    }
    val waiting = downloads.count {
        it.track.reciterId == reciter.id && (it.status == DownloadRow.QUEUED || it.status == DownloadRow.WAITING)
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = CardNavy,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.10f))
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GoldAvatar(
                text = reciter.name.trim().firstOrNull()?.toString() ?: "ق",
                size = 52.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = reciter.name,
                    color = TextPrimary,
                    fontFamily = AmiriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    lineHeight = 26.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = reciterSubtitle(reciter),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (active != null) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { active.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = Gold,
                        trackColor = CardNavy2,
                        drawStopIndicator = {}
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "جاري التحميل: ${active.track.title} — ${(active.progress * 100).toInt().toArabicDigits()}٪" +
                            if (waiting > 0) " (وفي الانتظار ${waiting.toArabicDigits()})" else "",
                        color = Gold,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(onClick = onPlay) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CardNavy2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "تشغيل", tint = Gold)
                }
            }
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "تحميل السور",
                    tint = if (reciter.isUser) TextSecondary.copy(alpha = 0.35f) else TextSecondary
                )
            }
        }
    }
}
