package echo.music.iad1tya.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class HabitNotificationWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    // Local usage- & interest-aware habit notification (real-time server pushes arrive via FCM)
    HabitNotificationManager.maybeSendHabitNotification(applicationContext)
    return Result.success()
  }

  companion object {
    private const val UNIQUE_WORK_NAME = "tunevya_habit_notifications"

    fun schedule(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<HabitNotificationWorker>(6, TimeUnit.HOURS)
          .build()
      WorkManager.getInstance(context.applicationContext)
        .enqueueUniquePeriodicWork(
          UNIQUE_WORK_NAME,
          ExistingPeriodicWorkPolicy.KEEP,
          request,
        )
    }
  }
}
