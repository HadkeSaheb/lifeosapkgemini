package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.MainActivity
import com.example.R
import com.example.data.model.CustomNotificationItem
import com.example.data.repository.LifeOsRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_ID = "lifeos_reminders_channel"
    const val EXTRA_TARGET_TAB = "extra_target_tab"
    private const val PERIODIC_WORK_NAME = "lifeos_periodic_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        title: String,
        message: String,
        targetTab: String = "dashboard",
        useMountainBanner: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, targetTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            targetTab.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val largeIcon = BitmapFactory.decodeResource(context.resources, R.drawable.img_notification_icon)
        val bannerRes = if (useMountainBanner) R.drawable.img_notification_mountain else R.drawable.img_notification_banner
        val bannerBitmap = BitmapFactory.decodeResource(context.resources, bannerRes)

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.img_notification_icon)
            .setContentTitle(title)
            .setContentText(message)
            .setLargeIcon(largeIcon)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (bannerBitmap != null) {
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(bannerBitmap)
                    .setSummaryText(message)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(message))
        }

        return runCatching {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), builder.build())
            true
        }.getOrDefault(false)
    }

    fun schedulePeriodicCheck(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleDelayedTest(context: Context, delaySeconds: Long = 10L) {
        val data = workDataOf(
            "title" to "Life-OS Background Alert",
            "message" to "Scheduled alert fired cleanly from background worker!",
            "targetTab" to "dashboard"
        )
        val request = OneTimeWorkRequestBuilder<DelayedNotificationWorker>()
            .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    fun checkAndTriggerDue(context: Context) {
        if (!hasNotificationPermission(context)) return
        val repo = LifeOsRepository(context)
        val list = repo.getNotifications()
        val now = LocalTime.now()
        val today = LocalDate.now()
        val todayStr = today.toString()
        val isWeekend = today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY
        val currentMinutes = now.hour * 60 + now.minute
        val currentHHmm = "%02d:%02d".format(now.hour, now.minute)

        var updated = false
        val newList = list.map { item ->
            if (!item.enabled) return@map item
            if (item.frequency == "weekdays" && isWeekend) return@map item
            if (item.frequency == "weekends" && !isWeekend) return@map item

            var shouldTrigger = false
            var slotKey = ""

            if (item.scheduleType == "interval") {
                val startMin = parseMinutes(item.startTime)
                val endMin = parseMinutes(item.endTime)
                val interval = item.intervalMinutes.coerceAtLeast(5)
                if (currentMinutes in startMin..endMin) {
                    val elapsed = currentMinutes - startMin
                    val slotIdx = elapsed / interval
                    val slotMinTotal = startMin + slotIdx * interval
                    if (currentMinutes - slotMinTotal in 0..14) {
                        val h = slotMinTotal / 60
                        val m = slotMinTotal % 60
                        slotKey = "${todayStr}_slot_%02d:%02d".format(h, m)
                        if (item.lastTriggeredSlot != slotKey) {
                            shouldTrigger = true
                        }
                    }
                }
            } else {
                val targetMin = parseMinutes(item.time)
                if (currentMinutes in targetMin..(targetMin + 14) || item.time == currentHHmm) {
                    slotKey = "${todayStr}_time_${item.time}"
                    if (item.lastTriggeredSlot != slotKey && item.lastTriggeredDate != todayStr) {
                        shouldTrigger = true
                    }
                }
            }

            if (shouldTrigger) {
                showNotification(
                    context = context,
                    title = item.title,
                    message = item.message,
                    targetTab = item.targetTab,
                    useMountainBanner = item.targetTab == "daily-log"
                )
                updated = true
                item.copy(
                    lastTriggeredDate = todayStr,
                    lastTriggeredSlot = slotKey,
                    enabled = if (item.frequency == "once") false else item.enabled
                )
            } else {
                item
            }
        }

        if (updated) {
            repo.saveNotifications(newList)
        }
    }

    private fun parseMinutes(hhMm: String): Int {
        val parts = hhMm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return h * 60 + m
    }
}

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {
    override fun doWork(): Result {
        NotificationHelper.checkAndTriggerDue(applicationContext)
        return Result.success()
    }
}

class DelayedNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {
    override fun doWork(): Result {
        val title = inputData.getString("title") ?: "Life-OS Alert"
        val message = inputData.getString("message") ?: "Your scheduled alert is ready."
        val tab = inputData.getString("targetTab") ?: "dashboard"
        NotificationHelper.showNotification(applicationContext, title, message, tab)
        return Result.success()
    }
}
