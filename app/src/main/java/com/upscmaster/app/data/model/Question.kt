package com.upscmaster.app.data.model

import com.google.gson.annotations.SerializedName

data class QuestionRequest(
    val topic: String,
    val count: Int
)

data class QuestionResponse(
    val questions: List<Question> = emptyList(),
    val source: String = "",
    val topic: String = "",
    @SerializedName("totalQuestions")
    val totalQuestions: Int = 0,
    @SerializedName("generatedAt")
    val generatedAt: String = "",
    // New fields for infinite scroll
    val hasMore: Boolean = false,
    val nextPage: Int? = null
)

data class Question(
    val id: String = "",
    val question: String = "",
    val answer: String = "",
    val imageUrl: String = "",
    // New fields for BoonScroll
    val topic: String = "",
    val subtopic: String = "",
    val category: String = "",
    val difficulty: String = "",
    val tags: List<String> = emptyList()
)

// Topics response
data class TopicsResponse(
    val topics: List<Topic> = emptyList(),
    val popularTopics: List<String> = emptyList(),
    val totalQuestions: Int = 0
)

data class Topic(
    val name: String = "",
    val questionCount: Int = 0,
    val subtopics: List<Subtopic> = emptyList()
)

data class Subtopic(
    val name: String = "",
    val questionCount: Int = 0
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
    val mode: FlashcardMode = FlashcardMode.RANDOM,
    val questionsInCurrentTopic: Int = 0,
    val showEndOfTopicDialog: Boolean = false,
    val suggestedTopics: List<String> = emptyList(),
    val canGoBackToPrevious: Boolean = false,
    // New fields for infinite scroll
    val currentPage: Int = 0,
    val hasMoreQuestions: Boolean = true,
    val isLoadingMore: Boolean = false
)

enum class FlashcardMode {
    RANDOM,  // Auto-rotating random topics (5 questions each)
    SEARCH   // User searched a specific topic (infinite scroll)
}
