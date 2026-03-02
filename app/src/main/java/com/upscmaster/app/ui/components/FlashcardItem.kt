package com.upscmaster.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.ImageNotSupported
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.model.Question
import com.upscmaster.app.ui.theme.*
import com.upscmaster.app.util.ImageUtils
import kotlin.math.absoluteValue

@Composable
fun FlashcardItem(
    question: Question,
    questionIndex: Int,
    showAnswer: Boolean,
    topic: String,
    onToggleAnswer: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    canGoBack: Boolean,
    canGoForward: Boolean,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val sessionManager = remember { SessionManager(context) }
    var showTutorial by remember { mutableStateOf(!sessionManager.hasTutorialBeenShown()) }
    
    val imageUrl = remember(question.id, topic, questionIndex) {
        if (question.imageUrl.isNotBlank()) question.imageUrl
        else ImageUtils.getImageUrlForTopic(topic, "${question.id}_$questionIndex")
    }
    
    val animatedOffsetX by animateFloatAsState(
        targetValue = if (isDragging) offsetX else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "offsetX"
    )
    
    val animatedOffsetY by animateFloatAsState(
        targetValue = if (isDragging) offsetY else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "offsetY"
    )
    
    val rotation = (animatedOffsetX / 30f).coerceIn(-15f, 15f)
    val scale = 1f - (kotlin.math.max(animatedOffsetX.absoluteValue, animatedOffsetY.absoluteValue) / 3000f).coerceIn(0f, 0.05f)
    
    // Main container with gesture detection on the ENTIRE area
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragEnd = {
                        isDragging = false
                        if (showTutorial) {
                            showTutorial = false
                            sessionManager.setTutorialShown()
                        }
                        
                        val absX = kotlin.math.abs(offsetX)
                        val absY = kotlin.math.abs(offsetY)
                        
                        if (absX > absY && absX > 50f) {
                            when {
                                offsetX < 0 -> onSwipeLeft()
                                offsetX > 0 && canGoBack -> onSwipeRight()
                            }
                        } else if (absY > absX && absY > 50f) {
                            when {
                                offsetY < 0 -> onSwipeUp()
                                offsetY > 0 -> onSwipeDown()
                            }
                        }
                        offsetX = 0f
                        offsetY = 0f
                    },
                    onDragCancel = {
                        isDragging = false
                        offsetX = 0f
                        offsetY = 0f
                    }
                ) { _, dragAmount ->
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = animatedOffsetX
                    translationY = animatedOffsetY
                    rotationZ = rotation
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(12.dp, RoundedCornerShape(20.dp), spotColor = Primary.copy(alpha = 0.15f)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Image Section (15% - minimal banner)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.15f)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(Brush.linearGradient(listOf(PrimaryContainer, TertiaryLight.copy(alpha = 0.3f))))
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(imageUrl)
                            .crossfade(300)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        loading = { ShimmerPlaceholder(Modifier.fillMaxSize()) },
                        error = {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(ImageUtils.getPlaceholderUrl(questionIndex))
                                    .crossfade(200)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .build(),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                loading = { ShimmerPlaceholder(Modifier.fillMaxSize()) },
                                error = { ImagePlaceholder() }
                            )
                        }
                    )
                    
                    // Bottom gradient
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f))))
                    )
                    
                    // AI Generated badge (top-left, shown for web fallback content)
                    if (question.sourceType == "web" || question.sourceType == "ai-generated") {
                        Surface(
                            modifier = Modifier.padding(12.dp).align(Alignment.TopStart),
                            shape = RoundedCornerShape(10.dp),
                            color = Tertiary.copy(alpha = 0.95f),
                            shadowElevation = 4.dp
                        ) {
                            Text(
                                text = "✨ AI Generated",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                    
                    // Question badge
                    Surface(
                        modifier = Modifier.padding(12.dp).align(Alignment.TopEnd),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = "Q${questionIndex + 1}",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                }
                
                // Content Section (85%)
                Row(modifier = Modifier.fillMaxWidth().weight(0.85f)) {
                    // Left accent bar
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(Brush.verticalGradient(listOf(Primary, Tertiary, Secondary)))
                    )
                    
                    Column(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                        // Question (25%)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.25f)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = question.question,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = OnSurface,
                                lineHeight = 22.sp
                            )
                        }
                        
                        // Answer (75%)
                        AnswerSection(
                            answer = question.answer,
                            modifier = Modifier.fillMaxWidth().weight(0.75f)
                        )
                    }
                }
            }
        }
        
        // Simple & Fancy Tutorial Overlay
        AnimatedVisibility(
            visible = showTutorial,
            enter = fadeIn(tween(400)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(200))
        ) {
            SimpleTutorialOverlay(
                onDismiss = {
                    showTutorial = false
                    sessionManager.setTutorialShown()
                }
            )
        }
    }
}

@Composable
private fun SimpleTutorialOverlay(onDismiss: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "arrows")
    
    val arrowOffset by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "arrow"
    )
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.88f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(32.dp)
        ) {
            // UP Arrow
            Text(
                text = "⬆️",
                fontSize = 50.sp,
                modifier = Modifier.offset(y = arrowOffset.dp)
            )
            
            // Horizontal arrows with text
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Text(
                    text = "⬅️",
                    fontSize = 50.sp,
                    modifier = Modifier.offset(x = arrowOffset.dp)
                )
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Swipe to Navigate",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "↕ Questions  •  ↔ Topics",
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                
                Text(
                    text = "➡️",
                    fontSize = 50.sp,
                    modifier = Modifier.offset(x = -arrowOffset.dp)
                )
            }
            
            // DOWN Arrow
            Text(
                text = "⬇️",
                fontSize = 50.sp,
                modifier = Modifier.offset(y = -arrowOffset.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Tap to start
            Text(
                text = "Tap anywhere to start",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFFFD700)
            )
        }
    }
}

@Composable
private fun AnswerSection(
    answer: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(14.dp),
        color = PrimaryContainer.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(1.dp, Primary.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Visibility,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Answer",
                    fontWeight = FontWeight.Bold,
                    color = Primary,
                    fontSize = 14.sp
                )
            }
            
            Text(
                text = answer,
                style = MaterialTheme.typography.bodyMedium,
                color = OnSurface,
                modifier = Modifier.padding(top = 8.dp),
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun ImagePlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(PrimaryContainer, TertiaryLight.copy(alpha = 0.5f)))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.ImageNotSupported,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = Primary.copy(alpha = 0.5f)
        )
    }
}

@Composable
private fun ShimmerPlaceholder(modifier: Modifier = Modifier) {
    val shimmerColors = listOf(ShimmerBase, ShimmerHighlight, ShimmerBase)
    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )
    
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = shimmerColors,
                start = androidx.compose.ui.geometry.Offset(translateAnim - 500f, 0f),
                end = androidx.compose.ui.geometry.Offset(translateAnim, 0f)
            )
        )
    )
}
