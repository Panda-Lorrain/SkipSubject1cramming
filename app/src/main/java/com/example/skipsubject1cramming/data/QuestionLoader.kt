package com.example.skipsubject1cramming.data

import android.content.Context
import android.util.Log
import com.example.skipsubject1cramming.data.model.Question
import kotlinx.serialization.json.Json

object QuestionLoader {

    private var cachedQuestions: List<Question>? = null

    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): List<Question> {
        cachedQuestions?.let { return it }

        return try {
            val text = context.assets.open("questions.json")
                .bufferedReader()
                .use { it.readText() }
            val questions = json.decodeFromString<List<Question>>(text)
            cachedQuestions = questions
            questions
        } catch (e: Exception) {
            Log.e("QuestionLoader", "Failed to load questions", e)
            emptyList()  // Don't cache empty list - allow retry
        }
    }

    fun getRandomQuestions(context: Context, count: Int = 50): List<Question> {
        val all = load(context)
        return all.shuffled().take(count)
    }

    fun getByChapter(context: Context, chapterId: String): List<Question> {
        return load(context).filter { it.chapterId == chapterId }
    }
}
