package com.screene.switcher.shizuku

import android.app.ActivityManager
import android.content.Intent
import android.util.Log
import com.screene.switcher.IScreenSwitcherUserService

/**
 * Runs inside Shizuku's user service process (shell/root). Hidden APIs are available here.
 */
class ScreenSwitcherUserService : IScreenSwitcherUserService.Stub() {

    private var lastError: String? = null

    override fun swapDisplays(topDisplayId: Int, bottomDisplayId: Int): Int {
        lastError = null
        return try {
            val atm = ActivityTaskManagerBridge.getService()
                ?: run {
                    lastError = "ActivityTaskManager unavailable"
                    return SwapCodes.ERROR
                }

            val tasks = ActivityTaskManagerBridge.getVisibleTasks(atm)
            val topTask = ActivityTaskManagerBridge.findForegroundTaskOnDisplay(
                atm,
                tasks,
                topDisplayId,
            )
            val bottomTask = ActivityTaskManagerBridge.findForegroundTaskOnDisplay(
                atm,
                tasks,
                bottomDisplayId,
            )

            if (topTask == null) {
                lastError = "No app on top display $topDisplayId (tasks: ${tasks.size})"
                return SwapCodes.TOP_EMPTY
            }
            if (bottomTask == null) {
                lastError = "No app on bottom display $bottomDisplayId (tasks: ${tasks.size})"
                return SwapCodes.BOTTOM_EMPTY
            }
            if (topTask.taskId == bottomTask.taskId) {
                lastError = "Same task on both displays"
                return SwapCodes.SAME_TASK
            }
            if (ActivityTaskManagerBridge.isLauncherTask(topTask)) {
                lastError = "Top screen shows launcher/home"
                return SwapCodes.TOP_EMPTY
            }
            if (ActivityTaskManagerBridge.isLauncherTask(bottomTask)) {
                lastError = "Bottom screen shows launcher/home"
                return SwapCodes.BOTTOM_EMPTY
            }

            ActivityTaskManagerBridge.moveRootTaskToDisplay(atm, topTask.taskId, bottomDisplayId)
            ActivityTaskManagerBridge.moveRootTaskToDisplay(atm, bottomTask.taskId, topDisplayId)

            Log.i(TAG, "Swapped task ${topTask.taskId} <-> ${bottomTask.taskId}")
            SwapCodes.SUCCESS
        } catch (t: Throwable) {
            Log.e(TAG, "swapDisplays failed", t)
            lastError = t.message ?: t.javaClass.simpleName
            SwapCodes.ERROR
        }
    }

    override fun toggleTopDisplayRotation(
        displayCandidates: IntArray,
        restore: Boolean,
        targetRotation: Int,
    ): Int {
        lastError = null
        if (displayCandidates.isEmpty()) {
            lastError = "No display candidates"
            return RotateCodes.DISPLAY_NOT_FOUND
        }
        return try {
            val result = DisplayRotationController.apply(
                displayCandidates = displayCandidates,
                restore = restore,
                targetRotation = targetRotation,
            )
            if (result.success) {
                Log.i(
                    TAG,
                    if (restore) {
                        "Restored rotation on display ${result.displayId}"
                    } else {
                        "Forced rotation $targetRotation on display ${result.displayId}"
                    },
                )
                RotateCodes.SUCCESS
            } else {
                lastError = result.detail ?: "Rotation failed"
                RotateCodes.ERROR
            }
        } catch (t: Throwable) {
            Log.e(TAG, "toggleTopDisplayRotation failed", t)
            lastError = t.message ?: t.javaClass.simpleName
            RotateCodes.ERROR
        }
    }

    override fun getLastError(): String = lastError.orEmpty()

    override fun destroy() {
        System.exit(0)
    }

    private object SwapCodes {
        const val SUCCESS = 0
        const val NO_DUAL_DISPLAYS = 1
        const val TOP_EMPTY = 2
        const val BOTTOM_EMPTY = 3
        const val SAME_TASK = 4
        const val SHIZUKU_NOT_READY = 5
        const val SHIZUKU_DENIED = 6
        const val ERROR = 7
    }

    private object RotateCodes {
        const val SUCCESS = 0
        const val DISPLAY_NOT_FOUND = 1
        const val ERROR = 2
    }

    companion object {
        private const val TAG = "ScreenSwitcherUserSvc"
    }
}

/**
 * Reflection bridge to ActivityTaskManager hidden APIs.
 */
object ActivityTaskManagerBridge {

    data class TaskSnapshot(
        val taskId: Int,
        val displayId: Int,
        val baseIntent: Intent?,
        val topPackage: String?,
    )

    fun getService(): Any? {
        return try {
            val clazz = Class.forName("android.app.ActivityTaskManager")
            val method = clazz.getMethod("getService")
            method.invoke(null)
        } catch (t: Throwable) {
            Log.e(TAG, "getService failed", t)
            null
        }
    }

    fun getVisibleTasks(atm: Any): List<TaskSnapshot> {
        return try {
            val method = atm.javaClass.getMethod(
                "getTasks",
                Int::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
                Boolean::class.javaPrimitiveType,
            )
            @Suppress("UNCHECKED_CAST")
            val raw = method.invoke(atm, MAX_TASKS, false, true) as? List<ActivityManager.RunningTaskInfo>
                ?: emptyList()

            raw.mapNotNull { info ->
                val displayId = readDisplayId(info)
                TaskSnapshot(
                    taskId = info.taskId,
                    displayId = displayId,
                    baseIntent = info.baseIntent,
                    topPackage = info.topActivity?.packageName,
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "getTasks failed", t)
            emptyList()
        }
    }

    fun findForegroundTaskOnDisplay(
        atm: Any,
        tasks: List<TaskSnapshot>,
        displayId: Int,
    ): TaskSnapshot? {
        getRootTaskOnDisplay(atm, displayId)?.let { return it }

        return tasks.firstOrNull { it.displayId == displayId && !isLauncherTask(it) }
            ?: tasks.firstOrNull { it.displayId == displayId }
    }

    private fun getRootTaskOnDisplay(atm: Any, displayId: Int): TaskSnapshot? {
        return try {
            val method = atm.javaClass.getMethod(
                "getRootTaskInfoOnDisplay",
                Int::class.javaPrimitiveType,
            )
            val info = method.invoke(atm, displayId) ?: return null
            taskSnapshotFromTaskInfo(info)
        } catch (_: Throwable) {
            try {
                val method = atm.javaClass.getMethod(
                    "getAllRootTaskInfosOnDisplay",
                    Int::class.javaPrimitiveType,
                )
                @Suppress("UNCHECKED_CAST")
                val list = method.invoke(atm, displayId) as? List<Any> ?: return null
                list.firstNotNullOfOrNull { taskSnapshotFromTaskInfo(it) }
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun taskSnapshotFromTaskInfo(info: Any): TaskSnapshot? {
        return try {
            val taskIdField = info.javaClass.getField("taskId")
            val taskId = taskIdField.getInt(info)
            val displayId = readDisplayIdFromObject(info)
            val baseIntent = info.javaClass.getField("baseIntent").get(info) as? Intent
            val topActivity = try {
                info.javaClass.getField("topActivity").get(info)
            } catch (_: Throwable) {
                null
            }
            val topPackage = topActivity?.let { act ->
                act.javaClass.getMethod("getPackageName").invoke(act) as? String
            }
            TaskSnapshot(taskId, displayId, baseIntent, topPackage)
        } catch (t: Throwable) {
            Log.e(TAG, "taskSnapshotFromTaskInfo failed", t)
            null
        }
    }

    private fun readDisplayIdFromObject(info: Any): Int {
        return try {
            info.javaClass.getField("displayId").getInt(info)
        } catch (_: Throwable) {
            Display.DEFAULT_DISPLAY
        }
    }

    fun findForegroundTaskOnDisplay(tasks: List<TaskSnapshot>, displayId: Int): TaskSnapshot? {
        return tasks.firstOrNull { it.displayId == displayId && !isLauncherTask(it) }
            ?: tasks.firstOrNull { it.displayId == displayId }
    }

    fun isLauncherTask(task: TaskSnapshot): Boolean {
        val intent = task.baseIntent ?: return false
        return intent.categories?.contains(Intent.CATEGORY_HOME) == true
    }

    fun isLauncherTask(info: ActivityManager.RunningTaskInfo): Boolean {
        val intent = info.baseIntent ?: return false
        return intent.categories?.contains(Intent.CATEGORY_HOME) == true
    }

    fun moveRootTaskToDisplay(atm: Any, taskId: Int, displayId: Int) {
        val method = atm.javaClass.getMethod(
            "moveRootTaskToDisplay",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
        )
        method.invoke(atm, taskId, displayId)
    }

    private fun readDisplayId(info: ActivityManager.RunningTaskInfo): Int {
        return try {
            val field = ActivityManager.RunningTaskInfo::class.java.getField("displayId")
            field.getInt(info)
        } catch (_: Throwable) {
            Display.DEFAULT_DISPLAY
        }
    }

    private object Display {
        const val DEFAULT_DISPLAY = 0
    }

    private const val MAX_TASKS = 20
    private const val TAG = "ActivityTaskManagerBridge"
}
