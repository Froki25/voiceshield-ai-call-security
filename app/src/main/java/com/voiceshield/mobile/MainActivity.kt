package com.voiceshield.mobile

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.voiceshield.mobile.data.CaptureMethod
import com.voiceshield.mobile.ui.MainViewModel
import com.voiceshield.mobile.ui.VoiceShieldApp

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(
            (application as VoiceShieldApplication).container
        )
    }

    private lateinit var recordingFinder: SamsungRecordingFinder

    // =============================================================
    // AUDIO PERMISSION
    // =============================================================

    private val audioPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                findNewestSamsungRecording()
            } else {
                Toast.makeText(
                    this,
                    "VoiceShield needs audio access to find call recordings.",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }

    // =============================================================
    // APP START
    // =============================================================

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        recordingFinder =
            SamsungRecordingFinder(this)

        setContent {
            VoiceShieldApp(
                viewModel = viewModel
            )
        }

        handleSharedAudio(intent)

        requestAudioPermissionIfNeeded()
    }

    // =============================================================
    // NEW INTENT
    // =============================================================

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)

        setIntent(intent)

        handleSharedAudio(intent)
    }

    // =============================================================
    // WHEN APP RETURNS TO FOREGROUND
    // =============================================================

    override fun onResume() {
        super.onResume()

        if (
            ::recordingFinder.isInitialized &&
            hasAudioPermission()
        ) {
            findNewestSamsungRecording()
        }
    }

    // =============================================================
    // FIND + AUTO IMPORT NEWEST SAMSUNG RECORDING
    // =============================================================

    private fun findNewestSamsungRecording() {

        val recording =
            recordingFinder.findNewestCallRecording()

        if (recording == null) {

            Toast.makeText(
                this,
                "No Samsung call recording found.",
                Toast.LENGTH_SHORT,
            ).show()

            return
        }

        val preferences =
            getSharedPreferences(
                "voiceshield_auto_import",
                MODE_PRIVATE,
            )

        val recordingKey =
            "${recording.uri}_${recording.dateAddedSeconds}"

        val lastImportedKey =
            preferences.getString(
                "last_imported_recording",
                null,
            )

        // Prevent importing the same call twice.
        if (recordingKey == lastImportedKey) {

            Toast.makeText(
                this,
                "Latest call already imported.",
                Toast.LENGTH_SHORT,
            ).show()

            return
        }

        // Import Samsung recording into VoiceShield.
        viewModel.importAudio(
            recording.uri,
            CaptureMethod.SHARED_FROM_PHONE,
        )

        // Remember which recording was imported.
        preferences
            .edit()
            .putString(
                "last_imported_recording",
                recordingKey,
            )
            .apply()

        Toast.makeText(
            this,
            "VoiceShield imported:\n${recording.displayName}",
            Toast.LENGTH_LONG,
        ).show()
    }

    // =============================================================
    // REQUEST AUDIO PERMISSION
    // =============================================================

    private fun requestAudioPermissionIfNeeded() {

        if (hasAudioPermission()) {

            findNewestSamsungRecording()

            return
        }

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            audioPermissionLauncher.launch(
                Manifest.permission.READ_MEDIA_AUDIO
            )
        }
    }

    // =============================================================
    // CHECK AUDIO PERMISSION
    // =============================================================

    private fun hasAudioPermission(): Boolean {

        return if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED

        } else {

            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE,
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // =============================================================
    // EXISTING SHARE IMPORT
    // =============================================================

    private fun handleSharedAudio(intent: Intent?) {

        if (
            intent?.action != Intent.ACTION_SEND ||
            intent.type?.startsWith("audio/") != true
        ) {
            return
        }

        val uri =
            intent.sharedStreamUri()
                ?: return

        viewModel.importAudio(
            uri,
            CaptureMethod.SHARED_FROM_PHONE,
        )
    }

    // =============================================================
    // SHARED AUDIO URI
    // =============================================================

    @Suppress("DEPRECATION")
    private fun Intent.sharedStreamUri(): Uri? =

        if (
            Build.VERSION.SDK_INT >=
            Build.VERSION_CODES.TIRAMISU
        ) {

            getParcelableExtra(
                Intent.EXTRA_STREAM,
                Uri::class.java,
            )

        } else {

            getParcelableExtra(
                Intent.EXTRA_STREAM
            )
        }
}