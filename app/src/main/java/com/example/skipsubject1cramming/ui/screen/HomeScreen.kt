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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.skipsubject1cramming.ui.theme.Accent
import com.example.skipsubject1cramming.ui.viewmodel.PracticeMode

// ==================== Navigation ====================

data class BottomNavItem(
    val icon: ImageVector,
    val label: String,
    val route: String,
)

val bottomNavItems = listOf(
    BottomNavItem(Icons.Filled.MenuBook, "学习", "home"),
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
        composable("practice/sequential") {
            PracticeScreen(
                mode = PracticeMode.SEQUENTIAL,
                onBack = { navController.popBackStack() },
            )
        }
        composable("practice/random") {
            PracticeScreen(
                mode = PracticeMode.RANDOM,
                onBack = { navController.popBackStack() },
            )
        }
        composable("favorites") {
            PlaceholderPage("收藏", Icons.Outlined.FavoriteBorder)
        }
        composable("stats") {
            PlaceholderPage("统计", Icons.Outlined.BarChart)
        }
    }
}

// ==================== Home Content (with Nav) ====================

@Composable
fun HomeContent(navController: NavHostController) {
    var selectedTab by remember { mutableIntStateOf(0) }

    // 导航到底部 tab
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
        containerColor = Color.Transparent,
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

// ==================== Home Page ====================

@Composable
private fun HomePage(navController: NavHostController) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E3A5F),
                        Color(0xFF0C1929),
                    )
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp)
                .padding(top = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = "科目一突击",
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 2.sp,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "2545 题 · 一次过",
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.5f),
            )

            Spacer(Modifier.height(48.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ActionButton(
                    modifier = Modifier.weight(1f),
                    title = "顺序刷题",
                    count = "2545",
                    onClick = { navController.navigate("practice/sequential") },
                )
                ActionButton(
                    modifier = Modifier.weight(1f),
                    title = "随机刷题",
                    count = "50",
                    onClick = { navController.navigate("practice/random") },
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ActionButton(
                    modifier = Modifier.weight(1f),
                    title = "错题本",
                    count = "0",
                    onClick = { /* TODO */ },
                )
                ActionButton(
                    modifier = Modifier.weight(1f),
                    title = "收藏夹",
                    count = "0",
                    onClick = { /* TODO */ },
                )
            }
        }
    }
}

// ==================== Action Button ====================

@Composable
private fun ActionButton(
    modifier: Modifier = Modifier,
    title: String,
    count: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = count,
                fontSize = 12.sp,
                color = Accent,
            )
        }
    }
}

// ==================== Placeholder ====================

@Composable
fun PlaceholderPage(title: String, icon: ImageVector) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0F172A),
                        Color(0xFF1E3A5F),
                        Color(0xFF0C1929),
                    )
                )
            ),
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

// ==================== Preview ====================

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun HomeScreenPreview() {
    com.example.skipsubject1cramming.ui.theme.SkipSubject1CrammingTheme(darkTheme = false) {
        AppNavigation()
    }
}
