package com.example.skipsubject1cramming.data.model

import kotlinx.serialization.Serializable

@Serializable
data class DailyRecord(
    val date: String,                 // "2026-03-29"
    val newLearned: Int = 0,
    val reviewed: Int = 0,
    val correctCount: Int = 0,
    val totalAnswered: Int = 0,
    val streakDays: Int = 1,
)
