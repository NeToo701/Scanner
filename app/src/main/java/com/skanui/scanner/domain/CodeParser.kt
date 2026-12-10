package com.skanui.scanner.domain

import android.net.Uri
import android.util.Patterns
import com.google.mlkit.vision.barcode.common.Barcode
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class CodeKind { URL, WIFI, EMAIL, PHONE, SMS, GEO, CONTACT, EVENT, PRODUCT, BOOK, TEXT }

/** Структурований вміст коду. */
sealed class ParsedCode(val kind: CodeKind) {

    /** Короткий однорядковий заголовок для списків. */
    abstract val title: String

    data class Url(val url: String) : ParsedCode(CodeKind.URL) {
        val host: String
            get() = Uri.parse(url).host?.removePrefix("www.") ?: url
        override val title: String
            get() = url.substringAfter("://").removePrefix("www.").trimEnd('/')
    }

    data class Wifi(
        val ssid: String,
        val password: String,
        val security: String,
        val hidden: Boolean,
    ) : ParsedCode(CodeKind.WIFI) {
        val isOpen: Boolean
            get() = security.equals("nopass", ignoreCase = true) ||
                (security.isBlank() && password.isEmpty())
        override val title: String
            get() = ssid.ifBlank { "Wi‑Fi" }
    }

    data class Email(val address: String, val subject: String, val body: String) : ParsedCode(CodeKind.EMAIL) {
        override val title: String
            get() = address.ifBlank { subject }
    }

    data class Phone(val number: String) : ParsedCode(CodeKind.PHONE) {
        override val title: String
            get() = number
    }

    data class Sms(val number: String, val message: String) : ParsedCode(CodeKind.SMS) {
        override val title: String
            get() = number.ifBlank { message }
    }

    data class Geo(val lat: Double, val lng: Double) : ParsedCode(CodeKind.GEO) {
        override val title: String
            get() = String.format(Locale.US, "%.5f, %.5f", lat, lng)
    }

    data class Contact(
        val name: String,
        val phones: List<String>,
        val emails: List<String>,
        val org: String,
    ) : ParsedCode(CodeKind.CONTACT) {
        override val title: String
            get() = name.ifBlank { phones.firstOrNull() ?: emails.firstOrNull() ?: org }
    }

    data class Event(
        val summary: String,
        val location: String,
        val start: Long?,
        val end: Long?,
    ) : ParsedCode(CodeKind.EVENT) {
        override val title: String
            get() = summary.ifBlank { location }
    }

    data class Product(val code: String, val isBook: Boolean) :
        ParsedCode(if (isBook) CodeKind.BOOK else CodeKind.PRODUCT) {
        override val title: String
            get() = code
    }

    data class Text(val text: String) : ParsedCode(CodeKind.TEXT) {
        override val title: String
            get() = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(140) ?: text
    }
}

object CodeParser {

    private val productFormats = setOf(
        Barcode.FORMAT_EAN_13,
        Barcode.FORMAT_EAN_8,
        Barcode.FORMAT_UPC_A,
        Barcode.FORMAT_UPC_E,
    )

    private val schemeRegex = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://")
    private val unescapedSemicolon = Regex("(?<!\\\\);")

    fun parse(raw: String, format: Int): ParsedCode {
        val s = raw.trim()

        if (format in productFormats && s.isNotEmpty() && s.all { it.isDigit() }) {
            val isBook = format == Barcode.FORMAT_EAN_13 && (s.startsWith("978") || s.startsWith("979"))
            return ParsedCode.Product(s, isBook)
        }

        val upper = s.uppercase(Locale.ROOT)
        return when {
            upper.startsWith("WIFI:") -> parseWifi(s.substring(5))
            upper.startsWith("HTTP://") || upper.startsWith("HTTPS://") -> ParsedCode.Url(s)
            upper.startsWith("URLTO:") -> ParsedCode.Url(withScheme(s.substring(6).trim()))
            upper.startsWith("MAILTO:") -> parseMailto(s.substring(7))
            upper.startsWith("MATMSG:") -> parseMatmsg(s.substring(7))
            upper.startsWith("TEL:") -> ParsedCode.Phone(s.substring(4).trim())
            upper.startsWith("SMSTO:") || upper.startsWith("MMSTO:") -> parseSmsTo(s.substring(6))
            upper.startsWith("SMS:") -> parseSmsUri(s.substring(4))
            upper.startsWith("GEO:") -> parseGeo(s.substring(4)) ?: ParsedCode.Text(s)
            upper.startsWith("BEGIN:VCARD") -> parseVCard(s)
            upper.startsWith("MECARD:") -> parseMeCard(s.substring(7))
            upper.startsWith("BEGIN:VEVENT") || upper.startsWith("BEGIN:VCALENDAR") -> parseEvent(s)
            Patterns.EMAIL_ADDRESS.matcher(s).matches() -> ParsedCode.Email(s, "", "")
            upper.startsWith("WWW.") && s.none { it.isWhitespace() } -> ParsedCode.Url(withScheme(s))
            else -> ParsedCode.Text(s)
        }
    }

    private fun withScheme(url: String): String =
        if (schemeRegex.containsMatchIn(url)) url else "https://$url"

    // ---------- Wi‑Fi: WIFI:T:WPA;S:Назва;P:пароль;H:false;; ----------

    private fun parseWifi(body: String): ParsedCode.Wifi {
        val f = fields(body)
        return ParsedCode.Wifi(
            ssid = f.first("S"),
            password = f.first("P"),
            security = f.first("T"),
            hidden = f.first("H").equals("true", ignoreCase = true),
        )
    }

    // ---------- Email ----------

    private fun parseMailto(rest: String): ParsedCode.Email {
        val address = Uri.decode(rest.substringBefore('?')).trim()
        val params = queryParams(rest.substringAfter('?', ""))
        return ParsedCode.Email(address, params["subject"].orEmpty(), params["body"].orEmpty())
    }

    private fun parseMatmsg(body: String): ParsedCode.Email {
        val f = fields(body)
        return ParsedCode.Email(f.first("TO"), f.first("SUB"), f.first("BODY"))
    }

    // ---------- SMS ----------

    private fun parseSmsTo(rest: String): ParsedCode.Sms =
        ParsedCode.Sms(rest.substringBefore(':').trim(), rest.substringAfter(':', "").trim())

    private fun parseSmsUri(rest: String): ParsedCode.Sms {
        val number = Uri.decode(rest.substringBefore('?')).trim()
        val params = queryParams(rest.substringAfter('?', ""))
        return ParsedCode.Sms(number, params["body"].orEmpty())
    }

    // ---------- Геолокація: geo:50.45,30.52 ----------

    private fun parseGeo(rest: String): ParsedCode.Geo? {
        val parts = rest.substringBefore('?').split(',')
        val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return null
        val lng = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return ParsedCode.Geo(lat, lng)
    }

    // ---------- Контакти ----------

    private fun parseVCard(s: String): ParsedCode.Contact {
        var name = ""
        var structuredName = ""
        var org = ""
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()

        for (line in unfold(s)) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).substringBefore(';').substringAfterLast('.').uppercase(Locale.ROOT)
            val rawValue = line.substring(idx + 1).trim()
            when (key) {
                "FN" -> name = unescape(rawValue)
                "N" -> {
                    val p = rawValue.split(unescapedSemicolon).map { unescape(it).trim() }
                    structuredName = listOfNotNull(p.getOrNull(1), p.getOrNull(2), p.getOrNull(0))
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                }
                "TEL" -> unescape(rawValue).removePrefix("tel:").takeIf { it.isNotBlank() }?.let { phones += it }
                "EMAIL" -> unescape(rawValue).takeIf { it.isNotBlank() }?.let { emails += it }
                "ORG" -> org = rawValue.split(unescapedSemicolon)
                    .map { unescape(it).trim() }
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
            }
        }
        return ParsedCode.Contact(name.ifBlank { structuredName }, phones, emails, org)
    }

    private fun parseMeCard(body: String): ParsedCode.Contact {
        val f = fields(body)
        val name = f.first("N").split(',').map { it.trim() }.filter { it.isNotEmpty() }.reversed().joinToString(" ")
        return ParsedCode.Contact(
            name = name,
            phones = f.all("TEL"),
            emails = f.all("EMAIL"),
            org = f.first("ORG"),
        )
    }

    // ---------- Події календаря ----------

    private fun parseEvent(s: String): ParsedCode.Event {
        var summary = ""
        var location = ""
        var start: Long? = null
        var end: Long? = null
        for (line in unfold(s)) {
            val idx = line.indexOf(':')
            if (idx <= 0) continue
            val key = line.substring(0, idx).substringBefore(';').uppercase(Locale.ROOT)
            val value = unescape(line.substring(idx + 1).trim())
            when (key) {
                "SUMMARY" -> summary = value
                "LOCATION" -> location = value
                "DTSTART" -> start = parseIcsDate(value)
                "DTEND" -> end = parseIcsDate(value)
            }
        }
        return ParsedCode.Event(summary, location, start, end)
    }

    private fun parseIcsDate(value: String): Long? {
        val patterns = listOf(
            "yyyyMMdd'T'HHmmss'Z'" to true,
            "yyyyMMdd'T'HHmmss" to false,
            "yyyyMMdd'T'HHmm" to false,
            "yyyyMMdd" to false,
        )
        for ((pattern, utc) in patterns) {
            val format = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                if (utc) timeZone = TimeZone.getTimeZone("UTC")
            }
            val position = ParsePosition(0)
            val date = format.parse(value, position)
            if (date != null && position.index == value.length) return date.time
        }
        return null
    }

    // ---------- Допоміжне ----------

    /** Розбиває «K:v;K2:v2;;» з урахуванням екранування через «\». */
    private fun fields(body: String): List<Pair<String, String>> {
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < body.length) {
            val c = body[i]
            if (c == '\\' && i + 1 < body.length) {
                current.append(body[i + 1])
                i += 2
                continue
            }
            if (c == ';') {
                parts += current.toString()
                current.setLength(0)
            } else {
                current.append(c)
            }
            i++
        }
        if (current.isNotEmpty()) parts += current.toString()

        return parts.mapNotNull { part ->
            val idx = part.indexOf(':')
            if (idx <= 0) null else part.substring(0, idx).trim().uppercase(Locale.ROOT) to part.substring(idx + 1)
        }
    }

    private fun List<Pair<String, String>>.first(key: String): String =
        firstOrNull { it.first == key }?.second.orEmpty()

    private fun List<Pair<String, String>>.all(key: String): List<String> =
        filter { it.first == key }.map { it.second.trim() }.filter { it.isNotEmpty() }

    private fun queryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split('&')
            .filter { it.contains('=') }
            .associate { p -> p.substringBefore('=').lowercase(Locale.ROOT) to Uri.decode(p.substringAfter('=')) }
    }

    private fun unfold(s: String): List<String> =
        s.replace("\r\n", "\n").replace("\r", "\n")
            .replace("\n ", "").replace("\n\t", "")
            .split('\n')

    private fun unescape(v: String): String =
        v.replace("\\n", "\n").replace("\\N", "\n")
            .replace("\\,", ",").replace("\\;", ";")
            .replace("\\\\", "\\")
}

object BarcodeFormats {

    fun name(format: Int): String = when (format) {
        Barcode.FORMAT_QR_CODE -> "QR"
        Barcode.FORMAT_AZTEC -> "Aztec"
        Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
        Barcode.FORMAT_PDF417 -> "PDF417"
        Barcode.FORMAT_EAN_13 -> "EAN‑13"
        Barcode.FORMAT_EAN_8 -> "EAN‑8"
        Barcode.FORMAT_UPC_A -> "UPC‑A"
        Barcode.FORMAT_UPC_E -> "UPC‑E"
        Barcode.FORMAT_CODE_128 -> "Code 128"
        Barcode.FORMAT_CODE_39 -> "Code 39"
        Barcode.FORMAT_CODE_93 -> "Code 93"
        Barcode.FORMAT_CODABAR -> "Codabar"
        Barcode.FORMAT_ITF -> "ITF"
        else -> "Код"
    }
}
