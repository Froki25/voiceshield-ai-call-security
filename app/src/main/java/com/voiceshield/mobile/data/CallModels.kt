package com.voiceshield.mobile.data

import org.json.JSONArray
import org.json.JSONObject


enum class CaptureMethod {
    DOCUMENT_PICKER,
    SHARED_FROM_PHONE,
    OEM_SUPPORTED,
    CONTROLLED_VOIP,
}


enum class CallDirection {
    INCOMING,
    OUTGOING,
    UNKNOWN,
}


enum class AnalysisStatus {
    PENDING,
    PROCESSING,
    COMPLETE,
    FAILED,
}


enum class RiskLevel {
    NOT_ANALYZED,
    LOW,
    MEDIUM,
    HIGH,
}


// =====================================================================
// SAVED ANALYSIS EVIDENCE
// =====================================================================

data class AnalysisEvidence(
    val startSec: Double,
    val endSec: Double,
    val indicator: String,
    val transcriptQuote: String,
    val confidence: Double,
) {

    fun toJson(): JSONObject =
        JSONObject().apply {

            put(
                "startSec",
                startSec,
            )

            put(
                "endSec",
                endSec,
            )

            put(
                "indicator",
                indicator,
            )

            put(
                "transcriptQuote",
                transcriptQuote,
            )

            put(
                "confidence",
                confidence,
            )
        }


    companion object {

        fun fromJson(
            json: JSONObject,
        ): AnalysisEvidence =
            AnalysisEvidence(

                startSec =
                    json.optDouble(
                        "startSec",
                        0.0,
                    ),

                endSec =
                    json.optDouble(
                        "endSec",
                        0.0,
                    ),

                indicator =
                    json.optString(
                        "indicator",
                        "",
                    ),

                transcriptQuote =
                    json.optString(
                        "transcriptQuote",
                        "",
                    ),

                confidence =
                    json.optDouble(
                        "confidence",
                        0.0,
                    ),
            )
    }
}


// =====================================================================
// CALL RECORD
// =====================================================================

data class CallRecord(

    val id: String,

    val displayName: String,

    val originalName: String,

    val personName: String,

    val localPath: String,

    val mimeType: String,

    val sizeBytes: Long,

    val durationMs: Long,

    val capturedAtEpochMs: Long,

    val captureMethod: CaptureMethod,

    val direction: CallDirection =
        CallDirection.UNKNOWN,

    val analysisStatus: AnalysisStatus =
        AnalysisStatus.PENDING,

    val riskLevel: RiskLevel =
        RiskLevel.NOT_ANALYZED,


    // =================================================================
    // VOICESHIELD ANALYSIS
    // =================================================================

    val transcript: String =
        "",

    val scamScore: Double =
        0.0,

    val reasonSummary: String =
        "",

    val recommendedAction: String =
        "",

    val evidence: List<AnalysisEvidence> =
        emptyList(),

    val analysisModel: String =
        "",

    val analysisProcessingMs: Long =
        0L,

    val analysisError: String? =
        null,

) {


    // =================================================================
    // SAVE TO JSON
    // =================================================================

    fun toJson(): JSONObject =
        JSONObject().apply {


            put(
                "id",
                id,
            )

            put(
                "displayName",
                displayName,
            )

            put(
                "originalName",
                originalName,
            )

            put(
                "personName",
                personName,
            )

            put(
                "localPath",
                localPath,
            )

            put(
                "mimeType",
                mimeType,
            )

            put(
                "sizeBytes",
                sizeBytes,
            )

            put(
                "durationMs",
                durationMs,
            )

            put(
                "capturedAtEpochMs",
                capturedAtEpochMs,
            )

            put(
                "captureMethod",
                captureMethod.name,
            )

            put(
                "direction",
                direction.name,
            )

            put(
                "analysisStatus",
                analysisStatus.name,
            )

            put(
                "riskLevel",
                riskLevel.name,
            )

            put(
                "transcript",
                transcript,
            )

            put(
                "scamScore",
                scamScore,
            )

            put(
                "reasonSummary",
                reasonSummary,
            )

            put(
                "recommendedAction",
                recommendedAction,
            )


            val evidenceArray =
                JSONArray()


            evidence.forEach {

                evidenceArray.put(
                    it.toJson()
                )
            }


            put(
                "evidence",
                evidenceArray,
            )


            put(
                "analysisModel",
                analysisModel,
            )

            put(
                "analysisProcessingMs",
                analysisProcessingMs,
            )


            if (
                analysisError == null
            ) {

                put(
                    "analysisError",
                    JSONObject.NULL,
                )

            } else {

                put(
                    "analysisError",
                    analysisError,
                )
            }
        }


    companion object {


        // =============================================================
        // LOAD FROM JSON
        // =============================================================

        fun fromJson(
            json: JSONObject,
        ): CallRecord {


            val displayName =
                json.optString(
                    "displayName",
                    "Imported call",
                )


            val originalName =
                json.optString(
                    "originalName",
                    "recording",
                )


            val storedCapturedAt =
                json.optLong(
                    "capturedAtEpochMs",
                    0L,
                )


            val inferredPersonName =
                RecordingNameParser
                    .inferPersonName(

                        displayName =
                            displayName,

                        originalName =
                            originalName,
                    )


            return CallRecord(

                id =
                    json.getString(
                        "id"
                    ),

                displayName =
                    displayName,

                originalName =
                    originalName,

                personName =
                    json.optString(
                        "personName",
                        inferredPersonName,
                    )
                        .takeIf {
                            it.isNotBlank()
                        }
                        ?: inferredPersonName,

                localPath =
                    json.getString(
                        "localPath"
                    ),

                mimeType =
                    json.optString(
                        "mimeType",
                        "audio/*",
                    ),

                sizeBytes =
                    json.optLong(
                        "sizeBytes",
                        0L,
                    ),

                durationMs =
                    json.optLong(
                        "durationMs",
                        0L,
                    ),

                capturedAtEpochMs =
                    RecordingNameParser
                        .inferCapturedAtEpochMs(

                            displayName =
                                displayName,

                            originalName =
                                originalName,

                            fallbackEpochMs =
                                storedCapturedAt,
                        ),

                captureMethod =
                    enumValueOrDefault(

                        json.optString(
                            "captureMethod"
                        ),

                        CaptureMethod
                            .DOCUMENT_PICKER,
                    ),

                direction =
                    enumValueOrDefault(

                        json.optString(
                            "direction"
                        ),

                        CallDirection
                            .UNKNOWN,
                    ),

                analysisStatus =
                    enumValueOrDefault(

                        json.optString(
                            "analysisStatus"
                        ),

                        AnalysisStatus
                            .PENDING,
                    ),

                riskLevel =
                    enumValueOrDefault(

                        json.optString(
                            "riskLevel"
                        ),

                        RiskLevel
                            .NOT_ANALYZED,
                    ),

                transcript =
                    json.optString(
                        "transcript",
                        "",
                    ),

                scamScore =
                    json.optDouble(
                        "scamScore",
                        0.0,
                    ),

                reasonSummary =
                    json.optString(
                        "reasonSummary",
                        "",
                    ),

                recommendedAction =
                    json.optString(
                        "recommendedAction",
                        "",
                    ),

                evidence =
                    readEvidence(
                        json
                    ),

                analysisModel =
                    json.optString(
                        "analysisModel",
                        "",
                    ),

                analysisProcessingMs =
                    json.optLong(
                        "analysisProcessingMs",
                        0L,
                    ),

                analysisError =
                    if (
                        json.isNull(
                            "analysisError"
                        )
                    ) {

                        null

                    } else {

                        json.optString(
                            "analysisError",
                            "",
                        )
                            .takeIf {
                                it.isNotBlank()
                            }
                    },
            )
        }


        // =============================================================
        // READ EVIDENCE ARRAY
        // =============================================================

        private fun readEvidence(
            json: JSONObject,
        ): List<AnalysisEvidence> {


            val array =
                json.optJSONArray(
                    "evidence"
                )
                    ?: return emptyList()


            val result =
                mutableListOf<AnalysisEvidence>()


            for (
                index in
                0 until array.length()
            ) {


                val item =
                    array.optJSONObject(
                        index
                    )
                        ?: continue


                result.add(
                    AnalysisEvidence
                        .fromJson(
                            item
                        )
                )
            }


            return result
        }


        // =============================================================
        // SAFE ENUM LOADING
        // =============================================================

        private inline fun <
            reified T : Enum<T>
        > enumValueOrDefault(

            value: String,

            default: T,

        ): T =
            enumValues<T>()
                .firstOrNull {
                    it.name == value
                }
                ?: default
    }
}


// =====================================================================
// LEGACY COMPATIBILITY
// =====================================================================

object RiskPolicy {

    fun fromLegacyLabel(
        label: String?,
    ): RiskLevel =
        when (
            label
                ?.trim()
                ?.uppercase()
        ) {

            "SAFE" ->
                RiskLevel.LOW

            "SUSPICIOUS" ->
                RiskLevel.MEDIUM

            "SCAM" ->
                RiskLevel.HIGH

            else ->
                RiskLevel.NOT_ANALYZED
        }
}