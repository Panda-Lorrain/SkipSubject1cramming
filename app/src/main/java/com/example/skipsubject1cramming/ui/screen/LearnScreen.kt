package com.example.skipsubject1cramming.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import com.example.skipsubject1cramming.data.learn.LearnQueue
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import com.example.skipsubject1cramming.data.model.displayType
import com.example.skipsubject1cramming.data.model.isJudgment
import com.example.skipsubject1cramming.ui.viewmodel.AnswerRecord
import com.example.skipsubject1cramming.ui.viewmodel.LearnTab
import com.example.skipsubject1cramming.ui.viewmodel.LearnState
import com.example.skipsubject1cramming.ui.viewmodel.LearnViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LearnScreen(
    initialTab: LearnTab = LearnTab.LEARN,
    onBack: () -> Unit,
    viewModel: LearnViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.switchTab(initialTab)
    }

    val title = when (state.currentTab) {
        LearnTab.LEARN -> if (state.isLearnMode) "学习" else "学习"
        LearnTab.REVIEW -> "复习"
        LearnTab.BROWSE -> "浏览"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title)
                        if (state.isLearnMode && state.masteredInSession > 0) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = Color(0xFF22C55E).copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text(
                                    text = "✓ ${state.masteredInSession}/${state.totalInSession}",
                                    color = Color(0xFF22C55E),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    val currentQuestionId = state.questions.getOrNull(state.currentIndex)?.question?.id
                    val isFavorite = currentQuestionId != null && currentQuestionId in state.favoriteIds
                    IconButton(onClick = { viewModel.toggleFavorite() }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "取消收藏" else "收藏",
                            tint = if (isFavorite) Color(0xFFEF4444) else Color.White,
                        )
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF1A73E8))
                }
            } else if (state.questions.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        when (state.currentTab) {
                            LearnTab.LEARN -> "所有题目已学完！🎉"
                            LearnTab.REVIEW -> "暂无待复习题目"
                            LearnTab.BROWSE -> "题库为空"
                        },
                        color = Color.White,
                        fontSize = 18.sp,
                    )
                }
            } else if (state.isLearnMode) {
                // ===== Learn 队列模式（不背单词式） =====
                LearnQueueContent(
                    state = state,
                    onSelectOption = { viewModel.selectOption(it) },
                    onRevealAnswer = { viewModel.revealAnswer() },
                    onGoToNext = { viewModel.goToNext() },
                    onGoToQuestion = { viewModel.goToQuestion(it) },
                    onMarkAsFamiliar = { viewModel.markAsFamiliar() },
                )
            } else {
                // ===== 非 Learn 队列模式（Review / Browse / 旧 Learn） =====
                LegacyContent(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }

    // 完成弹窗
    if (state.isSessionComplete) {
        SessionCompleteDialog(
            remembered = state.remembered,
            notRemembered = state.notRemembered,
            total = if (state.isLearnMode) state.totalInSession else state.questions.size,
            mastered = if (state.isLearnMode) state.masteredInSession else null,
            onDismiss = {
                viewModel.dismissSessionComplete()
                onBack()
            },
        )
    }
}

// ==================== Learn 队列模式内容 ====================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LearnQueueContent(
    state: LearnState,
    onSelectOption: (Int) -> Unit,
    onRevealAnswer: () -> Unit,
    onGoToNext: () -> Unit,
    onGoToQuestion: (Int) -> Unit,
    onMarkAsFamiliar: () -> Unit,
) {
    // 计算可滑动范围：所有已答题目 + 当前工作位置
    val maxAnsweredIndex = state.answeredMap.keys.maxOrNull() ?: -1
    val pagerPageCount = (maxOf(state.workingIndex, maxAnsweredIndex + 1) + 1)
        .coerceAtMost(state.questions.size)
        .coerceAtLeast(1)

    val pagerState = rememberPagerState(
        initialPage = state.currentIndex.coerceAtMost(pagerPageCount - 1),
        pageCount = { pagerPageCount },
    )

    // 双向同步：Pager 页面变化 -> ViewModel
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != state.currentIndex) {
            onGoToQuestion(pagerState.currentPage)
        }
    }

    // 双向同步：ViewModel index 变化 -> Pager
    LaunchedEffect(state.currentIndex) {
        if (pagerState.currentPage != state.currentIndex
            && state.currentIndex < pagerState.pageCount
        ) {
            pagerState.animateScrollToPage(state.currentIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // === 固定顶部：进度条 ===
        val progress = if (state.totalInSession > 0) {
            state.masteredInSession.toFloat() / state.totalInSession
        } else 0f
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            color = Color(0xFF22C55E),
            trackColor = Color(0xFF1E293B),
        )

        // === HorizontalPager：每页一题 ===
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = true,
        ) { page ->
            LearnQueuePageContent(
                page = page,
                state = state,
                onSelectOption = onSelectOption,
            )
        }

        // === 固定底部：按钮 ===
        val isAnswered = state.answeredMap.containsKey(state.currentIndex)
        if (!isAnswered) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onMarkAsFamiliar,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("熟", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onRevealAnswer,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("显示答案", color = Color(0xFF94A3B8), fontSize = 14.sp)
                }
            }
        } else {
            Button(
                onClick = onGoToNext,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("下一题", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

// ==================== Learn 队列模式单页内容 ====================

@Composable
private fun LearnQueuePageContent(
    page: Int,
    state: LearnState,
    onSelectOption: (Int) -> Unit,
) {
    val currentQ = state.questions.getOrNull(page) ?: return
    val question = currentQ.question
    val answerRecord = state.answeredMap[page]
    val isAnswered = answerRecord != null
    val selectedOptionIndex = answerRecord?.selectedOptionIndex
    val isCorrect = answerRecord?.isCorrect
    val isMastered = question.id in (state.currentStreakMap.keys
        .filter { state.currentStreakMap[it] ?: 0 >= LearnQueue.STREAK_TO_MASTER })

    val isCurrentWorkingPage = page == state.currentIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // 题号 + 出现次数
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${state.masteredInSession}/${state.totalInSession} 题",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
            )
            if (isCurrentWorkingPage && state.appearanceCount > 1) {
                Surface(
                    color = Color(0xFF1A73E8).copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text(
                        text = "第 ${state.appearanceCount}/${LearnQueue.STREAK_TO_MASTER} 次出现",
                        color = Color(0xFF60A5FA),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 题目类型标签 + 难度
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = when (question.type) {
                    1 -> Color(0xFF1A73E8)
                    2 -> Color(0xFFFF6D00)
                    else -> Color(0xFF8B5CF6)
                },
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = question.displayType,
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            repeat(question.difficulty.coerceIn(1, 5)) {
                Text("★", color = Color(0xFFFBBF24), fontSize = 14.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        // 题目文本
        Text(
            text = question.question,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(12.dp))

        // 题目图片
        if (question.url.isNotBlank()) {
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                AsyncImage(
                    model = question.url,
                    contentDescription = "题目图片",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // 选项
        if (!question.isJudgment || question.itemsDescArray.isNotEmpty()) {
            question.itemsTitleArray.forEachIndexed { index, title ->
                val desc = question.itemsDescArray.getOrNull(index) ?: ""
                val isSelected = selectedOptionIndex == index
                val isCorrectAnswer = title.equals(question.answer, ignoreCase = true)

                val bgColor by animateColorAsState(
                    when {
                        isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E).copy(alpha = 0.2f)
                        isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444).copy(alpha = 0.2f)
                        isAnswered && isCorrectAnswer -> Color(0xFF22C55E).copy(alpha = 0.15f)
                        else -> Color(0xFF1E293B)
                    },
                    label = "optionBg",
                )
                val borderColor by animateColorAsState(
                    when {
                        isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E)
                        isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444)
                        isAnswered && isCorrectAnswer -> Color(0xFF22C55E)
                        else -> Color.Transparent
                    },
                    label = "optionBorder",
                )
                val titleColor = when {
                    isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E)
                    isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444)
                    isAnswered && isCorrectAnswer -> Color(0xFF22C55E)
                    else -> Color(0xFF94A3B8)
                }
                val descColor = when {
                    isAnswered && isSelected && isCorrect == true -> Color.White
                    isAnswered && isSelected && isCorrect == false -> Color(0xFFFCA5A5)
                    isAnswered && isCorrectAnswer -> Color.White
                    else -> Color(0xFFCBD5E1)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable(enabled = !isAnswered) { onSelectOption(index) },
                    color = bgColor,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (desc.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = desc,
                                color = descColor,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }

        // 连击进度条（仅当前工作题显示）
        if (isCurrentWorkingPage) {
            Spacer(Modifier.height(12.dp))
            StreakProgressBar(
                currentStreak = state.streakForCurrent,
                maxStreak = LearnQueue.STREAK_TO_MASTER,
                isMastered = isMastered,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        // 答案解析区域
        if (isAnswered) {
            Spacer(Modifier.height(12.dp))

            // 对错反馈
            if (selectedOptionIndex != null) {
                Surface(
                    color = if (isCorrect == true) Color(0xFF22C55E).copy(alpha = 0.1f)
                           else Color(0xFFEF4444).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = if (isCorrect == true) "✅ 回答正确" else "❌ 回答错误",
                        color = if (isCorrect == true) Color(0xFF22C55E) else Color(0xFFEF4444),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            // 正确答案
            Surface(
                color = Color(0xFF22C55E).copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    text = "正确答案：${question.answer}",
                    color = Color(0xFF22C55E),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            // 解析区域（上滑展开）
            SwipeUpExplanation(
                answerSkill = question.answerSkill,
                answerSkillExplain = question.answerSkillExplain,
            )
        }

        Spacer(Modifier.height(16.dp))
        // 为底部按钮留出空间
        Spacer(Modifier.height(56.dp))
    }
}

// ==================== 3 段进度条组件 ====================

@Composable
private fun StreakProgressBar(
    currentStreak: Int,
    maxStreak: Int,
    isMastered: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        for (i in 1..maxStreak) {
            val isFilled = i <= currentStreak || isMastered
            val color = when {
                isMastered -> Color(0xFFFBBF24)   // 金色 = 已掌握
                isFilled -> Color(0xFF22C55E)      // 绿色 = 本次答对
                else -> Color(0xFF334155)          // 灰色 = 未达成
            }

            Box(
                modifier = Modifier
                    .width(60.dp)
                    .height(8.dp)
                    .background(color, RoundedCornerShape(4.dp)),
            )
            if (i < maxStreak) {
                Spacer(Modifier.width(6.dp))
            }
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = if (isMastered) "✨ 已掌握"
                   else "${currentStreak}/${maxStreak}",
            color = if (isMastered) Color(0xFFFBBF24) else Color(0xFF94A3B8),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// ==================== 非 Learn 队列模式内容（Review/Browse） ====================

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LegacyContent(
    state: LearnState,
    viewModel: LearnViewModel,
) {
    val isBrowseMode = state.currentTab == LearnTab.BROWSE

    // 进度条
    LinearProgressIndicator(
        progress = (state.currentIndex + 1).toFloat() / state.questions.size,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        color = Color(0xFF1A73E8),
        trackColor = Color(0xFF1E293B),
    )

    Text(
        text = "${state.currentIndex + 1} / ${state.questions.size}",
        color = Color(0xFF94A3B8),
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        textAlign = TextAlign.End,
    )

    val pagerState = rememberPagerState(
        initialPage = state.currentIndex,
        pageCount = { state.questions.size },
    )

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != state.currentIndex) {
            viewModel.goToQuestion(pagerState.currentPage)
        }
    }

    LaunchedEffect(state.currentIndex) {
        if (pagerState.currentPage != state.currentIndex) {
            pagerState.animateScrollToPage(state.currentIndex)
        }
    }

    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = true,
    ) { page ->
        val answerRecord = state.answeredMap[page]
        val currentQ = state.questions[page]
        val isLastQuestion = page == state.questions.size - 1
        QuestionContent(
            questionWithProgress = currentQ,
            answerRecord = answerRecord,
            currentTab = state.currentTab,
            isLastQuestion = isLastQuestion,
            onSelectOption = { viewModel.selectOption(it) },
            onRevealAnswer = { viewModel.revealAnswer() },
            onGoToNext = { viewModel.goToNext() },
        )
    }
}

// ==================== 复用的题目内容组件 ====================

@Composable
internal fun QuestionContent(
    questionWithProgress: QuestionWithProgress,
    answerRecord: AnswerRecord?,
    currentTab: LearnTab,
    isLastQuestion: Boolean,
    onSelectOption: (Int) -> Unit,
    onRevealAnswer: () -> Unit,
    onGoToNext: () -> Unit,
) {
    val question = questionWithProgress.question
    val progress = questionWithProgress.progress
    val isBrowseMode = currentTab == LearnTab.BROWSE
    val isAnswered = isBrowseMode || answerRecord != null
    val selectedOptionIndex = answerRecord?.selectedOptionIndex
    val isCorrect = answerRecord?.isCorrect

    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = when (question.type) {
                    1 -> Color(0xFF1A73E8)
                    2 -> Color(0xFFFF6D00)
                    else -> Color(0xFF8B5CF6)
                },
                shape = RoundedCornerShape(4.dp),
            ) {
                Text(
                    text = question.displayType,
                    color = Color.White,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            repeat(question.difficulty.coerceIn(1, 5)) {
                Text("★", color = Color(0xFFFBBF24), fontSize = 14.sp)
            }
            if (currentTab == LearnTab.REVIEW) {
                Spacer(Modifier.width(8.dp))
                repeat(progress.mastery) {
                    Text("●", color = Color(0xFF22C55E), fontSize = 10.sp)
                }
                repeat(3 - progress.mastery) {
                    Text("●", color = Color(0xFF334155), fontSize = 10.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = question.question,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(16.dp))

        if (question.url.isNotBlank()) {
            Surface(
                color = Color(0xFF1E293B),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 16.dp),
            ) {
                AsyncImage(
                    model = question.url,
                    contentDescription = "题目图片",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        if (!question.isJudgment || question.itemsDescArray.isNotEmpty()) {
            question.itemsTitleArray.forEachIndexed { index, title ->
                val desc = question.itemsDescArray.getOrNull(index) ?: ""
                val isSelected = selectedOptionIndex == index
                val isCorrectAnswer = title.equals(question.answer, ignoreCase = true)

                val bgColor by animateColorAsState(
                    when {
                        isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E).copy(alpha = 0.2f)
                        isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444).copy(alpha = 0.2f)
                        isAnswered && isCorrectAnswer -> Color(0xFF22C55E).copy(alpha = 0.15f)
                        else -> Color(0xFF1E293B)
                    },
                    label = "optionBg",
                )
                val borderColor by animateColorAsState(
                    when {
                        isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E)
                        isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444)
                        isAnswered && isCorrectAnswer -> Color(0xFF22C55E)
                        else -> Color.Transparent
                    },
                    label = "optionBorder",
                )
                val titleColor = when {
                    isAnswered && isSelected && isCorrect == true -> Color(0xFF22C55E)
                    isAnswered && isSelected && isCorrect == false -> Color(0xFFEF4444)
                    isAnswered && isCorrectAnswer -> Color(0xFF22C55E)
                    else -> Color(0xFF94A3B8)
                }
                val descColor = when {
                    isAnswered && isSelected && isCorrect == true -> Color.White
                    isAnswered && isSelected && isCorrect == false -> Color(0xFFFCA5A5)
                    isAnswered && isCorrectAnswer -> Color.White
                    else -> Color(0xFFCBD5E1)
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 3.dp)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable(enabled = !isAnswered && !isBrowseMode) { onSelectOption(index) },
                    color = bgColor,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (desc.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = desc,
                                color = descColor,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }

        var showExplanation by remember { mutableStateOf(false) }
        if (isAnswered) {
            Spacer(Modifier.height(8.dp))

            if (selectedOptionIndex != null) {
                Surface(
                    color = if (isCorrect == true) Color(0xFF22C55E).copy(alpha = 0.1f)
                           else Color(0xFFEF4444).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = if (isCorrect == true) "✅ 回答正确" else "❌ 回答错误",
                        color = if (isCorrect == true) Color(0xFF22C55E) else Color(0xFFEF4444),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp),
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            Surface(
                color = Color(0xFF22C55E).copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Text(
                    text = "正确答案：${question.answer}",
                    color = Color(0xFF22C55E),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            Text(
                text = if (showExplanation) "收起解析 ▲" else "查看解析 ▼",
                color = Color(0xFF60A5FA),
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showExplanation = !showExplanation },
            )

            if (showExplanation) {
                if (question.answerSkill.isNotBlank()) {
                    Surface(
                        color = Color(0xFF1A73E8).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "技巧：${question.answerSkill}",
                            color = Color(0xFF60A5FA),
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                if (question.answerSkillExplain.isNotBlank()) {
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = question.answerSkillExplain,
                            color = Color(0xFFCBD5E1),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (!isAnswered) {
            if (!isBrowseMode) {
                Button(
                    onClick = onRevealAnswer,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("显示答案", color = Color(0xFF94A3B8), fontSize = 14.sp)
                }
            }
        } else {
            if (isBrowseMode && isLastQuestion) {
                // no button
            } else if (isLastQuestion) {
                Button(
                    onClick = onGoToNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("完成学习", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onGoToNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("下一题", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ==================== 完成弹窗 ====================

@Composable
private fun SessionCompleteDialog(
    remembered: Int,
    notRemembered: Int,
    total: Int,
    mastered: Int?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = {
            Text("🎉 本次学习完成", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text("总计 $total 题", color = Color(0xFFCBD5E1), fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))

                if (mastered != null) {
                    Row {
                        Text("✨ 掌握 $mastered", color = Color(0xFFFBBF24), fontSize = 15.sp)
                        Spacer(Modifier.width(16.dp))
                        Text("✓ 正确 $remembered", color = Color(0xFF22C55E), fontSize = 15.sp)
                        Spacer(Modifier.width(16.dp))
                        Text("✗ 错误 $notRemembered", color = Color(0xFFEF4444), fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val rate = if (total > 0) mastered * 100 / total else 0
                    Text("掌握率 $rate%", color = Color(0xFF60A5FA), fontSize = 15.sp)
                } else {
                    Row {
                        Text("✓ 记住了 $remembered", color = Color(0xFF22C55E), fontSize = 15.sp)
                        Spacer(Modifier.width(16.dp))
                        Text("✗ 没记住 $notRemembered", color = Color(0xFFEF4444), fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val rate = if (total > 0) remembered * 100 / total else 0
                    Text("正确率 $rate%", color = Color(0xFF60A5FA), fontSize = 15.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("返回", color = Color(0xFF1A73E8))
            }
        },
    )
}

// ==================== 上滑展开解析组件 ====================

@Composable
private fun SwipeUpExplanation(
    answerSkill: String,
    answerSkillExplain: String,
) {
    // 只有有解析内容时才显示
    if (answerSkill.isBlank() && answerSkillExplain.isBlank()) return

    var isExpanded by remember { mutableStateOf(false) }
    val expandProgress = remember { Animatable(0f) }
    val contentHeightPx = remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    // 内容高度（展开后的高度）
    val contentHeightDp = with(density) { contentHeightPx.intValue.toDp() }

    // 动画驱动展开/收起
    LaunchedEffect(isExpanded) {
        val target = if (isExpanded) 1f else 0f
        expandProgress.animateTo(
            targetValue = target,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    ) {
        // 解析内容（可折叠）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(
                    if (contentHeightPx.intValue > 0) {
                        (contentHeightDp * expandProgress.value).coerceAtLeast(0.dp)
                    } else {
                        0.dp
                    }
                )
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1E293B)),
            contentAlignment = Alignment.TopStart,
        ) {
            if (contentHeightPx.intValue > 0) {
                Column(
                    modifier = Modifier
                        .onSizeChanged { contentHeightPx.intValue = it.height }
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (answerSkill.isNotBlank()) {
                        Surface(
                            color = Color(0xFF1A73E8).copy(alpha = 0.1f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "💡 ${answerSkill}",
                                color = Color(0xFF60A5FA),
                                fontSize = 14.sp,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    if (answerSkillExplain.isNotBlank()) {
                        Surface(
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = answerSkillExplain,
                                color = Color(0xFFCBD5E1),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            } else {
                // 首次测量：不可见但测量高度
                Column(
                    modifier = Modifier
                        .onSizeChanged { contentHeightPx.intValue = it.height }
                        .alpha(0f),
                ) {
                    if (answerSkill.isNotBlank()) {
                        Text(
                            text = answerSkill,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                    if (answerSkillExplain.isNotBlank()) {
                        Text(
                            text = answerSkillExplain,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        // 上滑提示区域
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(isExpanded) {
                    if (!isExpanded) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    isExpanded = true
                                }
                            },
                            onVerticalDrag = { _, dragAmount ->
                                // 向上拖拽超过阈值时展开
                                if (dragAmount < -60f) {
                                    scope.launch {
                                        isExpanded = true
                                    }
                                }
                            },
                        )
                    }
                }
                .clickable(enabled = !isExpanded) {
                    scope.launch {
                        isExpanded = true
                    }
                }
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (isExpanded) "收起解析 ▲" else "上滑查看解析 ▲",
                    color = Color(0xFF60A5FA).copy(alpha = if (isExpanded) 1f else 0.6f),
                    fontSize = 13.sp,
                )
            }
        }
    }
}
