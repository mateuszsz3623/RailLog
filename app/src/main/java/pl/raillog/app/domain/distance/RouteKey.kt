package pl.raillog.app.domain.distance

import java.text.Normalizer
import java.util.Locale

object RouteKey {
    fun of(start: String, end: String): String? {
        val first = normalize(start) ?: return null
        val second = normalize(end) ?: return null
        val (left, right) = if (first <= second) first to second else second to first
        // Length prefixes make the pair unambiguous even if a station contains separators.
        return "${left.length}:$left${right.length}:$right"
    }

    private fun normalize(value: String): String? {
        val foldedPolish = value.trim().lowercase(Locale.ROOT).replace('ł', 'l')
        val normalized = Normalizer.normalize(foldedPolish, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        return normalized.takeIf(String::isNotEmpty)
    }
}
