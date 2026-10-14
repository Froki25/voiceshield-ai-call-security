package com.voiceshield.mobile

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log

class CallStateReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {

        if (
            intent.action !=
            TelephonyManager.ACTION_PHONE_STATE_CHANGED
        ) {
            return
        }

        val state =
            intent.getStringExtra(
                TelephonyManager.EXTRA_STATE
            ) ?: return

        val preferences =
            context.getSharedPreferences(
                "voiceshield_call_state",
                Context.MODE_PRIVATE,
            )

        when (state) {

            TelephonyManager.EXTRA_STATE_RINGING -> {

                Log.d(
                    "VoiceShieldCallState",
                    "Phone is ringing"
                )
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {

                // OFFHOOK means the call was answered / active.

                preferences
                    .edit()
                    .putBoolean(
                        "call_was_active",
                        true
                    )
                    .apply()

                Log.d(
                    "VoiceShieldCallState",
                    "Call is active"
                )
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {

                val callWasActive =
                    preferences.getBoolean(
                        "call_was_active",
                        false
                    )

                if (callWasActive) {

                    preferences
                        .edit()
                        .putBoolean(
                            "call_was_active",
                            false
                        )
                        .putLong(
                            "last_call_ended_at",
                            System.currentTimeMillis()
                        )
                        .apply()

                    Log.d(
                        "VoiceShieldCallState",
                        "CALL ENDED - VoiceShield trigger detected"
                    )
                }
            }
        }
    }
}