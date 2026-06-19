package com.screene.switcher.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.screene.switcher.R
import com.screene.switcher.display.DisplayHelper
import com.screene.switcher.input.ButtonComboAccessibilityService
import com.screene.switcher.input.ComboPreferences
import com.screene.switcher.input.ThorButtons
import com.screene.switcher.shizuku.ShizukuServiceManager
import com.screene.switcher.swap.SwapResult
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var statusShizuku: TextView
    private lateinit var statusDisplays: TextView
    private lateinit var statusTile: TextView
    private lateinit var btnShizukuPermission: MaterialButton
    private lateinit var btnOpenShizuku: MaterialButton
    private lateinit var btnBattery: MaterialButton
    private lateinit var btnTestSwap: MaterialButton
    private lateinit var statusButtons: TextView
    private lateinit var btnManageCombos: MaterialButton
    private lateinit var btnEnableAccessibility: MaterialButton

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { _, grantResult ->
            refreshStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusShizuku = findViewById(R.id.statusShizuku)
        statusDisplays = findViewById(R.id.statusDisplays)
        statusTile = findViewById(R.id.statusTile)
        btnShizukuPermission = findViewById(R.id.btnShizukuPermission)
        btnOpenShizuku = findViewById(R.id.btnOpenShizuku)
        btnBattery = findViewById(R.id.btnBattery)
        btnTestSwap = findViewById(R.id.btnTestSwap)
        statusButtons = findViewById(R.id.statusButtons)
        btnManageCombos = findViewById(R.id.btnManageCombos)
        btnEnableAccessibility = findViewById(R.id.btnEnableAccessibility)

        btnShizukuPermission.setOnClickListener {
            ShizukuServiceManager.requestShizukuPermission(REQUEST_SHIZUKU)
        }
        btnOpenShizuku.setOnClickListener { openShizuku() }
        btnBattery.setOnClickListener { requestBatteryExemption() }
        btnTestSwap.setOnClickListener { testSwap() }
        btnManageCombos.setOnClickListener {
            startActivity(Intent(this, ComboManageActivity::class.java))
        }
        btnEnableAccessibility.setOnClickListener {
            ButtonComboAccessibilityService.openSettings(this)
        }

        Shizuku.addBinderReceivedListenerSticky { refreshStatus() }
        Shizuku.addBinderDeadListener { refreshStatus() }
        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun refreshStatus() {
        val shizukuRunning = ShizukuServiceManager.isShizukuRunning()
        val shizukuGranted = ShizukuServiceManager.hasShizukuPermission()

        statusShizuku.text = when {
            !shizukuRunning -> getString(R.string.setup_shizuku_stopped)
            shizukuGranted -> getString(R.string.setup_shizuku_ready)
            else -> getString(R.string.setup_shizuku_needs_permission)
        }

        statusDisplays.text = DisplayHelper.describeDisplays(this)

        statusTile.text = getString(R.string.setup_tile_hint)

        val combos = ComboPreferences.getCombos(this)
        val comboText = combos.joinToString("\n") { "• ${ThorButtons.formatCombo(it)}" }
        statusButtons.text = if (ButtonComboAccessibilityService.isEnabled(this)) {
            getString(R.string.setup_buttons_ready, comboText)
        } else {
            getString(R.string.setup_buttons_need_accessibility, comboText)
        }

        btnShizukuPermission.visibility =
            if (shizukuRunning && !shizukuGranted) View.VISIBLE else View.GONE
        btnOpenShizuku.visibility = if (!shizukuRunning) View.VISIBLE else View.GONE
        btnTestSwap.isEnabled = shizukuRunning && shizukuGranted
    }

    private fun openShizuku() {
        val intent = packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
        startActivity(intent)
    }

    private fun requestBatteryExemption() {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:$packageName")
        }
        startActivity(intent)
    }

    private fun testSwap() {
        ShizukuServiceManager.swapDisplays(this) { result ->
            runOnUiThread {
                val detail = SwapResult.lastErrorDetail
                val message = if (detail.isNullOrBlank()) {
                    getString(result.messageRes)
                } else {
                    getString(result.messageRes) + ": " + detail
                }
                android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        private const val REQUEST_SHIZUKU = 1001
        private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    }
}
