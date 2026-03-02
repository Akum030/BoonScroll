package com.upscmaster.app.ui.screens

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.model.FlashcardMode
import com.upscmaster.app.data.model.FlashcardState
import com.upscmaster.app.data.model.User
import com.upscmaster.app.data.model.UserStats
import com.upscmaster.app.ui.auth.AuthActivity
import com.upscmaster.app.ui.components.*
import com.upscmaster.app.ui.profile.ProfileScreen

@Composable
fun FlashcardScreen(
    state: FlashcardState,
    user: User?,
    userStats: UserStats,
    localPoints: Int,
    localStats: Map<String, Int>,
    showLoginPrompt: Boolean,
    onSearch: (String) -> Unit,
    onNextQuestion: () -> Unit,
    onPreviousQuestion: () -> Unit,
    onNextTopic: () -> Unit,
    onPreviousTopic: () -> Unit = {},
    onToggleAnswer: () -> Unit,
    onRetry: () -> Unit,
    onDismissDialog: () -> Unit,
    onContinueTopic: () -> Unit,
    onNextTopicFromDialog: () -> Unit,
    onSwitchToFeed: () -> Unit,
    onDismissLoginPrompt: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showProfile by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    // Determine if user is guest
    val isGuest = user == null || user.isGuest

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            // Top Bar with Profile Icon
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search Bar
                SearchBar(
                    onSearch = onSearch,
                    isLoading = state.isLoading,
                    modifier = Modifier.weight(1f)
                )
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // Profile Icon - Always Clickable with Ripple
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isGuest) Color.Gray.copy(alpha = 0.3f)
                            else Color(0xFF1A237E)
                        )
                        .border(
                            3.dp,
                            if (isGuest) Color.Gray
                            else Color(0xFFFFD700),
                            CircleShape
                        )
                        .clickable(
                            enabled = !isGuest,
                            onClick = { showProfile = true },
                            indication = rememberRipple(bounded = true, color = Color(0xFFFFD700)),
                            interactionSource = remember { MutableInteractionSource() }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isGuest) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Guest",
                                tint = Color.Gray,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Text(
                                text = (user?.name?.trim()?.takeIf { it.isNotEmpty() }?.first()?.uppercase() ?: "U"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            if (user != null && user.points > 0) {
                                Text(
                                    text = "${user.points}",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD700)
                                )
                            }
                        }
                    }
                }
            }
            
            // Main Content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                when {
                    state.isLoading -> {
                        LoadingCard()
                    }
                    state.error != null -> {
                        ErrorCard(
                            message = state.error,
                            onRetry = onRetry
                        )
                    }
                    state.currentQuestion != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Progress Indicator
                            ProgressIndicator(
                                current = state.currentIndex + 1,
                                total = state.totalQuestions,
                                topic = state.topic,
                                source = state.source,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            )
                            
                            // Flashcard
                            FlashcardItem(
                                question = state.currentQuestion,
                                questionIndex = state.currentIndex,
                                showAnswer = state.showAnswer,
                                topic = state.topic,
                                onToggleAnswer = onToggleAnswer,
                                onSwipeLeft = onNextTopic, // Horizontal swipe for topic change
                                onSwipeRight = onPreviousTopic, // Previous topic (if supported)
                                onSwipeUp = onNextQuestion, // Vertical swipe for questions
                                onSwipeDown = onPreviousQuestion,
                                canGoBack = state.canGoBackToPrevious,
                                canGoForward = state.currentIndex < state.totalQuestions - 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                            
                            // Navigation Hint
                            NavigationHint(
                                canGoBack = state.canGoBackToPrevious,
                                canGoForward = state.currentIndex < state.totalQuestions - 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        
        // End of Topic Dialog
        if (state.showEndOfTopicDialog) {
            EndOfTopicDialog(
                topic = state.topic,
                currentBatch = state.currentBatch,
                mode = state.mode,
                onDismiss = onDismissDialog,
                onContinueTopic = onContinueTopic,
                onNextTopic = onNextTopicFromDialog,
                onSwitchToFeed = onSwitchToFeed
            )
        }
        
        // Login Prompt Dialog for Guests
        if (showLoginPrompt) {
            AlertDialog(
                onDismissRequest = onDismissLoginPrompt,
                title = { Text("Login Required") },
                text = {
                    Text("You've reached the limit of 5 questions as a guest. Login to continue exploring unlimited questions and earn points!")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(context, AuthActivity::class.java))
                        }
                    ) {
                        Text("Login")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissLoginPrompt) {
                        Text("Maybe Later")
                    }
                }
            )
        }
        
        // Profile Screen
        if (showProfile && user != null) {
            // Use local stats as primary (more reliable)
            val effectiveStats = UserStats(
                totalQuestionsViewed = localStats["questionsViewed"] ?: userStats.totalQuestionsViewed,
                totalAnswersRevealed = localStats["answersRevealed"] ?: userStats.totalAnswersRevealed,
                totalSwipes = localStats["swipes"] ?: userStats.totalSwipes,
                topicsExplored = userStats.topicsExplored
            )
            val effectiveUser = user.copy(
                points = localPoints.takeIf { it > 0 } ?: user.points
            )
            
            ProfileScreen(
                user = effectiveUser,
                stats = effectiveStats,
                onClose = { showProfile = false },
                onLogout = {
                    showProfile = false
                    onLogout()
                }
            )
        }
    }
}
