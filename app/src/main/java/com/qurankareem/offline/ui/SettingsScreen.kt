package com.qurankareem.offline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import android.content.Intent
import android.net.Uri
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.data.DownloadRow
import com.qurankareem.offline.util.formatBytes
import com.qurankareem.offline.util.toArabicDigits

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsState()
    val downloads by vm.downloads.collectAsState()
    val userAudio by vm.userAudio.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    var confirmAll by remember { mutableStateOf(false) }

    val done = downloads.filter { it.status == DownloadRow.DONE }
    val usedByDownloads = done.sumOf { it.done }
    val usedByUser = userAudio.sumOf { it.size }
    val totalUsed = usedByDownloads + usedByUser
    val grouped = done.groupBy { it.track.reciterId }
        .map { (_, rows) -> Triple(rows.first().track.reciterName, rows, rows.sumOf { it.done }) }
        .sortedByDescending { it.third }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        TopBar(title = "الإعدادات")
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle("التحميل")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("التنزيل على الواي فاي فقط", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "لن تبدأ التحميلات إلا عند الاتصال بشبكة واي فاي",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = settings.wifiOnly,
                        onCheckedChange = { vm.setWifiOnly(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Navy,
                            checkedTrackColor = Gold,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = CardNavy2,
                            uncheckedBorderColor = Gold.copy(alpha = 0.3f)
                        )
                    )
                }
                ThinDivider(Modifier.padding(vertical = 10.dp))
                Text("جودة التحميل", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoiceChip(
                        text = "أعلى جودة متاحة",
                        selected = !settings.lowQuality,
                        onClick = { vm.setLowQuality(false) }
                    )
                    ChoiceChip(
                        text = "جودة أقل (64k)",
                        selected = settings.lowQuality,
                        onClick = { vm.setLowQuality(true) }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "الجودة الأقل متاحة فقط للقرّاء الذين يوفّر لهم المصدر نسخة 64k؛ وإلا تُحمَّل أعلى جودة متاحة.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            SectionTitle("إدارة التخزين")
            SettingsCard {
                Text("المساحة المستخدمة", color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                Text(
                    text = formatBytes(totalUsed),
                    color = Gold,
                    fontFamily = AmiriFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp
                )
                Text(
                    "${done.size.toArabicDigits()} تلاوة محمّلة · ${userAudio.size.toArabicDigits()} تلاوة مضافة",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
                if (grouped.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    grouped.forEach { (name, rows, size) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = name,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rows.size.toArabicDigits()} تلاوة · ${formatBytes(size)}",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            IconButton(onClick = { vm.deleteDownloads(rows.map { it.track.key }) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف تحميلات القارئ", tint = TextSecondary)
                            }
                        }
                    }
                }
                if (userAudio.isNotEmpty()) {
                    ThinDivider(Modifier.padding(vertical = 8.dp))
                    Text("تلاواتي المضافة", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    userAudio.forEach { row ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "${row.title} — ${row.groupName}",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(formatBytes(row.size), color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                            IconButton(onClick = { vm.deleteUserAudio(row.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "حذف التلاوة المضافة", tint = TextSecondary)
                            }
                        }
                    }
                }
                if (done.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { confirmAll = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("حذف كل التحميلات", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            SectionTitle("عام")
            SettingsCard {
                OutlinedButton(
                    onClick = { vm.refreshCatalog(manual = true) },
                    enabled = !refreshing,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    if (refreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Gold, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("تحديث قائمة القرّاء من المصدر", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { vm.clearCache() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("مسح الكاش", style = MaterialTheme.typography.labelLarge)
                }
            }

            SectionTitle("التحديثات")
            UpdateSettingsCard(vm)
            UpdateBanner(vm)

            SectionTitle("تواصل مع المطور")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoldAvatar(text = "ع", size = 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "abdullah ahmed",
                            color = Gold,
                            fontFamily = AmiriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text("مطوّر تطبيق دولة التلاوة", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(8.dp))
                DeveloperLink("تلجرام", "@ki_sh", "https://t.me/ki_sh", Icons.Rounded.Send)
                DeveloperLink("إنستجرام", "kisht.a1", "https://instagram.com/kisht.a1", Icons.Rounded.Public)
                DeveloperLink("فيسبوك", "abdullah ahmed", "https://www.facebook.com/share/1A2vSuEuY1/", Icons.Rounded.Language)
                DeveloperLink("يوتيوب", "قناة المطور", "https://youtube.com/channel/UCn9QWeAUDBdpHHADczIqiwA", Icons.Rounded.PlayCircle)
                DeveloperLink("واتساب", "01279999624", "https://wa.me/20127999624", Icons.Rounded.Chat)
                DeveloperLink(
                    "إيميل",
                    "abdullahahmed03731@gmail.com",
                    "mailto:abdullahahmed03731@gmail.com",
                    Icons.Rounded.Email,
                    email = true
                )
            }

            SectionTitle("عن التطبيق")
            SettingsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoldAvatar(text = "د", size = 54.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "دولة التلاوة",
                            color = Gold,
                            fontFamily = AmiriFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp
                        )
                        Text(
                            "الإصدار ${vm.versionName.toArabicDigits()} · بدون إعلانات",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "تطبيق عربي لتلاوات القرآن الكريم: اختر القارئ، حمّل السورة مرة واحدة، واستمع بدون إنترنت. " +
                        "تشغيل في الخلفية مع تحكم من شاشة القفل، مؤقت نوم، مفضلة، وإمكانية إضافة تلاواتك الصوتية.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "مصادر الصوت: MP3Quran، Way2Quran، QuranAudio، نور القرآن.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    if (confirmAll) {
        AlertDialog(
            onDismissRequest = { confirmAll = false },
            containerColor = CardNavy,
            title = { Text("حذف كل التحميلات", fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, color = Gold) },
            text = {
                Text(
                    "سيتم حذف كل السور المحمّلة (${formatBytes(usedByDownloads)}) من الجهاز. ستبقى تلاواتك المضافة والمفضلة كما هي.",
                    color = TextPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmAll = false
                    vm.deleteAllDownloads()
                    vm.showMessage("تم حذف كل التحميلات")
                }) { Text("حذف الكل", color = ErrorRed, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { confirmAll = false }) { Text("إلغاء", color = TextSecondary) }
            }
        )
    }
}

@Composable
private fun DeveloperLink(
    label: String,
    value: String,
    url: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    email: Boolean = false
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                try {
                    val uri = Uri.parse(url)
                    val intent = if (email) {
                        Intent(Intent.ACTION_SENDTO, uri)
                    } else {
                        Intent(Intent.ACTION_VIEW, uri)
                    }
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            }
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
            Text(
                text = value,
                color = TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.OpenInNew,
            contentDescription = "فتح",
            tint = TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        color = Gold,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardNavy,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) { content() }
    }
}
