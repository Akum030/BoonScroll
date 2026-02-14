package com.upscmaster.app.data.repository

import com.google.gson.Gson
import com.upscmaster.app.data.api.BoonScrollApiService
import com.upscmaster.app.data.model.Question
import com.upscmaster.app.data.model.QuestionRequest
import com.upscmaster.app.data.model.QuestionResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val exception: Exception? = null) : ApiResult<Nothing>()
}

@Singleton
class QuestionRepository @Inject constructor(
    private val apiService: BoonScrollApiService,
    private val gson: Gson
) {
    // List of UPSC topics for random rotation
    private val upscTopics = listOf(
        "Indian Constitution",
        "Indian History",
        "Geography of India",
        "Indian Economy",
        "Indian Polity",
        "Environment and Ecology",
        "Science and Technology",
        "Current Affairs",
        "Art and Culture",
        "Ancient India",
        "Medieval India",
        "Modern India",
        "Physical Geography",
        "Indian Agriculture",
        "Indian Rivers",
        "Mountain Ranges of India",
        "Indian National Movement",
        "Constitutional Amendments",
        "Fundamental Rights",
        "Directive Principles",
        "Indian Parliament",
        "Supreme Court of India",
        "Election Commission",
        "Five Year Plans",
        "Indian Foreign Policy",
        "International Organizations",
        "Indian Defence",
        "Space Technology India",
        "Biodiversity",
        "Climate Change"
    )
    
    private var usedTopics = mutableSetOf<String>()
    
    fun getRandomTopic(): String {
        // Reset if all topics used
        if (usedTopics.size >= upscTopics.size - 5) {
            usedTopics.clear()
        }
        
        val availableTopics = upscTopics.filter { it !in usedTopics }
        val topic = availableTopics.random()
        usedTopics.add(topic)
        return topic
    }
    
    fun getSuggestedTopics(currentTopic: String): List<String> {
        // Return related topics based on current topic
        val relatedTopicsMap = mapOf(
            "Indian Constitution" to listOf("Fundamental Rights", "Directive Principles", "Constitutional Amendments"),
            "Indian History" to listOf("Ancient India", "Medieval India", "Modern India"),
            "Geography of India" to listOf("Physical Geography", "Indian Rivers", "Mountain Ranges of India"),
            "Indian Economy" to listOf("Five Year Plans", "Indian Agriculture", "Indian Foreign Policy"),
            "Indian Polity" to listOf("Indian Parliament", "Supreme Court of India", "Election Commission"),
            "Environment and Ecology" to listOf("Biodiversity", "Climate Change", "Indian Rivers"),
        )
        
        return relatedTopicsMap[currentTopic] 
            ?: upscTopics.filter { it != currentTopic }.shuffled().take(3)
    }
    
    /**
     * Fetch questions with pagination support for infinite scroll
     * Uses the new BoonScroll Elasticsearch API
     */
    suspend fun fetchQuestions(topic: String, count: Int, page: Int = 0, userId: String? = null): ApiResult<QuestionResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getQuestions(
                    topic = topic,
                    page = page,
                    size = count,
                    userId = userId
                )
                
                if (response.questions.isEmpty()) {
                    ApiResult.Error("No questions found for this topic. Try another topic.")
                } else {
                    ApiResult.Success(response)
                }
            } catch (e: java.net.UnknownHostException) {
                ApiResult.Error("Unable to connect. Please check your internet connection.", e)
            } catch (e: java.net.SocketTimeoutException) {
                ApiResult.Error("Connection timed out. Please try again.", e)
            } catch (e: retrofit2.HttpException) {
                ApiResult.Error("Server error (${e.code()}). Please try again later.", e)
            } catch (e: com.google.gson.JsonSyntaxException) {
                ApiResult.Error("Invalid response format: ${e.message}", e)
            } catch (e: Exception) {
                ApiResult.Error("Something went wrong: ${e.javaClass.simpleName}", e)
            }
        }
    }
    
    /**
     * Search questions with fuzzy matching
     * Great for partial search and typo tolerance
     */
    suspend fun searchQuestions(query: String, size: Int = 20, page: Int = 0, userId: String? = null): ApiResult<QuestionResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val searchResponse = apiService.searchQuestions(
                    query = query,
                    size = size,
                    page = page,
                    userId = userId
                )
                
                val response = QuestionResponse(
                    questions = searchResponse.questions,
                    topic = query,
                    totalQuestions = searchResponse.totalResults,
                    source = "BoonScroll",
                    generatedAt = System.currentTimeMillis().toString(),
                    hasMore = searchResponse.hasMore,
                    nextPage = searchResponse.nextPage
                )
                
                if (response.questions.isEmpty()) {
                    ApiResult.Error("No questions found for '$query'. Try different keywords.")
                } else {
                    ApiResult.Success(response)
                }
            } catch (e: Exception) {
                ApiResult.Error("Search failed: ${e.message}", e)
            }
        }
    }
    
    /**
     * Load more questions for infinite scroll
     */
    suspend fun loadMoreQuestions(topic: String, page: Int, userId: String? = null): ApiResult<QuestionResponse> {
        return fetchQuestions(topic, count = 10, page = page, userId = userId)
    }
    
    // Fetch 5 questions for random mode
    suspend fun fetchRandomQuestions(topic: String): ApiResult<QuestionResponse> {
        return fetchQuestions(topic, 5)
    }
    
    // Fetch questions for search mode with infinite scroll
    suspend fun fetchSearchQuestions(topic: String, page: Int = 0): ApiResult<QuestionResponse> {
        return fetchQuestions(topic, 10, page)
    }
    
    /**
     * Get autocomplete suggestions for search
     */
    suspend fun getSearchSuggestions(prefix: String): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                if (prefix.length < 2) return@withContext emptyList()
                val response = apiService.getSuggestions(prefix)
                response.suggestions
            } catch (e: Exception) {
                emptyList()
            }
        }
    }
    
    /**
     * Get popular topics
     */
    suspend fun getPopularTopics(): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getPopularTopics()
                response.topics
            } catch (e: Exception) {
                upscTopics.shuffled().take(5)
            }
        }
    }
}
