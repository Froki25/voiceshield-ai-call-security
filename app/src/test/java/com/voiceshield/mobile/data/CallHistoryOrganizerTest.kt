package com.voiceshield.mobile.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CallHistoryOrganizerTest {
    @Test
    fun repeatedPersonCallsAreGroupedNewestFirst() {
        val older = call(id = "1", personName = "Lubna", capturedAt = 100L)
        val newer = call(id = "2", personName = "lubna", capturedAt = 200L)

        val histories = CallHistoryOrganizer.group(listOf(older, newer))

        assertEquals(1, histories.size)
        assertEquals(listOf("2", "1"), histories.single().calls.map(CallRecord::id))
        assertEquals(2, histories.single().calls.size)
    }

    @Test
    fun unknownCallersRemainSeparateUntilUserNamesThem() {
        val first = call(id = "1", personName = RecordingNameParser.UNKNOWN_PERSON, capturedAt = 100L)
        val second = call(id = "2", personName = RecordingNameParser.UNKNOWN_PERSON, capturedAt = 200L)

        assertEquals(2, CallHistoryOrganizer.group(listOf(first, second)).size)
    }

    private fun call(id: String, personName: String, capturedAt: Long): CallRecord = CallRecord(
        id = id,
        displayName = "Call $personName",
        originalName = "Call $personName.m4a",
        personName = personName,
        localPath = "/private/$id.m4a",
        mimeType = "audio/mp4",
        sizeBytes = 1_000L,
        durationMs = 10_000L,
        capturedAtEpochMs = capturedAt,
        captureMethod = CaptureMethod.SHARED_FROM_PHONE,
    )
}
