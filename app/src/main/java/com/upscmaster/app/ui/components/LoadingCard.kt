package com.upscmaster.app.ui.components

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.upscmaster.app.ui.theme.*

@Composable
fun LoadingCard(
    modifier: Modifier = Modifier
) {
    val shimmerColors = listOf(
        ShimmerBase,
        ShimmerHighlight,
        ShimmerBase
    )
    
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
    
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Progress skeleton
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                ShimmerBox(
                    modifier = Modifier
                        .width(150.dp)
                        .height(16.dp),
                    translateAnim = translateAnim,
                    shimmerColors = shimmerColors
                )
                Spacer(modifier = Modifier.height(12.dp))
                ShimmerBox(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp),
                    translateAnim = translateAnim,
                    shimmerColors = shimmerColors
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            ShimmerBox(
                modifier = Modifier.size(56.dp),
                translateAnim = translateAnim,
                shimmerColors = shimmerColors,
                shape = RoundedCornerShape(16.dp)
            )
        }
        
        // Card skeleton
        Card(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .shadow(16.dp, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Image skeleton
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.45f)
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                ) {
                    ShimmerBox(
                        modifier = Modifier.fillMaxSize(),
                        translateAnim = translateAnim,
                        shimmerColors = shimmerColors
                    )
                    
                    // Loading indicator
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(40.dp),
                                color = Primary,
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Loading questions...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnSurfaceVariant
                            )
                        }
                    }
                }
                
                // Question skeleton
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.30f)
                        .padding(20.dp)
                ) {
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(20.dp),
                        translateAnim = translateAnim,
                        shimmerColors = shimmerColors
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.8f)
                            .height(20.dp),
                        translateAnim = translateAnim,
                        shimmerColors = shimmerColors
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ShimmerBox(
                        modifier = Modifier
                            .fillMaxWidth(0.6f)
                            .height(20.dp),
                        translateAnim = translateAnim,
                        shimmerColors = shimmerColors
                    )
                }
                
                // Answer skeleton
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.25f)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        ShimmerBox(
                            modifier = Modifier
                                .width(120.dp)
                                .height(16.dp),
                            translateAnim = translateAnim,
                            shimmerColors = shimmerColors
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(14.dp),
                            translateAnim = translateAnim,
                            shimmerColors = shimmerColors
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ShimmerBox(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(14.dp),
                            translateAnim = translateAnim,
                            shimmerColors = shimmerColors
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerBox(
    modifier: Modifier = Modifier,
    translateAnim: Float,
    shimmerColors: List<Color>,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(8.dp)
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = shimmerColors,
                    start = androidx.compose.ui.geometry.Offset(translateAnim - 500f, 0f),
                    end = androidx.compose.ui.geometry.Offset(translateAnim, 0f)
                )
            )
    )
}
