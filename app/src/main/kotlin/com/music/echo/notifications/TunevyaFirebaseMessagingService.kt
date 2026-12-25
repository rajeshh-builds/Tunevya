package echo.music.iad1tya.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import echo.music.iad1tya.data.firebase.FirebaseManager
import timber.log.Timber

/**
 * Receives real-time Firebase Cloud Messaging (FCM) push notifications for Tunevya.
 */
class TunevyaFirebaseMessagingService : FirebaseMessagingService() {

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Timber.d("Received new FCM token")
    FirebaseManager.saveFcmToken(token)
  }

  override fun onMessageReceived(message: RemoteMessage) {
    super.onMessageReceived(message)
    val title = message.notification?.title ?: message.data["title"] ?: "Tunevya"
    val body = message.notification?.body ?: message.data["body"] ?: "Every beat finds you."
    val action = message.data["action"] ?: "daily_mix"
    val id = message.messageId ?: System.currentTimeMillis().toString()
    HabitNotificationManager.showRemoteNotification(applicationContext, id, title, body, action)
  }
}
