@file:Suppress("DEPRECATION")

package echo.music.iad1tya.ui.screens

import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import echo.music.iad1tya.R
import echo.music.iad1tya.data.firebase.FirebaseAuthResult
import echo.music.iad1tya.data.firebase.FirebaseManager
import kotlinx.coroutines.launch

data class OnboardingSlideData(
  val icon: ImageVector,
  val badge: String,
  val title: String,
  val subtitle: String,
  val highlights: List<String>
)

@Composable
fun OnboardingScreen(
  onComplete: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  val slides = remember {
    listOf(
      OnboardingSlideData(
        icon = Icons.Rounded.Bolt,
        badge = "ADAPTIVE FAST-START STREAMING",
        title = "Built for Mobile Networks",
        subtitle = "Small range requests, resilient retries, and smart caching reduce startup delay while adapting playback to changing network conditions.",
        highlights = listOf(
          "Low-buffer startup tuned for mobile data",
          "Adaptive quality on constrained connections",
          "Smart disk cache for recently played audio"
        )
      ),
      OnboardingSlideData(
        icon = Icons.Rounded.Translate,
        badge = "WORD-BY-WORD LYRICS",
        title = "Interactive Real-time Lyrics",
        subtitle = "Apple Music-inspired word-by-word synchronized animations, live vocal tracking, and instant AI translation into multiple languages.",
        highlights = listOf(
          "Synchronized animated karaoke display",
          "Tap any lyric line to jump in audio",
          "AI translation powered by OpenRouter & Gemini"
        )
      ),
      OnboardingSlideData(
        icon = Icons.Rounded.SurroundSound,
        badge = "STUDIO AUDIO ENGINE",
        title = "Axion Studio DSP & Spatial Audio",
        subtitle = "Fine-tune your sound with equalizer controls, spatial stereo widening, and the Bujjagimpu gentle sleep-timer fade-out.",
        highlights = listOf(
          "10-band parametric equalizer presets",
          "Spatial stereo widening for headphones",
          "Bujjagimpu gentle volume fadeout timer"
        )
      ),
      OnboardingSlideData(
        icon = Icons.Rounded.Person,
        badge = "CLOUD SYNC & PRIVACY",
        title = "Your Music, Everywhere",
        subtitle = "Create a free account to back up playlists and listening stats across devices, or continue completely offline as a guest.",
        highlights = listOf(
          "Seamless multi-device playlist sync",
          "100% ad-free & non-commercial",
          "Optional local-only guest mode"
        )
      )
    )
  }

  val pagerState = rememberPagerState(pageCount = { slides.size })

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0A0E12))
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 24.dp)
        .padding(top = 40.dp, bottom = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Top Navigation / Skip
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          AnimatedBrandMark(modifier = Modifier.size(34.dp))
          Text(
            text = "Tunevya Setup",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.7f),
            fontWeight = FontWeight.SemiBold
          )
        }

        if (pagerState.currentPage < slides.size - 1) {
          TextButton(
            onClick = {
              scope.launch { pagerState.animateScrollToPage(slides.lastIndex) }
            }
          ) {
            Text(
              text = "Skip tour",
              color = Color.White.copy(alpha = 0.6f),
              fontWeight = FontWeight.Medium
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Content Pager
      HorizontalPager(
        state = pagerState,
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
      ) { pageIndex ->
        if (pageIndex < slides.size - 1) {
          FeatureSlideView(slide = slides[pageIndex])
        } else {
          AccountSetupSlideView(
            onComplete = onComplete
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      // Bottom Carousel Indicators & Controls
      if (pagerState.currentPage < slides.size - 1) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Dots Indicator
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in slides.indices) {
              val isSelected = pagerState.currentPage == i
              Box(
                modifier = Modifier
                  .height(8.dp)
                  .width(if (isSelected) 24.dp else 8.dp)
                  .clip(CircleShape)
                  .background(
                    if (isSelected) Color(0xFF49E5B4)
                    else Color.White.copy(alpha = 0.2f)
                  )
              )
            }
          }

          // Next Button
          Button(
            onClick = {
              scope.launch {
                pagerState.animateScrollToPage(pagerState.currentPage + 1)
              }
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color(0xFF49E5B4),
              contentColor = Color.Black
            )
          ) {
            Text("Next", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun AnimatedBrandMark(modifier: Modifier = Modifier) {
  val motion = rememberInfiniteTransition(label = "brand-mark-motion")
  val pulse by motion.animateFloat(
    initialValue = 0.94f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(1400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "brand-mark-pulse",
  )
  val rotation by motion.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(6000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "brand-mark-orbit",
  )

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer { rotationZ = rotation }
        .border(
          1.5.dp,
          Brush.sweepGradient(
            listOf(Color.Transparent, Color(0xFF8EF5D4), Color.Transparent)
          ),
          CircleShape,
        )
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(5.dp)
        .graphicsLayer {
          scaleX = pulse
          scaleY = pulse
        }
        .clip(CircleShape)
        .background(Color(0xFF123821)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(R.drawable.ic_tunevya_logo),
        contentDescription = "Tunevya",
        modifier = Modifier.fillMaxSize(0.7f),
      )
    }
  }
}

@Composable
private fun FeatureSlideView(slide: OnboardingSlideData) {
  val motion = rememberInfiniteTransition(label = "feature-icon-motion")
  val pulse by motion.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(1500, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "feature-icon-pulse",
  )
  val rotation by motion.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(7000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "feature-icon-orbit",
  )

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(vertical = 12.dp)
      .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    // One low-cost pulse + orbit; no blur or bitmap allocation per frame.
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.size(120.dp)
    ) {
      Box(
        modifier = Modifier
          .size(116.dp)
          .graphicsLayer { rotationZ = rotation }
          .border(
            width = 2.dp,
            brush = Brush.sweepGradient(
              listOf(
                Color.Transparent,
                Color(0xFF8EF5D4),
                Color(0xFF49E5B4),
                Color.Transparent,
              )
            ),
            shape = CircleShape,
          )
      )
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(96.dp)
          .graphicsLayer {
            scaleX = pulse
            scaleY = pulse
          }
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              listOf(Color(0xFF123821), Color(0xFF061109))
            )
          )
          .border(1.dp, Color(0xFF8EF5D4).copy(alpha = 0.65f), CircleShape)
      ) {
        Icon(
          imageVector = slide.icon,
          contentDescription = null,
          tint = Color(0xFF57F59D),
          modifier = Modifier.size(48.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // Badge
    Text(
      text = slide.badge,
      color = Color(0xFF8EF5D4),
      fontWeight = FontWeight.Bold,
      fontSize = 11.sp,
      letterSpacing = 1.5.sp
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Title
    Text(
      text = slide.title,
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(12.dp))

    // Subtitle
    Text(
      text = slide.subtitle,
      color = Color.White.copy(alpha = 0.7f),
      fontSize = 14.sp,
      lineHeight = 20.sp,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(horizontal = 8.dp)
    )

    Spacer(modifier = Modifier.height(24.dp))

    // Highlights Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1610))
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        slide.highlights.forEach { text ->
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0xFF49E5B4).copy(alpha = 0.2f)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color(0xFF49E5B4),
                modifier = Modifier.size(13.dp)
              )
            }
            Text(
              text = text,
              color = Color.White.copy(alpha = 0.9f),
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AccountSetupSlideView(
  onComplete: () -> Unit
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Login, 1 = Register

  var emailOrUser by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var isLoading by remember { mutableStateOf(false) }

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
                Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                onComplete()
              }
              is FirebaseAuthResult.Error -> {
                Toast.makeText(context, res.error, Toast.LENGTH_LONG).show()
              }
            }
          }
        } else {
          Toast.makeText(context, "Google ID token missing. Check Firebase SHA-1 setup.", Toast.LENGTH_LONG).show()
        }
      } catch (e: ApiException) {
        Log.e("TunevyaAuth", "Onboarding GoogleSignIn code=${e.statusCode}", e)
        Toast.makeText(context, FirebaseManager.formatGoogleSignInError(e.statusCode), Toast.LENGTH_LONG).show()
      }
    }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState()),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Text(
      text = "Get Started with Tunevya",
      color = Color.White,
      fontWeight = FontWeight.Bold,
      fontSize = 24.sp,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = "Sync playlists or enjoy completely offline as a guest",
      color = Color.White.copy(alpha = 0.65f),
      fontSize = 13.sp,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(18.dp))

    // Login / Register Tabs
    TabRow(
      selectedTabIndex = selectedTab,
      containerColor = Color(0xFF0B140E),
      contentColor = Color(0xFF49E5B4),
      indicator = { tabPositions ->
        TabRowDefaults.SecondaryIndicator(
          modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
          color = Color(0xFF49E5B4)
        )
      },
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
    ) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = {
          Text(
            "Sign In",
            fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal,
            color = if (selectedTab == 0) Color(0xFF49E5B4) else Color.White.copy(alpha = 0.6f)
          )
        }
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = {
          Text(
            "Create Account",
            fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal,
            color = if (selectedTab == 1) Color(0xFF49E5B4) else Color.White.copy(alpha = 0.6f)
          )
        }
      )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Form inputs
    OutlinedTextField(
      value = emailOrUser,
      onValueChange = { emailOrUser = it },
      label = { Text("Email address") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF49E5B4),
        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
        focusedLabelColor = Color(0xFF49E5B4),
        unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White
      ),
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp)
    )

    Spacer(modifier = Modifier.height(10.dp))

    OutlinedTextField(
      value = password,
      onValueChange = { password = it },
      label = { Text("Password") },
      singleLine = true,
      visualTransformation = PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF49E5B4),
        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
        focusedLabelColor = Color(0xFF49E5B4),
        unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White
      ),
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp)
    )

    if (selectedTab == 1) {
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = confirmPassword,
        onValueChange = { confirmPassword = it },
        label = { Text("Confirm Password") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = Color(0xFF49E5B4),
          unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
          focusedLabelColor = Color(0xFF49E5B4),
          unfocusedLabelColor = Color.White.copy(alpha = 0.5f),
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White
        ),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
      )
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Primary Auth Button (Firebase Auth)
    OutlinedButton(
      onClick = {
        val webClientId = FirebaseManager.getGoogleWebClientId(context)
        if (webClientId.isNullOrBlank()) {
          Toast.makeText(context, "default_web_client_id missing. Check google-services.json.", Toast.LENGTH_LONG).show()
        } else {
          val gso =
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
              .requestIdToken(webClientId)
              .requestEmail()
              .build()
          googleSignInLauncher.launch(GoogleSignIn.getClient(context, gso).signInIntent)
        }
      },
      enabled = !isLoading,
      shape = RoundedCornerShape(16.dp),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
    ) {
      Text(
        text = "Continue with Google",
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp
      )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Button(
      onClick = {
        val email = emailOrUser.trim()
        if (email.isBlank() || password.isBlank()) {
          Toast.makeText(context, "Please enter your email and password", Toast.LENGTH_SHORT).show()
          return@Button
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
          Toast.makeText(context, "Enter a valid email address", Toast.LENGTH_SHORT).show()
          return@Button
        }

        if (selectedTab == 1) {
          // Registration flow
          if (password != confirmPassword) {
            Toast.makeText(context, "Passwords do not match", Toast.LENGTH_SHORT).show()
            return@Button
          }
          if (password.length < 6) {
            Toast.makeText(context, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show()
            return@Button
          }

          scope.launch {
            isLoading = true
            val result = FirebaseManager.signUp(
              email = email,
              password = password,
              displayName = email.substringBefore("@")
            )
            isLoading = false
            when (result) {
              is FirebaseAuthResult.Success -> {
                Toast.makeText(context, result.message, Toast.LENGTH_LONG).show()
                onComplete()
              }
              is FirebaseAuthResult.Error -> {
                Toast.makeText(context, result.error, Toast.LENGTH_LONG).show()
              }
            }
          }
        } else {
          // Sign In flow
          scope.launch {
            isLoading = true
            val result = FirebaseManager.signIn(email = email, password = password)
            isLoading = false
            when (result) {
              is FirebaseAuthResult.Success -> {
                Toast.makeText(context, result.message, Toast.LENGTH_SHORT).show()
                onComplete()
              }
              is FirebaseAuthResult.Error -> {
                Toast.makeText(context, result.error, Toast.LENGTH_LONG).show()
              }
            }
          }
        }
      },
      enabled = !isLoading,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = Color(0xFF49E5B4),
        contentColor = Color.Black
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          color = Color.Black,
          strokeWidth = 2.dp,
          modifier = Modifier.size(20.dp)
        )
      } else {
        Text(
          text = if (selectedTab == 0) "Sign In" else "Create Free Account",
          fontWeight = FontWeight.Bold,
          fontSize = 15.sp
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Skip / Guest Mode
    TextButton(
      onClick = onComplete,
      modifier = Modifier.fillMaxWidth()
    ) {
      Text(
        text = "Continue as Guest (Offline Mode)",
        color = Color(0xFF8EF5D4),
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp
      )
    }
  }
}
