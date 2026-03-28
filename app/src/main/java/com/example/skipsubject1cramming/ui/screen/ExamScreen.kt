package com.example.skipsubject1cramming.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skipsubject1cramming.data.model.Question
import com.example.skipsubject1cramming.data.model.displayType
import com.example.skipsubject1cramming.ui.viewmodel.ExamState
import com.example.skipsubject1cramming.ui.viewmodel.ExamViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamScreen(
    onBack: () -> Unit,
    viewModel: ExamViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.startExam()
    }

    // 加载中
    if (state.isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center,
        ) {
            Text("正在生成试卷...", color = Color.White, fontSize = 16.sp)
        }
        return
    }

    // 已交卷 → 显示成绩单
    if (state.isFinished) {
        ExamResultContent(
            score = state.score,
            correctCount = state.correctCount,
            wrongCount = state.wrongCount,
            timeUsed = state.timeUsed,
            totalQuestions = state.questions.size,
            passed = state.score >= 90,
            wrongQuestions = state.wrongQuestions,
            userAnswers = state.answers,
            onBack = onBack,
        )
        return
    }

    // 考试进行中
    var showExitDialog by remember { mutableStateOf(false) }
    var showSubmitDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("模拟考试", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "退出", tint = Color.White)
                    }
                },
                actions = {
                    val timerColor = if (state.timeRemaining <= 300) Color(0xFFEF4444) else Color.White
                    Text(
                        text = formatTime(state.timeRemaining),
                        color = timerColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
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
            // 进度条
            val answeredCount = state.answers.size
            LinearProgressIndicator(
                progress = answeredCount.toFloat() / state.questions.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                color = Color(0xFF1A73E8),
                trackColor = Color(0xFF1E293B),
            )

            Text(
                text = "已答 $answeredCount / ${state.questions.size}",
                color = Color(0xFF94A3B8),
                fontSize = 13.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                textAlign = TextAlign.End,
            )

            // 题号点指示器
            QuestionDots(
                totalQuestions = state.questions.size,
                currentIndex = state.currentIndex,
                answeredIds = state.answers.keys,
                questionIds = state.questions.map { it.id },
                onTap = { viewModel.goToQuestion(it) },
            )

            // 当前题目
            val currentQuestion = state.questions[state.currentIndex]
            ExamQuestionContent(
                question = currentQuestion,
                selectedAnswer = state.answers[currentQuestion.id],
                onSelectAnswer = { ans -> viewModel.selectAnswer(currentQuestion.id, ans) },
            )

            Spacer(Modifier.weight(1f))

            // 底部导航按钮
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { viewModel.prevQuestion() },
                    enabled = state.currentIndex > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("上一题", color = if (state.currentIndex > 0) Color.White else Color(0xFF475569))
                }
                Button(
                    onClick = { showSubmitDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF6D00)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("交卷", color = Color.White)
                }
                Button(
                    onClick = { viewModel.nextQuestion() },
                    enabled = state.currentIndex < state.questions.size - 1,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("下一题", color = if (state.currentIndex < state.questions.size - 1) Color.White else Color(0xFF475569))
                }
            }
        }
    }

    // 退出确认弹窗
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = Color(0xFF1E293B),
            title = { Text("退出考试", color = Color.White) },
            text = { Text("确定要退出吗？当前进度将不会保存。", color = Color(0xFFCBD5E1)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBack()
                }) {
                    Text("退出", color = Color(0xFFEF4444))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("继续考试", color = Color(0xFF94A3B8))
                }
            },
        )
    }

    // 交卷确认弹窗
    if (showSubmitDialog) {
        val unanswered = state.questions.size - state.answers.size
        AlertDialog(
            onDismissRequest = { showSubmitDialog = false },
            containerColor = Color(0xFF1E293B),
            title = { Text("确认交卷", color = Color.White) },
            text = {
                if (unanswered > 0) {
                    Text("还有 $unanswered 题未作答，确定提交吗？", color = Color(0xFFCBD5E1))
                } else {
                    Text("所有题目已作答，确定提交吗？", color = Color(0xFFCBD5E1))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showSubmitDialog = false
                    viewModel.submitExam()
                }) {
                    Text("确认交卷", color = Color(0xFF1A73E8))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitDialog = false }) {
                    Text("继续答题", color = Color(0xFF94A3B8))
                }
            },
        )
    }
}

@Composable
private fun ExamQuestionContent(
    question: Question,
    selectedAnswer: String?,
    onSelectAnswer: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        // 题号 + 类型标签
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
        }

        Spacer(Modifier.height(12.dp))

        // 题目文本
        Text(
            text = question.question,
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 25.sp,
        )

        Spacer(Modifier.height(16.dp))

        // 选项（可点击，无对错反馈）
        question.itemsTitleArray.forEachIndexed { index, title ->
            val desc = question.itemsDescArray.getOrNull(index) ?: ""
            val isSelected = selectedAnswer == title

            val bgColor = if (isSelected) {
                Color(0xFF1A73E8).copy(alpha = 0.15f)
            } else {
                Color(0xFF1E293B)
            }
            val borderColor = if (isSelected) {
                Color(0xFF1A73E8)
            } else {
                Color.Transparent
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onSelectAnswer(title) },
                color = bgColor,
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) Color(0xFF1A73E8) else Color(0xFF94A3B8),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                    if (desc.isNotEmpty()) {
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = desc,
                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestionDots(
    totalQuestions: Int,
    currentIndex: Int,
    answeredIds: Set<String>,
    questionIds: List<String>,
    onTap: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (i in 0 until totalQuestions) {
            val isAnswered = questionIds.getOrNull(i)?.let { answeredIds.contains(it) } == true
            val isCurrent = i == currentIndex

            val bgColor = when {
                isCurrent -> Color.White
                isAnswered -> Color(0xFF1A73E8)
                else -> Color(0xFF334155)
            }

            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(bgColor)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onTap(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${i + 1}",
                    color = if (isCurrent) Color(0xFF0F172A) else Color.White,
                    fontSize = 8.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun formatTime(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return String.format("%02d:%02d", m, s)
}
