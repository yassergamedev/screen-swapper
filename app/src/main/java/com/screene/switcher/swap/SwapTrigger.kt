package com.screene.switcher.swap

import android.content.Context
import android.os.SystemClock
import com.screene.switcher.service.SwapActionService

object SwapTrigger {

    private const val DEBOUNCE_MS = 1500L

    @Volatile
    private var lastTriggerMs = 0L

    fun triggerSwap(context: Context): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - lastTriggerMs < DEBOUNCE_MS) {
            return false
        }
        lastTriggerMs = now
        SwapActionService.start(context.applicationContext)
        return true
    }
}
