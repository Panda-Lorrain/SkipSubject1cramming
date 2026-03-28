package com.example.skipsubject1cramming

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.skipsubject1cramming.ui.screen.AppNavigation
import com.example.skipsubject1cramming.ui.theme.SkipSubject1CrammingTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SkipSubject1CrammingTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.ui.graphics.Color(0xFF0F172A)
                ) {
                    AppNavigation()
                }
            }
        }
    }
}
