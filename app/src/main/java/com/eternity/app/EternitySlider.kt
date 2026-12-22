package com.eternity.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp

/** Slim visual track, retaining Material's touch target, keyboard and accessibility handling. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EternitySlider(value:Float,onValueChange:(Float)->Unit,modifier:Modifier=Modifier,
    valueRange:ClosedFloatingPointRange<Float> = 0f..1f,steps:Int=0,onValueChangeFinished:(()->Unit)?=null){
    val p=LocalPalette.current
    val fraction=((value-valueRange.start)/(valueRange.endInclusive-valueRange.start).coerceAtLeast(.0001f)).coerceIn(0f,1f)
    Slider(value=value,onValueChange=onValueChange,modifier=modifier.fillMaxWidth(),valueRange=valueRange,steps=steps,
        onValueChangeFinished=onValueChangeFinished,
        thumb={Box(Modifier.size(13.dp).background(p.accent2,CircleShape).border(1.dp,p.text.copy(alpha=.45f),CircleShape))},
        track={Canvas(Modifier.fillMaxWidth().height(4.dp)){
            val y=size.height/2
            val stroke=3.dp.toPx()
            drawLine(p.border,Offset(0f,y),Offset(size.width,y),stroke,StrokeCap.Round)
            if(fraction>0f)drawLine(p.accent2,Offset(0f,y),Offset(size.width*fraction,y),stroke,StrokeCap.Round)
        }})
}
