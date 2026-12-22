package com.eternity.app

import android.app.*
import android.content.*
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.*
import android.widget.*
import androidx.compose.ui.graphics.toArgb
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.*

class TradeCaptureService : Service() {
    companion object { @Volatile internal var live=false; private const val CHANNEL="eternity_trade"; private const val NOTIFICATION=303 }
    private val main=Handler(Looper.getMainLooper())
    private lateinit var wm: WindowManager
    private lateinit var displayManager: DisplayManager
    private lateinit var captureThread: HandlerThread
    private var projection: MediaProjection?=null
    private var display: VirtualDisplay?=null
    private var frames: TradeFrames?=null
    private var density=1f
    private var rotation=0
    private var root: FrameLayout?=null
    private var params: WindowManager.LayoutParams?=null
    private var picker: FrameLayout?=null
    private var play: TradeGlyph?=null
    @Volatile private var panelMode=TradePanelMode.CONTROLS
    private var expandedMode=TradePanelMode.CONTROLS
    private val infoValues=ArrayList<TextView>(4)
    private var debugRoot:FrameLayout?=null
    private var debugParams:WindowManager.LayoutParams?=null
    @Volatile private var debugRect=Rect()
    private var debugLog:TextView?=null
    private val history=java.util.ArrayDeque<String>()
    private var loggedMessage=""
    private var opacity=.92f
    private var selectedField: TradeField?=null
    private var pickerMode=false
    private var wizard=false
    @Volatile private var stopped=false
    @Volatile private var captureAligned=true
    private var worker: Thread?=null
    private val running=AtomicBoolean(false)
    @Volatile private var panelRect=Rect()
    private var lastStatus=TradeStatus()
    private var lastMessage="Ожидание"
    private var palette: Palette?=null
    private val projectionCallback=object:MediaProjection.Callback(){
        override fun onStop(){stopSelf()}
        override fun onCapturedContentResize(width:Int,height:Int){
            // Display listener handles actual rotation/size changes. Ignore transient resize callbacks.
            val f=frames ?: return
            captureAligned=width==f.width && height==f.height
            if(!captureAligned){running.set(false);lastMessage="Выбери весь экран";updatePanel()}
        }
    }
    private val displayListener=object:DisplayManager.DisplayListener{
        override fun onDisplayAdded(displayId:Int){}
        override fun onDisplayRemoved(displayId:Int){if(displayId==Display.DEFAULT_DISPLAY)stopSelf()}
        override fun onDisplayChanged(displayId:Int){if(displayId!=Display.DEFAULT_DISPLAY)return; val d=displayManager.getDisplay(displayId)?:return;val m=android.util.DisplayMetrics();d.getRealMetrics(m);val f=frames?:return;if(d.rotation!=rotation||m.widthPixels!=f.width||m.heightPixels!=f.height){running.set(false);captureAligned=false;Toast.makeText(this@TradeCaptureService,"Разрешение изменилось. Открой панель заново",Toast.LENGTH_SHORT).show();stopSelf() }}
    }
    override fun onBind(intent:Intent?)=null
    override fun onCreate(){super.onCreate();wm=getSystemService(WINDOW_SERVICE) as WindowManager;displayManager=getSystemService(DISPLAY_SERVICE) as DisplayManager;captureThread=HandlerThread("ETERNITY-frames").apply{start()};density=resources.displayMetrics.density}
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="stop"){stopSelf();return START_NOT_STICKY}
        if(live)return START_NOT_STICKY
        if(Build.VERSION.SDK_INT<26){stopSelf();return START_NOT_STICKY}
        try {
            val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL,"ETERNITY",NotificationManager.IMPORTANCE_LOW))
            val stop=PendingIntent.getService(this,1,Intent(this,TradeCaptureService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification=Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_launcher).setContentTitle("0.03 ETERNITY").setContentText("Захват экрана").setOngoing(true).addAction(Notification.Action.Builder(null,"Стоп",stop).build()).build()
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(NOTIFICATION,notification)
            check(android.provider.Settings.canDrawOverlays(this)){"Разреши показ поверх приложений"}
            @Suppress("DEPRECATION") val data=intent?.getParcelableExtra<Intent>("data") ?: error("Нет разрешения")
            val d=displayManager.getDisplay(Display.DEFAULT_DISPLAY)?:error("Экран недоступен")
            val metrics=android.util.DisplayMetrics();d.getRealMetrics(metrics);rotation=d.rotation;density=metrics.density
            val f=TradeFrames(metrics.widthPixels,metrics.heightPixels,Handler(captureThread.looper));frames=f
            val manager=getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val p=manager.getMediaProjection(intent.getIntExtra("code",Activity.RESULT_CANCELED),data)?:error("Нет захвата")
            projection=p;p.registerCallback(projectionCallback,main)
            display=p.createVirtualDisplay("ETERNITY",f.width,f.height,metrics.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,f.reader.surface,null,main)
            displayManager.registerDisplayListener(displayListener,main)
            val mode=intent.getStringExtra("mode")?:"panel";pickerMode=mode!="panel";selectedField=TradeField.entries.firstOrNull{mode=="field:${it.name}"}
            wizard=mode=="wizard";if(wizard)selectedField=TradeField.entries.first();opacity=TradeStore.read(this).opacity;live=true;palette=overlayPalette(this);if(pickerMode)openPicker(f) else buildPanel()
        }catch(e:Exception){android.util.Log.e("ETERNITY","Capture startup failed",e);Toast.makeText(this,e.message?:"Ошибка захвата",Toast.LENGTH_LONG).show();stopSelf()}
        return START_NOT_STICKY
    }
    private fun dp(v:Int)=(v*density).roundToInt()
    // Scale to physical screen bounds, independent of system font/display scaling.
    private fun overlayUnit(f:TradeFrames, nominalWidth:Int, fraction:Float):Float =
        TradeOverlayGeometry.unit(f.width,f.height,density,nominalWidth,fraction)
    private fun overlayText(value:String, size:Float, unit:Float, color:Int):TextView = TextView(this).apply {
        text=value;setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,size*unit);setTextColor(color)
        gravity=Gravity.CENTER;includeFontPadding=false;setPadding(0,0,0,0);isSingleLine=true
        ellipsize=android.text.TextUtils.TruncateAt.END
    }
    private fun overlayButton(symbol:String, description:String, unit:Float, action:()->Unit):TradeGlyph {
        val p=palette!!
        val tint=when(symbol){
            "coords","color","move","check" -> p.accent2.toArgb()
            "close" -> p.muted.toArgb()
            else -> p.text.toArgb()
        }
        val bgColor=when(symbol){
            "coords","color","move","check" -> p.accent2.copy(alpha=.10f).toArgb()
            "close" -> p.panel.copy(alpha=.95f).toArgb()
            else -> p.panel2.copy(alpha=1f).toArgb()
        }
        val strokeColor=when(symbol){
            "coords","color","move","check" -> p.accent2.copy(alpha=.36f).toArgb()
            "close" -> p.border.toArgb()
            else -> p.border.toArgb()
        }
        val icon=TradeGlyph(this,symbol,tint)
        icon.contentDescription=description
        icon.background=GradientDrawable().apply{setColor(bgColor);cornerRadius=10*unit;setStroke(unit.roundToInt().coerceAtLeast(1),strokeColor)}
        icon.isFocusable=true
        icon.setOnClickListener{try{action()}catch(e:Exception){android.util.Log.e("ETERNITY","Overlay action: $description",e);Toast.makeText(this,e.message?:"Ошибка действия",Toast.LENGTH_SHORT).show()}}
        return icon
    }
    private fun cardBackground(p:Palette,u:Float)=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(p.panel.copy(alpha=1f).toArgb(),p.panel2.copy(alpha=1f).toArgb())).apply{cornerRadius=12*u;setStroke(u.roundToInt().coerceAtLeast(1),p.border.toArgb())}
    private fun overlayParams(w:Int,h:Int,x:Int,y:Int,extra:Int=0)=WindowManager.LayoutParams(w,h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED or extra,PixelFormat.TRANSLUCENT).apply {
        gravity=Gravity.TOP or Gravity.LEFT;this.x=x;this.y=y
        if(Build.VERSION.SDK_INT>=28)layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if(Build.VERSION.SDK_INT>=30)setFitInsetsTypes(0)
        // Request the fastest mode at the current physical resolution (OS may override).
        val d=displayManager.getDisplay(Display.DEFAULT_DISPLAY)
        if(d!=null){val current=d.mode;preferredRefreshRate=d.supportedModes.filter{it.physicalWidth==current.physicalWidth&&it.physicalHeight==current.physicalHeight}.maxOfOrNull{it.refreshRate}?:d.refreshRate}
    }
    private fun bg(color:Int,stroke:Int,r:Int=14)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat();setStroke(dp(1).coerceAtLeast(1),stroke)}
    private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private fun switchPanel(mode:TradePanelMode){
        if(mode==panelMode)return
        if(mode==TradePanelMode.COLLAPSED){expandedMode=panelMode;closeDebug()}
        else expandedMode=mode
        panelMode=mode
        buildPanel()
    }
    private fun buildPanel(){
        val f=frames?:return;if(stopped)return
        val old=params;palette=overlayPalette(this);val p=palette!!
        val u=overlayUnit(f,224,.60f);fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val width=px(panelMode.width);val height=px(panelMode.height)
        val lp=overlayParams(width,height,TradePanelGeometry.resizeAxis(f.width,old?.x,old?.width,width),TradePanelGeometry.resizeAxis(f.height,old?.y,old?.height,height))
        val nextBounds=Rect(lp.x,lp.y,lp.x+width,lp.y+height)
        // Protect both the old and new window area during the view replacement.
        panelRect=Rect(panelRect).apply{union(nextBounds)}
        removePanel(clearBounds=false)
        val box=FrameLayout(this);root=box;box.alpha=opacity
        box.background=GradientDrawable().apply{setColor(p.panel.copy(alpha=1f).toArgb());cornerRadius=8*u;setStroke(px(1),p.border.toArgb())};box.clipToOutline=true
        if(panelMode==TradePanelMode.COLLAPSED){
            // No animated particle layer in the small launcher; the running worker stays alive.
            val glyph=TradeGlyph(this,"snowflake",p.snowflake.toArgb()).apply{
                contentDescription="Развернуть 0.03 ETERNITY";isFocusable=true
                setOnClickListener{switchPanel(expandedMode)}
            }
            box.addView(glyph,FrameLayout.LayoutParams(px(28),px(28),Gravity.CENTER));drag(glyph)
            box.setOnClickListener{switchPanel(expandedMode)};drag(box)
        }else{
            val particles=TradeParticleSettings.read(this);val weather=TradeParticleSettings.weather(this).options
            if(particles.enabled||weather.any)box.addView(TradePanelParticles(this,particles,u,weather),FrameLayout.LayoutParams(width,height))
            val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(px(8),px(8),px(8),px(8))}
            box.addView(content,FrameLayout.LayoutParams(width,height))
            val heading=row();content.addView(heading,LinearLayout.LayoutParams(-1,px(23)))
            val information=panelMode==TradePanelMode.INFO
            fun headerButton(symbol:String,desc:String,action:()->Unit)=TradeGlyph(this,symbol,p.accent2.toArgb()).apply{
                contentDescription=desc;isFocusable=true;setOnClickListener{action()}
            }
            heading.addView(headerButton(if(information)"controls" else "info",if(information)"Управление" else "Информация"){
                switchPanel(if(information)TradePanelMode.CONTROLS else TradePanelMode.INFO)
            },LinearLayout.LayoutParams(px(23),-1))
            val center=row().apply{gravity=Gravity.CENTER}
            heading.addView(center,LinearLayout.LayoutParams(0,-1,1f))
            center.addView(TradeGlyph(this,"snowflake",p.snowflake.toArgb()),LinearLayout.LayoutParams(px(18),px(18)).apply{marginEnd=px(4)})
            val title=overlayText("0.03 ETERNITY",14f,u,p.text.toArgb()).apply{setTypeface(null,Typeface.BOLD)}
            center.addView(title,LinearLayout.LayoutParams(-2,-1));drag(center);drag(title)
            heading.addView(headerButton("min","Свернуть в снежинку"){switchPanel(TradePanelMode.COLLAPSED)},LinearLayout.LayoutParams(px(23),-1))
            if(information){
                val body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
                content.addView(body,LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=px(5)})
                listOf("Запрос","Лот","Баланс","Режим").forEachIndexed{i,label->
                    if(i>0)body.addView(View(this).apply{setBackgroundColor(p.border.toArgb())},LinearLayout.LayoutParams(-1,px(1)))
                    val r=row().apply{setPadding(px(4),0,px(4),0)}
                    body.addView(r,LinearLayout.LayoutParams(-1,0,1f))
                    val name=overlayText(label,12f,u,p.text.toArgb()).apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL;setTypeface(null,Typeface.BOLD)}
                    r.addView(name,LinearLayout.LayoutParams(0,-1,1f))
                    val value=overlayText("—",13f,u,p.accent2.toArgb()).apply{gravity=Gravity.END or Gravity.CENTER_VERTICAL;setTypeface(null,Typeface.BOLD)}
                    r.addView(value,LinearLayout.LayoutParams(0,-1,1.35f));infoValues.add(value)
                }
            }else{
                val controls=row();content.addView(controls,LinearLayout.LayoutParams(-1,0,1f).apply{topMargin=px(6)})
                fun control(symbol:String,desc:String,action:()->Unit):TradeGlyph{
                    val glyph=TradeGlyph(this,symbol,p.accent2.toArgb())
                    glyph.background=GradientDrawable().apply{setColor(p.panel2.copy(alpha=1f).toArgb());cornerRadius=5*u;setStroke(px(1),p.border.toArgb())}
                    glyph.contentDescription=desc;glyph.isFocusable=true;glyph.setOnClickListener{try{action()}catch(e:Exception){android.util.Log.e("ETERNITY","Panel action: $desc",e);Toast.makeText(this,e.message?:"Ошибка действия",Toast.LENGTH_SHORT).show()}}
                    controls.addView(glyph,LinearLayout.LayoutParams(0,-1,1f).apply{if(controls.childCount>0)marginStart=px(6)})
                    return glyph
                }
                play=control(if(running.get())"stop" else "play","Запустить / остановить"){if(running.get())stopTrading() else startTrading()}
                control("document","Отладка"){if(debugRoot==null)openDebug() else closeDebug()}
                control("power","Выключить"){if(running.get()||worker!=null)Toast.makeText(this,"Скрипт выключен. Проверь активный заказ",Toast.LENGTH_LONG).show();stopSelf()}
            }
        }
        params=lp
        box.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->refreshBounds()}
        try{wm.addView(box,lp);box.post{if(root===box)refreshBounds()};updatePanel()}catch(e:Exception){android.util.Log.e("ETERNITY","Panel layout",e);stopSelf()}
    }
    private fun openDebug(){
        val f=frames?:return;val p=palette?:return
        val u=overlayUnit(f,260,.75f);fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val width=px(260);val height=px(174)
        val box=FrameLayout(this);debugRoot=box;box.alpha=opacity;box.background=cardBackground(p,u);box.clipToOutline=true
        val col=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(px(8),px(8),px(8),px(8))};box.addView(col,FrameLayout.LayoutParams(-1,-1))
        val header=row();col.addView(header,LinearLayout.LayoutParams(-1,px(27)))
        val title=overlayText("Отладка",14f,u,p.text.toArgb()).apply{gravity=Gravity.CENTER_VERTICAL or Gravity.START;setTypeface(null,Typeface.BOLD)};header.addView(title,LinearLayout.LayoutParams(0,-1,1f))
        header.addView(overlayButton("close","Закрыть отладку",u){closeDebug()},LinearLayout.LayoutParams(px(30),-1))
        val scroll=ScrollView(this);col.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        debugLog=overlayText("",12f,u,p.text.toArgb()).apply{setTypeface(null,Typeface.BOLD);isSingleLine=false;maxLines=Int.MAX_VALUE;ellipsize=null;gravity=Gravity.START or Gravity.TOP};scroll.addView(debugLog,FrameLayout.LayoutParams(-1,-2))
        val panel=params;val below=(panel?.y?:0)+(root?.height?:0)+px(8)
        val initialY=if(below+height<=f.height)below else ((panel?.y?:0)-height-px(8)).coerceAtLeast(0)
        val lp=overlayParams(width,height,TradeOverlayGeometry.centered(f.width,width),initialY);debugParams=lp;debugRect=Rect(lp.x,lp.y,lp.x+width,lp.y+height)
        val debugMove=OverlayMove(box,lp,::refreshDebugBounds)
        title.setOnTouchListener(object:View.OnTouchListener{
            private var downRawX=0f;private var downRawY=0f;private var startX=0;private var startY=0
            override fun onTouch(v:View,e:MotionEvent):Boolean{
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{downRawX=e.rawX;downRawY=e.rawY;startX=lp.x;startY=lp.y}
                    MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                        debugMove.move((startX+(e.rawX-downRawX).roundToInt()).coerceIn(0,(f.width-width).coerceAtLeast(0)),(startY+(e.rawY-downRawY).roundToInt()).coerceIn(0,(f.height-height).coerceAtLeast(0)))
                    }
                };return true
            }
        })
        box.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->refreshDebugBounds()}
        try{wm.addView(box,lp);box.post{refreshDebugBounds()};updatePanel()}catch(e:Exception){closeDebug();Toast.makeText(this,"Не удалось открыть отладку",Toast.LENGTH_SHORT).show()}
    }
    private fun refreshDebugBounds(){val v=debugRoot?:return;val a=IntArray(2);v.getLocationOnScreen(a);debugRect=Rect(a[0],a[1],a[0]+v.width,a[1]+v.height)}
    private fun closeDebug(){debugRoot?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};debugRoot=null;debugParams=null;debugLog=null;debugRect=Rect()}
    private inner class OverlayMove(private val view:View,private val lp:WindowManager.LayoutParams,private val after:()->Unit){
        private var queued=false;private var nx=lp.x;private var ny=lp.y
        fun move(x:Int,y:Int){
            nx=x;ny=y
            if(queued)return
            queued=true
            view.postOnAnimation{
                queued=false
                if(stopped||!view.isAttachedToWindow)return@postOnAnimation
                if(nx==lp.x&&ny==lp.y)return@postOnAnimation
                lp.x=nx;lp.y=ny
                try{wm.updateViewLayout(view,lp);after()}catch(e:Exception){android.util.Log.e("ETERNITY","Move overlay",e)}
            }
        }
    }
    private fun drag(v:View){
        v.setOnTouchListener(object:View.OnTouchListener{
            var sx=0f;var sy=0f;var x=0;var y=0;var moved=false;var mover:OverlayMove?=null
            override fun onTouch(view:View,event:MotionEvent):Boolean{
                val lp=params?:return false;val r=root?:return false;val f=frames?:return false
                when(event.actionMasked){
                    MotionEvent.ACTION_DOWN->{sx=event.rawX;sy=event.rawY;x=lp.x;y=lp.y;moved=false;mover=OverlayMove(r,lp,::refreshBounds);return true}
                    MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                        val dx=event.rawX-sx;val dy=event.rawY-sy
                        if(abs(dx)+abs(dy)>dp(2))moved=true
                        if(moved)mover?.move((x+dx.roundToInt()).coerceIn(0,(f.width-r.width).coerceAtLeast(0)),(y+dy.roundToInt()).coerceIn(0,(f.height-r.height).coerceAtLeast(0)))
                        else if(event.actionMasked==MotionEvent.ACTION_UP)view.performClick()
                        return true
                    }
                    MotionEvent.ACTION_CANCEL->return true
                };return false
            }
        })
    }
    private fun refreshBounds(){val r=root?:return;if(r.width<=0||r.height<=0)return;val a=IntArray(2);r.getLocationOnScreen(a);panelRect=Rect(a[0],a[1],a[0]+r.width,a[1]+r.height)}
    private fun removePanel(clearBounds:Boolean=true){root?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};root=null;play=null;infoValues.clear();if(clearBounds)panelRect=Rect()}
    private fun updatePanel(){
        if(lastMessage!=loggedMessage){loggedMessage=lastMessage;if(history.size>=24)history.removeFirst();history.addLast(lastMessage)}
        val s=lastStatus
        if(infoValues.size==4){
            fun money(v:Long?)=v?.let{TradePrice.format(it)+" G"}?:"—"
            val values=listOf(money(s.request),money(s.lot),money(s.balance),"+0.01 G")
            infoValues.forEachIndexed{i,v->if(v.text.toString()!=values[i])v.text=values[i]}
        }
        val logText="Запрос: ${s.request?.let(TradePrice::format)?:"—"}\nЛот: ${s.lot?.let(TradePrice::format)?:"—"}\nПеребивы: ${s.bids} · Покупки: ${s.purchases}\nСостояние: $lastMessage\n\n"+history.joinToString("\n")
        debugLog?.let{if(it.text.toString()!=logText)it.text=logText}
        play?.icon=if(running.get())"stop" else "play"
        play?.contentDescription=if(running.get())"Остановить" else "Запустить"
    }
    private fun pointClear(s:TradeSelection,rect:Boolean):Boolean {
        fun overlaps(r:Rect)=if(rect)Rect.intersects(r,Rect(s.x,s.y,s.x2,s.y2)) else r.contains(s.x,s.y)
        return !overlaps(panelRect)&&!overlaps(debugRect)
    }
    private fun startTrading(){
        if(worker!=null)return;val f=frames?:return;val c=TradeStore.read(this)
        if(!captureAligned){lastMessage="Выбери весь экран";updatePanel();Toast.makeText(this,lastMessage,Toast.LENGTH_SHORT).show();return}
        if(TradeAccessibility.instance==null){lastMessage="Включи спец. возможности";updatePanel();Toast.makeText(this,lastMessage,Toast.LENGTH_SHORT).show();return}
        if(!c.ready(f.width,f.height)){lastMessage=if(c.target.isBlank())"Привяжи рынок в пипетке" else "Настрой координаты";updatePanel();Toast.makeText(this,lastMessage,Toast.LENGTH_SHORT).show();return}
        if(TradeAccessibility.instance?.activeApp()!=c.target){lastMessage="Открой настроенный рынок";updatePanel();Toast.makeText(this,lastMessage,Toast.LENGTH_SHORT).show();return}
        running.set(true);lastStatus=TradeStatus();lastMessage="Запуск";updatePanel()
        worker=Thread({try{TradeEngine(this,f,c,{running.get()&&!stopped&&captureAligned},::pointClear,{panelMode==TradePanelMode.INFO}){s->main.post{if(!stopped){lastStatus=s;lastMessage=s.message;updatePanel()}}}.run()}catch(e:Exception){android.util.Log.e("ETERNITY","Trade worker",e);main.post{lastMessage=e.message?:"Ошибка движка"}}finally{main.post{worker=null;running.set(false);updatePanel()}}},"ETERNITY-trade").also{it.start()}
    }
    private fun stopTrading(){running.set(false);lastMessage="Остановка";updatePanel()}
    private fun openPicker(f:TradeFrames){
        val p=palette?:overlayPalette(this)
        // Standalone picker and calibration are deliberately separate modes.
        val calibration=wizard||selectedField!=null
        val state=TradePickerState(selectedField,wizard)
        val u=overlayUnit(f,210,.64f)
        fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val width=px(210);val height=px(7)*2+px(88)+px(4)+px(44)+(if(calibration)px(46)+px(30) else 0)
        val wrapper=FrameLayout(this);picker=wrapper
        wrapper.background=cardBackground(p,u);wrapper.clipToOutline=true
        val outer=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(px(7),px(7),px(7),px(7))}
        wrapper.addView(outer,FrameLayout.LayoutParams(width,height))
        val coords=overlayText("—",11f,u,p.muted.toArgb()).apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL}
        val value=overlayText("—",15f,u,p.text.toArgb()).apply{gravity=Gravity.START or Gravity.CENTER_VERTICAL;setTypeface(null,Typeface.BOLD)}
        val swatchBackground=bg(p.panel2.toArgb(),p.border.toArgb(),8)
        val swatch=View(this).apply{background=swatchBackground}
        var sx=f.width/2;var sy=f.height/5
        val side=15;val pixels=IntArray(side*side)
        var sampled=false;var lastSequence=-1L;var lastX=-1;var lastY=-1;var lastHash=0
        var minSequence=-1L;var sampleAfter=0L
        val zoom=PixelZoomView(this,side,pixels)
        val location=IntArray(2)
        fun outsidePicker():Boolean{
            if(!wrapper.isAttachedToWindow)return false
            wrapper.getLocationOnScreen(location)
            val half=side/2
            return TradeOverlayGeometry.patchClear(sx,sy,half,location[0],location[1],location[0]+wrapper.width,location[1]+wrapper.height)
        }
        fun clearSample(){sampled=false;if(value.text.toString()!="—"){value.text="—";swatchBackground.setColor(p.panel2.toArgb())};zoom.available=false}
        fun sample(force:Boolean=false):Boolean{
            if(stopped||picker!==wrapper||!captureAligned){clearSample();return false}
            if(!outsidePicker()){clearSample();return false}
            val seq=f.seq();val now=SystemClock.uptimeMillis()
            if(seq<=minSequence||now<sampleAfter){clearSample();return false}
            if(!force&&sampled&&seq==lastSequence&&sx==lastX&&sy==lastY)return true
            val actualSequence=f.sampleFrame(sx,sy,side,pixels)
            sampled=actualSequence>minSequence&&actualSequence>=0L
            if(!sampled){clearSample();return false}
            lastSequence=actualSequence;lastX=sx;lastY=sy
            val color=pixels[side*side/2];val text=(color and 0xffffff).toString()
            if(value.text.toString()!=text){value.text=text;swatchBackground.setColor(color)}
            val hash=pixels.contentHashCode()
            if(hash!=lastHash||!zoom.available){lastHash=hash;zoom.available=true;zoom.refresh()}
            return true
        }
        fun moveTarget(x:Int,y:Int){
            val point=TradeOverlayGeometry.point(x,y,f.width,f.height)
            if(sx==point.first&&sy==point.second)return
            sx=point.first;sy=point.second;sampled=false
        }
        fun notice(text:String)=Toast.makeText(this,text,Toast.LENGTH_SHORT).show()
        fun icon(symbol:String,description:String,action:()->Unit)=overlayButton(symbol,description,u,action)
        fun addIcon(r:LinearLayout,v:View){r.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(px(3),px(3),px(3),px(3))})}
        val top=row();outer.addView(top,LinearLayout.LayoutParams(-1,px(88)))
        zoom.background=bg(p.panel2.toArgb(),p.border.toArgb(),5)
        zoom.clipToOutline=true
        top.addView(zoom,LinearLayout.LayoutParams(px(88),px(88)).apply{marginEnd=px(4)})
        val buttons=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};top.addView(buttons,LinearLayout.LayoutParams(0,-1,1f))
        val r1=row();buttons.addView(r1,LinearLayout.LayoutParams(-1,0,1f))
        addIcon(r1,icon("coords","Копировать координаты"){if(captureAligned&&outsidePicker())copy("$sx, $sy") else notice("Выбери точку вне пипетки")})
        addIcon(r1,icon("color","Копировать цвет числом"){if(sample(true))copy((pixels[side*side/2] and 0xffffff).toString()) else notice("Нет цвета в выбранной точке")})
        val r2=row();buttons.addView(r2,LinearLayout.LayoutParams(-1,0,1f))
        val aim=icon("move","Зажми и веди к нужной точке"){}
        aim.setOnTouchListener(object:View.OnTouchListener{
            var downX=0f;var downY=0f;var moved=false;var pointer=-1
            override fun onTouch(v:View,e:MotionEvent):Boolean{
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{pointer=e.getPointerId(0);downX=e.rawX;downY=e.rawY;moved=false;v.isPressed=true}
                    MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                        // The original button receives the gesture even outside the overlay.
                        if(e.findPointerIndex(pointer)!=0){v.isPressed=false;pointer=-1;return true}
                        if(abs(e.rawX-downX)+abs(e.rawY-downY)>px(2))moved=true
                        if(moved)moveTarget(e.rawX.roundToInt(),e.rawY.roundToInt())
                        if(e.actionMasked==MotionEvent.ACTION_UP){v.isPressed=false;pointer=-1;if(moved){sample(true)}else v.performClick()}
                    }
                    MotionEvent.ACTION_CANCEL,MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_POINTER_UP->{v.isPressed=false;pointer=-1}
                };return true
            }
        });addIcon(r2,aim)
        addIcon(r2,icon("close","Закрыть"){stopSelf()})
        val info=row().apply{background=bg(p.panel2.toArgb(),p.border.toArgb(),10);setPadding(px(8),px(4),px(8),px(4))}
        outer.addView(info,LinearLayout.LayoutParams(-1,px(44)).apply{topMargin=px(4)})
        info.addView(swatch,LinearLayout.LayoutParams(px(31),px(31)).apply{marginEnd=px(8)})
        val numbers=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=Gravity.CENTER_VERTICAL}
        info.addView(numbers,LinearLayout.LayoutParams(0,-1,1f));numbers.addView(coords,LinearLayout.LayoutParams(-1,0,1f));numbers.addView(value,LinearLayout.LayoutParams(-1,0,1.25f))
        coords.text="$sx, $sy"
        if(calibration){
            var anchorApp=""
            val fieldLabel=overlayText("",11f,u,p.text.toArgb()).apply{isSingleLine=false;maxLines=3;gravity=Gravity.CENTER_VERTICAL or Gravity.START}
            val fieldRow=row();outer.addView(fieldRow,LinearLayout.LayoutParams(-1,px(46)))
            fieldRow.addView(fieldLabel,LinearLayout.LayoutParams(0,-1,1f))
            val step=row();outer.addView(step,LinearLayout.LayoutParams(-1,px(30)))
            fun showStep(){
                val field=state.field
                fieldLabel.text=if(field==null)"Конец списка · ${TradeStore.read(this).selections.size}/${TradeField.entries.size} сохранено" else "${field.ordinal+1}/${TradeField.entries.size} · ${field.title}\n"+when(field.kind){2->if(state.anchor==null)"↖ Левый верхний угол" else "↘ Правый нижний угол\n↖ ${state.anchor?.first}, ${state.anchor?.second}";1->"Координата и цвет";else->"Координата кнопки"}
            }
            addIcon(step,icon("prev","Предыдущее поле"){if(state.anchor!=null)state.resetAnchor() else state.previous();anchorApp="";showStep()})
            addIcon(step,icon("next","Следующее поле"){state.next();anchorApp="";showStep()})
            val savePoint=icon("check","Сохранить точку"){
                val field=state.field?:run{notice("Выбери поле");return@icon}
                if(!captureAligned||!outsidePicker()){notice("Выбери точку вне пипетки");return@icon}
                if(field.kind==1&&!sample(true)){notice("Цвет пока недоступен");return@icon}
                val active=TradeAccessibility.instance?.activeApp().orEmpty()
                val current=TradeStore.read(this)
                if(active.isBlank()||active==packageName){notice("Открой нужное приложение и включи спец. возможности");return@icon}
                if(current.target.isNotBlank()&&current.target!=active){notice("Открыто другое приложение. Сбрось привязку в настройках");return@icon}
                if(state.anchor!=null&&anchorApp!=active){notice("Первый угол выбран в другом приложении");return@icon}
                val selection=state.select(sx,sy,if(field.kind==1)pixels[side*side/2] else 0)
                if(selection==null){anchorApp=active;showStep();return@icon}
                if(!selection.valid(field,f.width,f.height)){notice("Некорректная область");return@icon}
                val saved=try{TradeStore.update(this){old->val same=old.width==f.width&&old.height==f.height;old.copy(width=f.width,height=f.height,target=active,selections=(if(same)old.selections else emptyMap())+(field to selection))}}catch(e:Exception){android.util.Log.e("ETERNITY","Save coordinates",e);false}
                if(!saved||TradeStore.read(this).selections[field]!=selection){notice("Ошибка сохранения");return@icon}
                state.advance();anchorApp="";showStep();notice("Сохранено: ${field.title}")
            }
            val saveRow=row().apply{gravity=Gravity.CENTER; background=GradientDrawable().apply{setColor(p.accent2.copy(alpha=.18f).toArgb());cornerRadius=4*u;setStroke(px(1),p.border.toArgb())};contentDescription="Сохранить";isFocusable=true;setOnClickListener{savePoint.performClick()}}
            saveRow.addView(TradeGlyph(this,"check",p.accent2.toArgb()),LinearLayout.LayoutParams(px(25),-1));saveRow.addView(overlayText("Сохранить",10f,u,p.text.toArgb()),LinearLayout.LayoutParams(-2,-1))
            step.addView(saveRow,LinearLayout.LayoutParams(0,-1,2.1f).apply{setMargins(px(3),px(3),px(3),px(3))});showStep()
        }
        val lp=overlayParams(width,height,px(8),((f.height-height)/2).coerceAtLeast(0))
        val pickerMove=OverlayMove(wrapper,lp){minSequence=f.seq();sampleAfter=SystemClock.uptimeMillis()+45;clearSample()}
        // Move the card by its readout or preview, never by creating a separate reticle.
        val panelDrag=object:View.OnTouchListener{
            var x=0;var y=0;var dx=0f;var dy=0f
            override fun onTouch(v:View,e:MotionEvent):Boolean{
                when(e.actionMasked){
                    MotionEvent.ACTION_DOWN->{x=lp.x;y=lp.y;dx=e.rawX;dy=e.rawY}
                    MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                        val nx=(x+(e.rawX-dx).roundToInt()).coerceIn(0,(f.width-width).coerceAtLeast(0));val ny=(y+(e.rawY-dy).roundToInt()).coerceIn(0,(f.height-height).coerceAtLeast(0))
                        pickerMove.move(nx,ny)
                    }
                };return true
            }
        }
        listOf(zoom,info,swatch,numbers,coords,value).forEach{it.setOnTouchListener(panelDrag)}
        wm.addView(wrapper,lp)
        wrapper.postOnAnimation(object:Runnable{
            var shownX=-1;var shownY=-1
            override fun run(){
                if(stopped||picker!==wrapper||!wrapper.isAttachedToWindow)return
                if(shownX!=sx||shownY!=sy){shownX=sx;shownY=sy;coords.text="$sx, $sy"}
                try{sample()}catch(e:Exception){clearSample();android.util.Log.e("ETERNITY","Picker sample",e)}
                wrapper.postOnAnimation(this)
            }
        })
    }
    private fun copy(s:String){(getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ETERNITY",s))}
    private fun closePicker(){picker?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};picker=null}
    override fun onDestroy(){
        stopped=true;live=false;running.set(false);worker?.interrupt();main.removeCallbacksAndMessages(null)
        closePicker();closeDebug();removePanel()
        try{displayManager.unregisterDisplayListener(displayListener)}catch(_:Exception){}
        try{display?.release()}catch(_:Exception){}
        try{projection?.unregisterCallback(projectionCallback);projection?.stop()}catch(_:Exception){}
        try{frames?.close()}catch(_:Exception){}
        captureThread.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()
    }
}
