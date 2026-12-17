package com.qurankareem.offline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import androidx.media3.common.Player
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.util.formatDuration
import com.qurankareem.offline.util.toArabicDigits

@Composable
fun PlayerScreen(vm: AppViewModel, onBack: () -> Unit) {
    val player by vm.player.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val fav = player.trackKey != null && favorites.any { it.track.key == player.trackKey }

    var showSleepDialog by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableStateOf<Float?>(null) }
    val duration = player.durationMs.coerceAtLeast(1L).toFloat()
    val position = (sliderValue ?: player.positionMs.toFloat()).coerceIn(0f, duration)

    Column(Modifier.fillMaxSize()) {
        TopBar(title = "المشغّل", onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CardNavy,
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Ornament(modifier = Modifier.width(200.dp), height = 16.dp)
                    Spacer(Modifier.height(16.dp))
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(106.dp)
                                .clip(CircleShape)
                                .background(CardNavy2)
                                .border(1.5.dp, Gold.copy(alpha = 0.45f), CircleShape)
                        )
                        GoldAvatar(text = "ق", size = 84.dp)
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = player.title.ifBlank { "اختر سورة للبدء" },
                        color = TextPrimary,
                        fontFamily = AmiriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        lineHeight = 36.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = player.subtitle.ifBlank { "تلاوات القرآن الكريم" },
                        color = Gold,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(18.dp))
                    Slider(
                        value = position,
                        onValueChange = { sliderValue = it },
                        onValueChangeFinished = {
                            sliderValue?.let { vm.seekTo(it.toLong()) }
                            sliderValue = null
                        },
                        valueRange = 0f..duration,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold,
                            activeTrackColor = Gold,
                            inactiveTrackColor = CardNavy2
                        )
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(position.toLong()),
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = formatDuration(player.durationMs),
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(onClick = { vm.previous() }, modifier = Modifier.size(52.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "السابق",
                                tint = TextPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.width(22.dp))
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(Gold, GoldDark)))
                                .clickable { vm.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (player.isLoading) {
                                CircularProgressIndicator(color = Navy, modifier = Modifier.size(30.dp), strokeWidth = 3.dp)
                            } else {
                                Icon(
                                    imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (player.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = Navy,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(22.dp))
                        IconButton(
                            onClick = { vm.next() },
                            enabled = player.hasNext,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "التالي",
                                tint = if (player.hasNext) TextPrimary else TextSecondary.copy(alpha = 0.35f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerChip(
                    modifier = Modifier.weight(1f),
                    icon = if (player.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    label = repeatLabel(player.repeatMode),
                    active = player.repeatMode != Player.REPEAT_MODE_OFF,
                    onClick = { vm.cycleRepeatMode() }
                )
                PlayerChip(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Timer,
                    label = if (player.sleepRemainingMs > 0L) formatDuration(player.sleepRemainingMs) else "مؤقت النوم",
                    active = player.sleepRemainingMs > 0L,
                    onClick = { showSleepDialog = true }
                )
                PlayerChip(
                    modifier = Modifier.weight(1f),
                    icon = if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    label = if (fav) "في المفضلة" else "المفضلة",
                    active = fav,
                    onClick = {
                        val t = vm.findTrack(player.trackKey)
                        if (t != null) vm.toggleFavorite(t)
                    }
                )
            }
            Spacer(Modifier.height(14.dp))
            if (player.error != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardNavy2,
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.clearError() }
                ) {
                    Text(
                        text = player.error.orEmpty(),
                        modifier = Modifier.padding(12.dp),
                        color = ErrorRed,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showSleepDialog) {
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = CardNavy,
            title = {
                Text("مؤقت النوم", fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, color = Gold)
            },
            text = {
                Column {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        Surface(
                            onClick = {
                                vm.setSleepTimer(minutes)
                                showSleepDialog = false
                            },
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "إيقاف التشغيل بعد ${minutes.toArabicDigits()} دقيقة",
                                color = TextPrimary,
                                modifier = Modifier.padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    if (player.sleepRemainingMs > 0L) {
                        Surface(
                            onClick = {
                                vm.setSleepTimer(null)
                                showSleepDialog = false
                            },
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "إلغاء المؤقت",
                                color = ErrorRed,
                                modifier = Modifier.padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepDialog = false }) {
                    Text("إغلاق", color = TextSecondary)
                }
            }
        )
    }
}

private fun repeatLabel(mode: Int): String = when (mode) {
    Player.REPEAT_MODE_ALL -> "تكرار الكل"
    Player.REPEAT_MODE_ONE -> "تكرار السورة"
    else -> "التكرار: إيقاف"
}

@Composable
private fun PlayerChip(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (active) Gold.copy(alpha = 0.16f) else CardNavy,
        border = BorderStroke(1.dp, if (active) Gold.copy(alpha = 0.6f) else Gold.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Gold else TextSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = if (active) Gold else TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}
