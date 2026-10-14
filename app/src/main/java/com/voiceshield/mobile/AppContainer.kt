package com.voiceshield.mobile

import android.content.Context
import com.voiceshield.mobile.analysis.AudioToWavConverter
import com.voiceshield.mobile.analysis.GemmaApiClient
import com.voiceshield.mobile.analysis.OnDeviceTranscriber
import com.voiceshield.mobile.analysis.ScamAnalyzer
import com.voiceshield.mobile.analysis.SpeakerDiarizer
import com.voiceshield.mobile.analysis.SpeakerTranscriptFormatter
import com.voiceshield.mobile.capture.CaptureAdapter
import com.voiceshield.mobile.capture.ContentUriCaptureAdapter
import com.voiceshield.mobile.data.CallRepository
import com.voiceshield.mobile.data.CaptureMethod
import com.voiceshield.mobile.data.FileCallRepository
import com.voiceshield.mobile.data.ScreeningEventStore
import java.io.File
import kotlinx.coroutines.sync.Mutex


class AppContainer(
    context: Context,
) {

    private val appContext =
        context.applicationContext


    // =================================================================
    // DATA
    // =================================================================

    val callRepository: CallRepository =
        FileCallRepository(
            appContext
        )


    val screeningEventStore =
        ScreeningEventStore(
            appContext
        )


    // =================================================================
    // VOICESHIELD ANALYSIS
    // =================================================================

    val audioToWavConverter =
        AudioToWavConverter()


    val onDeviceTranscriber =
        OnDeviceTranscriber(
            appContext
        )


    val speakerDiarizer =
        SpeakerDiarizer(
            appContext
        )


    val speakerTranscriptFormatter =
        SpeakerTranscriptFormatter()


    val scamAnalyzer =
        ScamAnalyzer()


    // Serialize Whisper and Gemma across calls to bound native memory use.
    val analysisMutex = Mutex()

    // Gemma runs locally. Rules remain available if model loading fails.
    val gemmaApiClient =
        GemmaApiClient(appContext)


    val analysisCacheDirectory =
        File(
            appContext.cacheDir,
            "voiceshield_analysis",
        ).apply {

            mkdirs()
        }


    // =================================================================
    // CAPTURE ADAPTERS
    // =================================================================

    private val documentAdapter =
        ContentUriCaptureAdapter(

            context =
                appContext,

            method =
                CaptureMethod.DOCUMENT_PICKER,
        )


    private val sharedAdapter =
        ContentUriCaptureAdapter(

            context =
                appContext,

            method =
                CaptureMethod.SHARED_FROM_PHONE,
        )


    fun captureAdapter(
        method: CaptureMethod,
    ): CaptureAdapter =

        when (
            method
        ) {

            CaptureMethod.DOCUMENT_PICKER ->

                documentAdapter


            CaptureMethod.SHARED_FROM_PHONE ->

                sharedAdapter


            CaptureMethod.OEM_SUPPORTED,
            CaptureMethod.CONTROLLED_VOIP,
            ->

                error(
                    "Capture route ${method.name} is not enabled."
                )
        }
}