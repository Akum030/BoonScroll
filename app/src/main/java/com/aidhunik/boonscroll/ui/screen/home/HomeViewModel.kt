package com.aidhunik.boonscroll.ui.screen.home

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import com.aidhunik.boonscroll.domain.model.Exam
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor() : ViewModel() {

    private val _exams = MutableStateFlow(Exam.ALL_EXAMS)
    val exams: StateFlow<List<Exam>> = _exams.asStateFlow()
}
