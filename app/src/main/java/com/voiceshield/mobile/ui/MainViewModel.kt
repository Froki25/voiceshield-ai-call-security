package com.voiceshield.mobile.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.voiceshield.mobile.AppContainer
import com.voiceshield.mobile.data.AnalysisEvidence
import com.voiceshield.mobile.data.AnalysisStatus
import com.voiceshield.mobile.data.CallRecord
import com.voiceshield.mobile.data.CaptureMethod
import com.voiceshield.mobile.data.RiskLevel
import com.voiceshield.mobile.data.ScreeningEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.withLock
import java.io.File


// =====================================================================
// IMPORT STATE
// =====================================================================

sealed interface ImportState {

    data object Idle :
        ImportState

    data object Working :
        ImportState

    data class Complete(
        val call: CallRecord,
    ) : ImportState

    data class Failed(
        val message: String,
    ) : ImportState
}


// =====================================================================
// MAIN VIEW MODEL
// =====================================================================

class MainViewModel(

    private val container: AppContainer,

) : ViewModel() {


    // =================================================================
    // PLAYBACK
    // =================================================================

    private val playbackController =
        AudioPlaybackController()


    val playbackState:
        StateFlow<PlaybackState> =
        playbackController.state


    // =================================================================
    // CALL DATA
    // =================================================================

    val calls:
        StateFlow<List<CallRecord>> =
        container
            .callRepository
            .calls


    val lastScreeningEvent:
        StateFlow<ScreeningEvent?> =
        container
            .screeningEventStore
            .lastEvent


    // =================================================================
    // IMPORT STATE
    // =================================================================

    private val mutableImportState =
        MutableStateFlow<ImportState>(
            ImportState.Idle
        )


    val importState:
        StateFlow<ImportState> =
        mutableImportState.asStateFlow()


    // =================================================================
    // IMPORT AUDIO
    // =================================================================

    fun importAudio(

        uri: Uri,

        method: CaptureMethod,

    ) {

        if (
            mutableImportState.value ==
            ImportState.Working
        ) {
            return
        }


        viewModelScope.launch {

            mutableImportState.value =
                ImportState.Working


            val captured =
                container
                    .captureAdapter(method)
                    .acquire(uri)


            mutableImportState.value =
                captured.fold(

                    onSuccess = {

                        ImportState.Complete(

                            container
                                .callRepository
                                .add(it)
                        )
                    },

                    onFailure = {

                        ImportState.Failed(

                            it.message
                                ?: "The recording could not be imported."
                        )
                    },
                )
        }
    }


    // =================================================================
    // CLEAR IMPORT RESULT
    // =================================================================

    fun consumeImportResult() {

        if (
            mutableImportState.value !=
            ImportState.Working
        ) {
            mutableImportState.value =
                ImportState.Idle
        }
    }


    // =================================================================
    // COMPLETE VOICESHIELD ANALYSIS
    //
    // Recording
    //     ↓
    // AudioToWavConverter
    //     ↓
    // On-device Whisper
    //     ↓
    // Offline ScamAnalyzer
    //     ↓
    // Optional Gemma analysis
    //     ↓
    // Hybrid LOW / MEDIUM / HIGH result
    //     ↓
    // Saved report
    // =================================================================

    fun analyzeCallOnDevice(
        call: CallRecord,
    ) {

        // Prevent simultaneous analysis
        // of the same recording.

        if (
            call.analysisStatus ==
            AnalysisStatus.PROCESSING
        ) {
            return
        }


        viewModelScope.launch {
            container.analysisMutex.withLock {

            // =========================================================
            // STEP 1: MARK AS PROCESSING
            // =========================================================

            container
                .callRepository
                .updateAnalysis(

                    callId =
                        call.id,

                    status =
                        AnalysisStatus.PROCESSING,

                    riskLevel =
                        call.riskLevel,

                    transcript =
                        call.transcript,

                    scamScore =
                        call.scamScore,

                    reasonSummary =
                        call.reasonSummary,

                    recommendedAction =
                        call.recommendedAction,

                    evidence =
                        call.evidence,

                    analysisModel =
                        call.analysisModel,

                    analysisProcessingMs =
                        call.analysisProcessingMs,

                    errorMessage =
                        null,
                )


            var temporaryWav: File? =
                null


            try {

                // =====================================================
                // STEP 2: FIND SAVED RECORDING
                // =====================================================

                val sourceAudio =
                    File(
                        call.localPath
                    )


                require(
                    sourceAudio.exists()
                ) {
                    "The saved call recording could not be found."
                }


                // =====================================================
                // STEP 3: CONVERT AUDIO TO WAV
                // =====================================================

                temporaryWav =
                    container
                        .audioToWavConverter
                        .convert(

                            inputFile =
                                sourceAudio,

                            cacheDirectory =
                                container
                                    .analysisCacheDirectory,
                        )


                // =====================================================
                // STEP 4: ON-DEVICE WHISPER
                // =====================================================

                val transcription =
                    container
                        .onDeviceTranscriber
                        .transcribe(
                            temporaryWav
                        )


                require(
                    transcription
                        .transcript
                        .isNotBlank()
                ) {
                    "Whisper did not detect any speech in this recording."
                }


                // =====================================================
                // STEP 5: OFFLINE RULE ANALYSIS
                // =====================================================

                val scamResult =
                    container
                        .scamAnalyzer
                        .analyze(

                            callId =
                                call.id,

                            transcription =
                                transcription,
                        )


                // =====================================================
                // STEP 6: OPTIONAL GEMMA ANALYSIS
                //
                // A failed local model leaves a clearly labeled rules-only result.
                // =====================================================

                val gemmaAttempt =
                    container
                        .gemmaApiClient
                        .analyze(
                            transcription.transcript
                        )

                val gemmaResult = gemmaAttempt.getOrNull()
                val gemmaStatus = if (gemmaResult != null) {
                    "Gemma ran on this phone. "
                } else {
                    "Rules only. Gemma did not run successfully: ${gemmaAttempt.exceptionOrNull()?.message ?: "unknown error"} "
                }


                // =====================================================
                // STEP 7: COMBINE RULES AND GEMMA
                //
                // Safety-first policy:
                // use the highest score from either analyzer, while requiring
                // stronger support before a model-only medium result can raise
                // a clean rules result. This prevents ordinary conversations
                // from becoming suspicious because of a Gemma false positive.
                // =====================================================

                val gemmaCanRaiseRisk =
                    gemmaResult != null &&
                        (
                            gemmaResult.scamScore >= 0.75 ||
                                scamResult.scamScore >= 0.35
                            )

                val finalScore =
                    if (gemmaCanRaiseRisk) {
                        maxOf(
                            scamResult.scamScore,
                            gemmaResult?.scamScore ?: 0.0,
                        )
                    } else {
                        scamResult.scamScore
                    }


                val finalRiskLevel =
                    when {

                        finalScore >= 0.75 ->
                            RiskLevel.HIGH

                        finalScore >= 0.35 ->
                            RiskLevel.MEDIUM

                        else ->
                            RiskLevel.LOW
                    }


                val finalReasonSummary =
                    when {

                        gemmaResult == null || !gemmaCanRaiseRisk ->

                            scamResult.reasonSummary


                        scamResult.riskLevel ==
                            RiskLevel.HIGH &&
                            gemmaResult.riskLevel ==
                            RiskLevel.HIGH ->

                            "Both the rule-based analyzer and Gemma " +
                                "detected strong scam indicators."


                        gemmaResult.scamScore >
                            scamResult.scamScore &&
                            gemmaResult.reasons.isNotEmpty() ->

                            gemmaResult
                                .reasons
                                .joinToString(
                                    separator = " "
                                )


                        else ->

                            scamResult.reasonSummary
                    }


                val finalRecommendedAction =
                    if (
                        finalRiskLevel !=
                        RiskLevel.LOW
                    ) {

                        gemmaResult
                            ?.recommendedAction
                            ?.takeIf {
                                it.isNotBlank()
                            }
                            ?: scamResult
                                .recommendedAction
                                .name

                    } else {

                        scamResult
                            .recommendedAction
                            .name
                    }


                val finalModel =
                    if (
                        gemmaResult != null
                    ) {
                        "voiceshield-hybrid-ondevice-v1.0"
                    } else {
                        scamResult.model
                    }


                val finalProcessingMs =
                    scamResult.processingMs +
                        (
                            gemmaResult
                                ?.processingMs
                                ?: 0L
                        )


                // =====================================================
                // STEP 8: SAVE TIMESTAMPED RULE EVIDENCE
                // =====================================================

                val savedEvidence =
                    scamResult
                        .evidence
                        .map { item ->

                            AnalysisEvidence(

                                startSec =
                                    item.startSec,

                                endSec =
                                    item.endSec,

                                indicator =
                                    item.indicator,

                                transcriptQuote =
                                    item.transcriptQuote,

                                confidence =
                                    item.confidence,
                            )
                        }


                // =====================================================
                // STEP 9: SAVE FINAL HYBRID RESULT
                // =====================================================

                container
                    .callRepository
                    .updateAnalysis(

                        callId =
                            call.id,

                        status =
                            AnalysisStatus.COMPLETE,

                        riskLevel =
                            finalRiskLevel,

                        transcript =
                            transcription.transcript,

                        scamScore =
                            finalScore,

                        reasonSummary =
                            gemmaStatus + finalReasonSummary,

                        recommendedAction =
                            finalRecommendedAction,

                        evidence =
                            savedEvidence,

                        analysisModel =
                            finalModel,

                        analysisProcessingMs =
                            finalProcessingMs,

                        errorMessage =
                            null,
                    )


            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (
                error: Exception
            ) {

                // =====================================================
                // FAILURE
                //
                // Preserve a previous successful result.
                // =====================================================

                container
                    .callRepository
                    .updateAnalysis(

                        callId =
                            call.id,

                        status =
                            AnalysisStatus.FAILED,

                        riskLevel =
                            call.riskLevel,

                        transcript =
                            call.transcript,

                        scamScore =
                            call.scamScore,

                        reasonSummary =
                            call.reasonSummary,

                        recommendedAction =
                            call.recommendedAction,

                        evidence =
                            call.evidence,

                        analysisModel =
                            call.analysisModel,

                        analysisProcessingMs =
                            call.analysisProcessingMs,

                        errorMessage =
                            error.message
                                ?: "VoiceShield analysis failed.",
                    )


            } finally {

                // Delete only the temporary WAV.
                // Keep the original call recording.

                temporaryWav
                    ?.delete()
            }
            } // analysisMutex
        }
    }


    // =================================================================
    // AUDIO PLAYBACK
    // =================================================================

    fun togglePlayback(
        call: CallRecord,
    ) {

        playbackController
            .toggle(call)
    }


    fun stopPlayback() {

        playbackController
            .stop()
    }


    // =================================================================
    // PERSON NAME
    // =================================================================

    fun updatePersonName(

        callId: String,

        personName: String,

    ) {

        viewModelScope.launch {

            container
                .callRepository
                .updatePersonName(

                    callId =
                        callId,

                    personName =
                        personName,
                )
        }
    }


    // =================================================================
    // CLEANUP
    // =================================================================

    override fun onCleared() {

        playbackController
            .release()

        super.onCleared()
    }


    // =================================================================
    // FACTORY
    // =================================================================

    class Factory(

        private val container:
            AppContainer,

    ) : ViewModelProvider.Factory {


        @Suppress(
            "UNCHECKED_CAST"
        )

        override fun <
            T : ViewModel
        > create(

            modelClass:
                Class<T>,

        ): T {

            require(

                modelClass
                    .isAssignableFrom(
                        MainViewModel::class.java
                    )

            ) {
                "Unknown ViewModel class: ${modelClass.name}"
            }


            return MainViewModel(

                container =
                    container

            ) as T
        }
    }
}
