package com.aidhunik.boonscroll.ui.screen.topic

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import com.aidhunik.boonscroll.domain.model.CardType
import com.aidhunik.boonscroll.domain.model.Topic
import com.aidhunik.boonscroll.domain.repository.CardRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TopicUiState(
    val topics: List<Topic> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class TopicViewModel @Inject constructor(
    private val cardRepository: CardRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val exam: String = checkNotNull(savedStateHandle["exam"])

    private val _uiState = MutableStateFlow(TopicUiState(isLoading = true))
    val uiState: StateFlow<TopicUiState> = _uiState.asStateFlow()

    private val _selectedType = MutableStateFlow(CardType.FACT)
    val selectedType: StateFlow<CardType> = _selectedType.asStateFlow()

    init {
        loadTopics()
    }

    private fun loadTopics() {
        viewModelScope.launch {
            cardRepository.getTopics(exam).collect { topics ->
                _uiState.value = TopicUiState(
                    topics = topics,
                    isLoading = false,
                    error = null
                )
            }
        }
    }

    fun selectCardType(cardType: CardType) {
        _selectedType.value = cardType
    }
}
