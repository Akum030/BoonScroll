package com.upscmaster.app.data.repository

import com.upscmaster.app.data.api.BoonScrollApiService
import com.upscmaster.app.data.model.FeedTopic
import com.upscmaster.app.data.model.Question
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
    private val apiService: BoonScrollApiService
) {
    
    /**
     * Fetch the ordered list of topics from the shared feed.
     * All students see the same topic order.
     */
    suspend fun fetchFeedTopics(): ApiResult<List<FeedTopic>> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getFeedTopics()
                if (response.topics.isEmpty()) {
                    ApiResult.Error("No topics available yet. Content is being prepared.")
                } else {
                    ApiResult.Success(response.topics)
                }
            } catch (e: java.net.UnknownHostException) {
                ApiResult.Error("Unable to connect. Please check your internet connection.", e)
            } catch (e: java.net.SocketTimeoutException) {
                ApiResult.Error("Connection timed out. Please try again.", e)
            } catch (e: Exception) {
                ApiResult.Error("Failed to load topics: ${e.javaClass.simpleName}", e)
            }
        }
    }
    
    /**
     * Fetch ordered questions for a topic from the shared feed.
     * Batch 1: page=0, size=20 → questions 1-20
     * Batch 2: page=1, size=20 → questions 21-40
     * Batch 3: page=2, size=10 → questions 41-50
     */
    suspend fun fetchFeedQuestions(topic: String, page: Int = 0, size: Int = 20): ApiResult<QuestionResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val response = apiService.getFeedQuestions(
                    topic = topic,
                    page = page,
                    size = size
                )
                
                if (response.questions.isEmpty()) {
                    ApiResult.Error("No questions found for this topic.")
                } else {
                    ApiResult.Success(response)
                }
            } catch (e: java.net.UnknownHostException) {
                ApiResult.Error("Unable to connect. Please check your internet connection.", e)
            } catch (e: java.net.SocketTimeoutException) {
                ApiResult.Error("Connection timed out. Please try again.", e)
            } catch (e: retrofit2.HttpException) {
                ApiResult.Error("Server error (${e.code()}). Please try again later.", e)
            } catch (e: Exception) {
                ApiResult.Error("Something went wrong: ${e.javaClass.simpleName}", e)
            }
        }
    }
    
    /**
     * Search questions with fuzzy matching.
     * Search overrides the feed — user can explore any topic.
     */
    suspend fun searchQuestions(query: String, size: Int = 20, page: Int = 0): ApiResult<QuestionResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val searchResponse = apiService.searchQuestions(
                    query = query,
                    size = size,
                    page = page
                )
                
                val response = QuestionResponse(
                    questions = searchResponse.questions,
                    topic = query,
                    totalQuestions = searchResponse.totalResults,
                    source = if (searchResponse.sourceType == "web") "AI Generated" else "BoonScroll",
                    generatedAt = System.currentTimeMillis().toString(),
                    hasMore = searchResponse.hasMore,
                    nextPage = searchResponse.nextPage,
                    sourceType = searchResponse.sourceType,
                    overview = searchResponse.overview
                )
                
                if (response.questions.isEmpty()) {
                    ApiResult.Error("No questions found for '$query'. Try different keywords.")
                } else {
                    ApiResult.Success(response)
                }
            } catch (e: java.net.UnknownHostException) {
                ApiResult.Error("Unable to connect. Please check your internet connection.", e)
            } catch (e: java.net.SocketTimeoutException) {
                ApiResult.Error("Search is taking too long. AI may be busy — please try again in a moment.", e)
            } catch (e: retrofit2.HttpException) {
                ApiResult.Error("Server error (${e.code()}). Please try again later.", e)
            } catch (e: Exception) {
                ApiResult.Error("Search failed. Please try again.", e)
            }
        }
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
}
