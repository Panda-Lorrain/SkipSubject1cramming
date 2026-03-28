package com.example.skipsubject1cramming.ui.screen

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.skipsubject1cramming.data.model.displayType
import com.example.skipsubject1cramming.ui.theme.Accent
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.skipsubject1cramming.ui.theme.CorrectGreen
import com.example.skipsubject1cramming.ui.theme.WrongRed
import com.example.skipsubject1cramming.ui.viewmodel.PracticeMode
import com.example.skipsubject1cramming.ui.viewmodel.PracticeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    mode: PracticeMode,
    onBack: () -> Unit,
    viewModel: PracticeViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    // 加载题目（LaunchedEffect 避免重组时反复触发）
    LaunchedEffect(mode) {
        when (mode) {
            PracticeMode.SEQUENTIAL -> viewModel.startAllSequential()
            PracticeMode.RANDOM -> viewModel.startPractice(mode, 50)
        }
    }

    val question = state.questions.getOrNull(state.currentIndex)

    Scaffold(
        containerColor = Color(0xFF0F172A),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (mode == PracticeMode.RANDOM) "随机刷题" else "顺序刷题",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = Color.White,
                        )
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 16.dp),
                    ) {
                        Text(
                            text = "${state.currentIndex + 1}/${state.questions.size}",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 13.sp,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                ),
            )
        },
    ) { innerPadding ->
        if (state.error != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(state.error!!, color = WrongRed)
            }
            return@Scaffold
        }

        if (question == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("加载中...", color = Color.White.copy(alpha = 0.5f))
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
        ) {
            // 进度条
            LinearProgressIndicator(
                progress = if (state.questions.isEmpty()) 0f
                    else (state.currentIndex + 1).toFloat() / state.questions.size,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
                    .height(3.dp),
                trackColor = Color.White.copy(alpha = 0.1f),
                color = Accent,
            )

            Spacer(Modifier.height(20.dp))

            // 题目类型标签
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = question.displayType,
                    fontSize = 12.sp,
                    color = Accent,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text = "难度 ${"★".repeat(question.difficulty.coerceIn(0, 3))}${"☆".repeat((3 - question.difficulty).coerceIn(0, 3))}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.4f),
                )
            }

            Spacer(Modifier.height(16.dp))

            // 题目文字
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .weight(1f),
            ) {
                Text(
                    text = "${state.currentIndex + 1}. ${question.question}",
                    fontSize = 17.sp,
                    color = Color.White,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 26.sp,
                )

                Spacer(Modifier.height(24.dp))

                // 选项
                question.itemsTitleArray.forEachIndexed { index, title ->
                    val desc = question.itemsDescArray.getOrElse(index) { "" }
                    OptionItem(
                        label = title,
                        text = desc,
                        isSelected = state.selectedAnswer == title,
                        isCorrect = question.answer == title,
                        isAnswered = state.isAnswered,
                        onClick = {
                            if (!state.isAnswered) {
                                viewModel.selectAnswer(title)
                            }
                        },
                    )
                    if (index < question.itemsTitleArray.size - 1) {
                        Spacer(Modifier.height(10.dp))
                    }
                }

                // 答题技巧
                if (state.isAnswered && question.answerSkill.isNotBlank()) {
                    Spacer(Modifier.height(24.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "答题技巧",
                            fontSize = 13.sp,
                            color = Accent,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = question.answerSkill,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        lineHeight = 20.sp,
                    )
                }

                // 详细解析
                if (state.isAnswered && question.answerSkillExplain.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = question.answerSkillExplain
                            .replace("<p>", "")
                            .replace("</p>", ""),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.5f),
                        lineHeight = 20.sp,
                    )
                }

                Spacer(Modifier.height(20.dp))
            }

            // 底部统计 + 按钮
            Column {
                // 正确/错误统计
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.correctCount}",
                            fontSize = 20.sp,
                            color = CorrectGreen,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "正确",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.4f),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${state.wrongCount}",
                            fontSize = 20.sp,
                            color = WrongRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "错误",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.4f),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val rate = if (state.correctCount + state.wrongCount == 0) "0%"
                        else "${(state.correctCount * 100 / (state.correctCount + state.wrongCount))}%"
                        Text(
                            text = rate,
                            fontSize = 20.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "正确率",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.4f),
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // 上一题 / 下一题
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 上一题
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable(enabled = state.currentIndex > 0) {
                                viewModel.prevQuestion()
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "上一题",
                            color = if (state.currentIndex > 0) Color.White
                            else Color.White.copy(alpha = 0.3f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                        )
                    }

                    // 下一题
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (state.isAnswered) Accent
                                else Color.White.copy(alpha = 0.1f)
                            )
                            .clickable(enabled = state.isAnswered && state.currentIndex < state.questions.size - 1) {
                                viewModel.nextQuestion()
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.currentIndex >= state.questions.size - 1 && state.isAnswered) "已完成"
                            else "下一题",
                            color = if (state.isAnswered && state.currentIndex < state.questions.size - 1) Color(0xFF0F172A)
                            else if (state.currentIndex >= state.questions.size - 1 && state.isAnswered) Color(0xFF0F172A)
                            else Color.White.copy(alpha = 0.3f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ==================== Option Item ====================

@Composable
private fun OptionItem(
    label: String,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    isAnswered: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isAnswered && isSelected && isCorrect -> CorrectGreen.copy(alpha = 0.15f)
            isAnswered && isSelected && !isCorrect -> WrongRed.copy(alpha = 0.15f)
            isAnswered && isCorrect -> CorrectGreen.copy(alpha = 0.08f)
            isSelected -> Color.White.copy(alpha = 0.08f)
            else -> Color.White.copy(alpha = 0.04f)
        },
        animationSpec = tween(200),
        label = "bgColor",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            isAnswered && isSelected && isCorrect -> CorrectGreen
            isAnswered && isSelected && !isCorrect -> WrongRed
            isAnswered && isCorrect -> CorrectGreen.copy(alpha = 0.5f)
            isSelected -> Color.White.copy(alpha = 0.3f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(200),
        label = "borderColor",
    )

    val labelColor = when {
        isAnswered && isSelected && isCorrect -> CorrectGreen
        isAnswered && isSelected && !isCorrect -> WrongRed
        isAnswered && isCorrect -> CorrectGreen
        isSelected -> Color.White
        else -> Color.White.copy(alpha = 0.5f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 选项标签 A/B/C/D
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            modifier = Modifier.width(24.dp),
        )

        Spacer(Modifier.width(8.dp))

        // 选项内容
        Text(
            text = text,
            fontSize = 15.sp,
            color = Color.White.copy(
                alpha = if (isAnswered && !isSelected && !isCorrect) 0.4f else 0.9f
            ),
            lineHeight = 22.sp,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.weight(1f))

        // 答对/答错图标
        if (isAnswered && isSelected) {
            if (isCorrect) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = CorrectGreen,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = null,
                    tint = WrongRed,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
