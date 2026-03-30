package com.example.skipsubject1cramming.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class LearnTab { LEARN, REVIEW, BROWSE }

/** 记录每道题的答题状态 */
@Serializable
data class AnswerRecord(
    val selectedOptionIndex: Int? = null,
    val isCorrect: Boolean? = null,
)

/** 用于持久化的 session 快照 */
@Serializable
data class LearnSessionSnapshot(
    val questionIds: List<String> = emptyList(),
    val currentIndex: Int = 0,
    val answeredMapJson: String = "{}",
    val remembered: Int = 0,
    val notRemembered: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

data class LearnState(
    val currentTab: LearnTab = LearnTab.LEARN,
    val questions: List<QuestionWithProgress> = emptyList(),
    val currentIndex: Int = 0,
    val answeredMap: Map<Int, AnswerRecord> = emptyMap(),
    val remembered: Int = 0,
    val notRemembered: Int = 0,
    val isLoading: Boolean = true,
    val isSessionComplete: Boolean = false,
    val favoriteIds: Set<String> = emptySet(),
)

class LearnViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as App).repository
    private val progressStore = (app as App).progressStore
    private val json = Json { ignoreUnknownKeys = true }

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

            // 尝试恢复未完成的 session
            val snapshot = progressStore.loadSessionSnapshot("LEARN")
            if (snapshot != null) {
                val hasUnanswered = try {
                    val map = json.decodeFromString<Map<Int, AnswerRecord>>(snapshot.answeredMapJson)
                    map.size < snapshot.questionIds.size
                } catch (_: Exception) {
                    false
                }
                if (hasUnanswered) {
                    val matchedQuestions = repository.allQuestions
                        .filter { it.id in snapshot.questionIds }
                        .map { q -> QuestionWithProgress(q) }
                    if (matchedQuestions.size == snapshot.questionIds.size) {
                        val restoredMap = try {
                            json.decodeFromString<Map<Int, AnswerRecord>>(snapshot.answeredMapJson)
                        } catch (_: Exception) {
                            emptyMap()
                        }
                        _state.value = _state.value.copy(
                            questions = matchedQuestions,
                            currentIndex = snapshot.currentIndex.coerceIn(0, matchedQuestions.size - 1),
                            answeredMap = restoredMap,
                            remembered = snapshot.remembered,
                            notRemembered = snapshot.notRemembered,
                            isLoading = false,
                            isSessionComplete = false,
                            currentTab = LearnTab.LEARN,
                        )
                        syncFavoritesFromProgress()
                        return@launch
                    }
                }
            }

            // 没有可恢复的 session，创建新的
            val questions = repository.getNewQuestions(count)
            _state.value = _state.value.copy(
                questions = questions,
                currentIndex = 0,
                answeredMap = emptyMap(),
                remembered = 0,
                notRemembered = 0,
                isLoading = false,
                isSessionComplete = false,
                currentTab = LearnTab.LEARN,
            )
            syncFavoritesFromProgress()
            saveSnapshot()
        }
    }

    fun startReviewSession(count: Int = 25) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)

            val snapshot = progressStore.loadSessionSnapshot("REVIEW")
            if (snapshot != null) {
                val hasUnanswered = try {
                    val map = json.decodeFromString<Map<Int, AnswerRecord>>(snapshot.answeredMapJson)
                    map.size < snapshot.questionIds.size
                } catch (_: Exception) {
                    false
                }
                if (hasUnanswered) {
                    val matchedQuestions = repository.allQuestions
                        .filter { it.id in snapshot.questionIds }
                        .map { q -> QuestionWithProgress(q) }
                    if (matchedQuestions.size == snapshot.questionIds.size) {
                        val restoredMap = try {
                            json.decodeFromString<Map<Int, AnswerRecord>>(snapshot.answeredMapJson)
                        } catch (_: Exception) {
                            emptyMap()
                        }
                        _state.value = _state.value.copy(
                            questions = matchedQuestions,
                            currentIndex = snapshot.currentIndex.coerceIn(0, matchedQuestions.size - 1),
                            answeredMap = restoredMap,
                            remembered = snapshot.remembered,
                            notRemembered = snapshot.notRemembered,
                            isLoading = false,
                            isSessionComplete = false,
                            currentTab = LearnTab.REVIEW,
                        )
                        syncFavoritesFromProgress()
                        return@launch
                    }
                }
            }

            val questions = repository.getReviewQuestions(count)
            _state.value = _state.value.copy(
                questions = questions,
                currentIndex = 0,
                answeredMap = emptyMap(),
                remembered = 0,
                notRemembered = 0,
                isLoading = false,
                isSessionComplete = false,
                currentTab = LearnTab.REVIEW,
            )
            syncFavoritesFromProgress()
            saveSnapshot()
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
                )
            }
        }
    }

    fun revealAnswer() {
        val current = _state.value
        val idx = current.currentIndex
        _state.value = current.copy(
            answeredMap = current.answeredMap + (idx to AnswerRecord()),
            notRemembered = current.notRemembered + 1,
        )
        saveSnapshot()

        // 纯显示答案，记为"没记住"
        val questionId = current.questions.getOrNull(idx)?.question?.id ?: return
        viewModelScope.launch {
            repository.recordAnswer(questionId, false)
            if (current.currentTab == LearnTab.LEARN) {
                repository.recordNewLearned()
            } else {
                repository.recordReviewed()
            }
        }
    }

    fun selectOption(optionIndex: Int) {
        val current = _state.value
        if (current.answeredMap.containsKey(current.currentIndex)) return

        val question = current.questions.getOrNull(current.currentIndex)?.question ?: return
        val selectedTitle = question.itemsTitleArray.getOrNull(optionIndex) ?: return
        val correct = selectedTitle.equals(question.answer, ignoreCase = true)

        val record = AnswerRecord(
            selectedOptionIndex = optionIndex,
            isCorrect = correct,
        )
        _state.value = current.copy(
            answeredMap = current.answeredMap + (current.currentIndex to record),
            remembered = if (correct) current.remembered + 1 else current.remembered,
            notRemembered = if (!correct) current.notRemembered + 1 else current.notRemembered,
        )
        saveSnapshot()

        // 写入 progress（统计 + 间隔复习）
        viewModelScope.launch {
            repository.recordAnswer(question.id, correct)
            if (current.currentTab == LearnTab.LEARN) {
                repository.recordNewLearned()
            } else {
                repository.recordReviewed()
            }
        }
    }

    fun goToNext() {
        val current = _state.value
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
            // 最后一题 → 完成学习，清除 session 快照
            viewModelScope.launch {
                progressStore.clearSessionSnapshot(current.currentTab.name)
            }
            _state.value = current.copy(isSessionComplete = true)
        } else {
            _state.value = current.copy(currentIndex = nextIndex)
            saveSnapshot()
        }
    }

    fun goToQuestion(index: Int) {
        val current = _state.value
        if (index in current.questions.indices) {
            _state.value = current.copy(currentIndex = index)
        }
    }

    fun dismissSessionComplete() {
        _state.value = _state.value.copy(isSessionComplete = false)
    }

    /** 保存当前 session 快照到 DataStore */
    private fun saveSnapshot() {
        val current = _state.value
        if (current.questions.isEmpty()) return

        viewModelScope.launch {
            val snapshot = LearnSessionSnapshot(
                questionIds = current.questions.map { it.question.id },
                currentIndex = current.currentIndex,
                answeredMapJson = json.encodeToString(current.answeredMap),
                remembered = current.remembered,
                notRemembered = current.notRemembered,
            )
            progressStore.saveSessionSnapshot(current.currentTab.name, snapshot)
        }
    }

    /** 切换当前题目的收藏状态 */
    fun toggleFavorite() {
        val current = _state.value
        val questionId = current.questions.getOrNull(current.currentIndex)?.question?.id ?: return
        val isCurrentlyFavorite = questionId in current.favoriteIds
        val newFavorites = if (isCurrentlyFavorite) {
            current.favoriteIds - questionId
        } else {
            current.favoriteIds + questionId
        }
        _state.value = current.copy(favoriteIds = newFavorites)

        viewModelScope.launch {
            repository.toggleFavorite(questionId)
        }
    }

    /** 从 progressMap 同步收藏状态到 UI state */
    private fun syncFavoritesFromProgress() {
        viewModelScope.launch {
            val progressMap = progressStore.progressMap.first()
            val favIds = progressMap.filter { it.value.isFavorite }.keys
            _state.value = _state.value.copy(favoriteIds = favIds)
        }
    }
}
