package pl.raillog.app.core.drive

import org.junit.Assert.*
import org.junit.Test

class DriveFileListParsingTest {
    @Test fun `parses Drive file list and next page token`() {
        val (files, next) = DriveClient.parseFileListResponse("""{"nextPageToken":"next","files":[{"id":"abc","name":"raillog-auto-2026-12-03_0915.json","createdTime":"2026-12-03T09:15:00Z","size":"42"}]}""")
        assertEquals("next", next)
        assertEquals(1, files.size)
        assertEquals("abc", files.single().id)
        assertEquals("42", files.single().size)
    }
    @Test fun `parses an empty response`() {
        assertEquals(emptyList<DriveFile>(), DriveClient.parseFileListResponse("{}" ).first)
    }
}
