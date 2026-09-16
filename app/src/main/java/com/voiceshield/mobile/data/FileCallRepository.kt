package com.voiceshield.mobile.data

import android.content.Context
import com.voiceshield.mobile.capture.CapturedAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File


class FileCallRepository(
    context: Context,
) : CallRepository {


    private val storageFile =
        File(
            context.filesDir,
            "call_records.json",
        )


    private val mutex =
        Mutex()


    private val mutableCalls =
        MutableStateFlow(
            loadRecords()
        )


    override val calls:
        StateFlow<List<CallRecord>> =
        mutableCalls.asStateFlow()


    // =================================================================
    // ADD RECORDING
    // =================================================================

    override suspend fun add(
        capturedAudio: CapturedAudio,
    ): CallRecord =
        withContext(
            Dispatchers.IO
        ) {


            mutex.withLock {


                val record =
                    CallRecord(

                        id =
                            capturedAudio.id,

                        displayName =
                            capturedAudio.displayName,

                        originalName =
                            capturedAudio.originalName,

                        personName =
                            RecordingNameParser
                                .inferPersonName(

                                    displayName =
                                        capturedAudio.displayName,

                                    originalName =
                                        capturedAudio.originalName,
                                ),

                        localPath =
                            capturedAudio
                                .localFile
                                .absolutePath,

                        mimeType =
                            capturedAudio.mimeType,

                        sizeBytes =
                            capturedAudio.sizeBytes,

                        durationMs =
                            capturedAudio.durationMs,

                        capturedAtEpochMs =
                            RecordingNameParser
                                .inferCapturedAtEpochMs(

                                    displayName =
                                        capturedAudio.displayName,

                                    originalName =
                                        capturedAudio.originalName,

                                    fallbackEpochMs =
                                        capturedAudio
                                            .capturedAtEpochMs,
                                ),

                        captureMethod =
                            capturedAudio.captureMethod,
                    )


                val updated =
                    listOf(record) +
                        mutableCalls.value


                persist(
                    updated
                )


                mutableCalls.value =
                    updated


                record
            }
        }


    // =================================================================
    // UPDATE PERSON NAME
    // =================================================================

    override suspend fun updatePersonName(
        callId: String,
        personName: String,
    ): CallRecord? =
        withContext(
            Dispatchers.IO
        ) {


            mutex.withLock {


                val cleanedName =
                    RecordingNameParser
                        .cleanPersonName(
                            personName
                        )


                var changedRecord:
                    CallRecord? = null


                val updated =
                    mutableCalls.value
                        .map { record ->


                            if (
                                record.id ==
                                callId
                            ) {


                                record.copy(

                                    personName =
                                        cleanedName,

                                ).also {

                                    changedRecord =
                                        it
                                }


                            } else {

                                record
                            }
                        }


                if (
                    changedRecord != null
                ) {


                    persist(
                        updated
                    )


                    mutableCalls.value =
                        updated
                }


                changedRecord
            }
        }


    // =================================================================
    // UPDATE COMPLETE VOICESHIELD ANALYSIS
    // =================================================================

    override suspend fun updateAnalysis(

        callId: String,

        status: AnalysisStatus,

        riskLevel: RiskLevel,

        transcript: String,

        scamScore: Double,

        reasonSummary: String,

        recommendedAction: String,

        evidence: List<AnalysisEvidence>,

        analysisModel: String,

        analysisProcessingMs: Long,

        errorMessage: String?,

    ): CallRecord? =
        withContext(
            Dispatchers.IO
        ) {


            mutex.withLock {


                var changedRecord:
                    CallRecord? = null


                val updated =
                    mutableCalls.value
                        .map { record ->


                            if (
                                record.id ==
                                callId
                            ) {


                                record.copy(

                                    analysisStatus =
                                        status,

                                    riskLevel =
                                        riskLevel,

                                    transcript =
                                        transcript,

                                    scamScore =
                                        scamScore,

                                    reasonSummary =
                                        reasonSummary,

                                    recommendedAction =
                                        recommendedAction,

                                    evidence =
                                        evidence,

                                    analysisModel =
                                        analysisModel,

                                    analysisProcessingMs =
                                        analysisProcessingMs,

                                    analysisError =
                                        errorMessage,

                                ).also {

                                    changedRecord =
                                        it
                                }


                            } else {

                                record
                            }
                        }


                if (
                    changedRecord != null
                ) {


                    persist(
                        updated
                    )


                    mutableCalls.value =
                        updated
                }


                changedRecord
            }
        }


    // =================================================================
    // LOAD SAVED RECORDS
    // =================================================================

    private fun loadRecords():
        List<CallRecord> {


        if (
            !storageFile.exists()
        ) {

            return emptyList()
        }


        return runCatching {


            val array =
                JSONArray(

                    storageFile.readText(
                        Charsets.UTF_8
                    )
                )


            buildList {


                for (
                    index in
                    0 until array.length()
                ) {


                    add(

                        CallRecord.fromJson(

                            array.getJSONObject(
                                index
                            )
                        )
                    )
                }
            }
                .sortedByDescending(
                    CallRecord::
                        capturedAtEpochMs
                )


        }.getOrDefault(
            emptyList()
        )
    }


    // =================================================================
    // SAVE RECORDS
    // =================================================================

    private fun persist(
        records: List<CallRecord>,
    ) {


        val array =
            JSONArray()


        records.forEach {


            array.put(
                it.toJson()
            )
        }


        val temporary =
            File(

                storageFile.parentFile,

                "${storageFile.name}.tmp",
            )


        temporary.writeText(

            array.toString(
                2
            ),

            Charsets.UTF_8,
        )


        if (
            !temporary.renameTo(
                storageFile
            )
        ) {


            temporary.copyTo(

                storageFile,

                overwrite =
                    true,
            )


            temporary.delete()
        }
    }
}