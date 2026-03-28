package com.example.skipsubject1cramming.data

import android.content.Context
import com.example.skipsubject1cramming.data.model.Question
import kotlinx.serialization.json.Json

object QuestionLoader {

    private var cachedQuestions: List<Question>? = null

    fun load(context: Context): List<Question> {
        cachedQuestions?.let { return it }

        val json = try {
            context.assets.open("questions.json")
                .bufferedReader()
                .use { it.readText() }
        } catch (e: Exception) {
            null
        }

        val questions = if (json != null) {
            Json { ignoreUnknownKeys = true }
                .decodeFromString<List<Question>>(json)
        } else {
            emptyList()
        }

        cachedQuestions = questions
        return questions
    }

    fun getRandomQuestions(context: Context, count: Int = 50): List<Question> {
        val all = load(context)
        return all.shuffled().take(count)
    }

    fun getByChapter(context: Context, chapterId: String): List<Question> {
        return load(context).filter { it.chapterId == chapterId }
    }
}
