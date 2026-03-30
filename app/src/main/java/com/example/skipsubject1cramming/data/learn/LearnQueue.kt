package com.example.skipsubject1cramming.data.learn

import com.example.skipsubject1cramming.data.model.QuestionWithProgress

/**
 * 学习队列管理器
 *
 * 核心逻辑：
 * - 新题首次出现 → 用户答题 → 答对放入等待队列（N题后复现），答错放回新题队列
 * - 复现时答对 → streak+1 → 继续等待复现或掌握
 * - 复现时答错 → streak清零 → 放回新题队列
 * - 连续3次答对 = 掌握，移出队列
 * - 所有题掌握 = 学习完成
 */
class LearnQueue(initialQuestions: List<QuestionWithProgress>) {

    companion object {
        const val STREAK_TO_MASTER = 3    // 连续3次答对 = 掌握
        const val REPEAT_INTERVAL = 3     // 每隔3题复现一次
    }

    data class QueueItem(
        val question: QuestionWithProgress,
        val appearanceCount: Int,
    )

    private data class WaitingItem(
        val question: QuestionWithProgress,
        val waitUntilConsumed: Int,  // 当 consumedCount 达到这个值时插入
    )

    private val newQueue = initialQuestions.toMutableList()
    private val waitingItems = mutableListOf<WaitingItem>()
    private val displayQueue = mutableListOf<QueueItem>()
    private val streakMap = mutableMapOf<String, Int>()
    private val _masteredIds = mutableSetOf<String>()

    // 全局消费计数器，每次 consumeCurrent +1
    private var consumedCount = 0

    val masteredIds: Set<String> get() = _masteredIds
    val totalQuestionCount: Int = initialQuestions.size

    init {
        initialQuestions.forEach { streakMap[it.question.id] = 0 }
        rebuildDisplayQueue()
    }

    val items: List<QueueItem> get() = displayQueue.toList()
    val isEmpty: Boolean get() = displayQueue.isEmpty()
    val size: Int get() = displayQueue.size

    fun getStreak(questionId: String): Int = streakMap[questionId] ?: 0
    fun getAllStreaks(): Map<String, Int> = streakMap.toMap()

    fun handleAnswer(questionId: String, correct: Boolean) {
        val target = newQueue.find { it.question.id == questionId }
            ?: waitingItems.find { it.question.question.id == questionId }?.question
            ?: displayQueue.find { it.question.question.id == questionId }?.question
            ?: return

        if (correct) {
            val currentStreak = (streakMap[questionId] ?: 0) + 1
            streakMap[questionId] = currentStreak

            if (currentStreak >= STREAK_TO_MASTER) {
                _masteredIds.add(questionId)
                // 已掌握，无需重建队列
            } else {
                // 放入等待队列：再过 REPEAT_INTERVAL 题后复现
                waitingItems.add(
                    WaitingItem(
                        question = target,
                        waitUntilConsumed = consumedCount + REPEAT_INTERVAL,
                    )
                )
            }
        } else {
            streakMap[questionId] = 0
        }

        // 从所有队列移除
        newQueue.removeAll { it.question.id == questionId }
        waitingItems.removeAll { it.question.question.id == questionId }
        displayQueue.removeAll { it.question.question.id == questionId }

        // 答错放回新题队列末尾
        if (!correct) {
            newQueue.add(target)
        }

        rebuildDisplayQueue()
    }

    fun consumeCurrent() {
        if (displayQueue.isNotEmpty()) {
            displayQueue.removeAt(0)
            consumedCount++
            insertDueWaitingItems()
        }
    }

    private fun rebuildDisplayQueue() {
        displayQueue.clear()
        newQueue.forEach { q ->
            displayQueue.add(QueueItem(q, 1))
        }
        insertDueWaitingItems()
    }

    private fun insertDueWaitingItems() {
        val dueItems = waitingItems.filter { it.waitUntilConsumed <= consumedCount }
        waitingItems.removeAll(dueItems)

        dueItems.forEach { item ->
            val streak = streakMap[item.question.question.id] ?: 0
            displayQueue.add(
                QueueItem(item.question, streak + 1)
            )
        }
    }
}
