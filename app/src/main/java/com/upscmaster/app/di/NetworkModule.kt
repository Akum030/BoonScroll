package com.upscmaster.app.di

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.upscmaster.app.data.api.BoonScrollApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    
    // BoonScroll API - Elasticsearch backed
    // Production: boonscroll.lehana.in (Traefik reverse proxy)
    // Development: local IP on same WiFi network
    private const val BOONSCROLL_BASE_URL = "http://192.168.29.117:3000/"
    // TODO: For production deployment, switch to:
    // private const val BOONSCROLL_BASE_URL = "https://boonscroll.lehana.in/"
    
    @Provides
    @Singleton
    fun provideGson(): Gson = GsonBuilder()
        .setLenient()
        .create()
    
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)  // Increased for AI fallback responses
            .readTimeout(90, TimeUnit.SECONDS)     // AI generation can take up to 90s
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, gson: Gson): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BOONSCROLL_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }
    
    @Provides
    @Singleton
    fun provideBoonScrollApiService(retrofit: Retrofit): BoonScrollApiService {
        return retrofit.create(BoonScrollApiService::class.java)
    }
}
