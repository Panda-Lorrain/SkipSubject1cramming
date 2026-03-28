package com.example.skipsubject1cramming.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import com.example.skipsubject1cramming.data.model.displayType
import com.example.skipsubject1cramming.data.model.isJudgment
import com.example.skipsubject1cramming.ui.viewmodel.LearnTab
import com.example.skipsubject1cramming.ui.viewmodel.LearnState
import com.example.skipsubject1cramming.ui.viewmodel.LearnViewModel

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (state.currentTab) {
                            LearnTab.LEARN -> "学习"
                            LearnTab.REVIEW -> "复习"
                            LearnTab.BROWSE -> "浏览"
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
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
            // 顶部子 Tab 切换
            LearnTabRow(
                currentTab = state.currentTab,
                onTabSelected = { viewModel.switchTab(it) },
            )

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

                // 题目内容
                val currentQ = state.questions[state.currentIndex]
                QuestionContent(
                    questionWithProgress = currentQ,
                    isAnswerRevealed = state.isAnswerRevealed,
                    currentTab = state.currentTab,
                    onRevealAnswer = { viewModel.revealAnswer() },
                    onRateRemembered = { viewModel.rateRemembered() },
                    onRateNotRemembered = { viewModel.rateNotRemembered() },
                    onPrevious = { if (state.currentIndex > 0) viewModel.goToQuestion(state.currentIndex - 1) },
                    onNext = { if (state.currentIndex < state.questions.size - 1) viewModel.goToQuestion(state.currentIndex + 1) },
                    hasPrevious = state.currentIndex > 0,
                    hasNext = state.currentIndex < state.questions.size - 1,
                )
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
private fun LearnTabRow(
    currentTab: LearnTab,
    onTabSelected: (LearnTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        LearnTab.entries.forEach { tab ->
            val isSelected = tab == currentTab
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onTabSelected(tab) },
                color = if (isSelected) Color(0xFF1A73E8) else Color(0xFF1E293B),
            ) {
                Text(
                    text = when (tab) {
                        LearnTab.LEARN -> "学习"
                        LearnTab.REVIEW -> "复习"
                        LearnTab.BROWSE -> "浏览"
                    },
                    color = if (isSelected) Color.White else Color(0xFF94A3B8),
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun QuestionContent(
    questionWithProgress: QuestionWithProgress,
    isAnswerRevealed: Boolean,
    currentTab: LearnTab,
    onRevealAnswer: () -> Unit,
    onRateRemembered: () -> Unit,
    onRateNotRemembered: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    hasPrevious: Boolean,
    hasNext: Boolean,
) {
    val question = questionWithProgress.question
    val progress = questionWithProgress.progress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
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

        // 题目文本
        Text(
            text = question.question,
            color = Color.White,
            fontSize = 18.sp,
            lineHeight = 26.sp,
        )

        Spacer(Modifier.height(16.dp))

        // 选项
        if (!question.isJudgment || question.itemsDescArray.isNotEmpty()) {
            question.itemsTitleArray.forEachIndexed { index, title ->
                val desc = question.itemsDescArray.getOrNull(index) ?: ""
                val isCorrectAnswer = title.equals(question.answer, ignoreCase = true)
                val bgColor by animateColorAsState(
                    when {
                        isAnswerRevealed && isCorrectAnswer -> Color(0xFF22C55E).copy(alpha = 0.15f)
                        else -> Color(0xFF1E293B)
                    },
                    label = "optionBg",
                )
                val borderColor by animateColorAsState(
                    when {
                        isAnswerRevealed && isCorrectAnswer -> Color(0xFF22C55E)
                        else -> Color.Transparent
                    },
                    label = "optionBorder",
                )

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp)),
                    color = bgColor,
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            color = if (isAnswerRevealed && isCorrectAnswer) Color(0xFF22C55E) else Color(0xFF94A3B8),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (desc.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = desc,
                                color = if (isAnswerRevealed && isCorrectAnswer) Color.White else Color(0xFFCBD5E1),
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }
        }

        // 答案解析区域
        if (isAnswerRevealed) {
            Spacer(Modifier.height(16.dp))

            // 正确答案
            Surface(
                color = Color(0xFF22C55E).copy(alpha = 0.1f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = "正确答案：${question.answer}",
                    color = Color(0xFF22C55E),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp),
                )
            }

            // 答题技巧
            if (question.answerSkill.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF1A73E8).copy(alpha = 0.1f),
                    shape = RoundedCornerShape(10.dp),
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
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(10.dp),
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

        Spacer(Modifier.weight(1f))

        // 底部操作按钮
        if (currentTab == LearnTab.BROWSE) {
            // 浏览模式：上下翻页
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(
                    onClick = onPrevious,
                    enabled = hasPrevious,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                ) {
                    Text("上一题", color = if (hasPrevious) Color.White else Color(0xFF475569))
                }
                Button(
                    onClick = onNext,
                    enabled = hasNext,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                ) {
                    Text("下一题", color = if (hasNext) Color.White else Color(0xFF475569))
                }
            }
        } else if (!isAnswerRevealed) {
            // 学习/复习模式：显示答案按钮
            Button(
                onClick = onRevealAnswer,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("显示答案", color = Color.White, fontSize = 16.sp)
            }
        } else {
            // 学习/复习模式：自评按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onRateNotRemembered,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("没记住", color = Color.White, fontSize = 16.sp)
                }
                Button(
                    onClick = onRateRemembered,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("记住了", color = Color.White, fontSize = 16.sp)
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
