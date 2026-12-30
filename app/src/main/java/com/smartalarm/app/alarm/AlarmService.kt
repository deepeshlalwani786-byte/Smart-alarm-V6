package com.smartalarm.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import com.smartalarm.app.MainActivity
import com.smartalarm.app.data.AppDatabase
import com.smartalarm.app.data.AppPreferencesStore
import com.smartalarm.app.data.MissedAlarmEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class AlarmService : Service(), TextToSpeech.OnInitListener {

    private var mediaPlayer: MediaPlayer? = null
    private var tts: TextToSpeech? = null
    private var vibrator: Vibrator? = null
    private var speechText: String? = null
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    companion object {
        const val CHANNEL_ID = "smart_alarm_ring_channel"
        const val MISSED_CHANNEL_ID = "smart_alarm_missed_channel"
        const val NOTIF_ID = 9001
        const val ACTION_STOP = "com.smartalarm.app.STOP_ALARM"
        private const val AUTO_MISS_TIMEOUT_MS = 120_000L
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val alarmId = intent?.getIntExtra("ALARM_ID", -1) ?: -1
        val ringStartMillis = System.currentTimeMillis()
        createNotificationChannels()

        scope.launch {
            val dao = AppDatabase.getInstance(applicationContext).alarmDao()
            val alarm = withContext(Dispatchers.IO) { dao.getAlarmById(alarmId) }
            val title = alarm?.title ?: "Alarm"
            val category = alarm?.categoryName ?: "Personal"
            val settings = AppPreferencesStore.current(applicationContext)
            val effectiveVolumePercent = settings.effectiveVolumeForAlarm(alarmId, category)

            val fullScreenIntent = Intent(this@AlarmService, AlarmRingActivity::class.java).apply {
                putExtra("ALARM_ID", alarmId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val fullScreenPendingIntent = PendingIntent.getActivity(
                this@AlarmService,
                alarmId,
                fullScreenIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(this@AlarmService, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(title)
                .setContentText("Tap to Dismiss or Snooze")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setOngoing(true)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }

            runCatching { startActivity(fullScreenIntent) }
            playRingtone(alarm?.ringtoneUri, effectiveVolumePercent)
            startVibration()

            if (alarm?.speakTitleOnRing == true) {
                speechText = "Alarm: $title"
                tts = TextToSpeech(this@AlarmService, this@AlarmService)
            }

            delay(AUTO_MISS_TIMEOUT_MS)
            withContext(Dispatchers.IO) {
                dao.insertMissedAlarm(
                    MissedAlarmEntity(
                        alarmId = alarmId,
                        title = title,
                        categoryName = category,
                        scheduledMillis = ringStartMillis,
                        missedAtMillis = System.currentTimeMillis(),
                        isRead = false
                    )
                )
            }
            postMissedAlarmNotification(alarmId, title, ringStartMillis)
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun postMissedAlarmNotification(alarmId: Int, title: String, scheduledMillis: Long) {
        val timeFmt = DateTimeFormatter.ofPattern("hh:mm a")
        val timeText = Instant.ofEpochMilli(scheduledMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
            .format(timeFmt)

        val openMissedIntent = Intent(this, MainActivity::class.java).apply {
            putExtra("OPEN_MISSED", true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            50000 + alarmId,
            openMissedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val missedNotif = NotificationCompat.Builder(this, MISSED_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Missed Alarm: $title")
            .setContentText("Scheduled at $timeText • Tap to view log")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(50000 + (alarmId.coerceAtLeast(1) % 1000), missedNotif)
    }

    private fun playRingtone(uriString: String?, volumePercent: Int) {
        val uri = uriString?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val vol = (volumePercent.coerceIn(0, 100) / 100f)

        runCatching {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                setVolume(vol, vol)
                isLooping = true
                prepare()
                start()
            }
        }
    }

    private fun startVibration() {
        runCatching {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 600, 600)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts?.language = Locale.getDefault()
            speechText?.let { text ->
                tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ALARM_TTS")
            }
        }
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ringChannel = NotificationChannel(
            CHANNEL_ID,
            "Alarm Ringing",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen notifications for active alarms"
            setSound(null, null)
        }
        val missedChannel = NotificationChannel(
            MISSED_CHANNEL_ID,
            "Missed Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifications when an alarm goes unanswered"
        }
        manager.createNotificationChannel(ringChannel)
        manager.createNotificationChannel(missedChannel)
    }

    override fun onDestroy() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        runCatching { vibrator?.cancel() }
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
