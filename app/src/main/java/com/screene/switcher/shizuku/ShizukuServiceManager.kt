package com.screene.switcher.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.screene.switcher.BuildConfig
import com.screene.switcher.IScreenSwitcherUserService
import com.screene.switcher.display.DisplayHelper
import com.screene.switcher.input.ComboPreferences
import com.screene.switcher.rotate.RotateResult
import com.screene.switcher.swap.SwapResult
import rikka.shizuku.Shizuku

object ShizukuServiceManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var userService: IScreenSwitcherUserService? = null

    @Volatile
    private var binding = false

    private val serviceArgs = Shizuku.UserServiceArgs(
        ComponentName(
            BuildConfig.APPLICATION_ID,
            ScreenSwitcherUserService::class.java.name,
        ),
    )
        .daemon(false)
        .processNameSuffix("userservice")
        .debuggable(BuildConfig.DEBUG)
        .version(2)
        .tag("ScreenSwitcherUserService")

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            binding = false
            userService = IScreenSwitcherUserService.Stub.asInterface(binder)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            binding = false
            userService = null
        }
    }

    fun isShizukuRunning(): Boolean = Shizuku.pingBinder()

    fun hasShizukuPermission(): Boolean {
        if (!isShizukuRunning()) return false
        return Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }

    fun requestShizukuPermission(requestCode: Int) {
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            Shizuku.requestPermission(requestCode)
        }
    }

    fun onShizukuDied() {
        userService = null
        binding = false
    }

    fun bind(onResult: (Boolean) -> Unit) {
        if (userService != null) {
            onResult(true)
            return
        }
        if (!isShizukuRunning()) {
            onResult(false)
            return
        }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            onResult(false)
            return
        }
        if (binding) {
            waitForBind(onResult, attempt = 0)
            return
        }
        binding = true
        try {
            Shizuku.bindUserService(serviceArgs, connection)
            waitForBind(onResult, attempt = 0)
        } catch (_: Throwable) {
            binding = false
            onResult(false)
        }
    }

    private fun waitForBind(onResult: (Boolean) -> Unit, attempt: Int) {
        if (userService != null) {
            binding = false
            onResult(true)
            return
        }
        if (attempt >= 30) {
            binding = false
            onResult(false)
            return
        }
        mainHandler.postDelayed({ waitForBind(onResult, attempt + 1) }, 100)
    }

    fun unbind() {
        if (userService != null) {
            try {
                userService?.destroy()
            } catch (_: Throwable) {
                // ignore
            }
        }
        try {
            Shizuku.unbindUserService(serviceArgs, connection, true)
        } catch (_: Throwable) {
            // ignore
        }
        userService = null
        binding = false
    }

    fun swapDisplays(context: Context, onResult: (SwapResult) -> Unit) {
        val dual = DisplayHelper.getDualDisplays(context)
        if (dual == null) {
            onResult(SwapResult.NO_DUAL_DISPLAYS)
            return
        }
        if (!isShizukuRunning()) {
            onResult(SwapResult.SHIZUKU_NOT_READY)
            return
        }
        if (!hasShizukuPermission()) {
            onResult(SwapResult.SHIZUKU_DENIED)
            return
        }

        bind { bound ->
            if (!bound) {
                onResult(SwapResult.SHIZUKU_NOT_READY)
                return@bind
            }
            val service = userService
            if (service == null) {
                onResult(SwapResult.SHIZUKU_NOT_READY)
                return@bind
            }
            try {
                val code = service.swapDisplays(dual.topDisplayId, dual.bottomDisplayId)
                val detail = service.lastError
                SwapResult.lastErrorDetail = detail.takeIf { it.isNotBlank() }
                onResult(SwapResult.fromServiceCode(code, detail))
            } catch (t: Throwable) {
                SwapResult.lastErrorDetail = t.message
                onResult(SwapResult.ERROR)
            }
        }
    }

    fun toggleTopDisplayRotation(context: Context, onResult: (RotateResult) -> Unit) {
        val candidates = DisplayHelper.getRotationTargetDisplays(context)
        if (candidates.isEmpty()) {
            onResult(RotateResult.NO_DISPLAY)
            return
        }
        if (!isShizukuRunning()) {
            onResult(RotateResult.SHIZUKU_NOT_READY)
            return
        }
        if (!hasShizukuPermission()) {
            onResult(RotateResult.SHIZUKU_DENIED)
            return
        }

        val rotationInfo = DisplayHelper.getTopDisplayRotation(context)
        val restore = ComboPreferences.isTopRotated(context)
        val targetRotation = rotationInfo?.alternateRotation ?: android.view.Surface.ROTATION_90

        bind { bound ->
            if (!bound) {
                onResult(RotateResult.SHIZUKU_NOT_READY)
                return@bind
            }
            val service = userService
            if (service == null) {
                onResult(RotateResult.SHIZUKU_NOT_READY)
                return@bind
            }
            try {
                val code = service.toggleTopDisplayRotation(candidates, restore, targetRotation)
                val detail = service.lastError
                RotateResult.lastErrorDetail = detail.takeIf { it.isNotBlank() }
                val result = RotateResult.fromServiceCode(code, restore, detail)
                if (result == RotateResult.SUCCESS || result == RotateResult.RESTORED) {
                    ComboPreferences.setTopRotated(context, !restore)
                }
                onResult(result)
            } catch (t: Throwable) {
                RotateResult.lastErrorDetail = t.message
                onResult(RotateResult.ERROR)
            }
        }
    }
}
