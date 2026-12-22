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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalFocusManager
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
import kotlin.math.roundToInt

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
                // Keep the activity visible; the user can switch apps when ready.
            } catch (e: Exception) { onError(e.message ?: "Ошибка запуска") }
        } else onError("Захват экрана не разрешён")
    }
    return { requested ->
        if (Build.VERSION.SDK_INT < 26) onError("Требуется Android 8 или новее")
        else if (!Settings.canDrawOverlays(c)) {
            c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}")))
            onError("Разреши показ поверх приложений")
        } else if (requested!="picker" && TradeAccessibility.instance==null) {
            c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));onError("Включи спец. возможности ETERNITY")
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
    val p=LocalPalette.current
    var open by remember { mutableStateOf(false) }; var error by remember { mutableStateOf("") }
    val launch=captureLauncher { error=it }
    val shape=RoundedCornerShape(6.dp)
    Column(Modifier.fillMaxSize().padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        TradeHeader("Запустить",nav)
        Row(Modifier.fillMaxWidth().clip(shape).background(p.panel).border(1.dp,p.border,shape).clickable{open=true}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(48.dp).background(p.panel2,shape),contentAlignment=Alignment.Center){SnowflakeMark(Modifier.size(30.dp))}
            Spacer(Modifier.width(14.dp));Text("0.03 ETERNITY",Modifier.weight(1f),color=p.text,fontSize=18.sp,fontWeight=FontWeight.Black);Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
        }
        Row(Modifier.fillMaxWidth().clip(shape).background(p.panel).border(1.dp,p.border,shape).clickable{launch("picker")}.padding(12.dp),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.size(48.dp).background(p.panel2,shape),contentAlignment=Alignment.Center){Icon(Icons.Outlined.Colorize,null,tint=p.accent2,modifier=Modifier.size(25.dp))}
            Spacer(Modifier.width(14.dp));Text("Пипетка",Modifier.weight(1f),color=p.text,fontSize=16.sp,fontWeight=FontWeight.SemiBold);Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)
        }
        if(error.isNotBlank())Text(error,color=p.accent2,fontSize=12.sp)
    }
    if(open) Dialog(onDismissRequest={open=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        val dialogShape=RoundedCornerShape(8.dp)
        Column(Modifier.widthIn(max=290.dp).fillMaxWidth(.86f).clip(dialogShape).background(p.panel2.copy(alpha=1f)).border(1.dp,p.border,dialogShape).padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally){
            Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.CenterEnd){IconButton(onClick={open=false},modifier=Modifier.size(36.dp)){Icon(Icons.Outlined.Close,"Закрыть",tint=p.muted)}}
            SnowflakeMark(Modifier.size(70.dp))
            Spacer(Modifier.height(16.dp));Text("0.03 ETERNITY",color=p.text,fontSize=24.sp,fontWeight=FontWeight.Black,maxLines=1)
            Spacer(Modifier.height(28.dp))
            Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(5.dp)).background(p.accent2.copy(alpha=.15f)).border(1.dp,p.accent2.copy(alpha=.4f),RoundedCornerShape(5.dp)).clickable{open=false;launch("panel")},contentAlignment=Alignment.Center){
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Outlined.PlayArrow,null,tint=p.accent2,modifier=Modifier.size(20.dp));Text("Запустить",color=p.text,fontWeight=FontWeight.Bold,fontSize=15.sp)}
            }
        }
    }
}

@Composable
internal fun TradeEditorScreen(nav: NavHostController, topLevel:Boolean=false) {
    val c=LocalContext.current; val p=LocalPalette.current; val owner=LocalLifecycleOwner.current
    var config by remember { mutableStateOf(TradeStore.read(c)) }; var error by remember { mutableStateOf("") };var resetOpen by remember { mutableStateOf(false) }
    val launch=captureLauncher { error=it }
    val exportPreset=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null)try{c.contentResolver.openOutputStream(uri)?.use{it.write(TradeStore.encode(TradeStore.read(c)).toByteArray(Charsets.UTF_8))}?:kotlin.error("Файл недоступен");error="Пресет сохранён"}catch(e:Exception){error=e.message?:"Ошибка экспорта"}
    }
    val importPreset=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null)try{
            val raw=c.contentResolver.openInputStream(uri)?.use{stream->val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(4096);while(true){val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=65536){"Слишком большой пресет"};out.write(buffer,0,n)};out.toString("UTF-8")}?:kotlin.error("Файл недоступен")
            check(TradeStore.importPreset(c,raw)){"Ошибка сохранения"};config=TradeStore.read(c);error="Пресет загружен"
        }catch(e:Exception){error=e.message?:"Ошибка импорта"}
    }

    DisposableEffect(owner) {
        val prefs=c.getSharedPreferences("eternity_trade",Context.MODE_PRIVATE)
        val listener=android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if(key=="config") config=TradeStore.read(c) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        val observer=LifecycleEventObserver { _, event -> if(event==Lifecycle.Event.ON_RESUME) { config=TradeStore.read(c) } }
        owner.lifecycle.addObserver(observer); onDispose { owner.lifecycle.removeObserver(observer); prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    fun save(change:(TradeConfig)->TradeConfig) { if(!TradeStore.update(c,change)) error="Ошибка сохранения";config=TradeStore.read(c) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        if(topLevel) Text("Настройки",color=p.text,fontSize=20.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(vertical=12.dp)) else TradeHeader("Настройки",nav)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.panel).border(1.dp,p.border,RoundedCornerShape(4.dp)).clickable{nav.navigate("trade_particles")}.padding(14.dp),verticalAlignment=Alignment.CenterVertically){Icon(Icons.Outlined.Palette,null,tint=p.accent2);Spacer(Modifier.width(10.dp));Text("Настройка визуала",Modifier.weight(1f),color=p.text,fontWeight=FontWeight.SemiBold);Icon(Icons.Outlined.ChevronRight,null,tint=p.accent2)}
        Box(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(0.dp)).background(p.accent2.copy(alpha=.15f)).border(1.dp,p.accent2.copy(alpha=.42f)).clickable{launch("wizard")},contentAlignment=Alignment.Center){Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){Icon(Icons.Outlined.Colorize,null,tint=p.accent2);Text("Настроить координаты",color=p.text,fontWeight=FontWeight.Bold)}}
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){TradeSection("Координаты",p);Spacer(Modifier.weight(1f));Text(if(config.width>0) "${config.width} × ${config.height}" else "—",color=p.muted,fontSize=12.sp)}
        val metrics=android.util.DisplayMetrics().also{(c.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(it)}
        val w=if(config.width>0)config.width else metrics.widthPixels;val h=if(config.height>0)config.height else metrics.heightPixels
        TradeField.entries.forEach { f ->
            CoordinateEditor(f,config.selections[f],w,h,p){selection->save{it.copy(width=w,height=h,selections=it.selections+(f to selection))}}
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
private fun CoordinateEditor(field:TradeField,saved:TradeSelection?,w:Int,h:Int,p:Palette,onSave:(TradeSelection)->Unit){
    val focus=LocalFocusManager.current
    var first by remember(field,saved){mutableStateOf(saved?.let{"${it.x}, ${it.y}"}?:"")}
    var second by remember(field,saved){mutableStateOf(saved?.let{"${it.x2-1}, ${it.y2-1}"}?:"")}
    var color by remember(field,saved){mutableStateOf(saved?.let{(it.color and 0xffffff).toString()}?:"")}
    val candidate=TradeCoordinateInput.selection(field,first,second,color,w,h)
    val changed=candidate!=null && candidate!=saved
    fun commit(){candidate?.let{if(changed)onSave(it)};focus.clearFocus()}
    val shape=RoundedCornerShape(4.dp)
    Column(Modifier.fillMaxWidth().background(p.panel,shape).border(1.dp,p.border,shape).padding(9.dp),verticalArrangement=Arrangement.spacedBy(5.dp)){
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Spacer(Modifier.size(32.dp))
            Text(field.title,Modifier.weight(1f),color=p.text,fontSize=14.sp,fontWeight=FontWeight.Bold,textAlign=androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick={commit()},enabled=changed,modifier=Modifier.size(32.dp)){Icon(Icons.Outlined.Check,"Сохранить",tint=if(changed)p.accent2 else p.muted)}
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.Bottom){
            CoordinateInputField(if(field.kind==2)"Левый верхний" else "",first,{first=it},Modifier.weight(1f),p,{commit()},candidate==null)
            if(field.kind==2)CoordinateInputField("Правый нижний",second,{second=it},Modifier.weight(1f),p,{commit()},candidate==null)
            if(field.kind==1)CoordinateInputField("Цвет",color,{color=it},Modifier.weight(1f),p,{commit()},candidate==null)
        }
    }
}

@Composable
private fun CoordinateInputField(label:String,value:String,change:(String)->Unit,modifier:Modifier,p:Palette,commit:()->Unit,invalid:Boolean){
    Column(modifier){if(label.isNotEmpty()) Text(label,color=p.muted,fontSize=11.sp);OutlinedTextField(value=value,onValueChange=change,singleLine=true,shape=RoundedCornerShape(4.dp),modifier=Modifier.fillMaxWidth(),textStyle=androidx.compose.ui.text.TextStyle(fontSize=13.sp,textAlign=androidx.compose.ui.text.style.TextAlign.Center),keyboardOptions=KeyboardOptions(imeAction=ImeAction.Done),keyboardActions=KeyboardActions(onDone={commit()}),isError=value.isNotBlank()&&invalid)}
}

@Composable
internal fun TradeParticlesScreen(nav:NavHostController){
    val c=LocalContext.current;val p=LocalPalette.current;val density=LocalDensity.current.density
    val controller=remember(c){TradeParticleSettings.controller(c)}
    val weather=remember(c){TradeParticleSettings.weather(c)}
    var opacity by remember{mutableStateOf(TradeStore.read(c).opacity)}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        TradeHeader("Настройка визуала",nav)
        Box(Modifier.fillMaxWidth().height(132.dp).background(p.bg,RoundedCornerShape(6.dp)),contentAlignment=Alignment.Center){
            Box(Modifier.width(224.dp).height(84.dp).alpha(opacity).clip(RoundedCornerShape(8.dp)).background(p.panel.copy(alpha=1f)).border(1.dp,p.border,RoundedCornerShape(8.dp))){
                AndroidView(factory={TradePanelParticles(it,controller.options,density,weather.options)},update={it.update(controller.options,weather.options)},modifier=Modifier.matchParentSize())
                Column(Modifier.fillMaxSize().padding(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Row(Modifier.fillMaxWidth().height(23.dp),verticalAlignment=Alignment.CenterVertically){
                        AndroidView(factory={TradeGlyph(it,"info",p.accent2.toArgb())},modifier=Modifier.size(23.dp))
                        Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center){SnowflakeMark(Modifier.size(18.dp));Spacer(Modifier.width(4.dp));Text("0.03 ETERNITY",color=p.text,fontWeight=FontWeight.Bold,fontSize=14.sp,maxLines=1)}
                        AndroidView(factory={TradeGlyph(it,"min",p.accent2.toArgb())},modifier=Modifier.size(23.dp))
                    }
                    Row(Modifier.fillMaxWidth().weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                        listOf("play","document","power").forEach{symbol->AndroidView(factory={TradeGlyph(it,symbol,p.accent2.toArgb())},modifier=Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(5.dp)).background(p.panel2.copy(alpha=1f)).border(1.dp,p.border,RoundedCornerShape(5.dp)))}
                    }
                }
            }
        }
        Text("Прозрачность · ${(opacity*100).roundToInt()}%",color=p.text,fontWeight=FontWeight.Medium)
        EternitySlider(value=opacity,onValueChange={opacity=it},onValueChangeFinished={TradeStore.update(c){it.copy(opacity=opacity)}},valueRange=.01f..1f)
        ParticleSettingsPanel(controller,weather,script=true)
    }
}
