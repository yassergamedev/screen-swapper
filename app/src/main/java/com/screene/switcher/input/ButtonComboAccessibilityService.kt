package com.screene.switcher.input

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.screene.switcher.rotate.RotateTrigger
import com.screene.switcher.swap.SwapTrigger

class ButtonComboAccessibilityService : AccessibilityService() {

    private val pressedKeys = mutableSetOf<Int>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        invalidateCache()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Key events only.
    }

    override fun onInterrupt() {
        pressedKeys.clear()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!isShortcutsEnabled()) {
            return super.onKeyEvent(event)
        }

        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                pressedKeys.add(event.keyCode)
                if (matchesAnyCombo(pressedKeys, getRotateCombos())) {
                    RotateTrigger.triggerRotate(this)
                    return true
                }
                if (matchesAnyCombo(pressedKeys, getCombos())) {
                    SwapTrigger.triggerSwap(this)
                    return true
                }
            }
            KeyEvent.ACTION_UP -> {
                pressedKeys.remove(event.keyCode)
            }
        }
        return super.onKeyEvent(event)
    }

    private fun isShortcutsEnabled(): Boolean {
        return cachedShortcutsEnabled ?: ComboPreferences.isShortcutsEnabled(this).also {
            cachedShortcutsEnabled = it
        }
    }

    private fun getCombos(): List<Set<Int>> {
        return cachedCombos ?: ComboPreferences.getCombos(this).also {
            cachedCombos = it
        }
    }

    private fun getRotateCombos(): List<Set<Int>> {
        return cachedRotateCombos ?: ComboPreferences.getRotateCombos(this).also {
            cachedRotateCombos = it
        }
    }

    private fun matchesAnyCombo(currentlyPressed: Set<Int>, combos: List<Set<Int>>): Boolean {
        return combos.any { combo -> combo.all { it in currentlyPressed } }
    }

    companion object {
        @Volatile
        private var cachedCombos: List<Set<Int>>? = null

        @Volatile
        private var cachedRotateCombos: List<Set<Int>>? = null

        @Volatile
        private var cachedShortcutsEnabled: Boolean? = null

        fun invalidateCache() {
            cachedCombos = null
            cachedRotateCombos = null
            cachedShortcutsEnabled = null
        }

        fun isEnabled(context: android.content.Context): Boolean {
            val enabled = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val expected = "${context.packageName}/${ButtonComboAccessibilityService::class.java.name}"
            return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
        }

        fun openSettings(context: android.content.Context) {
            context.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS,
                ).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }
    }
}
