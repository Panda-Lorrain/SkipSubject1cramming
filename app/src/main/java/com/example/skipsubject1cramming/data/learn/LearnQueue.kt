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

    /** 展示队列中的一道题，携带第几次出现的信息 */
    data class QueueItem(
        val question: QuestionWithProgress,
        val appearanceCount: Int,    // 第几次出现 (1, 2, 3)
    )

    /** 等待复现的题目 */
    private data class WaitingItem(
        val question: QuestionWithProgress,
        val waitUntilPosition: Int,  // 当 displayQueue 消费到这个位置时插入
    )

    // 首次出现的新题
    private val newQueue = initialQuestions.toMutableList()

    // 等待复现的题
    private val waitingItems = mutableListOf<WaitingItem>()

    // 合并后的展示队列
    private val displayQueue = mutableListOf<QueueItem>()

    // 每道题的当前连续正确次数 (0 ~ STREAK_TO_MASTER)
    private val streakMap = mutableMapOf<String, Int>()

    // 已掌握的题 ID 集合
    private val _masteredIds = mutableSetOf<String>()
    val masteredIds: Set<String> get() = _masteredIds

    // 题目总数
    val totalQuestionCount: Int = initialQuestions.size

    init {
        initialQuestions.forEach { streakMap[it.question.id] = 0 }
        rebuildDisplayQueue()
    }

    /** 当前展示队列 */
    val items: List<QueueItem> get() = displayQueue.toList()

    /** 当前展示队列是否为空（所有题已掌握） */
    val isEmpty: Boolean get() = displayQueue.isEmpty()

    /** 当前展示队列大小 */
    val size: Int get() = displayQueue.size

    /** 获取某道题的当前 streak */
    fun getStreak(questionId: String): Int = streakMap[questionId] ?: 0

    /** 获取所有 streak 的快照 */
    fun getAllStreaks(): Map<String, Int> = streakMap.toMap()

    /**
     * 处理答题结果
     *
     * @param questionId 题目 ID
     * @param correct 是否答对
     * @return true 如果该题已掌握
     */
    fun handleAnswer(questionId: String, correct: Boolean): Boolean {
        if (correct) {
            val currentStreak = (streakMap[questionId] ?: 0) + 1
            streakMap[questionId] = currentStreak

            if (currentStreak >= STREAK_TO_MASTER) {
                // 掌握！移出所有队列
                _masteredIds.add(questionId)
                newQueue.removeAll { it.question.id == questionId }
                waitingItems.removeAll { it.question.question.id == questionId }
                displayQueue.removeAll { it.question.question.id == questionId }
                return true
            } else {
                // 还没掌握，放入等待队列，等几题后复现
                val insertPosition = displayQueue.size + REPEAT_INTERVAL
                waitingItems.add(
                    WaitingItem(
                        question = findQuestionById(questionId),
                        waitUntilPosition = insertPosition,
                    )
                )
            }
        } else {
            // 答错：streak 清零，放回新题队列末尾
            streakMap[questionId] = 0
            waitingItems.removeAll { it.question.question.id == questionId }
            displayQueue.removeAll { it.question.question.id == questionId }
            newQueue.add(findQuestionById(questionId))
        }

        // 重新构建展示队列
        rebuildDisplayQueue()
        return false
    }

    /**
     * 消费当前题目（从展示队列头部移除）
     * 调用时机：用户看完解析点"下一题"时
     */
    fun consumeCurrent() {
        if (displayQueue.isNotEmpty()) {
            displayQueue.removeAt(0)
            // 将到期的等待题目插入展示队列
            insertDueWaitingItems()
        }
    }

    /** 重建展示队列（新题队列 + 到期的等待题目） */
    private fun rebuildDisplayQueue() {
        displayQueue.clear()

        // 先放入新题队列
        newQueue.forEach { q ->
            displayQueue.add(QueueItem(q, 1))
        }

        // 放入到期的等待题目
        insertDueWaitingItems()
    }

    /** 将到期的等待题目插入展示队列 */
    private fun insertDueWaitingItems() {
        val dueItems = waitingItems.filter { it.waitUntilPosition <= displayQueue.size }
        waitingItems.removeAll(dueItems)

        dueItems.forEach { item ->
            val streak = streakMap[item.question.question.id] ?: 0
            displayQueue.add(
                QueueItem(item.question, streak + 1)
            )
        }
    }

    /** 根据 ID 找到对应的 QuestionWithProgress */
    private fun findQuestionById(questionId: String): QuestionWithProgress {
        return newQueue.find { it.question.id == questionId }
            ?: waitingItems.find { it.question.question.id == questionId }?.question
            ?: throw IllegalArgumentException("Question $questionId not found in any queue")
    }
}
