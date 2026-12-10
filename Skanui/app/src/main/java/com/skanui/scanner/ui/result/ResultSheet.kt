package com.skanui.scanner.ui.result

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skanui.scanner.R
import com.skanui.scanner.data.ScanRecord
import com.skanui.scanner.domain.ParsedCode
import com.skanui.scanner.ui.components.FavoriteButton
import com.skanui.scanner.ui.components.FormatPill
import com.skanui.scanner.ui.components.KindBadge
import com.skanui.scanner.ui.components.formatTimestamp
import com.skanui.scanner.ui.components.style
import com.skanui.scanner.util.copyToClipboard
import com.skanui.scanner.util.shareText
import java.util.Locale

/** Нижня картка з розпізнаним кодом і діями над ним. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultSheet(
    record: ScanRecord,
    onDismiss: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) },
    ) {
        ResultContent(record = record, onToggleFavorite = onToggleFavorite)
    }
}

@Composable
private fun ResultContent(record: ScanRecord, onToggleFavorite: (() -> Unit)?) {
    val context = LocalContext.current
    val parsed = record.parsed
    val primary = remember(parsed) { parsed.primaryAction() }
    val secondary = remember(parsed) { parsed.secondaryAction() }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 4.dp, bottom = 24.dp),
    ) {
        // Заголовок
        Row(verticalAlignment = Alignment.CenterVertically) {
            KindBadge(parsed.kind, size = 56.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(parsed.kind.style().label), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FormatPill(record.format)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatTimestamp(context, record.timestamp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (onToggleFavorite != null) FavoriteButton(record.favorite, onToggleFavorite)
        }

        Spacer(Modifier.height(20.dp))
        ResultBody(parsed)
        Spacer(Modifier.height(24.dp))

        // Головна дія
        Button(
            onClick = { primary.perform(context) },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(18.dp),
        ) {
            Icon(primary.icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(primary.label), style = MaterialTheme.typography.titleSmall)
        }

        Spacer(Modifier.height(12.dp))

        // Додаткові дії
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile(
                icon = Icons.Rounded.ContentCopy,
                label = stringResource(R.string.action_copy),
                modifier = Modifier.weight(1f),
            ) { context.copyToClipboard(parsed.copyText(record.raw)) }
            ActionTile(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.action_share),
                modifier = Modifier.weight(1f),
            ) { context.shareText(parsed.shareText(record.raw, context)) }
            if (secondary != null) {
                ActionTile(
                    icon = secondary.icon,
                    label = stringResource(secondary.label),
                    modifier = Modifier.weight(1f),
                ) { secondary.perform(context) }
            }
        }
    }
}

@Composable
private fun ResultBody(parsed: ParsedCode) {
    val context = LocalContext.current
    when (parsed) {
        is ParsedCode.Url -> ContentCard {
            Text(
                text = parsed.host,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            SelectionContainer {
                Text(
                    text = parsed.url,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        is ParsedCode.Wifi -> InfoCard {
            InfoRow(Icons.Rounded.Wifi, stringResource(R.string.label_network), parsed.ssid.ifBlank { "—" })
            if (!parsed.isOpen && parsed.password.isNotEmpty()) {
                PasswordRow(parsed.password)
            }
            InfoRow(
                icon = Icons.Rounded.Security,
                label = stringResource(R.string.label_security),
                value = if (parsed.isOpen) {
                    stringResource(R.string.wifi_open)
                } else {
                    parsed.security.ifBlank { "WPA/WPA2" }.uppercase(Locale.ROOT)
                },
            )
            if (parsed.hidden) {
                InfoRow(Icons.Rounded.VisibilityOff, stringResource(R.string.label_hidden), stringResource(R.string.yes))
            }
        }

        is ParsedCode.Email -> InfoCard {
            InfoRow(Icons.Rounded.Email, stringResource(R.string.label_email), parsed.address.ifBlank { "—" })
            if (parsed.subject.isNotBlank()) {
                InfoRow(Icons.Rounded.Title, stringResource(R.string.label_subject), parsed.subject)
            }
            if (parsed.body.isNotBlank()) {
                InfoRow(Icons.Rounded.ChatBubble, stringResource(R.string.label_message), parsed.body)
            }
        }

        is ParsedCode.Phone -> ContentCard {
            SelectionContainer {
                Text(parsed.number, style = MaterialTheme.typography.headlineSmall)
            }
        }

        is ParsedCode.Sms -> InfoCard {
            InfoRow(Icons.Rounded.Phone, stringResource(R.string.label_phone), parsed.number.ifBlank { "—" })
            if (parsed.message.isNotBlank()) {
                InfoRow(Icons.Rounded.ChatBubble, stringResource(R.string.label_message), parsed.message)
            }
        }

        is ParsedCode.Geo -> InfoCard {
            InfoRow(Icons.Rounded.MyLocation, stringResource(R.string.label_coordinates), parsed.title)
        }

        is ParsedCode.Contact -> InfoCard {
            if (parsed.name.isNotBlank()) {
                InfoRow(Icons.Rounded.Person, stringResource(R.string.label_name), parsed.name)
            }
            parsed.phones.forEach { InfoRow(Icons.Rounded.Phone, stringResource(R.string.label_phone), it) }
            parsed.emails.forEach { InfoRow(Icons.Rounded.Email, stringResource(R.string.label_email), it) }
            if (parsed.org.isNotBlank()) {
                InfoRow(Icons.Rounded.Business, stringResource(R.string.label_org), parsed.org)
            }
        }

        is ParsedCode.Event -> InfoCard {
            InfoRow(Icons.Rounded.Event, stringResource(R.string.label_title), parsed.summary.ifBlank { "—" })
            if (parsed.location.isNotBlank()) {
                InfoRow(Icons.Rounded.Place, stringResource(R.string.label_location), parsed.location)
            }
            parsed.start?.let { start ->
                val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_SHOW_WEEKDAY
                val text = parsed.end?.let { end -> DateUtils.formatDateRange(context, start, end, flags) }
                    ?: DateUtils.formatDateTime(context, start, flags)
                InfoRow(Icons.Rounded.Schedule, stringResource(R.string.label_time), text)
            }
        }

        is ParsedCode.Product -> ContentCard {
            SelectionContainer {
                Text(
                    text = parsed.code,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 3.sp,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        is ParsedCode.Text -> ContentCard {
            SelectionContainer {
                Text(parsed.text, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun ContentCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(18.dp),
        content = content,
    )
}

@Composable
private fun InfoCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(vertical = 6.dp),
        content = content,
    )
}

@Composable
private fun InfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = if (trailing != null) 4.dp else 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            SelectionContainer {
                Text(text = value, style = MaterialTheme.typography.bodyLarge)
            }
        }
        trailing?.invoke()
    }
}

@Composable
private fun PasswordRow(password: String) {
    var visible by rememberSaveable { mutableStateOf(false) }
    InfoRow(
        icon = Icons.Rounded.Lock,
        label = stringResource(R.string.label_password),
        value = if (visible) password else "•".repeat(password.length.coerceAtMost(12)),
        trailing = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(R.string.show_password),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@Composable
private fun ActionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
