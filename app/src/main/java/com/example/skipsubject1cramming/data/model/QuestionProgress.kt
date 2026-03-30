package com.example.skipsubject1cramming.data.model

import kotlinx.serialization.Serializable

@Serializable
data class QuestionProgress(
    val questionId: String,
    val mastery: Int = 0,             // 0=未学 1=模糊 2=基本掌握 3=熟练
    val lastReviewAt: Long = 0L,
    val nextReviewAt: Long = 0L,
    val correctCount: Int = 0,
    val wrongCount: Int = 0,
    val isFavorite: Boolean = false,
    val currentStreak: Int = 0,        // 当前连续正确次数（Learn 模式用）
)
