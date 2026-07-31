package com.screene.switcher.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.screene.switcher.R
import com.screene.switcher.input.ButtonComboAccessibilityService
import com.screene.switcher.input.ComboPreferences
import com.screene.switcher.input.ThorButtons

class ComboManageActivity : AppCompatActivity() {

    private lateinit var comboList: LinearLayout
    private lateinit var rotateComboList: LinearLayout
    private lateinit var buttonPicker: LinearLayout
    private lateinit var rotateButtonPicker: LinearLayout
    private lateinit var switchEnabled: SwitchMaterial
    private val selectedKeys = mutableSetOf<Int>()
    private val selectedRotateKeys = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_combo_manage)

        comboList = findViewById(R.id.comboList)
        rotateComboList = findViewById(R.id.rotateComboList)
        buttonPicker = findViewById(R.id.buttonPicker)
        rotateButtonPicker = findViewById(R.id.rotateButtonPicker)
        switchEnabled = findViewById(R.id.switchShortcutsEnabled)

        switchEnabled.isChecked = ComboPreferences.isShortcutsEnabled(this)
        switchEnabled.setOnCheckedChangeListener { _, checked ->
            ComboPreferences.setShortcutsEnabled(this, checked)
            ButtonComboAccessibilityService.invalidateCache()
        }

        findViewById<MaterialButton>(R.id.btnAddCombo).setOnClickListener { addSelectedCombo() }
        findViewById<MaterialButton>(R.id.btnAddRotateCombo).setOnClickListener { addSelectedRotateCombo() }
        findViewById<MaterialButton>(R.id.btnEnableAccessibility).setOnClickListener {
            ButtonComboAccessibilityService.openSettings(this)
        }

        buildButtonPicker(buttonPicker, selectedKeys)
        buildButtonPicker(rotateButtonPicker, selectedRotateKeys)
        refreshComboList()
        refreshRotateComboList()
    }

    override fun onResume() {
        super.onResume()
        refreshComboList()
        refreshRotateComboList()
        updateAccessibilityStatus()
    }

    private fun buildButtonPicker(container: LinearLayout, selected: MutableSet<Int>) {
        container.removeAllViews()
        ThorButtons.ALL.forEach { button ->
            val checkBox = CheckBox(this).apply {
                text = button.label
                setTextColor(getColor(R.color.on_surface))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(button.keyCode) else selected.remove(button.keyCode)
                }
            }
            container.addView(checkBox)
        }
    }

    private fun addSelectedCombo() {
        if (selectedKeys.size < 2) {
            Toast.makeText(this, R.string.combo_need_two_buttons, Toast.LENGTH_SHORT).show()
            return
        }
        ComboPreferences.addCombo(this, selectedKeys.toSet())
        ButtonComboAccessibilityService.invalidateCache()
        clearPicker(buttonPicker, selectedKeys)
        refreshComboList()
        Toast.makeText(this, R.string.combo_added, Toast.LENGTH_SHORT).show()
    }

    private fun addSelectedRotateCombo() {
        if (selectedRotateKeys.size < 2) {
            Toast.makeText(this, R.string.combo_need_two_buttons, Toast.LENGTH_SHORT).show()
            return
        }
        ComboPreferences.addRotateCombo(this, selectedRotateKeys.toSet())
        ButtonComboAccessibilityService.invalidateCache()
        clearPicker(rotateButtonPicker, selectedRotateKeys)
        refreshRotateComboList()
        Toast.makeText(this, R.string.combo_added, Toast.LENGTH_SHORT).show()
    }

    private fun clearPicker(container: LinearLayout, selected: MutableSet<Int>) {
        selected.clear()
        for (i in 0 until container.childCount) {
            (container.getChildAt(i) as? CheckBox)?.isChecked = false
        }
    }

    private fun refreshComboList() {
        comboList.removeAllViews()
        ComboPreferences.getCombos(this).forEachIndexed { index, combo ->
            comboList.addView(buildComboRow(combo) {
                ComboPreferences.removeComboAt(this, index)
                ButtonComboAccessibilityService.invalidateCache()
                refreshComboList()
            })
        }
    }

    private fun refreshRotateComboList() {
        rotateComboList.removeAllViews()
        ComboPreferences.getRotateCombos(this).forEachIndexed { index, combo ->
            rotateComboList.addView(buildComboRow(combo) {
                ComboPreferences.removeRotateComboAt(this, index)
                ButtonComboAccessibilityService.invalidateCache()
                refreshRotateComboList()
            })
        }
    }

    private fun buildComboRow(combo: Set<Int>, onDelete: () -> Unit): android.view.View {
        val row = LayoutInflater.from(this).inflate(R.layout.item_combo, null, false)
        row.findViewById<TextView>(R.id.comboLabel).text = ThorButtons.formatCombo(combo)
        row.findViewById<MaterialButton>(R.id.btnDeleteCombo).setOnClickListener { onDelete() }
        return row
    }

    private fun updateAccessibilityStatus() {
        val status = findViewById<TextView>(R.id.statusAccessibility)
        status.text = if (ButtonComboAccessibilityService.isEnabled(this)) {
            getString(R.string.accessibility_enabled)
        } else {
            getString(R.string.accessibility_disabled)
        }
    }
}
