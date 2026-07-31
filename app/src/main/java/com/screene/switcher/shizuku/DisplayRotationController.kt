package com.screene.switcher.shizuku

import android.content.res.Configuration
import android.util.Log
import android.view.Surface

object DisplayRotationController {

    private const val TAG = "DisplayRotationCtrl"

    data class ApplyResult(
        val displayId: Int,
        val success: Boolean,
        val detail: String? = null,
    )

    fun apply(
        displayCandidates: IntArray,
        restore: Boolean,
        targetRotation: Int,
    ): ApplyResult {
        for (displayId in displayCandidates) {
            val result = applyToDisplay(displayId, restore, targetRotation)
            if (result.success) {
                return result
            }
            Log.w(TAG, "Rotation failed on display $displayId: ${result.detail}")
        }
        return ApplyResult(
            displayId = displayCandidates.firstOrNull() ?: -1,
            success = false,
            detail = "No display accepted rotation",
        )
    }

    private fun applyToDisplay(
        displayId: Int,
        restore: Boolean,
        targetRotation: Int,
    ): ApplyResult {
        if (restore) {
            return restoreRotation(displayId)
        }
        return forceRotation(displayId, targetRotation)
    }

    private fun forceRotation(displayId: Int, targetRotation: Int): ApplyResult {
        val shellOk = applyShellForce(displayId, targetRotation)
        applyWmsForce(displayId, targetRotation)

        val verified = shellOk || verifyRotation(displayId, targetRotation, frozen = true)
        return if (verified) {
            ApplyResult(displayId, true)
        } else {
            ApplyResult(displayId, false, "Rotation not applied (still not locked to $targetRotation)")
        }
    }

    private fun restoreRotation(displayId: Int): ApplyResult {
        val shellOk = applyShellRestore(displayId)
        applyWmsRestore(displayId)

        return if (shellOk || verifyRotation(displayId, expected = null, frozen = false)) {
            ApplyResult(displayId, true)
        } else {
            ApplyResult(displayId, false, "Could not restore auto-rotation")
        }
    }

    private fun applyShellForce(displayId: Int, targetRotation: Int): Boolean {
        ShellBridge.fixedToUserRotationDisabled(displayId)
        ShellBridge.setIgnoreOrientationRequest(displayId, ignore = true)
        return ShellBridge.userRotationLock(displayId, targetRotation).exitCode == 0
    }

    private fun applyShellRestore(displayId: Int): Boolean {
        ShellBridge.setIgnoreOrientationRequest(displayId, ignore = false)
        return ShellBridge.userRotationFree(displayId).exitCode == 0
    }

    private fun applyWmsForce(displayId: Int, targetRotation: Int) {
        val wm = WindowManagerBridge.getService() ?: return
        try {
            WindowManagerBridge.setFixedToUserRotationDisabled(wm, displayId)
            WindowManagerBridge.setIgnoreOrientationRequest(wm, displayId, ignore = true)
            WindowManagerBridge.freezeDisplayRotation(wm, displayId, targetRotation)
        } catch (t: Throwable) {
            Log.w(TAG, "WMS force rotation failed on $displayId", t)
        }
    }

    private fun applyWmsRestore(displayId: Int) {
        val wm = WindowManagerBridge.getService() ?: return
        try {
            WindowManagerBridge.thawDisplayRotation(wm, displayId)
            WindowManagerBridge.setIgnoreOrientationRequest(wm, displayId, ignore = false)
        } catch (t: Throwable) {
            Log.w(TAG, "WMS restore rotation failed on $displayId", t)
        }
    }

    private fun verifyRotation(displayId: Int, expected: Int?, frozen: Boolean): Boolean {
        ShellBridge.readUserRotation(displayId)?.let { rotation ->
            if (expected != null) {
                return rotation == expected
            }
        }

        val wm = WindowManagerBridge.getService() ?: return expected == null
        val rotation = WindowManagerBridge.getDisplayUserRotation(wm, displayId)
        if (rotation >= 0) {
            return expected == null || rotation == expected
        }

        return false
    }

    fun orientationForRotation(rotation: Int): Int {
        return when (rotation) {
            Surface.ROTATION_90, Surface.ROTATION_270 -> Configuration.ORIENTATION_LANDSCAPE
            else -> Configuration.ORIENTATION_PORTRAIT
        }
    }
}
