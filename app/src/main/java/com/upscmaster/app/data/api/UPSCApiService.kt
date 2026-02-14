package com.upscmaster.app.data.api

import com.upscmaster.app.data.model.QuestionRequest
import com.upscmaster.app.data.model.QuestionResponse
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * @deprecated Use BoonScrollApiService instead
 * This is kept for backward compatibility with the legacy n8n flow
 */
@Deprecated("Use BoonScrollApiService instead")
interface UPSCApiService {
    
    @POST("webhook/lets_upsc")
    suspend fun getQuestions(
        @Body request: QuestionRequest
    ): ResponseBody
}
