package com.eternity.app

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController

internal class DemoEconomy(private val prefs: SharedPreferences) {
    var state by mutableStateOf(EconomyState(prefs.getInt("balance", 0).coerceIn(0, 50),
        prefs.getInt("earned", 0).coerceIn(0, 50), prefs.getBoolean("claimed", false),
        prefs.getStringSet("owned", emptySet())?.toSet() ?: emptySet()))
        private set
    private fun update(next: EconomyState) {
        if (next == state) return
        state = next
        prefs.edit().putInt("balance", next.balance).putInt("earned", next.earned)
            .putBoolean("claimed", next.demoClaimed).putStringSet("owned", next.owned).apply()
    }
    fun claim() = update(EconomyModel.claimDemo(state))
    fun purchase(id: String) = update(EconomyModel.purchase(state, id))
}
internal val LocalEconomy = staticCompositionLocalOf<DemoEconomy?> { null }
private val Ice = Color(0xFF8FD9FF)
private val Gold = Color(0xFFFFCE70)
private val Iron = Color(0xFFB8C2D0)

@Composable
private fun EconomyCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = LocalPalette.current; val shape = RoundedCornerShape(16.dp)
    Column(modifier.fillMaxWidth().clip(shape).background(p.panel).border(1.dp, p.border, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}
@Composable
private fun DemoLabel(text: String = "ДЕМО · сервер не подключён") {
    val p = LocalPalette.current
    Text(text, color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
}
@Composable
private fun Balance(value: Int, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(Icons.Outlined.AcUnit, null, tint = p.snowflake, modifier = Modifier.size(19.dp))
        Text(value.toString(), color = p.text, fontSize = 19.sp, fontWeight = FontWeight.Black)
    }
}
@Composable
private fun ProgressTrack(progress: Float, color: Color, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Box(modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(8.dp)).background(p.border.copy(alpha = .35f))) {
        if (progress > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(progress.coerceIn(0f, 1f)).background(color, RoundedCornerShape(8.dp)))
    }
}
@Composable
internal fun GloryScreen(nav: NavHostController) {
    val p = LocalPalette.current; val economy = LocalEconomy.current ?: return; val state = economy.state
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PageHeader("ETERNITY", Icons.Outlined.AcUnit) { nav.popBackStack() }
        Row(Modifier.fillMaxWidth().background(p.panel2, RoundedCornerShape(12.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Путь славы", "Магазин").forEachIndexed { index, label ->
                Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(if (tab == index) p.accent.copy(alpha = .22f) else Color.Transparent)
                    .clickable { tab = index }.padding(12.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (tab == index) p.text else p.muted, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (tab == 0) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item {
                    EconomyCard {
                        DemoLabel()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Ледяной путь", color = p.text, fontSize = 23.sp, fontWeight = FontWeight.Black)
                                Text("${state.earned} / 1000 снежинок", color = p.muted, fontSize = 12.sp)
                            }
                            SnowflakeMark(Modifier.size(46.dp))
                        }
                        ProgressTrack(state.earned / 1000f, p.accent2)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Доступный баланс", color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f)); Balance(state.balance)
                        }
                    }
                }
                items(EconomyModel.milestones, key = { it }) { threshold ->
                    MilestoneRow(threshold, state.earned, threshold == 1000)
                }
            }
        } else {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
                item { EconomyCard { DemoLabel("ДЕМО · покупки только для предпросмотра"); Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Твой баланс", color = p.text, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Balance(state.balance)
                } } }
                items(EconomyModel.items, key = { it.id }) { item ->
                    val owned = item.id in state.owned
                    EconomyCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val color = when (item.id) { "badge" -> Ice; "frame" -> Color(0xFF80D6BC); else -> Gold }
                            val icon = when (item.id) { "badge" -> Icons.Outlined.AcUnit; "frame" -> Icons.Outlined.Star; else -> Icons.Outlined.EmojiEvents }
                            Box(Modifier.size(58.dp).background(color.copy(alpha = .13f), RoundedCornerShape(14.dp)).border(1.dp, color.copy(alpha = .5f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = color, modifier = Modifier.size(30.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(item.name, color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(item.description, color = p.muted, fontSize = 12.sp)
                            }
                            Balance(item.price)
                        }
                        Button(onClick = { economy.purchase(item.id) }, enabled = !owned && state.balance >= item.price, modifier = Modifier.fillMaxWidth()) {
                            Text(if (owned) "Куплено в демо" else if (state.balance < item.price) "Недостаточно снежинок" else "Купить в демо")
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun MilestoneRow(threshold: Int, earned: Int, final: Boolean) {
    val p = LocalPalette.current; val reached = earned >= threshold
    val color = if (reached) p.accent2 else p.muted
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(36.dp).background(color.copy(alpha = .12f), RoundedCornerShape(12.dp)).border(1.dp, color.copy(alpha = .55f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AcUnit, null, tint = color, modifier = Modifier.size(21.dp))
            }
            Text(threshold.toString(), color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            if (!final) Box(Modifier.height(15.dp).width(2.dp).background(color.copy(alpha = .35f)))
        }
        EconomyCard(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(44.dp).background(color.copy(alpha = .12f), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                    Text("?", color = color, fontSize = 27.sp, fontWeight = FontWeight.Black)
                }
                Column(Modifier.weight(1f)) {
                    Text("Неизвестная награда", color = p.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(if (reached) "Рубеж достигнут" else "${(threshold - earned).coerceAtLeast(0)} до награды", color = p.muted, fontSize = 11.sp)
                }
                Icon(if (reached) Icons.Outlined.CheckCircle else Icons.Outlined.Lock, null, tint = color, modifier = Modifier.size(20.dp))
            }
        }
    }
}
@Composable
internal fun QuestsScreen(nav: NavHostController) {
    val p = LocalPalette.current; val economy = LocalEconomy.current ?: return; val state = economy.state
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { PageHeader("Квесты", Icons.Outlined.AcUnit) { nav.popBackStack() } }
        item { EconomyCard {
            DemoLabel(); Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Твой баланс", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Balance(state.balance)
            }
        } }
        item { EconomyCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SnowflakeMark(Modifier.size(43.dp)); Column(Modifier.weight(1f)) {
                    Text("Ежедневный вход", color = p.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("+50 снежинок за день", color = p.accent2, fontSize = 13.sp)
                }
            }
            Text("Сейчас доступна одна пробная награда. Ежедневный сброс и проверка времени появятся с сервером.", color = p.muted, fontSize = 12.sp)
            Button(onClick = economy::claim, enabled = !state.demoClaimed, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.demoClaimed) "Демо-награда получена" else "Получить 50 снежинок · демо")
            }
        } }
        item { Text("Ежедневные задания", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        item { QuestRow("Активный день", "Завершить 3 операции", 0, 3, 25) }
        item { QuestRow("Первый шаг", "Запустить сканер", 0, 1, 15) }
        item { Text("Еженедельные задания", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        item { QuestRow("Серия", "Войти в приложение 7 дней", 0, 7, 100) }
        item { Text("Постоянные задания", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        item { QuestRow("Начало пути", "Заработать 100 снежинок", state.earned, 100, 20) }
        item { DemoLabel("Задания — макеты. Начисления появятся после подключения сервера.") }
    }
}
@Composable
private fun QuestRow(title: String, detail: String, current: Int, target: Int, reward: Int) {
    val p = LocalPalette.current
    EconomyCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, color = p.text, fontWeight = FontWeight.Bold); Text(detail, color = p.muted, fontSize = 12.sp) }
            Balance(reward)
        }
        ProgressTrack(current.toFloat() / target, p.accent2)
        Text("$current / $target · недоступно", color = p.muted, fontSize = 11.sp)
    }
}
private data class DemoRank(val name: String, val score: Int)
private val exampleRanks = listOf(DemoRank("Демо 01", 1000), DemoRank("Демо 02", 950), DemoRank("Демо 03", 850), DemoRank("Демо 04", 720), DemoRank("Демо 05", 600), DemoRank("Демо 06", 410), DemoRank("Демо 07", 280))
@Composable
internal fun LeadersScreen(nav: NavHostController) {
    val p = LocalPalette.current; val state = LocalEconomy.current?.state ?: EconomyState()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 17.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { PageHeader("Рейтинг", Icons.Outlined.EmojiEvents) { nav.popBackStack() } }
        item { EconomyCard {
            Text("Глобальная таблица лидеров", color = p.text, fontSize = 18.sp, fontWeight = FontWeight.Black)
            DemoLabel("Пример оформления · не реальные пользователи")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Podium(2, exampleRanks[1], Gold, Icons.Outlined.Star, Modifier.weight(1f), 120)
                Podium(1, exampleRanks[0], Ice, Icons.Outlined.Diamond, Modifier.weight(1f), 145)
                Podium(3, exampleRanks[2], Iron, Icons.Outlined.Shield, Modifier.weight(1f), 108)
            }
        } }
        items(exampleRanks.drop(3), key = { it.name }) { player ->
            EconomyCard { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text((exampleRanks.indexOf(player) + 1).toString(), color = p.muted, fontWeight = FontWeight.Bold, modifier = Modifier.width(24.dp))
                Icon(Icons.Outlined.PersonOutline, null, tint = p.accent2)
                Text(player.name, color = p.text, modifier = Modifier.weight(1f), fontSize = 14.sp); Balance(player.score)
            } }
        }
        item { EconomyCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text("Твоя позиция · —", color = p.text, fontWeight = FontWeight.Bold); Text("Заработано в демо", color = p.muted, fontSize = 12.sp) }
                Balance(state.earned)
            }
            DemoLabel("Реальный рейтинг появится после подключения сервера")
        } }
    }
}
@Composable
private fun Podium(rank: Int, player: DemoRank, color: Color, icon: ImageVector, modifier: Modifier, height: Int) {
    val p = LocalPalette.current; val shape = RoundedCornerShape(13.dp)
    Box(modifier.height(height.dp).clip(shape).background(Brush.verticalGradient(listOf(color.copy(alpha = .24f), p.panel2))).border(1.dp, color.copy(alpha = .72f), shape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height * .28f)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .35f), Color.Transparent), center = center, radius = size.width * .53f), radius = size.width * .53f, center = center)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(icon, null, tint = color, modifier = Modifier.size(if (rank == 1) 30.dp else 22.dp))
            Text("#$rank", color = color, fontSize = 20.sp, fontWeight = FontWeight.Black)
            Text(player.name, color = p.text, fontSize = 11.sp, maxLines = 1)
            Text("${player.score} ❄", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
