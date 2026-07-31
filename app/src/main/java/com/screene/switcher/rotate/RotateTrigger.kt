package com.screene.switcher.rotate

import android.content.Context
import android.os.SystemClock
import com.screene.switcher.service.SwapActionService

object RotateTrigger {

    private const val DEBOUNCE_MS = 1500L

    @Volatile
    private var lastTriggerMs = 0L

    fun triggerRotate(context: Context): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerMs < DEBOUNCE_MS) {
            return false
        }
        lastTriggerMs = now
        SwapActionService.startRotate(context.applicationContext)
        return true
    }
}
