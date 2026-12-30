package com.qrscanner.app.model

import java.net.URLEncoder

enum class QrContentType(val label: String) {
    URL("Website"),
    WIFI("Wi-Fi"),
    PHONE("Phone"),
    SMS("SMS"),
    EMAIL("Email"),
    GEO("Location"),
    CONTACT("Contact"),
    TEXT("Text")
}

data class WifiInfo(
    val ssid: String,
    val password: String,
    val security: String,
    val hidden: Boolean = false
)

data class SmsInfo(
    val number: String,
    val message: String
)

data class EmailInfo(
    val address: String,
    val subject: String,
    val body: String
)

data class GeoInfo(
    val latitude: String,
    val longitude: String,
    val label: String = ""
)

data class ContactInfo(
    val name: String,
    val phone: String,
    val email: String,
    val organization: String = ""
)

data class ParsedQrContent(
    val raw: String,
    val type: QrContentType,
    val displayTitle: String,
    val displaySubtitle: String,
    val wifi: WifiInfo? = null,
    val sms: SmsInfo? = null,
    val email: EmailInfo? = null,
    val geo: GeoInfo? = null,
    val contact: ContactInfo? = null,
    val phoneNumber: String? = null,
    val url: String? = null
)

object QrContentParser {

    fun parse(rawValue: String, formatLabel: String = "QR Code"): ParsedQrContent {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) {
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.TEXT,
                displayTitle = formatLabel,
                displaySubtitle = "(Empty)"
            )
        }

        // Wi-Fi: WIFI:T:WPA;S:MyWifi;P:Secret;H:false;;
        if (trimmed.startsWith("WIFI:", ignoreCase = true)) {
            val wifi = parseWifi(trimmed)
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.WIFI,
                displayTitle = wifi.ssid.ifBlank { "Wi-Fi Network" },
                displaySubtitle = buildString {
                    append(wifi.security.ifBlank { "Open" })
                    if (wifi.password.isNotEmpty()) append(" • Password protected")
                },
                wifi = wifi
            )
        }

        // vCard Contact
        if (trimmed.startsWith("BEGIN:VCARD", ignoreCase = true)) {
            val contact = parseVCard(trimmed)
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.CONTACT,
                displayTitle = contact.name.ifBlank { "Contact Card" },
                displaySubtitle = contact.phone.ifBlank { contact.email.ifBlank { contact.organization } },
                contact = contact
            )
        }

        // Phone
        if (trimmed.startsWith("tel:", ignoreCase = true)) {
            val number = trimmed.substring(4).trim()
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.PHONE,
                displayTitle = number,
                displaySubtitle = "Phone number",
                phoneNumber = number
            )
        }

        // SMS
        if (trimmed.startsWith("smsto:", ignoreCase = true) || trimmed.startsWith("sms:", ignoreCase = true)) {
            val sms = parseSms(trimmed)
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.SMS,
                displayTitle = sms.number.ifBlank { "SMS Message" },
                displaySubtitle = sms.message.ifBlank { "Tap to send message" },
                sms = sms
            )
        }

        // Email (mailto: or MATMSG:)
        if (trimmed.startsWith("mailto:", ignoreCase = true) || trimmed.startsWith("MATMSG:", ignoreCase = true)) {
            val email = parseEmail(trimmed)
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.EMAIL,
                displayTitle = email.address.ifBlank { "Email" },
                displaySubtitle = email.subject.ifBlank { email.body.ifBlank { "Tap to send email" } },
                email = email
            )
        }

        // Geo location
        if (trimmed.startsWith("geo:", ignoreCase = true)) {
            val geo = parseGeo(trimmed)
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.GEO,
                displayTitle = geo.label.ifBlank { "${geo.latitude}, ${geo.longitude}" },
                displaySubtitle = if (geo.label.isNotBlank()) "${geo.latitude}, ${geo.longitude}" else "Map coordinates",
                geo = geo
            )
        }

        // URL
        if (isLikelyUrl(trimmed)) {
            val normalizedUrl = if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val title = normalizedUrl
                .removePrefix("https://")
                .removePrefix("http://")
                .substringBefore("/")
                .ifBlank { normalizedUrl }
            return ParsedQrContent(
                raw = rawValue,
                type = QrContentType.URL,
                displayTitle = title,
                displaySubtitle = normalizedUrl,
                url = normalizedUrl
            )
        }

        // Plain Text / Barcode
        val oneLine = trimmed.replace('\n', ' ')
        return ParsedQrContent(
            raw = rawValue,
            type = QrContentType.TEXT,
            displayTitle = if (oneLine.length > 48) oneLine.take(48) + "…" else oneLine,
            displaySubtitle = formatLabel
        )
    }

    private fun parseWifi(raw: String): WifiInfo {
        val body = raw.substring(5)
        val map = mutableMapOf<String, String>()
        var i = 0
        while (i < body.length) {
            val colonIdx = body.indexOf(':', i)
            if (colonIdx == -1) break
            val key = body.substring(i, colonIdx).uppercase()
            val valueBuilder = StringBuilder()
            var j = colonIdx + 1
            while (j < body.length) {
                val c = body[j]
                if (c == '\\' && j + 1 < body.length) {
                    valueBuilder.append(body[j + 1])
                    j += 2
                } else if (c == ';') {
                    j++
                    break
                } else {
                    valueBuilder.append(c)
                    j++
                }
            }
            map[key] = valueBuilder.toString()
            i = j
        }
        return WifiInfo(
            ssid = map["S"].orEmpty(),
            password = map["P"].orEmpty(),
            security = map["T"].orEmpty().ifBlank { "nopass" },
            hidden = map["H"].equals("true", ignoreCase = true)
        )
    }

    private fun parseSms(raw: String): SmsInfo {
        val withoutScheme = raw.substringAfter(':')
        val number = withoutScheme.substringBefore(':').substringBefore('?').trim()
        val message = when {
            withoutScheme.contains(':') -> withoutScheme.substringAfter(':')
            withoutScheme.contains("body=", ignoreCase = true) -> {
                extractQueryParam(withoutScheme.substringAfter('?'), "body")
            }
            else -> ""
        }
        return SmsInfo(number = number, message = message)
    }

    private fun parseEmail(raw: String): EmailInfo {
        if (raw.startsWith("MATMSG:", ignoreCase = true)) {
            val body = raw.substring(7)
            val fields = body.split(';').mapNotNull { part ->
                val idx = part.indexOf(':')
                if (idx > 0) part.substring(0, idx).uppercase() to part.substring(idx + 1) else null
            }.toMap()
            return EmailInfo(
                address = fields["TO"].orEmpty(),
                subject = fields["SUB"].orEmpty(),
                body = fields["BODY"].orEmpty()
            )
        }
        val withoutScheme = raw.substringAfter(':')
        val address = withoutScheme.substringBefore('?').trim()
        val query = if (withoutScheme.contains('?')) withoutScheme.substringAfter('?') else ""
        return EmailInfo(
            address = address,
            subject = extractQueryParam(query, "subject"),
            body = extractQueryParam(query, "body")
        )
    }

    private fun parseGeo(raw: String): GeoInfo {
        val withoutScheme = raw.substringAfter(':')
        val coordsPart = withoutScheme.substringBefore('?')
        val query = if (withoutScheme.contains('?')) withoutScheme.substringAfter('?') else ""
        val coords = coordsPart.split(',')
        val lat = coords.getOrNull(0).orEmpty().trim()
        val lon = coords.getOrNull(1).orEmpty().trim()
        val rawQuery = extractQueryParam(query, "q")
        val label = if (rawQuery.contains('(') && rawQuery.endsWith(')')) {
            rawQuery.substringAfter('(').removeSuffix(")")
        } else {
            ""
        }
        return GeoInfo(latitude = lat, longitude = lon, label = label)
    }

    private fun parseVCard(raw: String): ContactInfo {
        var name = ""
        var phone = ""
        var email = ""
        var org = ""
        raw.lines().forEach { line ->
            val trimmed = line.trim()
            val upper = trimmed.uppercase()
            when {
                upper.startsWith("FN:") -> name = trimmed.substringAfter(':').trim()
                upper.startsWith("N:") && name.isBlank() -> {
                    val parts = trimmed.substringAfter(':').split(';')
                    val first = parts.getOrNull(1).orEmpty().trim()
                    val last = parts.getOrNull(0).orEmpty().trim()
                    name = listOf(first, last).filter { it.isNotEmpty() }.joinToString(" ")
                }
                upper.startsWith("TEL") && trimmed.contains(':') && phone.isBlank() -> {
                    phone = trimmed.substringAfter(':').trim()
                }
                upper.startsWith("EMAIL") && trimmed.contains(':') && email.isBlank() -> {
                    email = trimmed.substringAfter(':').trim()
                }
                upper.startsWith("ORG:") && org.isBlank() -> {
                    org = trimmed.substringAfter(':').trim()
                }
            }
        }
        return ContactInfo(name = name, phone = phone, email = email, organization = org)
    }

    private fun extractQueryParam(query: String, key: String): String {
        if (query.isBlank()) return ""
        return query.split('&').firstNotNullOfOrNull { pair ->
            val idx = pair.indexOf('=')
            if (idx > 0 && pair.substring(0, idx).equals(key, ignoreCase = true)) {
                decodePercent(pair.substring(idx + 1))
            } else {
                null
            }
        }.orEmpty()
    }

    private fun decodePercent(input: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < input.length) {
            val c = input[i]
            if (c == '+') {
                sb.append(' ')
                i++
            } else if (c == '%' && i + 2 < input.length) {
                val hex = input.substring(i + 1, i + 3)
                val value = hex.toIntOrNull(16)
                if (value != null) {
                    sb.append(value.toChar())
                    i += 3
                } else {
                    sb.append(c)
                    i++
                }
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }

    private fun isLikelyUrl(value: String): Boolean {
        if (value.contains(' ') || value.contains('\n')) return false
        if (value.startsWith("http://", ignoreCase = true) ||
            value.startsWith("https://", ignoreCase = true)
        ) {
            return value.length > 10 && value.contains('.')
        }
        if (value.startsWith("www.", ignoreCase = true) && value.indexOf('.', 4) > 4) {
            return true
        }
        return false
    }

    // Builders for QR Generator
    fun buildWifiPayload(ssid: String, password: String, security: String, hidden: Boolean = false): String {
        fun esc(s: String): String = s
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
        val sec = security.uppercase().ifBlank { "WPA" }
        val hiddenFlag = if (hidden) "H:true;" else ""
        val passPart = if (sec == "NOPASS") "" else "P:${esc(password)};"
        return "WIFI:T:$sec;S:${esc(ssid)};$passPart$hiddenFlag;"
    }

    fun buildPhonePayload(phone: String): String = "tel:${phone.trim()}"

    fun buildEmailPayload(to: String, subject: String, body: String): String {
        val params = mutableListOf<String>()
        if (subject.isNotBlank()) params.add("subject=${URLEncoder.encode(subject.trim(), "UTF-8").replace("+", "%20")}")
        if (body.isNotBlank()) params.add("body=${URLEncoder.encode(body.trim(), "UTF-8").replace("+", "%20")}")
        val query = if (params.isNotEmpty()) "?${params.joinToString("&")}" else ""
        return "mailto:${to.trim()}$query"
    }

    fun buildWhatsAppPayload(phone: String, message: String): String {
        val digits = phone.filter { it.isDigit() }
        val base = "https://wa.me/$digits"
        return if (message.isNotBlank()) {
            "$base?text=${URLEncoder.encode(message.trim(), "UTF-8").replace("+", "%20")}"
        } else {
            base
        }
    }

    fun buildUrlPayload(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }
}
