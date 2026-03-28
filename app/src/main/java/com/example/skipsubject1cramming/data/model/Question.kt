package com.example.skipsubject1cramming.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Question(
    val id: String = "",
    val question: String = "",
    val itemsTitleArray: List<String> = emptyList(),
    val itemsDescArray: List<String> = emptyList(),
    val answer: String = "",
    val answerSkill: String = "",
    val answerSkillExplain: String = "",
    val remark: String = "",
    val type: Int = 1,       // 1=单选, 2=多选, 3=判断
    val subject: Int = 1,
    val chapterId: String = "",
    val difficulty: Int = 1,
    val errorRate: String = "",
    val url: String = "",
    val score: Int = 1,
)

/**
 * 判断题还是选择题
 */
val Question.isJudgment: Boolean get() = type == 3

val Question.displayType: String get() = when (type) {
    3 -> "判断题"
    2 -> "多选题"
    else -> "单选题"
}
