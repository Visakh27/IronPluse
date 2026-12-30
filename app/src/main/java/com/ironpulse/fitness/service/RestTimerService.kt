package com.ironpulse.fitness.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.ironpulse.fitness.MainActivity
import com.ironpulse.fitness.R
import com.ironpulse.fitness.domain.DurationFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RestTimerState(
    val isRunning: Boolean = false,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0
)

class RestTimerService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var vibrateOnEnd: Boolean = true

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val seconds = intent.getIntExtra(EXTRA_SECONDS, 90).coerceAtLeast(1)
                vibrateOnEnd = intent.getBooleanExtra(EXTRA_VIBRATE, true)
                startTimer(seconds)
            }
            ACTION_ADD_TIME -> {
                val delta = intent.getIntExtra(EXTRA_SECONDS, 15)
                val current = _timerState.value
                if (current.isRunning) {
                    val updatedRemaining = (current.remainingSeconds + delta).coerceAtLeast(1)
                    val updatedTotal = maxOf(current.totalSeconds, updatedRemaining)
                    _timerState.value = current.copy(
                        remainingSeconds = updatedRemaining,
                        totalSeconds = updatedTotal
                    )
                    updateNotification(updatedRemaining)
                }
            }
            ACTION_STOP -> stopTimer()
        }
        return START_NOT_STICKY
    }

    private fun startTimer(seconds: Int) {
        timerJob?.cancel()
        _timerState.value = RestTimerState(
            isRunning = true,
            remainingSeconds = seconds,
            totalSeconds = seconds
        )
        startForeground(NOTIFICATION_ID, buildNotification(seconds))

        timerJob = scope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000L)
                remaining = (_timerState.value.remainingSeconds - 1).coerceAtLeast(0)
                _timerState.value = _timerState.value.copy(remainingSeconds = remaining)
                updateNotification(remaining)
            }
            if (vibrateOnEnd) vibrateDone()
            stopTimer()
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerState.value = RestTimerState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun vibrateDone() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        val effect = VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 180), -1)
        vibrator.vibrate(effect)
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.rest_timer_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.rest_timer_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(remainingSeconds: Int) = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
        .setContentTitle("Rest timer")
        .setContentText("Next set in ${DurationFormatter.formatElapsed(remainingSeconds.toLong())}")
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setContentIntent(
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .addAction(
            0,
            "+15s",
            PendingIntent.getService(
                this,
                1,
                Intent(this, RestTimerService::class.java).apply {
                    action = ACTION_ADD_TIME
                    putExtra(EXTRA_SECONDS, 15)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .addAction(
            0,
            "Skip",
            PendingIntent.getService(
                this,
                2,
                Intent(this, RestTimerService::class.java).apply { action = ACTION_STOP },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        .build()

    private fun updateNotification(remainingSeconds: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(remainingSeconds))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "rest_timer_channel"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_START = "com.ironpulse.fitness.REST_START"
        private const val ACTION_ADD_TIME = "com.ironpulse.fitness.REST_ADD_TIME"
        private const val ACTION_STOP = "com.ironpulse.fitness.REST_STOP"
        private const val EXTRA_SECONDS = "extra_seconds"
        private const val EXTRA_VIBRATE = "extra_vibrate"

        private val _timerState = MutableStateFlow(RestTimerState())
        val timerState: StateFlow<RestTimerState> = _timerState.asStateFlow()

        fun start(context: Context, seconds: Int, vibrateOnEnd: Boolean) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SECONDS, seconds)
                putExtra(EXTRA_VIBRATE, vibrateOnEnd)
            }
            context.startForegroundService(intent)
        }

        fun addTime(context: Context, deltaSeconds: Int) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_ADD_TIME
                putExtra(EXTRA_SECONDS, deltaSeconds)
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RestTimerService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
