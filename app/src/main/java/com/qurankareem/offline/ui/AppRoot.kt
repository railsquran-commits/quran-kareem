package com.qurankareem.offline.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.playback.PlayerState
import kotlinx.coroutines.delay

sealed interface Screen {
    data object Home : Screen
    data object Favorites : Screen
    data object Settings : Screen
    data object Player : Screen
    data object AddOwn : Screen
    data class ReciterDetail(val reciterId: String) : Screen
}

@Composable
fun AppRoot(vm: AppViewModel) {
    val player by vm.player.collectAsState()
    val message by vm.message.collectAsState()
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Navy)
            .safeDrawingPadding()
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (val s = screen) {
                    Screen.Home -> HomeScreen(
                        vm = vm,
                        onOpenReciter = { screen = Screen.ReciterDetail(it.id) },
                        onAddOwn = { screen = Screen.AddOwn }
                    )
                    Screen.Favorites -> FavoritesScreen(vm = vm)
                    Screen.Settings -> SettingsScreen(vm = vm)
                    Screen.Player -> PlayerScreen(vm = vm, onBack = { screen = Screen.Home })
                    Screen.AddOwn -> AddOwnScreen(vm = vm, onBack = { screen = Screen.Home })
                    is Screen.ReciterDetail -> ReciterScreen(
                        vm = vm,
                        reciterId = s.reciterId,
                        onBack = { screen = Screen.Home }
                    )
                }
            }
            if (screen !is Screen.Player && screen !is Screen.AddOwn && player.trackKey != null) {
                MiniPlayer(
                    player = player,
                    onOpen = { screen = Screen.Player },
                    onToggle = { vm.togglePlayPause() },
                    onNext = { vm.next() }
                )
            }
            if (screen is Screen.Home || screen is Screen.Favorites || screen is Screen.Settings) {
                BottomBar(current = screen) { screen = it }
            }
        }

        if (message != null) {
            LaunchedEffect(message) {
                delay(2200)
                vm.consumeMessage()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 92.dp)
            ) {
                Surface(
                    color = CardNavy2,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = message.orEmpty(),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBar(current: Screen, onSelect: (Screen) -> Unit) {
    NavigationBar(containerColor = CardNavy, tonalElevation = 0.dp) {
        val items = listOf(
            Triple(Screen.Home, "القرّاء", Icons.Rounded.Headphones),
            Triple(Screen.Favorites, "المفضلة", Icons.Rounded.Favorite),
            Triple(Screen.Settings, "الإعدادات", Icons.Rounded.Settings)
        )
        items.forEach { (target, label, icon) ->
            val selected = current == target
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(target) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Gold,
                    selectedTextColor = Gold,
                    indicatorColor = CardNavy2,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun MiniPlayer(
    player: PlayerState,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    val progress = if (player.durationMs > 0L) (player.positionMs.toFloat() / player.durationMs).coerceIn(0f, 1f) else 0f
    Surface(
        color = CardNavy2,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.16f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .clickable(onClick = onOpen)
    ) {
        Column {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = Gold,
                trackColor = CardNavy,
                drawStopIndicator = {}
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GoldAvatar(text = "ق", size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = player.title,
                        color = TextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = player.subtitle,
                        color = TextSecondary,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (player.isLoading) {
                    CircularSpinner(size = 22)
                } else {
                    IconButton(onClick = onToggle) {
                        Icon(
                            imageVector = if (player.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (player.isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = Gold,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                IconButton(onClick = onNext, enabled = player.hasNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "التالي",
                        tint = if (player.hasNext) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
fun CircularSpinner(size: Int = 24, color: androidx.compose.ui.graphics.Color = Gold) {
    androidx.compose.material3.CircularProgressIndicator(
        modifier = Modifier.size(size.dp),
        color = color,
        strokeWidth = 2.5.dp
    )
}
