package pl.raillog.app.core.calendar

object CalendarCleanupPolicy {
    private val sourceTag = Regex("#raillog-(?:plan|duty)-\\d+")
    private val dutySourceTag = Regex("#raillog-duty-\\d+")
    private val dutyUid = Regex("raillog-duty-(\\d+)@pl\\.raillog\\.app")

    fun uidForDuty(dutyId: Long): String = "raillog-duty-$dutyId@pl.raillog.app"

    fun dutyIdFromUid(uid: String): Long? = dutyUid.matchEntire(uid)?.groupValues?.get(1)?.toLongOrNull()

    fun hasRailLogUid(uid: String): Boolean = dutyIdFromUid(uid) != null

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

    fun dutySourceId(description: String, uid2445: String): Long? =
        dutyIdFromUid(uid2445) ?: dutySourceId(description)

    fun hasRailLogSource(description: String, uid2445: String): Boolean =
        hasRailLogSource(description) || hasRailLogUid(uid2445)

}
