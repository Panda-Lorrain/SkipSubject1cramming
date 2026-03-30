package com.example.skipsubject1cramming

import android.app.Application
import com.example.skipsubject1cramming.data.QuestionLoader
import com.example.skipsubject1cramming.data.QuestionRepository
import com.example.skipsubject1cramming.data.local.ProgressStore

class App : Application() {
    val progressStore by lazy { ProgressStore(this) }
    val repository by lazy {
        QuestionRepository(
            context = this,
            questionLoader = QuestionLoader,
            progressStore = progressStore,
        )
    }
}
