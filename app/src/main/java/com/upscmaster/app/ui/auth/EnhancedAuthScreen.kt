package com.upscmaster.app.ui.auth

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun EnhancedAuthScreen(
    googleEnabled: Boolean,
    message: String?,
    isWorking: Boolean,
    firebaseReady: Boolean,
    onSkip: () -> Unit,
    onEmailLogin: (email: String, password: String, name: String, isSignUp: Boolean) -> Unit,
    onGoogleLogin: () -> Unit,
    onForgotPassword: (email: String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    
    // Animation states
    var animationStarted by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        animationStarted = true
    }
    
    // Background animation
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val backgroundOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "backgroundOffset"
    )
    
    // Card animations
    val cardScale by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0.8f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cardScale"
    )
    
    val contentAlpha by animateFloatAsState(
        targetValue = if (animationStarted) 1f else 0f,
        animationSpec = tween(800, delayMillis = 300),
        label = "contentAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A0A2E).copy(alpha = 1f - backgroundOffset * 0.3f),
                        Color(0xFF1A237E).copy(alpha = 0.9f + backgroundOffset * 0.1f),
                        Color(0xFF000051).copy(alpha = 1f - backgroundOffset * 0.2f),
                        Color(0xFF3F51B5).copy(alpha = 0.7f + backgroundOffset * 0.3f),
                        Color(0xFF9C27B0).copy(alpha = 0.5f + backgroundOffset * 0.4f),
                        Color(0xFF673AB7).copy(alpha = 0.6f + backgroundOffset * 0.4f)
                    ),
                    center = androidx.compose.ui.geometry.Offset(
                        0.5f + kotlin.math.sin(backgroundOffset * 2 * kotlin.math.PI).toFloat() * 0.1f,
                        0.5f + kotlin.math.cos(backgroundOffset * 2 * kotlin.math.PI).toFloat() * 0.1f
                    ),
                    radius = 1200f + backgroundOffset * 300f
                )
            )
    ) {
        
        // Animated particles in background
        repeat(12) { index ->
            val angle = (index * 30f) + (backgroundOffset * 360f)
            val distance = 150f + (index * 20f) + (backgroundOffset * 50f)
            val x = kotlin.math.cos(Math.toRadians(angle.toDouble())).toFloat() * distance
            val y = kotlin.math.sin(Math.toRadians(angle.toDouble())).toFloat() * distance
            
            val particleScale by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween((1500 + index * 200), easing = EaseInOutCubic),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "particle$index"
            )
            
            Box(
                modifier = Modifier
                    .offset(x.dp, y.dp)
                    .size((8 + index).dp)
                    .scale(particleScale)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD700).copy(alpha = 0.7f),
                                Color(0xFFFF6D00).copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Animated header
            AnimatedVisibility(
                visible = animationStarted,
                enter = fadeIn(
                    animationSpec = tween(1000)
                ) + slideInVertically(
                    animationSpec = tween(800),
                    initialOffsetY = { -it / 2 }
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Pulsing logo
                    val logoScale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = EaseInOutCubic),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "logoScale"
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .scale(logoScale)
                            .clip(CircleShape)
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFFD700),
                                        Color(0xFFFF8F00),
                                        Color(0xFFE65100)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Z",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    Text(
                        text = "Welcome to Zenith",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "Master UPSC with Smart Learning",
                        fontSize = 16.sp,
                        color = Color(0xFFFFD700),
                        letterSpacing = 0.5.sp
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "powered by Aidhunik",
                        fontSize = 16.sp,
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Main login card with intense animations
            AnimatedVisibility(
                visible = animationStarted,
                enter = fadeIn(
                    animationSpec = tween(800, delayMillis = 500)
                ) + scaleIn(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    initialScale = 0.8f
                )
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(cardScale),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White.copy(alpha = 0.95f)
                    ),
                    elevation = CardDefaults.cardElevation(
                        defaultElevation = 20.dp
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Mode toggle with animation
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Color.Gray.copy(alpha = 0.1f),
                                    RoundedCornerShape(25.dp)
                                )
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("Sign In", "Sign Up").forEachIndexed { index, text ->
                                val isSelected = (index == 1) == isSignUp
                                
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (isSelected) {
                                                Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color(0xFF1A237E),
                                                        Color(0xFF3F51B5)
                                                    )
                                                )
                                            } else {
                                                Brush.horizontalGradient(
                                                    colors = listOf(Color.Transparent, Color.Transparent)
                                                )
                                            },
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                        .clickable { isSignUp = (index == 1) }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = text,
                                        color = if (isSelected) Color.White else Color(0xFF1A237E),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 16.sp
                                    )
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Form fields with animations
                        AnimatedVisibility(
                            visible = isSignUp,
                            enter = slideInVertically() + fadeIn(),
                            exit = slideOutVertically() + fadeOut()
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("Full Name") },
                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = null)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF3F51B5),
                                    focusedLabelColor = Color(0xFF3F51B5),
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black,
                                    cursorColor = Color(0xFF3F51B5)
                                )
                            )
                        }
                        
                        if (isSignUp) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                        
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email") },
                            leadingIcon = {
                                Icon(Icons.Default.Email, contentDescription = null)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF3F51B5),
                                focusedLabelColor = Color(0xFF3F51B5),
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                cursorColor = Color(0xFF3F51B5)
                            )
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            leadingIcon = {
                                Icon(Icons.Default.Lock, contentDescription = null)
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF3F51B5),
                                focusedLabelColor = Color(0xFF3F51B5),
                                focusedTextColor = Color.Black,
                                unfocusedTextColor = Color.Black,
                                cursorColor = Color(0xFF3F51B5)
                            )
                        )
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Action button with gradient
                        Button(
                            onClick = {
                                onEmailLogin(email, password, name, isSignUp)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent
                            ),
                            enabled = !isWorking && firebaseReady
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color(0xFF1A237E),
                                                Color(0xFF3F51B5),
                                                Color(0xFF9C27B0)
                                            )
                                        ),
                                        shape = RoundedCornerShape(16.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isWorking) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (isSignUp) "Create Account" else "Sign In",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        
                        // Error message
                        if (!message.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFFFEBEE)
                                )
                            ) {
                                Text(
                                    text = message,
                                    fontSize = 14.sp,
                                    color = Color(0xFFB00020),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Forgot password
                        if (!isSignUp && email.isNotBlank()) {
                            TextButton(
                                onClick = { onForgotPassword(email) },
                                enabled = !isWorking
                            ) {
                                Text(
                                    text = "Forgot password?",
                                    fontSize = 14.sp,
                                    color = Color(0xFF3F51B5)
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Google login button
                        OutlinedButton(
                            onClick = onGoogleLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                            enabled = googleEnabled && !isWorking,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFF1A237E)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Continue with Google",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        
                        if (!firebaseReady || !googleEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (!firebaseReady) "Firebase not ready" else "Google login not configured",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Skip button with pulse animation
        val skipScale by infiniteTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = EaseInOutCubic),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skipScale"
        )
        
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .scale(skipScale)
        ) {
            Text(
                text = "Skip",
                color = Color(0xFFFFD700),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}