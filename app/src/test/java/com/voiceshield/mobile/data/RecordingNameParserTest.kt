package com.voiceshield.mobile.data

import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingNameParserTest {
    @Test
    fun samsungRecordingNameProvidesPersonAndCallTime() {
        val fileName = "Call Lubna_260824_190051.m4a"

        assertEquals(
            "Lubna",
            RecordingNameParser.inferPersonName(fileName, fileName),
        )
        assertEquals(
            LocalDateTime.of(2026, 8, 24, 19, 0, 51)
                .toInstant(ZoneOffset.UTC)
                .toEpochMilli(),
            RecordingNameParser.inferCapturedAtEpochMs(
                displayName = fileName,
                originalName = fileName,
                fallbackEpochMs = 1L,
                zoneId = ZoneOffset.UTC,
            ),
        )
    }

    @Test
    fun genericRecordingNameDoesNotInventAPerson() {
        assertEquals(
            RecordingNameParser.UNKNOWN_PERSON,
            RecordingNameParser.inferPersonName("recording", "recording.m4a"),
        )
    }

    @Test
    fun manualNameIsCleanedForDisplay() {
        assertEquals("John Doe", RecordingNameParser.cleanPersonName("  john__doe  "))
    }
}
