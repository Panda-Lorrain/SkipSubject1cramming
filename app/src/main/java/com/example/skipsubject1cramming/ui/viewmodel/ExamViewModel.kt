package com.example.skipsubject1cramming.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.QuestionLoader
import com.example.skipsubject1cramming.data.model.ExamResult
import com.example.skipsubject1cramming.data.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExamState(
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val answers: Map<String, String> = emptyMap(),      // questionId → 选中答案
    val timeRemaining: Int = 45 * 60,                   // 秒
    val isFinished: Boolean = false,
    val isLoading: Boolean = true,
    val score: Int = 0,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val wrongQuestions: List<Question> = emptyList(),
    val timeUsed: Int = 0,
)

class ExamViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as App).repository

    private val _state = MutableStateFlow(ExamState())
    val state: StateFlow<ExamState> = _state

    fun startExam() {
        viewModelScope.launch(Dispatchers.IO) {
            val questions = QuestionLoader.getRandomQuestions(getApplication(), 100)
            _state.value = ExamState(
                questions = questions,
                isLoading = false,
            )
            startTimer()
        }
    }

    fun selectAnswer(questionId: String, answer: String) {
        val current = _state.value
        if (current.isFinished) return

        // 再次点击同一选项 → 取消选择
        val newAnswers = if (current.answers[questionId] == answer) {
            current.answers - questionId
        } else {
            current.answers + (questionId to answer)
        }
        _state.value = current.copy(answers = newAnswers)
    }

    fun goToQuestion(index: Int) {
        val current = _state.value
        if (index in current.questions.indices) {
            _state.value = current.copy(currentIndex = index)
        }
    }

    fun nextQuestion() {
        val current = _state.value
        if (current.currentIndex < current.questions.size - 1) {
            _state.value = current.copy(currentIndex = current.currentIndex + 1)
        }
    }

    fun prevQuestion() {
        val current = _state.value
        if (current.currentIndex > 0) {
            _state.value = current.copy(currentIndex = current.currentIndex - 1)
        }
    }

    fun submitExam() {
        val current = _state.value
        if (current.isFinished) return

        var correct = 0
        val wrongs = mutableListOf<Question>()

        for (q in current.questions) {
            val userAnswer = current.answers[q.id]
            if (userAnswer != null && userAnswer.equals(q.answer, ignoreCase = true)) {
                correct++
            } else {
                wrongs.add(q)
            }
        }

        val score = correct
        val timeUsed = 45 * 60 - current.timeRemaining

        _state.value = current.copy(
            isFinished = true,
            score = score,
            correctCount = correct,
            wrongCount = wrongs.size,
            wrongQuestions = wrongs,
            timeUsed = timeUsed,
        )

        // 保存考试结果
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            repository.addExamResult(
                ExamResult(
                    date = sdf.format(Date()),
                    score = score,
                    totalQuestions = current.questions.size,
                    timeUsed = timeUsed,
                    passed = score >= 90,
                ),
            )
        }
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000)
                val current = _state.value
                if (current.isFinished) break
                val newTime = current.timeRemaining - 1
                if (newTime <= 0) {
                    submitExam()
                    break
                }
                _state.value = current.copy(timeRemaining = newTime)
            }
        }
    }
}
