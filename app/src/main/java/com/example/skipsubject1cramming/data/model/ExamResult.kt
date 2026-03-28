package com.example.skipsubject1cramming.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ExamResult(
    val date: String,
    val score: Int,
    val totalQuestions: Int = 100,
    val timeUsed: Int,               // 秒
    val passed: Boolean,             // score >= 90
)
