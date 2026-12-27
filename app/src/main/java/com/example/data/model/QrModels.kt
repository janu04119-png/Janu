package com.example.data.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

enum class QrType(val label: String, val shortLabel: String) {
    WIFI("Wi-Fi Access", "Wi-Fi"),
    CONTACT("Contact Card", "Contact"),
    LOGIN("Login Creds", "Login"),
    URL("Website URL", "URL"),
    EMAIL("Email", "Email"),
    PHONE("Phone / SMS", "Phone"),
    TEXT("Plain Text", "Text"),
}

enum class QrDotStyle(val label: String) {
    SQUARE("Square"),
    ROUNDED("Rounded"),
    DOTS("Dots"),
}

enum class QrErrorLevel(val label: String, val detail: String, val code: String) {
    L("L", "7%", "L"),
    M("M", "15%", "M"),
    Q("Q", "25%", "Q"),
    H("H", "30%", "H"),
}

enum class WifiSecurity(val label: String, val qrToken: String) {
    WPA("WPA / WPA2 / WPA3", "WPA"),
    WEP("WEP", "WEP"),
    NONE("Open (No Password)", "nopass"),
}

enum class PhoneMode(val label: String) {
    CALL("Call"),
    SMS("SMS"),
}

enum class LoginFormat(val label: String) {
    READABLE("Clean Card"),
    JSON("JSON"),
}

data class QrColorPreset(
    val id: String,
    val label: String,
    val foregroundHex: Long,
    val backgroundHex: Long,
) {
    val foregroundColor: Color get() = Color(foregroundHex.toInt())
    val backgroundColor: Color get() = Color(backgroundHex.toInt())
}

object QrColorPresets {
    val all = listOf(
        QrColorPreset("carbon", "Carbon", 0xFF0F172A, 0xFFFFFFFF),
        QrColorPreset("cobalt", "Cobalt", 0xFF1D4ED8, 0xFFFFFFFF),
        QrColorPreset("emerald", "Emerald", 0xFF0F766E, 0xFFFFFFFF),
        QrColorPreset("crimson", "Crimson", 0xFF9F1239, 0xFFFFFFFF),
        QrColorPreset("indigo_paper", "Ice Ink", 0xFF1E293B, 0xFFEFF6FF),
        QrColorPreset("amber_ink", "Espresso", 0xFF451A03, 0xFFFFFBEB),
        QrColorPreset("inverted_slate", "Night", 0xFFF8FAFC, 0xFF0F172A),
        QrColorPreset("inverted_cobalt", "Blueprint", 0xFFFFFFFF, 0xFF1E3A8A),
    )

    fun contrastRatio(fgArgb: Int, bgArgb: Int): Float {
        val l1 = Color(fgArgb).luminance()
        val l2 = Color(bgArgb).luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}

data class QrFormData(
    val title: String = "",
    // Wi-Fi
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurity = WifiSecurity.WPA,
    val wifiHidden: Boolean = false,
    // Contact (vCard)
    val contactName: String = "",
    val contactOrg: String = "",
    val contactRole: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactWebsite: String = "",
    val contactAddress: String = "",
    // Login / Account credentials
    val loginService: String = "",
    val loginUsername: String = "",
    val loginPassword: String = "",
    val loginUrl: String = "",
    val loginNotes: String = "",
    val loginFormat: LoginFormat = LoginFormat.READABLE,
    // URL
    val url: String = "",
    // Email
    val emailTo: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    // Phone / SMS
    val phoneNumber: String = "",
    val smsMessage: String = "",
    val phoneMode: PhoneMode = PhoneMode.CALL,
    // Plain Text
    val plainText: String = "",
)

data class BrandProfile(
    val organization: String = "",
    val ownerName: String = "",
    val tagline: String = "",
    val email: String = "",
    val phone: String = "",
    val website: String = "",
    val address: String = "",
    val logoPath: String? = null,
    val defaultStampEnabled: Boolean = true,
    val defaultForegroundHex: Long = 0xFF0F172A,
    val defaultBackgroundHex: Long = 0xFFFFFFFF,
    val defaultDotStyle: QrDotStyle = QrDotStyle.ROUNDED,
) {
    val hasAnyCredential: Boolean
        get() = listOf(organization, ownerName, tagline, email, phone, website, address)
            .any { it.isNotBlank() }

    val displayName: String
        get() = organization.ifBlank { ownerName }.ifBlank { "Your Credentials" }

    val displaySubtitle: String
        get() = listOfNotNull(
            tagline.takeIf { it.isNotBlank() },
            website.takeIf { it.isNotBlank() },
            email.takeIf { it.isNotBlank() },
            phone.takeIf { it.isNotBlank() },
        ).take(2).joinToString("  •  ")
}

object QrPayloadBuilder {
    fun buildPayload(type: QrType, form: QrFormData): String {
        return when (type) {
            QrType.WIFI -> {
                val ssid = escapeWifi(form.wifiSsid.trim())
                if (ssid.isEmpty()) return ""
                val pwd = if (form.wifiSecurity == WifiSecurity.NONE) "" else escapeWifi(form.wifiPassword)
                val sec = form.wifiSecurity.qrToken
                val hidden = if (form.wifiHidden) "true" else "false"
                "WIFI:T:$sec;S:$ssid;P:$pwd;H:$hidden;;"
            }

            QrType.CONTACT -> {
                val name = form.contactName.trim()
                val org = form.contactOrg.trim()
                val role = form.contactRole.trim()
                val phone = form.contactPhone.trim()
                val email = form.contactEmail.trim()
                val web = normalizeUrl(form.contactWebsite.trim())
                val addr = form.contactAddress.trim()
                if (listOf(name, org, phone, email, web, addr).all { it.isEmpty() }) return ""
                buildString {
                    appendLine("BEGIN:VCARD")
                    appendLine("VERSION:3.0")
                    if (name.isNotEmpty()) {
                        appendLine("FN:${escapeVCard(name)}")
                        val parts = name.split(" ", limit = 2)
                        val first = escapeVCard(parts.firstOrNull().orEmpty())
                        val last = escapeVCard(parts.getOrElse(1) { "" })
                        appendLine("N:$last;$first;;;")
                    }
                    if (org.isNotEmpty()) appendLine("ORG:${escapeVCard(org)}")
                    if (role.isNotEmpty()) appendLine("TITLE:${escapeVCard(role)}")
                    if (phone.isNotEmpty()) appendLine("TEL;TYPE=CELL:${escapeVCard(phone)}")
                    if (email.isNotEmpty()) appendLine("EMAIL:${escapeVCard(email)}")
                    if (web.isNotEmpty()) appendLine("URL:${escapeVCard(web)}")
                    if (addr.isNotEmpty()) appendLine("ADR;TYPE=WORK:;;${escapeVCard(addr)};;;;")
                    append("END:VCARD")
                }
            }

            QrType.LOGIN -> {
                val service = form.loginService.trim()
                val user = form.loginUsername.trim()
                val pwd = form.loginPassword
                val url = normalizeUrl(form.loginUrl.trim())
                val notes = form.loginNotes.trim()
                if (listOf(service, user, pwd, url, notes).all { it.isEmpty() }) return ""
                when (form.loginFormat) {
                    LoginFormat.READABLE -> buildString {
                        if (service.isNotEmpty()) appendLine("Service: $service")
                        if (user.isNotEmpty()) appendLine("Username: $user")
                        if (pwd.isNotEmpty()) appendLine("Password: $pwd")
                        if (url.isNotEmpty()) appendLine("URL: $url")
                        if (notes.isNotEmpty()) appendLine("Notes: $notes")
                    }.trimEnd()

                    LoginFormat.JSON -> {
                        val entries = mutableListOf<String>()
                        if (service.isNotEmpty()) entries.add("  \"service\": \"${escapeJson(service)}\"")
                        if (user.isNotEmpty()) entries.add("  \"username\": \"${escapeJson(user)}\"")
                        if (pwd.isNotEmpty()) entries.add("  \"password\": \"${escapeJson(pwd)}\"")
                        if (url.isNotEmpty()) entries.add("  \"url\": \"${escapeJson(url)}\"")
                        if (notes.isNotEmpty()) entries.add("  \"notes\": \"${escapeJson(notes)}\"")
                        "{\n${entries.joinToString(",\n")}\n}"
                    }
                }
            }

            QrType.URL -> normalizeUrl(form.url.trim())

            QrType.EMAIL -> {
                val to = form.emailTo.trim()
                val subject = form.emailSubject.trim()
                val body = form.emailBody.trim()
                if (to.isEmpty() && subject.isEmpty() && body.isEmpty()) return ""
                val params = mutableListOf<String>()
                if (subject.isNotEmpty()) params.add("subject=${encodeQuery(subject)}")
                if (body.isNotEmpty()) params.add("body=${encodeQuery(body)}")
                val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
                "mailto:$to$query"
            }

            QrType.PHONE -> {
                val num = form.phoneNumber.trim()
                if (num.isEmpty()) return ""
                when (form.phoneMode) {
                    PhoneMode.CALL -> "tel:$num"
                    PhoneMode.SMS -> {
                        val msg = form.smsMessage.trim()
                        if (msg.isEmpty()) "smsto:$num" else "smsto:$num:$msg"
                    }
                }
            }

            QrType.TEXT -> form.plainText.trim()
        }
    }

    fun suggestedTitle(type: QrType, form: QrFormData): String {
        val explicit = form.title.trim()
        if (explicit.isNotEmpty()) return explicit
        return when (type) {
            QrType.WIFI -> form.wifiSsid.trim().ifEmpty { "Wi-Fi Pass" }
            QrType.CONTACT -> form.contactName.trim().ifEmpty { form.contactOrg.trim() }.ifEmpty { "Contact Card" }
            QrType.LOGIN -> form.loginService.trim().ifEmpty { form.loginUsername.trim() }.ifEmpty { "Account Access" }
            QrType.URL -> form.url.trim().removePrefix("https://").removePrefix("http://").take(28).ifEmpty { "Website Link" }
            QrType.EMAIL -> form.emailTo.trim().ifEmpty { "Email QR" }
            QrType.PHONE -> form.phoneNumber.trim().ifEmpty { if (form.phoneMode == PhoneMode.SMS) "SMS QR" else "Phone QR" }
            QrType.TEXT -> form.plainText.trim().take(24).ifEmpty { "Text Note" }
        }
    }

    fun summarySubtitle(type: QrType, payload: String): String {
        if (payload.isBlank()) return "Empty"
        return when (type) {
            QrType.WIFI -> {
                val ssid = Regex("S:([^;]*)").find(payload)?.groupValues?.getOrNull(1)
                    ?.replace("\\;", ";")?.replace("\\:", ":")?.replace("\\\\", "\\")
                val sec = Regex("T:([^;]*)").find(payload)?.groupValues?.getOrNull(1)
                if (!ssid.isNullOrBlank()) "$ssid • ${sec ?: "WPA"}" else "Wi-Fi Credentials"
            }
            QrType.CONTACT -> {
                val fn = payload.lineSequence().firstOrNull { it.startsWith("FN:") }?.removePrefix("FN:")
                val org = payload.lineSequence().firstOrNull { it.startsWith("ORG:") }?.removePrefix("ORG:")
                listOfNotNull(fn?.takeIf { it.isNotBlank() }, org?.takeIf { it.isNotBlank() })
                    .joinToString(" • ").ifEmpty { "vCard 3.0" }
            }
            QrType.LOGIN -> {
                val lines = payload.lines().filter { it.isNotBlank() }
                lines.firstOrNull { it.startsWith("Username:") || it.startsWith("Service:") }
                    ?: "Encrypted-style offline credential"
            }
            QrType.URL -> payload.removePrefix("https://").removePrefix("http://")
            QrType.EMAIL -> payload.removePrefix("mailto:").substringBefore("?")
            QrType.PHONE -> payload.removePrefix("tel:").removePrefix("smsto:")
            QrType.TEXT -> payload.replace("\n", " ").take(48)
        }
    }

    private fun normalizeUrl(raw: String): String {
        if (raw.isEmpty()) return ""
        return if (raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true) ||
            raw.contains("://")
        ) {
            raw
        } else {
            "https://$raw"
        }
    }

    private fun escapeWifi(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
            .replace(":", "\\:")
            .replace("\"", "\\\"")

    private fun escapeVCard(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun escapeJson(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")

    private fun encodeQuery(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
