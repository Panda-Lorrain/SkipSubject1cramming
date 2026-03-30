package com.example.skipsubject1cramming.ui.screen

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.ProgressStats
import com.example.skipsubject1cramming.data.model.QuestionWithProgress
import com.example.skipsubject1cramming.data.model.displayType
import com.example.skipsubject1cramming.ui.viewmodel.LearnTab

// ==================== Navigation ====================

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home",
    ) {
        composable("home") {
            MainScreen(navController = navController)
        }
        composable("learn") {
            LearnScreen(
                initialTab = LearnTab.LEARN,
                onBack = { navController.popBackStack() },
            )
        }
        composable("review") {
            LearnScreen(
                initialTab = LearnTab.REVIEW,
                onBack = { navController.popBackStack() },
            )
        }
        composable("favorites") {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable("exam") {
            ExamScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}

// ==================== Main Screen (with bottom tabs) ====================

@Composable
private fun MainScreen(navController: NavHostController) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Home, contentDescription = "学习") },
                    label = { Text("学习") },
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        indicatorColor = Color(0xFF1A73E8).copy(alpha = 0.1f),
                        selectedIconColor = Color(0xFF1A73E8),
                        selectedTextColor = Color(0xFF1A73E8),
                        unselectedIconColor = Color(0xFF9CA3AF),
                        unselectedTextColor = Color(0xFF9CA3AF),
                    ),
                )
                NavigationBarItem(
                    icon = {
                        Icon(
                            if (selectedTab == 1) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "收藏",
                        )
                    },
                    label = { Text("收藏") },
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                        indicatorColor = Color(0xFFEF4444).copy(alpha = 0.1f),
                        selectedIconColor = Color(0xFFEF4444),
                        selectedTextColor = Color(0xFFEF4444),
                        unselectedIconColor = Color(0xFF9CA3AF),
                        unselectedTextColor = Color(0xFF9CA3AF),
                    ),
                )
            }
        },
    ) { paddingValues ->
        when (selectedTab) {
            0 -> HomePage(navController = navController, modifier = Modifier.padding(paddingValues))
            1 -> navController.navigate("favorites")
        }
    }
}

// ==================== Favorites Page (收藏列表) ====================

@Composable
private fun FavoritesPage(navController: NavHostController, modifier: Modifier = Modifier) {
    val app = navController.context.applicationContext as App
    val repository = app.repository
    val favorites by repository.getFavorites().collectAsState(initial = emptyList())

    Column(
        modifier = modifier.fillMaxSize().background(Color.White),
    ) {
        // 标题栏
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(top = 48.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "收藏题库",
                color = Color(0xFF1A1A2E),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (favorites.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = Color(0xFFD1D5DB),
                        modifier = Modifier.size(64.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "暂无收藏题目",
                        color = Color(0xFF9CA3AF),
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "在学习或复习时点击右上角 ❤️ 收藏",
                        color = Color(0xFFD1D5DB),
                        fontSize = 13.sp,
                    )
                }
            }
        } else {
            Text(
                text = "共 ${favorites.size} 道收藏题目",
                color = Color(0xFF6B7280),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 20.dp, vertical = 8.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(favorites, key = { it.question.id }) { qwp ->
                    FavoriteItemCard(qwp = qwp)
                }
            }
        }
    }
}

@Composable
private fun FavoriteItemCard(qwp: QuestionWithProgress) {
    Card(
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FAFB)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
        ) {
            Text(
                text = qwp.question.question,
                color = Color(0xFF1A1A2E),
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row {
                Text(
                    text = qwp.question.displayType,
                    color = Color(0xFF1A73E8),
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(Color(0xFF1A73E8).copy(alpha = 0.1f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "答案：${qwp.question.answer}",
                    color = Color(0xFF6B7280),
                    fontSize = 12.sp,
                )
            }
        }
    }
}

// ==================== Home Page ====================

@Composable
fun HomePage(navController: NavHostController, modifier: Modifier = Modifier) {
    val app = navController.context.applicationContext as App
    val repository = app.repository

    val stats by repository.getProgressStats().collectAsState(
        initial = ProgressStats(
            totalQuestions = 0, learnedCount = 0, masteredCount = 0, reviewDueCount = 0,
        ),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
    ) {
        // 左上角个人中心按钮
        IconButton(
            onClick = { /* TODO: 个人中心 */ },
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart),
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "个人中心",
                tint = Color(0xFF6B7280),
                modifier = Modifier.size(28.dp),
            )
        }

        // 标题
        Text(
            text = "不刷科目一",
            color = Color(0xFF1A1A2E),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp),
        )

        // 学习进度
        Text(
            text = "已学 ${stats.learnedCount} / ${stats.totalQuestions} 题",
            color = Color(0xFF6B7280),
            fontSize = 14.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp),
        )

        // 三个卡片：学习、复习、考试
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 学习
            HomeCard(
                label = "学习",
                subtitle = "新题练习",
                detail = "掌握新知识",
                color = Color(0xFF1A73E8),
                onClick = { navController.navigate("learn") },
            )
            // 复习
            HomeCard(
                label = "复习",
                subtitle = if (stats.reviewDueCount > 0) "${stats.reviewDueCount} 题待复习" else "暂无待复习",
                detail = "巩固记忆",
                color = Color(0xFFFF6D00),
                onClick = { navController.navigate("review") },
            )
            // 考试
            HomeCard(
                label = "考试",
                subtitle = "模拟考试",
                detail = "100题全真模拟",
                color = Color(0xFF22C55E),
                onClick = { navController.navigate("exam") },
            )
        }
    }
}

// ==================== Home Card ====================

@Composable
private fun HomeCard(
    label: String,
    subtitle: String,
    detail: String,
    color: Color,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .height(90.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左侧色块标签
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(color, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.width(20.dp))
            Column {
                Text(
                    text = subtitle,
                    color = Color(0xFF1A1A2E),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = detail,
                    color = Color(0xFF9CA3AF),
                    fontSize = 13.sp,
                )
            }
        }
    }
}
