package com.example.skipsubject1cramming.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.learn.LearnQueue
import com.example.skipsubject1cramming.data.learn.QueueSnapshot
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
    val workingIndex: Int = 0,
    val queueSnapshotJson: String? = null,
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
    // Learn 模式新增字段
    val appearanceCount: Int = 1,               // 当前题第几次出现
    val streakForCurrent: Int = 0,               // 当前题连续答对次数
    val masteredInSession: Int = 0,              // 本轮已掌握题数
    val totalInSession: Int = 0,                 // 本轮总题数
    val currentStreakMap: Map<String, Int> = emptyMap(),  // 所有题的 streak 快照
    val isLearnMode: Boolean = false,            // 是否为队列驱动的 Learn 模式
    val workingIndex: Int = 0,                   // 当前工作位置（滑动时不更新，仅"下一题"推进）
)

class LearnViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as App).repository
    private val progressStore = (app as App).progressStore
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(LearnState())
    val state: StateFlow<LearnState> = _state

    // Learn 模式的队列（仅 LEARN tab 使用）
    private var learnQueue: LearnQueue? = null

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

            // 尝试恢复上次的 session
            val snapshot = progressStore.loadSessionSnapshot("LEARN")
            if (snapshot != null && snapshot.queueSnapshotJson != null) {
                val restoredQuestions = repository.allQuestions
                    .filter { it.id in snapshot.questionIds }
                    .map { q -> QuestionWithProgress(q) }

                if (restoredQuestions.size == snapshot.questionIds.size) {
                    val queueSnapshot = try {
                        json.decodeFromString<QueueSnapshot>(snapshot.queueSnapshotJson)
                    } catch (_: Exception) { null }

                    if (queueSnapshot != null) {
                        val restoredQueue = LearnQueue.fromSnapshot(queueSnapshot) { id ->
                            repository.allQuestions.find { it.id == id }
                                ?.let { QuestionWithProgress(it) }
                        }

                        if (restoredQueue != null) {
                            learnQueue = restoredQueue
                            val restoredMap = try {
                                json.decodeFromString<Map<Int, AnswerRecord>>(snapshot.answeredMapJson)
                            } catch (_: Exception) { emptyMap() }

                            val currentQuestionId = restoredQuestions
                                .getOrNull(snapshot.currentIndex)?.question?.id ?: ""

                            _state.value = _state.value.copy(
                                questions = restoredQuestions,
                                currentIndex = snapshot.currentIndex.coerceIn(0, restoredQuestions.size - 1),
                                answeredMap = restoredMap,
                                remembered = snapshot.remembered,
                                notRemembered = snapshot.notRemembered,
                                isLoading = false,
                                isSessionComplete = false,
                                currentTab = LearnTab.LEARN,
                                isLearnMode = true,
                                appearanceCount = 1,
                                streakForCurrent = restoredQueue.getStreak(currentQuestionId),
                                masteredInSession = restoredQueue.masteredCount,
                                totalInSession = restoredQueue.totalQuestionCount,
                                currentStreakMap = restoredQueue.getAllStreaks(),
                                workingIndex = snapshot.workingIndex,
                            )
                            syncFavoritesFromProgress()
                            return@launch
                        }
                    }
                }
            }

            // 无快照可恢复，开始新 session
            val newQuestions = repository.getNewQuestions(count)

            if (newQuestions.isEmpty()) {
                _state.value = _state.value.copy(
                    questions = emptyList(),
                    isLoading = false,
                    isLearnMode = false,
                )
                return@launch
            }

            // 创建学习队列
            val queue = LearnQueue(newQuestions)
            learnQueue = queue

            _state.value = _state.value.copy(
                questions = newQuestions,
                currentIndex = 0,
                answeredMap = emptyMap(),
                remembered = 0,
                notRemembered = 0,
                isLoading = false,
                isSessionComplete = false,
                currentTab = LearnTab.LEARN,
                isLearnMode = true,
                appearanceCount = 1,
                streakForCurrent = 0,
                masteredInSession = queue.masteredCount,
                totalInSession = queue.totalQuestionCount,
                currentStreakMap = queue.getAllStreaks(),
                workingIndex = 0,
            )
            syncFavoritesFromProgress()
        }
    }

    fun startReviewSession(count: Int = 25) {
        learnQueue = null
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isLearnMode = false)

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
        learnQueue = null
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, isLearnMode = false)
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
        if (current.answeredMap.containsKey(current.currentIndex)) return
        val idx = current.currentIndex
        _state.value = current.copy(
            answeredMap = current.answeredMap + (idx to AnswerRecord()),
            notRemembered = current.notRemembered + 1,
        )

        // 显示答案 = 没记住
        val questionId = current.questions.getOrNull(idx)?.question?.id ?: return
        viewModelScope.launch {
            repository.recordAnswer(questionId, false)
            repository.recordNewLearned()
        }

        // Learn 队列模式下也要处理
        if (current.isLearnMode) {
            val newPages = learnQueue?.handleAnswer(questionId, false) ?: emptyList()
            val updatedQuestions = if (newPages.isNotEmpty()) current.questions + newPages else current.questions
            val queue = learnQueue ?: return
            _state.value = _state.value.copy(
                questions = updatedQuestions,
                streakForCurrent = queue.getStreak(questionId),
                masteredInSession = queue.masteredCount,
                currentStreakMap = queue.getAllStreaks(),
                totalInSession = queue.totalQuestionCount,
            )
        }

        saveSnapshot()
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

        // 写入 progress
        viewModelScope.launch {
            repository.recordAnswer(question.id, correct)
            if (current.currentTab == LearnTab.LEARN) {
                repository.recordNewLearned()
            } else {
                repository.recordReviewed()
            }
        }

        // Learn 队列模式下驱动队列
        if (current.isLearnMode) {
            val newPages = learnQueue?.handleAnswer(question.id, correct) ?: emptyList()
            val updatedQuestions = if (newPages.isNotEmpty()) current.questions + newPages else current.questions
            val queue = learnQueue ?: return
            _state.value = _state.value.copy(
                questions = updatedQuestions,
                streakForCurrent = queue.getStreak(question.id),
                masteredInSession = queue.masteredCount,
                currentStreakMap = queue.getAllStreaks(),
                totalInSession = queue.totalQuestionCount,
            )
        }

        saveSnapshot()
    }

    fun markAsFamiliar() {
        val current = _state.value
        if (!current.isLearnMode || learnQueue == null) return

        val questionId = current.questions.getOrNull(current.currentIndex)?.question?.id ?: return

        val newPages = learnQueue?.markAsMastered(questionId) ?: emptyList()
        val updatedQuestions = if (newPages.isNotEmpty()) current.questions + newPages else current.questions
        val queue = learnQueue ?: return

        _state.value = _state.value.copy(
            questions = updatedQuestions,
            streakForCurrent = queue.getStreak(questionId),
            masteredInSession = queue.masteredCount,
            currentStreakMap = queue.getAllStreaks(),
            totalInSession = queue.totalQuestionCount,
        )

        viewModelScope.launch {
            repository.recordAnswer(questionId, true)
            repository.recordNewLearned()
        }

        saveSnapshot()
    }

    fun goToNext() {
        val current = _state.value

        // Learn 队列模式：移到下一题，追加新的复习页
        if (current.isLearnMode && learnQueue != null) {
            // 检查是否全部掌握
            if (learnQueue!!.isComplete) {
                viewModelScope.launch {
                    progressStore.clearSessionSnapshot("LEARN")
                }
                _state.value = current.copy(isSessionComplete = true)
                return
            }

            val nextIndex = current.currentIndex + 1
            if (nextIndex >= current.questions.size) {
                // 到达末尾但未全部掌握，回到开头继续循环
                _state.value = _state.value.copy(
                    currentIndex = 0,
                    workingIndex = 0,
                    answeredMap = emptyMap(),
                    masteredInSession = learnQueue!!.masteredCount,
                    currentStreakMap = learnQueue!!.getAllStreaks(),
                )
            } else {
                val nextQuestionId = current.questions.getOrNull(nextIndex)?.question?.id ?: ""
                _state.value = _state.value.copy(
                    currentIndex = nextIndex,
                    workingIndex = nextIndex,
                    streakForCurrent = learnQueue!!.getStreak(nextQuestionId),
                    masteredInSession = learnQueue!!.masteredCount,
                    currentStreakMap = learnQueue!!.getAllStreaks(),
                )
            }
            saveSnapshot()
            return
        }

        // 非 Learn 队列模式（Review / Browse / 旧 Learn）
        val nextIndex = current.currentIndex + 1
        if (nextIndex >= current.questions.size) {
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
            if (current.isLearnMode) {
                val questionId = current.questions.getOrNull(index)?.question?.id ?: ""
                _state.value = current.copy(
                    currentIndex = index,
                    streakForCurrent = learnQueue?.getStreak(questionId) ?: 0,
                )
            } else {
                _state.value = current.copy(currentIndex = index)
            }
        }
    }

    fun dismissSessionComplete() {
        _state.value = _state.value.copy(isSessionComplete = false)
    }

    /** 保存当前 session 快照（含队列状态） */
    private fun saveSnapshot() {
        val current = _state.value
        if (current.questions.isEmpty()) return

        viewModelScope.launch {
            val queueJson = if (current.isLearnMode) {
                learnQueue?.toSnapshot()?.let { json.encodeToString(it) }
            } else null

            val snapshot = LearnSessionSnapshot(
                questionIds = current.questions.map { it.question.id },
                currentIndex = current.currentIndex,
                answeredMapJson = json.encodeToString(current.answeredMap),
                remembered = current.remembered,
                notRemembered = current.notRemembered,
                workingIndex = if (current.isLearnMode) current.workingIndex else 0,
                queueSnapshotJson = queueJson,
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
