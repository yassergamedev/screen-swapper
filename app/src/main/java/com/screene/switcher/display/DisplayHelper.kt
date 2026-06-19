package com.screene.switcher.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display

data class DualDisplays(
    val topDisplayId: Int,
    val bottomDisplayId: Int,
)

object DisplayHelper {

    /**
     * Finds the top and bottom built-in displays on dual-screen devices like the AYN Thor.
     * The default display is treated as top; the other built-in display with the largest
     * vertical offset (or non-default id) is treated as bottom.
     */
    fun getDualDisplays(context: Context): DualDisplays? {
        val displayManager = context.getSystemService(DisplayManager::class.java) ?: return null
        val displays = displayManager.displays
            .filter { it.state != Display.STATE_OFF && it.displayId != Display.INVALID_DISPLAY }

        if (displays.size < 2) return null

        val topId = Display.DEFAULT_DISPLAY
        val others = displays.filter { it.displayId != topId }
        if (others.isEmpty()) return null

        val bottom = others.maxByOrNull { display ->
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            display.getRealMetrics(metrics)
            metrics.heightPixels * 1000 + display.displayId
        } ?: return null

        return DualDisplays(topDisplayId = topId, bottomDisplayId = bottom.displayId)
    }

    fun describeDisplays(context: Context): String {
        val dual = getDualDisplays(context) ?: return context.getString(
            com.screene.switcher.R.string.displays_not_found,
        )
        return context.getString(
            com.screene.switcher.R.string.displays_found,
            dual.topDisplayId,
            dual.bottomDisplayId,
        )
    }
}
