package com.skanui.scanner.ui.result

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.skanui.scanner.R
import com.skanui.scanner.domain.ParsedCode
import com.skanui.scanner.util.addContact
import com.skanui.scanner.util.addEvent
import com.skanui.scanner.util.composeEmail
import com.skanui.scanner.util.composeSms
import com.skanui.scanner.util.connectToWifi
import com.skanui.scanner.util.dial
import com.skanui.scanner.util.openMap
import com.skanui.scanner.util.openUrl
import com.skanui.scanner.util.webSearch

class CodeAction(
    @StringRes val label: Int,
    val icon: ImageVector,
    val perform: (Context) -> Unit,
)

/** Головна дія для кожного типу коду. */
fun ParsedCode.primaryAction(): CodeAction = when (this) {
    is ParsedCode.Url -> CodeAction(R.string.action_open_link, Icons.Rounded.Language) { it.openUrl(url) }
    is ParsedCode.Wifi -> CodeAction(R.string.action_connect_wifi, Icons.Rounded.Wifi) { it.connectToWifi(this) }
    is ParsedCode.Email -> CodeAction(R.string.action_write_email, Icons.Rounded.Email) { it.composeEmail(this) }
    is ParsedCode.Phone -> CodeAction(R.string.action_call, Icons.Rounded.Call) { it.dial(number) }
    is ParsedCode.Sms -> CodeAction(R.string.action_send_sms, Icons.Rounded.Sms) { it.composeSms(this) }
    is ParsedCode.Geo -> CodeAction(R.string.action_open_map, Icons.Rounded.Map) { it.openMap(this) }
    is ParsedCode.Contact -> CodeAction(R.string.action_add_contact, Icons.Rounded.PersonAdd) { it.addContact(this) }
    is ParsedCode.Event -> CodeAction(R.string.action_add_event, Icons.Rounded.EventAvailable) { it.addEvent(this) }
    is ParsedCode.Product -> CodeAction(R.string.action_search_product, Icons.Rounded.Search) { it.webSearch(code) }
    is ParsedCode.Text -> CodeAction(R.string.action_search_web, Icons.Rounded.Search) { it.webSearch(text) }
}

/** Додаткова дія (третя плитка під головною кнопкою), якщо є. */
fun ParsedCode.secondaryAction(): CodeAction? = when (this) {
    is ParsedCode.Contact -> phones.firstOrNull()?.let { phone ->
        CodeAction(R.string.action_call, Icons.Rounded.Call) { it.dial(phone) }
    }
    else -> null
}

/** Що саме копіювати: для Wi‑Fi — пароль, для посилання — адресу тощо. */
fun ParsedCode.copyText(raw: String): String = when (this) {
    is ParsedCode.Url -> url
    is ParsedCode.Wifi -> password.ifEmpty { ssid }
    is ParsedCode.Phone -> number
    is ParsedCode.Email -> address.ifEmpty { raw }
    is ParsedCode.Product -> code
    is ParsedCode.Text -> text
    else -> raw
}

fun ParsedCode.shareText(raw: String, context: Context): String = when (this) {
    is ParsedCode.Wifi -> context.getString(R.string.share_wifi, ssid, password.ifEmpty { "—" })
    else -> copyText(raw)
}
