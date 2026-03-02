package com.upscmaster.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upscmaster.app.data.local.SessionManager
import com.upscmaster.app.data.model.FeedTopic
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
    
    private val _localPoints = MutableStateFlow(0)
    val localPoints: StateFlow<Int> = _localPoints.asStateFlow()
    
    private val _localStats = MutableStateFlow<Map<String, Int>>(emptyMap())
    val localStats: StateFlow<Map<String, Int>> = _localStats.asStateFlow()
    
    private val _showLoginPrompt = MutableStateFlow(false)
    val showLoginPrompt: StateFlow<Boolean> = _showLoginPrompt.asStateFlow()
    
    private var questions = mutableListOf<Question>()
    private var feedTopics = mutableListOf<FeedTopic>()
    private var currentTopicIdx = 0
    private var currentBatch = 1  // 1, 2, or 3
    private var hasInitialLoad = false
    private var lastQuestionIndex = -1
    
    // Batch sizes: batch 1 = 20, batch 2 = 20, batch 3 = 10
    private fun getBatchSize(batch: Int): Int = when (batch) {
        1 -> 20
        2 -> 20
        3 -> 10
        else -> 20
    }
    
    init {
        _state.update { it.copy(isLoading = false, error = null) }
        refreshLocalStats()
        updateLocalUserAndStats()
        loadUserData()
    }
    
    private fun loadUserData() {
        updateLocalUserAndStats()
        val userId = sessionManager.getUserId()
        if (!userId.isNullOrEmpty() && !sessionManager.isGuest()) {
            viewModelScope.launch {
                userRepository.getUser(userId).onSuccess { user ->
                    _userState.value = user
                }
                userRepository.getStats(userId).onSuccess { stats ->
                    _userStats.value = stats ?: UserStats()
                }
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
            loadFeedTopics()
        }
    }
    
    /**
     * Load the ordered list of topics from the shared feed,
     * then load the first batch of questions for the first topic.
     */
    private fun loadFeedTopics() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            
            when (val result = repository.fetchFeedTopics()) {
                is ApiResult.Success -> {
                    feedTopics.clear()
                    feedTopics.addAll(result.data)
                    currentTopicIdx = 0
                    currentBatch = 1
                    
                    _state.update {
                        it.copy(
                            topicList = result.data,
                            currentTopicIndex = 0
                        )
                    }
                    
                    // Load first batch of the first topic
                    if (feedTopics.isNotEmpty()) {
                        loadBatch(feedTopics[0].name, batch = 1)
                    } else {
                        _state.update {
                            it.copy(isLoading = false, error = "No topics available yet.")
                        }
                    }
                }
                is ApiResult.Error -> {
                    _state.update {
                        it.copy(isLoading = false, error = result.message)
                    }
                }
            }
        }
    }
    
    /**
     * Load a specific batch of questions for a topic.
     * batch 1: page 0, size 20
     * batch 2: page 1, size 20
     * batch 3: page 2, size 10
     */
    private fun loadBatch(topic: String, batch: Int) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showAnswer = false) }
            
            val page = batch - 1
            val size = getBatchSize(batch)
            
            when (val result = repository.fetchFeedQuestions(topic, page, size)) {
                is ApiResult.Success -> {
                    questions.clear()
                    questions.addAll(result.data.questions)
                    currentBatch = batch
                    
                    val totalInTopic = result.data.totalQuestions
                    val consumed = when (batch) {
                        1 -> 0
                        2 -> 20
                        3 -> 40
                        else -> 0
                    }
                    val remaining = (totalInTopic - consumed - questions.size).coerceAtLeast(0)
                    
                    _state.update {
                        it.copy(
                            currentQuestion = questions.firstOrNull(),
                            currentIndex = 0,
                            totalQuestions = questions.size,
                            topic = result.data.topic.ifEmpty { topic },
                            source = "BoonScroll",
                            isLoading = false,
                            error = null,
                            mode = FlashcardMode.FEED,
                            questionsInCurrentBatch = questions.size,
                            showAnswer = false,
                            currentBatch = batch,
                            questionsRemainingInTopic = remaining,
                            canGoBackToPrevious = false,
                            showEndOfTopicDialog = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    // Retry once after delay
                    _state.update { it.copy(isLoading = true, error = null) }
                    kotlinx.coroutines.delay(2000)
                    // On second failure, show error
                    when (val retry = repository.fetchFeedQuestions(topic, page, size)) {
                        is ApiResult.Success -> {
                            questions.clear()
                            questions.addAll(retry.data.questions)
                            currentBatch = batch
                            _state.update {
                                it.copy(
                                    currentQuestion = questions.firstOrNull(),
                                    currentIndex = 0,
                                    totalQuestions = questions.size,
                                    topic = retry.data.topic.ifEmpty { topic },
                                    source = "BoonScroll",
                                    isLoading = false,
                                    error = null,
                                    mode = FlashcardMode.FEED,
                                    questionsInCurrentBatch = questions.size,
                                    showAnswer = false,
                                    currentBatch = batch,
                                    canGoBackToPrevious = false
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _state.update {
                                it.copy(isLoading = false, error = retry.message)
                            }
                        }
                    }
                }
            }
        }
    }
    
    /**
     * Search for a topic — overrides the feed with search results.
     */
    fun searchTopic(topic: String) {
        if (topic.isBlank()) return
        
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null, showAnswer = false) }
            
            when (val result = repository.searchQuestions(topic)) {
                is ApiResult.Success -> {
                    questions.clear()
                    questions.addAll(result.data.questions)
                    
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
                            questionsInCurrentBatch = questions.size,
                            showAnswer = false,
                            showEndOfTopicDialog = false,
                            canGoBackToPrevious = false
                        )
                    }
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(isLoading = true, error = null) }
                    kotlinx.coroutines.delay(2000)
                    // Retry
                    when (val retry = repository.searchQuestions(topic)) {
                        is ApiResult.Success -> {
                            questions.clear()
                            questions.addAll(retry.data.questions)
                            _state.update {
                                it.copy(
                                    currentQuestion = questions.firstOrNull(),
                                    currentIndex = 0,
                                    totalQuestions = questions.size,
                                    topic = retry.data.topic.ifEmpty { topic },
                                    source = retry.data.source,
                                    isLoading = false,
                                    mode = FlashcardMode.SEARCH,
                                    questionsInCurrentBatch = questions.size,
                                    showAnswer = false,
                                    showEndOfTopicDialog = false
                                )
                            }
                        }
                        is ApiResult.Error -> {
                            _state.update {
                                it.copy(isLoading = false, error = retry.message)
                            }
                        }
                    }
                }
            }
        }
    }
    
    fun nextQuestion() {
        // Check guest limit
        if (sessionManager.isGuest()) {
            val guestCount = sessionManager.getGuestQuestionCount()
            if (guestCount >= 5) {
                _showLoginPrompt.value = true
                return
            }
            sessionManager.incrementGuestQuestionCount()
        }
        
        val currentIndex = _state.value.currentIndex
        
        if (currentIndex < questions.size - 1) {
            val nextIndex = currentIndex + 1
            lastQuestionIndex = currentIndex
            
            _state.update {
                it.copy(
                    currentQuestion = questions[nextIndex],
                    currentIndex = nextIndex,
                    showAnswer = false,
                    canGoBackToPrevious = true
                )
            }
            
            pointsManager.awardPointsForSwipe()
            pointsManager.trackQuestionViewed(_state.value.topic)
            refreshLocalStats()
        } else {
            // End of current batch
            lastQuestionIndex = -1
            when (_state.value.mode) {
                FlashcardMode.FEED -> {
                    if (currentBatch < 3) {
                        // Show dialog to continue this topic (next batch)
                        _state.update { it.copy(showEndOfTopicDialog = true) }
                    } else {
                        // All 3 batches done (50 questions) — auto-move to next topic
                        moveToNextTopic()
                    }
                }
                FlashcardMode.SEARCH -> {
                    _state.update { it.copy(showEndOfTopicDialog = true) }
                }
            }
        }
    }
    
    fun previousQuestion() {
        val currentIndex = _state.value.currentIndex
        if (currentIndex > 0 && _state.value.canGoBackToPrevious) {
            val prevIndex = currentIndex - 1
            _state.update {
                it.copy(
                    currentQuestion = questions[prevIndex],
                    currentIndex = prevIndex,
                    showAnswer = false,
                    canGoBackToPrevious = false
                )
            }
            lastQuestionIndex = -1
        }
    }
    
    fun toggleAnswer() {
        _state.update { it.copy(showAnswer = !it.showAnswer) }
        if (_state.value.showAnswer) {
            pointsManager.awardPointsForAnswerReveal()
            refreshLocalStats()
        }
    }
    
    fun dismissLoginPrompt() {
        _showLoginPrompt.value = false
    }
    
    fun dismissEndOfTopicDialog() {
        _state.update { it.copy(showEndOfTopicDialog = false) }
    }
    
    /**
     * "Continue this topic" — load the next batch (20 more or 10 more).
     */
    fun continueCurrentTopic() {
        dismissEndOfTopicDialog()
        val topic = _state.value.topic
        val nextBatch = currentBatch + 1
        if (nextBatch <= 3) {
            loadBatch(topic, nextBatch)
        } else {
            moveToNextTopic()
        }
    }
    
    /**
     * Move to the next topic in the deterministic feed order.
     */
    fun moveToNextTopic() {
        dismissEndOfTopicDialog()
        if (feedTopics.isEmpty()) {
            loadFeedTopics()
            return
        }
        
        currentTopicIdx = (currentTopicIdx + 1) % feedTopics.size
        currentBatch = 1
        
        _state.update { it.copy(currentTopicIndex = currentTopicIdx) }
        loadBatch(feedTopics[currentTopicIdx].name, batch = 1)
    }
    
    /**
     * Go back to the previous topic.
     */
    fun moveToPreviousTopic() {
        dismissEndOfTopicDialog()
        if (feedTopics.isEmpty()) return
        
        currentTopicIdx = if (currentTopicIdx > 0) currentTopicIdx - 1 else feedTopics.size - 1
        currentBatch = 1
        
        _state.update { it.copy(currentTopicIndex = currentTopicIdx) }
        loadBatch(feedTopics[currentTopicIdx].name, batch = 1)
    }
    
    /**
     * Switch back to the feed from search mode.
     */
    fun switchToFeed() {
        dismissEndOfTopicDialog()
        if (feedTopics.isEmpty()) {
            loadFeedTopics()
        } else {
            loadBatch(feedTopics[currentTopicIdx].name, batch = 1)
        }
    }
    
    fun retry() {
        when (_state.value.mode) {
            FlashcardMode.FEED -> {
                if (feedTopics.isEmpty()) {
                    loadFeedTopics()
                } else {
                    loadBatch(feedTopics[currentTopicIdx].name, currentBatch)
                }
            }
            FlashcardMode.SEARCH -> searchTopic(_state.value.topic)
        }
    }
    
    fun nextTopic() {
        moveToNextTopic()
    }
    
    fun previousTopic() {
        moveToPreviousTopic()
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
