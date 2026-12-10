package com.skanui.scanner.util

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.skanui.scanner.R
import com.skanui.scanner.domain.ParsedCode
import java.util.Locale

// ---------- Загальне ----------

fun Context.startSafely(intent: Intent, showError: Boolean = true): Boolean =
    try {
        startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        if (showError) Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        false
    } catch (e: SecurityException) {
        if (showError) Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        false
    }

fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

fun Context.openAppSettings() {
    startSafely(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )
}

fun Context.copyToClipboard(text: String, showToast: Boolean = true) {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))
    // З Android 13 система сама показує підтвердження копіювання.
    if (showToast && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }
}

fun Context.shareText(text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    startSafely(Intent.createChooser(send, null))
}

// ---------- Дії над кодами ----------

private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

fun Context.openUrl(url: String) {
    val fixed = if (schemeRegex.containsMatchIn(url)) url else "https://$url"
    startSafely(Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).addCategory(Intent.CATEGORY_BROWSABLE))
}

fun Context.webSearch(query: String) {
    openUrl("https://www.google.com/search?q=" + Uri.encode(query))
}

fun Context.dial(number: String) {
    startSafely(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))))
}

fun Context.composeEmail(email: ParsedCode.Email) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(email.address, "@")))
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(email.address))
    if (email.subject.isNotBlank()) intent.putExtra(Intent.EXTRA_SUBJECT, email.subject)
    if (email.body.isNotBlank()) intent.putExtra(Intent.EXTRA_TEXT, email.body)
    startSafely(intent)
}

fun Context.composeSms(sms: ParsedCode.Sms) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(sms.number)))
    if (sms.message.isNotBlank()) intent.putExtra("sms_body", sms.message)
    startSafely(intent)
}

fun Context.openMap(geo: ParsedCode.Geo) {
    val coords = "${geo.lat},${geo.lng}"
    startSafely(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$coords?q=" + Uri.encode(coords))))
}

fun Context.addContact(contact: ParsedCode.Contact) {
    val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
        type = ContactsContract.RawContacts.CONTENT_TYPE
        if (contact.name.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, contact.name)
        contact.phones.getOrNull(0)?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
        contact.phones.getOrNull(1)?.let { putExtra(ContactsContract.Intents.Insert.SECONDARY_PHONE, it) }
        contact.phones.getOrNull(2)?.let { putExtra(ContactsContract.Intents.Insert.TERTIARY_PHONE, it) }
        contact.emails.getOrNull(0)?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
        contact.emails.getOrNull(1)?.let { putExtra(ContactsContract.Intents.Insert.SECONDARY_EMAIL, it) }
        if (contact.org.isNotBlank()) putExtra(ContactsContract.Intents.Insert.COMPANY, contact.org)
    }
    startSafely(intent)
}

fun Context.addEvent(event: ParsedCode.Event) {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
        if (event.summary.isNotBlank()) putExtra(CalendarContract.Events.TITLE, event.summary)
        if (event.location.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
        event.start?.let { putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
        event.end?.let { putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
    }
    startSafely(intent)
}

/**
 * Android 11+: системне вікно «Зберегти мережу?» — підключення в один дотик.
 * Старіші версії: копіюємо пароль і відкриваємо налаштування Wi‑Fi.
 */
fun Context.connectToWifi(wifi: ParsedCode.Wifi) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wifi.ssid.isNotEmpty()) {
        val suggestion = runCatching { buildSuggestion(wifi) }.getOrNull()
        if (suggestion != null) {
            val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS)
                .putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, arrayListOf(suggestion))
            if (startSafely(intent, showError = false)) return
        }
    }
    if (wifi.password.isNotEmpty()) {
        copyToClipboard(wifi.password, showToast = false)
        Toast.makeText(this, R.string.password_copied, Toast.LENGTH_LONG).show()
    }
    val settingsIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_WIFI)
    } else {
        Intent(Settings.ACTION_WIFI_SETTINGS)
    }
    startSafely(settingsIntent)
}

@RequiresApi(Build.VERSION_CODES.R)
private fun buildSuggestion(wifi: ParsedCode.Wifi): WifiNetworkSuggestion {
    val security = wifi.security.uppercase(Locale.ROOT)
    val builder = WifiNetworkSuggestion.Builder().setSsid(wifi.ssid)
    when {
        wifi.isOpen -> Unit
        security.contains("SAE") || security.contains("WPA3") -> builder.setWpa3Passphrase(wifi.password)
        security.contains("WEP") -> error("WEP не підтримується системним діалогом")
        else -> builder.setWpa2Passphrase(wifi.password)
    }
    if (wifi.hidden) builder.setIsHiddenSsid(true)
    return builder.build()
}
