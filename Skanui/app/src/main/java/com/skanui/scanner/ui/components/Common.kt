package com.skanui.scanner.ui.components

import android.content.Context
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.skanui.scanner.R
import com.skanui.scanner.domain.BarcodeFormats
import com.skanui.scanner.domain.CodeKind
import com.skanui.scanner.ui.theme.Amber
import com.skanui.scanner.util.findActivity
import java.util.Calendar

// ---------- Оформлення типів кодів ----------

class KindStyle(
    val icon: ImageVector,
    @StringRes val label: Int,
    val light: Color,
    val dark: Color,
)

fun CodeKind.style(): KindStyle = when (this) {
    CodeKind.URL -> KindStyle(Icons.Rounded.Link, R.string.kind_url, Color(0xFF2563EB), Color(0xFF8AB8FF))
    CodeKind.WIFI -> KindStyle(Icons.Rounded.Wifi, R.string.kind_wifi, Color(0xFF0D9488), Color(0xFF5EEAD4))
    CodeKind.EMAIL -> KindStyle(Icons.Rounded.Email, R.string.kind_email, Color(0xFFEA580C), Color(0xFFFDBA74))
    CodeKind.PHONE -> KindStyle(Icons.Rounded.Phone, R.string.kind_phone, Color(0xFF16A34A), Color(0xFF86EFAC))
    CodeKind.SMS -> KindStyle(Icons.Rounded.Sms, R.string.kind_sms, Color(0xFF0284C7), Color(0xFF7DD3FC))
    CodeKind.GEO -> KindStyle(Icons.Rounded.Place, R.string.kind_geo, Color(0xFFE11D48), Color(0xFFFDA4AF))
    CodeKind.CONTACT -> KindStyle(Icons.Rounded.Person, R.string.kind_contact, Color(0xFF7C3AED), Color(0xFFC4B5FD))
    CodeKind.EVENT -> KindStyle(Icons.Rounded.Event, R.string.kind_event, Color(0xFFD97706), Color(0xFFFCD34D))
    CodeKind.PRODUCT -> KindStyle(Icons.Rounded.ShoppingBag, R.string.kind_product, Color(0xFF4F46E5), Color(0xFFA5B4FC))
    CodeKind.BOOK -> KindStyle(Icons.Rounded.AutoStories, R.string.kind_book, Color(0xFF9333EA), Color(0xFFD8B4FE))
    CodeKind.TEXT -> KindStyle(Icons.Rounded.TextFields, R.string.kind_text, Color(0xFF475569), Color(0xFFCBD5E1))
}

@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

@Composable
fun CodeKind.tint(): Color = if (isAppInDarkTheme()) style().dark else style().light

@Composable
fun KindBadge(kind: CodeKind, size: Dp = 44.dp) {
    val tint = kind.tint()
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = kind.style().icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
fun FormatPill(format: Int) {
    Text(
        text = BarcodeFormats.name(format),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
fun FavoriteButton(favorite: Boolean, onToggle: () -> Unit) {
    val tint by animateColorAsState(
        targetValue = if (favorite) Amber else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "favoriteTint",
    )
    val scale by animateFloatAsState(
        targetValue = if (favorite) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "favoriteScale",
    )
    IconButton(onClick = onToggle) {
        Icon(
            imageVector = if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = stringResource(R.string.cd_favorite),
            tint = tint,
            modifier = Modifier.scale(scale),
        )
    }
}

@Composable
fun ClearHistoryDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
        title = { Text(stringResource(R.string.clear_history_title)) },
        text = { Text(stringResource(R.string.clear_history_body)) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.clear)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
        shape = RoundedCornerShape(28.dp),
    )
}

/** Колір іконок у статус-барі: темні — на світлому фоні, світлі — на темному. */
@Composable
fun StatusBarIcons(darkIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(darkIcons) {
        view.context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = darkIcons
            }
        }
        onDispose { }
    }
}

// ---------- Дати ----------

fun formatTimestamp(context: Context, timestamp: Long): String {
    val flags = if (DateUtils.isToday(timestamp)) {
        DateUtils.FORMAT_SHOW_TIME
    } else {
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH
    }
    return DateUtils.formatDateTime(context, timestamp, flags)
}

fun formatTime(context: Context, timestamp: Long): String =
    DateUtils.formatDateTime(context, timestamp, DateUtils.FORMAT_SHOW_TIME)

fun startOfDay(timestamp: Long): Long = Calendar.getInstance().run {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    timeInMillis
}
