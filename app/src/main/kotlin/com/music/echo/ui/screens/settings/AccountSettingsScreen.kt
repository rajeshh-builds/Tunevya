package echo.music.iad1tya.ui.screens.settings

import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import echo.music.iad1tya.R
import echo.music.iad1tya.data.firebase.FirebaseAuthResult
import echo.music.iad1tya.data.firebase.FirebaseManager
import echo.music.iad1tya.LocalPlayerAwareWindowInsets
import kotlinx.coroutines.launch

private enum class TunevyaAuthMode { SIGN_IN, CREATE_ACCOUNT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountSettingsScreen(
  navController: NavController,
  scrollBehavior: TopAppBarScrollBehavior,
  highlightKey: String? = null
) {
  val context = LocalContext.current
  val resources = LocalResources.current
  val scope = rememberCoroutineScope()
  val currentUser by FirebaseManager.currentUser.collectAsStateWithLifecycle()

  var mode by rememberSaveable { mutableStateOf(TunevyaAuthMode.SIGN_IN) }
  var email by rememberSaveable { mutableStateOf("") }
  var password by rememberSaveable { mutableStateOf("") }
  var confirmPassword by rememberSaveable { mutableStateOf("") }
  var passwordVisible by rememberSaveable { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var statusMessage by rememberSaveable { mutableStateOf<String?>(null) }
  var statusIsError by rememberSaveable { mutableStateOf(false) }

  val googleSignInLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
      try {
        val account = task.getResult(ApiException::class.java)
        val idToken = account?.idToken
        if (!idToken.isNullOrBlank()) {
          scope.launch {
            isLoading = true
            val res = FirebaseManager.signInWithGoogleIdToken(idToken)
            isLoading = false
            when (res) {
              is FirebaseAuthResult.Success -> {
                statusIsError = false
                statusMessage = res.message
              }
              is FirebaseAuthResult.Error -> {
                statusIsError = true
                statusMessage = res.error
              }
            }
          }
        } else {
          statusIsError = true
          statusMessage = "Google ID token missing. Check Firebase OAuth Web Client ID & SHA-1."
        }
      } catch (e: ApiException) {
        val msg = FirebaseManager.formatGoogleSignInError(e.statusCode)
        Log.e("TunevyaAuth", "AccountSettings GoogleSignIn code=${e.statusCode}", e)
        statusIsError = true
        statusMessage = msg
      }
    }

  fun launchGoogleSignIn() {
    val webClientId = FirebaseManager.getGoogleWebClientId(context)
    if (webClientId.isNullOrBlank()) {
      statusIsError = true
      statusMessage = "default_web_client_id missing. Check google-services.json & rebuild."
      return
    }
    val gso =
      GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
        .requestIdToken(webClientId)
        .requestEmail()
        .build()
    googleSignInLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
  }

  LaunchedEffect(highlightKey) {
    if (highlightKey?.contains("create", ignoreCase = true) == true) {
      mode = TunevyaAuthMode.CREATE_ACCOUNT
    }
  }

  LaunchedEffect(currentUser?.uid) {
    if (currentUser != null) {
      password = ""
      confirmPassword = ""
    }
  }

  fun submit() {
    val normalizedEmail = email.trim().lowercase()
    val validationMessage = when {
      !Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches() ->
        resources.getString(R.string.mytunes_invalid_email)
      password.length < 6 -> "Password must contain at least 6 characters"
      mode == TunevyaAuthMode.CREATE_ACCOUNT && password != confirmPassword ->
        resources.getString(R.string.mytunes_passwords_do_not_match)
      else -> null
    }

    if (validationMessage != null) {
      statusIsError = true
      statusMessage = validationMessage
      return
    }

    scope.launch {
      isLoading = true
      statusMessage = null
      val result = if (mode == TunevyaAuthMode.SIGN_IN) {
        FirebaseManager.signIn(normalizedEmail, password)
      } else {
        FirebaseManager.signUp(
          email = normalizedEmail,
          password = password,
          displayName = normalizedEmail.substringBefore('@')
        )
      }
      when (result) {
        is FirebaseAuthResult.Success -> {
          statusIsError = false
          statusMessage = result.message
          password = ""
          confirmPassword = ""
        }
        is FirebaseAuthResult.Error -> {
          statusIsError = true
          statusMessage = result.error
        }
      }
      isLoading = false
    }
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = { Text(stringResource(R.string.account)) },
        navigationIcon = {
          IconButton(onClick = { navController.navigateUp() }) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
          }
        },
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
      )
    },
    containerColor = Color.Transparent
  ) { padding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
      item {
        Spacer(modifier = Modifier.height(4.dp))
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
          )
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = if (currentUser == null) Icons.Rounded.AccountCircle else Icons.Rounded.CheckCircle,
              contentDescription = null,
              modifier = Modifier.size(42.dp),
              tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.mytunes_sync_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = currentUser?.email?.let {
                  stringResource(R.string.mytunes_signed_in_as, it)
                } ?: stringResource(R.string.mytunes_account_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
            }
          }
        }
      }

      if (currentUser != null) {
        item {
          val verified = currentUser?.isEmailVerified == true
          Text(
            text =
              if (verified) "Email verified • ${stringResource(R.string.mytunes_sync_description)}"
              else "Email not verified yet • Check your inbox or tap below to resend.",
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (verified) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
        if (currentUser?.isEmailVerified == false) {
          item {
            OutlinedButton(
              onClick = {
                scope.launch {
                  val sent = FirebaseManager.sendEmailVerification()
                  val verified = FirebaseManager.reloadUser()
                  Toast.makeText(
                    context,
                    when {
                      verified -> "Email verified!"
                      sent -> "Verification email sent! Check your inbox."
                      else -> "Could not send verification email."
                    },
                    Toast.LENGTH_SHORT
                  ).show()
                }
              },
              modifier = Modifier.fillMaxWidth()
            ) {
              Icon(Icons.Rounded.Email, contentDescription = null)
              Spacer(modifier = Modifier.size(8.dp))
              Text("Verify / Resend Verification Email")
            }
          }
        }
        item {
          OutlinedButton(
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
              statusIsError = false
              statusMessage = null
            },
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.mytunes_sign_out))
          }
        }
      } else {
        item {
          OutlinedButton(
            onClick = ::launchGoogleSignIn,
            enabled = !isLoading,
            modifier = Modifier.fillMaxWidth().height(48.dp)
          ) {
            Text("Continue with Google", fontWeight = FontWeight.SemiBold)
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            FilterChip(
              selected = mode == TunevyaAuthMode.SIGN_IN,
              onClick = {
                mode = TunevyaAuthMode.SIGN_IN
                statusMessage = null
              },
              label = { Text(stringResource(R.string.mytunes_sign_in)) },
              modifier = Modifier.weight(1f)
            )
            FilterChip(
              selected = mode == TunevyaAuthMode.CREATE_ACCOUNT,
              onClick = {
                mode = TunevyaAuthMode.CREATE_ACCOUNT
                statusMessage = null
              },
              label = { Text(stringResource(R.string.mytunes_create_account)) },
              modifier = Modifier.weight(1f)
            )
          }
        }

        item {
          OutlinedTextField(
            value = email,
            onValueChange = {
              email = it
              statusMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.mytunes_email_address)) },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Email,
              imeAction = ImeAction.Next
            ),
            enabled = !isLoading
          )
        }

        item {
          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              statusMessage = null
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.mytunes_password)) },
            supportingText = { Text("Use at least 6 characters") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
              IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                  imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = null
                )
              }
            },
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Password,
              imeAction = if (mode == TunevyaAuthMode.CREATE_ACCOUNT) ImeAction.Next else ImeAction.Done
            ),
            enabled = !isLoading
          )
        }

        if (mode == TunevyaAuthMode.CREATE_ACCOUNT) {
          item {
            OutlinedTextField(
              value = confirmPassword,
              onValueChange = {
                confirmPassword = it
                statusMessage = null
              },
              modifier = Modifier.fillMaxWidth(),
              label = { Text(stringResource(R.string.mytunes_confirm_password)) },
              leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
              ),
              enabled = !isLoading
            )
          }
        }

        statusMessage?.let { message ->
          item {
            Text(
              text = message,
              color = if (statusIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              style = MaterialTheme.typography.bodyMedium
            )
          }
        }

        item {
          Button(
            onClick = ::submit,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            enabled = !isLoading
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
              )
            } else {
              Text(
                if (mode == TunevyaAuthMode.SIGN_IN) {
                  stringResource(R.string.mytunes_sign_in)
                } else {
                  stringResource(R.string.mytunes_create_account)
                }
              )
            }
          }
        }

        item {
          Text(
            text = stringResource(R.string.mytunes_account_security_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }

      item {
        Spacer(
          modifier = Modifier.windowInsetsPadding(
            LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
          )
        )
        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
