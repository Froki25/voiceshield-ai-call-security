package com.voiceshield.mobile.data

import com.voiceshield.mobile.capture.CapturedAudio
import kotlinx.coroutines.flow.StateFlow


interface CallRepository {

    val calls:
        StateFlow<List<CallRecord>>


    suspend fun add(
        capturedAudio: CapturedAudio,
    ): CallRecord


    suspend fun updatePersonName(
        callId: String,
        personName: String,
    ): CallRecord?


    suspend fun updateAnalysis(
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
    ): CallRecord?
}