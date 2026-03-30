package com.example.skipsubject1cramming.data.spaced

import com.example.skipsubject1cramming.data.model.QuestionProgress

object ReviewScheduler {

    /**
     * 简化 SM-2 间隔重复算法
     *
     * 答错（"没记住"）：mastery 减 1（最低为 0），10 分钟后再次复习
     * 答对（"记住了"）：mastery 加 1（最高为 3），按等级间隔复习
     */
    fun scheduleReview(
        current: QuestionProgress,
        remembered: Boolean,
    ): QuestionProgress {
        val now = System.currentTimeMillis()

        return if (remembered) {
            val newMastery = (current.mastery + 1).coerceAtMost(3)
            val interval = when (newMastery) {
                0 -> 5 * 60 * 1000L              // 5 分钟
                1 -> 30 * 60 * 1000L             // 30 分钟
                2 -> 24 * 60 * 60 * 1000L        // 1 天
                3 -> 7 * 24 * 60 * 60 * 1000L    // 7 天
                else -> 24 * 60 * 60 * 1000L
            }
            current.copy(
                mastery = newMastery,
                lastReviewAt = now,
                nextReviewAt = now + interval,
                correctCount = current.correctCount + 1,
            )
        } else {
            // 答错：mastery 回退到 0，5 分钟后再复习
            current.copy(
                mastery = 0,
                currentStreak = 0,
                lastReviewAt = now,
                nextReviewAt = now + 5 * 60 * 1000L,
                wrongCount = current.wrongCount + 1,
            )
        }
    }

    /** 判断是否需要复习：mastery 在 0-2 且 nextReviewAt 已过期 */
    fun needsReview(progress: QuestionProgress): Boolean {
        return progress.mastery < 3 && progress.nextReviewAt <= System.currentTimeMillis()
    }
}
