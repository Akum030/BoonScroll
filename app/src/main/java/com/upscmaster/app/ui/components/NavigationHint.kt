package com.upscmaster.app.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upscmaster.app.ui.theme.*

@Composable
fun NavigationHint(
    canGoBack: Boolean,
    canGoForward: Boolean,
    modifier: Modifier = Modifier
) {
    // Animated pulse effect
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Primary.copy(alpha = 0.15f),
                            Tertiary.copy(alpha = 0.15f),
                            Secondary.copy(alpha = 0.15f)
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Swipe icon and text
            Text(
                text = "⬆️",
                fontSize = 14.sp,
                modifier = Modifier.graphicsLayer(alpha = alpha)
            )
            Text(
                text = "⬇️",
                fontSize = 14.sp,
                modifier = Modifier.padding(end = 4.dp).graphicsLayer(alpha = alpha)
            )
            Text(
                text = "Questions",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = OnSurface.copy(alpha = 0.7f),
                fontSize = 11.sp
            )
            
            Text(
                text = "  •  ",
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant.copy(alpha = 0.4f),
                fontSize = 10.sp
            )
            
            Text(
                text = "⬅️",
                fontSize = 14.sp,
                modifier = Modifier.graphicsLayer(alpha = alpha)
            )
            Text(
                text = "➡️",
                fontSize = 14.sp,
                modifier = Modifier.padding(end = 4.dp).graphicsLayer(alpha = alpha)
            )
            Text(
                text = "Topics",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = OnSurface.copy(alpha = 0.7f),
                fontSize = 11.sp
            )
        }
    }
}
