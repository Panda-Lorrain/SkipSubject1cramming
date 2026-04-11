package com.example.skipsubject1cramming.data.learn

import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import kotlinx.serialization.Serializable

/** LearnQueue 完整内部状态的序列化表示 */
@Serializable
data class QueueSnapshot(
    val allQuestionIds: List<String>,
    val streakMap: Map<String, Int>,
    val masteredIds: List<String>,
    val answerCount: Int,
    val waitingMap: Map<String, Int>,
)

/**
 * 学习队列 — 追加式 Pager 模式
 *
 * 工作方式：
 * 1. 初始加载 N 道题，全部展示在 Pager 中
 * 2. 用户自由滑动浏览，答题后题目留在原位显示解析
 * 3. 答题时队列在后台追踪：
 *    - 答对 → streak+1，进入 waiting（间隔5题后复现）
 *    - 答错 → streak归零，进入 waiting（间隔2题后复现）
 *    - 连续3次答对 → 掌握，不再复现
 * 4. 到期的复习题自动追加到 Pager 末尾作为新页面
 * 5. 全部掌握 = 完成
 */
class LearnQueue(allQuestions: List<QuestionWithProgress>) {

    // 所有题目的索引，方便通过 ID 找对象
    private val questionMap: Map<String, QuestionWithProgress>

    // 每道题的连续答对次数
    private val streakMap = mutableMapOf<String, Int>()

    // 已掌握的题目 ID
    private val masteredSet = mutableSetOf<String>()

    // 已答题总数（用于间隔计算）
    private var answerCount = 0

    // 等待复现：题目ID → 何时重新出现（answerCount 达到此值时追加新页面）
    private val waiting = mutableMapOf<String, Int>()

    val totalQuestionCount: Int
    val masteredCount: Int get() = masteredSet.size

    companion object {
        const val STREAK_TO_MASTER = 3
        const val REPEAT_INTERVAL = 5
        const val WRONG_INTERVAL = 2

        /** 从快照恢复队列 */
        fun fromSnapshot(
            snapshot: QueueSnapshot,
            questionLookup: (String) -> QuestionWithProgress?,
        ): LearnQueue? {
            val allQuestions = snapshot.allQuestionIds.mapNotNull { id ->
                questionLookup(id)
            }
            if (allQuestions.size != snapshot.allQuestionIds.size) return null

            return LearnQueue(allQuestions).apply {
                answerCount = snapshot.answerCount
                streakMap.clear()
                snapshot.streakMap.forEach { (id, streak) -> streakMap[id] = streak }
                masteredSet.clear()
                masteredSet.addAll(snapshot.masteredIds)
                waiting.clear()
                waiting.putAll(snapshot.waitingMap)
            }
        }
    }

    init {
        questionMap = allQuestions.associateBy { it.question.id }
        totalQuestionCount = allQuestions.size
        allQuestions.forEach { streakMap[it.question.id] = 0 }
    }

    /** 所有题目是否已掌握 */
    val isComplete: Boolean
        get() = masteredSet.size == totalQuestionCount

    /** 获取某题的连续答对次数 */
    fun getStreak(questionId: String): Int = streakMap[questionId] ?: 0

    /** 获取所有 streak */
    fun getAllStreaks(): Map<String, Int> = streakMap.toMap()

    /** 调试信息 */
    fun getDebugInfo(): String {
        val shortId: (String) -> String = { it.takeLast(4) }
        val streakStr = streakMap.entries
            .filter { it.value > 0 }
            .joinToString(", ") { "${shortId(it.key)}:${it.value}" }
        val masteredStr = masteredSet.joinToString(", ") { shortId(it) }
        val waitingStr = waiting.entries.joinToString(", ") { "${shortId(it.key)}@${it.value}" }
        return buildString {
            appendLine("Answered: $answerCount  Mastered: ${masteredSet.size}/$totalQuestionCount")
            appendLine("Waiting(${waiting.size}): {$waitingStr}")
            append("Streak: {$streakStr}  Mastered: [$masteredStr]")
        }
    }

    /** 序列化当前队列完整状态 */
    fun toSnapshot(): QueueSnapshot {
        return QueueSnapshot(
            allQuestionIds = questionMap.keys.toList(),
            streakMap = streakMap.toMap(),
            masteredIds = masteredSet.toList(),
            answerCount = answerCount,
            waitingMap = waiting.toMap(),
        )
    }

    /**
     * 直接标记为掌握（用户点击"熟"按钮时调用）
     * 返回需要追加到 Pager 末尾的新页面列表（如果有到期的复习题）
     */
    fun markAsMastered(questionId: String): List<QuestionWithProgress> {
        if (questionId !in questionMap) return emptyList()

        answerCount++
        streakMap[questionId] = STREAK_TO_MASTER
        masteredSet.add(questionId)
        waiting.remove(questionId)

        val dueIds = waiting.entries
            .filter { it.value <= answerCount }
            .map { it.key }
        val newPages = mutableListOf<QuestionWithProgress>()
        dueIds.forEach { id ->
            waiting.remove(id)
            newPages.add(questionMap[id]!!)
        }
        return newPages
    }

    /**
     * 处理答题结果，返回需要追加到 Pager 末尾的新页面列表。
     * - 答对：streak+1，间隔 REPEAT_INTERVAL 题后复现
     * - 答错：streak归零，间隔 WRONG_INTERVAL 题后复现
     * - 连续 STREAK_TO_MASTER 次答对：掌握，不再复现
     */
    fun handleAnswer(questionId: String, correct: Boolean): List<QuestionWithProgress> {
        if (questionId !in questionMap) return emptyList()

        answerCount++

        if (correct) {
            streakMap[questionId] = (streakMap[questionId] ?: 0) + 1
            if (streakMap[questionId]!! >= STREAK_TO_MASTER) {
                masteredSet.add(questionId)
            } else {
                waiting[questionId] = answerCount + REPEAT_INTERVAL
            }
        } else {
            streakMap[questionId] = 0
            waiting[questionId] = answerCount + WRONG_INTERVAL
        }

        // 收集到期的复习题
        val dueIds = waiting.entries
            .filter { it.value <= answerCount }
            .map { it.key }
        val newPages = mutableListOf<QuestionWithProgress>()
        dueIds.forEach { id ->
            waiting.remove(id)
            newPages.add(questionMap[id]!!)
        }
        return newPages
    }
}
