package com.example.skipsubject1cramming.data

import android.content.Context
import com.example.skipsubject1cramming.data.local.ProgressStore
import com.example.skipsubject1cramming.data.model.DailyRecord
import com.example.skipsubject1cramming.data.model.ExamResult
import com.example.skipsubject1cramming.data.model.QuestionProgress
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import com.example.skipsubject1cramming.data.spaced.ReviewScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

data class ProgressStats(
    val totalQuestions: Int,
    val learnedCount: Int,
    val masteredCount: Int,
    val reviewDueCount: Int,
)

class QuestionRepository(
    private val context: Context,
    private val questionLoader: QuestionLoader,
    private val progressStore: ProgressStore,
) {

    val allQuestions by lazy { questionLoader.load(context) }

    // ---- 获取带进度的题目 ----

    fun getAllWithProgress(): Flow<List<QuestionWithProgress>> {
        return progressStore.progressMap.map { progressMap ->
            allQuestions.map { q ->
                QuestionWithProgress(q, progressMap[q.id] ?: QuestionProgress(q.id))
            }
        }
    }

    // ---- 学习模块：获取未学题目 ----

    suspend fun getNewQuestions(count: Int = 20): List<QuestionWithProgress> {
        val progressMap = progressStore.progressMap.first()
        val newQuestions = allQuestions
            .filter { progressMap[it.id] == null || progressMap[it.id]!!.mastery == 0 }
            .sortedWith(compareBy({ it.chapterId }, { it.difficulty }))
            .take(count)
        return newQuestions.map { q ->
            QuestionWithProgress(q, progressMap[q.id] ?: QuestionProgress(q.id))
        }
    }

    // ---- 复习模块：获取待复习题目 ----

    suspend fun getReviewQuestions(count: Int = 25): List<QuestionWithProgress> {
        val progressMap = progressStore.progressMap.first()
        val now = System.currentTimeMillis()
        val reviewQuestions = allQuestions
            .map { q -> QuestionWithProgress(q, progressMap[q.id] ?: QuestionProgress(q.id)) }
            .filter { qwp ->
                val m = qwp.progress.mastery
                m in 1..2 && qwp.progress.nextReviewAt <= now
            }
            .sortedWith(compareBy({ it.progress.nextReviewAt }, { -it.question.difficulty }))
            .take(count)
        return reviewQuestions
    }

    // ---- 记录答题结果 ----

    suspend fun recordAnswer(questionId: String, remembered: Boolean) {
        val progressMap = progressStore.progressMap.first()
        val current = progressMap[questionId] ?: QuestionProgress(questionId)
        val updated = ReviewScheduler.scheduleReview(current, remembered)
        progressStore.updateProgress(questionId) { updated }

        // 更新每日记录
        progressStore.updateTodayRecord { existing ->
            val prev = existing ?: DailyRecord(date = progressStore.getTodayKey())
            if (remembered) {
                prev.copy(
                    correctCount = prev.correctCount + 1,
                    totalAnswered = prev.totalAnswered + 1,
                )
            } else {
                prev.copy(
                    totalAnswered = prev.totalAnswered + 1,
                )
            }
        }
    }

    /** 学习新题时记录 */
    suspend fun recordNewLearned() {
        progressStore.updateTodayRecord { existing ->
            val prev = existing ?: DailyRecord(date = progressStore.getTodayKey())
            prev.copy(newLearned = prev.newLearned + 1)
        }
    }

    /** 复习时记录 */
    suspend fun recordReviewed() {
        progressStore.updateTodayRecord { existing ->
            val prev = existing ?: DailyRecord(date = progressStore.getTodayKey())
            prev.copy(reviewed = prev.reviewed + 1)
        }
    }

    // ---- 收藏 ----

    suspend fun toggleFavorite(questionId: String) {
        val progressMap = progressStore.progressMap.first()
        val current = progressMap[questionId] ?: QuestionProgress(questionId)
        progressStore.updateFavorite(questionId, !current.isFavorite)
    }

    fun getFavorites(): Flow<List<QuestionWithProgress>> {
        return progressStore.progressMap.map { progressMap ->
            allQuestions
                .filter { progressMap[it.id]?.isFavorite == true }
                .map { q -> QuestionWithProgress(q, progressMap[q.id]!!) }
        }
    }

    // ---- 统计 ----

    fun getTodayRecord(): Flow<DailyRecord?> {
        val today = progressStore.getTodayKey()
        return progressStore.dailyRecords.map { it[today] }
    }

    fun getProgressStats(): Flow<ProgressStats> {
        return progressStore.progressMap.map { progressMap ->
            val learned = progressMap.values.count { it.mastery > 0 }
            val mastered = progressMap.values.count { it.mastery == 3 }
            val reviewDue = allQuestions.count { q ->
                val p = progressMap[q.id] ?: return@count false
                p.mastery in 1..2 && p.nextReviewAt <= System.currentTimeMillis()
            }
            ProgressStats(
                totalQuestions = allQuestions.size,
                learnedCount = learned,
                masteredCount = mastered,
                reviewDueCount = reviewDue,
            )
        }
    }

    // ---- 最近考试分数 ----

    val examResults: Flow<List<ExamResult>> = progressStore.examResults

    suspend fun getLatestExamScore(): Int? {
        val results = progressStore.examResults.first()
        return results.lastOrNull()?.score
    }

    suspend fun addExamResult(result: ExamResult) {
        progressStore.addExamResult(result)
    }
}
