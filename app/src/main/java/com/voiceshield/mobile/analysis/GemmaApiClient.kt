package com.voiceshield.mobile.analysis

import com.voiceshield.mobile.data.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL


data class GemmaAnalysisResult(

    val riskLevel: RiskLevel,

    // Stored in the same 0.0 to 1.0 format
    // used by the existing rule analyzer.
    val scamScore: Double,

    val reasons: List<String>,

    val evidence: List<String>,

    val recommendedAction: String,

    val model: String,

    val processingMs: Long,
)


class GemmaApiClient(

    private val baseUrl: String =
        "http://127.0.0.1:8000",

) {


    suspend fun analyze(
        transcript: String,
    ): Result<GemmaAnalysisResult> =

        withContext(
            Dispatchers.IO
        ) {

            runCatching {

                require(
                    transcript.isNotBlank()
                ) {
                    "Transcript cannot be empty."
                }


                val connection =
                    URL(
                        "$baseUrl/analyze-text"
                    ).openConnection()
                        as HttpURLConnection


                try {

                    connection.requestMethod =
                        "POST"

                    connection.connectTimeout =
                        10_000

                    connection.readTimeout =
                        180_000

                    connection.doOutput =
                        true

                    connection.setRequestProperty(
                        "Content-Type",
                        "application/json; charset=utf-8",
                    )

                    connection.setRequestProperty(
                        "Accept",
                        "application/json",
                    )


                    val requestBody =
                        JSONObject().apply {

                            put(
                                "transcript",
                                transcript,
                            )
                        }


                    connection
                        .outputStream
                        .bufferedWriter(
                            Charsets.UTF_8
                        )
                        .use { writer ->

                            writer.write(
                                requestBody.toString()
                            )
                        }


                    val responseCode =
                        connection.responseCode


                    val responseText =
                        (
                            if (
                                responseCode in
                                200..299
                            ) {

                                connection.inputStream

                            } else {

                                connection.errorStream
                            }
                        )
                            ?.bufferedReader(
                                Charsets.UTF_8
                            )
                            ?.use {
                                it.readText()
                            }
                            .orEmpty()


                    check(
                        responseCode in 200..299
                    ) {

                        "Gemma server returned HTTP " +
                            "$responseCode: $responseText"
                    }


                    val root =
                        JSONObject(
                            responseText
                        )


                    val analysis =
                        root.getJSONObject(
                            "gemma_analysis"
                        )


                    val riskLevel =
                        RiskLevel
                            .values()
                            .firstOrNull {

                                it.name ==
                                    analysis
                                        .optString(
                                            "risk_level",
                                            "LOW",
                                        )
                                        .uppercase()
                            }
                            ?: RiskLevel.LOW


                    GemmaAnalysisResult(

                        riskLevel =
                            riskLevel,

                        scamScore =
                            (
                                analysis.optDouble(
                                    "risk_score",
                                    0.0,
                                ) / 100.0
                            )
                                .coerceIn(
                                    0.0,
                                    1.0,
                                ),

                        reasons =
                            readStringList(
                                analysis.optJSONArray(
                                    "reasons"
                                )
                            ),

                        evidence =
                            readStringList(
                                analysis.optJSONArray(
                                    "evidence"
                                )
                            ),

                        recommendedAction =
                            analysis.optString(
                                "recommended_action",
                                "",
                            ),

                        model =
                            analysis.optString(
                                "model",
                                "gemma",
                            ),

                        processingMs =
                            analysis.optLong(
                                "processing_ms",
                                0L,
                            ),
                    )

                } finally {

                    connection.disconnect()
                }
            }
        }


    private fun readStringList(
        array: JSONArray?,
    ): List<String> {

        if (array == null) {
            return emptyList()
        }


        val result =
            mutableListOf<String>()


        for (
            index in
            0 until array.length()
        ) {

            val value =
                array.optString(
                    index,
                    "",
                )
                    .trim()


            if (value.isNotEmpty()) {
                result.add(value)
            }
        }


        return result
    }
}