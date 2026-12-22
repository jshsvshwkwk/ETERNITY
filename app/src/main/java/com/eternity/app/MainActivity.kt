package com.eternity.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import kotlin.math.cos
import kotlin.math.sin

internal data class Palette(
    val name: String, val bg: Color, val panel: Color, val panel2: Color,
    val accent: Color, val accent2: Color, val text: Color, val muted: Color, val border: Color,
    val runButton: Color = accent, val addButton: Color = accent, val statsButton: Color = accent,
    val icon: Color = accent2, val snowflake: Color = accent2, val active: Color = accent,
    val glow: Color = accent, val glowStrength: Float = .18f,
    val snowflakesButton: Color = panel, val leadersButton: Color = panel, val navButton: Color = accent, val navIcon: Color = accent2
)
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
    Palette("Голубая", Color(0xFF061018), Color(0xE0132C3B), Color(0xFF0B202C), Color(0xFF29B9E8), Color(0xFF9CEBFF), Color(0xFFF2FCFF), Color(0xFFA6C9D4), Color(0x6652C5E8)),
    Palette("Оранжевая", Color(0xFF160B04), Color(0xE0351D0B), Color(0xFF281407), Color(0xFFFF861F), Color(0xFFFFC078), Color(0xFFFFF7EF), Color(0xFFD6B69A), Color(0x66FF8A32))
)
private val ExtraPresets = listOf(
    Triple("Изумруд", 0xFF18B981.toInt(), 0xFF8BF0C8.toInt()),
    Triple("Ледяной", 0xFF38BDF8.toInt(), 0xFFBAE6FD.toInt()),
    Triple("Аметист", 0xFFA78BFA.toInt(), 0xFFE9D5FF.toInt()),
    Triple("Неон", 0xFFB7F000.toInt(), 0xFFE5FF8A.toInt()),
    Triple("Киберпанк", 0xFFFF3CAC.toInt(), 0xFF784BA0.toInt()),
    Triple("Лаванда", 0xFF9B8AFB.toInt(), 0xFFD8CCFF.toInt()),
    Triple("Бирюза", 0xFF14B8A6.toInt(), 0xFF99F6E4.toInt()),
    Triple("Рубин", 0xFFE11D48.toInt(), 0xFFFFA3B5.toInt()),
    Triple("Сапфир", 0xFF2563EB.toInt(), 0xFF93C5FD.toInt()),
    Triple("Медь", 0xFFB87333.toInt(), 0xFFF2C08B.toInt()),
    Triple("Золото", 0xFFD4A017.toInt(), 0xFFFFE08A.toInt()),
    Triple("Мята", 0xFF34D399.toInt(), 0xFFA7F3D0.toInt()),
    Triple("Космос", 0xFF6366F1.toInt(), 0xFFC4B5FD.toInt()),
    Triple("Закат", 0xFFFB7185.toInt(), 0xFFFDBA74.toInt()),
    Triple("Арктика", 0xFF0EA5E9.toInt(), 0xFFA5F3FC.toInt()),
    Triple("Графит", 0xFF64748B.toInt(), 0xFFCBD5E1.toInt()),
    Triple("Лайм", 0xFF84CC16.toInt(), 0xFFD9F99D.toInt()),
    Triple("Индиго", 0xFF4F46E5.toInt(), 0xFFA5B4FC.toInt()),
    Triple("Коралловый", 0xFFFF6B6B.toInt(), 0xFFFFB4A2.toInt()),
    Triple("Морская глубина", 0xFF0F766E.toInt(), 0xFF5EEAD4.toInt())
)
private fun makePreset(name: String, main: Int, light: Int): Palette {
    val accent = Color(main)
    val secondary = Color(light)
    return Palette(
        name, Color(0xFF07111D), Color(0xE0152638), Color(0xFF0C1B2B),
        accent, secondary, Color(0xFFF4F8FC), Color(0xFFA8B8C8),
        accent.copy(alpha = .38f),
        runButton = accent, addButton = secondary.copy(alpha = .92f),
        statsButton = accent.copy(red = (accent.red * .78f).coerceIn(0f,1f), green = (accent.green * .78f).coerceIn(0f,1f), blue = (accent.blue * .78f).coerceIn(0f,1f)),
        icon = secondary, snowflake = secondary, active = accent, glow = accent,
        snowflakesButton = Color(0xFF10263A), leadersButton = Color(0xFF132238),
        navButton = accent, navIcon = secondary
    )
}
private val AllPresets = Presets + ExtraPresets.map { makePreset(it.first, it.second, it.third) }
internal fun overlayPalette(context: Context): Palette {
    val prefs = context.getSharedPreferences("eternity_theme", Context.MODE_PRIVATE)
    val base = AllPresets.firstOrNull { it.name == prefs.getString("palette", DefaultPalette.name) } ?: DefaultPalette
    fun color(key: String, fallback: Color): Color = if (prefs.contains("color_$key")) Color(prefs.getInt("color_$key", fallback.toArgb())) else fallback
    return base.copy(panel=color("Панели",base.panel), panel2=color("Карточки",base.panel2), text=color("Основной текст",base.text), muted=color("Дополнительный текст",base.muted), accent2=color("Иконки",base.accent2), snowflake=color("Снежинки",base.snowflake), accent=color("Активные элементы",base.accent), border=color("Границы",base.border))
}
internal val LocalPalette = staticCompositionLocalOf { DefaultPalette }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Request the highest refresh rate without switching physical resolution.
        val d=windowManager.defaultDisplay
        val mode=d.mode
        val best=d.supportedModes.filter{it.physicalWidth==mode.physicalWidth&&it.physicalHeight==mode.physicalHeight}.maxOfOrNull{it.refreshRate}
        if(best!=null)window.attributes=window.attributes.apply{preferredRefreshRate=best}
        setContent { EternityApp(this) }
    }
}
private data class Tab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

@Composable
fun EternityApp(context: Context) {
    val prefs = remember { context.getSharedPreferences("eternity_theme", Context.MODE_PRIVATE) }
    var paletteName by remember { mutableStateOf(prefs.getString("palette", DefaultPalette.name) ?: DefaultPalette.name) }
    val keys = remember { listOf("Фон приложения", "Панели", "Карточки", "Кнопка «Запустить»", "Кнопка «Добавить скрипт»", "Кнопка «Статистика»", "Основной текст", "Дополнительный текст", "Иконки", "Снежинки", "Границы", "Активные элементы", "Свечение", "Кнопка «Снежинки»", "Кнопка «Лидеры»", "Кнопки хотбара", "Иконки хотбара") }
        val overrides = remember { mutableStateMapOf<String, Color>().apply { keys.forEach { key -> prefs.getInt("color_$key", 0).takeIf { it != 0 }?.let { put(key, Color(it)) } } } }
    var glowStrength by remember { mutableFloatStateOf(prefs.getFloat("glow_strength", .18f)) }
    var glowSize by remember { mutableFloatStateOf(prefs.getFloat("glow_size", .45f)) }
    var themeOpacity by remember { mutableFloatStateOf(prefs.getFloat("theme_opacity", 1f)) }
    var activeIntensity by remember { mutableFloatStateOf(prefs.getFloat("active_intensity", .75f)) }
    val base = AllPresets.firstOrNull { it.name == paletteName } ?: DefaultPalette
    val palette = remember(base, overrides.toMap(), glowStrength, glowSize, themeOpacity, activeIntensity) {
        base.copy(
            bg = overrides["Фон приложения"] ?: base.bg,
            panel = (overrides["Панели"] ?: base.panel).copy(alpha = (overrides["Панели"] ?: base.panel).alpha * themeOpacity),
            panel2 = (overrides["Карточки"] ?: base.panel2).copy(alpha = (overrides["Карточки"] ?: base.panel2).alpha * themeOpacity),
            runButton = overrides["Кнопка «Запустить»"] ?: base.runButton,
            addButton = overrides["Кнопка «Добавить скрипт»"] ?: base.addButton,
            statsButton = overrides["Кнопка «Статистика»"] ?: base.statsButton,
            text = overrides["Основной текст"] ?: base.text,
            muted = overrides["Дополнительный текст"] ?: base.muted,
            icon = overrides["Иконки"] ?: base.icon,
            snowflake = overrides["Снежинки"] ?: base.snowflake,
            border = overrides["Границы"] ?: base.border,
            active = (overrides["Активные элементы"] ?: base.active).copy(alpha = activeIntensity),
            glow = overrides["Свечение"] ?: base.glow,
            snowflakesButton = overrides["Кнопка «Снежинки»"] ?: base.snowflakesButton,
            leadersButton = overrides["Кнопка «Лидеры»"] ?: base.leadersButton,
            navButton = overrides["Кнопки хотбара"] ?: base.navButton,
            navIcon = overrides["Иконки хотбара"] ?: base.navIcon,
            accent = overrides["Активные элементы"] ?: base.accent,
            accent2 = overrides["Иконки"] ?: base.accent2,
            glowStrength = glowStrength * glowSize
        )
    }
    val nav = rememberNavController()
    val snow = remember(prefs) { SnowController(prefs) }
    val weather = remember(prefs) { WeatherController(prefs) }
    val fps = remember(prefs) { FpsController(prefs) }
    val economy = remember(context) { DemoEconomy(context.getSharedPreferences("eternity_demo_economy", Context.MODE_PRIVATE)) }
    val tabs = remember { listOf(
        Tab("help", "Информация", Icons.Outlined.HelpOutline), Tab("settings", "Настройки", Icons.Outlined.Settings),
        Tab("home", "Главная", Icons.Outlined.Home), Tab("visual", "Визуал", Icons.Outlined.Palette), Tab("profile", "Профиль", Icons.Outlined.PersonOutline)
    ) }
    MaterialTheme(colorScheme = darkColorScheme(background = palette.bg, surface = palette.panel2, primary = palette.accent2, onBackground = palette.text, onSurface = palette.text)) {
        CompositionLocalProvider(LocalPalette provides palette, LocalSnowController provides snow,
            LocalWeather provides weather, LocalFps provides fps, LocalEconomy provides economy) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(palette.bg, palette.bg.copy(alpha = .96f), palette.bg)))) {
                Scaffold(containerColor = Color.Transparent, bottomBar = { BottomBar(nav, tabs) }) { padding ->
                    Box { NavHost(navController = nav, startDestination = "home", modifier = Modifier.padding(padding),
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None }) {
                        composable("home") { HomeScreen(nav) }
                        composable("help") { InformationScreen(nav) }
                        composable("settings") { TradeEditorScreen(nav, topLevel = true) }
                        composable("visual") { AppearanceScreen(nav, paletteName, overrides, glowStrength, glowSize, themeOpacity, activeIntensity,
                            onPreset = { paletteName = it; overrides.clear(); glowStrength = .18f; glowSize = .45f; themeOpacity = 1f; activeIntensity = .75f; prefs.edit().putString("palette", it).putFloat("glow_strength", .18f).putFloat("glow_size", .45f).putFloat("theme_opacity", 1f).putFloat("active_intensity", .75f).apply { keys.forEach { k -> remove("color_$k") } }.apply() },
                            onApply = { key, color -> overrides[key] = color; prefs.edit().putInt("color_$key", color.toArgb()).apply() },
                            onGlobal = { color ->
                                val generated = globalColors(color)
                                keys.forEach { k -> overrides[k] = generated[k] ?: color }
                                prefs.edit().apply { keys.forEach { k -> putInt("color_$k", (generated[k] ?: color).toArgb()) } }.apply()
                            },
                            onGlow = { glowStrength = it; prefs.edit().putFloat("glow_strength", it).apply() },
                            onGlowSize = { glowSize = it; prefs.edit().putFloat("glow_size", it).apply() },
                            onOpacity = { themeOpacity = it; prefs.edit().putFloat("theme_opacity", it).apply() },
                            onActive = { activeIntensity = it; prefs.edit().putFloat("active_intensity", it).apply() },
                            onReset = { paletteName = DefaultPalette.name; overrides.clear(); glowStrength = .18f; glowSize = .45f; themeOpacity = 1f; activeIntensity = .75f; prefs.edit().remove("palette").remove("glow_strength").remove("glow_size").remove("theme_opacity").remove("active_intensity").apply { keys.forEach { k -> remove("color_$k") } }.apply() }) }
                        composable("profile") { ProfileScreen(nav) }
                        composable("scanner") { TradeScriptsScreen(nav) }
                        composable("trade_editor") { TradeEditorScreen(nav) }
                        composable("trade_particles") { TradeParticlesScreen(nav) }
                        composable("add_script") { BasicScreen("Добавить скрипт", Icons.Outlined.Add, nav) }
                        composable("stats") { BasicScreen("Статистика", Icons.Outlined.BarChart, nav) }
                        composable("leaders") { LeadersScreen(nav) }
                        composable("glory") { GloryScreen(nav) }
                        composable("quests") { QuestsScreen(nav) }
                        composable("about") { AboutScreen(nav) }
                    }
                    }
                }
                GlobalSnowOverlay(snow, Modifier.matchParentSize())
                WeatherOverlay(weather, snow, Modifier.matchParentSize())
                FpsOverlay(fps, context as? android.app.Activity,
                    Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 15.dp, bottom = 22.dp))
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, tabs: List<Tab>) {
    val p = LocalPalette.current
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val activeTab = tabs.firstOrNull { it.route == currentRoute }
    val snowController = LocalSnowController.current
    SideEffect { snowController?.registry?.selectNavigation(activeTab?.let { "nav-${it.route}" }) }
    val selectedIndex = tabs.indexOfFirst { it.route == currentRoute }
        .let { if (it < 0) 2 else it }
    val position = remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    val trail = remember { mutableFloatStateOf(0f) }
    var dragIndex by remember { mutableIntStateOf(-1) }
    var dragging by remember { mutableStateOf(false) }
    val liveIndex = if (dragging && dragIndex >= 0) dragIndex else selectedIndex
    fun open(index: Int) {
        val route = tabs[index.coerceIn(0, tabs.lastIndex)].route
        if (route != nav.currentDestination?.route) {
            nav.navigate(route) {
                launchSingleTop = true
                popUpTo("home") { saveState = true }
                restoreState = true
            }
        }
    }
    val latestOpen by rememberUpdatedState<(Int) -> Unit> { open(it) }
    LaunchedEffect(selectedIndex, dragging) {
        if (!dragging) {
            androidx.compose.animation.core.animate(
                initialValue = position.floatValue,
                targetValue = selectedIndex.toFloat(),
                animationSpec = androidx.compose.animation.core.spring(dampingRatio = .9f, stiffness = 650f)
            ) { value, velocity ->
                if (!dragging) {
                    position.floatValue = value
                    trail.floatValue = (velocity * .018f).coerceIn(-.42f, .42f)
                }
            }
            if (!dragging) trail.floatValue = 0f
        }
    }
    val touchSlop = LocalViewConfiguration.current.touchSlop
    Box(
        Modifier.fillMaxWidth()
            .padding(start = 13.dp, end = 13.dp, top = 5.dp, bottom = 104.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(p.panel.copy(alpha = .96f), p.panel2.copy(alpha = .98f))))
            .border(1.dp, p.border, RoundedCornerShape(20.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp)
            .pointerInput(tabs.size, touchSlop) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var moved = false
                    var target = -1
                    var previous = down.position.x
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (event.changes.any { it.id != down.id && it.pressed }) break
                            if (!moved && kotlin.math.abs(change.position.x - down.position.x) > touchSlop) {
                                moved = true
                                dragging = true
                            }
                            if (moved && size.width > 0) {
                                val cell = size.width.toFloat() / tabs.size
                                val x = change.position.x.coerceIn(0f, size.width.toFloat() - .01f)
                                target = (x / cell).toInt().coerceIn(0, tabs.lastIndex)
                                position.floatValue = (x / cell - .5f).coerceIn(0f, tabs.lastIndex.toFloat())
                                trail.floatValue = ((x - previous) / cell).coerceIn(-.42f, .42f)
                                previous = x
                                if (dragIndex != target) dragIndex = target
                                change.consume()
                            }
                            if (!change.pressed) {
                                if (moved && target >= 0) latestOpen(target)
                                break
                            }
                        }
                    } finally {
                        dragging = false
                        dragIndex = -1
                    }
                }
            }
    ) {
        // Read continuous gesture/animation state in the draw phase, not composition/layout.
        Canvas(Modifier.matchParentSize()) {
            val cell = size.width / tabs.size
            val inset = 3.dp.toPx()
            val width = (cell - inset * 2).coerceAtLeast(1f)
            val height = size.height
            val radius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
            val x = position.floatValue * cell + inset
            val velocity = trail.floatValue
            val motion = kotlin.math.abs(velocity)
            if (motion > .008f) {
                for (i in 2 downTo 1) {
                    drawRoundRect(p.navButton.copy(alpha = .09f / i),
                        topLeft = Offset(x - velocity * cell * i * .65f, 0f),
                        size = androidx.compose.ui.geometry.Size(width, height), cornerRadius = radius)
                }
            }
            drawRoundRect(p.navButton.copy(alpha = (p.glowStrength + .07f).coerceIn(.07f, .65f)),
                topLeft = Offset(x, 0f), size = androidx.compose.ui.geometry.Size(width, height), cornerRadius = radius)
            drawRoundRect(p.active.copy(alpha = .48f), topLeft = Offset(x + .5f, .5f),
                size = androidx.compose.ui.geometry.Size((width - 1f).coerceAtLeast(1f), (height - 1f).coerceAtLeast(1f)),
                cornerRadius = radius, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEachIndexed { index, tab ->
                val selected = liveIndex == index
                Column(
                    Modifier.weight(1f).height(54.dp)
                        .snowLanding("nav-${tab.route}", active = currentRoute == tab.route)
                        .clickable { open(index) }.padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(tab.icon, contentDescription = tab.label, tint = if (selected) p.navIcon else p.muted,
                        modifier = Modifier.size(if (index == 2) 23.dp else 20.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(tab.label, color = if (selected) p.text else p.muted, fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1, softWrap = false, lineHeight = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(nav: NavHostController) {
    val p = LocalPalette.current
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 17.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Header { nav.navigate("glory") } }
        item { Spacer(Modifier.height(43.dp)) }
        item { ActionCard(Icons.Outlined.PlayArrow, "Запустить") { nav.navigate("scanner") } }
        item { ActionCard(Icons.Outlined.Add, "Добавить скрипт") { nav.navigate("add_script") } }
        item { ActionCard(Icons.Outlined.BarChart, "Статистика") { nav.navigate("stats") } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { SnowflakesCard(Modifier.weight(1f), LocalEconomy.current?.state?.balance ?: 0) { nav.navigate("quests") }; LeadersCard(Modifier.weight(1f)) { nav.navigate("leaders") } } }
    }
}

@Composable
private fun Header(onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.snowLanding("home-header").fillMaxWidth().height(76.dp).clip(RoundedCornerShape(13.dp)).background(Brush.horizontalGradient(listOf(p.panel, p.panel2, p.panel)))
        .border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 13.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(11.dp)).background(p.accent.copy(alpha = .15f)), contentAlignment = Alignment.Center) { SnowflakeMark(Modifier.size(34.dp)) }
            Text("v 1.0", color = p.accent2, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(p.accent.copy(alpha = .12f)).padding(horizontal = 8.dp, vertical = 6.dp))
        }
        Text("ETERNITY 0.03", color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = .3.sp)
    }
}

@Composable
internal fun SnowflakeMark(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Canvas(modifier) {
        val c = center; val radius = size.minDimension * .43f; val width = size.minDimension * .09f
        for (i in 0 until 6) {
            val a = Math.toRadians(i * 60.0 - 90.0); val ux = cos(a).toFloat(); val uy = sin(a).toFloat()
            drawLine(p.snowflake, c, Offset(c.x + ux * radius, c.y + uy * radius), width, StrokeCap.Round)
            val bx = c.x + ux * radius * .48f; val by = c.y + uy * radius * .48f
            for (side in listOf(-1f, 1f)) { val ba = a + Math.toRadians(43.0) * side; val len = radius * .31f; drawLine(p.snowflake, Offset(bx, by), Offset(bx + cos(ba).toFloat() * len, by + sin(ba).toFloat() * len), width * .78f, StrokeCap.Round) }
        }
        drawCircle(p.text, size.minDimension * .045f, c)
    }
}

@Composable
private fun ActionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val actionColor = when (title) { "Запустить" -> p.runButton; "Добавить скрипт" -> p.addButton; else -> p.statsButton }
    Row(Modifier.snowLanding("action-$title").fillMaxWidth().height(69.dp).clip(RoundedCornerShape(13.dp)).background(Brush.horizontalGradient(listOf(p.panel, actionColor.copy(alpha = .10f)))).border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(41.dp).clip(RoundedCornerShape(10.dp)).background(actionColor.copy(alpha = .20f)).border(1.dp, actionColor.copy(alpha = .45f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = actionColor, modifier = Modifier.size(23.dp)) }
        Spacer(Modifier.width(13.dp)); Text(title, color = p.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.ChevronRight, null, tint = p.muted, modifier = Modifier.size(21.dp))
    }
}

@Composable
private fun SnowflakesCard(modifier: Modifier, count: Int, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(modifier.snowLanding("snowflakes").height(69.dp).clip(RoundedCornerShape(13.dp)).background(p.snowflakesButton).border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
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
                drawLine(p.snowflake, Offset(c.x - dx * r, c.y - dy * r), Offset(c.x + dx * r, c.y + dy * r), size.minDimension * .045f, StrokeCap.Round)
                val tip = Offset(c.x + dx * r * .68f, c.y + dy * r * .68f)
                for (side in listOf(-1f, 1f)) { val ba = a + Math.toRadians(145.0) * side; drawLine(p.snowflake, tip, Offset(tip.x + cos(ba).toFloat() * r * .38f, tip.y + sin(ba).toFloat() * r * .38f), size.minDimension * .035f, StrokeCap.Round) }
            }
        }
    }
}

@Composable
private fun LeadersCard(modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(modifier.snowLanding("leaders").height(69.dp).clip(RoundedCornerShape(13.dp)).background(p.leadersButton).border(1.dp, p.border, RoundedCornerShape(13.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.EmojiEvents, null, tint = p.accent2, modifier = Modifier.size(26.dp)); Spacer(Modifier.width(8.dp)); Text("Рейтинг", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Icon(Icons.Outlined.ChevronRight, null, tint = p.muted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun AppearanceScreen(
    nav: NavHostController, paletteName: String, overrides: Map<String, Color>, glowStrength: Float,
    glowSize: Float, themeOpacity: Float, activeIntensity: Float,
    onPreset: (String) -> Unit, onApply: (String, Color) -> Unit, onGlobal: (Color) -> Unit,
    onGlow: (Float) -> Unit, onGlowSize: (Float) -> Unit, onOpacity: (Float) -> Unit,
    onActive: (Float) -> Unit, onReset: () -> Unit
) {
    val p = LocalPalette.current
    var innerTab by remember { mutableIntStateOf(0) }
    var editMode by remember { mutableIntStateOf(1) }
    var selectedKey by remember { mutableStateOf("Фон приложения") }
    var hex by remember { mutableStateOf(p.accent.toHex()) }
    var hue by remember { mutableFloatStateOf(281f) }
    var saturation by remember { mutableFloatStateOf(.63f) }
    var brightness by remember { mutableFloatStateOf(.84f) }
    val keys = listOf("Фон приложения", "Панели", "Карточки", "Кнопка «Запустить»", "Кнопка «Добавить скрипт»", "Кнопка «Статистика»", "Основной текст", "Дополнительный текст", "Иконки", "Снежинки", "Границы", "Активные элементы", "Свечение", "Кнопка «Снежинки»", "Кнопка «Лидеры»", "Кнопки хотбара", "Иконки хотбара")
    val swatches = listOf(Color(0xFFAA4FD5), Color(0xFF258BFF), Color(0xFFE53950), Color(0xFF20A765), Color(0xFFE0B52B), Color(0xFFFF861F), Color(0xFFE65A9C), Color(0xFF29B9E8), Color(0xFF8855E8), Color(0xFFFFFFFF), Color(0xFF777777), Color(0xFF151515), Color(0xFF8B5A2B), Color(0xFF00C2A8), Color(0xFFFFD1E8), Color(0xFF7C91FF))
    val preview = hex.toColorOrNull()
    fun updateHex(value: String) {
        hex = value
        value.toColorOrNull()?.let { color ->
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(color.toArgb(), hsv)
            hue = hsv[0]; saturation = hsv[1]; brightness = hsv[2]
        }
    }
    fun syncHexFromHsv() { hex = Color.hsv(hue, saturation, brightness).toHex() }
    fun currentElementColor(key: String): Color = overrides[key] ?: colorForKey(key, p)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 17.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { PageHeader("Визуал", Icons.Outlined.Palette) { nav.popBackStack() } }
        item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).padding(4.dp)) {
            listOf("Настройка", "Готовые цвета").forEachIndexed { i, label ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(11.dp)).background(if (innerTab == i) p.active.copy(alpha = .22f) else Color.Transparent).clickable { innerTab = i }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) { Text(label, color = if (innerTab == i) p.text else p.muted, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        } }
        if (innerTab == 1) {
            item { Text("Готовые цветовые темы", color = p.accent2, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            items(AllPresets.chunked(2)) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { preset ->
                        val selected = paletteName == preset.name && overrides.isEmpty()
                        PalettePresetCard(preset, selected, Modifier.weight(1f)) { onPreset(preset.name) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            item { Text("HEX-редактор", color = p.accent2, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
            item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).padding(4.dp)) {
                listOf("Поэлементно", "Глобально").forEachIndexed { i, label -> Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (editMode == i) p.active.copy(alpha = .2f) else Color.Transparent).clickable { editMode = i; updateHex(if (i == 0) currentElementColor(selectedKey).toHex() else p.accent.toHex()) }.padding(vertical = 11.dp), contentAlignment = Alignment.Center) { Text(label, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) } }
            } }
            if (editMode == 0) {
                item { Text("Выбери элемент", color = p.muted, fontSize = 12.sp) }
                items(keys) { key -> val selected = selectedKey == key
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (selected) p.active.copy(alpha = .12f) else p.panel).border(1.dp, if (selected) p.active else p.border, RoundedCornerShape(12.dp)).clickable { selectedKey = key; updateHex(currentElementColor(key).toHex()) }.padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(key, color = p.text, fontSize = 12.sp, modifier = Modifier.weight(1f)); Box(Modifier.size(27.dp).clip(RoundedCornerShape(8.dp)).background(currentElementColor(key)).border(1.dp, p.border, RoundedCornerShape(8.dp)))
                        if (selected) Icon(Icons.Outlined.Check, null, tint = p.accent2, modifier = Modifier.padding(start = 8.dp).size(17.dp))
                    }
                }
            }
            if (editMode == 1) {
                item { GlobalThemePreview(p, preview ?: p.accent) }
            }
            item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                Text(if (editMode == 0) "Настройка цвета · $selectedKey" else "Глобальная настройка · предпросмотр", color = p.text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    Box(Modifier.size(76.dp).clip(RoundedCornerShape(15.dp)).background(preview ?: p.panel2).border(1.dp, p.border, RoundedCornerShape(15.dp)))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        BasicTextField(value = hex, onValueChange = { updateHex(it.uppercase().filter { c -> c == '#' || c in '0'..'9' || c in 'A'..'F' }.take(7)) }, singleLine = true, textStyle = androidx.compose.ui.text.TextStyle(color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Bold), modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.bg).padding(14.dp), decorationBox = { inner -> if (hex.isEmpty()) Text("#RRGGBB", color = p.muted); inner() })
                        Text(if (preview != null) "Предпросмотр цвета" else "Введите HEX: #RRGGBB", color = if (preview != null) p.accent2 else Color(0xFFFF7777), fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(p.panel2).clickable { val c = Color(android.graphics.Color.rgb(kotlin.random.Random.nextInt(256), kotlin.random.Random.nextInt(256), kotlin.random.Random.nextInt(256))); updateHex(c.toHex()) }.padding(13.dp), contentAlignment = Alignment.Center) { Text("🎲 Случайный", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(p.panel2).clickable { updateHex(p.accent.toHex()) }.padding(13.dp), contentAlignment = Alignment.Center) { Text("↶ По умолчанию", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                }
                Text("Палитра", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    swatches.chunked(8).forEach { line -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) { line.forEach { swatch ->
                        Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(9.dp)).background(swatch).border(if (hex.equals(swatch.toHex(), true)) 3.dp else 1.dp, if (hex.equals(swatch.toHex(), true)) p.text else p.border, RoundedCornerShape(9.dp)).clickable { updateHex(swatch.toHex()) })
                    } } }
                }
                Text("Оттенок · ${hue.toInt()}°", color = p.text, fontSize = 12.sp)
                EternitySlider(value = hue, onValueChange = { hue = it; syncHexFromHsv() }, valueRange = 0f..360f, steps = 0)
                Text("Насыщенность · ${(saturation * 100).toInt()}%", color = p.text, fontSize = 12.sp)
                EternitySlider(value = saturation, onValueChange = { saturation = it; syncHexFromHsv() }, valueRange = 0f..1f, steps = 0)
                Text("Яркость · ${(brightness * 100).toInt()}%", color = p.text, fontSize = 12.sp)
                EternitySlider(value = brightness, onValueChange = { brightness = it; syncHexFromHsv() }, valueRange = 0f..1f, steps = 0)
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(if (preview != null) p.active else p.muted).clickable(enabled = preview != null) { preview?.let { if (editMode == 0) onApply(selectedKey, it) else onGlobal(it) } }.padding(15.dp), contentAlignment = Alignment.Center) { Text(if (editMode == 0) "Применить к элементу" else "Применить ко всему приложению", color = Color.White, fontWeight = FontWeight.Bold) }
            } }
            item { Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(18.dp)).padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Тонкая настройка эффектов", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                EffectSlider("Интенсивность свечения", glowStrength, onGlow)
                EffectSlider("Размер свечения", glowSize, onGlowSize)
                EffectSlider("Прозрачность темы", themeOpacity, onOpacity)
                EffectSlider("Яркость активных элементов", activeIntensity, onActive)
            } }
        }
        item { Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(12.dp)).clickable(onClick = onReset).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Outlined.RestartAlt, null, tint = p.accent2); Spacer(Modifier.width(10.dp)); Text("Сбросить все цвета и эффекты", color = p.text, fontWeight = FontWeight.SemiBold) } }
        if (innerTab == 0) {
            item(key = "fps-controls") { LocalFps.current?.let { FpsSettings(it) } }
            item(key = "particle-controls") {
                val snow = LocalSnowController.current
                val weather = LocalWeather.current
                if(snow!=null && weather!=null) ParticleSettingsPanel(snow,weather)
            }
        }
    }
}

@Composable
private fun PalettePresetCard(preset: Palette, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(modifier.clip(RoundedCornerShape(15.dp))
        .background(if (selected) p.active.copy(alpha = .13f) else p.panel)
        .border(if (selected) 1.5.dp else 1.dp, if (selected) p.active else p.border, RoundedCornerShape(15.dp))
        .clickable(onClick = onClick).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth().height(62.dp).clip(RoundedCornerShape(10.dp)).background(preset.bg).border(1.dp, preset.border, RoundedCornerShape(10.dp)).padding(7.dp)) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(preset.accent, preset.accent2, preset.panel, preset.text).forEach { color ->
                        Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color))
                    }
                }
                Box(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(4.dp)).background(preset.panel2).border(1.dp, preset.border, RoundedCornerShape(4.dp)))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(preset.name, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1)
            if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = p.accent2, modifier = Modifier.size(17.dp))
            else Text("Выбрать", color = p.muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun GlobalThemePreview(p: Palette, chosen: Color) {
    val generated = globalColors(chosen)
    val bg = generated["Фон приложения"] ?: p.bg
    val panel = generated["Панели"] ?: p.panel
    val card = generated["Карточки"] ?: p.panel2
    val mainAccent = generated["Кнопка «Запустить»"] ?: chosen
    val secondAccent = generated["Кнопка «Добавить скрипт»"] ?: p.accent2
    val thirdAccent = generated["Кнопка «Статистика»"] ?: p.active
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(panel)
        .border(1.dp, generated["Границы"] ?: p.border, RoundedCornerShape(17.dp)).padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Предпросмотр приложения", color = p.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(chosen.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Palette, null, tint = mainAccent, modifier = Modifier.size(19.dp))
            }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(bg).border(1.dp, mainAccent.copy(alpha = .45f), RoundedCornerShape(12.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("ETERNITY 0.03", color = mainAccent, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.AcUnit, null, tint = secondAccent, modifier = Modifier.size(18.dp))
            }
            listOf("Запустить", "Добавить скрипт", "Статистика").forEachIndexed { index, label ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(card).border(1.dp, secondAccent.copy(alpha = .30f), RoundedCornerShape(8.dp)).padding(horizontal = 9.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp)).background(if (index == 0) mainAccent else if (index == 1) secondAccent else thirdAccent))
                    Spacer(Modifier.width(8.dp)); Text(label, color = p.text, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.ChevronRight, null, tint = p.muted, modifier = Modifier.size(15.dp))
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(panel).padding(7.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf(Icons.Outlined.HelpOutline, Icons.Outlined.Settings, Icons.Outlined.Home, Icons.Outlined.Palette, Icons.Outlined.PersonOutline).forEachIndexed { index, icon -> Icon(icon, null, tint = if (index % 2 == 0) secondAccent else thirdAccent, modifier = Modifier.size(16.dp)) }
            }
        }
    }
}

@Composable
private fun EffectSlider(title: String, value: Float, onChange: (Float) -> Unit) {
    val p = LocalPalette.current
    var sliderValue by remember(value) { mutableFloatStateOf(value.coerceIn(0f, 1f)) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = p.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("${(sliderValue * 100).toInt()}%", color = p.accent2, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        EternitySlider(value = sliderValue, onValueChange = { sliderValue = it }, onValueChangeFinished = { onChange(sliderValue) }, valueRange = 0f..1f, steps = 0)
    }
}

private fun globalColors(seed: Color): Map<String, Color> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
    val h = hsv[0]
    val sat = hsv[1].coerceAtMost(.9f) // gray/white/black stay neutral
    fun c(hueShift: Float, s: Float, v: Float, alpha: Float = 1f) =
        Color.hsv((h + hueShift + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)).copy(alpha = alpha)
    return mapOf(
        "Фон приложения" to c(0f, sat * .65f, .065f),
        "Панели" to c(-8f, sat * .55f, .16f, .92f),
        "Карточки" to c(8f, sat * .5f, .12f),
        "Кнопка «Запустить»" to c(0f, sat, .88f),
        "Кнопка «Добавить скрипт»" to c(18f, sat * .8f, .72f),
        "Кнопка «Статистика»" to c(-18f, sat * .75f, .62f),
        "Основной текст" to Color(0xFFF4F7FC),
        "Дополнительный текст" to Color(0xFFACBBD0),
        "Иконки" to c(28f, sat * .55f, 1f),
        "Снежинки" to c(14f, sat * .3f, 1f),
        "Границы" to c(0f, sat * .72f, .8f, .42f),
        "Активные элементы" to c(0f, sat, .9f),
        "Свечение" to c(12f, sat, 1f, .85f),
        "Кнопка «Снежинки»" to c(-18f, sat * .55f, .18f),
        "Кнопка «Лидеры»" to c(30f, sat * .52f, .21f),
        "Кнопки хотбара" to c(0f, sat * .85f, .52f),
        "Иконки хотбара" to c(35f, sat * .5f, 1f)
    )
}

private fun colorForKey(key: String, p: Palette): Color = when (key) {
    "Фон приложения" -> p.bg; "Панели" -> p.panel; "Карточки" -> p.panel2
    "Кнопка «Запустить»" -> p.runButton; "Кнопка «Добавить скрипт»" -> p.addButton; "Кнопка «Статистика»" -> p.statsButton
    "Основной текст" -> p.text; "Дополнительный текст" -> p.muted; "Иконки" -> p.icon; "Снежинки" -> p.snowflake
    "Границы" -> p.border; "Активные элементы" -> p.active; "Свечение" -> p.glow
    "Кнопка «Снежинки»" -> p.snowflakesButton; "Кнопка «Лидеры»" -> p.leadersButton
    "Кнопки хотбара" -> p.navButton; "Иконки хотбара" -> p.navIcon; else -> p.accent
}

@Composable
private fun SettingsScreen(nav: NavHostController) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        PageHeader("Настройки", Icons.Outlined.Settings) { nav.popBackStack() }
        ActionCard(Icons.Outlined.Tune, "Настройки скрипта") { nav.navigate("trade_editor") }
        ActionCard(Icons.Outlined.Palette, "Настроить цвета") { nav.navigate("visual") }
        ActionCard(Icons.Outlined.Info, "О приложении") { nav.navigate("about") }
    }
}

@Composable
private fun InformationScreen(nav: NavHostController) {
    val p = LocalPalette.current
    val rows = deviceRows()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewport = maxHeight
        val density = LocalDensity.current
        var upperHeight by remember { mutableIntStateOf(0) }
        val measuredHeight = with(density) { upperHeight.toDp() }
        val cardHeight = if (upperHeight == 0) 164.dp
            else (viewport - 36.dp - 11.dp - measuredHeight).coerceAtLeast(164.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Column(Modifier.fillMaxWidth().onSizeChanged { upperHeight = it.height },
                verticalArrangement = Arrangement.spacedBy(11.dp)) {
                PageHeader("Информация", Icons.Outlined.HelpOutline) { nav.popBackStack() }
                InfoCard("Устройство", rows, p.text, p.muted, p.panel, p.border)
            }
            EternityInfoCard(Modifier.fillMaxWidth().height(cardHeight)) {
                nav.navigate("about") { launchSingleTop = true }
            }
        }
    }
}

@Composable
private fun EternityInfoCard(modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Box(modifier.clip(shape)
        .background(Brush.linearGradient(listOf(p.panel2, p.panel, p.accent.copy(alpha = .14f))))
        .border(1.dp, p.border, shape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        // Static orbital decoration: no animation, extra frame loop or blur layer.
        Canvas(Modifier.matchParentSize()) {
            val r = size.minDimension * .52f
            val c = Offset(size.width * .87f, size.height * .25f)
            for (i in 0..2) {
                drawCircle(p.accent2.copy(alpha = .07f + i * .015f), radius = r * (1f + i * .35f),
                    center = c, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
            for (i in 0..5) {
                val a = i * 1.0472f + .3f
                drawCircle(p.accent2.copy(alpha = .32f), radius = (if (i % 2 == 0) 2f else 1f).dp.toPx(),
                    center = Offset(c.x + cos(a) * r, c.y + sin(a) * r))
            }
        }
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(54.dp).clip(RoundedCornerShape(15.dp))
                .background(p.accent.copy(alpha = .13f)).border(1.dp, p.border, RoundedCornerShape(15.dp)),
                contentAlignment = Alignment.Center) {
                SnowflakeMark(Modifier.size(38.dp))
            }
            Text("ETERNITY", color = p.text, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("О приложении", color = p.accent2, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Outlined.ArrowForward, contentDescription = null, tint = p.accent2, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun AboutScreen(nav: NavHostController) {
    Column(Modifier.fillMaxSize().padding(18.dp)) {
        PageHeader("ETERNITY 0.03", Icons.Outlined.AcUnit) { nav.popBackStack() }
        // Intentionally empty: application information will be added later.
    }
}

@Composable
internal fun PageHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onBack: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(p.panel).border(1.dp, p.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
            Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад", tint = p.accent2)
        }
        Spacer(Modifier.width(5.dp))
        Icon(icon, contentDescription = null, tint = p.accent2, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(9.dp))
        Text(title, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProfileScreen(nav: NavHostController) {
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    val repository: ProfileRepository = remember { DemoProfileRepository() }
    val profile = remember(repository) { repository.profile() }
    val history = profile.history
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 14.dp, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { PageHeader("Профиль", Icons.Outlined.PersonOutline) { nav.popBackStack() } }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(p.panel, p.panel2)))
                    .border(1.dp, p.border, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(62.dp).clip(RoundedCornerShape(18.dp))
                        .background(p.accent.copy(alpha = .17f))
                        .border(1.dp, p.accent.copy(alpha = .5f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) { SnowflakeMark(Modifier.size(42.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(profile.username, color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Уровень ${profile.level}", color = p.accent2, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel)
                    .border(1.dp, p.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Данные аккаунта", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                ProfileInfoRow("HWID", profile.hwid, p, trailing = {
                    IconButton(onClick = { clipboard.setText(AnnotatedString(profile.hwid)) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Копировать HWID", tint = p.accent2, modifier = Modifier.size(18.dp))
                    }
                })
                ProfileInfoRow("Ключ выдан", profile.keyIssued, p)
                ProfileInfoRow("Снежинки", LocalEconomy.current?.state?.balance?.toString() ?: profile.snowflakes, p)
                ProfileInfoRow("Место в рейтинге", profile.leaderboardPosition, p)
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel)
                    .border(1.dp, p.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Подписка", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text(profile.subscriptionStatus, color = p.accent2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Осталось дней", color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    Text(profile.subscriptionDaysLeft, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)).background(p.panel2))
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel)
                    .border(1.dp, p.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("История подписок", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Icon(Icons.Outlined.History, contentDescription = null, tint = p.accent2, modifier = Modifier.size(20.dp))
                }
                history.forEachIndexed { index, item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(9.dp)).background(p.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = p.accent2, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Подписка ${index + 1}", color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("Период: ${item.period} · ${item.price}", color = p.muted, fontSize = 10.sp)
                        }
                        Text(item.status, color = p.accent2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (index != history.lastIndex) Divider(color = p.border.copy(alpha = .55f))
                }
            }
        }
        item {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel)
                    .border(1.dp, p.border, RoundedCornerShape(16.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Активность", color = p.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(p.accent.copy(alpha = .14f)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.BarChart, contentDescription = null, tint = p.accent2, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text("Сейчас трейдят", color = p.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text(profile.activeTraders, color = p.accent2, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String,
    p: Palette,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = p.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        if (trailing != null) trailing()
    }
}

@Composable
private fun BasicScreen(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, nav: NavHostController) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PageHeader(title, icon) { nav.popBackStack() }
        Box(Modifier.fillMaxWidth().height(105.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp, p.border, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = p.accent2, modifier = Modifier.size(30.dp))
        }
    }
}

private fun Color.toHex(): String = "#%06X".format((toArgb() and 0x00FFFFFF))

private fun String.toColorOrNull(): Color? = try { val value = removePrefix("#"); if (value.length != 6) null else Color(android.graphics.Color.parseColor("#$value")) } catch (_: Exception) { null }
private fun Color.lighten(): Color = Color(red = (red + 1f) / 2f, green = (green + 1f) / 2f, blue = (blue + 1f) / 2f, alpha = alpha)
