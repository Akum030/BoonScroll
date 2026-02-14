package com.upscmaster.app.data.api

import com.upscmaster.app.data.model.QuestionRequest
import com.upscmaster.app.data.model.QuestionResponse
import com.upscmaster.app.data.model.SearchResponse
import com.upscmaster.app.data.model.TopicsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * BoonScroll API Service
 * High-performance Elasticsearch-backed API for millions of concurrent users
 */
interface BoonScrollApiService {
    
    /**
     * Get questions for a topic with infinite scroll support
     * @param topic Topic name (supports fuzzy matching)
     * @param page Page number for pagination (0-indexed)
     * @param size Number of questions per page (max 50)
     * @param userId User ID for personalization (avoid showing repeated questions)
     */
    @GET("api/v1/questions/{topic}")
    suspend fun getQuestions(
        @Path("topic") topic: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 10,
        @Query("userId") userId: String? = null
    ): QuestionResponse
    
    /**
     * Search questions with fuzzy matching
     * Supports partial matching, typo tolerance, and synonym expansion
     */
    @GET("api/v1/search")
    suspend fun searchQuestions(
        @Query("q") query: String,
        @Query("size") size: Int = 20,
        @Query("page") page: Int = 0,
        @Query("userId") userId: String? = null
    ): SearchResponse
    
    /**
     * Get all available topics with question counts
     */
    @GET("api/v1/topics")
    suspend fun getTopics(): TopicsResponse
    
    /**
     * Get trending/popular topics
     */
    @GET("api/v1/topics/popular")
    suspend fun getPopularTopics(
        @Query("limit") limit: Int = 10
    ): PopularTopicsResponse
    
    /**
     * Get autocomplete suggestions
     */
    @GET("api/v1/search/suggest")
    suspend fun getSuggestions(
        @Query("prefix") prefix: String,
        @Query("size") size: Int = 5
    ): SuggestionsResponse
    
    /**
     * Legacy endpoint - compatible with existing n8n flow
     * This endpoint is backed by Elasticsearch now
     */
    @POST("webhook/lets_upsc")
    suspend fun getLegacyQuestions(
        @Body request: QuestionRequest
    ): QuestionResponse
    
    /**
     * Track question view (for analytics)
     */
    @POST("api/v1/questions/{id}/view")
    suspend fun trackQuestionView(
        @Path("id") questionId: String,
        @Body body: ViewTrackRequest = ViewTrackRequest()
    )
    
    /**
     * Get random questions across all topics
     */
    @GET("api/v1/questions/random")
    suspend fun getRandomQuestions(
        @Query("count") count: Int = 5,
        @Query("userId") userId: String? = null
    ): QuestionResponse
}

// Additional response models
data class SearchResponse(
    val questions: List<com.upscmaster.app.data.model.Question> = emptyList(),
    val query: String = "",
    val totalResults: Int = 0,
    val took: Long = 0,
    val hasMore: Boolean = false,
    val nextPage: Int? = null
)

data class PopularTopicsResponse(
    val topics: List<String> = emptyList(),
    val period: String = "today"
)

data class SuggestionsResponse(
    val suggestions: List<String> = emptyList(),
    val prefix: String = ""
)

data class ViewTrackRequest(
    val userId: String? = null
)
