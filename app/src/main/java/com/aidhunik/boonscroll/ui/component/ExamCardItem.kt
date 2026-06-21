package com.aidhunik.boonscroll.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.ui.theme.BoonScrollColors

private val factCardBackground = Color(0xFF0D1B4B)
private val numberCardBackground = Color(0xFF0B3D0B)
private val mnemonicCardBackground = Color(0xFF1A0A3D)
private val randomCardGradientStart = Color(0xFF1A1040)
private val randomCardGradientEnd = Color(0xFF0A2040)

@Composable
fun ExamCardItem(
    card: ExamCard,
    isFlipped: Boolean,
    onFlip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "card_flip"
    )

    val showFront = rotation < 90f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(420.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable { onFlip() }
            .semantics {
                contentDescription = if (showFront)
                    "Card front: ${card.front}. Tap to flip."
                else
                    "Card back: ${card.back}. Tap to flip back."
            },
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBackground(card))
        ) {
            if (showFront) {
                CardFrontContent(card = card)
            } else {
                CardBackContent(
                    card = card,
                    modifier = Modifier.graphicsLayer { rotationY = 180f }
                )
            }
        }
    }
}

@Composable
private fun CardFrontContent(card: ExamCard, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardTypeBadge(card.cardType)
            TopicBadge(card.topic)
        }

        // Main content
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.front,
                color = BoonScrollColors.TextPrimary,
                fontSize = when {
                    card.front.length > 200 -> 14.sp
                    card.front.length > 100 -> 16.sp
                    else -> 20.sp
                },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFamily = if (card.cardType == CardType.NUMBER) FontFamily.Monospace else FontFamily.Default,
                fontStyle = if (card.cardType == CardType.MNEMONIC) FontStyle.Italic else FontStyle.Normal,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }

        // Bottom row: tap hint + difficulty
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap to reveal →",
                color = BoonScrollColors.TextSecondary.copy(alpha = 0.6f),
                fontSize = 12.sp
            )
            DifficultyDots(difficulty = card.difficulty)
        }
    }
}

@Composable
private fun CardBackContent(card: ExamCard, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Answer",
                color = BoonScrollColors.Primary,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            TopicBadge(card.topic)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Back content fills remaining space
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.back,
                color = BoonScrollColors.TextPrimary,
                fontSize = when {
                    card.back.length > 300 -> 13.sp
                    card.back.length > 150 -> 15.sp
                    else -> 17.sp
                },
                textAlign = TextAlign.Start,
                lineHeight = 24.sp,
                fontFamily = if (card.cardType == CardType.NUMBER) FontFamily.Monospace else FontFamily.Default,
                fontStyle = if (card.cardType == CardType.MNEMONIC) FontStyle.Italic else FontStyle.Normal
            )
        }

        // Source + difficulty
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (card.source == "google_doc") "📄 Verified" else "🤖 Generated",
                color = BoonScrollColors.TextSecondary.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
            DifficultyDots(difficulty = card.difficulty)
        }
    }
}

@Composable
private fun CardTypeBadge(cardType: CardType) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = cardType.emoji, fontSize = 13.sp)
        Text(
            text = cardType.displayName,
            color = BoonScrollColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TopicBadge(topic: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(BoonScrollColors.Secondary.copy(alpha = 0.6f))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = topic,
            color = BoonScrollColors.TextPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DifficultyDots(difficulty: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        (1..3).forEach { level ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        if (level <= difficulty) BoonScrollColors.Primary
                        else BoonScrollColors.TextSecondary.copy(alpha = 0.3f)
                    )
            )
        }
    }
}

@Composable
private fun cardBackground(card: ExamCard): Brush {
    return when (card.cardType) {
        CardType.FACT -> Brush.verticalGradient(
            listOf(factCardBackground, Color(0xFF0A1535))
        )
        CardType.NUMBER -> Brush.verticalGradient(
            listOf(numberCardBackground, Color(0xFF062806))
        )
        CardType.MNEMONIC -> Brush.verticalGradient(
            listOf(mnemonicCardBackground, Color(0xFF100525))
        )
        CardType.RANDOM -> Brush.linearGradient(
            listOf(randomCardGradientStart, randomCardGradientEnd)
        )
    }
}
