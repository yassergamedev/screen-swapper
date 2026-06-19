package com.screene.switcher

import android.app.Application
import com.screene.switcher.shizuku.ShizukuServiceManager
import rikka.shizuku.Shizuku

class ScreenSwitcherApp : Application() {

    override fun onCreate() {
        super.onCreate()
        if (Shizuku.isPreV11()) return
        Shizuku.addBinderReceivedListenerSticky { }
        Shizuku.addBinderDeadListener { ShizukuServiceManager.onShizukuDied() }
    }
}
