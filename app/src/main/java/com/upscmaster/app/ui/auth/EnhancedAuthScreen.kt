package com.upscmaster.app.ui.auth

import android.annotation.SuppressLint
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun DescopeAuthScreen(
    onAuthSuccess: (userId: String, name: String, email: String) -> Unit,
    onSkip: () -> Unit
) {
    var animationStarted by remember { mutableStateOf(false) }
    var webViewLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { animationStarted = true }

    val infiniteTransition = rememberInfiniteTransition(label = "bg")
    val bgOffset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "bgOffset"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A0A2E),
                        Color(0xFF1A237E),
                        Color(0xFF000051),
                        Color(0xFF3F51B5).copy(alpha = 0.7f),
                        Color(0xFF9C27B0).copy(alpha = 0.5f)
                    ),
                    radius = 1200f + bgOffset * 300f
                )
            )
    ) {
        // Animated particles
        repeat(8) { idx ->
            val angle = (idx * 45f) + (bgOffset * 360f)
            val distance = 120f + (idx * 25f)
            val x = kotlin.math.cos(Math.toRadians(angle.toDouble())).toFloat() * distance
            val y = kotlin.math.sin(Math.toRadians(angle.toDouble())).toFloat() * distance
            val ps by infiniteTransition.animateFloat(
                initialValue = 0.3f, targetValue = 1.2f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1500 + idx * 200, easing = EaseInOutCubic),
                    repeatMode = RepeatMode.Reverse
                ), label = "p$idx"
            )
            Box(
                modifier = Modifier
                    .offset(x.dp, y.dp)
                    .size((6 + idx).dp)
                    .scale(ps)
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
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Animated logo
            AnimatedVisibility(
                visible = animationStarted,
                enter = fadeIn(tween(1000)) + slideInVertically(tween(800)) { -it / 2 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val logoScale by infiniteTransition.animateFloat(
                        initialValue = 1f, targetValue = 1.08f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2000, easing = EaseInOutCubic),
                            repeatMode = RepeatMode.Reverse
                        ), label = "logo"
                    )

                    Box(
                        modifier = Modifier
                            .size(72.dp)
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
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "Welcome to Zenith",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )

                    Text(
                        text = "Powered by Aidhunik",
                        fontSize = 14.sp,
                        color = Color(0xFFFFD700),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Descope WebView Card
            AnimatedVisibility(
                visible = animationStarted,
                enter = fadeIn(tween(800, delayMillis = 500)) + scaleIn(
                    spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                    initialScale = 0.8f
                )
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        DescopeWebView(
                            onAuthSuccess = onAuthSuccess,
                            onLoaded = { webViewLoaded = true },
                            modifier = Modifier.fillMaxSize()
                        )
                        if (!webViewLoaded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator(color = Color(0xFF3F51B5))
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Loading login...",
                                        fontSize = 14.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // Skip button
        val skipScale by infiniteTransition.animateFloat(
            initialValue = 1f, targetValue = 1.1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = EaseInOutCubic),
                repeatMode = RepeatMode.Reverse
            ), label = "skip"
        )

        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(16.dp)
                .scale(skipScale)
        ) {
            Text(
                text = "Skip →",
                color = Color(0xFFFFD700),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun DescopeWebView(
    onAuthSuccess: (userId: String, name: String, email: String) -> Unit,
    onLoaded: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                settings.setSupportMultipleWindows(false)
                settings.javaScriptCanOpenWindowsAutomatically = true
                settings.loadWithOverviewMode = true
                settings.useWideViewPort = true
                settings.cacheMode = WebSettings.LOAD_DEFAULT

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                        android.util.Log.d("DescopeWV", "${consoleMessage?.messageLevel()}: ${consoleMessage?.message()} [line ${consoleMessage?.lineNumber()}]")
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // Give the web component a moment to render
                        Handler(Looper.getMainLooper()).postDelayed({ onLoaded() }, 500)
                    }
                }

                addJavascriptInterface(
                    DescopeJSBridge(onAuthSuccess),
                    "AndroidBridge"
                )

                val html = """
                    <!DOCTYPE html>
                    <html>
                    <head>
                        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
                        <script src="https://unpkg.com/@descope/web-component@latest/dist/index.js" onerror="console.error('[Descope] FAILED to load script from CDN'); document.getElementById('error').textContent='Failed to load auth. Check internet.'; document.getElementById('error').style.display='block'; document.getElementById('loading').style.display='none';"></script>
                        <style>
                            * { box-sizing: border-box; margin: 0; padding: 0; }
                            html, body { width: 100%; height: 100%; background: white; font-family: system-ui, -apple-system, sans-serif; overflow-x: hidden; }
                            descope-wc { width: 100%; }
                            .error-msg { color: #B00020; text-align: center; padding: 16px; font-size: 14px; display: none; }
                            .loading { text-align: center; padding: 40px; color: #888; font-size: 16px; }
                        </style>
                    </head>
                    <body>
                        <div id="loading" class="loading">Setting up secure login...</div>
                        <div id="error" class="error-msg"></div>
                        <descope-wc
                            project-id="P32OxoFpY0ihVvncEbabQARqzw8I"
                            flow-id="passwords-with-explicit-sign-up"
                        ></descope-wc>
                        <script>
                            console.log('[Descope] Page loaded, checking wc element');
                            var wc = document.querySelector('descope-wc');
                            if (wc) {
                                console.log('[Descope] WC element found, adding listeners');
                                wc.addEventListener('ready', function() {
                                    document.getElementById('loading').style.display = 'none';
                                });
                                wc.addEventListener('success', function(e) {
                                    try {
                                        document.getElementById('loading').style.display = 'none';
                                        var detail = e.detail || {};
                                        var user = detail.user || {};
                                        var userId = user.userId || (user.loginIds && user.loginIds[0]) || '';
                                        var name = user.name || user.givenName || '';
                                        var email = user.email || (user.loginIds && user.loginIds[0]) || '';
                                        if (!name && email) name = email.split('@')[0];
                                        if (!name) name = 'User';
                                        AndroidBridge.onAuthSuccess(userId, name, email);
                                    } catch(err) {
                                        document.getElementById('error').style.display = 'block';
                                        document.getElementById('error').textContent = 'Login succeeded but failed to process: ' + err.message;
                                    }
                                });
                                wc.addEventListener('error', function(e) {
                                    document.getElementById('loading').style.display = 'none';
                                    var msg = (e.detail && e.detail.message) || 'Authentication failed. Please try again.';
                                    document.getElementById('error').style.display = 'block';
                                    document.getElementById('error').textContent = msg;
                                });
                                setTimeout(function() {
                                    document.getElementById('loading').style.display = 'none';
                                }, 8000);
                            }
                        </script>
                    </body>
                    </html>
                """.trimIndent()

                loadDataWithBaseURL(
                    "https://auth.descope.io",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        modifier = modifier
    )
}

private class DescopeJSBridge(
    private val onSuccess: (userId: String, name: String, email: String) -> Unit
) {
    @JavascriptInterface
    fun onAuthSuccess(userId: String, name: String, email: String) {
        Handler(Looper.getMainLooper()).post {
            onSuccess(userId, name, email)
        }
    }

    @JavascriptInterface
    fun onAuthError(message: String) {
        // Error handled in WebView HTML
    }
}