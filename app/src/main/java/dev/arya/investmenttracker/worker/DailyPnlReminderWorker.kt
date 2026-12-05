package dev.arya.investmenttracker.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dev.arya.investmenttracker.R
import dev.arya.investmenttracker.core.database.dao.DailySnapshotDao
import dev.arya.investmenttracker.core.datastore.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@HiltWorker
class DailyPnlReminderWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferencesRepository: UserPreferencesRepository,
    private val dailySnapshotDao: DailySnapshotDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!prefs.dailyReminderEnabled) return Result.success()

        val activeId = prefs.activePortfolioId ?: return Result.success()
        val todayEpoch = LocalDate.now().toEpochDay()
        val existing = dailySnapshotDao.getPortfolioSnapshotForDate(activeId, todayEpoch)
        if (existing != null) return Result.success()

        if (ContextCompat.checkSelfPermission(
                appContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Daily P&L Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminds you to log your daily manual investment P&L"
        }
        nm.createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Log Today's Portfolio P&L")
            .setContentText("Keep your Personal Wealth historical streak accurate — record today's manual P&L.")
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "daily_pnl_reminder_work"
        private const val CHANNEL_ID = "daily_pnl_reminders"
        private const val NOTIFICATION_ID = 1001
    }
}

object ReminderScheduler {
    fun updateSchedule(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(DailyPnlReminderWorker.WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<DailyPnlReminderWorker>(24, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(
            DailyPnlReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
