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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.skipsubject1cramming.App
import com.example.skipsubject1cramming.data.ProgressStats
import com.example.skipsubject1cramming.ui.viewmodel.LearnTab

// ==================== Navigation ====================

data class BottomNavItem(
    val icon: ImageVector,
    val label: String,
    val route: String,
)

val bottomNavItems = listOf(
    BottomNavItem(Icons.Filled.MenuBook, "首页", "home"),
    BottomNavItem(Icons.Outlined.FavoriteBorder, "收藏", "favorites"),
    BottomNavItem(Icons.Outlined.BarChart, "统计", "stats"),
)

// ==================== App Navigation ====================

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home",
    ) {
        composable("home") {
            HomeContent(navController = navController)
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
        composable("exam") {
            ExamScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable("favorites") {
            PlaceholderPage("收藏", Icons.Outlined.FavoriteBorder)
        }
        composable("stats") {
            PlaceholderPage("统计", Icons.Outlined.BarChart)
        }
        composable("profile") {
            PlaceholderPage("个人中心", Icons.Filled.Person)
        }
    }
}

// ==================== Home Content (极简首页) ====================

@Composable
fun HomeContent(navController: NavHostController) {
    var selectedTab by remember { mutableIntStateOf(0) }

    fun navigateToTab(route: String) {
        if (navController.currentDestination?.route != route) {
            navController.navigate(route) {
                popUpTo("home") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFF0F172A),
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xCC000000),
                tonalElevation = 0.dp,
            ) {
                bottomNavItems.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            navigateToTab(item.route)
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                            )
                        },
                        label = { Text(item.label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.White,
                            selectedTextColor = Color.White,
                            unselectedIconColor = Color.White.copy(alpha = 0.4f),
                            unselectedTextColor = Color.White.copy(alpha = 0.4f),
                            indicatorColor = Color.Transparent,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                0 -> HomePage(navController = navController)
                1 -> PlaceholderPage("收藏", Icons.Outlined.FavoriteBorder)
                2 -> PlaceholderPage("统计", Icons.Outlined.BarChart)
            }
        }
    }
}

// ==================== Home Page (极简设计) ====================

@Composable
private fun HomePage(navController: NavHostController) {
    val app = navController.context.applicationContext as App
    val repository = app.repository

    val stats by repository.getProgressStats().collectAsState(
        initial = ProgressStats(
            totalQuestions = 0, learnedCount = 0, masteredCount = 0, reviewDueCount = 0,
        ),
    )
    val examResults by repository.examResults.collectAsState(initial = emptyList())
    val latestScore: Int? = examResults.lastOrNull()?.score

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
    ) {
        // 左上角个人中心按钮
        IconButton(
            onClick = { navController.navigate("profile") },
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart),
        ) {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "个人中心",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(28.dp),
            )
        }

        // 两个大圆形按钮：练 & 考
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp)
                .padding(horizontal = 40.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 练 按钮
            CircularButton(
                label = "练",
                subtitle = "已学 ${stats.learnedCount}/${stats.totalQuestions}",
                bgColor = Color(0xFF1A73E8),
                onClick = {
                    // 有待复习题优先进入复习模式，否则学习新题
                    val route = if (stats.reviewDueCount > 0) "review" else "learn"
                    navController.navigate(route)
                },
            )

            // 考 按钮
            CircularButton(
                label = "考",
                subtitle = if (latestScore != null) "上次 ${latestScore} 分" else "尚未考试",
                bgColor = Color(0xFFFF6D00),
                onClick = { navController.navigate("exam") },
            )
        }
    }
}

// ==================== 圆形按钮组件 ====================

@Composable
private fun CircularButton(
    label: String,
    subtitle: String,
    bgColor: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(bgColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = subtitle,
            color = Color(0xFF94A3B8),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ==================== Placeholder ====================

@Composable
fun PlaceholderPage(title: String, icon: ImageVector) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "$title — 敬请期待",
                fontSize = 16.sp,
                color = Color.White.copy(alpha = 0.3f),
            )
        }
    }
}
