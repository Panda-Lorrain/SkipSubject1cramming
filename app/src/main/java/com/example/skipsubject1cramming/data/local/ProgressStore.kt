package com.example.skipsubject1cramming.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.skipsubject1cramming.data.model.DailyRecord
import com.example.skipsubject1cramming.data.model.ExamResult
import com.example.skipsubject1cramming.data.model.QuestionProgress
import com.example.skipsubject1cramming.ui.viewmodel.LearnSessionSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.progressDataStore: DataStore<Preferences> by preferencesDataStore(name = "progress_store")

class ProgressStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val mutex = Mutex()

    private val progressKey = stringPreferencesKey("question_progress_json")
    private val dailyRecordsKey = stringPreferencesKey("daily_records_json")
    private val examResultsKey = stringPreferencesKey("exam_results_json")
    private val learnSessionKey = stringPreferencesKey("learn_session_json")
    private val reviewSessionKey = stringPreferencesKey("review_session_json")

    // ---- Progress ----

    val progressMap: Flow<Map<String, QuestionProgress>> = context.progressDataStore.data
        .map { prefs ->
            val raw = prefs[progressKey] ?: return@map emptyMap()
            json.decodeFromString<Map<String, QuestionProgress>>(raw)
        }

    suspend fun updateProgress(questionId: String, update: (QuestionProgress?) -> QuestionProgress) {
        mutex.withLock {
            context.progressDataStore.edit { prefs ->
                val current = prefs[progressKey]?.let {
                    json.decodeFromString<MutableMap<String, QuestionProgress>>(it)
                } ?: mutableMapOf()

                val existing = current[questionId]
                current[questionId] = update(existing)
                prefs[progressKey] = json.encodeToString(current)
            }
        }
    }

    suspend fun updateFavorite(questionId: String, isFavorite: Boolean) {
        updateProgress(questionId) { existing ->
            (existing ?: QuestionProgress(questionId = questionId)).copy(isFavorite = isFavorite)
        }
    }

    // ---- Daily Records ----

    val dailyRecords: Flow<Map<String, DailyRecord>> = context.progressDataStore.data
        .map { prefs ->
            val raw = prefs[dailyRecordsKey] ?: return@map emptyMap()
            json.decodeFromString<Map<String, DailyRecord>>(raw)
        }

    suspend fun updateTodayRecord(update: (DailyRecord?) -> DailyRecord) {
        val todayKey = getTodayKey()
        mutex.withLock {
            context.progressDataStore.edit { prefs ->
                val current = prefs[dailyRecordsKey]?.let {
                    json.decodeFromString<MutableMap<String, DailyRecord>>(it)
                } ?: mutableMapOf()

                current[todayKey] = update(current[todayKey])
                prefs[dailyRecordsKey] = json.encodeToString(current)
            }
        }
    }

    fun getTodayKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    // ---- Exam Results ----

    val examResults: Flow<List<ExamResult>> = context.progressDataStore.data
        .map { prefs ->
            val raw = prefs[examResultsKey] ?: return@map emptyList()
            json.decodeFromString<List<ExamResult>>(raw)
        }

    suspend fun addExamResult(result: ExamResult) {
        mutex.withLock {
            context.progressDataStore.edit { prefs ->
                val current = prefs[examResultsKey]?.let {
                    json.decodeFromString<MutableList<ExamResult>>(it)
                } ?: mutableListOf()

                current.add(result)
                prefs[examResultsKey] = json.encodeToString(current)
            }
        }
    }

    // ---- Learn/Review Session Snapshot ----

    suspend fun saveSessionSnapshot(tab: String, snapshot: LearnSessionSnapshot) {
        val key = if (tab == "REVIEW") reviewSessionKey else learnSessionKey
        mutex.withLock {
            context.progressDataStore.edit { prefs ->
                prefs[key] = json.encodeToString(snapshot)
            }
        }
    }

    suspend fun loadSessionSnapshot(tab: String): LearnSessionSnapshot? {
        val key = if (tab == "REVIEW") reviewSessionKey else learnSessionKey
        val raw = context.progressDataStore.data.first()
        val jsonStr = raw[key] ?: return null
        return json.decodeFromString<LearnSessionSnapshot>(jsonStr)
    }

    suspend fun clearSessionSnapshot(tab: String) {
        val key = if (tab == "REVIEW") reviewSessionKey else learnSessionKey
        mutex.withLock {
            context.progressDataStore.edit { prefs ->
                prefs.remove(key)
            }
        }
    }
}
