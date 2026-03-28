package com.example.skipsubject1cramming.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.skipsubject1cramming.data.model.Question
import com.example.skipsubject1cramming.data.model.displayType

@Composable
fun ExamResultContent(
    score: Int,
    correctCount: Int,
    wrongCount: Int,
    timeUsed: Int,
    totalQuestions: Int,
    passed: Boolean,
    wrongQuestions: List<Question>,
    userAnswers: Map<String, String>,
    onBack: () -> Unit,
) {
    val accentColor = if (passed) Color(0xFF22C55E) else Color(0xFFEF4444)
    val minutes = timeUsed / 60
    val seconds = timeUsed % 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(40.dp))

        // 分数圆环
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$score",
                    color = accentColor,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "/ $totalQuestions",
                    color = Color(0xFF94A3B8),
                    fontSize = 16.sp,
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // 通过/未通过
        Text(
            text = if (passed) "恭喜通过！" else "未通过",
            color = accentColor,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )

        Text(
            text = "及格线: 90 分",
            color = Color(0xFF64748B),
            fontSize = 14.sp,
        )

        Spacer(Modifier.height(32.dp))

        // 统计行
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            StatItem(label = "用时", value = String.format("%d:%02d", minutes, seconds))
            StatItem(label = "正确", value = "$correctCount", color = Color(0xFF22C55E))
            StatItem(label = "错误", value = "$wrongCount", color = Color(0xFFEF4444))
        }

        Spacer(Modifier.height(24.dp))

        // 错题回顾
        if (wrongQuestions.isNotEmpty()) {
            Text(
                text = "错题回顾",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(12.dp))

            wrongQuestions.forEachIndexed { index, question ->
                val userAnswer = userAnswers[question.id] ?: "未作答"

                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        // 题号 + 类型
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "第 ${index + 1} 题",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = question.displayType,
                                color = Color(0xFF8B5CF6),
                                fontSize = 11.sp,
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        // 题目文本
                        Text(
                            text = question.question,
                            color = Color(0xFFCBD5E1),
                            fontSize = 14.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(8.dp))

                        // 答案对比
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "你的答案: $userAnswer",
                                color = Color(0xFFEF4444),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "正确答案: ${question.answer}",
                                color = Color(0xFF22C55E),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }

                        // 解析（如果有）
                        if (question.answerSkill.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "技巧: ${question.answerSkill}",
                                color = Color(0xFF60A5FA),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // 返回首页按钮
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text("返回首页", color = Color.White, fontSize = 16.sp)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    color: Color = Color.White,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = label,
            color = Color(0xFF94A3B8),
            fontSize = 13.sp,
        )
    }
}
