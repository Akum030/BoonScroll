package com.upscmaster.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.model.FlashcardMode
import com.upscmaster.app.data.model.FlashcardState
import com.upscmaster.app.data.model.Question
import com.upscmaster.app.data.model.User
import com.upscmaster.app.data.model.UserStats
import com.upscmaster.app.data.repository.ApiResult
import com.upscmaster.app.data.repository.QuestionRepository
import com.upscmaster.app.data.repository.UserRepository
import com.upscmaster.app.domain.PointsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FlashcardViewModel @Inject constructor(
    private val repository: QuestionRepository,
    private val sessionManager: SessionManager,
    private val userRepository: UserRepository,
    private val pointsManager: PointsManager
) : ViewModel() {
    
    private val _state = MutableStateFlow(FlashcardState())
    val state: StateFlow<FlashcardState> = _state.asStateFlow()
    
    private val _userState = MutableStateFlow<User?>(null)
    val userState: StateFlow<User?> = _userState.asStateFlow()
    
    private val _userStats = MutableStateFlow(UserStats())
    val userStats: StateFlow<UserStats> = _userStats.asStateFlow()
    
    // Local points from SessionManager (reliable)
    private val _localPoints = MutableStateFlow(0)
    val localPoints: StateFlow<Int> = _localPoints.asStateFlow()
    
    // Local stats as StateFlow
    private val _localStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val localStats: StateFlow<Map<String, Int>> = _localStats.asStateFlow()
    
    private val _showLoginPrompt = MutableStateFlow(false)
    val showLoginPrompt: StateFlow<Boolean> = _showLoginPrompt.asStateFlow()
    
    private var questions = mutableListOf<Question>()
    private var currentQuestionIndexInTopic = 0
    private var hasInitialLoad = false
    private var lastQuestionIndex = -1 // Track last question for "back once" feature
    
    init {
        // Don't load immediately - wait for UI to be ready
        _state.update { it.copy(isLoading = false, error = null) }
        // Load local points and stats immediately
        refreshLocalStats()
        // Seed local user info so profile icon persists after relaunch
        updateLocalUserAndStats()
        loadUserData()
    }
    
    private fun loadUserData() {
        // Always seed from local storage first
        updateLocalUserAndStats()

        val userId = sessionManager.getUserId()
        if (!userId.isNullOrEmpty() && !sessionManager.isGuest()) {
            viewModelScope.launch {
                // Load user
                userRepository.getUser(userId).onSuccess { user ->
                    _userState.value = user
                }
                
                // Load stats
                userRepository.getStats(userId).onSuccess { stats ->
                    _userStats.value = stats ?: UserStats()
                }
                
                // Observe user updates
                userRepository.observeUser(userId).collect { user ->
                    _userState.value = user
                }
            }
        }
    }

    private fun updateLocalUserAndStats() {
        if (!sessionManager.isLoggedIn()) return

        val userId = sessionManager.getUserId()
        if (userId.isNullOrEmpty()) return

        _userState.value = User(
            userId = userId,
            name = sessionManager.getUserName(),
            email = sessionManager.getUserEmail(),
            points = sessionManager.getUserPoints(),
            isGuest = false,
            lastActive = System.currentTimeMillis()
        )

        _userStats.value = UserStats(
            totalQuestionsViewed = sessionManager.getQuestionsViewed(),
            totalAnswersRevealed = sessionManager.getAnswersRevealed(),
            totalSwipes = sessionManager.getTotalSwipes(),
            topicsExplored = _userStats.value.topicsExplored
        )
    }
    
    // Refresh local points and stats
    fun refreshLocalStats() {
        _localPoints.value = sessionManager.getUserPoints()
        _localStats.value = mapOf(
            "points" to sessionManager.getUserPoints(),
            "questionsViewed" to sessionManager.getQuestionsViewed(),
            "answersRevealed" to sessionManager.getAnswersRevealed(),
            "swipes" to sessionManager.getTotalSwipes()
        )
    }
    
    fun ensureInitialLoad() {
        if (!hasInitialLoad) {
            hasInitialLoad = true
            
            // For guest users, load a default topic
            if (sessionManager.isGuest()) {
                loadDefaultTopicForGuest()
            } else {
                loadRandomTopic()
            }
        }
    }
    
    private fun loadDefaultTopicForGuest() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showAnswer = true) }
            
            val defaultTopic = "Indian Constitution" // Default topic for guests
            
            when (val result = repository.fetchRandomQuestions(defaultTopic)) {
                is ApiResult.Success -> {
                    questions.clear()
                    questions.addAll(result.data.questions)
                    currentQuestionIndexInTopic = 0
                    
                    _state.update { 
                        it.copy(
                            currentQuestion = questions.firstOrNull(),
                            currentIndex = 0,
                            totalQuestions = questions.size,
                            topic = result.data.topic.ifEmpty { defaultTopic },
                            source = result.data.source,
                            isLoading = false,
                            error = null,
                            mode = FlashcardMode.RANDOM,
                            questionsInCurrentTopic = questions.size,
                            showAnswer = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    // Auto-retry once after 2 seconds instead of showing error
                    _state.update { 
                        it.copy(
                            isLoading = true,
                            error = null
                        )
                    }
                    kotlinx.coroutines.delay(2000)
                    loadRandomTopic() // Retry
                }
            }
        }
    }
    
    fun loadRandomTopic() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showAnswer = false) }
            
            val topic = repository.getRandomTopic()
            
            when (val result = repository.fetchRandomQuestions(topic)) {
                is ApiResult.Success -> {
                    questions.clear()
                    questions.addAll(result.data.questions)
                    currentQuestionIndexInTopic = 0
                    
                    _state.update { 
                        it.copy(
                            currentQuestion = questions.firstOrNull(),
                            currentIndex = 0,
                            totalQuestions = questions.size,
                            topic = result.data.topic.ifEmpty { topic },
                            source = result.data.source,
                            isLoading = false,
                            error = null,
                            mode = FlashcardMode.RANDOM,
                            questionsInCurrentTopic = questions.size,
                            showAnswer = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.update { 
                        it.copy(
                            isLoading = false, 
                            error = result.message
                        )
                    }
                }
            }
        }
    }
    
    fun searchTopic(topic: String) {
        if (topic.isBlank()) return
        
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showAnswer = false) }
            
            when (val result = repository.fetchSearchQuestions(topic)) {
                is ApiResult.Success -> {
                    questions.clear()
                    questions.addAll(result.data.questions)
                    currentQuestionIndexInTopic = 0
                    
                    _state.update { 
                        it.copy(
                            currentQuestion = questions.firstOrNull(),
                            currentIndex = 0,
                            totalQuestions = questions.size,
                            topic = result.data.topic.ifEmpty { topic },
                            source = result.data.source,
                            isLoading = false,
                            error = null,
                            mode = FlashcardMode.SEARCH,
                            questionsInCurrentTopic = questions.size,
                            suggestedTopics = repository.getSuggestedTopics(topic),
                            showAnswer = false,
                            showEndOfTopicDialog = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    // Auto-retry search
                    _state.update { 
                        it.copy(
                            isLoading = true,
                            error = null
                        )
                    }
                    kotlinx.coroutines.delay(2000)
                    searchTopic(topic) // Retry same topic
                }
            }
        }
    }
    
    fun nextQuestion() {
        // Check guest limit
        if (sessionManager.isGuest()) {
            val guestCount = sessionManager.getGuestQuestionCount()
            if (guestCount >= 5) {
                // Guest has viewed 5 questions, prompt login
                _showLoginPrompt.value = true
                return
            }
            sessionManager.incrementGuestQuestionCount()
        }
        
        val currentIndex = _state.value.currentIndex
        
        if (currentIndex < questions.size - 1) {
            // Move to next question in current set
            val nextIndex = currentIndex + 1
            lastQuestionIndex = currentIndex // Save for potential back action
            
            _state.update { 
                it.copy(
                    currentQuestion = questions[nextIndex],
                    currentIndex = nextIndex,
                    showAnswer = false,
                    canGoBackToPrevious = true // Can go back to previous question
                )
            }
            currentQuestionIndexInTopic++
            
            // Award points and track
            pointsManager.awardPointsForSwipe()
            pointsManager.trackQuestionViewed(_state.value.topic)
            refreshLocalStats() // Update local points display
        } else {
            // End of current questions
            lastQuestionIndex = -1 // Reset when loading new topic
            when (_state.value.mode) {
                FlashcardMode.RANDOM -> {
                    // Auto-load next random topic (if not guest or within limit)
                    if (!sessionManager.isGuest() || sessionManager.getGuestQuestionCount() < 5) {
                        loadRandomTopic()
                    } else {
                        _showLoginPrompt.value = true
                    }
                }
                FlashcardMode.SEARCH -> {
                    // Show end of topic dialog
                    _state.update { 
                        it.copy(showEndOfTopicDialog = true)
                    }
                }
            }
        }
    }
    
    fun previousQuestion() {
        val currentIndex = _state.value.currentIndex
        
        // Only allow going back to the immediate previous question
        if (currentIndex > 0 && _state.value.canGoBackToPrevious) {
            val prevIndex = currentIndex - 1
            _state.update { 
                it.copy(
                    currentQuestion = questions[prevIndex],
                    currentIndex = prevIndex,
                    showAnswer = false,
                    canGoBackToPrevious = false // Can't go back again
                )
            }
            currentQuestionIndexInTopic--
            lastQuestionIndex = -1
        }
    }
    
    fun toggleAnswer() {
        _state.update { it.copy(showAnswer = !it.showAnswer) }
        
        // Award points when answer is revealed
        if (_state.value.showAnswer) {
            pointsManager.awardPointsForAnswerReveal()
            refreshLocalStats() // Update local points display
        }
    }
    
    fun dismissLoginPrompt() {
        _showLoginPrompt.value = false
    }
    
    fun dismissEndOfTopicDialog() {
        _state.update { it.copy(showEndOfTopicDialog = false) }
    }
    
    fun fetchMoreQuestions() {
        dismissEndOfTopicDialog()
        searchTopic(_state.value.topic)
    }
    
    fun selectSuggestedTopic(topic: String) {
        dismissEndOfTopicDialog()
        searchTopic(topic)
    }
    
    fun switchToRandomMode() {
        dismissEndOfTopicDialog()
        loadRandomTopic()
    }
    
    fun retry() {
        when (_state.value.mode) {
            FlashcardMode.RANDOM -> loadRandomTopic()
            FlashcardMode.SEARCH -> searchTopic(_state.value.topic)
        }
    }
    
    fun nextTopic() {
        // Switch to random mode and load a new random topic
        when (_state.value.mode) {
            FlashcardMode.SEARCH -> {
                // Switch to random mode for topic exploration
                _state.update { it.copy(mode = FlashcardMode.RANDOM) }
                loadRandomTopic()
            }
            FlashcardMode.RANDOM -> {
                // Load next random topic
                loadRandomTopic()
            }
        }
    }
    
    fun previousTopic() {
        // For now, just load random topic
        // In future, could implement topic history
        loadRandomTopic()
    }
    
    fun logout(context: android.content.Context) {
        sessionManager.clearSession()
        com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
        context.startActivity(android.content.Intent(context, com.upscmaster.app.ui.auth.AuthActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
    }
    
    fun isGuest(): Boolean = sessionManager.isGuest()
}
