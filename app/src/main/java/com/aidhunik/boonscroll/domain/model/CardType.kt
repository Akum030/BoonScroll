package com.aidhunik.boonscroll.domain.model

enum class CardType(
    val displayName: String,
    val emoji: String,
    val description: String
) {
    FACT("Facts", "📌", "Direct facts and definitions"),
    NUMBER("Numbers", "🔢", "Dates, statistics, and numerical facts"),
    MNEMONIC("Mnemonics", "🧠", "Memory tricks and acronyms"),
    RANDOM("Random", "🎲", "Mix of all types")
}
