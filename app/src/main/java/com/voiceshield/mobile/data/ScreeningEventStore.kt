package com.voiceshield.mobile.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ScreeningEvent(
    val occurredAtEpochMs: Long,
    val direction: CallDirection,
    val handlePresent: Boolean,
)

class ScreeningEventStore(context: Context) {
    private val preferences = context.getSharedPreferences("screening_spike", Context.MODE_PRIVATE)
    private val mutableLastEvent = MutableStateFlow(read())

    val lastEvent: StateFlow<ScreeningEvent?> = mutableLastEvent.asStateFlow()

    fun record(event: ScreeningEvent) {
        preferences.edit()
            .putLong(KEY_TIME, event.occurredAtEpochMs)
            .putString(KEY_DIRECTION, event.direction.name)
            .putBoolean(KEY_HAS_HANDLE, event.handlePresent)
            .apply()
        mutableLastEvent.value = event
    }

    private fun read(): ScreeningEvent? {
        val time = preferences.getLong(KEY_TIME, 0L)
        if (time == 0L) return null
        val direction = runCatching {
            CallDirection.valueOf(
                preferences.getString(KEY_DIRECTION, CallDirection.UNKNOWN.name)
                    ?: CallDirection.UNKNOWN.name,
            )
        }.getOrDefault(CallDirection.UNKNOWN)
        return ScreeningEvent(
            occurredAtEpochMs = time,
            direction = direction,
            handlePresent = preferences.getBoolean(KEY_HAS_HANDLE, false),
        )
    }

    private companion object {
        const val KEY_TIME = "time"
        const val KEY_DIRECTION = "direction"
        const val KEY_HAS_HANDLE = "has_handle"
    }
}
