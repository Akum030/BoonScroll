package com.upscmaster.app.ui.splash

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Button
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.upscmaster.app.MainActivity
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.ui.auth.AuthActivity
import com.upscmaster.app.util.CrashLogger
import com.upscmaster.app.ui.theme.UPSCMasterTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import javax.inject.Inject

@SuppressLint("CustomSplashScreen")
@AndroidEntryPoint
class SplashActivity : ComponentActivity() {

    @Inject
    lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Simple fullscreen - set before anything else
        try {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN
            )
        } catch (e: Exception) {
            // Continue without fullscreen if it fails
        }
        
        if (CrashLogger.hasCrash(this)) {
            setupCrashUI()
            return
        }

        setContent {
            UPSCMasterTheme {
                DynamicSplashScreen(
                    onAnimationComplete = { navigateToNextScreen() }
                )
            }
        }
    }
    
    private fun setupCrashUI() {
        // Minimal UI to avoid black screen
        val root = FrameLayout(this)
        root.setBackgroundColor(0xFF1A237E.toInt())
        
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        val title = TextView(this).apply {
            text = "Last launch crashed"
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val log = TextView(this).apply {
            text = CrashLogger.getCrashLog(this@SplashActivity)?.take(2000) ?: "No log"
            textSize = 12f
            setTextColor(0xFFE0E0E0.toInt())
        }
        val btn = Button(this).apply {
            text = "Continue"
            setOnClickListener {
                CrashLogger.clearCrash(this@SplashActivity)
                navigateToNextScreen()
            }
        }
        container.addView(title)
        container.addView(log)
        container.addView(btn)
        root.addView(container)
        setContentView(root)
    }
    
    private fun navigateToNextScreen() {
        // Check if user has a valid logged-in session (not just guest)
        val intent = if (sessionManager.isLoggedIn()) {
            // User is logged in with valid session -> go to main app
            Intent(this, MainActivity::class.java)
        } else {
            // First time or guest expired -> show auth screen
            Intent(this, AuthActivity::class.java)
        }
        // Clear all previous activities to prevent navigation loops
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}

@Composable
fun DynamicSplashScreen(onAnimationComplete: () -> Unit) {
    var animationStarted by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        animationStarted = true
        delay(2500) // 2.5 seconds for full animation experience
        onAnimationComplete()
    }
    
    // Animated background colors
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val backgroundOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backgroundOffset"
    )
    
    // Logo animations
    val logoScale by animateFloatAsState(
        targetValue = if (animationStarted) 1.2f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "logoScale"
    )
    
    val logoRotation by animateFloatAsState(
        targetValue = if (animationStarted) 360f else 0f,
        animationSpec = tween(1500, easing = FastOutSlowInEasing),
        label = "logoRotation"
    )
    
    val textAlpha by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0f,
        animationSpec = tween(1000, delayMillis = 800),
        label = "textAlpha"
    )
    
    // Particle animations
    val particleScale1 by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "particle1"
    )
    
    val particleScale2 by infiniteTransition.animateFloat(
        initialValue = 1.5f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "particle2"
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0F0F23).copy(alpha = 1f - backgroundOffset * 0.3f),
                        Color(0xFF1A237E).copy(alpha = 0.9f + backgroundOffset * 0.1f),
                        Color(0xFF000051).copy(alpha = 1f - backgroundOffset * 0.2f),
                        Color(0xFF3F51B5).copy(alpha = 0.7f + backgroundOffset * 0.3f),
                        Color(0xFF9C27B0).copy(alpha = 0.5f + backgroundOffset * 0.5f)
                    ),
                    center = androidx.compose.ui.geometry.Offset(0.5f + backgroundOffset * 0.1f, 0.5f + backgroundOffset * 0.1f),
                    radius = 1000f + backgroundOffset * 200f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        
        // Background particles
        repeat(8) { index ->
            val angle = (index * 45f) + (backgroundOffset * 180f)
            val distance = 200f + (backgroundOffset * 100f)
            val x = kotlin.math.cos(Math.toRadians(angle.toDouble())).toFloat() * distance
            val y = kotlin.math.sin(Math.toRadians(angle.toDouble())).toFloat() * distance
            
            Box(
                modifier = Modifier
                    .offset(x.dp, y.dp)
                    .size((20 + index * 2).dp)
                    .scale(if (index % 2 == 0) particleScale1 else particleScale2)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD700).copy(alpha = 0.8f),
                                Color(0xFFFF6D00).copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        
        // Main content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo/Icon placeholder
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .scale(logoScale)
                    .rotate(logoRotation)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFD700),
                                Color(0xFFFF8F00),
                                Color(0xFFE65100),
                                Color(0xFFFF5722)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                // Book icon: two pages + spine
                Box(contentAlignment = Alignment.Center) {
                    // Left page
                    Box(
                        modifier = Modifier
                            .offset(x = (-13).dp)
                            .width(28.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(topStart = 5.dp, bottomStart = 5.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                    )
                    // Right page (slightly translucent for depth)
                    Box(
                        modifier = Modifier
                            .offset(x = 13.dp)
                            .width(28.dp)
                            .height(36.dp)
                            .clip(RoundedCornerShape(topEnd = 5.dp, bottomEnd = 5.dp))
                            .background(Color.White.copy(alpha = 0.72f))
                    )
                    // Book spine
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(36.dp)
                            .background(Color(0xFFFF8F00))
                    )
                    // Gold sparkle star (top-right of logo)
                    Box(
                        modifier = Modifier
                            .offset(x = 28.dp, y = (-28).dp)
                    ) {
                        Text(
                            text = "✦",
                            fontSize = 14.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // App name with typewriter effect
            AnimatedVisibility(
                visible = animationStarted,
                enter = fadeIn(
                    animationSpec = tween(1000, delayMillis = 500)
                ) + slideInVertically(
                    animationSpec = tween(800, delayMillis = 500),
                    initialOffsetY = { it / 2 }
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "BOONSCROLL",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 3.sp,
                        modifier = Modifier.scale(logoScale.coerceAtMost(1f))
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Scroll Your Way to Success",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFFD700).copy(alpha = textAlpha),
                        letterSpacing = 1.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Text(
                        text = "Powered by Aidhunik",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFD700),
                        letterSpacing = 2.sp
                    )
                }
            }
        }
        
        // Loading indicator at bottom
        AnimatedVisibility(
            visible = animationStarted,
            enter = fadeIn(animationSpec = tween(800, delayMillis = 1500)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(4) { index ->
                    val delay = index * 200
                    val dotScale by infiniteTransition.animateFloat(
                        initialValue = 0.5f,
                        targetValue = 1.2f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600, delayMillis = delay, easing = EaseInOutCubic),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dot$index"
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .scale(dotScale)
                            .clip(CircleShape)
                            .background(Color(0xFFFFD700))
                    )
                }
            }
        }
    }
}
