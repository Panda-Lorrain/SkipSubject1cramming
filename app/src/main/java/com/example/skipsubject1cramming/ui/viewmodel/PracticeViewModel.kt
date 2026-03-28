package com.example.skipsubject1cramming.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skipsubject1cramming.data.QuestionLoader
import com.example.skipsubject1cramming.data.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PracticeMode {
    SEQUENTIAL, RANDOM
}

data class PracticeState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String? = null,
    val isAnswered: Boolean = false,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null,
)

class PracticeViewModel(app: Application) : AndroidViewModel(app) {

    private val _state = MutableStateFlow(PracticeState())
    val state: StateFlow<PracticeState> = _state.asStateFlow()

    fun startPractice(mode: PracticeMode, count: Int = 50) {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val questions = when (mode) {
                    PracticeMode.SEQUENTIAL -> QuestionLoader.load(context).take(count)
                    PracticeMode.RANDOM -> QuestionLoader.getRandomQuestions(context, count)
                }
                Log.d("PracticeVM", "Loaded ${questions.size} questions")
                _state.value = PracticeState(
                    questions = questions,
                    isLoading = false,
                )
            } catch (e: Exception) {
                Log.e("PracticeVM", "Failed to load questions", e)
                _state.value = PracticeState(
                    isLoading = false,
                    error = e.message ?: "加载失败",
                )
            }
        }
    }

    fun startAllSequential() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val questions = QuestionLoader.load(context)
                Log.d("PracticeVM", "Loaded ${questions.size} questions (all)")
                _state.value = PracticeState(
                    questions = questions,
                    isLoading = false,
                )
            } catch (e: Exception) {
                Log.e("PracticeVM", "Failed to load questions", e)
                _state.value = PracticeState(
                    isLoading = false,
                    error = e.message ?: "加载失败",
                )
            }
        }
    }

    val currentQuestion: Question?
        get() = _state.value.questions.getOrNull(_state.value.currentIndex)

    val totalQuestions: Int
        get() = _state.value.questions.size

    fun selectAnswer(answer: String) {
        val s = _state.value
        if (s.isAnswered) return

        val question = currentQuestion ?: return
        val isCorrect = answer == question.answer

        _state.value = s.copy(
            selectedAnswer = answer,
            isAnswered = true,
            correctCount = if (isCorrect) s.correctCount + 1 else s.correctCount,
            wrongCount = if (!isCorrect) s.wrongCount + 1 else s.wrongCount,
        )
    }

    fun nextQuestion() {
        val s = _state.value
        if (s.currentIndex < s.questions.size - 1) {
            _state.value = s.copy(
                currentIndex = s.currentIndex + 1,
                selectedAnswer = null,
                isAnswered = false,
            )
        }
    }

    fun prevQuestion() {
        val s = _state.value
        if (s.currentIndex > 0) {
            _state.value = s.copy(
                currentIndex = s.currentIndex - 1,
                selectedAnswer = null,
                isAnswered = false,
            )
        }
    }

    val isLastQuestion: Boolean
        get() = _state.value.currentIndex >= _state.value.questions.size - 1

    val progress: Float
        get() = if (_state.value.questions.isEmpty()) 0f
        else (_state.value.currentIndex + 1).toFloat() / _state.value.questions.size
}
