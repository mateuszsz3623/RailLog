package pl.raillog.app.core.drive

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object DriveBackupPolicy {
    private val namePattern = Regex("^raillog-auto-\\d{4}-\\d{2}-\\d{2}_\\d{4}\\.json$")
    private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmm")
    fun fileName(time: LocalDateTime = LocalDateTime.now()): String = "raillog-auto-${time.format(formatter)}.json"
    fun isRailLogBackup(file: DriveFile): Boolean = namePattern.matches(file.name)
    fun filesToDelete(files: List<DriveFile>, retain: Int = 10): List<DriveFile> =
        files.filter(::isRailLogBackup).sortedByDescending { it.createdTime }.drop(retain.coerceAtLeast(0))
    fun isBackupNeeded(lastUpdatedAt: Long?, dutyCount: Int, savedUpdatedAt: Long?, savedDutyCount: Int): Boolean =
        dutyCount != savedDutyCount || lastUpdatedAt != savedUpdatedAt
    fun shouldSkipManualBackup(requestedAt: Long, lastBackupAt: Long, snapshotUnchanged: Boolean): Boolean =
        snapshotUnchanged && lastBackupAt >= requestedAt
    fun shouldAttemptRetention(pending: Boolean): Boolean = pending
    fun shouldUpload(manual: Boolean, snapshotUnchanged: Boolean, manualRequestAlreadySatisfied: Boolean = false): Boolean =
        (manual || !snapshotUnchanged) && !manualRequestAlreadySatisfied
}
