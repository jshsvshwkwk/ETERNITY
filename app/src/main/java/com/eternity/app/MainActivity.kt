package com.eternity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

private val Night = Color(0xFF070D1B)
private val Panel = Color(0xB3152942)
private val PanelStrong = Color(0xFF102139)
private val Stroke = Color(0xFF29435F)
private val Ice = Color(0xFF91CFFF)
private val Muted = Color(0xFF91A9C4)
private val White = Color(0xFFF4F8FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { EternityApp() }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun EternityApp() {
    val nav = rememberNavController()
    val tabs = listOf(
        Tab("home", "Главная", Icons.Outlined.Home),
        Tab("settings", "Настройки", Icons.Outlined.Settings),
        Tab("appearance", "Внешний вид", Icons.Outlined.Palette),
        Tab("profile", "Профиль", Icons.Outlined.AccountCircle)
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night,
            surface = PanelStrong,
            primary = Ice,
            onBackground = White,
            onSurface = White
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF0B1020), Night, Color(0xFF080F1D)))
            )
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = { BottomBar(nav, tabs) }
            ) { padding ->
                NavHost(
                    navController = nav,
                    startDestination = "home",
                    modifier = Modifier.padding(padding)
                ) {
                    composable("home") { HomeScreen(nav) }
                    composable("settings") { SimpleScreen("Настройки", "Управление параметрами приложения", Icons.Outlined.Settings) }
                    composable("appearance") { SimpleScreen("Внешний вид", "Настройка оформления ETERNITY", Icons.Outlined.Palette) }
                    composable("profile") { SimpleScreen("Профиль", "Информация о приложении и профиле", Icons.Outlined.AccountCircle) }
                    composable("scanner") { DetailScreen("Сканер", "Здесь появится управление сканированием.") }
                    composable("stats") { DetailScreen("Статистика", "Здесь будут отображаться результаты и показатели.") }
                    composable("history") { DetailScreen("История", "Здесь будет храниться история событий.") }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, tabs: List<Tab>) {
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 12.dp, top = 8.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.verticalGradient(listOf(Color(0xD91A2A43), Color(0xE6101B30))))
            .border(1.dp, Stroke.copy(alpha = .8f), RoundedCornerShape(28.dp))
            .padding(horizontal = 8.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val selected = current == tab.route
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                    .background(if (selected) Color(0xFF203D5D) else Color.Transparent)
                    .clickable { nav.navigate(tab.route) { launchSingleTop = true } }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(tab.icon, null, tint = if (selected) Ice else Muted, modifier = Modifier.size(23.dp))
                Spacer(Modifier.height(4.dp))
                Text(tab.label, color = if (selected) Ice else Muted, fontSize = 10.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Header()
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF172B45)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Home, null, tint = Ice, modifier = Modifier.size(19.dp))
                }
                Text("Главная", color = White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item { ActionCard(Icons.Outlined.PlayCircleOutline, "Сканер", "Запуск и управление сканированием") { nav.navigate("scanner") } }
        item { ActionCard(Icons.Outlined.BarChart, "Статистика", "Результаты и показатели работы") { nav.navigate("stats") } }
        item { ActionCard(Icons.Outlined.History, "История", "Предыдущие результаты и события") { nav.navigate("history") } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricCard("Найдено", "0", Modifier.weight(1f))
                MetricCard("Сессия", "00:00", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Header() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xD91A304D), Color(0xB6122037))))
            .border(1.dp, Stroke, RoundedCornerShape(26.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(52.dp).clip(RoundedCornerShape(17.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF24496B), Color(0xFF132B47)))),
            contentAlignment = Alignment.Center
        ) {
            SnowflakeMark()
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text("ETERNITY", color = White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF62C9A0)))
                Spacer(Modifier.width(6.dp))
                Text("Готово к работе", color = Muted, fontSize = 11.sp)
            }
        }
        Text("1.0", color = Ice, fontSize = 12.sp, modifier = Modifier
            .clip(RoundedCornerShape(12.dp)).background(Color(0xFF1D3553)).padding(horizontal = 10.dp, vertical = 7.dp))
    }
}

@Composable
private fun SnowflakeMark() {
    // Minimal six-ray snowflake mark; intentionally no decorative branches.
    androidx.compose.foundation.Canvas(Modifier.size(27.dp)) {
        val c = center
        val r = size.minDimension * .43f
        for (i in 0 until 6) {
            val a = Math.toRadians((i * 60.0) - 90.0)
            val end = androidx.compose.ui.geometry.Offset(
                c.x + kotlin.math.cos(a).toFloat() * r,
                c.y + kotlin.math.sin(a).toFloat() * r
            )
            drawLine(Ice, c, end, strokeWidth = 2.4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
private fun ActionCard(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xD91B2D46), Color(0xC9122037))))
            .border(1.dp, Stroke.copy(alpha = .85f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(58.dp).clip(RoundedCornerShape(19.dp)).background(Color(0xFF1B3858)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Ice, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(25.dp))
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(Panel)
            .border(1.dp, Stroke.copy(alpha = .7f), RoundedCornerShape(20.dp)).padding(15.dp)
    ) {
        Text(title, color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = White, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SimpleScreen(title: String, subtitle: String, icon: ImageVector) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = Ice, modifier = Modifier.size(28.dp))
            Text(title, color = White, fontSize = 23.sp, fontWeight = FontWeight.SemiBold)
        }
        GlassInfoCard(title, subtitle)
        GlassInfoCard("Версия приложения", "ETERNITY 1.0 · Первый макет интерфейса")
    }
}

@Composable
private fun DetailScreen(title: String, subtitle: String) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(title, color = White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        GlassInfoCard("Раздел подготовлен", subtitle)
        Text("Функциональность добавим следующим этапом.", color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun GlassInfoCard(title: String, subtitle: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Panel).border(1.dp, Stroke, RoundedCornerShape(22.dp)).padding(18.dp)
    ) {
        Text(title, color = White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
