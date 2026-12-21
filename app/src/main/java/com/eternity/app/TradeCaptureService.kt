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
    private var crosshair: View?=null
    private var panelText: TextView?=null
    private var play: TextView?=null
    private var collapsed=false
    private var opacity=.92f
    private var showOpacity=false
    private var selectedField: TradeField?=null
    private var pickerMode=false
    private var wizard=false
    private var outline: View?=null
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
        override fun onDisplayChanged(displayId:Int){if(displayId!=Display.DEFAULT_DISPLAY)return; val d=displayManager.getDisplay(displayId)?:return;val m=android.util.DisplayMetrics();d.getRealMetrics(m);val f=frames?:return;if(d.rotation!=rotation||m.widthPixels!=f.width||m.heightPixels!=f.height){android.util.Log.w("ETERNITY", "Display changed; capture retained until user closes") }}
    }
    override fun onBind(intent:Intent?)=null
    override fun onCreate(){super.onCreate();wm=getSystemService(WINDOW_SERVICE) as WindowManager;displayManager=getSystemService(DISPLAY_SERVICE) as DisplayManager;captureThread=HandlerThread("ETERNITY-frames").apply{start()};density=resources.displayMetrics.density}
    override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int {
        if(intent?.action=="stop"){stopSelf();return START_NOT_STICKY}
        if(live)return START_NOT_STICKY
        if(Build.VERSION.SDK_INT<26 || !android.provider.Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}
        try {
            val nm=getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL,"ETERNITY",NotificationManager.IMPORTANCE_LOW))
            val stop=PendingIntent.getService(this,1,Intent(this,TradeCaptureService::class.java).setAction("stop"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val notification=Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.ic_launcher).setContentTitle("0.03 ETERNITY").setContentText("Захват экрана").setOngoing(true).addAction(Notification.Action.Builder(null,"Стоп",stop).build()).build()
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTIFICATION,notification,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION) else startForeground(NOTIFICATION,notification)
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
        }catch(e:Exception){Toast.makeText(this,e.message?:"Ошибка захвата",Toast.LENGTH_LONG).show();stopSelf()}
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
    private fun overlayButton(symbol:String, description:String, unit:Float, action:()->Unit):TextView =
        overlayText(symbol,17f,unit,palette!!.accent2.toArgb()).apply {
            contentDescription=description;background=bg(palette!!.panel2.toArgb(),palette!!.border.toArgb(),7)
            setOnClickListener{try{action()}catch(e:Exception){android.util.Log.e("ETERNITY","Overlay action: $description",e);Toast.makeText(this@TradeCaptureService,e.message?:"Ошибка действия",Toast.LENGTH_SHORT).show()}}
        }
    private fun overlayParams(w:Int,h:Int,x:Int,y:Int,extra:Int=0)=WindowManager.LayoutParams(w,h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or extra,PixelFormat.TRANSLUCENT).apply {
        gravity=Gravity.TOP or Gravity.LEFT;this.x=x;this.y=y
        if(Build.VERSION.SDK_INT>=28)layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        if(Build.VERSION.SDK_INT>=30)setFitInsetsTypes(0)
    }
    private fun bg(color:Int,stroke:Int,r:Int=14)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat();setStroke(dp(1).coerceAtLeast(1),stroke)}
    private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private fun buildPanel(){
        val f=frames?:return;if(stopped)return
        val old=params;removePanel();palette=overlayPalette(this);val p=palette!!
        val u=overlayUnit(f,184,.43f);fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val width=px(if(collapsed)40 else 184)
        val height=px(if(collapsed)40 else if(showOpacity)144 else 112)
        val box=FrameLayout(this);root=box;box.alpha=opacity
        box.background=bg(p.panel.copy(alpha=1f).toArgb(),p.border.toArgb(),10);box.clipToOutline=true
        // Fixed dimensions for the window AND all children; particles cannot affect measurement.
        if(!collapsed)box.addView(TradePanelParticles(this,p.accent2.toArgb()),FrameLayout.LayoutParams(width,height))
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(px(5),px(4),px(5),px(4))}
        box.addView(content,FrameLayout.LayoutParams(width,height))
        val title=overlayText(if(collapsed)"❄" else "0.03 ETERNITY",if(collapsed)23f else 13f,u,p.accent2.toArgb()).apply{setTypeface(null,Typeface.BOLD)}
        content.addView(title,LinearLayout.LayoutParams(-1,px(if(collapsed)32 else 20)));drag(title)
        if(collapsed)title.setOnClickListener{collapsed=false;buildPanel()}
        else {
            panelText=overlayText("",11f,u,p.text.toArgb()).apply{isSingleLine=false;maxLines=3;setLineSpacing(0f,1f)}
            content.addView(panelText,LinearLayout.LayoutParams(-1,px(48)))
            val controls=row();content.addView(controls,LinearLayout.LayoutParams(-1,px(32)))
            fun control(v:View){controls.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(px(2),0,px(2),0)})}
            play=overlayButton(if(running.get())"■" else "▶","Запустить / остановить",u){if(running.get())stopTrading() else startTrading()};control(play!!)
            control(overlayButton("−","Свернуть",u){collapsed=true;showOpacity=false;buildPanel()})
            control(overlayButton("×","Закрыть",u){stopSelf()})
            title.setOnLongClickListener{showOpacity=!showOpacity;buildPanel();true}
            if(showOpacity){val seek=SeekBar(this).apply{max=65;progress=((opacity-.35f)*100).roundToInt().coerceIn(0,65);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean){if(user){opacity=.35f+v/100f;root?.alpha=opacity}};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){TradeStore.update(this@TradeCaptureService){it.copy(opacity=opacity)}}})};content.addView(seek,LinearLayout.LayoutParams(-1,px(32)))}
        }
        val lp=overlayParams(width,height,(old?.x?:px(12)).coerceIn(0,(f.width-width).coerceAtLeast(0)),(old?.y?:px(40)).coerceIn(0,(f.height-height).coerceAtLeast(0)))
        params=lp;box.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->refreshBounds()};wm.addView(box,lp);box.post{refreshBounds()};updatePanel()
        android.util.Log.i("ETERNITY","Trade panel ${width}x${height}px on ${f.width}x${f.height}")
    }
    private fun drag(v:View){v.setOnTouchListener(object:View.OnTouchListener{var sx=0f;var sy=0f;var x=0;var y=0;var moved=false;override fun onTouch(view:View,event:MotionEvent):Boolean{val lp=params?:return false;val r=root?:return false;val f=frames?:return false;when(event.actionMasked){MotionEvent.ACTION_DOWN->{sx=event.rawX;sy=event.rawY;x=lp.x;y=lp.y;moved=false;return true};MotionEvent.ACTION_MOVE->{val dx=event.rawX-sx;val dy=event.rawY-sy;if(abs(dx)+abs(dy)>dp(5))moved=true;if(moved){lp.x=(x+dx.toInt()).coerceIn(0,(f.width-r.width).coerceAtLeast(0));lp.y=(y+dy.toInt()).coerceIn(0,(f.height-r.height).coerceAtLeast(0));wm.updateViewLayout(r,lp);refreshBounds()};return true};MotionEvent.ACTION_UP->{if(!moved){if(event.eventTime-event.downTime>=500 && view.isLongClickable)view.performLongClick() else view.performClick()};return true};MotionEvent.ACTION_CANCEL->return true};return false}})}
    private fun refreshBounds(){val r=root?:return;val a=IntArray(2);r.getLocationOnScreen(a);panelRect=Rect(a[0],a[1],a[0]+r.width,a[1]+r.height)}
    private fun removePanel(){root?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};root=null;panelText=null;play=null;panelRect=Rect()}
    private fun updatePanel(){val s=lastStatus;panelText?.text="Запрос ${s.request?.let(TradePrice::format)?:"—"} · Лот ${s.lot?.let(TradePrice::format)?:"—"}\nПеребивы ${s.bids} · Покупки ${s.purchases}\n$lastMessage";play?.text=if(running.get())"■" else "▶"}
    private fun pointClear(s:TradeSelection,rect:Boolean):Boolean {val r=panelRect;return if(rect)!Rect.intersects(r,Rect(s.x,s.y,s.x2,s.y2)) else !r.contains(s.x,s.y)}
    private fun startTrading(){
        if(worker!=null)return;val f=frames?:return;val c=TradeStore.read(this)
        if(!captureAligned){lastMessage="Выбери весь экран";updatePanel();return}
        if(TradeAccessibility.instance==null){lastMessage="Включи спец. возможности";updatePanel();return}
        if(!c.ready(f.width,f.height)){lastMessage="Настрой координаты и лимит";updatePanel();return}
        if(TradeAccessibility.instance?.activeApp()!=c.target){lastMessage="Открой настроенный рынок";updatePanel();return}
        running.set(true);lastStatus=TradeStatus();lastMessage="Запуск";updatePanel()
        worker=Thread({try{TradeEngine(this,f,c,{running.get()&&!stopped&&captureAligned},::pointClear){s->main.post{if(!stopped){lastStatus=s;lastMessage=s.message;updatePanel()}}}.run()}catch(e:Exception){android.util.Log.e("ETERNITY","Trade worker",e);main.post{lastMessage=e.message?:"Ошибка движка"}}finally{main.post{worker=null;running.set(false);updatePanel()}}},"ETERNITY-trade").also{it.start()}
    }
    private fun stopTrading(){running.set(false);lastMessage="Остановка";updatePanel()}
    private fun openPicker(f:TradeFrames){
        val p=palette?:overlayPalette(this)
        val state=TradePickerState(selectedField,wizard)
        val u=overlayUnit(f,210,.48f);fun px(n:Int)=(n*u).roundToInt().coerceAtLeast(1)
        val width=px(210);val height=px(180)
        val wrapper=FrameLayout(this);picker=wrapper
        wrapper.background=bg(p.panel.copy(alpha=1f).toArgb(),p.border.toArgb(),10)
        val outer=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(px(6),px(5),px(6),px(5))}
        wrapper.addView(outer,FrameLayout.LayoutParams(width,height))
        val readout=overlayText("—",11f,u,p.text.toArgb());val swatch=View(this)
        var sx=f.width/2;var sy=f.height/2
        val side=15;val pixels=IntArray(side*side);var lastMove=0L;var sampled=false;var lastSequence=-1L
        val markerSize=px(56).coerceAtLeast(44)
        val marker=object:View(this){val pen=Paint(Paint.ANTI_ALIAS_FLAG);override fun onDraw(c:Canvas){
            val x=width/2f;val y=height/2f;val gap=max(12f,markerSize*.26f);val edge=markerSize*.45f
            for(col in listOf(Color.BLACK,Color.WHITE)){pen.color=col;pen.strokeWidth=if(col==Color.BLACK)3f else 1.5f;pen.style=Paint.Style.STROKE
                c.drawCircle(x,y,gap,pen);c.drawLine(x-edge,y,x-gap,y,pen);c.drawLine(x+gap,y,x+edge,y,pen);c.drawLine(x,y-edge,x,y-gap,pen);c.drawLine(x,y+gap,x,y+edge,pen)}
        }};crosshair=marker
        val mp=overlayParams(markerSize,markerSize,sx-markerSize/2,sy-markerSize/2)
        val borderView=object:View(this){val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=p.accent2.toArgb();style=Paint.Style.STROKE;strokeWidth=2f};override fun onDraw(c:Canvas){c.drawRect(1f,1f,(width-1).toFloat(),(height-1).toFloat(),pen)}}
        outline=borderView
        val borderParams=overlayParams(1,1,0,0,WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE).apply{alpha=.55f}
        fun drawOutline(){
            val a=state.anchor
            if(a==null){if(borderView.isAttachedToWindow)wm.removeViewImmediate(borderView);return}
            // Only the selected rectangle occupies an overlay window, never the entire screen.
            val gap=10;val left=(min(a.first,sx)-gap).coerceAtLeast(0);val top=(min(a.second,sy)-gap).coerceAtLeast(0)
            borderParams.x=left;borderParams.y=top;borderParams.width=(max(a.first,sx)+gap-left).coerceIn(1,f.width-left);borderParams.height=(max(a.second,sy)+gap-top).coerceIn(1,f.height-top)
            if(borderView.isAttachedToWindow)wm.updateViewLayout(borderView,borderParams) else wm.addView(borderView,borderParams)
            borderView.invalidate()
        }
        val zoom=object:View(this){val pen=Paint();override fun onDraw(c:Canvas){val step=width.toFloat()/side;for(j in 0 until side)for(i in 0 until side){pen.color=pixels[j*side+i];c.drawRect(i*step,j*step,(i+1)*step,(j+1)*step,pen)};pen.color=Color.WHITE;pen.style=Paint.Style.STROKE;pen.strokeWidth=2f;c.drawRect(7*step,7*step,8*step,8*step,pen);pen.style=Paint.Style.FILL}}
        val loc=IntArray(2);val markerLoc=IntArray(2)
        fun syncMarker(){if(marker.isAttachedToWindow){marker.getLocationOnScreen(markerLoc);sx=(markerLoc[0]+marker.width/2).coerceIn(0,f.width-1);sy=(markerLoc[1]+marker.height/2).coerceIn(0,f.height-1)}}
        fun outsidePicker():Boolean {
            wrapper.getLocationOnScreen(loc)
            return wrapper.width<=0 || sx !in (loc[0]-side)..(loc[0]+wrapper.width+side) || sy !in (loc[1]-side)..(loc[1]+wrapper.height+side)
        }
        fun sample(force:Boolean=false):Boolean{
            if(stopped||picker!==wrapper||!captureAligned)return false
            syncMarker()
            if(!outsidePicker()){readout.text="$sx, $sy · ↔";sampled=false;return false}
            if(SystemClock.uptimeMillis()-lastMove<90){sampled=false;return false}
            val seq=f.seq();if(!force&&sampled&&seq==lastSequence)return true
            sampled=f.sample(sx,sy,side,pixels)
            if(sampled){lastSequence=seq;val color=pixels[side*side/2];val text="$sx, $sy · ${color and 0xffffff}";if(readout.text.toString()!=text)readout.text=text;swatch.setBackgroundColor(color);zoom.invalidate()}
            return sampled
        }
        marker.setOnTouchListener(object:View.OnTouchListener{var dx=0f;var dy=0f;var x=0;var y=0;override fun onTouch(v:View,e:MotionEvent):Boolean{try{when(e.actionMasked){MotionEvent.ACTION_DOWN->{dx=e.rawX;dy=e.rawY;x=mp.x;y=mp.y};MotionEvent.ACTION_MOVE->{mp.x=(x+(e.rawX-dx).toInt()).coerceIn(-markerSize/2,f.width-markerSize/2-1);mp.y=(y+(e.rawY-dy).toInt()).coerceIn(-markerSize/2,f.height-markerSize/2-1);sx=(mp.x+markerSize/2).coerceIn(0,f.width-1);sy=(mp.y+markerSize/2).coerceIn(0,f.height-1);wm.updateViewLayout(marker,mp);lastMove=SystemClock.uptimeMillis();sampled=false;drawOutline()};MotionEvent.ACTION_UP->{lastMove=SystemClock.uptimeMillis();marker.post{if(!stopped&&picker===wrapper){syncMarker();drawOutline()}}}}}catch(e:Exception){android.util.Log.e("ETERNITY","Picker drag",e)};return true}})
        fun notice(text:String)=Toast.makeText(this,text,Toast.LENGTH_SHORT).show()
        fun icon(symbol:String,description:String,action:()->Unit)=overlayButton(symbol,description,u,action)
        fun addIcon(r:LinearLayout,v:View){r.addView(v,LinearLayout.LayoutParams(0,-1,1f).apply{setMargins(px(2),px(2),px(2),px(2))})}
        val top=row();outer.addView(top,LinearLayout.LayoutParams(-1,px(66)));top.addView(zoom,LinearLayout.LayoutParams(px(66),px(66)))
        val buttons=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};top.addView(buttons,LinearLayout.LayoutParams(0,-1,1f))
        val r1=row();buttons.addView(r1,LinearLayout.LayoutParams(-1,0,1f));addIcon(r1,icon("⌖","Копировать координаты"){syncMarker();copy("$sx, $sy")});addIcon(r1,icon("◉","Копировать цвет"){if(sample(true))copy((pixels[side*side/2] and 0xffffff).toString())})
        val r2=row();buttons.addView(r2,LinearLayout.LayoutParams(-1,0,1f));addIcon(r2,icon("⧉","Копировать координаты и цвет"){if(sample(true))copy("$sx, $sy, ${pixels[side*side/2] and 0xffffff}")});addIcon(r2,icon("×","Закрыть"){stopSelf()})
        val info=row();outer.addView(info,LinearLayout.LayoutParams(-1,px(22)));info.addView(swatch,LinearLayout.LayoutParams(px(16),px(16)));info.addView(readout,LinearLayout.LayoutParams(0,-1,1f))
        val fieldButton=overlayText("",11f,u,p.text.toArgb()).apply{isSingleLine=false;maxLines=2;background=bg(p.panel2.toArgb(),p.border.toArgb(),7)};outer.addView(fieldButton,LinearLayout.LayoutParams(-1,px(40)))
        fun showStep(){val field=state.field;fieldButton.text=if(field==null)if(state.completed)"Все координаты сохранены" else "Выбрать поле" else (if(state.isWizard)"${field.ordinal+1}/${TradeField.entries.size} · " else "")+field.title+if(field.kind==2)if(state.anchor==null)"\n↖ Левый верхний" else "\n↘ Правый нижний" else "";drawOutline()}
        fieldButton.setOnClickListener{try{if(!state.isWizard||state.completed){state.cycle();showStep()}}catch(e:Exception){android.util.Log.e("ETERNITY","Picker field",e)}}
        fieldButton.setOnLongClickListener{state.startWizard();showStep();true}
        val bottom=row();outer.addView(bottom,LinearLayout.LayoutParams(-1,px(36)))
        addIcon(bottom,icon("↶","Сбросить текущий угол"){state.resetAnchor();showStep()})
        addIcon(bottom,icon("≡","Начать настройку всех координат"){state.startWizard();showStep()})
        addIcon(bottom,icon("✓","Зафиксировать"){
            val field=state.field?:run{notice("Выбери поле");return@icon}
            if(!captureAligned){notice("Разреши захват всего экрана");return@icon}
            syncMarker()
            if(!outsidePicker()){notice("Перемести прицел за пределы панели");return@icon}
            val active=TradeAccessibility.instance?.activeApp().orEmpty()
            if(active.isBlank()||active==packageName){notice("Открой рынок и включи спец. возможности");return@icon}
            // Coordinate-only fields do not depend on OCR or the color sampler.
            if(field.kind==1&&!sample(true)){notice("Подожди кадр или перемести прицел");return@icon}
            val color=if(field.kind==1)pixels[side*side/2] else 0
            val selection=state.select(sx,sy,color)
            if(selection==null){showStep();return@icon}
            if(!selection.valid(field,f.width,f.height)){notice("Некорректная область");return@icon}
            val saved=try{TradeStore.update(this){old->val same=old.width==f.width&&old.height==f.height;old.copy(width=f.width,height=f.height,target=active,selections=(if(same)old.selections else emptyMap())+(field to selection))}}catch(e:Exception){android.util.Log.e("ETERNITY","Save coordinates",e);false}
            if(!saved||TradeStore.read(this).selections[field]!=selection){notice("Ошибка сохранения");return@icon}
            state.advance();showStep();notice(if(state.completed)"Все координаты сохранены" else "Сохранено: ${field.title}")
        });showStep()
        val lp=overlayParams(width,height,px(8),(f.height-height-px(16)).coerceAtLeast(0))
        readout.setOnTouchListener(object:View.OnTouchListener{var x=0;var y=0;var dx=0f;var dy=0f;override fun onTouch(v:View,e:MotionEvent):Boolean{try{when(e.actionMasked){MotionEvent.ACTION_DOWN->{x=lp.x;y=lp.y;dx=e.rawX;dy=e.rawY};MotionEvent.ACTION_MOVE->{lp.x=(x+(e.rawX-dx).toInt()).coerceIn(0,(f.width-width).coerceAtLeast(0));lp.y=(y+(e.rawY-dy).toInt()).coerceIn(0,(f.height-height).coerceAtLeast(0));wm.updateViewLayout(wrapper,lp)}}}catch(e:Exception){android.util.Log.e("ETERNITY","Picker panel drag",e)};return true}})
        wm.addView(marker,mp);wm.addView(wrapper,lp)
        main.post(object:Runnable{override fun run(){if(stopped||picker!==wrapper)return;try{sample()}catch(e:Exception){android.util.Log.e("ETERNITY","Picker sample",e)};main.postDelayed(this,100)}})
        android.util.Log.i("ETERNITY","Picker ${width}x${height}px on ${f.width}x${f.height}")
    }
    private fun copy(s:String){(getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ETERNITY",s))}
    private fun closePicker(){outline?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};outline=null;crosshair?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};crosshair=null;picker?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};picker=null;}
    override fun onDestroy(){
        stopped=true;live=false;running.set(false);worker?.interrupt();main.removeCallbacksAndMessages(null)
        closePicker();removePanel()
        try{displayManager.unregisterDisplayListener(displayListener)}catch(_:Exception){}
        try{display?.release()}catch(_:Exception){}
        try{projection?.unregisterCallback(projectionCallback);projection?.stop()}catch(_:Exception){}
        try{frames?.close()}catch(_:Exception){}
        captureThread.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()
    }
}
