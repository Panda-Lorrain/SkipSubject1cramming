package com.example.skipsubject1cramming.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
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
        LearnTab.LEARN -> "学习"
        LearnTab.REVIEW -> "复习"
        LearnTab.BROWSE -> "浏览"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    // 收藏按钮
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
                            LearnTab.LEARN -> "所有题目已学完！"
                            LearnTab.REVIEW -> "暂无待复习题目"
                            LearnTab.BROWSE -> "题库为空"
                        },
                        color = Color.White,
                        fontSize = 18.sp,
                    )
                }
            } else {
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

                // 左右滑动切换题目
                val pagerState = rememberPagerState(
                    initialPage = state.currentIndex,
                    pageCount = { state.questions.size },
                )

                // Pager 滑动 → 同步到 ViewModel
                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage != state.currentIndex) {
                        viewModel.goToQuestion(pagerState.currentPage)
                    }
                }

                // ViewModel currentIndex 变化 → 同步到 Pager
                LaunchedEffect(state.currentIndex) {
                    if (pagerState.currentPage != state.currentIndex) {
                        pagerState.animateScrollToPage(state.currentIndex)
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    // 只禁止向左滑到未答题的页面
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
        }
    }

    // 完成弹窗
    if (state.isSessionComplete) {
        SessionCompleteDialog(
            remembered = state.remembered,
            notRemembered = state.notRemembered,
            total = state.questions.size,
            onDismiss = {
                viewModel.dismissSessionComplete()
                onBack()
            },
        )
    }
}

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
        // 题目类型标签 + 难度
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

        // 题目文本（可滚动）
        Text(
            text = question.question,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 26.sp,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(16.dp))

        // 题目图片（如果有），占据剩余空间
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

        // 选项（可点击）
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

        // 答案解析区域（已答题才显示，默认收起）
        var showExplanation by remember { mutableStateOf(false) }
        if (isAnswered) {
            Spacer(Modifier.height(8.dp))

            // 对错反馈（仅用户主动答题时显示，纯显示答案时不显示）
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

            // 查看解析按钮
            Text(
                text = if (showExplanation) "收起解析 ▲" else "查看解析 ▼",
                color = Color(0xFF60A5FA),
                fontSize = 13.sp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showExplanation = !showExplanation },
            )

            if (showExplanation) {
                // 答题技巧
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

                // 详细解析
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

        // 底部操作按钮
        if (!isAnswered) {
            // 未答题：灰色"显示答案"按钮（兜底，仅非 BROWSE 模式）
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
            // 已答题
            if (isBrowseMode && isLastQuestion) {
                // BROWSE 模式最后一题不显示按钮
            } else if (isLastQuestion) {
                // 最后一题：绿色"完成学习"按钮
                Button(
                    onClick = onGoToNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "完成学习",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                // 非最后一题：蓝色"下一题"按钮
                Button(
                    onClick = onGoToNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "下一题",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCompleteDialog(
    remembered: Int,
    notRemembered: Int,
    total: Int,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1E293B),
        title = {
            Text("本次学习完成", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column {
                Text("总计 $total 题", color = Color(0xFFCBD5E1), fontSize = 15.sp)
                Spacer(Modifier.height(8.dp))
                Row {
                    Text("✓ 记住了 $remembered", color = Color(0xFF22C55E), fontSize = 15.sp)
                    Spacer(Modifier.width(16.dp))
                    Text("✗ 没记住 $notRemembered", color = Color(0xFFEF4444), fontSize = 15.sp)
                }
                Spacer(Modifier.height(8.dp))
                val rate = if (total > 0) remembered * 100 / total else 0
                Text("正确率 $rate%", color = Color(0xFF60A5FA), fontSize = 15.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("返回", color = Color(0xFF1A73E8))
            }
        },
    )
}
