package com.example.skipsubject1cramming.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

enum class LearnTab { LEARN, REVIEW, BROWSE }

data class LearnState(
    val currentTab: LearnTab = LearnTab.LEARN,
    val questions: List<QuestionWithProgress> = emptyList(),
    val currentIndex: Int = 0,
    val isAnswerRevealed: Boolean = false,
    val remembered: Int = 0,
    val notRemembered: Int = 0,
    val isLoading: Boolean = true,
    val isSessionComplete: Boolean = false,
)

class LearnViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as App).repository

    private val _state = MutableStateFlow(LearnState())
    val state: StateFlow<LearnState> = _state

    fun switchTab(tab: LearnTab) {
        _state.value = _state.value.copy(currentTab = tab, isLoading = true)
        when (tab) {
            LearnTab.LEARN -> startLearnSession()
            LearnTab.REVIEW -> startReviewSession()
            LearnTab.BROWSE -> loadBrowse()
        }
    }

    fun startLearnSession(count: Int = 20) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val questions = repository.getNewQuestions(count)
            _state.value = _state.value.copy(
                questions = questions,
                currentIndex = 0,
                isAnswerRevealed = false,
                remembered = 0,
                notRemembered = 0,
                isLoading = false,
                isSessionComplete = false,
                currentTab = LearnTab.LEARN,
            )
        }
    }

    fun startReviewSession(count: Int = 25) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val questions = repository.getReviewQuestions(count)
            _state.value = _state.value.copy(
                questions = questions,
                currentIndex = 0,
                isAnswerRevealed = false,
                remembered = 0,
                notRemembered = 0,
                isLoading = false,
                isSessionComplete = false,
                currentTab = LearnTab.REVIEW,
            )
        }
    }

    private fun loadBrowse() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val allWithProgress = repository.getAllWithProgress()
            allWithProgress.collect { list ->
                _state.value = _state.value.copy(
                    questions = list,
                    isLoading = false,
                    isAnswerRevealed = true, // 浏览模式默认展示答案
                )
            }
        }
    }

    fun revealAnswer() {
        _state.value = _state.value.copy(isAnswerRevealed = true)
    }

    fun rateRemembered() {
        val current = _state.value
        val questionId = current.questions.getOrNull(current.currentIndex)?.question?.id ?: return

        viewModelScope.launch {
            repository.recordAnswer(questionId, true)
            repository.recordNewLearned()

            val newRemembered = current.remembered + 1
            val nextIndex = current.currentIndex + 1
            val isComplete = nextIndex >= current.questions.size

            _state.value = current.copy(
                remembered = newRemembered,
                isAnswerRevealed = false,
                currentIndex = if (isComplete) current.currentIndex else nextIndex,
                isSessionComplete = isComplete,
            )
        }
    }

    fun rateNotRemembered() {
        val current = _state.value
        val questionId = current.questions.getOrNull(current.currentIndex)?.question?.id ?: return

        viewModelScope.launch {
            repository.recordAnswer(questionId, false)
            repository.recordReviewed()

            val newNotRemembered = current.notRemembered + 1
            val nextIndex = current.currentIndex + 1
            val isComplete = nextIndex >= current.questions.size

            _state.value = current.copy(
                notRemembered = newNotRemembered,
                isAnswerRevealed = false,
                currentIndex = if (isComplete) current.currentIndex else nextIndex,
                isSessionComplete = isComplete,
            )
        }
    }

    fun goToQuestion(index: Int) {
        val current = _state.value
        if (index in current.questions.indices) {
            _state.value = current.copy(
                currentIndex = index,
                isAnswerRevealed = if (current.currentTab == LearnTab.BROWSE) true else false,
            )
        }
    }

    fun dismissSessionComplete() {
        _state.value = _state.value.copy(isSessionComplete = false)
    }
}
