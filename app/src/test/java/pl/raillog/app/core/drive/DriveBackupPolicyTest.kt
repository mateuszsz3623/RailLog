package pl.raillog.app.core.drive

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class DriveBackupPolicyTest {
    @Test fun `backup filename has stable expected format`() {
        assertEquals("raillog-auto-2026-12-03_0915.json", DriveBackupPolicy.fileName(LocalDateTime.of(2026, 12, 3, 9, 15)))
    }
    @Test fun `retention deletes only matching backups after ten newest`() {
        val files = (1..11).map { DriveFile("$it", "raillog-auto-2026-12-${it.toString().padStart(2, '0')}_0900.json", it.toString()) } +
            DriveFile("foreign", "other.json", "99")
        assertEquals(listOf("1"), DriveBackupPolicy.filesToDelete(files).map { it.id })
    }
    @Test fun `data change is detected by update timestamp or duty count`() {
        assertFalse(DriveBackupPolicy.isBackupNeeded(100, 4, 100, 4))
        assertTrue(DriveBackupPolicy.isBackupNeeded(101, 4, 100, 4))
        assertTrue(DriveBackupPolicy.isBackupNeeded(100, 5, 100, 4))
    }
    @Test fun `manual request is satisfied by a concurrent upload of same snapshot after click`() {
        assertTrue(DriveBackupPolicy.shouldSkipManualBackup(100, 101, snapshotUnchanged = true))
        assertFalse(DriveBackupPolicy.shouldSkipManualBackup(100, 99, snapshotUnchanged = true))
        assertFalse(DriveBackupPolicy.shouldSkipManualBackup(100, 101, snapshotUnchanged = false))
    }
    @Test fun `manual upload runs even without data changes unless a concurrent upload satisfied it`() {
        assertTrue(DriveBackupPolicy.shouldUpload(manual = true, snapshotUnchanged = true))
        assertFalse(DriveBackupPolicy.shouldUpload(manual = true, snapshotUnchanged = true, manualRequestAlreadySatisfied = true))
        assertFalse(DriveBackupPolicy.shouldUpload(manual = false, snapshotUnchanged = true))
    }
    @Test fun `pending retention is retried independently of data changes`() {
        assertTrue(DriveBackupPolicy.shouldAttemptRetention(pending = true))
        assertFalse(DriveBackupPolicy.shouldAttemptRetention(pending = false))
        assertFalse(DriveBackupPolicy.shouldUpload(manual = false, snapshotUnchanged = true))
    }
}
