package com.aidhunik.boonscroll.ui.screen.feed

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.aidhunik.boonscroll.data.SessionManager
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.ExamCard
import com.aidhunik.boonscroll.domain.repository.CardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FeedViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    private val sessionManager: SessionManager,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val exam: String = checkNotNull(savedStateHandle["exam"])
    val topic: String = checkNotNull(savedStateHandle["topic"])
    private val cardTypeString: String = checkNotNull(savedStateHandle["cardType"])

    val cardType: CardType = runCatching {
        CardType.valueOf(cardTypeString.uppercase())
    }.getOrDefault(CardType.FACT)

    val cards: Flow<PagingData<ExamCard>> = cardRepository
        .getFeedPaged(exam, topic, cardType)
        .cachedIn(viewModelScope)

    private val _flippedCardId = MutableStateFlow<Long?>(null)
    val flippedCardId: StateFlow<Long?> = _flippedCardId.asStateFlow()

    // Gate: show login bottom sheet when limit hit
    val showLoginGate: Flow<Boolean> = sessionManager.showLoginGate
    val isLoggedIn: Flow<Boolean> = sessionManager.isLoggedIn

    // Track which card indices have been recorded (avoid double-counting)
    private var maxSeenIndex = -1

    fun flipCard(id: Long) {
        _flippedCardId.value = if (_flippedCardId.value == id) null else id
    }

    fun unflipCard() {
        _flippedCardId.value = null
    }

    // Called each time a new card enters the viewport
    fun onCardVisible(index: Int) {
        if (index > maxSeenIndex) {
            maxSeenIndex = index
            viewModelScope.launch { sessionManager.recordSwipe() }
        }
    }
}
