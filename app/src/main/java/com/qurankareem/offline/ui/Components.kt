package com.qurankareem.offline.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qurankareem.offline.R
import com.qurankareem.offline.data.Reciter
import com.qurankareem.offline.util.styleLabel
import com.qurankareem.offline.util.toArabicDigits

/** Gradient used for buttons and active elements: #6FD3BE → #4FA896. */
val AccentGradient: Brush = Brush.verticalGradient(listOf(Accent, AccentDark))

@Composable
fun GradientButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .clip(shape)
            .background(if (enabled) AccentGradient else SolidColor(CardNavy2), shape),
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Bg,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = TextSecondary
        ),
        contentPadding = contentPadding
    ) {
        content()
    }
}

@Composable
fun Ornament(modifier: Modifier = Modifier, height: Dp = 16.dp) {
    Image(
        painter = painterResource(id = R.drawable.ornament),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = modifier.height(height)
    )
}

@Composable
fun GoldAvatar(
    text: String,
    size: Dp = 50.dp,
    fontSize: TextUnit = (size.value * 0.44f).sp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AvatarBg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Gold,
            fontFamily = AmiriFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize
        )
    }
}

@Composable
fun TopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "رجوع",
                    tint = TextPrimary
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = if (onBack == null) 12.dp else 2.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyState(title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Ornament(modifier = Modifier.width(170.dp))
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                color = TextSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Surface(
        onClick = onClick,
        modifier = modifier
            .clip(shape)
            .background(if (selected) AccentGradient else SolidColor(CardNavy2), shape),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Accent else BorderColor)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (selected) Bg else TextPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

/** Short description shown under a reciter name. */
fun reciterSubtitle(reciter: Reciter): String {
    if (reciter.isUser) {
        val n = reciter.totalTracks
        return "صوتي · ${n.toArabicDigits()} ${if (n == 1) "تلاوة" else "تلاوات"} — محفوظة على الجهاز"
    }
    if (reciter.source == "nourelquran" || reciter.source == "abdullah") {
        return "تسجيلات متاحة فقط · ${reciter.totalTracks.toArabicDigits()} تسجيلًا — ليست مصحفًا كاملًا"
    }
    if (reciter.source == "nawadir") {
        return "نوادر التلاوات · ${reciter.totalTracks.toArabicDigits()} تسجيلًا — تسجيلات متاحة فقط"
    }
    val recs = reciter.recitations
    val maxCount = reciter.totalTracks
    val coverage = if (reciter.isFullMushaf) "المصحف كامل" else "${maxCount.toArabicDigits()} سورة"
    return if (recs.size > 1) {
        val styles = recs.map { styleLabel(it.style) }.distinct().joinToString("، ")
        "$coverage · ${recs.size.toArabicDigits()} تلاوات: $styles"
    } else {
        "$coverage · ${recs.firstOrNull()?.label ?: styleLabel(recs.firstOrNull()?.style ?: "murattal")}"
    }
}

@Composable
fun ThinDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(DividerColor)
    )
}

@Composable
fun RoundIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    background: Boolean = true,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (background) CardNavy2 else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}
