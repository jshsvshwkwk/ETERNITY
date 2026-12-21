package com.eternity.app

import android.app.Activity
import android.content.Context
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
import androidx.compose.ui.Alignment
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

@Composable
private fun captureLauncher(onError: (String)->Unit): (String)->Unit {
    val c = LocalContext.current
    var mode by remember { mutableStateOf("panel") }
    val result = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (r.resultCode == Activity.RESULT_OK && data != null) {
            try {
                val i = Intent(c, TradeCaptureService::class.java).putExtra("code",r.resultCode).putExtra("data",data).putExtra("mode",mode)
                if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
                (c as? Activity)?.moveTaskToBack(true)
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
            val manager = c.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val intent = if (Build.VERSION.SDK_INT >= 34) manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay()) else manager.createScreenCaptureIntent()
            result.launch(intent)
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
    val p = LocalPalette.current; var open by remember { mutableStateOf(false) }; var error by remember { mutableStateOf("") }
    val launch = captureLauncher { error = it }
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TradeHeader("Запустить",nav)
        Row(Modifier.fillMaxWidth().background(p.panel,RoundedCornerShape(18.dp)).border(1.dp,p.border,RoundedCornerShape(18.dp)).clickable { open=true }.padding(18.dp),verticalAlignment=Alignment.CenterVertically) {
            SnowflakeMark(Modifier.size(38.dp)); Spacer(Modifier.width(14.dp)); Text("0.03 ETERNITY",Modifier.weight(1f),color=p.text,fontSize=18.sp,fontWeight=FontWeight.Bold); Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
        }
        OutlinedButton(onClick={ launch("picker") },modifier=Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Colorize,null); Spacer(Modifier.width(8.dp)); Text("Пипетка") }
        if (error.isNotBlank()) Text(error,color=p.accent2,fontSize=12.sp)
    }
    if(open) AlertDialog(onDismissRequest={open=false},title={Text("0.03 ETERNITY")},text={Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Button(onClick={open=false;launch("panel")},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Outlined.PlayArrow,null); Text("Запустить") }
        OutlinedButton(onClick={open=false;nav.navigate("trade_editor")},modifier=Modifier.fillMaxWidth()) { Icon(Icons.Outlined.Edit,null); Text("Редактировать") }
    }},confirmButton={},dismissButton={TextButton(onClick={open=false}){Text("Закрыть")}},containerColor=p.panel2.copy(alpha=1f))
}

@Composable
internal fun TradeEditorScreen(nav: NavHostController) {
    val c=LocalContext.current; val p=LocalPalette.current; val owner=LocalLifecycleOwner.current
    var config by remember { mutableStateOf(TradeStore.read(c)) }; var limit by remember { mutableStateOf(if(config.maxCents>0) TradePrice.format(config.maxCents) else "") }; var error by remember { mutableStateOf("") }
    val launch=captureLauncher { error=it }
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver { _, event -> if(event==Lifecycle.Event.ON_RESUME) { config=TradeStore.read(c); limit=if(config.maxCents>0) TradePrice.format(config.maxCents) else "" } }
        owner.lifecycle.addObserver(observer); onDispose { owner.lifecycle.removeObserver(observer) }
    }
    fun save(change:(TradeConfig)->TradeConfig) { TradeStore.update(c,change);config=TradeStore.read(c) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        TradeHeader("0.03 ETERNITY",nav)
        Text("+0.01 G",color=p.accent2,fontSize=20.sp,fontWeight=FontWeight.Bold)
        OutlinedButton(onClick={c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))},modifier=Modifier.fillMaxWidth()) { Text(if(TradeAccessibility.instance!=null) "Спец. возможности ✓" else "Спец. возможности") }
        OutlinedTextField(value=limit,onValueChange={v->limit=v;val normalized=v.trim().replace(',','.');val parsed=TradePrice.parse(if('.' !in normalized) "$normalized.00" else if(normalized.substringAfter('.').length==1) "${normalized}0" else normalized);save{it.copy(maxCents=parsed?:0)}},label={Text("Макс. цена G")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth())
        Text("Удержание запроса · ${config.holdMs} мс",color=p.text)
        Slider(value=config.holdMs.toFloat(),onValueChange={config=config.copy(holdMs=it.toLong())},onValueChangeFinished={val v=config.holdMs;save{it.copy(holdMs=v)}},valueRange=100f..5000f)
        Text("Прозрачность · ${(config.opacity*100).toInt()}%",color=p.text)
        Slider(value=config.opacity,onValueChange={config=config.copy(opacity=it)},onValueChangeFinished={val v=config.opacity;save{it.copy(opacity=v)}},valueRange=.35f..1f)
        Text(if(config.width>0) "${config.width} × ${config.height}" else "Разрешение не задано",color=p.accent2)
        Text(config.target.ifBlank { "Приложение не привязано" },color=p.muted,fontSize=12.sp)
        Button(onClick={launch("picker")},modifier=Modifier.fillMaxWidth()){Icon(Icons.Outlined.Colorize,null);Spacer(Modifier.width(8.dp));Text("Пипетка")}
        TradeField.entries.forEach { f ->
            Row(Modifier.fillMaxWidth().background(p.panel,RoundedCornerShape(12.dp)).clickable{launch("field:${f.name}")}.padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(f.title,color=p.text,fontWeight=FontWeight.Medium); Text(config.selections[f]?.text(f)?:"—",color=p.muted,fontSize=12.sp) }; Icon(Icons.Outlined.Edit,null,tint=p.accent2)
            }
        }
        OutlinedButton(onClick={save{it.copy(width=0,height=0,selections=emptyMap(),target="")}},modifier=Modifier.fillMaxWidth()){Text("Сбросить координаты")}
        if(error.isNotBlank()) Text(error,color=p.accent2)
    }
}
