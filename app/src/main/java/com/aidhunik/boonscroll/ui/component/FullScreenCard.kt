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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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

@Composable
fun FullScreenCard(
    card: ExamCard,
    isFlipped: Boolean,
    isSaved: Boolean,
    isKnown: Boolean,
    onFlip: () -> Unit,
    onSave: () -> Unit,
    onKnown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "card_flip"
    )
    val showFront = rotation < 90f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cardBackgroundBrush(card))
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(onClick = onFlip)
            .semantics {
                contentDescription = if (showFront)
                    "Card front: ${card.front}. Tap to reveal answer."
                else
                    "Card back: ${card.back}. Tap to go back."
            }
    ) {
        if (showFront) {
            FrontContent(card = card)
        } else {
            BackContent(
                card = card,
                modifier = Modifier.graphicsLayer { rotationY = 180f }
            )
        }

        // Overlaid action buttons — bottom-right
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 80.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ActionButton(
                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                tint = if (isSaved) BoonScrollColors.Primary else Color.White.copy(alpha = 0.7f),
                contentDescription = if (isSaved) "Unsave card" else "Save card",
                onClick = onSave
            )
            ActionButton(
                icon = if (isKnown) Icons.Filled.CheckCircle else Icons.Filled.CheckCircleOutline,
                tint = if (isKnown) Color(0xFF4CAF50) else Color.White.copy(alpha = 0.7f),
                contentDescription = if (isKnown) "Mark unknown" else "Mark as known",
                onClick = onKnown
            )
        }
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.35f))
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun FrontContent(card: ExamCard) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top badges
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardTypeBadge(card.cardType)
            TopicChip(card.topic)
        }

        // Main question text
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = card.front,
                color = BoonScrollColors.TextPrimary,
                fontSize = when {
                    card.front.length > 200 -> 14.sp
                    card.front.length > 100 -> 17.sp
                    else -> 22.sp
                },
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFamily = if (card.cardType == CardType.NUMBER) FontFamily.Monospace else FontFamily.Default,
                fontStyle = if (card.cardType == CardType.MNEMONIC) FontStyle.Italic else FontStyle.Normal,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }

        // Bottom row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tap to reveal →",
                color = BoonScrollColors.TextSecondary.copy(alpha = 0.55f),
                fontSize = 12.sp
            )
            DifficultyDots(card.difficulty)
        }
    }
}

@Composable
private fun BackContent(card: ExamCard, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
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
            TopicChip(card.topic)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopStart
        ) {
            Text(
                text = card.back,
                color = BoonScrollColors.TextPrimary,
                fontSize = when {
                    card.back.length > 300 -> 14.sp
                    card.back.length > 150 -> 16.sp
                    else -> 18.sp
                },
                textAlign = TextAlign.Start,
                lineHeight = 26.sp,
                fontFamily = if (card.cardType == CardType.NUMBER) FontFamily.Monospace else FontFamily.Default,
                fontStyle = if (card.cardType == CardType.MNEMONIC) FontStyle.Italic else FontStyle.Normal,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }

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
            DifficultyDots(card.difficulty)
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
private fun TopicChip(topic: String) {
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
private fun cardBackgroundBrush(card: ExamCard): Brush = when (card.cardType) {
    CardType.FACT -> Brush.verticalGradient(listOf(Color(0xFF0D1B4B), Color(0xFF080E28)))
    CardType.NUMBER -> Brush.verticalGradient(listOf(Color(0xFF0B3D0B), Color(0xFF061C06)))
    CardType.MNEMONIC -> Brush.verticalGradient(listOf(Color(0xFF1A0A3D), Color(0xFF0D0520)))
    CardType.RANDOM -> Brush.linearGradient(listOf(Color(0xFF1A1040), Color(0xFF0A2040)))
}
