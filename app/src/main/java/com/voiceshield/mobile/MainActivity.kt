package com.voiceshield.mobile

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.voiceshield.mobile.data.CaptureMethod
import com.voiceshield.mobile.ui.MainViewModel
import com.voiceshield.mobile.ui.VoiceShieldApp
import com.voiceshield.mobile.ui.theme.VoiceShieldTheme
import androidx.activity.compose.setContent

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as VoiceShieldApplication).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VoiceShieldTheme {
                VoiceShieldApp(viewModel = viewModel)
            }
        }
        handleSharedAudio(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSharedAudio(intent)
    }

    private fun handleSharedAudio(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND || intent.type?.startsWith("audio/") != true) return
        val uri = intent.sharedStreamUri() ?: return
        viewModel.importAudio(uri, CaptureMethod.SHARED_FROM_PHONE)
    }

    @Suppress("DEPRECATION")
    private fun Intent.sharedStreamUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
    } else {
        getParcelableExtra(Intent.EXTRA_STREAM)
    }
}
