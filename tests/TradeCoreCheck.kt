package com.eternity.app
import kotlin.math.roundToInt
fun main() {
    val state=TradePickerState(null,true)
    val saved=linkedMapOf<TradeField,TradeSelection>()
    var taps=0
    for(field in TradeField.entries){
        check(state.field==field)
        if(field.kind==2){
            check(state.select(100,100,0)==null);taps++
            check(state.anchor==(100 to 100))
            val bad=state.select(100,100,0)!!
            check(!bad.valid(field,1920,1080));check(state.anchor==(100 to 100))
            val candidate=state.select(199,139,0)!!;taps++
            check(candidate==TradeSelection(100,100,200,140,0))
            check(candidate.valid(field,1920,1080));saved[field]=candidate
        } else {
            val candidate=state.select(200+field.ordinal,300,0xff123456.toInt())!!;taps++
            check(candidate.valid(field,1920,1080));saved[field]=candidate
        }
        state.advance()
    }
    check(taps==17);check(state.completed&&state.field==null&&saved.size==13)
    check(TradeConfig(1920,1080,saved,5000,target="test.market").ready())
    check(!TradeConfig(1920,1080,saved-TradeField.BALANCE,5000,target="test.market").ready())
    state.cycle();check(!state.isWizard&&state.field==TradeField.REQUEST)
    state.startWizard();check(state.field==TradeField.REQUEST&&!state.completed)
    val individual=TradePickerState(TradeField.BALANCE,false)
    check(individual.select(300,200,0)==null)
    check(individual.select(200,100,0)==TradeSelection(200,100,301,201,0))
    individual.advance();check(individual.field==TradeField.BALANCE&&individual.anchor==null)
    check(TradePrice.parse("12,34 G")==1234L);check(TradePrice.parse("12.3")==null)
    check(TradePrice.bid(1234,1500,1400)==1235L);check(TradePrice.bid(1234,1235,1400)==null)
    for((w,h) in listOf(1920 to 1080,1080 to 1920,1280 to 720,720 to 1280,2560 to 1440)) for(d in listOf(1f,2f,3f,4f,5f)){
        val u=TradeOverlayGeometry.unit(w,h,d,184,.43f)
        check((184*u).roundToInt()<=minOf(w,h)*.43f+1)
        check((118*u).roundToInt()<=minOf(w,h)*.276f+1)
        val p=TradeOverlayGeometry.unit(w,h,d,210,.48f)
        check((210*p).roundToInt()<=minOf(w,h)*.48f+1)
        check((178*p).roundToInt()<=minOf(w,h)*.407f+1)
        check(TradeOverlayGeometry.point(-10,h+10,w,h)==(0 to h-1))
        check(TradeOverlayGeometry.point(w+10,-10,w,h)==(w-1 to 0))
        check(TradeOverlayGeometry.point(w/2,h/2,w,h)==(w/2 to h/2))
    }
    val navigation=TradePickerState(null,true)
    check(navigation.select(10,20,0)==null)
    navigation.next();check(navigation.field==TradeField.LOT&&navigation.anchor==null)
    navigation.previous();check(navigation.field==TradeField.REQUEST)
    navigation.previous();check(navigation.field==TradeField.REQUEST)
    repeat(TradeField.entries.size+2){navigation.next()};check(navigation.field==TradeField.PURCHASE)
    navigation.advance();check(navigation.completed);navigation.previous();check(navigation.field==TradeField.PURCHASE&&!navigation.completed)
    for((w,h) in listOf(1920 to 1080,1080 to 1920,1280 to 720,720 to 1280,2560 to 1440)) for(d in listOf(1f,2f,3f,4f,5f)){
        val u=TradeOverlayGeometry.unit(w,h,d,210,.64f)
        fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val pw=px(210);val simple=px(7)*2+px(88)+px(4)+px(44);val wizard=simple+px(30)+px(26)
        check(pw<=minOf(w,h)*.64f+1);check(simple<wizard&&wizard<h&&pw<w)
        val pu=TradeOverlayGeometry.unit(w,h,d,184,.43f);val sw=(184*pu).roundToInt();val sh=(118*pu).roundToInt()
        val cx=TradeOverlayGeometry.centered(w,sw);val cy=TradeOverlayGeometry.centered(h,sh)
        check(cx>=0&&cy>=0&&cx+sw<=w&&cy+sh<=h)
        check(kotlin.math.abs(cx-(w-cx-sw))<=1&&kotlin.math.abs(cy-(h-cy-sh))<=1)
    }
    check(!TradeOverlayGeometry.patchClear(100,100,7,100,100,200,200))
    check(!TradeOverlayGeometry.patchClear(93,100,7,100,100,200,200))
    check(TradeOverlayGeometry.patchClear(92,100,7,100,100,200,200))
    check(TradeOverlayGeometry.patchClear(207,100,7,100,100,200,200))
    check(TradeConfig(1920,1080,saved,target="test.market").ready())
    check(TradePrice.bid(1234,1500)==1235L)
    check(TradePrice.bid(1234,1235)==null)
    check(TradeCoordinateInput.point("1280, 340")== (1280 to 340))
    check(TradeCoordinateInput.point("(1280; 340)")== (1280 to 340))
    check(TradeCoordinateInput.point("1280 340")== (1280 to 340))
    check(TradeCoordinateInput.point("1280, 340)")==null)
    check(TradeCoordinateInput.point("-1, 0")==null)
    check(TradeCoordinateInput.point("99999999999, 0")==null)
    check(TradeCoordinateInput.selection(TradeField.REQUEST,"100, 100","199, 139","",1920,1080)==saved[TradeField.REQUEST])
    check(TradeCoordinateInput.selection(TradeField.REQUEST,"100, 100","103, 103","",1920,1080)==TradeSelection(100,100,104,104))
    check(TradeCoordinateInput.selection(TradeField.REQUEST,"100, 100","99, 139","",1920,1080)==null)
    check(TradeCoordinateInput.selection(TradeField.REQUEST,"0, 0","1919, 1079","",1920,1080)==null)
    check(TradeCoordinateInput.selection(TradeField.BALANCE,"1900, 1050","1919, 1079","",1920,1080)==TradeSelection(1900,1050,1920,1080))
    check(TradeCoordinateInput.selection(TradeField.OPEN,"1920, 200","","",1920,1080)==null)
    check(TradeCoordinateInput.selection(TradeField.MAIN,"100, 100","","16777215",1920,1080)==TradeSelection(100,100,color=-1))
    check(TradeCoordinateInput.selection(TradeField.MAIN,"100, 100","","16777216",1920,1080)==null)
    for((w,h) in listOf(1920 to 1080,1080 to 1920,1280 to 720,720 to 1280,2560 to 1440)) for(d in listOf(1f,2f,3f,4f,5f)){
        val u=TradeOverlayGeometry.unit(w,h,d,224,.60f);val sw=(224*u).roundToInt();val sh=(84*u).roundToInt()
        check(sw<=minOf(w,h)*.6f+1&&sh<h)
        check(TradeOverlayGeometry.centered(w,sw)*2+sw in (w-1)..w)
        check(TradeOverlayGeometry.centered(h,sh)*2+sh in (h-1)..h)
    }
    println("PASS: pasted coordinates, bounds, inclusive corners, decimal color, no custom price cap and compact panel geometry")
    println("PASS: new picker navigation, geometry and centering across 25 display combinations")
    println("PASS: 13 fields, 17 coordinate confirmations, invalid rectangle retry, individual edit, limits, 25 screen/density combinations")
    for((w,h) in listOf(1920 to 1080,1080 to 1920,1280 to 720,720 to 1280,2560 to 1440)) for(d in listOf(1f,2f,3f,4f,5f)){
        val u=TradeOverlayGeometry.unit(w,h,d,224,.60f)
        for(old in TradePanelMode.entries) for(next in TradePanelMode.entries){
            val ow=(old.width*u).roundToInt();val oh=(old.height*u).roundToInt()
            val nw=(next.width*u).roundToInt();val nh=(next.height*u).roundToInt()
            for(x in listOf(0,(w-ow)/2,w-ow)) for(y in listOf(0,(h-oh)/2,h-oh)){
                val nx=TradePanelGeometry.resizeAxis(w,x,ow,nw);val ny=TradePanelGeometry.resizeAxis(h,y,oh,nh)
                check(nx>=0&&ny>=0&&nx+nw<=w&&ny+nh<=h)
                if(old==next)check(nx==x&&ny==y)
            }
        }
    }
    println("PASS: 2025 panel resize and placement cases")
}
