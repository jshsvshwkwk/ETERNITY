package com.eternity.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class Palette(val name: String, val bg: Color, val panel: Color, val panel2: Color, val accent: Color, val accent2: Color, val text: Color, val muted: Color, val border: Color)
private val DefaultPalette = Palette("Eternity Blue", Color(0xFF030712), Color(0xD9102035), Color(0xF00B1728), Color(0xFF258BFF), Color(0xFF79C9FF), Color(0xFFF4F8FF), Color(0xFF9BB0C8), Color(0x663B8BD0))
private val Presets = listOf(
    DefaultPalette,
    Palette("Чёрная", Color(0xFF050505), Color(0xE0181818), Color(0xFF101010), Color(0xFF777777), Color(0xFFE0E0E0), Color(0xFFF7F7F7), Color(0xFF9A9A9A), Color(0x66777777)),
    Palette("Белая", Color(0xFFF1F3F6), Color(0xEFFFFFFF), Color(0xFFFDFDFD), Color(0xFF4A647E), Color(0xFF24384C), Color(0xFF18212B), Color(0xFF66717D), Color(0x557A8DA0)),
    Palette("Серая", Color(0xFF17191D), Color(0xE02B2E34), Color(0xFF22252B), Color(0xFF9AA4B2), Color(0xFFD8DEE8), Color(0xFFF4F5F7), Color(0xFFA8ADB6), Color(0x667F8998)),
    Palette("Красная", Color(0xFF100607), Color(0xE02D1116), Color(0xFF200B10), Color(0xFFE53950), Color(0xFFFF8998), Color(0xFFFFF3F4), Color(0xFFD5AEB3), Color(0x66E53950)),
    Palette("Синяя", Color(0xFF050B18), Color(0xE0112445), Color(0xFF0A1930), Color(0xFF2868E8), Color(0xFF8CB8FF), Color(0xFFF3F7FF), Color(0xFFA2B5D2), Color(0x665B8DEB)),
    Palette("Жёлтая", Color(0xFF100E05), Color(0xE02B260E), Color(0xFF211C09), Color(0xFFE0B52B), Color(0xFFFFE58A), Color(0xFFFFFBEF), Color(0xFFC9BE9A), Color(0x66D5B64B)),
    Palette("Зелёная", Color(0xFF06100B), Color(0xE0122B1D), Color(0xFF0B2015), Color(0xFF20A765), Color(0xFF8CE6B5), Color(0xFFF1FFF7), Color(0xFFA2C7B2), Color(0x6655B985)),
    Palette("Коричневая", Color(0xFF100A07), Color(0xE02B1D15), Color(0xFF21150F), Color(0xFFAA7047), Color(0xFFE5B58D), Color(0xFFFFF7F0), Color(0xFFCBB5A5), Color(0x66B77C52)),
    Palette("Фиолетовая", Color(0xFF0C0715), Color(0xE0211538), Color(0xFF180F2A), Color(0xFF8855E8), Color(0xFFC5A6FF), Color(0xFFFAF5FF), Color(0xFFC0B0D5), Color(0x668D65DA)),
    Palette("Розовая", Color(0xFF12080F), Color(0xE02D1725), Color(0xFF21101B), Color(0xFFE65A9C), Color(0xFFFFB2D4), Color(0xFFFFF5FA), Color(0xFFD3AFC1), Color(0x66E66AA5)),
    Palette("Голубая", Color(0xFF061018), Color(0xE0132C3B), Color(0xFF0B202C), Color(0xFF29B9E8), Color(0xFF9CEBFF), Color(0xFFF2FCFF), Color(0xFFA6C9D4), Color(0x6652C5E8))
)
private val LocalPalette = staticCompositionLocalOf { DefaultPalette }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { EternityApp(this) } }
}
private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun EternityApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("eternity_theme", Context.MODE_PRIVATE) }
    var paletteName by remember { mutableStateOf(prefs.getString("palette", DefaultPalette.name) ?: DefaultPalette.name) }
    var customHex by remember { mutableStateOf(prefs.getString("hex", "") ?: "") }
    val base = Presets.firstOrNull { it.name == paletteName } ?: DefaultPalette
    val palette = remember(base, customHex) { customHex.toColorOrNull()?.let { base.copy(accent = it, accent2 = it.lighten()) } ?: base }
    val nav = rememberNavController()
    val tabs = listOf(
        Tab("help", "Информация", Icons.Outlined.HelpOutline),
        Tab("settings", "Настройки", Icons.Outlined.Settings),
        Tab("home", "Главная", Icons.Outlined.Home),
        Tab("visual", "Визуал", Icons.Outlined.Palette),
        Tab("profile", "Профиль", Icons.Outlined.PersonOutline)
    )
    MaterialTheme(colorScheme = darkColorScheme(background = palette.bg, surface = palette.panel2, primary = palette.accent2, onBackground = palette.text, onSurface = palette.text)) {
        CompositionLocalProvider(LocalPalette provides palette) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(palette.bg, palette.bg.copy(alpha = .94f), Color.Black)))) {
                Scaffold(containerColor = Color.Transparent, bottomBar = { BottomBar(nav, tabs) }) { padding ->
                    NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding)) {
                        composable("home") { HomeScreen(nav) }
                        composable("help") { BasicScreen("Информация", Icons.Outlined.HelpOutline) }
                        composable("settings") { SettingsScreen(nav) }
                        composable("visual") { AppearanceScreen(paletteName, customHex, { paletteName = it; customHex = ""; prefs.edit().putString("palette", it).putString("hex", "").apply() }, { customHex = it; prefs.edit().putString("hex", it).apply() }, { paletteName = DefaultPalette.name; customHex = ""; prefs.edit().putString("palette", DefaultPalette.name).putString("hex", "").apply() }) }
                        composable("profile") { ProfileScreen(nav) }
                        composable("scanner") { BasicScreen("Запустить", Icons.Outlined.PlayArrow) }
                        composable("add_script") { BasicScreen("Добавить скрипт", Icons.Outlined.Add) }
                        composable("stats") { BasicScreen("Статистика", Icons.Outlined.BarChart) }
                        composable("leaders") { BasicScreen("Лидеры", Icons.Outlined.EmojiEvents) }
                        composable("about") { BasicScreen("ETERNITY 0.03", Icons.Outlined.AcUnit) }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, tabs: List<Tab>) {
    val p = LocalPalette.current
    val backStack by nav.currentBackStackEntryAsState(); val current = backStack?.destination?.route
    var drag by remember { mutableFloatStateOf(0f) }
    val selectedIndex = tabs.indexOfFirst { it.route == current }.let { if (it < 0) 2 else it }
    fun open(index: Int) { val i = index.coerceIn(0, tabs.lastIndex); nav.navigate(tabs[i].route) { launchSingleTop = true; popUpTo("home") { saveState = true }; restoreState = true } }
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 5.dp)
        .clip(RoundedCornerShape(17.dp)).background(Brush.verticalGradient(listOf(p.panel, p.panel2)))
        .border(1.dp, p.border, RoundedCornerShape(17.dp)).pointerInput(selectedIndex) {
            detectHorizontalDragGestures(onDragEnd = { if (drag > 24f) open(selectedIndex - 1) else if (drag < -24f) open(selectedIndex + 1); drag = 0f }, onHorizontalDrag = { _, amount -> drag += amount })
        }.padding(horizontal = 4.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { index, tab ->
            val selected = selectedIndex == index; val home = index == 2
            Column(Modifier.weight(if (home) 1.12f else 1f).clip(RoundedCornerShape(12.dp))
                .background(if (selected) p.accent.copy(alpha = if (home) .27f else .16f) else Color.Transparent)
                .clickable { open(index) }.padding(vertical = if (home) 5.dp else 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(tab.icon, contentDescription = if (index == 0) "Информация" else tab.label, tint = if (selected) p.accent2 else p.muted, modifier = Modifier.size(if (home) 25.dp else 20.dp))
                Spacer(Modifier.height(2.dp)); Text(tab.label, color = if (selected) p.text else p.muted, fontSize = if (home) 9.sp else 8.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
            }
        }
    }
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    val p = LocalPalette.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Header { nav.navigate("about") } }
        item { Spacer(Modifier.height(9.dp)) }
        item { ActionCard(Icons.Outlined.PlayArrow, "Запустить") { nav.navigate("scanner") } }
        item { ActionCard(Icons.Outlined.Add, "Добавить скрипт") { nav.navigate("add_script") } }
        item { ActionCard(Icons.Outlined.BarChart, "Статистика") { nav.navigate("stats") } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SnowflakesCard(Modifier.weight(1f), 0); LeadersCard(Modifier.weight(1f)) { nav.navigate("leaders") } } }
    }
}

@Composable
private fun Header(onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(13.dp)).background(Brush.horizontalGradient(listOf(p.panel, p.panel2, p.panel)))
        .border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(11.dp)).background(p.accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) { SnowflakeMark(Modifier.size(34.dp)) }
            Text("v 1.0", color = p.accent2, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(p.accent.copy(alpha = .12f)).padding(horizontal = 8.dp, vertical = 6.dp))
        }
        Text("ETERNITY 0.03", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = .3.sp)
    }
}

@Composable
private fun SnowflakeMark(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier) {
        val c = center; val radius = size.minDimension * .43f; val width = size.minDimension * .09f
        for (i in 0 until 6) {
            val a = Math.toRadians(i * 60.0 - 90.0); val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
            drawLine(p.accent2, c, Offset(c.x + ux * radius, c.y + uy * radius), width, StrokeCap.Round)
            val bx = c.x + ux * radius * .48f; val by = c.y + uy * radius * .48f
            for (side in listOf(-1f, 1f)) { val ba = a + Math.toRadians(43.0) * side; val len = radius * .31f; drawLine(p.accent2, Offset(bx, by), Offset(bx + cos(ba).toFloat() * len, by + sin(ba).toFloat() * len), width * .78f, StrokeCap.Round) }
        }
        drawCircle(p.text, size.minDimension * .045f, c)
    }
}

@Composable
private fun ActionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().height(69.dp).clip(RoundedCornerShape(13.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(41.dp).clip(RoundedCornerShape(10.dp)).background(p.accent.copy(alpha = .13f)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = p.accent2, modifier = Modifier.size(23.dp)) }
        Spacer(Modifier.width(13.dp)); Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.ChevronRight, null, tint = p.muted, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun SnowflakesCard(modifier: Modifier, count: Int) {
    val p = LocalPalette.current
    Row(modifier.height(69.dp).clip(RoundedCornerShape(13.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(13.dp)).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        FallingSnowIcon(Modifier.size(31.dp)); Spacer(Modifier.width(8.dp)); Column { Text("Снежинки", color = p.muted, fontSize = 10.sp); Text(count.toString(), color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun FallingSnowIcon(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier) {
        val centers = listOf(Offset(size.width * .25f, size.height * .28f), Offset(size.width * .72f, size.height * .38f), Offset(size.width * .48f, size.height * .77f))
        centers.forEachIndexed { idx, c ->
            val r = size.minDimension * if (idx == 1) .25f else .19f
            for (arm in 0 until 6) {
                val a = Math.toRadians(arm * 60.0); val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
                drawLine(p.accent2, Offset(c.x - dx * r, c.y - dy * r), Offset(c.x + dx * r, c.y + dy * r), size.minDimension * .045f, StrokeCap.Round)
                val tip = Offset(c.x + dx * r * .68f, c.y + dy * r * .68f)
                for (side in listOf(-1f, 1f)) { val ba = a + Math.toRadians(145.0) * side; drawLine(p.accent2, tip, Offset(tip.x + cos(ba).toFloat() * r * .38f, tip.y + sin(ba).toFloat() * r * .38f), size.minDimension * .035f, StrokeCap.Round) }
            }
        }
    }
}

@Composable
private fun LeadersCard(modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(modifier.height(69.dp).clip(RoundedCornerShape(13.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.EmojiEvents, null, tint = p.accent2, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp)); Text("Лидеры", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.ChevronRight, null, tint = p.muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun AppearanceScreen(paletteName: String, customHex: String, onPreset: (String) -> Unit, onHex: (String) -> Unit, onReset: () -> Unit) {
    val p = LocalPalette.current
    var hex by remember(customHex) { mutableStateOf(customHex) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { Text("Внешний вид", color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
        item { Text("Цветовые палитры", color = p.accent2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        item { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) { Presets.forEach { preset ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (paletteName == preset.name && customHex.isBlank()) p.accent.copy(alpha = .12f) else p.panel).border(1.dp, if (paletteName == preset.name && customHex.isBlank()) p.accent else p.border, RoundedCornerShape(12.dp)).clickable { onPreset(preset.name) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { listOf(preset.bg, preset.panel, preset.accent, preset.accent2).forEach { Box(Modifier.size(23.dp).clip(RoundedCornerShape(7.dp)).background(it).border(1.dp, p.border, RoundedCornerShape(7.dp))) } }
                Spacer(Modifier.width(12.dp)); Text(preset.name, color = p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.weight(1f)); if (paletteName == preset.name && customHex.isBlank()) Icon(Icons.Outlined.CheckCircle, null, tint = p.accent2)
            }
        } } }
        item { Text("Свой цвет HEX", color = p.accent2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        item {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(13.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Укажи HEX основного акцентного цвета. Он применится к кнопкам, иконкам, выделениям и свечению.", color = p.muted, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(hex.toColorOrNull() ?: p.accent))
                    BasicTextField(value = hex, onValueChange = { hex = it.take(7).uppercase(); if (hex.toColorOrNull() != null) onHex(hex) }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = p.text, fontSize = 15.sp), modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(p.bg).padding(12.dp), decorationBox = { inner -> if (hex.isEmpty()) Text("#258BFF", color = p.muted); inner() })
                }
                Text(if (hex.isBlank() || hex.toColorOrNull() != null) "Цвет применён автоматически" else "Введи корректный код, например #258BFF", color = p.muted, fontSize = 11.sp)
            }
        }
        item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(12.dp)).clickable(onClick = onReset).padding(15.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.RestartAlt, null, tint = p.accent2); Spacer(Modifier.width(10.dp)); Text("Сбросить к исходной теме", color = p.text, fontWeight = FontWeight.SemiBold) } }
    }
}

@Composable
private fun SettingsScreen(nav: NavHostController) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text("Настройки", color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        ActionCard(Icons.Outlined.Palette, "Настроить цвета") { nav.navigate("visual") }
        ActionCard(Icons.Outlined.Info, "О приложении") { nav.navigate("about") }
    }
}

@Composable
private fun ProfileScreen(nav: NavHostController) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Text("Профиль", color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        ActionCard(Icons.Outlined.Settings, "Настройки") { nav.navigate("settings") }
        ActionCard(Icons.Outlined.Palette, "Визуал") { nav.navigate("visual") }
        ActionCard(Icons.Outlined.Info, "О приложении") { nav.navigate("about") }
    }
}

@Composable
private fun BasicScreen(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Icon(icon, null, tint = p.accent2, modifier = Modifier.size(27.dp)); Text(title, color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Bold) }
        Box(Modifier.fillMaxWidth().height(105.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text(title, color = p.muted, fontSize = 15.sp) }
    }
}

private fun String.toColorOrNull(): Color? = try { val value = removePrefix("#"); if (value.length != 6) null else Color(android.graphics.Color.parseColor("#$value")) } catch (_: Exception) { null }
private fun Color.lighten(): Color = Color(red = (red + 1f) / 2f, green = (green + 1f) / 2f, blue = (blue + 1f) / 2f, alpha = alpha)
