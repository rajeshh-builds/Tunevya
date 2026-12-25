package echo.music.iad1tya.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import echo.music.iad1tya.R
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import echo.music.iad1tya.data.firebase.FirebaseAuthResult
import echo.music.iad1tya.data.firebase.FirebaseManager
import echo.music.iad1tya.notifications.HabitNotificationManager
import echo.music.iad1tya.ui.theme.TunevyaChip
import echo.music.iad1tya.ui.theme.TunevyaEmeraldMint
import echo.music.iad1tya.ui.theme.TunevyaLoadingIndicator
import echo.music.iad1tya.ui.theme.TunevyaMidnightBlack
import echo.music.iad1tya.ui.theme.TunevyaTokens
import java.io.File
import kotlinx.coroutines.launch

private const val PROFILE_PREFS = "tunevya_profile"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_USERNAME = "username"
private const val AVATAR_FILE_NAME = "tunevya_avatar.jpg"
private val ALL_LANGUAGES = listOf("Telugu", "Hindi", "Tamil", "Malayalam", "Kannada", "English")

fun getLocalProfileAvatarFile(context: Context): File? {
  val f = File(context.filesDir, AVATAR_FILE_NAME)
  return if (f.exists() && f.length() > 0L) f else null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
  navController: NavController,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val prefs = remember { context.getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE) }
  val fbUser by FirebaseManager.currentUser.collectAsState()
  val isSignedIn = fbUser != null

  var displayName by remember(fbUser?.uid) {
    mutableStateOf(
      fbUser?.displayName?.takeIf { it.isNotBlank() }
        ?: prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
        ?: "Tunevya Listener"
    )
  }
  var username by remember {
    mutableStateOf(
      prefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() } ?: "@tunevya"
    )
  }
  var selectedLanguages by remember {
    mutableStateOf(HabitNotificationManager.getPreferredLanguages(context).toSet())
  }
  var avatarVersion by remember { mutableIntStateOf(0) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showAuthDialog by remember { mutableStateOf(false) }
  var isSyncing by remember { mutableStateOf(false) }

  var dailyMixEnabled by remember {
    mutableStateOf(HabitNotificationManager.isChannelEnabled(context, HabitNotificationManager.CHANNEL_DAILY_MIX))
  }
  var resumeEnabled by remember {
    mutableStateOf(HabitNotificationManager.isChannelEnabled(context, HabitNotificationManager.CHANNEL_RESUME))
  }
  var weeklyRecapEnabled by remember {
    mutableStateOf(HabitNotificationManager.isChannelEnabled(context, HabitNotificationManager.CHANNEL_WEEKLY_RECAP))
  }
  var newReleasesEnabled by remember {
    mutableStateOf(HabitNotificationManager.isChannelEnabled(context, HabitNotificationManager.CHANNEL_NEW_RELEASES))
  }

  val totalPlays = remember { HabitNotificationManager.getTotalPlays(context) }
  val activeAlertsCount =
    listOf(dailyMixEnabled, resumeEnabled, weeklyRecapEnabled, newReleasesEnabled).count { it }
  val avatarFile = remember(avatarVersion) { getLocalProfileAvatarFile(context) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        runCatching {
          context.contentResolver.openInputStream(uri)?.use { input ->
            File(context.filesDir, AVATAR_FILE_NAME).outputStream().use { output ->
              input.copyTo(output)
            }
          }
          avatarVersion++
        }
      }
    }

  val googleSignInLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
      try {
        val account = task.getResult(ApiException::class.java)
        val idToken = account?.idToken
        if (!idToken.isNullOrBlank()) {
          scope.launch {
            val res = FirebaseManager.signInWithGoogleIdToken(idToken)
            when (res) {
              is FirebaseAuthResult.Success -> {
                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                showAuthDialog = false
              }
              is FirebaseAuthResult.Error -> {
                Log.e("TunevyaAuth", "Firebase Google credential sign-in failed: ${res.error}")
                Toast.makeText(context, res.error, Toast.LENGTH_LONG).show()
              }
            }
          }
        } else {
          val msg = "Google ID token missing. Check Firebase OAuth Web Client ID & SHA-1."
          Log.e("TunevyaAuth", msg)
          Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
      } catch (e: ApiException) {
        val msg = FirebaseManager.formatGoogleSignInError(e.statusCode)
        Log.e("TunevyaAuth", "GoogleSignIn ApiException code=${e.statusCode}: ${e.message}", e)
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
      }
    }

  val startGoogleSignIn: () -> Unit = {
    val webClientId = FirebaseManager.getGoogleWebClientId(context)
    if (webClientId.isNullOrBlank()) {
      val msg = "default_web_client_id missing. Check google-services.json & rebuild."
      Log.e("TunevyaAuth", msg)
      Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
    } else {
      Log.i("TunevyaAuth", "Launching Google Sign-In with webClientId=${webClientId.take(18)}...")
      val gso =
        GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
          .requestIdToken(webClientId)
          .requestEmail()
          .build()
      googleSignInLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
    }
  }

  val groupBg = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f)
  val borderColor = MaterialTheme.colorScheme.outlineVariant
  val dividerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding =
      PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateTopPadding() + 8.dp,
        bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 28.dp,
      ),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // 1. Modern Compact Profile Hero
    item(key = "profile_hero") {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
              Brush.linearGradient(
                colors =
                  listOf(
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    groupBg,
                  )
              )
            )
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(18.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
          Box(
            contentAlignment = Alignment.BottomEnd,
            modifier =
              Modifier.size(72.dp).clickable {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(72.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                  .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
            ) {
              if (avatarFile != null) {
                AsyncImage(
                  model = "${avatarFile.absolutePath}?v=$avatarVersion",
                  contentDescription = "Profile photo",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize().clip(CircleShape),
                )
              } else {
                Image(
                  painter = painterResource(R.drawable.ic_tunevya_logo),
                  contentDescription = "Default profile avatar",
                  modifier = Modifier.size(44.dp),
                )
              }
            }
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(24.dp)
                  .clip(CircleShape)
                  .background(MaterialTheme.colorScheme.primary)
                  .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
            ) {
              Icon(
                painter = painterResource(R.drawable.edit),
                contentDescription = "Upload photo",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(12.dp),
              )
            }
          }

          Spacer(Modifier.width(16.dp))

          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = username,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text =
                if (fbUser != null) {
                  val badge = if (fbUser!!.isEmailVerified) "Verified" else "Unverified"
                  "${fbUser!!.email} • $badge"
                } else {
                  "Guest • Sign in to sync"
                },
              style = MaterialTheme.typography.bodySmall,
              color =
                if (fbUser?.isEmailVerified == true) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(Modifier.height(16.dp))

        Row(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Button(
            onClick = { showEditDialog = true },
            shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TunevyaEmeraldMint,
                contentColor = TunevyaMidnightBlack,
              ),
            modifier = Modifier.weight(1f).height(42.dp),
          ) {
            Text("Edit Profile", fontWeight = FontWeight.SemiBold, maxLines = 1)
          }
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier.weight(1f).height(42.dp),
          ) {
            Text(
              "Upload Photo",
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.Medium,
              maxLines = 1,
            )
          }
        }
      }
    }

    // 2. Clean 3-Column Stats Strip
    item(key = "profile_stats_strip") {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        ProfileStatTile(label = "Plays", value = "$totalPlays", modifier = Modifier.weight(1f))
        ProfileStatTile(label = "Alerts On", value = "$activeAlertsCount/4", modifier = Modifier.weight(1f))
        ProfileStatTile(label = "Cloud", value = if (isSignedIn) "Synced" else "Local", modifier = Modifier.weight(1f))
      }
    }

    // 3. Music Language Interests (powers recommendations & habit notifications)
    item(key = "profile_interests") {
      Column {
        Text(
          text = "MUSIC INTERESTS (RECOMMENDATIONS & ALERTS)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
          ALL_LANGUAGES.forEach { lang ->
            val selected = lang in selectedLanguages
            TunevyaChip(
              text = lang,
              selected = selected,
              onClick = {
                val updated =
                  if (selected && selectedLanguages.size > 1) selectedLanguages - lang
                  else selectedLanguages + lang
                selectedLanguages = updated
                HabitNotificationManager.setPreferredLanguages(context, updated.toList())
                if (isSignedIn) {
                  scope.launch {
                    FirebaseManager.syncUserProfile(displayName, username, updated.toList(), totalPlays)
                  }
                }
              },
            )
          }
        }
      }
    }

    // 4. Grouped Account & Library List
    item(key = "profile_group_account") {
      Column {
        Text(
          text = "ACCOUNT & LIBRARY",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(groupBg)
              .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        ) {
          if (!isSignedIn) {
            ProfileGroupedRow(
              iconRes = R.drawable.person,
              title = "Sign In / Register",
              subtitle = "Email verification & Google Sign-In",
              onClick = { showAuthDialog = true },
            )
          } else {
            if (fbUser?.isEmailVerified == false) {
              ProfileGroupedRow(
                iconRes = R.drawable.info,
                title = "Verify Email Address",
                subtitle = "Tap to resend Firebase verification email",
                onClick = {
                  scope.launch {
                    val sent = FirebaseManager.sendEmailVerification()
                    val verified = FirebaseManager.reloadUser()
                    Toast.makeText(
                      context,
                      when {
                        verified -> "Email verified!"
                        sent -> "Verification email sent! Check your inbox."
                        else -> "Could not send email right now."
                      },
                      Toast.LENGTH_SHORT,
                    ).show()
                  }
                },
              )
              HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
            }
            ProfileGroupedRow(
              iconRes = R.drawable.person,
              title = if (isSyncing) "Syncing..." else "Sync Profile to Cloud",
              subtitle = fbUser?.email.orEmpty(),
              onClick = {
                if (!isSyncing) {
                  isSyncing = true
                  scope.launch {
                    val ok =
                      FirebaseManager.syncUserProfile(
                        displayName,
                        username,
                        selectedLanguages.toList(),
                        totalPlays,
                      )
                    isSyncing = false
                    Toast.makeText(
                      context,
                      if (ok) "Profile synced to Firebase!"
                      else "Firestore sync failed — publish Firestore Rules & check internet.",
                      Toast.LENGTH_LONG,
                    ).show()
                  }
                }
              },
            )
            HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
            ProfileGroupedRow(
              iconRes = R.drawable.logout,
              title = "Sign Out",
              subtitle = "Sign out of your Firebase account",
              onClick = {
                FirebaseManager.signOut()
                FirebaseManager.getGoogleWebClientId(context)?.let { clientId ->
                  val gso =
                    GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                      .requestIdToken(clientId)
                      .requestEmail()
                      .build()
                  GoogleSignIn.getClient(context, gso).signOut()
                }
                Toast.makeText(context, "Signed out", Toast.LENGTH_SHORT).show()
              },
            )
          }
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
          ProfileGroupedRow(
            iconRes = R.drawable.stats,
            title = "Listening Stats",
            subtitle = "Top songs, artists & weekly recap",
            onClick = { navController.navigate("stats") },
          )
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
          ProfileGroupedRow(
            iconRes = R.drawable.music_history,
            title = "History",
            subtitle = "Recently played tracks",
            onClick = { navController.navigate("history") },
          )
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
          ProfileGroupedRow(
            iconRes = R.drawable.library_music_outlined,
            title = "Saved Content",
            subtitle = "Online playlists, albums & artists",
            onClick = { navController.navigate("account") },
          )
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(start = 58.dp))
          ProfileGroupedRow(
            iconRes = R.drawable.settings,
            title = "Settings",
            subtitle = "Theme, audio quality & playback",
            onClick = { navController.navigate("settings") },
          )
        }
      }
    }

    // 5. Smart Habit Notifications Card
    item(key = "profile_group_notifications") {
      Column {
        Text(
          text = "SMART HABIT NOTIFICATIONS",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )
        Column(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(20.dp))
              .background(groupBg)
              .border(1.dp, borderColor, RoundedCornerShape(20.dp)),
        ) {
          HabitToggleRow("Daily Mix", "Personalized ${selectedLanguages.firstOrNull() ?: "Telugu"} picks", dailyMixEnabled) {
            dailyMixEnabled = it
            HabitNotificationManager.setChannelEnabled(context, HabitNotificationManager.CHANNEL_DAILY_MIX, it)
          }
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
          HabitToggleRow("Resume Listening", "Continue your last paused track", resumeEnabled) {
            resumeEnabled = it
            HabitNotificationManager.setChannelEnabled(context, HabitNotificationManager.CHANNEL_RESUME, it)
          }
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
          HabitToggleRow("Weekly Recap", "Sunday summary of your top songs", weeklyRecapEnabled) {
            weeklyRecapEnabled = it
            HabitNotificationManager.setChannelEnabled(context, HabitNotificationManager.CHANNEL_WEEKLY_RECAP, it)
          }
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
          HabitToggleRow("New Releases", "Fresh drops matched to your taste", newReleasesEnabled) {
            newReleasesEnabled = it
            HabitNotificationManager.setChannelEnabled(context, HabitNotificationManager.CHANNEL_NEW_RELEASES, it)
          }
          HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
          Box(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            OutlinedButton(
              onClick = {
                val sent = HabitNotificationManager.sendTestNotification(context)
                val msg =
                  if (sent) "Test notification sent! Check your shade."
                  else "Allow Notification permission in Settings first."
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
              },
              shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
              modifier = Modifier.fillMaxWidth().height(42.dp),
            ) {
              Text(
                "Send Test Notification",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }

  if (showEditDialog) {
    var tempName by remember { mutableStateOf(displayName) }
    var tempUser by remember { mutableStateOf(username) }
    AlertDialog(
      onDismissRequest = { showEditDialog = false },
      title = { Text("Edit Profile") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = tempName,
            onValueChange = { tempName = it },
            label = { Text("Display Name") },
            singleLine = true,
          )
          OutlinedTextField(
            value = tempUser,
            onValueChange = { tempUser = it },
            label = { Text("Username") },
            singleLine = true,
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            displayName = tempName.trim().ifBlank { "Tunevya Listener" }
            username = tempUser.trim().ifBlank { "@tunevya" }.let { if (it.startsWith("@")) it else "@$it" }
            prefs.edit().putString(KEY_DISPLAY_NAME, displayName).putString(KEY_USERNAME, username).apply()
            if (isSignedIn) {
              scope.launch {
                FirebaseManager.syncUserProfile(displayName, username, selectedLanguages.toList(), totalPlays)
              }
            }
            showEditDialog = false
          }
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
      },
    )
  }

  if (showAuthDialog) {
    var isRegisterMode by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var regName by remember { mutableStateOf("") }
    var regUsername by remember { mutableStateOf("") }
    var regPhone by remember { mutableStateOf("") }
    var regLanguage by remember { mutableStateOf(selectedLanguages.firstOrNull() ?: "Telugu") }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
      onDismissRequest = { if (!loading) showAuthDialog = false },
      sheetState = sheetState,
      containerColor = MaterialTheme.colorScheme.surfaceContainer,
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
          Modifier.fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
      ) {
        Text(
          text = if (isRegisterMode) "Create Tunevya Account" else "Welcome to Tunevya",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Every beat finds you • Sync profile & preferences",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (loading) {
          TunevyaLoadingIndicator(size = 56.dp, modifier = Modifier.padding(vertical = 24.dp))
        } else {
          OutlinedButton(
            onClick = { startGoogleSignIn() },
            shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
            modifier = Modifier.fillMaxWidth().height(46.dp),
          ) {
            Text(
              "Continue with Google",
              color = MaterialTheme.colorScheme.onSurface,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
          ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = dividerColor)
            Text(
              text = "  OR  ",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = dividerColor)
          }

          if (isRegisterMode) {
            OutlinedTextField(
              value = regName,
              onValueChange = { regName = it },
              label = { Text("Full Name *") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
              OutlinedTextField(
                value = regUsername,
                onValueChange = { regUsername = it },
                label = { Text("Username") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = regPhone,
                onValueChange = { regPhone = it },
                label = { Text("Phone") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f),
              )
            }
          }

          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email *") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password (6+ chars) *") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
          )

          if (isRegisterMode) {
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            ) {
              ALL_LANGUAGES.forEach { lang ->
                TunevyaChip(
                  text = lang,
                  selected = regLanguage == lang,
                  onClick = { regLanguage = lang },
                )
              }
            }
          }

          errorMsg?.let {
            Text(
              text = it,
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Button(
            onClick = {
              if (email.isBlank() || password.length < 6) {
                errorMsg = "Enter a valid email and password (6+ chars)."
                return@Button
              }
              if (isRegisterMode && regName.isBlank()) {
                errorMsg = "Please enter your full name."
                return@Button
              }
              loading = true
              errorMsg = null
              scope.launch {
                val res =
                  if (isRegisterMode) {
                    FirebaseManager.signUp(
                      email = email.trim(),
                      password = password,
                      displayName = regName.trim(),
                      username = regUsername.trim(),
                      phone = regPhone.trim(),
                      preferredLanguage = regLanguage,
                    )
                  } else {
                    FirebaseManager.signIn(email.trim(), password)
                  }
                loading = false
                when (res) {
                  is FirebaseAuthResult.Success -> {
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                    showAuthDialog = false
                  }
                  is FirebaseAuthResult.Error -> errorMsg = res.error
                }
              }
            },
            shape = RoundedCornerShape(TunevyaTokens.RadiusPill),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = TunevyaEmeraldMint,
                contentColor = TunevyaMidnightBlack,
              ),
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text(
              if (isRegisterMode) "Create Account" else "Sign In",
              fontWeight = FontWeight.Bold,
            )
          }

          TextButton(onClick = { isRegisterMode = !isRegisterMode; errorMsg = null }) {
            Text(
              if (isRegisterMode) "Already have an account? Sign In"
              else "New to Tunevya? Create account"
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileStatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f))
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
        .padding(vertical = 12.dp, horizontal = 8.dp),
  ) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
    )
  }
}

@Composable
private fun ProfileGroupedRow(
  iconRes: Int,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 13.dp),
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Spacer(Modifier.width(20.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Icon(
      painter = painterResource(R.drawable.arrow_forward),
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
      modifier = Modifier.size(16.dp),
    )
  }
}

@Composable
private fun HabitToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.fillMaxWidth()
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 10.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = TunevyaMidnightBlack,
          checkedTrackColor = TunevyaEmeraldMint,
          uncheckedTrackColor = Color.Transparent,
        ),
    )
  }
}
