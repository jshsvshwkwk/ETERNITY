package com.eternity.app

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

private tailrec fun Context.findActivity():Activity? = when(this){
    is Activity -> this
    is ContextWrapper -> if(baseContext===this)null else baseContext.findActivity()
    else -> null
}

@Composable
private fun captureLauncher(onError: (String)->Unit): (String)->Unit {
    val c = LocalContext.current
    var mode by rememberSaveable { mutableStateOf("panel") }
    val result = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == Activity.RESULT_OK && data != null) {
            try {
                val i = Intent(c, TradeCaptureService::class.java).putExtra("code",r.resultCode).putExtra("data",data).putExtra("mode",mode)
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
                c.findActivity()?.moveTaskToBack(true)
            } catch (e: Exception) { onError(e.message ?: "Ошибка запуска") }
        } else onError("Захват экрана не разрешён")
    }
    return { requested ->
        if (Build.VERSION.SDK_INT < 26) onError("Требуется Android 8 или новее")
        else if (!Settings.canDrawOverlays(c)) {
            c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")))
            onError("Разреши показ поверх приложений")
        } else if (TradeCaptureService.live) {
            onError("Закрой действующую панель")
        } else {
            mode = requested
            try {
                val manager = c.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                val intent = if (Build.VERSION.SDK_INT >= 34) manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()) else manager.createScreenCaptureIntent()
                result.launch(intent)
            } catch(e:Exception) { onError(e.message ?: "Ошибка разрешения захвата") }
        }
    }
}

@Composable
private fun TradeHeader(title: String, nav: NavHostController) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.Outlined.ArrowBack,null,tint=p.accent2) }
        Text(title,color=p.text,fontSize=20.sp,fontWeight=FontWeight.Bold)
    }
}
@Composable
internal fun TradeScriptsScreen(nav: NavHostController) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val launch = captureLauncher { error = it }
    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TradeHeader("Запустить",nav)
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(p.panel2)
                .border(1.dp,p.border,RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp)
                        .background(p.accent2.copy(alpha=.12f), RoundedCornerShape(18.dp))
                        .border(1.dp,p.accent2.copy(alpha=.30f),RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) { SnowflakeMark(Modifier.size(32.dp)) }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("0.03 ETERNITY", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Быстрый вход в скрипт, мини-окно по центру и пипетка без лишнего мусора.", color = p.muted, fontSize = 12.sp, lineHeight = 16.sp)
                }
                Box(
                    Modifier.clip(RoundedCornerShape(12.dp))
                        .background(p.panel)
                        .border(1.dp,p.border,RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) { Text("script", color = p.accent2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Мини окно", "Пипетка", "Настройки").forEach { label ->
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(p.panel.copy(alpha=.95f))
                            .border(1.dp,p.border,RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) { Text(label, color = p.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium) }
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(p.accent2.copy(alpha=.14f))
                    .border(1.dp,p.accent2.copy(alpha=.40f), RoundedCornerShape(18.dp))
                    .clickable { open = true }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp)
                        .background(p.panel.copy(alpha=.96f), RoundedCornerShape(14.dp))
                        .border(1.dp,p.border,RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Outlined.PlayArrow, null, tint = p.accent2, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Открыть окно запуска", color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text("Быстрые действия для старта панели и перехода в настройку.", color = p.muted, fontSize = 11.sp)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
            }
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.panel)
                .border(1.dp,p.border,RoundedCornerShape(18.dp)).clickable{launch("picker")}.padding(14.dp),
            verticalAlignment=Alignment.CenterVertically
        ){
            Box(Modifier.size(44.dp).background(p.panel2,RoundedCornerShape(14.dp)).border(1.dp,p.border,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Colorize,null,tint=p.accent2)}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Text("Пипетка",color=p.text,fontWeight=FontWeight.SemiBold)
                Text("Открыть сразу без окна запуска",color=p.muted,fontSize=11.sp)
            }
            Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.panel)
                .border(1.dp,p.border,RoundedCornerShape(18.dp)).clickable{nav.navigate("trade_editor")}.padding(14.dp),
            verticalAlignment=Alignment.CenterVertically
        ){
            Box(Modifier.size(44.dp).background(p.panel2,RoundedCornerShape(14.dp)).border(1.dp,p.border,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Tune,null,tint=p.accent2)}
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)){
                Text("Настройки скрипта",color=p.text,fontWeight=FontWeight.SemiBold)
                Text("Координаты, лимиты, частицы и пресеты.",color=p.muted,fontSize=11.sp)
            }
            Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
        }
        if (error.isNotBlank()) {
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(p.accent2.copy(alpha=.10f))
                    .border(1.dp,p.accent2.copy(alpha=.28f),RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) { Text(error,color=p.text,fontSize=12.sp) }
        }
    }
    if(open) Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        val shape=RoundedCornerShape(26.dp)
        Column(
            Modifier.widthIn(max=368.dp).fillMaxWidth(.90f).clip(shape)
                .background(p.panel2.copy(alpha=1f)).border(1.dp,p.border,shape)
                .padding(18.dp),
            verticalArrangement=Arrangement.spacedBy(14.dp)
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(100.dp)).background(p.accent2.copy(alpha=.55f)))
            Row(verticalAlignment=Alignment.CenterVertically){
                Box(Modifier.size(52.dp).background(p.accent2.copy(alpha=.12f),RoundedCornerShape(18.dp)).border(1.dp,p.accent2.copy(alpha=.26f),RoundedCornerShape(18.dp)),contentAlignment=Alignment.Center){SnowflakeMark(Modifier.size(30.dp))}
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)){
                    Text("0.03 ETERNITY",color=p.text,fontSize=20.sp,fontWeight=FontWeight.Bold)
                    Text("Старт торговой панели",color=p.muted,fontSize=12.sp)
                }
                IconButton(onClick={open=false},modifier=Modifier.size(38.dp)){Icon(Icons.Outlined.Close,"Закрыть",tint=p.muted)}
            }
            Text("После запуска откроется компактное мини-окно по центру экрана. Пипетку и настройки можно открыть отдельно.", color = p.muted, fontSize = 12.sp, lineHeight = 17.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("центр", "оверлей", "быстрый старт").forEach { chip ->
                    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(p.panel).border(1.dp,p.border,RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(chip, color = p.muted, fontSize = 11.sp)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.accent2.copy(alpha=.16f))
                    .border(1.dp,p.accent2.copy(alpha=.42f),RoundedCornerShape(18.dp)).clickable{open=false;launch("panel")}
                    .padding(horizontal=16.dp, vertical=15.dp),
                verticalAlignment=Alignment.CenterVertically
            ){
                Box(Modifier.size(42.dp).background(p.panel.copy(alpha=.97f),RoundedCornerShape(14.dp)).border(1.dp,p.border,RoundedCornerShape(14.dp)),contentAlignment=Alignment.Center){Icon(Icons.Outlined.PlayArrow,null,tint=p.accent2,modifier=Modifier.size(24.dp))}
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)){
                    Text("Запустить панель",color=p.text,fontWeight=FontWeight.Bold,fontSize=16.sp)
                    Text("Открыть мини-окно скрипта",color=p.muted,fontSize=11.sp)
                }
                Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
            }
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick={open=false;launch("picker")},modifier=Modifier.weight(1f),shape=RoundedCornerShape(16.dp)) {
                    Icon(Icons.Outlined.Colorize,null); Spacer(Modifier.width(8.dp)); Text("Пипетка")
                }
                OutlinedButton(onClick={open=false;nav.navigate("trade_editor")},modifier=Modifier.weight(1f),shape=RoundedCornerShape(16.dp)) {
                    Icon(Icons.Outlined.Tune,null); Spacer(Modifier.width(8.dp)); Text("Настройки")
                }
            }
        }
    }
}

@Composable
internal fun TradeEditorScreen(nav: NavHostController) {
    val c=LocalContext.current; val p=LocalPalette.current; val owner=LocalLifecycleOwner.current
    var config by remember { mutableStateOf(TradeStore.read(c)) }; var limit by remember { mutableStateOf(if(config.maxCents>0) TradePrice.format(config.maxCents) else "") }; var error by remember { mutableStateOf("") };var resetOpen by remember { mutableStateOf(false) }
    val launch=captureLauncher { error=it }
    val exportPreset=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null)try{c.contentResolver.openOutputStream(uri)?.use{it.write(TradeStore.encode(TradeStore.read(c)).toByteArray(Charsets.UTF_8))}?:kotlin.error("Файл недоступен");error="Пресет сохранён"}catch(e:Exception){error=e.message?:"Ошибка экспорта"}
    }
    val importPreset=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)try{
            val raw=c.contentResolver.openInputStream(uri)?.use{stream->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(4096);while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=65536){"Слишком большой пресет"};out.write(buffer,0,n)};out.toString("UTF-8")}?:kotlin.error("Файл недоступен")
            check(TradeStore.importPreset(c,raw)){"Ошибка сохранения"};config=TradeStore.read(c);limit=if(config.maxCents>0)TradePrice.format(config.maxCents)else "";error="Пресет загружен"
        }catch(e:Exception){error=e.message?:"Ошибка импорта"}
    }

    DisposableEffect(owner) {
        val prefs=c.getSharedPreferences("eternity_trade",Context.MODE_PRIVATE)
        val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if(key=="config") config=TradeStore.read(c) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        val observer=LifecycleEventObserver { _, event -> if(event==Lifecycle.Event.ON_RESUME) { config=TradeStore.read(c); limit=if(config.maxCents>0) TradePrice.format(config.maxCents) else "" } }
        owner.lifecycle.addObserver(observer); onDispose { owner.lifecycle.removeObserver(observer); prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    fun save(change:(TradeConfig)->TradeConfig) { if(!TradeStore.update(c,change)) error="Ошибка сохранения";config=TradeStore.read(c) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        TradeHeader("Настройки скрипта",nav)
        Row(Modifier.fillMaxWidth().background(p.panel,RoundedCornerShape(16.dp)).border(1.dp,p.border,RoundedCornerShape(16.dp)).padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Text("0.03 ETERNITY",color=p.text,fontSize=17.sp,fontWeight=FontWeight.Bold);Text("+0.01 G",color=p.accent2,fontSize=13.sp)};Text("${config.selections.size}/${TradeField.entries.size}",color=p.muted,fontSize=14.sp)}
        TradeSection("Запуск",p)
        OutlinedButton(onClick={c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))},modifier=Modifier.fillMaxWidth()) { Text(if(TradeAccessibility.instance!=null) "Спец. возможности ✓" else "Спец. возможности") }
        OutlinedTextField(value=limit,onValueChange={v->limit=v;val normalized=v.trim().replace(',','.');val parsed=TradePrice.parse(if('.' !in normalized) "$normalized.00" else if(normalized.substringAfter('.').length==1) "${normalized}0" else normalized);save{it.copy(maxCents=parsed?:0)}},label={Text("Макс. цена G")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth())
        Text("Удержание запроса · ${config.holdMs} мс",color=p.text)
        Slider(value=config.holdMs.toFloat(),onValueChange={config=config.copy(holdMs=it.toLong())},onValueChangeFinished={val v=config.holdMs;save{it.copy(holdMs=v)}},valueRange=100f..10000f)
        TradeSection("Плашка скрипта",p)
        Text("Прозрачность · ${(config.opacity*100).toInt()}%",color=p.text)
        Slider(value=config.opacity,onValueChange={config=config.copy(opacity=it)},onValueChangeFinished={val v=config.opacity;save{it.copy(opacity=v)}},valueRange=.35f..1f)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp,p.border,RoundedCornerShape(14.dp)).clickable{nav.navigate("trade_particles")}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Outlined.AutoAwesome,null,tint=p.accent2);Spacer(Modifier.width(10.dp));Text("Частицы",Modifier.weight(1f),color=p.text,fontWeight=FontWeight.Medium);Text(if(TradeParticleSettings.read(c).enabled) "Вкл." else "Выкл.",color=p.muted,fontSize=12.sp);Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)}
        TradeSection("Координаты",p)
        Text(if(config.width>0) "${config.width} × ${config.height}" else "Разрешение не задано",color=p.accent2)
        Text(config.target.ifBlank { "Приложение не привязано" },color=p.muted,fontSize=12.sp)
        Button(onClick={launch("wizard")},modifier=Modifier.fillMaxWidth()){Icon(Icons.Outlined.Colorize,null);Spacer(Modifier.width(8.dp));Text("Настроить координаты")}
        TradeField.entries.forEach { f ->
            when(f){TradeField.REQUEST->TradeSection("Области чисел",p);TradeField.OPEN->TradeSection("Кнопки",p);TradeField.MAIN->TradeSection("Цветовые маркеры",p);else->Unit}
            Row(Modifier.fillMaxWidth().background(p.panel,RoundedCornerShape(14.dp)).border(1.dp,p.border,RoundedCornerShape(14.dp)).clickable{launch("field:${f.name}")}.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Box(Modifier.size(36.dp).background(p.panel2,RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center){Icon(if(config.selections[f]!=null) Icons.Outlined.Check else if(f.kind==1) Icons.Outlined.Colorize else Icons.Outlined.Edit,null,tint=p.accent2)};Spacer(Modifier.width(10.dp));Column(Modifier.weight(1f)) { Text(f.title,color=p.text,fontWeight=FontWeight.Medium); Text(config.selections[f]?.text(f)?:"—",color=p.muted,fontSize=12.sp) }; Icon(Icons.Outlined.Edit,null,tint=p.accent2)
            }
        }
        TradeSection("Пресеты",p)
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){
            OutlinedButton(onClick={exportPreset.launch("ETERNITY-preset.json")},modifier=Modifier.weight(1f)){Text("Экспорт")}
            OutlinedButton(onClick={importPreset.launch(arrayOf("application/json","text/plain","application/octet-stream"))},modifier=Modifier.weight(1f)){Text("Импорт")}
        }
        OutlinedButton(onClick={resetOpen=true},modifier=Modifier.fillMaxWidth()){Text("Сбросить координаты")}
        if(error.isNotBlank()) Text(error,color=p.accent2)
    }
    if(resetOpen) AlertDialog(onDismissRequest={resetOpen=false},title={Text("Сбросить координаты?")},text={Text("Все сохранённые точки и привязка приложения будут удалены.")},confirmButton={TextButton(onClick={save{it.copy(width=0,height=0,selections=emptyMap(),target="")};resetOpen=false}){Text("Сбросить")}},dismissButton={TextButton(onClick={resetOpen=false}){Text("Отмена")}})
}

@Composable
private fun TradeSection(name:String,p:Palette){
    Text(name,color=p.muted,fontSize=12.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(top=6.dp,start=2.dp))
}

@Composable
internal fun TradeParticlesScreen(nav:NavHostController){
    val c=LocalContext.current;val p=LocalPalette.current
    val controller=remember(c){TradeParticleSettings.controller(c)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        TradeHeader("Частицы скрипта",nav)
        SnowSettingsPanel(controller,p.panel,p.panel2,p.text,p.muted,p.accent2,p.border,particlesOnly=true)
    }
}
