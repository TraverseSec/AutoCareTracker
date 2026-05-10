package com.autocaretracker.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.autocaretracker.R
import com.autocaretracker.data.SettingsRepository
import com.autocaretracker.data.local.AutoCareDatabase
import com.autocaretracker.domain.MaintenanceHealthStatus
import com.autocaretracker.domain.describeDueTiming
import com.autocaretracker.domain.evaluateTaskStatus
import com.autocaretracker.domain.maintenanceStatusLabel
import kotlinx.coroutines.flow.first

class MaintenanceReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext).settings.first()
        if (!settings.notificationsEnabled) return Result.success()

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val database = AutoCareDatabase.getDatabase(applicationContext)
        val vehicles = database.vehicleDao().observeAll().first()
        val tasks = database.maintenanceTaskDao().observeAllActive().first()
        val vehiclesById = vehicles.associateBy { it.id }

        val dueTasks = tasks.mapNotNull { task ->
            val vehicle = vehiclesById[task.vehicleId] ?: return@mapNotNull null
            val status = evaluateTaskStatus(task, vehicle.currentMileage, settings)
            if (status == MaintenanceHealthStatus.DUE_SOON || status == MaintenanceHealthStatus.OVERDUE) {
                Triple(task, vehicle, status)
            } else {
                null
            }
        }

        if (dueTasks.isEmpty()) return Result.success()

        createNotificationChannel()

        dueTasks.take(5).forEach { (task, vehicle, status) ->
            val notification = NotificationCompat.Builder(applicationContext, ChannelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("${vehicle.nickname}: ${task.title}")
                .setContentText("${maintenanceStatusLabel(status)}. ${describeDueTiming(task, vehicle.currentMileage)}")
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        "${maintenanceStatusLabel(status)} for ${vehicle.nickname}. ${describeDueTiming(task, vehicle.currentMileage)}",
                    ),
                )
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setGroup(GroupKey)
                .setAutoCancel(true)
                .build()

            NotificationManagerCompat.from(applicationContext).notify(task.id.hashCode(), notification)
        }

        if (dueTasks.size > 1) {
            val summaryStyle = NotificationCompat.InboxStyle()
            dueTasks.take(5).forEach { (task, vehicle, status) ->
                summaryStyle.addLine(
                    "${vehicle.nickname}: ${task.title} (${maintenanceStatusLabel(status)})",
                )
            }

            val summary = NotificationCompat.Builder(applicationContext, ChannelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(applicationContext.getString(R.string.app_name))
                .setContentText("${dueTasks.size} maintenance reminders need attention")
                .setStyle(summaryStyle)
                .setGroup(GroupKey)
                .setGroupSummary(true)
                .build()

            NotificationManagerCompat.from(applicationContext).notify(SummaryId, summary)
        }

        return Result.success()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                ChannelId,
                "Maintenance reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Maintenance due soon and overdue reminders"
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val ChannelId = "maintenance_reminders"
        private const val GroupKey = "auto_care_reminders"
        private const val SummaryId = 32001
    }
}
