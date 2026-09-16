package com.voiceshield.mobile.data

import java.util.Locale

data class PersonCallHistory(
    val key: String,
    val personName: String,
    val calls: List<CallRecord>,
) {
    val latestCall: CallRecord
        get() = calls.first()

    val totalDurationMs: Long
        get() = calls.sumOf(CallRecord::durationMs)

    val highestRiskLevel: RiskLevel
        get() = calls.maxByOrNull { riskRank(it.riskLevel) }?.riskLevel
            ?: RiskLevel.NOT_ANALYZED

    private fun riskRank(riskLevel: RiskLevel): Int = when (riskLevel) {
        RiskLevel.NOT_ANALYZED -> 0
        RiskLevel.LOW -> 1
        RiskLevel.MEDIUM -> 2
        RiskLevel.HIGH -> 3
    }
}

object CallHistoryOrganizer {
    fun group(calls: List<CallRecord>): List<PersonCallHistory> = calls
        .groupBy(::personKey)
        .map { (key, records) ->
            val sortedCalls = records.sortedByDescending(CallRecord::capturedAtEpochMs)
            PersonCallHistory(
                key = key,
                personName = sortedCalls.first().personName,
                calls = sortedCalls,
            )
        }
        .sortedByDescending { history -> history.latestCall.capturedAtEpochMs }

    fun normalizedKey(personName: String): String = personName
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("\\s+"), " ")

    private fun personKey(call: CallRecord): String {
        val normalized = normalizedKey(call.personName)
        return if (normalized == normalizedKey(RecordingNameParser.UNKNOWN_PERSON)) {
            "unknown:${call.id}"
        } else {
            normalized
        }
    }
}
