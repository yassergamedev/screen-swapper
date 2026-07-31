package com.screene.switcher.shizuku

import android.util.Log
import java.util.concurrent.TimeUnit

object ShellBridge {

    private const val TAG = "ShellBridge"

    data class Result(val exitCode: Int, val output: String)

    fun runCommand(vararg args: String): Result {
        return try {
            val process = ProcessBuilder(*args)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
            if (!process.waitFor(5, TimeUnit.SECONDS)) {
                process.destroyForcibly()
                return Result(-1, "timeout")
            }
            Result(process.exitValue(), output)
        } catch (t: Throwable) {
            Log.e(TAG, "runCommand failed: ${args.joinToString(" ")}", t)
            Result(-1, t.message.orEmpty())
        }
    }

    fun userRotationLock(displayId: Int, rotation: Int): Result {
        return runCommand(
            "cmd", "window", "user-rotation",
            "-d", displayId.toString(),
            "lock", rotation.toString(),
        )
    }

    fun userRotationFree(displayId: Int): Result {
        return runCommand(
            "cmd", "window", "user-rotation",
            "-d", displayId.toString(),
            "free",
        )
    }

    fun readUserRotation(displayId: Int): Int? {
        val result = runCommand(
            "cmd", "window", "user-rotation",
            "-d", displayId.toString(),
        )
        if (result.exitCode != 0) return null
        val match = Regex("rotation\\s*=\\s*(\\d+)").find(result.output)
            ?: Regex("\\b([0-3])\\b").find(result.output)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }

    fun fixedToUserRotationDisabled(displayId: Int): Result {
        return runCommand(
            "cmd", "window", "fixed-to-user-rotation",
            "-d", displayId.toString(),
            "disabled",
        )
    }

    fun setIgnoreOrientationRequest(displayId: Int, ignore: Boolean): Result {
        return runCommand(
            "cmd", "window", "set-ignore-orientation-request",
            "-d", displayId.toString(),
            if (ignore) "true" else "false",
        )
    }
}
