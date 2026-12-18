package com.eternity.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlin.math.cos
import kotlin.math.sin

private val Night = Color(0xFF03050B)
private val DeepBlue = Color(0xFF07152B)
private val Panel = Color(0xB8102748)
private val PanelStrong = Color(0xE00B1B32)
private val StrokeBlue = Color(0xFF164C83)
private val Electric = Color(0xFF168BFF)
private val Ice = Color(0xFF72C5FF)
private val Muted = Color(0xFF8DAAC8)
private val White = Color(0xFFF4F9FF)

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
        Tab("help", "Информация", Icons.Outlined.HelpOutline),
        Tab("stats", "Статистика", Icons.Outlined.BarChart),
        Tab("home", "Главная", Icons.Outlined.Home),
        Tab("scanner", "Запустить", Icons.Outlined.PlayArrow),
        Tab("profile", "Профиль", Icons.Outlined.PersonOutline)
    )

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Night, surface = PanelStrong, primary = Ice,
            onBackground = White, onSurface = White
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF07152B), Night, Color(0xFF02040A)))
            )
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = { BottomBar(nav, tabs) }
            ) { padding ->
                NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                    composable("home") { HomeScreen(nav) }
                    composable("help") { BasicScreen("Информация", Icons.Outlined.HelpOutline) }
                    composable("stats") { BasicScreen("Статистика", Icons.Outlined.BarChart) }
                    composable("scanner") { BasicScreen("Запустить", Icons.Outlined.PlayArrow) }
                    composable("profile") { ProfileScreen(nav) }
                    composable("about") { BasicScreen("ETERNITY 0.03", Icons.Outlined.AcUnit) }
                    composable("add_script") { BasicScreen("Добавить скрипт", Icons.Outlined.Add) }
                    composable("leaders") { BasicScreen("Лидеры", Icons.Outlined.EmojiEvents) }
                    composable("settings") { BasicScreen("Настройки", Icons.Outlined.Settings) }
                    composable("appearance") { BasicScreen("Внешний вид", Icons.Outlined.Palette) }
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
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 7.dp, bottom = 10.dp)
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(Color(0xE8173152), Color(0xF0061226))))
            .border(1.dp, StrokeBlue.copy(alpha = .8f), RoundedCornerShape(19.dp))
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val selected = current == tab.route
            val isHome = tab.route == "home"
            Column(
                Modifier.weight(if (isHome) 1.18f else 1f)
                    .clip(RoundedCornerShape(if (isHome) 15.dp else 13.dp))
                    .background(
                        if (selected && isHome) Brush.verticalGradient(listOf(Color(0xFF167FE0), Color(0xFF0750A0)))
                        else if (selected) Brush.verticalGradient(listOf(Color(0x663B9DFF), Color(0x33206AB5)))
                        else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable { nav.navigate(tab.route) { launchSingleTop = true } }
                    .padding(vertical = if (isHome) 7.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    tab.icon, null,
                    tint = if (selected) Color.White else Muted,
                    modifier = Modifier.size(if (isHome) 27.dp else 21.dp)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    tab.label,
                    color = if (selected) Color.White else Muted,
                    fontSize = if (isHome) 9.sp else 8.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Header { nav.navigate("about") } }
        item { MainActionCard(Icons.Outlined.PlayArrow, "Запустить") { nav.navigate("scanner") } }
        item { ActionCard(Icons.Outlined.Add, "Добавить скрипт") { nav.navigate("add_script") } }
        item { ActionCard(Icons.Outlined.BarChart, "Статистика") { nav.navigate("stats") } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                SnowflakesCard(Modifier.weight(1f), 0)
                LeadersCard(Modifier.weight(1f)) { nav.navigate("leaders") }
            }
        }
    }
}

@Composable
private fun Header(onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(78.dp).clip(RoundedCornerShape(15.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xF0122D50), Color(0xD9081930), Color(0xF0122D50))))
            .border(1.dp, Brush.horizontalGradient(listOf(Color(0xFF176DB5), Color(0x663B9DFF), Color(0xFF176DB5))), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF14518A), Color(0xFF07172D)))),
                contentAlignment = Alignment.Center
            ) { SnowflakeMark(Modifier.size(35.dp)) }
            Text(
                "v 1.0", color = Ice, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF0B2542)).padding(horizontal = 9.dp, vertical = 7.dp)
            )
        }
        Text(
            "ETERNITY 0.03", color = White, fontSize = 19.sp,
            fontWeight = FontWeight.Black, letterSpacing = .35.sp, maxLines = 1
        )
    }
}

@Composable
private fun SnowflakeMark(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = center
        val radius = size.minDimension * .44f
        val mainWidth = size.minDimension * .075f
        for (i in 0 until 6) {
            val angle = Math.toRadians(i * 60.0 - 90.0)
            val ux = cos(angle).toFloat()
            val uy = sin(angle).toFloat()
            val end = Offset(c.x + ux * radius, c.y + uy * radius)
            drawLine(Ice, c, end, strokeWidth = mainWidth, cap = StrokeCap.Round)
            val branchStart = radius * .43f
            val branchLength = radius * if (i % 2 == 0) .29f else .23f
            for (side in listOf(-1f, 1f)) {
                val bx = c.x + ux * branchStart
                val by = c.y + uy * branchStart
                val branchAngle = angle + Math.toRadians(48.0) * side
                val branchEnd = Offset(
                    bx + cos(branchAngle).toFloat() * branchLength,
                    by + sin(branchAngle).toFloat() * branchLength
                )
                drawLine(Ice, Offset(bx, by), branchEnd, strokeWidth = mainWidth * .72f, cap = StrokeCap.Round)
            }
        }
        drawCircle(Color(0xFFBCE7FF), radius = size.minDimension * .055f, center = c)
    }
}

@Composable
private fun MainActionCard(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(86.dp).clip(RoundedCornerShape(15.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF126CC0), Color(0xFF0B315C), Color(0xCC0A1D35))))
            .border(1.dp, Color(0xFF258DEB), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick).padding(horizontal = 17.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color(0x553EA7FF)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(31.dp))
        }
        Spacer(Modifier.width(15.dp))
        Text(title, color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight, null, tint = Ice, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun ActionCard(icon: ImageVector, title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xC9142C49), Color(0xD908192E))))
            .border(1.dp, StrokeBlue.copy(alpha = .85f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(43.dp).clip(RoundedCornerShape(11.dp)).background(Color(0xFF0E345B)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Ice, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(title, color = White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SnowflakesCard(modifier: Modifier, count: Int) {
    Row(
        modifier.height(72.dp).clip(RoundedCornerShape(14.dp))
            .background(Panel).border(1.dp, StrokeBlue.copy(alpha = .75f), RoundedCornerShape(14.dp)).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FallingSnowIcon(Modifier.size(29.dp))
        Spacer(Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Снежинки", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            Text(count.toString(), color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FallingSnowIcon(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val points = listOf(Offset(size.width * .28f, size.height * .25f), Offset(size.width * .72f, size.height * .42f), Offset(size.width * .42f, size.height * .76f))
        points.forEachIndexed { index, p ->
            val r = size.minDimension * if (index == 1) .12f else .09f
            drawCircle(Ice, r, p)
            drawLine(Ice.copy(alpha = .8f), Offset(p.x, p.y + r * 1.7f), Offset(p.x - 2.dp.toPx(), p.y + r * 3f), 1.3.dp.toPx(), StrokeCap.Round)
        }
    }
}

@Composable
private fun LeadersCard(modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(72.dp).clip(RoundedCornerShape(14.dp))
            .background(Panel).border(1.dp, StrokeBlue.copy(alpha = .75f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Outlined.EmojiEvents, null, tint = Ice, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(8.dp))
        Text("Лидеры", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ProfileScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text("Профиль", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        ActionCard(Icons.Outlined.Settings, "Настройки") { nav.navigate("settings") }
        ActionCard(Icons.Outlined.Palette, "Внешний вид") { nav.navigate("appearance") }
        ActionCard(Icons.Outlined.Info, "О приложении") { nav.navigate("about") }
    }
}

@Composable
private fun BasicScreen(title: String, icon: ImageVector) {
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = Ice, modifier = Modifier.size(27.dp))
            Text(title, color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.fillMaxWidth().height(105.dp).clip(RoundedCornerShape(15.dp))
                .background(Panel).border(1.dp, StrokeBlue, RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center
        ) { Text(title, color = Muted, fontSize = 15.sp) }
    }
}
