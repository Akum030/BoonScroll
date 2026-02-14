package com.upscmaster.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.AutoAwesome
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
fun ProgressIndicator(
    current: Int,
    total: Int,
    topic: String,
    source: String,
    modifier: Modifier = Modifier
) {
    val progress = current.toFloat() / total.toFloat()
    
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "progress"
    )
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left side - Progress info
        Column(
            modifier = Modifier.weight(1f)
        ) {
            // Topic name
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = topic,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = OnSurface,
                    maxLines = 1
                )
                
                if (source.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SourceBadge(source = source)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Progress bar
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Question $current",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                
                Text(
                    text = " of $total",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant.copy(alpha = 0.6f)
                )
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(SurfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Primary, Tertiary)
                            )
                        )
                )
                
                // Progress dot
                Box(
                    modifier = Modifier
                        .offset(x = (animatedProgress * 100).dp - 6.dp)
                        .size(12.dp)
                        .align(Alignment.CenterStart)
                        .shadow(4.dp, CircleShape)
                        .background(Color.White, CircleShape)
                        .padding(2.dp)
                        .background(Primary, CircleShape)
                )
            }
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        // Right side - Percentage
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${(animatedProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Primary
                )
                Text(
                    text = "Done",
                    style = MaterialTheme.typography.labelSmall,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SourceBadge(source: String) {
    val isNotes = source.lowercase() == "notes"
    
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isNotes) SuccessContainer else TertiaryLight.copy(alpha = 0.2f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isNotes) Success.copy(alpha = 0.3f) else Tertiary.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isNotes) Icons.Default.AutoStories else Icons.Default.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = if (isNotes) Success else Tertiary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (isNotes) "Notes" else "AI",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = if (isNotes) Success else Tertiary
            )
        }
    }
}
