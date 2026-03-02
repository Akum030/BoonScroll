package com.upscmaster.app.data.model

import com.google.gson.annotations.SerializedName

data class QuestionResponse(
    val questions: List<Question> = emptyList(),
    val source: String = "",
    val topic: String = "",
    @SerializedName("totalQuestions")
    val totalQuestions: Int = 0,
    @SerializedName("generatedAt")
    val generatedAt: String = "",
    val hasMore: Boolean = false,
    val nextPage: Int? = null,
    // Web fallback metadata (set when AI generated content on-the-fly)
    val sourceType: String? = null,  // "web" when from AI fallback
    val overview: String? = null     // Brief topic overview from AI
)

data class Question(
    val id: String = "",
    val question: String = "",
    val answer: String = "",
    val imageUrl: String = "",
    val topic: String = "",
    val subtopic: String = "",
    val category: String = "",
    val difficulty: String = "",
    val tags: List<String> = emptyList(),
    // Deterministic ordering fields from shared feed
    val topicOrder: Int = 0,
    val questionOrder: Int = 0,
    // Content source tracking: 'owner-notes' | 'web' | 'ai-generated'
    val sourceType: String = ""
)

// Feed topics response (ordered topic list)
data class FeedTopicsResponse(
    val topics: List<FeedTopic> = emptyList(),
    val totalTopics: Int = 0
)

data class FeedTopic(
    val name: String = "",
    val questionCount: Int = 0,
    val topicOrder: Int = 0
)

// UI State for flashcards
data class FlashcardState(
    val currentQuestion: Question? = null,
    val currentIndex: Int = 0,
    val totalQuestions: Int = 0,
    val topic: String = "",
    val source: String = "",
    val showAnswer: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,
    val mode: FlashcardMode = FlashcardMode.FEED,
    val questionsInCurrentBatch: Int = 0,
    val showEndOfTopicDialog: Boolean = false,
    val canGoBackToPrevious: Boolean = false,
    // Shared feed state
    val currentBatch: Int = 1,       // 1 = first 20, 2 = next 20, 3 = last 10
    val maxBatches: Int = 3,
    val questionsRemainingInTopic: Int = 0,
    val topicList: List<FeedTopic> = emptyList(),
    val currentTopicIndex: Int = 0,
    val isLoadingMore: Boolean = false
)

enum class FlashcardMode {
    FEED,    // Shared deterministic feed (20→20→10 per topic)
    SEARCH   // User searched a specific topic
}
