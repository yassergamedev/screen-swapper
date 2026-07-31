package com.screene.switcher.input

import android.view.KeyEvent

object ThorButtons {

    data class ButtonDef(
        val keyCode: Int,
        val label: String,
    )

    val ALL: List<ButtonDef> = listOf(
        ButtonDef(KeyEvent.KEYCODE_BUTTON_START, "Start"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_SELECT, "Select"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_MODE, "Mode"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_L1, "L1"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_R1, "R1"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_L2, "L2"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_R2, "R2"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_THUMBL, "L3"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_THUMBR, "R3"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_A, "A"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_B, "B"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_X, "X"),
        ButtonDef(KeyEvent.KEYCODE_BUTTON_Y, "Y"),
        ButtonDef(KeyEvent.KEYCODE_HOME, "Home"),
        ButtonDef(KeyEvent.KEYCODE_BACK, "Back"),
    )

    private val labelByCode = ALL.associate { it.keyCode to it.label }

    fun labelFor(keyCode: Int): String = labelByCode[keyCode] ?: "Key $keyCode"

    fun formatCombo(keyCodes: Set<Int>): String {
        return keyCodes
            .sorted()
            .joinToString(" + ") { labelFor(it) }
    }

    val defaultCombo: Set<Int> = setOf(
        KeyEvent.KEYCODE_BUTTON_START,
        KeyEvent.KEYCODE_BUTTON_SELECT,
    )

    val defaultRotateCombo: Set<Int> = setOf(
        KeyEvent.KEYCODE_BUTTON_L1,
        KeyEvent.KEYCODE_BUTTON_R1,
    )
}
