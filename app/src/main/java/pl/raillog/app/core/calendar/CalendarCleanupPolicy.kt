package pl.raillog.app.core.calendar

object CalendarCleanupPolicy {
    private val sourceTag = Regex("#raillog-(?:plan|duty)-\\d+")
    private val dutySourceTag = Regex("#raillog-duty-\\d+")

    fun hasRailLogSource(description: String): Boolean {
        val lines = description.lineSequence().map(String::trim).toList()
        return lines.contains("#raillog") && lines.count(sourceTag::matches) == 1
    }

    fun hasRailLogDutySource(description: String): Boolean {
        if (!hasRailLogSource(description)) return false
        return description.lineSequence().map(String::trim).count(dutySourceTag::matches) == 1
    }

    fun dutySourceId(description: String): Long? {
        if (!hasRailLogDutySource(description)) return null
        return description.lineSequence().map(String::trim).firstOrNull(dutySourceTag::matches)
            ?.removePrefix("#raillog-duty-")?.toLongOrNull()
    }

}
