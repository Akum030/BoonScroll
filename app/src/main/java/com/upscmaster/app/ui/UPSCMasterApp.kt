package com.upscmaster.app.ui

import android.content.Intent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.ui.auth.AuthActivity
import com.upscmaster.app.ui.components.AnimatedBackground
import com.upscmaster.app.ui.screens.FlashcardScreen
import com.upscmaster.app.ui.viewmodel.FlashcardViewModel
import javax.inject.Inject

@Composable
fun UPSCMasterApp(
    viewModel: FlashcardViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val user by viewModel.userState.collectAsState()
    val userStats by viewModel.userStats.collectAsState()
    val showLoginPrompt by viewModel.showLoginPrompt.collectAsState()
    val localPoints by viewModel.localPoints.collectAsState()
    val localStats by viewModel.localStats.collectAsState()
    
    val context = LocalContext.current
    
    // Trigger initial load after UI is ready
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.ensureInitialLoad()
    }
    
    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        AnimatedBackground()
        
        FlashcardScreen(
            state = state,
            user = user,
            userStats = userStats,
            localPoints = localPoints,
            localStats = localStats,
            showLoginPrompt = showLoginPrompt,
            onSearch = viewModel::searchTopic,
            onNextQuestion = viewModel::nextQuestion,
            onPreviousQuestion = viewModel::previousQuestion,
            onNextTopic = viewModel::nextTopic,
            onPreviousTopic = viewModel::previousTopic,
            onToggleAnswer = viewModel::toggleAnswer,
            onRetry = viewModel::retry,
            onDismissDialog = viewModel::dismissEndOfTopicDialog,
            onFetchMore = viewModel::fetchMoreQuestions,
            onSelectSuggestedTopic = viewModel::selectSuggestedTopic,
            onSwitchToRandom = viewModel::switchToRandomMode,
            onDismissLoginPrompt = viewModel::dismissLoginPrompt,
            onLogout = { viewModel.logout(context) },
            modifier = Modifier.padding(paddingValues)
        )
    }
}
