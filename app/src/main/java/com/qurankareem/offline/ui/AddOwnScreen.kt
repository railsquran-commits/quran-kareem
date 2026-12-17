package com.qurankareem.offline.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.data.Surah
import com.qurankareem.offline.util.toArabicDigits

@Composable
fun AddOwnScreen(vm: AppViewModel, onBack: () -> Unit) {
    val pending by vm.pending.collectAsState()
    val catalog by vm.catalog.collectAsState()
    var name by remember { mutableStateOf("صوتي") }
    var pickerIndex by remember { mutableStateOf<Int?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        vm.addPendingFiles(uris)
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(
            title = "إضافة تلاوتي",
            subtitle = "اختر ملفات MP3 من جهازك وحدد السورة لكل ملف",
            onBack = onBack
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("اسم القارئ (كما سيظهر في القائمة)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Gold,
                    unfocusedBorderColor = Gold.copy(alpha = 0.3f),
                    focusedContainerColor = CardNavy,
                    unfocusedContainerColor = CardNavy,
                    cursorColor = Gold,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedLabelColor = Gold,
                    unfocusedLabelColor = TextSecondary
                )
            )
            OutlinedButton(
                onClick = { launcher.launch(arrayOf("audio/mpeg", "audio/*")) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Gold.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = Gold)
                Spacer(Modifier.width(8.dp))
                Text("اختيار ملفات MP3", color = Gold, style = MaterialTheme.typography.labelLarge)
            }
            if (pending.isEmpty()) {
                EmptyState(
                    title = "لم تختر ملفات بعد",
                    subtitle = "اختر ملفًا أو أكثر من موبايلك، ثم حدد السورة لكل ملف"
                )
            } else {
                pending.forEachIndexed { index, p ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CardNavy,
                        border = BorderStroke(1.dp, Gold.copy(alpha = 0.10f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val surahName = p.surah?.let { n -> catalog.surahs.firstOrNull { it.number == n }?.name }
                                Text(
                                    text = if (surahName != null) "السورة: $surahName" else "لم تحدد السورة",
                                    color = if (surahName != null) Gold else TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            TextButton(onClick = { pickerIndex = index }) {
                                Text(if (p.surah == null) "تحديد السورة" else "تغيير", color = Gold, style = MaterialTheme.typography.labelMedium)
                            }
                            IconButton(onClick = { vm.removePending(index) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "إزالة", tint = TextSecondary)
                            }
                        }
                    }
                }
            }
            Button(
                onClick = { vm.saveUserAudio(name) { onBack() } },
                enabled = pending.isNotEmpty() && pending.all { it.surah != null },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold,
                    contentColor = Navy,
                    disabledContainerColor = CardNavy2,
                    disabledContentColor = TextSecondary
                ),
                contentPadding = PaddingValues(vertical = 13.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("حفظ التلاوات في التطبيق", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
            }
            Text(
                "تُحفظ الملفات داخل التطبيق (في مساحته الخاصة) وتظهر كقارئ مستقل باسم تختاره، وتعمل بدون إنترنت ومن غير سيرفر، وتدعم التشغيل في الخلفية والمفضلة والحذف من إدارة التخزين.",
                color = TextSecondary,
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(18.dp))
        }
    }

    val pi = pickerIndex
    if (pi != null && pi < pending.size) {
        SurahPickerDialog(
            surahs = catalog.surahs,
            onDismiss = { pickerIndex = null },
            onPick = { n ->
                vm.setPendingSurah(pi, n)
                pickerIndex = null
            }
        )
    }
}

@Composable
private fun SurahPickerDialog(surahs: List<Surah>, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardNavy,
        title = { Text("اختر السورة", fontFamily = AmiriFamily, fontWeight = FontWeight.Bold, color = Gold) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(surahs, key = { it.number }) { s ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPick(s.number) }
                            .padding(vertical = 11.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.number.toArabicDigits(),
                            color = Gold,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(34.dp)
                        )
                        Text(
                            text = s.name,
                            color = TextPrimary,
                            fontFamily = AmiriFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = TextSecondary) }
        }
    )
}
