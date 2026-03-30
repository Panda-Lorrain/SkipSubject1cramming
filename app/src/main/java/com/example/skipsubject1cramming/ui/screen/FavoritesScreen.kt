package com.example.skipsubject1cramming.ui.screen

import android.app.Application
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import com.example.skipsubject1cramming.ui.viewmodel.AnswerRecord
import com.example.skipsubject1cramming.ui.viewmodel.LearnTab
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    viewModel: FavoritesViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { state.questions.size })

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.questions.isEmpty()) "收藏练习"
                        else "${pagerState.currentPage + 1} / ${state.questions.size}"
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // 当前题的收藏按钮
                    val currentId = state.questions.getOrNull(pagerState.currentPage)?.question?.id
                    val isFav = currentId != null && currentId in state.favoriteIds
                    if (currentId != null) {
                        IconButton(onClick = { viewModel.toggleFavorite(currentId) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFav) "取消收藏" else "收藏",
                                tint = if (isFav) Color(0xFFEF4444) else Color.White,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
            )
        },
        containerColor = Color(0xFF0F172A),
    ) { paddingValues ->
        if (state.isLoading) {
            Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Color(0xFF1A73E8))
            }
        } else if (state.questions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier
                            .padding(bottom = 12.dp)
                            .size(48.dp),
                    )
                    Text("暂无收藏题目", color = Color.White, fontSize = 16.sp)
                    Text(
                        "学习时点击右上角 ❤️ 即可收藏",
                        color = Color(0xFF64748B),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        } else {
            // 进度条
            LinearProgressIndicator(
                progress = (pagerState.currentPage + 1).toFloat() / state.questions.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                color = Color(0xFFEF4444),
                trackColor = Color(0xFF1E293B),
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize().padding(paddingValues),
            ) { page ->
                val qwp = state.questions[page]
                // 用 BROWSE 模式展示，不答题但显示完整题目和解析
                QuestionContent(
                    questionWithProgress = qwp,
                    answerRecord = null,
                    currentTab = LearnTab.BROWSE,
                    isLastQuestion = page == state.questions.size - 1,
                    onSelectOption = {},
                    onRevealAnswer = {},
                    onGoToNext = {
                        if (pagerState.currentPage < state.questions.size - 1) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                )
            }
        }
    }
}

class FavoritesViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = (app as App).repository

    data class State(
        val questions: List<QuestionWithProgress> = emptyList(),
        val isLoading: Boolean = true,
        val favoriteIds: Set<String> = emptySet(),
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state

    init {
        loadFavorites()
    }

    private fun loadFavorites() {
        viewModelScope.launch {
            val favorites = repository.getFavorites().first()
            val progressMap = repository.progressStore.progressMap.first()
            val favIds = progressMap.filter { it.value.isFavorite }.keys
            _state.value = _state.value.copy(
                questions = favorites,
                isLoading = false,
                favoriteIds = favIds,
            )
        }
    }

    fun toggleFavorite(questionId: String) {
        val current = _state.value
        val isCurrentlyFavorite = questionId in current.favoriteIds
        val newFavorites = if (isCurrentlyFavorite) {
            current.favoriteIds - questionId
        } else {
            current.favoriteIds + questionId
        }
        _state.value = current.copy(favoriteIds = newFavorites)

        viewModelScope.launch {
            repository.toggleFavorite(questionId)
            val favorites = repository.getFavorites().first()
            _state.value = _state.value.copy(questions = favorites)
        }
    }
}
