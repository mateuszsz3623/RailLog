package pl.raillog.app.domain.distance

import java.math.BigDecimal
import java.math.RoundingMode

object KmFormat {
    private val inputPattern = Regex("\\d+(?:[.,]\\d)?")

    fun parse(text: String): Double? {
        val value = text.trim()
        if (!inputPattern.matches(value)) return null
        val parsed = value.replace(',', '.').toDoubleOrNull() ?: return null
        return parsed.takeIf { it in 0.1..2000.0 }
    }

    fun format(km: Double): String {
        val decimal = BigDecimal.valueOf(km).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        val parts = decimal.split('.', limit = 2)
        val integer = parts[0]
        val grouped = buildString {
            integer.forEachIndexed { index, char ->
                if (index > 0 && (integer.length - index) % 3 == 0) append(' ')
                append(char)
            }
        }
        val number = if (parts.size == 2) "$grouped,${parts[1]}" else grouped
        return "$number km"
    }
}
