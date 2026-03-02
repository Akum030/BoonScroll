package com.upscmaster.app.util

/**
 * Ultra-fast image utilities for UPSC flashcards.
 * Uses Lorem Picsum (CDN-backed, ~50ms load times) for consistent,
 * fast-loading images. Each question gets a deterministic image
 * based on its ID hash.
 */
object ImageUtils {
    
    /**
     * Get a fast, deterministic image URL for a question.
     * Uses picsum.photos which is CDN-backed and very fast.
     * The seed ensures the same question always gets the same image.
     */
    fun getImageUrlForTopic(topic: String, questionId: String = ""): String {
        // Use a hash of topic + questionId for deterministic seed
        val seed = (topic + questionId).hashCode().let { 
            (it and Int.MAX_VALUE) % 1000 
        }
        return "https://picsum.photos/seed/$seed/800/600"
    }
    
    /**
     * Get a placeholder image URL (instant loading)
     */
    fun getPlaceholderUrl(seed: Int = 0): String {
        return "https://picsum.photos/seed/$seed/800/600"
    }
    
    /**
     * Preload URLs for upcoming questions
     */
    fun getPreloadUrls(topics: List<String>): List<String> {
        return topics.take(5).mapIndexed { index, topic ->
            getImageUrlForTopic(topic, "preload_$index")
        }
    }
}
