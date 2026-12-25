package echo.music.iad1tya.data.firebase

import android.content.Context
import android.util.Log
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.messaging.FirebaseMessaging
import echo.music.iad1tya.R
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber

data class FirebaseUserInfo(
  val uid: String,
  val email: String,
  val displayName: String,
  val isEmailVerified: Boolean = false,
)

sealed class FirebaseAuthResult {
  data class Success(val user: FirebaseUserInfo, val message: String) : FirebaseAuthResult()
  data class Error(val error: String) : FirebaseAuthResult()
}

/**
 * Always-on Firebase backend for Tunevya (no 7-day auto-pause).
 * Uses Firebase Auth (Email/Password + Email Verification + Google Sign-In),
 * Cloud Firestore, and Firebase Cloud Messaging (FCM).
 */
object FirebaseManager {
  private const val TAG = "TunevyaAuth"
  private const val USERS_COLLECTION = "users"
  private const val PREFS_NAME = "tunevya_firebase_prefs"
  private const val KEY_FCM_TOKEN = "fcm_token"

  private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _currentUser = MutableStateFlow<FirebaseUserInfo?>(null)
  val currentUser: StateFlow<FirebaseUserInfo?> = _currentUser.asStateFlow()

  private var appContext: Context? = null

  private fun getProjectId(): String =
    runCatching { FirebaseApp.getInstance().options.projectId }
      .getOrNull()
      ?.takeIf { it.isNotBlank() }
      ?: "tunevya"

  /**
   * Patches a Cloud Firestore document using the official REST API v1 and the signed-in user's
   * Firebase ID token. Enforces standard Firestore Security Rules without pulling in Firestore's
   * protolite-well-known-types artifact (which conflicts with protobuf-javalite 4.x).
   */
  private suspend fun patchFirestoreFields(
    uid: String,
    fields: Map<String, JSONObject>,
  ): Boolean =
    withContext(Dispatchers.IO) {
      val user = auth.currentUser ?: return@withContext false
      try {
        val idToken = user.getIdToken(false).await().token
        if (idToken.isNullOrBlank()) {
          Log.e(TAG, "Firestore REST sync skipped: empty Firebase ID token")
          return@withContext false
        }
        val projectId = getProjectId()
        val maskParams =
          fields.keys.joinToString("&") {
            "updateMask.fieldPaths=${URLEncoder.encode(it, "UTF-8")}"
          }
        val endpoint =
          "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/$USERS_COLLECTION/$uid?$maskParams"
        val body =
          JSONObject().apply {
            val fieldsObj = JSONObject()
            fields.forEach { (k, v) -> fieldsObj.put(k, v) }
            put("fields", fieldsObj)
          }

        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
          requestMethod = "PATCH"
          connectTimeout = 10_000
          readTimeout = 10_000
          doOutput = true
          setRequestProperty("Authorization", "Bearer $idToken")
          setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
          writer.write(body.toString())
        }
        val code = conn.responseCode
        if (code in 200..299) {
          Log.i(TAG, "Firestore REST sync OK (HTTP $code) for uid=$uid")
          conn.disconnect()
          true
        } else {
          val errText =
            runCatching { conn.errorStream?.bufferedReader()?.readText().orEmpty() }.getOrDefault("")
          Log.e(TAG, "Firestore REST sync failed HTTP $code: $errText")
          conn.disconnect()
          false
        }
      } catch (e: Exception) {
        Log.e(TAG, "Firestore REST sync exception: ${e.message}", e)
        false
      }
    }

  /**
   * References R.string.default_web_client_id directly so R8 resource shrinking
   * always retains the OAuth Web Client ID generated from google-services.json.
   */
  fun getGoogleWebClientId(context: Context): String? {
    return runCatching { context.getString(R.string.default_web_client_id) }
      .getOrNull()
      ?.trim()
      ?.takeIf { it.isNotEmpty() }
  }

  fun formatGoogleSignInError(statusCode: Int): String =
    when (statusCode) {
      10 -> "Google Sign-In config error (code 10): SHA-1 or package name mismatch in Firebase."
      12500 -> "Google Sign-In failed (code 12500): Enable Google provider & set Support Email in Firebase Console."
      12501 -> "Google Sign-In canceled."
      12502 -> "Google Sign-In already in progress."
      CommonStatusCodes.NETWORK_ERROR -> "Network error during Google Sign-In. Check internet connection."
      else -> "Google Sign-In failed (code $statusCode)."
    }

  private fun formatFirebaseAuthError(e: Exception, fallback: String): String {
    val code = (e as? FirebaseAuthException)?.errorCode
    val msg = e.localizedMessage.orEmpty()
    Log.e(TAG, "Auth error code=$code msg=$msg", e)
    return when {
      code == "ERROR_OPERATION_NOT_ALLOWED" || msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ->
        "Email/Password Sign-In is not enabled in Firebase Console (Authentication → Sign-in method)."
      code == "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Try Sign In."
      code == "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
      code == "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
      code == "ERROR_INVALID_CREDENTIAL" || code == "ERROR_WRONG_PASSWORD" || code == "ERROR_USER_NOT_FOUND" ->
        "Invalid email or password."
      code == "ERROR_USER_DISABLED" -> "This account has been disabled."
      code == "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
      code == "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Check your internet connection."
      msg.isNotBlank() -> msg
      else -> fallback
    }
  }

  fun init(context: Context) {
    val ctx = context.applicationContext
    appContext = ctx
    try {
      if (FirebaseApp.getApps(ctx).isEmpty()) {
        FirebaseApp.initializeApp(ctx)
      }
      val apps = FirebaseApp.getApps(ctx)
      Log.i(TAG, "Firebase initialized: apps=${apps.size}, project=${apps.firstOrNull()?.options?.projectId}")
      refreshCurrentUser()
      auth.addAuthStateListener { refreshCurrentUser() }
      fetchAndSaveFcmToken()
    } catch (e: Exception) {
      Log.e(TAG, "FirebaseManager init failed: ${e.message}", e)
      Timber.w(e, "FirebaseManager init warning: ${e.message}")
    }
  }

  private fun refreshCurrentUser() {
    val u = auth.currentUser
    _currentUser.value =
      if (u != null) {
        FirebaseUserInfo(
          uid = u.uid,
          email = u.email.orEmpty(),
          displayName = u.displayName.orEmpty().ifBlank { u.email.orEmpty().substringBefore("@") },
          isEmailVerified = u.isEmailVerified,
        )
      } else {
        null
      }
  }

  val isLoggedIn: Boolean
    get() = _currentUser.value != null

  fun fetchAndSaveFcmToken() {
    try {
      FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
        if (task.isSuccessful) {
          val token = task.result
          if (!token.isNullOrBlank()) {
            saveFcmToken(token)
          }
        } else {
          Log.w(TAG, "FCM token fetch failed: ${task.exception?.message}")
        }
      }
    } catch (e: Exception) {
      Timber.w(e, "FCM token fetch skipped: ${e.message}")
    }
  }

  fun saveFcmToken(token: String) {
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putString(KEY_FCM_TOKEN, token)
      ?.apply()
    val uid = runCatching { auth.currentUser?.uid }.getOrNull() ?: return
    ioScope.launch {
      patchFirestoreFields(
        uid = uid,
        fields =
          mapOf(
            "fcmToken" to JSONObject().put("stringValue", token),
            "updatedAt" to JSONObject().put("timestampValue", Instant.now().toString()),
          ),
      )
    }
  }

  private fun getCachedFcmToken(): String? =
    appContext
      ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.getString(KEY_FCM_TOKEN, null)

  suspend fun signIn(email: String, password: String): FirebaseAuthResult {
    return try {
      val result = auth.signInWithEmailAndPassword(email, password).await()
      val u = result.user ?: return FirebaseAuthResult.Error("Sign in failed. Please try again.")
      refreshCurrentUser()
      getCachedFcmToken()?.let { saveFcmToken(it) }
      val info =
        FirebaseUserInfo(
          uid = u.uid,
          email = u.email.orEmpty(),
          displayName = u.displayName.orEmpty().ifBlank { email.substringBefore("@") },
          isEmailVerified = u.isEmailVerified,
        )
      FirebaseAuthResult.Success(info, "Welcome back, ${info.displayName}!")
    } catch (e: Exception) {
      FirebaseAuthResult.Error(formatFirebaseAuthError(e, "Invalid email or password."))
    }
  }

  suspend fun signUp(
    email: String,
    password: String,
    displayName: String,
    username: String = "",
    phone: String = "",
    preferredLanguage: String = "Telugu",
  ): FirebaseAuthResult {
    return try {
      val result = auth.createUserWithEmailAndPassword(email, password).await()
      val u = result.user ?: return FirebaseAuthResult.Error("Registration failed.")
      val finalName = displayName.ifBlank { email.substringBefore("@") }
      val finalHandle =
        username.trim().ifBlank { "@${finalName.lowercase().replace(" ", "")}" }
          .let { if (it.startsWith("@")) it else "@$it" }

      runCatching {
        u.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(finalName).build()).await()
      }
      val emailSent =
        runCatching { u.sendEmailVerification().await() }
          .onFailure { Log.e(TAG, "Verification email failed: ${it.message}", it) }
          .isSuccess
      refreshCurrentUser()

      val info =
        FirebaseUserInfo(
          uid = u.uid,
          email = u.email.orEmpty(),
          displayName = finalName,
          isEmailVerified = u.isEmailVerified,
        )
      syncUserProfile(
        displayName = finalName,
        username = finalHandle,
        preferredLanguages = listOf(preferredLanguage),
        totalPlays = 0,
        phone = phone.trim(),
      )
      val msg =
        if (emailSent) "Account created! Verification email sent to $email."
        else "Account created! Tap Verify Email in Profile."
      FirebaseAuthResult.Success(info, msg)
    } catch (e: Exception) {
      FirebaseAuthResult.Error(formatFirebaseAuthError(e, "Registration failed."))
    }
  }

  suspend fun signInWithGoogleIdToken(idToken: String): FirebaseAuthResult {
    return try {
      val credential = GoogleAuthProvider.getCredential(idToken, null)
      val result = auth.signInWithCredential(credential).await()
      val u = result.user ?: return FirebaseAuthResult.Error("Google sign in failed.")
      refreshCurrentUser()
      getCachedFcmToken()?.let { saveFcmToken(it) }
      val name = u.displayName.orEmpty().ifBlank { u.email.orEmpty().substringBefore("@") }
      val info =
        FirebaseUserInfo(
          uid = u.uid,
          email = u.email.orEmpty(),
          displayName = name,
          isEmailVerified = u.isEmailVerified,
        )
      syncUserProfile(
        displayName = name,
        username = "@${name.lowercase().replace(" ", "")}",
        preferredLanguages = listOf("Telugu"),
        totalPlays = 0,
      )
      FirebaseAuthResult.Success(info, "Signed in with Google as $name!")
    } catch (e: Exception) {
      FirebaseAuthResult.Error(formatFirebaseAuthError(e, "Google sign in failed."))
    }
  }

  suspend fun sendEmailVerification(): Boolean {
    val u = auth.currentUser ?: return false
    return try {
      u.sendEmailVerification().await()
      true
    } catch (e: Exception) {
      Log.e(TAG, "Failed sending verification email: ${e.message}", e)
      false
    }
  }

  suspend fun reloadUser(): Boolean {
    val u = auth.currentUser ?: return false
    return try {
      u.reload().await()
      refreshCurrentUser()
      u.isEmailVerified
    } catch (e: Exception) {
      Log.e(TAG, "Failed reloading user: ${e.message}", e)
      false
    }
  }

  fun signOut() {
    auth.signOut()
    _currentUser.value = null
  }

  suspend fun syncUserProfile(
    displayName: String,
    username: String,
    preferredLanguages: List<String>,
    totalPlays: Int,
    phone: String = "",
  ): Boolean {
    val user = auth.currentUser ?: return false
    val langValues =
      JSONArray().apply {
        preferredLanguages.forEach { put(JSONObject().put("stringValue", it)) }
      }
    val fields =
      mutableMapOf<String, JSONObject>(
        "uid" to JSONObject().put("stringValue", user.uid),
        "email" to JSONObject().put("stringValue", user.email.orEmpty()),
        "displayName" to JSONObject().put("stringValue", displayName),
        "username" to JSONObject().put("stringValue", username),
        "preferredLanguages" to JSONObject().put("arrayValue", JSONObject().put("values", langValues)),
        "totalPlays" to JSONObject().put("integerValue", totalPlays.toString()),
        "isEmailVerified" to JSONObject().put("booleanValue", user.isEmailVerified),
        "updatedAt" to JSONObject().put("timestampValue", Instant.now().toString()),
      )
    if (phone.isNotBlank()) {
      fields["phone"] = JSONObject().put("stringValue", phone)
    }
    getCachedFcmToken()?.let { token ->
      fields["fcmToken"] = JSONObject().put("stringValue", token)
    }
    return patchFirestoreFields(uid = user.uid, fields = fields)
  }
}
