package com.upscmaster.app.util

/**
 * Ultra-fast image utilities for UPSC flashcards
 * Uses Unsplash Source API (CDN-backed, 50-100ms load times)
 * with smart topic-to-keyword mapping for relevant images
 */
object ImageUtils {
    
    // Topic category mappings for relevant images
    private val topicKeywords = mapOf(
        // Indian Constitution & Polity
        "constitution" to "parliament,democracy",
        "polity" to "government,democracy",
        "parliament" to "parliament,legislation",
        "fundamental rights" to "justice,freedom",
        "directive principles" to "welfare,community",
        "judiciary" to "court,justice,gavel",
        "supreme court" to "court,justice",
        "president" to "government,official",
        "governor" to "government,administration",
        "panchayati raj" to "village,rural,community",
        "local government" to "city,municipal,urban",
        "election" to "voting,democracy,ballot",
        "citizenship" to "passport,identity,nation",
        
        // Indian History
        "history" to "monument,ancient,heritage",
        "mughal" to "taj-mahal,islamic-architecture",
        "british" to "colonial,vintage,historical",
        "independence" to "flag,freedom,celebration",
        "freedom struggle" to "revolution,protest,freedom",
        "ancient india" to "temple,ancient,ruins",
        "medieval" to "fort,castle,medieval",
        "harappa" to "archaeology,ancient,ruins",
        "maurya" to "pillar,ancient,stone",
        "gupta" to "temple,golden,ancient",
        "delhi sultanate" to "mosque,islamic,monument",
        "maratha" to "fort,warrior,historical",
        "revolt 1857" to "revolution,military,historical",
        
        // Geography
        "geography" to "landscape,earth,terrain",
        "climate" to "weather,clouds,sky",
        "monsoon" to "rain,clouds,storm",
        "rivers" to "river,water,stream",
        "mountains" to "mountain,himalaya,peak",
        "himalaya" to "himalaya,snow,mountain",
        "plateau" to "plateau,terrain,landscape",
        "soil" to "soil,earth,agriculture",
        "agriculture" to "farming,crops,field",
        "minerals" to "mining,minerals,rocks",
        "ocean" to "ocean,sea,marine",
        "forest" to "forest,trees,nature",
        "desert" to "desert,sand,dunes",
        "islands" to "island,tropical,beach",
        
        // Economy
        "economy" to "finance,business,market",
        "gdp" to "growth,chart,statistics",
        "inflation" to "money,currency,finance",
        "budget" to "finance,document,planning",
        "taxation" to "tax,money,finance",
        "banking" to "bank,finance,building",
        "rbi" to "bank,currency,finance",
        "fiscal policy" to "finance,government,policy",
        "monetary policy" to "currency,money,bank",
        "trade" to "shipping,port,cargo",
        "export" to "shipping,container,port",
        "import" to "cargo,shipping,trade",
        "poverty" to "development,community,help",
        "unemployment" to "job,work,office",
        "five year plan" to "planning,development,growth",
        "niti aayog" to "planning,government,development",
        
        // Science & Technology
        "science" to "laboratory,science,research",
        "technology" to "technology,digital,innovation",
        "space" to "space,rocket,satellite",
        "isro" to "rocket,space,satellite",
        "nuclear" to "energy,power,atom",
        "biotechnology" to "biology,laboratory,dna",
        "nanotechnology" to "technology,microscope,science",
        "it" to "computer,technology,digital",
        "artificial intelligence" to "robot,ai,technology",
        "cyber security" to "security,digital,lock",
        "renewable energy" to "solar,windmill,green-energy",
        "solar" to "solar-panel,sun,energy",
        
        // Environment
        "environment" to "nature,green,forest",
        "pollution" to "pollution,smoke,industry",
        "biodiversity" to "wildlife,nature,animals",
        "wildlife" to "wildlife,tiger,animal",
        "conservation" to "nature,protection,green",
        "climate change" to "earth,climate,environment",
        "global warming" to "earth,temperature,ice",
        "sustainable" to "green,sustainable,eco",
        "ecology" to "ecosystem,nature,biology",
        "deforestation" to "forest,trees,destruction",
        "water conservation" to "water,drop,conservation",
        
        // International Relations
        "international" to "globe,world,diplomacy",
        "united nations" to "un,globe,international",
        "foreign policy" to "diplomacy,handshake,international",
        "defence" to "military,army,defence",
        "nuclear" to "atom,energy,nuclear",
        "treaty" to "document,signature,agreement",
        "diplomacy" to "handshake,meeting,diplomatic",
        
        // Society & Culture
        "culture" to "culture,tradition,festival",
        "art" to "art,painting,creative",
        "dance" to "dance,classical,performance",
        "music" to "music,instrument,classical",
        "literature" to "books,library,reading",
        "religion" to "temple,spiritual,worship",
        "caste" to "community,society,people",
        "women" to "women,empowerment,equality",
        "education" to "school,education,learning",
        "health" to "hospital,medical,health",
        "poverty" to "development,help,community",
        
        // Current Affairs
        "current affairs" to "news,newspaper,globe",
        "g20" to "summit,international,meeting",
        "brics" to "globe,international,summit",
        "covid" to "medical,virus,health",
        "digital india" to "digital,technology,india",
        
        // General fallbacks
        "india" to "india,taj-mahal,monument",
        "general" to "books,study,education"
    )
    
    /**
     * Get an optimized image URL for a topic
     * Uses Unsplash Source API which is CDN-backed and loads in ~50-100ms
     */
    fun getImageUrlForTopic(topic: String, questionId: String = ""): String {
        val keywords = findBestKeywords(topic)
        // Use question ID as seed for consistent images per question
        val seed = questionId.hashCode().toString().replace("-", "")
        
        // Unsplash Source API - extremely fast, CDN-backed
        // Format: https://source.unsplash.com/800x600/?keywords
        // Adding sig parameter ensures different images for different questions
        return "https://source.unsplash.com/800x600/?$keywords&sig=$seed"
    }
    
    /**
     * Get a placeholder image URL (instant loading)
     * Uses Lorem Picsum which is even faster for placeholders
     */
    fun getPlaceholderUrl(seed: Int = 0): String {
        return "https://picsum.photos/seed/$seed/800/600"
    }
    
    /**
     * Find the best matching keywords for a topic
     */
    private fun findBestKeywords(topic: String): String {
        val lowerTopic = topic.lowercase().trim()
        
        // Direct match
        topicKeywords[lowerTopic]?.let { return it }
        
        // Partial match - find any keyword that's contained in the topic
        for ((key, value) in topicKeywords) {
            if (lowerTopic.contains(key) || key.contains(lowerTopic)) {
                return value
            }
        }
        
        // Word-by-word matching
        val words = lowerTopic.split(" ", "-", "_")
        for (word in words) {
            if (word.length > 3) { // Skip short words
                topicKeywords[word]?.let { return it }
                
                // Check if any key contains this word
                for ((key, value) in topicKeywords) {
                    if (key.contains(word)) {
                        return value
                    }
                }
            }
        }
        
        // Smart category detection based on common UPSC topics
        return when {
            lowerTopic.contains("act") || lowerTopic.contains("bill") || 
            lowerTopic.contains("amendment") -> "parliament,legislation,law"
            
            lowerTopic.contains("war") || lowerTopic.contains("battle") -> "military,historical,war"
            
            lowerTopic.contains("river") || lowerTopic.contains("dam") -> "river,water,dam"
            
            lowerTopic.contains("scheme") || lowerTopic.contains("yojana") || 
            lowerTopic.contains("mission") -> "government,development,planning"
            
            lowerTopic.contains("award") || lowerTopic.contains("prize") -> "trophy,award,achievement"
            
            lowerTopic.contains("minister") || lowerTopic.contains("ministry") -> "government,official,politics"
            
            lowerTopic.contains("state") || lowerTopic.contains("capital") -> "city,urban,government"
            
            lowerTopic.contains("tribe") || lowerTopic.contains("tribal") -> "tribal,indigenous,culture"
            
            lowerTopic.contains("festival") || lowerTopic.contains("celebration") -> "festival,celebration,culture"
            
            lowerTopic.contains("temple") || lowerTopic.contains("monument") || 
            lowerTopic.contains("heritage") -> "temple,monument,heritage"
            
            else -> "india,education,books" // Default fallback
        }
    }
    
    /**
     * Preload hints for Coil to optimize image loading
     */
    fun getPreloadUrls(topics: List<String>): List<String> {
        return topics.take(5).mapIndexed { index, topic ->
            getImageUrlForTopic(topic, "preload_$index")
        }
    }
}
