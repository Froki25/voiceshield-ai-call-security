package com.voiceshield.mobile.data

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField
import java.util.Locale

/**
 * Extracts useful metadata from common Samsung/OEM recording names without contacts,
 * call-log, or storage permissions.
 *
 * Example: Call Lubna_260824_190051.m4a -> Lubna, 26 Aug 2026 at 19:00:51.
 */
object RecordingNameParser {
    const val UNKNOWN_PERSON = "Unknown caller"

    private val audioExtension = Regex(
        pattern = "(?i)\\.(m4a|mp3|wav|ogg|amr|aac|3gp|opus)$",
    )
    private val trailingTimestamp = Regex(
        pattern = "(?:[\\s_-]+)(\\d{6}|\\d{8})[\\s_-]+(\\d{6})$",
    )
    private val callPrefix = Regex(
        pattern = "(?i)^(?:call(?:\\s+recording)?(?:\\s+with)?|phone\\s+call)[\\s_-]*",
    )
    private val repeatedWhitespace = Regex("\\s+")
    private val separators = Regex("[_]+")

    private val shortDateTimeFormatter = DateTimeFormatterBuilder()
        .appendValueReduced(ChronoField.YEAR, 2, 2, 2000)
        .appendPattern("MMddHHmmss")
        .toFormatter(Locale.ROOT)
    private val longDateTimeFormatter = DateTimeFormatter.ofPattern(
        "yyyyMMddHHmmss",
        Locale.ROOT,
    )

    private val genericNames = setOf(
        "audio",
        "call",
        "call recording",
        "imported call",
        "recording",
        "voice recording",
    )

    fun inferPersonName(displayName: String, originalName: String): String =
        sequenceOf(originalName, displayName)
            .map(::baseName)
            .map { trailingTimestamp.replace(it, "") }
            .map { callPrefix.replace(it, "") }
            .map(::cleanPersonName)
            .firstOrNull { candidate ->
                candidate != UNKNOWN_PERSON && candidate.lowercase(Locale.ROOT) !in genericNames
            }
            ?: UNKNOWN_PERSON

    fun inferCapturedAtEpochMs(
        displayName: String,
        originalName: String,
        fallbackEpochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Long {
        sequenceOf(originalName, displayName).forEach { name ->
            val match = trailingTimestamp.find(baseName(name)) ?: return@forEach
            val date = match.groupValues[1]
            val time = match.groupValues[2]
            val formatter = if (date.length == 6) shortDateTimeFormatter else longDateTimeFormatter
            val parsed = runCatching {
                LocalDateTime.parse(date + time, formatter)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return fallbackEpochMs
    }

    fun cleanPersonName(value: String): String {
        val cleaned = separators.replace(value, " ")
            .replace(repeatedWhitespace, " ")
            .trim(' ', '-', '_')
            .take(60)
        if (cleaned.isBlank()) return UNKNOWN_PERSON

        val hasLowercase = cleaned.any(Char::isLowerCase)
        val hasUppercase = cleaned.any(Char::isUpperCase)
        if (hasLowercase && hasUppercase) return cleaned

        return cleaned.split(' ').joinToString(" ") { word ->
            if (word.all { !it.isLetter() }) {
                word
            } else {
                word.lowercase(Locale.ROOT).replaceFirstChar { character ->
                    character.titlecase(Locale.ROOT)
                }
            }
        }
    }

    private fun baseName(name: String): String = audioExtension.replace(name.trim(), "")
}
