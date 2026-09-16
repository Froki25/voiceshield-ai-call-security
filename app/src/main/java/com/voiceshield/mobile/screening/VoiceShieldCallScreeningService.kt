package com.voiceshield.mobile.screening

import android.telecom.Call
import android.telecom.CallScreeningService
import com.voiceshield.mobile.VoiceShieldApplication
import com.voiceshield.mobile.data.CallDirection
import com.voiceshield.mobile.data.ScreeningEvent

/**
 * Week 4 metadata spike only. It immediately allows every call and never accesses call audio.
 */
class VoiceShieldCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        respondToCall(
            callDetails,
            CallResponse.Builder()
                .setDisallowCall(false)
                .setRejectCall(false)
                .setSilenceCall(false)
                .setSkipCallLog(false)
                .setSkipNotification(false)
                .build(),
        )

        val direction = when (callDetails.callDirection) {
            Call.Details.DIRECTION_INCOMING -> CallDirection.INCOMING
            Call.Details.DIRECTION_OUTGOING -> CallDirection.OUTGOING
            else -> CallDirection.UNKNOWN
        }
        (application as VoiceShieldApplication).container.screeningEventStore.record(
            ScreeningEvent(
                occurredAtEpochMs = System.currentTimeMillis(),
                direction = direction,
                handlePresent = callDetails.handle != null,
            ),
        )
    }
}
