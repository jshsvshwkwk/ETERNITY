package com.eternity.app

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt

/** Same controls for the application and script; controllers own separate preferences. */
@Composable
internal fun ParticleSettingsPanel(snow:SnowController, weather:WeatherController, script:Boolean=false) {
    val p=LocalPalette.current
    val s=snow.options; val w=weather.options
    var selected by remember { mutableIntStateOf(-1) }
    var preview by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(8.dp)
    DisposableEffect(snow,weather,script,preview) {
        if(!script) snow.previewVisible=preview
        onDispose { if(!script)snow.previewVisible=false; snow.persist(); weather.persist() }
    }
    Column(Modifier.fillMaxWidth().clip(shape).background(p.panel).border(1.dp,p.border,shape).padding(12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text("Частицы",Modifier.weight(1f),color=p.text,fontSize=16.sp,fontWeight=FontWeight.Bold)
            if(!script) TextButton(onClick={preview=!preview}) { Text(if(preview)"Скрыть" else "Предпросмотр",color=p.accent2,fontSize=12.sp) }
        }
        if(!script&&preview) {
            val density=LocalDensity.current.density
            Box(Modifier.fillMaxWidth().height(116.dp).clip(shape).background(p.bg).border(1.dp,p.border,shape),contentAlignment=Alignment.Center) {
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    SnowflakeMark(Modifier.size(24.dp))
                    Text("ETERNITY",color=p.text,fontWeight=FontWeight.Bold)
                }
                AndroidView(factory={TradePanelParticles(it,s,density,w)},update={it.update(s,w)},modifier=Modifier.matchParentSize())
            }
        }
        val titles=listOf("Снег","Светлячки","Молнии","Дождь")
        val icons=listOf(Icons.Outlined.AcUnit,Icons.Outlined.AutoAwesome,Icons.Outlined.FlashOn,Icons.Outlined.WaterDrop)
        val colors=listOf(s.color,w.fireflyColor,w.lightningColor,w.rainColor)
        val defaults=listOf(ParticleTint.SNOW,ParticleTint.FIREFLY,ParticleTint.LIGHTNING,ParticleTint.RAIN)
        val enabled=listOf(s.enabled,w.fireflies,w.lightning,w.rain)
        for(i in titles.indices) {
            if(i>0)HorizontalDivider(color=p.border)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(RoundedCornerShape(4.dp)).clickable{selected=if(selected==i)-1 else i}.padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    Icon(icons[i],null,tint=p.accent2,modifier=Modifier.size(21.dp))
                    Text(titles[i],Modifier.weight(1f),color=p.text,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
                    Box(Modifier.size(17.dp).background(Color(colors[i]),RoundedCornerShape(3.dp)).border(1.dp,p.border,RoundedCornerShape(3.dp)))
                    Icon(if(selected==i)Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,"Настройки ${titles[i]}",tint=p.muted,modifier=Modifier.size(19.dp))
                }
                Spacer(Modifier.width(6.dp))
                Switch(checked=enabled[i],onCheckedChange={v->when(i){0->snow.change(snow.options.copy(enabled=v));1->weather.change(weather.options.copy(fireflies=v));2->weather.change(weather.options.copy(lightning=v));3->weather.change(weather.options.copy(rain=v))}})
            }
            if(selected==i) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(p.panel2).padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    ParticleColorRow(titles[i],colors[i],defaults[i]){c->when(i){0->snow.change(snow.options.copy(color=c));1->weather.change(weather.options.copy(fireflyColor=c));2->weather.change(weather.options.copy(lightningColor=c));3->weather.change(weather.options.copy(rainColor=c))}}
                    when(i) {
                        0->{
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                listOf("Спокойно","Ветер").forEachIndexed { index,title ->
                                    val active=s.storm==(index==1)
                                    val sh=RoundedCornerShape(4.dp)
                                    Box(Modifier.weight(1f).clip(sh).background(if(active)p.accent2.copy(alpha=.18f) else p.panel).border(1.dp,if(active)p.accent2 else p.border,sh).clickable{snow.change(snow.options.copy(storm=index==1))}.padding(vertical=10.dp),contentAlignment=Alignment.Center){Text(title,color=if(active)p.text else p.muted,fontSize=12.sp)}
                                }
                            }
                            ParticleSlider("Размер","${(s.radius*10).roundToInt()/10f}",s.radius,1.5f..6f,{snow.change(snow.options.copy(radius=it),false)},snow::persist)
                            ParticleSlider("Количество",s.count.toString(),s.count.toFloat(),20f..160f,{snow.change(snow.options.copy(count=it.roundToInt()),false)},snow::persist)
                            ParticleSlider("Скорость","${(s.speed*100).roundToInt()}%",s.speed,.4f..2.5f,{snow.change(snow.options.copy(speed=it),false)},snow::persist)
                            Row(verticalAlignment=Alignment.CenterVertically){Text("Накопление",Modifier.weight(1f),color=p.text,fontSize=13.sp);Switch(s.piles,{snow.change(snow.options.copy(piles=it))})}
                        }
                        1->ParticleSlider("Количество",w.fireflyCount.toString(),w.fireflyCount.toFloat(),8f..36f,{weather.change(weather.options.copy(fireflyCount=it.roundToInt()),false)},weather::persist)
                        2->{
                            ParticleSlider("Частота","${(w.lightningRate*100).roundToInt()}%",w.lightningRate,0f..1f,{weather.change(weather.options.copy(lightningRate=it),false)},weather::persist)
                            Text("Содержит вспышки света.",color=p.muted,fontSize=11.sp)
                        }
                        3->ParticleSlider("Количество",w.rainCount.toString(),w.rainCount.toFloat(),25f..100f,{weather.change(weather.options.copy(rainCount=it.roundToInt()),false)},weather::persist)
                    }
                }
            }
        }
    }
}

@Composable
private fun ParticleSlider(label:String,valueLabel:String,value:Float,range:ClosedFloatingPointRange<Float>,change:(Float)->Unit,finish:()->Unit) {
    val p=LocalPalette.current
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f),color=p.text,fontSize=13.sp)
        Text(valueLabel,color=p.accent2,fontSize=12.sp,fontWeight=FontWeight.SemiBold)
    }
    EternitySlider(value=value,onValueChange=change,valueRange=range,onValueChangeFinished=finish)
}

@Composable
private fun ParticleColorRow(title:String,color:Int,default:Int,onChange:(Int)->Unit) {
    val p=LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val sh=RoundedCornerShape(5.dp)
    Row(Modifier.fillMaxWidth().clip(sh).background(p.panel).border(1.dp,p.border,sh).clickable{open=true}.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(27.dp).background(Color(color),sh).border(1.dp,p.border,sh))
        Text("Цвет",Modifier.weight(1f),color=p.text,fontSize=13.sp,fontWeight=FontWeight.Medium)
        Text(ParticleTint.hex(color),color=p.muted,fontSize=12.sp)
        Icon(Icons.Outlined.ChevronRight,"Выбрать цвет",tint=p.accent2,modifier=Modifier.size(19.dp))
    }
    if(open) ParticleColorDialog(title,color,default,{open=false},{onChange(it);open=false})
}

@Composable
private fun ParticleColorDialog(title:String,initial:Int,default:Int,dismiss:()->Unit,apply:(Int)->Unit) {
    val p=LocalPalette.current
    val hsv=remember(initial){FloatArray(3).also{AndroidColor.colorToHSV(initial,it)}}
    var h by remember { mutableFloatStateOf(hsv[0]) }
    var s by remember { mutableFloatStateOf(hsv[1]) }
    var v by remember { mutableFloatStateOf(hsv[2]) }
    var hex by remember { mutableStateOf(ParticleTint.hex(initial)) }
    var draft by remember { mutableIntStateOf(initial) }
    fun select(color:Int,replaceHex:Boolean=true) {
        val values=FloatArray(3); AndroidColor.colorToHSV(color,values)
        h=values[0];s=values[1];v=values[2];draft=color
        if(replaceHex)hex=ParticleTint.hex(color)
    }
    fun fromHsv(){draft=AndroidColor.HSVToColor(floatArrayOf(h.coerceIn(0f,359.999f),s,v));hex=ParticleTint.hex(draft)}
    val swatches=remember(default){listOf(default,-1,0xFF89CEFF.toInt(),0xFFB4A0FF.toInt(),0xFFEF83B7.toInt(),0xFF90E1BC.toInt(),0xFFFFCF84.toInt(),0xFF151515.toInt())}
    AlertDialog(onDismissRequest=dismiss,containerColor=p.panel2.copy(alpha=1f),shape=RoundedCornerShape(10.dp),
        title={Text("Цвет · $title",color=p.text,fontWeight=FontWeight.Bold,fontSize=18.sp)},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(44.dp).background(Color(draft),RoundedCornerShape(4.dp)).border(1.dp,p.border,RoundedCornerShape(4.dp)))
                OutlinedTextField(value=hex,onValueChange={raw->hex=raw.take(8);ParticleTint.parse(hex)?.let{select(it,false)}},modifier=Modifier.weight(1f),singleLine=true,label={Text("HEX")},isError=ParticleTint.parse(hex)==null,shape=RoundedCornerShape(5.dp))
            }
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                swatches.forEach{c->Box(Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(4.dp)).background(Color(c)).border(if(draft==c)2.dp else 1.dp,if(draft==c)p.accent2 else p.border,RoundedCornerShape(4.dp)).clickable{select(c)})}
            }
            ParticleSlider("Оттенок","${h.roundToInt()}°",h,0f..359.999f,{h=it;fromHsv()},{})
            ParticleSlider("Насыщенность","${(s*100).roundToInt()}%",s,0f..1f,{s=it;fromHsv()},{})
            ParticleSlider("Яркость","${(v*100).roundToInt()}%",v,0f..1f,{v=it;fromHsv()},{})
            TextButton(onClick={select(default)}){Text("По умолчанию",color=p.accent2)}
        }},confirmButton={TextButton(onClick={apply(draft)},enabled=ParticleTint.parse(hex)!=null){Text("Применить")}},dismissButton={TextButton(onClick=dismiss){Text("Отмена")}})
}
