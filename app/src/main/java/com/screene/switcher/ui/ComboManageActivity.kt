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
    private lateinit var buttonPicker: LinearLayout
    private lateinit var switchEnabled: SwitchMaterial
    private val selectedKeys = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_combo_manage)

        comboList = findViewById(R.id.comboList)
        buttonPicker = findViewById(R.id.buttonPicker)
        switchEnabled = findViewById(R.id.switchShortcutsEnabled)

        switchEnabled.isChecked = ComboPreferences.isShortcutsEnabled(this)
        switchEnabled.setOnCheckedChangeListener { _, checked ->
            ComboPreferences.setShortcutsEnabled(this, checked)
            ButtonComboAccessibilityService.invalidateCache()
        }

        findViewById<MaterialButton>(R.id.btnAddCombo).setOnClickListener { addSelectedCombo() }
        findViewById<MaterialButton>(R.id.btnEnableAccessibility).setOnClickListener {
            ButtonComboAccessibilityService.openSettings(this)
        }

        buildButtonPicker()
        refreshComboList()
    }

    override fun onResume() {
        super.onResume()
        refreshComboList()
        updateAccessibilityStatus()
    }

    private fun buildButtonPicker() {
        buttonPicker.removeAllViews()
        ThorButtons.ALL.forEach { button ->
            val checkBox = CheckBox(this).apply {
                text = button.label
                setTextColor(getColor(R.color.on_surface))
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedKeys.add(button.keyCode) else selectedKeys.remove(button.keyCode)
                }
            }
            buttonPicker.addView(checkBox)
        }
    }

    private fun addSelectedCombo() {
        if (selectedKeys.size < 2) {
            Toast.makeText(this, R.string.combo_need_two_buttons, Toast.LENGTH_SHORT).show()
            return
        }
        ComboPreferences.addCombo(this, selectedKeys.toSet())
        ButtonComboAccessibilityService.invalidateCache()
        selectedKeys.clear()
        for (i in 0 until buttonPicker.childCount) {
            (buttonPicker.getChildAt(i) as? CheckBox)?.isChecked = false
        }
        refreshComboList()
        Toast.makeText(this, R.string.combo_added, Toast.LENGTH_SHORT).show()
    }

    private fun refreshComboList() {
        comboList.removeAllViews()
        val combos = ComboPreferences.getCombos(this)
        combos.forEachIndexed { index, combo ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_combo, comboList, false)
            row.findViewById<TextView>(R.id.comboLabel).text = ThorButtons.formatCombo(combo)
            row.findViewById<MaterialButton>(R.id.btnDeleteCombo).setOnClickListener {
                ComboPreferences.removeComboAt(this, index)
                ButtonComboAccessibilityService.invalidateCache()
                refreshComboList()
            }
            comboList.addView(row)
        }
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
