package com.upscmaster.app.data.api

import com.upscmaster.app.data.model.QuestionResponse
import com.upscmaster.app.data.model.FeedTopicsResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * BoonScroll API Service
 * Shared feed - all students see same deterministic question order
 */
interface BoonScrollApiService {
    
    /**
     * Get ordered list of all topics in the shared feed
     * Returns topics in deterministic order with question counts
     */
    @GET("api/v1/feed/topics")
    suspend fun getFeedTopics(): FeedTopicsResponse
    
    /**
     * Get ordered questions for a specific topic
     * All students see the same questions in the same order
     * @param topic Topic name (URL-encoded)
     * @param page Page number (0-indexed). Page 0 = Q1-20, Page 1 = Q21-40, Page 2 = Q41-50
     * @param size Number of questions per page (default 20)
     */
    @GET("api/v1/feed/{topic}")
    suspend fun getFeedQuestions(
        @Path("topic") topic: String,
        @Query("page") page: Int = 0,
        @Query("size") size: Int = 20
    ): QuestionResponse
    
    /**
     * Search questions with fuzzy matching
     * Supports partial matching, typo tolerance
     */
    @GET("api/v1/search")
    suspend fun searchQuestions(
        @Query("q") query: String,
        @Query("size") size: Int = 20,
        @Query("page") page: Int = 0
    ): SearchResponse
    
    /**
     * Get autocomplete suggestions
     */
    @GET("api/v1/search/suggest")
    suspend fun getSuggestions(
        @Query("prefix") prefix: String,
        @Query("size") size: Int = 5
    ): SuggestionsResponse
    
    /**
     * Track question view (analytics)
     */
    @POST("api/v1/questions/{id}/view")
    suspend fun trackQuestionView(
        @Path("id") questionId: String,
        @Body body: ViewTrackRequest = ViewTrackRequest()
    )
}

// Response models
data class SearchResponse(
    val questions: List<com.upscmaster.app.data.model.Question> = emptyList(),
    val query: String = "",
    val totalResults: Int = 0,
    val took: Long = 0,
    val hasMore: Boolean = false,
    val nextPage: Int? = null,
    // Web fallback fields (present when ES had 0 results and AI generated content)
    val sourceType: String? = null,  // "web" when from AI fallback
    val overview: String? = null     // Topic overview from AI fallback
)

data class SuggestionsResponse(
    val suggestions: List<String> = emptyList(),
    val prefix: String = ""
)

data class ViewTrackRequest(
    val userId: String? = null
)
