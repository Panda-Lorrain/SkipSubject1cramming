package com.example.skipsubject1cramming.data.learn

import com.example.skipsubject1cramming.data.model.QuestionWithProgress

/**
 * 学习队列 — 小窗口渐进模式
 *
 * 工作方式：
 * 1. 初始从题库取5道新题放入展示队列
 * 2. 在这5道题内循环：
 *    - 答对（未掌握）→ 移出队列，加入等待列表，间隔3题后重新出现
 *    - 答错 → 移到队列末尾，继续出现
 *    - 连续3次答对 → 掌握，从题库补1道新题
 * 3. 全部掌握 = 完成
 */
class LearnQueue(allQuestions: List<QuestionWithProgress>) {

    companion object {
        const val STREAK_TO_MASTER = 3
        const val REPEAT_INTERVAL = 3
        const val WINDOW_SIZE = 5
    }

    data class QueueItem(
        val question: QuestionWithProgress,
        val appearance: Int,  // 第几次出现 (1, 2, 3)
    )

    // 所有题目的索引，方便通过 ID 找对象
    private val questionMap: Map<String, QuestionWithProgress>

    // 题库：尚未进入窗口的题目 ID
    private val pool = ArrayDeque<String>()

    // 展示队列：即将出现的题目
    private val queue = ArrayDeque<QueueItem>()

    // 等待复现：题目ID → 何时重新出现（consumed 达到此值时插入）
    private val waiting = mutableMapOf<String, Int>()

    // 每道题的连续答对次数
    private val streakMap = mutableMapOf<String, Int>()

    // 已掌握的题目 ID
    private val masteredSet = mutableSetOf<String>()

    // 已消费的总题数（用于间隔计算）
    private var consumed = 0

    val totalQuestionCount: Int
    val masteredCount: Int get() = masteredSet.size

    init {
        questionMap = allQuestions.associateBy { it.question.id }
        totalQuestionCount = allQuestions.size
        allQuestions.forEach { streakMap[it.question.id] = 0 }
        pool.addAll(allQuestions.map { it.question.id })
        fillQueue()
    }

    /** 当前展示队列是否全部完成 */
    val isEmpty: Boolean
        get() = queue.isEmpty() && waiting.isEmpty() && pool.isEmpty()

    /** 获取当前展示队列的快照 */
    fun items(): List<QueueItem> = queue.toList()

    /** 获取某题的连续答对次数 */
    fun getStreak(questionId: String): Int = streakMap[questionId] ?: 0

    /** 获取所有 streak */
    fun getAllStreaks(): Map<String, Int> = streakMap.toMap()

    /** 已掌握的题目 ID 集合 */
    fun getMasteredIds(): Set<String> = masteredSet.toSet()

    /**
     * 从题库补充题目到展示队列，维持窗口大小
     */
    private fun fillQueue() {
        val activeSize = queue.size + waiting.size
        val needed = (WINDOW_SIZE - activeSize).coerceAtLeast(0)
        repeat(needed) {
            if (pool.isNotEmpty()) {
                val id = pool.removeFirst()
                queue.addLast(QueueItem(questionMap[id]!!, 1))
            }
        }
    }

    /**
     * 处理答题结果（在用户选择答案时调用）
     *
     * @return true 如果该题刚被掌握
     */
    fun handleAnswer(questionId: String, correct: Boolean): Boolean {
        if (questionId !in questionMap) return false

        if (correct) {
            streakMap[questionId] = (streakMap[questionId] ?: 0) + 1
            if (streakMap[questionId]!! >= STREAK_TO_MASTER) {
                masteredSet.add(questionId)
            } else {
                // 放入等待，间隔 REPEAT_INTERVAL 题后复现
                waiting[questionId] = consumed + REPEAT_INTERVAL
            }
        } else {
            streakMap[questionId] = 0
        }

        // 从展示队列移除该题
        queue.removeIf { it.question.question.id == questionId }

        if (!correct) {
            // 答错：放回队列末尾
            queue.addLast(QueueItem(questionMap[questionId]!!, 1))
        } else if (streakMap[questionId]!! >= STREAK_TO_MASTER) {
            // 刚掌握：从题库补一道新题
            fillQueue()
        }
        // 答对但未掌握：题目在 waiting 里，不需要放回 queue

        return streakMap[questionId]!! >= STREAK_TO_MASTER
    }

    /**
     * 消费当前题目（在用户点"下一题"时调用）
     */
    fun consumeCurrent() {
        if (queue.isNotEmpty()) {
            queue.removeFirst()
            consumed++
            // 检查等待列表中是否有到期的题目
            val dueIds = waiting.entries
                .filter { it.value <= consumed }
                .map { it.key }
            dueIds.forEach { id ->
                waiting.remove(id)
                val s = streakMap[id] ?: 0
                queue.addLast(QueueItem(questionMap[id]!!, s + 1))
            }
        }
    }
}
