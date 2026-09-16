package com.voiceshield.mobile

import android.app.Application

class VoiceShieldApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
