package com.qurankareem.offline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurankareem.offline.AppViewModel
import com.qurankareem.offline.util.toArabicDigits

/**
 * Shows the "new update available" notice with a «تحديث» button. Used on the home screen
 * and inside Settings. Download progress is shown inline; if installing fails the user can
 * press «تحديث» to open the release page in the browser.
 */
@Composable
fun UpdateBanner(vm: AppViewModel, modifier: Modifier = Modifier) {
    val state by vm.updates.collectAsState()
    val info = state.available

    if (info == null && !state.downloading && state.error == null && !state.readyToInstall) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = CardNavy2,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.45f))
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SystemUpdate,
                    contentDescription = null,
                    tint = Gold,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "يوجد تحديث جديد",
                        color = Gold,
                        fontFamily = AmiriFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp
                    )
                    if (info != null) {
                        Text(
                            text = "الإصدار ${info.version.toArabicDigits()} متاح الآن",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                when {
                    state.downloading -> CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Gold,
                        strokeWidth = 2.5.dp
                    )
                    state.readyToInstall || state.error != null -> Button(
                        onClick = {
                            if (state.readyToInstall) vm.startUpdate() else vm.openUpdatePage()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("تحديث", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    else -> Button(
                        onClick = { vm.startUpdate() },
                        enabled = info != null,
                        colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("تحديث", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
            if (state.downloading) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { state.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Gold,
                    trackColor = CardNavy,
                    drawStopIndicator = {}
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "جاري تنزيل التحديث… ${(state.progress * 100).toInt().toArabicDigits()}٪",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (!state.message.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.message.orEmpty(),
                    color = TextPrimary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            if (!state.error.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.error.orEmpty(),
                    color = ErrorRed,
                    style = MaterialTheme.typography.labelSmall
                )
                TextButton(
                    onClick = { vm.openUpdatePage() },
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp)
                ) {
                    Text("تحديث — فتح صفحة التحميل", color = Gold, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Settings card for manual update checks. */
@Composable
fun UpdateSettingsCard(vm: AppViewModel) {
    val state by vm.updates.collectAsState()
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardNavy,
        border = BorderStroke(1.dp, Gold.copy(alpha = 0.10f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                text = "إصدارك الحالي: ${vm.versionName.toArabicDigits()}",
                color = TextPrimary,
                style = MaterialTheme.typography.titleSmall
            )
            if (!state.message.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = state.message.orEmpty(),
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { vm.checkUpdates() },
                enabled = !state.checking && !state.downloading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = Navy),
                contentPadding = PaddingValues(vertical = 10.dp)
            ) {
                if (state.checking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Navy, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (state.checking) "جاري الفحص…" else "فحص التحديثات",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "يتحقق التطبيق تلقائيًا من التحديثات في الخلفية بدون إزعاج عند انقطاع الإنترنت.",
                color = TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
