package com.screene.switcher.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.Surface

data class DualDisplays(
    val topDisplayId: Int,
    val bottomDisplayId: Int,
)

data class TopDisplayRotation(
    val displayId: Int,
    val naturalRotation: Int,
    val alternateRotation: Int,
    val currentRotation: Int,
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

    /**
     * Display IDs to try for top-screen rotation, largest panel first.
     * Swap keeps using [getDualDisplays]; rotation may need the physical top panel ID.
     */
    fun getRotationTargetDisplays(context: Context): IntArray {
        val displayManager = context.getSystemService(DisplayManager::class.java) ?: return intArrayOf()
        val builtIn = displayManager.displays
            .filter {
                it.type == Display.TYPE_INTERNAL &&
                    it.state != Display.STATE_OFF &&
                    it.displayId != Display.INVALID_DISPLAY
            }
            .sortedByDescending { display ->
                val metrics = DisplayMetrics()
                @Suppress("DEPRECATION")
                display.getRealMetrics(metrics)
                metrics.widthPixels.toLong() * metrics.heightPixels
            }

        val ordered = mutableListOf<Int>()
        getDualDisplays(context)?.topDisplayId?.let { ordered.add(it) }
        builtIn.forEach { display ->
            if (display.displayId !in ordered) {
                ordered.add(display.displayId)
            }
        }
        return ordered.toIntArray()
    }

    fun getTopDisplayRotation(context: Context): TopDisplayRotation? {
        val candidates = getRotationTargetDisplays(context)
        val displayId = candidates.firstOrNull() ?: return null
        val displayManager = context.getSystemService(DisplayManager::class.java) ?: return null
        val display = displayManager.getDisplay(displayId) ?: return null

        val current = display.rotation
        val natural = Surface.ROTATION_0
        val alternate = Surface.ROTATION_90
        return TopDisplayRotation(
            displayId = displayId,
            naturalRotation = natural,
            alternateRotation = alternate,
            currentRotation = current,
        )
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
