package com.aidhunik.boonscroll.ui.screen.feed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.aidhunik.boonscroll.data.SessionManager
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.domain.model.Topic
import com.aidhunik.boonscroll.domain.repository.CardRepository
import com.aidhunik.boonscroll.util.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedFilter(
    val exam: String,
    val topic: String,
    val cardType: CardType
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    private val sessionManager: SessionManager,
    private val networkMonitor: NetworkMonitor,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // Initial filter from navigation args
    private val initialExam: String = checkNotNull(savedStateHandle["exam"])
    private val initialTopic: String = checkNotNull(savedStateHandle["topic"])
    private val initialCardType: CardType = runCatching {
        CardType.valueOf((savedStateHandle.get<String>("cardType") ?: "RANDOM").uppercase())
    }.getOrDefault(CardType.RANDOM)

    private val _filter = MutableStateFlow(
        FeedFilter(initialExam, initialTopic, initialCardType)
    )
    val filter: StateFlow<FeedFilter> = _filter.asStateFlow()

    // Cards paged — switches whenever filter changes
    val cards: Flow<PagingData<ExamCard>> = _filter.flatMapLatest { f ->
        cardRepository.getFeedPaged(f.exam, f.topic, f.cardType)
    }.cachedIn(viewModelScope)

    // Topics for the filter sheet
    val topics: StateFlow<List<Topic>> = cardRepository
        .getTopics(initialExam)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Topic.UPSC_TOPICS)

    // Flip state: which card is currently showing its back
    private val _flippedCardId = MutableStateFlow<Long?>(null)
    val flippedCardId: StateFlow<Long?> = _flippedCardId.asStateFlow()

    // Auth gate
    val showLoginGate: Flow<Boolean> = sessionManager.showLoginGate
    val isLoggedIn: Flow<Boolean> = sessionManager.isLoggedIn

    // Streak & progress
    val streakDays: Flow<Int> = sessionManager.streakDays
    val totalCardsSeen: Flow<Long> = sessionManager.totalCardsSeen

    // Connectivity
    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // Swipe tracking (avoid double-counting on back-scroll)
    private var maxSeenIndex = -1

    // Card status cache: cardId -> (saved, known)
    private val _cardStatusCache = MutableStateFlow<Map<Long, Pair<Boolean, Boolean>>>(emptyMap())
    val cardStatusCache: StateFlow<Map<Long, Pair<Boolean, Boolean>>> = _cardStatusCache.asStateFlow()

    fun flipCard(id: Long) {
        _flippedCardId.value = if (_flippedCardId.value == id) null else id
    }

    fun onCardVisible(index: Int) {
        if (index > maxSeenIndex) {
            maxSeenIndex = index
            viewModelScope.launch { sessionManager.recordSwipe() }
        }
    }

    fun onPageChanged(page: Int, cardId: Long) {
        // Unflip previous card
        _flippedCardId.value = null
        onCardVisible(page)
        // Prefetch status if not cached
        if (!_cardStatusCache.value.containsKey(cardId)) {
            viewModelScope.launch {
                cardRepository.observeCardStatus(cardId).collect { status ->
                    _cardStatusCache.value = _cardStatusCache.value + (cardId to status)
                }
            }
        }
    }

    fun toggleSave(cardId: Long) {
        val current = _cardStatusCache.value[cardId]?.first ?: false
        _cardStatusCache.value = _cardStatusCache.value + (cardId to
                Pair(!current, _cardStatusCache.value[cardId]?.second ?: false))
        viewModelScope.launch { cardRepository.setSaved(cardId, !current) }
    }

    fun toggleKnown(cardId: Long) {
        val current = _cardStatusCache.value[cardId]?.second ?: false
        _cardStatusCache.value = _cardStatusCache.value + (cardId to
                Pair(_cardStatusCache.value[cardId]?.first ?: false, !current))
        viewModelScope.launch { cardRepository.setKnown(cardId, !current) }
    }

    fun setTopic(topic: String) {
        _filter.value = _filter.value.copy(topic = topic)
        maxSeenIndex = -1
        _flippedCardId.value = null
    }

    fun setCardType(type: CardType) {
        _filter.value = _filter.value.copy(cardType = type)
        maxSeenIndex = -1
        _flippedCardId.value = null
    }
}
