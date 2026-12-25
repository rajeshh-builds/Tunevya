package echo.music.iad1tya.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import echo.music.iad1tya.MainActivity
import echo.music.iad1tya.R
import java.util.Calendar
import timber.log.Timber

/**
 * Usage-aware, anti-spam habit notification engine for Tunevya (Emerald Rhythm).
 * Learns the user's play/open habits, respects quiet hours (22:00-08:00),
 * limits to max 1 engagement push/day, and provides interactive action buttons.
 */
object HabitNotificationManager {
  private const val PREFS_NAME = "tunevya_habit_notifications"
  private const val KEY_LAST_OPEN_DAY = "last_open_day"
  private const val KEY_LAST_PUSH_DAY = "last_push_day"
  private const val KEY_LAST_TRACK_TITLE = "last_track_title"
  private const val KEY_TOTAL_PLAYS = "total_plays"
  private const val KEY_LAST_PLAY_HOUR = "last_play_hour"
  private const val KEY_PREFERRED_LANGUAGES = "preferred_languages"
  private const val KEY_DAILY_MIX_ENABLED = "enabled_daily_mix"
  private const val KEY_RESUME_ENABLED = "enabled_resume"
  private const val KEY_WEEKLY_RECAP_ENABLED = "enabled_weekly_recap"
  private const val KEY_NEW_RELEASES_ENABLED = "enabled_new_releases"

  const val CHANNEL_DAILY_MIX = "habit_daily_mix"
  const val CHANNEL_RESUME = "habit_resume_listening"
  const val CHANNEL_WEEKLY_RECAP = "habit_weekly_recap"
  const val CHANNEL_NEW_RELEASES = "habit_new_releases"
  const val EXTRA_HABIT_ACTION = "tunevya_habit_action"

  private const val NOTIF_ID_BASE = 4100
  private const val TUNE_EMERALD_MINT = 0xFF49E5B4.toInt()

  fun init(context: Context) {
    createChannels(context.applicationContext)
  }

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun currentDayKey(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
  }

  fun markAppOpened(context: Context) {
    prefs(context).edit().putInt(KEY_LAST_OPEN_DAY, currentDayKey()).apply()
  }

  fun setLastTrackTitle(context: Context, title: String?) {
    if (!title.isNullOrBlank()) {
      val p = prefs(context)
      val plays = p.getInt(KEY_TOTAL_PLAYS, 0) + 1
      val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
      p.edit()
        .putString(KEY_LAST_TRACK_TITLE, title)
        .putInt(KEY_TOTAL_PLAYS, plays)
        .putInt(KEY_LAST_PLAY_HOUR, hour)
        .apply()
    }
  }

  fun getTotalPlays(context: Context): Int = prefs(context).getInt(KEY_TOTAL_PLAYS, 0)

  fun getPreferredLanguages(context: Context): List<String> {
    val raw = prefs(context).getString(KEY_PREFERRED_LANGUAGES, "Telugu") ?: "Telugu"
    return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Telugu") }
  }

  fun setPreferredLanguages(context: Context, languages: List<String>) {
    prefs(context).edit().putString(KEY_PREFERRED_LANGUAGES, languages.joinToString(",")).apply()
  }

  fun showRemoteNotification(context: Context, id: String, title: String, body: String, action: String) {
    val appCtx = context.applicationContext
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }
    createChannels(appCtx)
    val intent =
      Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_HABIT_ACTION, action)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        appCtx,
        id.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(appCtx, CHANNEL_DAILY_MIX)
        .setSmallIcon(R.drawable.ic_tunevya_logo_mono)
        .setColor(TUNE_EMERALD_MINT)
        .setContentTitle(title)
        .setContentText(body)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .addAction(R.drawable.play, "Open", pendingIntent)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
    try {
      NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_BASE + id.hashCode(), notification)
    } catch (e: SecurityException) {
      Timber.w(e, "Skipped remote notification due to missing permission")
    }
  }

  /** Sends an immediate preview notification when triggered explicitly by the user in Profile. */
  fun sendTestNotification(context: Context): Boolean {
    val appCtx = context.applicationContext
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    createChannels(appCtx)
    val lastTrack = prefs(appCtx).getString(KEY_LAST_TRACK_TITLE, null)
    val body =
      if (!lastTrack.isNullOrBlank()) "Tap Resume to continue \"$lastTrack\" on Tunevya."
      else "Every beat finds you — smart habit alerts are active!"

    val intent =
      Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_HABIT_ACTION, "resume_listening")
      }
    val pendingIntent =
      PendingIntent.getActivity(
        appCtx,
        "tunevya_test_notif".hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    val notification =
      NotificationCompat.Builder(appCtx, CHANNEL_RESUME)
        .setSmallIcon(R.drawable.ic_tunevya_logo_mono)
        .setColor(TUNE_EMERALD_MINT)
        .setContentTitle("Tunevya • Habit Alert Test")
        .setContentText(body)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .addAction(R.drawable.play, "Resume", pendingIntent)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
    return try {
      NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_BASE + 99, notification)
      true
    } catch (e: SecurityException) {
      Timber.w(e, "Test notification skipped due to missing permission")
      false
    }
  }

  fun isChannelEnabled(context: Context, channelId: String): Boolean {
    val key =
      when (channelId) {
        CHANNEL_DAILY_MIX -> KEY_DAILY_MIX_ENABLED
        CHANNEL_RESUME -> KEY_RESUME_ENABLED
        CHANNEL_WEEKLY_RECAP -> KEY_WEEKLY_RECAP_ENABLED
        CHANNEL_NEW_RELEASES -> KEY_NEW_RELEASES_ENABLED
        else -> return false
      }
    return prefs(context).getBoolean(key, true)
  }

  fun setChannelEnabled(context: Context, channelId: String, enabled: Boolean) {
    val key =
      when (channelId) {
        CHANNEL_DAILY_MIX -> KEY_DAILY_MIX_ENABLED
        CHANNEL_RESUME -> KEY_RESUME_ENABLED
        CHANNEL_WEEKLY_RECAP -> KEY_WEEKLY_RECAP_ENABLED
        CHANNEL_NEW_RELEASES -> KEY_NEW_RELEASES_ENABLED
        else -> return
      }
    prefs(context).edit().putBoolean(key, enabled).apply()
  }

  private fun createChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val channels =
      listOf(
        NotificationChannel(
          CHANNEL_DAILY_MIX,
          "Daily Mix & Quick Picks",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Gentle daily listening reminders tailored to your Tunevya routine." },
        NotificationChannel(
          CHANNEL_RESUME,
          "Resume Listening",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "One-tap reminders to continue your last paused track." },
        NotificationChannel(
          CHANNEL_WEEKLY_RECAP,
          "Weekly Recap",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Weekly summary of your top songs and listening habits." },
        NotificationChannel(
          CHANNEL_NEW_RELEASES,
          "New Releases",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = "Updates when fresh music drops on Tunevya." },
      )
    channels.forEach { manager.createNotificationChannel(it) }
  }

  fun maybeSendHabitNotification(context: Context) {
    val appCtx = context.applicationContext
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(appCtx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val cal = Calendar.getInstance()
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    // Quiet hours: 10:00 PM - 8:00 AM
    if (hour >= 22 || hour < 8) return

    val today = currentDayKey()
    val p = prefs(appCtx)
    // Anti-spam: skip if user already opened the app today or received a push today
    if (p.getInt(KEY_LAST_OPEN_DAY, -1) == today) return
    if (p.getInt(KEY_LAST_PUSH_DAY, -1) == today) return

    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val lastTrack = p.getString(KEY_LAST_TRACK_TITLE, null)
    val totalPlays = p.getInt(KEY_TOTAL_PLAYS, 0)
    val greetingPrefix =
      when {
        hour < 12 -> "Morning vibe"
        hour < 17 -> "Afternoon rhythm"
        else -> "Evening flow"
      }

    val payload =
      when {
        dayOfWeek == Calendar.SUNDAY && totalPlays >= 5 && isChannelEnabled(appCtx, CHANNEL_WEEKLY_RECAP) ->
          HabitPayload(
            channelId = CHANNEL_WEEKLY_RECAP,
            title = "Your Tunevya Weekly Recap",
            body = "You played $totalPlays tracks — see your top picks now.",
            action = "weekly_recap",
            actionLabel = "View Recap",
            actionIcon = R.drawable.trending_up,
          )
        !lastTrack.isNullOrBlank() && isChannelEnabled(appCtx, CHANNEL_RESUME) ->
          HabitPayload(
            channelId = CHANNEL_RESUME,
            title = "$greetingPrefix • Resume",
            body = "Continue \"$lastTrack\" on Tunevya.",
            action = "resume_listening",
            actionLabel = "Resume",
            actionIcon = R.drawable.play,
          )
        isChannelEnabled(appCtx, CHANNEL_DAILY_MIX) -> {
          val favLang = getPreferredLanguages(appCtx).firstOrNull() ?: "Telugu"
          HabitPayload(
            channelId = CHANNEL_DAILY_MIX,
            title = "$greetingPrefix • Fresh $favLang Mix",
            body = "Personalized $favLang picks are waiting in Tunevya.",
            action = "daily_mix",
            actionLabel = "Play Mix",
            actionIcon = R.drawable.play,
          )
        }
        isChannelEnabled(appCtx, CHANNEL_NEW_RELEASES) ->
          HabitPayload(
            channelId = CHANNEL_NEW_RELEASES,
            title = "New music on Tunevya",
            body = "Discover fresh tracks picked for your taste.",
            action = "new_releases",
            actionLabel = "Explore",
            actionIcon = R.drawable.search,
          )
        else -> return
      }

    val intent =
      Intent(appCtx, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra(EXTRA_HABIT_ACTION, payload.action)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        appCtx,
        payload.action.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(appCtx, payload.channelId)
        .setSmallIcon(R.drawable.ic_tunevya_logo_mono)
        .setColor(TUNE_EMERALD_MINT)
        .setContentTitle(payload.title)
        .setContentText(payload.body)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .addAction(payload.actionIcon, payload.actionLabel, pendingIntent)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()

    try {
      NotificationManagerCompat.from(appCtx).notify(NOTIF_ID_BASE + payload.channelId.hashCode(), notification)
      p.edit().putInt(KEY_LAST_PUSH_DAY, today).apply()
    } catch (e: SecurityException) {
      Timber.w(e, "Skipped habit notification due to missing permission")
    }
  }

  private data class HabitPayload(
    val channelId: String,
    val title: String,
    val body: String,
    val action: String,
    val actionLabel: String,
    val actionIcon: Int,
  )
}
