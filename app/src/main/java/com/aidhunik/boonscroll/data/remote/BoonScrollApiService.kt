package com.aidhunik.boonscroll.data.remote

import com.aidhunik.boonscroll.data.remote.dto.CardDto
import com.aidhunik.boonscroll.data.remote.dto.FeedResponse
import com.aidhunik.boonscroll.data.remote.dto.TopicDto
import retrofit2.http.GET
import retrofit2.http.Query

interface BoonScrollApiService {

    @GET("health")
    suspend fun health(): Map<String, String>

    @GET("topics")
    suspend fun getTopics(
        @Query("exam") exam: String
    ): List<TopicDto>

    @GET("feed")
    suspend fun getFeed(
        @Query("exam") exam: String,
        @Query("topic") topic: String,
        @Query("type") type: String,
        @Query("page") page: Int,
        @Query("size") size: Int = 20
    ): FeedResponse
}
