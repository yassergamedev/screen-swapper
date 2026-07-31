package com.screene.switcher.shizuku

import android.util.Log

/**
 * Reflection bridge to IWindowManager hidden APIs (available in Shizuku shell process).
 * Method signatures vary by Android version — follows scrcpy's compatibility approach.
 */
object WindowManagerBridge {

    private const val TAG = "WindowManagerBridge"
    private const val CALLER = "ScreenSwitcher"

    private const val FIXED_TO_USER_ROTATION_DISABLED = 1

    private var freezeDisplayRotationMethod: java.lang.reflect.Method? = null
    private var freezeDisplayRotationVersion = -1
    private var thawDisplayRotationMethod: java.lang.reflect.Method? = null
    private var thawDisplayRotationVersion = -1
    private var getDisplayUserRotationMethod: java.lang.reflect.Method? = null

    fun getService(): Any? {
        return try {
            val clazz = Class.forName("android.view.WindowManagerGlobal")
            try {
                clazz.getMethod("getWindowManagerService").invoke(null)
            } catch (_: NoSuchMethodException) {
                clazz.getMethod("getWmService").invoke(null)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "getService failed", t)
            null
        }
    }

    fun getDisplayUserRotation(wm: Any, displayId: Int): Int {
        return try {
            val method = getDisplayUserRotationMethod ?: wm.javaClass.getMethod(
                "getDisplayUserRotation",
                Int::class.javaPrimitiveType,
            ).also { getDisplayUserRotationMethod = it }
            method.invoke(wm, displayId) as Int
        } catch (t: Throwable) {
            Log.w(TAG, "getDisplayUserRotation($displayId) failed", t)
            -1
        }
    }

    fun freezeDisplayRotation(wm: Any, displayId: Int, rotation: Int) {
        val method = resolveFreezeMethod(wm)
        when (freezeDisplayRotationVersion) {
            0 -> method.invoke(wm, displayId, rotation, CALLER)
            1 -> method.invoke(wm, displayId, rotation)
            else -> method.invoke(wm, rotation)
        }
    }

    fun thawDisplayRotation(wm: Any, displayId: Int) {
        val method = resolveThawMethod(wm)
        when (thawDisplayRotationVersion) {
            0 -> method.invoke(wm, displayId, CALLER)
            1 -> method.invoke(wm, displayId)
            else -> method.invoke(wm)
        }
    }

    fun setFixedToUserRotationDisabled(wm: Any, displayId: Int) {
        try {
            wm.javaClass.getMethod(
                "setFixedToUserRotation",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
            ).invoke(wm, displayId, FIXED_TO_USER_ROTATION_DISABLED)
        } catch (t: Throwable) {
            Log.w(TAG, "setFixedToUserRotation failed", t)
        }
    }

    fun setIgnoreOrientationRequest(wm: Any, displayId: Int, ignore: Boolean) {
        try {
            wm.javaClass.getMethod(
                "setIgnoreOrientationRequest",
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            ).invoke(wm, displayId, ignore)
        } catch (t: Throwable) {
            Log.w(TAG, "setIgnoreOrientationRequest failed", t)
        }
    }

    private fun resolveFreezeMethod(wm: Any): java.lang.reflect.Method {
        if (freezeDisplayRotationMethod != null) {
            return freezeDisplayRotationMethod!!
        }
        return try {
            wm.javaClass.getMethod(
                "freezeDisplayRotation",
                Int::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java,
            ).also {
                freezeDisplayRotationMethod = it
                freezeDisplayRotationVersion = 0
            }
        } catch (_: NoSuchMethodException) {
            try {
                wm.javaClass.getMethod(
                    "freezeDisplayRotation",
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                ).also {
                    freezeDisplayRotationMethod = it
                    freezeDisplayRotationVersion = 1
                }
            } catch (_: NoSuchMethodException) {
                wm.javaClass.getMethod("freezeRotation", Int::class.javaPrimitiveType).also {
                    freezeDisplayRotationMethod = it
                    freezeDisplayRotationVersion = 2
                }
            }
        }
    }

    private fun resolveThawMethod(wm: Any): java.lang.reflect.Method {
        if (thawDisplayRotationMethod != null) {
            return thawDisplayRotationMethod!!
        }
        return try {
            wm.javaClass.getMethod(
                "thawDisplayRotation",
                Int::class.javaPrimitiveType,
                String::class.java,
            ).also {
                thawDisplayRotationMethod = it
                thawDisplayRotationVersion = 0
            }
        } catch (_: NoSuchMethodException) {
            try {
                wm.javaClass.getMethod(
                    "thawDisplayRotation",
                    Int::class.javaPrimitiveType,
                ).also {
                    thawDisplayRotationMethod = it
                    thawDisplayRotationVersion = 1
                }
            } catch (_: NoSuchMethodException) {
                wm.javaClass.getMethod("thawRotation").also {
                    thawDisplayRotationMethod = it
                    thawDisplayRotationVersion = 2
                }
            }
        }
    }
}
