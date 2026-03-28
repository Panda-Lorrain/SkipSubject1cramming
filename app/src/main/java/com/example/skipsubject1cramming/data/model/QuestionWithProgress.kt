package com.example.skipsubject1cramming.data.model

data class QuestionWithProgress(
    val question: Question,
    val progress: QuestionProgress = QuestionProgress(questionId = question.id),
)
