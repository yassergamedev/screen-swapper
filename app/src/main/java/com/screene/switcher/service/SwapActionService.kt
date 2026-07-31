package com.screene.switcher.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.screene.switcher.R
import com.screene.switcher.shizuku.ShizukuServiceManager
import com.screene.switcher.rotate.RotateResult
import com.screene.switcher.swap.SwapResult
import com.screene.switcher.ui.MainActivity

class SwapActionService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_SWAP
        ensureChannel()
        val inProgress = when (action) {
            ACTION_ROTATE -> getString(R.string.rotate_in_progress)
            else -> getString(R.string.swap_in_progress)
        }
        startForeground(NOTIFICATION_ID, buildNotification(inProgress))

        when (action) {
            ACTION_ROTATE -> runRotate(startId)
            else -> runSwap(startId)
        }

        return START_NOT_STICKY
    }

    private fun runSwap(startId: Int) {
        ShizukuServiceManager.swapDisplays(applicationContext) { result ->
            mainHandler.post {
                finishWithResult(formatSwapResult(result), startId)
            }
        }
    }

    private fun runRotate(startId: Int) {
        ShizukuServiceManager.toggleTopDisplayRotation(applicationContext) { result ->
            mainHandler.post {
                finishWithResult(formatRotateResult(result), startId)
            }
        }
    }

    private fun finishWithResult(message: String, startId: Int) {
        showResultNotification(message)
        Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf(startId)
    }

    private fun formatSwapResult(result: SwapResult): String {
        val detail = SwapResult.lastErrorDetail
        return if (detail.isNullOrBlank()) {
            getString(result.messageRes)
        } else {
            getString(result.messageRes) + ": " + detail
        }
    }

    private fun formatRotateResult(result: RotateResult): String {
        val detail = RotateResult.lastErrorDetail
        return if (detail.isNullOrBlank()) {
            getString(result.messageRes)
        } else {
            getString(result.messageRes) + ": " + detail
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_swap_screens)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun showResultNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_swap_screens)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(text)
                .setAutoCancel(true)
                .setTimeoutAfter(4000)
                .build(),
        )
    }

    companion object {
        private const val CHANNEL_ID = "swap_action"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_SWAP = "com.screene.switcher.action.SWAP"
        private const val ACTION_ROTATE = "com.screene.switcher.action.ROTATE"

        fun start(context: Context) {
            startInternal(context, ACTION_SWAP)
        }

        fun startRotate(context: Context) {
            startInternal(context, ACTION_ROTATE)
        }

        private fun startInternal(context: Context, action: String) {
            val intent = Intent(context, SwapActionService::class.java).setAction(action)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
