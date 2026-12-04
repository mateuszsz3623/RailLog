package pl.raillog.app.domain.plan

import java.net.URI

object PlanUrl {
    fun normalizeAndValidate(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Podaj adres URL planu." }
        val candidate = if (trimmed.startsWith("webcal://", ignoreCase = true)) {
            "https://${trimmed.substringAfter("://")}".trim()
        } else trimmed
        val uri = try { URI(candidate) } catch (_: Exception) { throw IllegalArgumentException("Nieprawidłowy adres URL.") }
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank() || uri.rawUserInfo != null) {
            throw IllegalArgumentException("Adres planu musi być poprawnym adresem HTTPS.")
        }
        return uri.toASCIIString()
    }
}
