package com.upscmaster.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.upscmaster.app.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AnimatedBackground(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    
    // Animated gradient position
    val animatedOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gradient"
    )
    
    // Particle positions
    val particles = remember {
        List(12) {
            Particle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                radius = Random.nextFloat() * 40f + 20f,
                alpha = Random.nextFloat() * 0.15f + 0.05f,
                speed = Random.nextFloat() * 0.0003f + 0.0001f,
                color = listOf(Primary, Tertiary, Secondary).random()
            )
        }
    }
    
    val time by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "time"
    )
    
    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        // Background gradient
        val gradientColors = listOf(
            Background,
            PrimaryContainer.copy(alpha = 0.3f),
            Background,
            SecondaryContainer.copy(alpha = 0.2f),
            Background
        )
        
        drawRect(
            brush = Brush.linearGradient(
                colors = gradientColors,
                start = Offset(size.width * animatedOffset, 0f),
                end = Offset(size.width * (1f - animatedOffset), size.height)
            )
        )
        
        // Draw floating particles
        particles.forEachIndexed { index, particle ->
            val offsetX = sin((time + index * 30f) * particle.speed * 100f) * 50f
            val offsetY = cos((time + index * 45f) * particle.speed * 100f) * 30f
            
            val x = (particle.x * size.width + offsetX).coerceIn(0f, size.width)
            val y = (particle.y * size.height + offsetY).coerceIn(0f, size.height)
            
            // Draw glow
            drawCircle(
                color = particle.color.copy(alpha = particle.alpha * 0.5f),
                radius = particle.radius * 2f,
                center = Offset(x, y)
            )
            
            // Draw particle
            drawCircle(
                color = particle.color.copy(alpha = particle.alpha),
                radius = particle.radius,
                center = Offset(x, y)
            )
        }
        
        // Subtle gradient orbs
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Primary.copy(alpha = 0.1f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.2f, size.height * 0.3f),
                radius = size.width * 0.4f
            ),
            radius = size.width * 0.4f,
            center = Offset(size.width * 0.2f, size.height * 0.3f)
        )
        
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Tertiary.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.8f, size.height * 0.7f),
                radius = size.width * 0.35f
            ),
            radius = size.width * 0.35f,
            center = Offset(size.width * 0.8f, size.height * 0.7f)
        )
    }
}

private data class Particle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val speed: Float,
    val color: Color
)
