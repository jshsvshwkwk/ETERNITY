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
    private var pickerBitmap: Bitmap?=null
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
    private var takingSnapshot=false
    private var stopped=false
    private var worker: Thread?=null
    private val running=AtomicBoolean(false)
    @Volatile private var panelRect=Rect()
    private var lastStatus=TradeStatus()
    private var lastMessage="Ожидание"
    private var palette: Palette?=null
    private val projectionCallback=object:MediaProjection.Callback(){
        override fun onStop(){stopSelf()}
        override fun onCapturedContentResize(width:Int,height:Int){val f=frames ?: return; if(width!=f.width || height!=f.height) stopSelf()}
    }
    private val displayListener=object:DisplayManager.DisplayListener{
        override fun onDisplayAdded(displayId:Int){}
        override fun onDisplayRemoved(displayId:Int){if(displayId==Display.DEFAULT_DISPLAY)stopSelf()}
        override fun onDisplayChanged(displayId:Int){if(displayId!=Display.DEFAULT_DISPLAY)return; val d=displayManager.getDisplay(displayId)?:return;val m=android.util.DisplayMetrics();d.getRealMetrics(m);val f=frames?:return;if(d.rotation!=rotation||m.widthPixels!=f.width||m.heightPixels!=f.height)stopSelf()}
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
            wizard=mode=="wizard";if(wizard)selectedField=TradeField.entries.first();opacity=TradeStore.read(this).opacity;live=true;palette=overlayPalette(this);if(pickerMode)main.postDelayed({takeSnapshot()},500) else buildPanel()
        }catch(e:Exception){Toast.makeText(this,e.message?:"Ошибка захвата",Toast.LENGTH_LONG).show();stopSelf()}
        return START_NOT_STICKY
    }
    private fun dp(v:Int)=(v*density).roundToInt()
    private fun bg(color:Int,stroke:Int,r:Int=14)=GradientDrawable().apply{setColor(color);cornerRadius=dp(r).toFloat();setStroke(dp(1).coerceAtLeast(1),stroke)}
    private fun label(text:String,size:Float=13f,color:Int=palette!!.text.toArgb())=TextView(this).apply{this.text=text;textSize=size;setTextColor(color);gravity=Gravity.CENTER;setPadding(dp(3),dp(3),dp(3),dp(3))}
    private fun button(text:String,action:()->Unit)=label(text,14f,palette!!.accent2.toArgb()).apply{background=bg(palette!!.panel2.toArgb(),palette!!.border.toArgb(),10);minHeight=dp(32);setOnClickListener{action()}}
    private fun row()=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}
    private fun addWeighted(row:LinearLayout,v:View){row.addView(v,LinearLayout.LayoutParams(0,-2,1f).apply{setMargins(dp(2),dp(2),dp(2),dp(2))})}
    private fun buildPanel(){
        val f=frames?:return; if(stopped)return
        val old=params;removePanel();palette=overlayPalette(this);val p=palette!!
        val box=FrameLayout(this);root=box;box.alpha=opacity
        box.background=bg(p.panel.copy(alpha=1f).toArgb(),p.border.toArgb());box.clipToOutline=true
        val content=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(6),dp(5),dp(6),dp(5))}
        val particles=TradePanelParticles(this,p.accent2.toArgb());box.addView(particles,FrameLayout.LayoutParams(-1,-1));box.addView(content,FrameLayout.LayoutParams(-1,-2))
        val header=row();val title=label(if(collapsed) "❄" else if(pickerMode) "Пипетка" else "0.03 ETERNITY",if(collapsed) 22f else 14f,p.accent2.toArgb()).apply{setTypeface(null,Typeface.BOLD)}
        header.addView(title,LinearLayout.LayoutParams(0,-2,1f));drag(title)
        if(collapsed){title.setOnClickListener{collapsed=false;buildPanel()}}
        else {header.addView(button("−"){collapsed=true;showOpacity=false;buildPanel()},LinearLayout.LayoutParams(dp(30),-2));header.addView(button("×"){stopSelf()},LinearLayout.LayoutParams(dp(30),-2))}
        content.addView(header)
        if(!collapsed){
            if(pickerMode){
                content.addView(label(selectedField?.title?:"Координаты / цвет",12f));content.addView(button("Снять экран"){takeSnapshot()});
            }else{
                panelText=label("",12f);content.addView(panelText);updatePanel()
                val controls=row();play=button(if(running.get())"■" else "▶"){if(running.get())stopTrading() else startTrading()};addWeighted(controls,play!!);addWeighted(controls,button("◉"){showOpacity=!showOpacity;buildPanel()});content.addView(controls)
            }
            if(showOpacity){val seek=SeekBar(this).apply{max=65;progress=((opacity-.35f)*100).roundToInt().coerceIn(0,65);setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener{override fun onProgressChanged(s:SeekBar?,v:Int,user:Boolean){if(user){opacity=.35f+v/100f;root?.alpha=opacity}};override fun onStartTrackingTouch(s:SeekBar?){};override fun onStopTrackingTouch(s:SeekBar?){TradeStore.update(this@TradeCaptureService){it.copy(opacity=opacity)}}})};content.addView(seek)}
        }
        val width=dp(if(collapsed)40 else 160).coerceAtMost((f.width*0.36f).toInt())
        val lp=WindowManager.LayoutParams(width,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT;x=(old?.x?:dp(12)).coerceIn(0,(f.width-width).coerceAtLeast(0));y=(old?.y?:dp(70)).coerceIn(0,(f.height-dp(60)).coerceAtLeast(0))}
        params=lp;box.addOnLayoutChangeListener{_,_,_,_,_,_,_,_,_->refreshBounds()};wm.addView(box,lp);box.post{refreshBounds()}
    }
    private fun drag(v:View){v.setOnTouchListener(object:View.OnTouchListener{var sx=0f;var sy=0f;var x=0;var y=0;var moved=false;override fun onTouch(view:View,event:MotionEvent):Boolean{val lp=params?:return false;val r=root?:return false;val f=frames?:return false;when(event.actionMasked){MotionEvent.ACTION_DOWN->{sx=event.rawX;sy=event.rawY;x=lp.x;y=lp.y;moved=false;return true};MotionEvent.ACTION_MOVE->{val dx=event.rawX-sx;val dy=event.rawY-sy;if(abs(dx)+abs(dy)>dp(5))moved=true;if(moved){lp.x=(x+dx.toInt()).coerceIn(0,(f.width-r.width).coerceAtLeast(0));lp.y=(y+dy.toInt()).coerceIn(0,(f.height-r.height).coerceAtLeast(0));wm.updateViewLayout(r,lp);refreshBounds()};return true};MotionEvent.ACTION_UP->{if(!moved)view.performClick();return true};MotionEvent.ACTION_CANCEL->return true};return false}})}
    private fun refreshBounds(){val r=root?:return;val a=IntArray(2);r.getLocationOnScreen(a);panelRect=Rect(a[0],a[1],a[0]+r.width,a[1]+r.height)}
    private fun removePanel(){root?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};root=null;panelText=null;play=null;panelRect=Rect()}
    private fun updatePanel(){val s=lastStatus;panelText?.text="${s.request?.let(TradePrice::format)?:"—"} / ${s.lot?.let(TradePrice::format)?:"—"} G\nПеребивы ${s.bids}  ·  Покупки ${s.purchases}\n$lastMessage";play?.text=if(running.get())"■" else "▶"}
    private fun pointClear(s:TradeSelection,rect:Boolean):Boolean {val r=panelRect;return if(rect)!Rect.intersects(r,Rect(s.x,s.y,s.x2,s.y2)) else !r.contains(s.x,s.y)}
    private fun startTrading(){
        if(worker!=null)return;val f=frames?:return;val c=TradeStore.read(this)
        if(TradeAccessibility.instance==null){lastMessage="Включи спец. возможности";updatePanel();return}
        if(!c.ready(f.width,f.height)){lastMessage="Настрой координаты и лимит";updatePanel();return}
        if(TradeAccessibility.foreground!=c.target){lastMessage="Открой настроенный рынок";updatePanel();return}
        running.set(true);lastStatus=TradeStatus();lastMessage="Запуск";updatePanel()
        val engine=TradeEngine(this,f,c,{running.get()&&!stopped},::pointClear){s->main.post{if(!stopped){lastStatus=s;lastMessage=s.message;updatePanel()}}}
        worker=Thread({try{engine.run()}finally{main.post{worker=null;running.set(false);updatePanel()}}},"ETERNITY-trade").also{it.start()}
    }
    private fun stopTrading(){running.set(false);lastMessage="Остановка";updatePanel()}
    private fun takeSnapshot(){
        if(worker!=null||takingSnapshot)return;val f=frames?:return
        val target=TradeAccessibility.foreground.takeIf{it.isNotBlank()&&it!=packageName}?:""
        takingSnapshot=true;root?.visibility=View.INVISIBLE;panelRect=Rect();val seq=f.seq()
        // Hide the panel and wait for a new compositor frame before sampling pixels.
        main.postDelayed({if(stopped)return@postDelayed;val bmp=if(f.fresh(seq))f.snapshot() else null;takingSnapshot=false;if(bmp==null){if(pickerMode)main.postDelayed({takeSnapshot()},300) else {root?.visibility=View.VISIBLE;refreshBounds()}}else{removePanel();openPicker(bmp,target)}},250)
    }
    private fun openPicker(source:Bitmap,target:String){
        val bitmap=source.copy(Bitmap.Config.ARGB_8888,true);source.recycle();pickerBitmap=bitmap;val p=palette?:overlayPalette(this)
        val outer=FrameLayout(this);picker=outer;outer.background=bg(p.panel.copy(alpha=1f).toArgb(),p.border.toArgb())
        val column=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(5),dp(5),dp(5),dp(5))};outer.addView(column)
        val readout=label("",12f);val swatch=View(this)
        val marker=object:View(this){val pen=Paint(Paint.ANTI_ALIAS_FLAG);override fun onDraw(c:Canvas){val x=width/2f;val y=height/2f;for(col in listOf(Color.BLACK,Color.WHITE)){pen.color=col;pen.strokeWidth=dp(if(col==Color.BLACK)4 else 2).toFloat();pen.style=Paint.Style.STROKE;c.drawCircle(x,y,dp(8).toFloat(),pen);c.drawLine(x-dp(18),y,x-dp(8),y,pen);c.drawLine(x+dp(8),y,x+dp(18),y,pen);c.drawLine(x,y-dp(18),x,y-dp(8),pen);c.drawLine(x,y+dp(8),x,y+dp(18),pen)}}}
        crosshair=marker
        val flags=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        val mp=WindowManager.LayoutParams(dp(42),dp(42),WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT;x=bitmap.width/2-dp(21);y=bitmap.height/2-dp(21)}
        var sx=bitmap.width/2;var sy=bitmap.height/2;var anchor:Point?=null
        val borderView=object:View(this){val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=Color.CYAN;style=Paint.Style.STROKE;strokeWidth=2f};override fun onDraw(c:Canvas){anchor?.let{c.drawRect(min(it.x,sx).toFloat(),min(it.y,sy).toFloat(),max(it.x,sx).toFloat(),max(it.y,sy).toFloat(),pen)}}};outline=borderView
        val borderParams=WindowManager.LayoutParams(bitmap.width,bitmap.height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT;x=0;y=0}
        val zoom=object:View(this){val pen=Paint();override fun onDraw(c:Canvas){val n=15;val step=width.toFloat()/n;for(j in 0 until n)for(i in 0 until n){pen.color=bitmap.getPixel((sx+i-7).coerceIn(0,bitmap.width-1),(sy+j-7).coerceIn(0,bitmap.height-1));c.drawRect(i*step,j*step,(i+1)*step,(j+1)*step,pen)};pen.color=Color.WHITE;pen.style=Paint.Style.STROKE;pen.strokeWidth=2f;c.drawRect(7*step,7*step,8*step,8*step,pen);pen.style=Paint.Style.FILL}}
        fun update(){val color=bitmap.getPixel(sx,sy);readout.text="$sx, $sy · ${color and 0xffffff}";swatch.setBackgroundColor(color);zoom.invalidate();borderView.invalidate()}
        marker.setOnTouchListener(object:View.OnTouchListener{var dx=0f;var dy=0f;override fun onTouch(v:View,e:MotionEvent):Boolean{when(e.actionMasked){MotionEvent.ACTION_DOWN->{dx=e.rawX-sx;dy=e.rawY-sy};MotionEvent.ACTION_MOVE->{sx=(e.rawX-dx).toInt().coerceIn(0,bitmap.width-1);sy=(e.rawY-dy).toInt().coerceIn(0,bitmap.height-1);mp.x=sx-dp(21);mp.y=sy-dp(21);wm.updateViewLayout(marker,mp);update()}};return true}})
        val top=row();top.addView(zoom,LinearLayout.LayoutParams(dp(68),dp(68)))
        val buttons=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};top.addView(buttons,LinearLayout.LayoutParams(0,-2,1f))
        val r1=row();addWeighted(r1,button("⌖"){copy("$sx, $sy")});addWeighted(r1,button("◉"){copy((bitmap.getPixel(sx,sy) and 0xffffff).toString())});buttons.addView(r1)
        val r2=row();addWeighted(r2,button("⧉"){copy("$sx, $sy, ${bitmap.getPixel(sx,sy) and 0xffffff}")});addWeighted(r2,button("×"){closePicker();stopSelf()});buttons.addView(r2);column.addView(top)
        val info=row();info.addView(swatch,LinearLayout.LayoutParams(dp(20),dp(20)));info.addView(readout,LinearLayout.LayoutParams(0,-2,1f));column.addView(info)
        val fieldButton=button(selectedField?.let{it.title+if(it.kind==2) " · 1/2 ↖" else ""}?:"Выбрать поле"){};fieldButton.setOnClickListener{if(wizard)return@setOnClickListener;val entries=listOf<TradeField?>(null)+TradeField.entries;selectedField=entries[(entries.indexOf(selectedField)+1)%entries.size];anchor=null;fieldButton.text=selectedField?.let{it.title+if(it.kind==2) " · 1/2 ↖" else ""}?:"Выбрать поле";borderView.invalidate()};column.addView(fieldButton)
        var refreshing=false
        fun refreshPicker(){
            if(stopped || picker!==outer || refreshing)return
            refreshing=true
            outer.visibility=View.INVISIBLE;marker.visibility=View.INVISIBLE;borderView.visibility=View.INVISIBLE
            val f=frames ?: run { refreshing=false; return }
            val seq=f.seq()
            main.postDelayed({
                if(stopped || picker!==outer)return@postDelayed
                val next=if(f.fresh(seq))f.snapshot() else null
                if(next!=null){Canvas(bitmap).drawBitmap(next,0f,0f,null);next.recycle()}
                outer.visibility=View.VISIBLE;marker.visibility=View.VISIBLE;borderView.visibility=View.VISIBLE;refreshing=false;update()
            },250)
        }
        val bottom=row();addWeighted(bottom,button("↻"){refreshPicker()});addWeighted(bottom,button("✓"){if(refreshing)return@button;val field=selectedField?:return@button;val a=anchor;if(field.kind==2&&a==null){anchor=Point(sx,sy);fieldButton.text=field.title+" · 2/2 ↘";borderView.invalidate();return@button};val c=bitmap.getPixel(sx,sy);val selection=if(field.kind==2&&a!=null)TradeSelection(min(a.x,sx),min(a.y,sy),max(a.x,sx)+1,max(a.y,sy)+1,c)else TradeSelection(sx,sy,color=c);if(!selection.valid(field,bitmap.width,bitmap.height)){Toast.makeText(this,"Некорректная область",Toast.LENGTH_SHORT).show();return@button};val saved=TradeStore.update(this){old->val same=old.width==bitmap.width&&old.height==bitmap.height&&(old.target==target||target.isBlank()||old.target.isBlank());old.copy(width=bitmap.width,height=bitmap.height,target=target.ifBlank{if(same)old.target else ""},selections=(if(same)old.selections else emptyMap())+(field to selection))};if(!saved || TradeStore.read(this).selections[field]!=selection){Toast.makeText(this,"Ошибка сохранения",Toast.LENGTH_SHORT).show();return@button};Toast.makeText(this,"Сохранено",Toast.LENGTH_SHORT).show();if(wizard && field.ordinal+1<TradeField.entries.size){selectedField=TradeField.entries[field.ordinal+1];anchor=null;fieldButton.text=selectedField!!.title+if(selectedField!!.kind==2) " · 1/2 ↖" else ""}else{closePicker();stopSelf()}});column.addView(bottom)
        val lp=WindowManager.LayoutParams(dp(184).coerceAtMost((bitmap.width*0.46f).toInt()),-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags,PixelFormat.TRANSLUCENT).apply{gravity=Gravity.TOP or Gravity.LEFT;x=dp(8);y=(bitmap.height-dp(220)).coerceAtLeast(0)}
        readout.setOnTouchListener(object:View.OnTouchListener{var x=0;var y=0;var dx=0f;var dy=0f;override fun onTouch(v:View,e:MotionEvent):Boolean{when(e.actionMasked){MotionEvent.ACTION_DOWN->{x=lp.x;y=lp.y;dx=e.rawX;dy=e.rawY};MotionEvent.ACTION_MOVE->{lp.x=(x+(e.rawX-dx).toInt()).coerceIn(0,(bitmap.width-outer.width).coerceAtLeast(0));lp.y=(y+(e.rawY-dy).toInt()).coerceIn(0,(bitmap.height-outer.height).coerceAtLeast(0));wm.updateViewLayout(outer,lp)}};return true}})
        wm.addView(borderView,borderParams);wm.addView(marker,mp);wm.addView(outer,lp);update()
    }
    private fun copy(s:String){(getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("ETERNITY",s))}
    private fun closePicker(){outline?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};outline=null;crosshair?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};crosshair=null;picker?.let{try{wm.removeViewImmediate(it)}catch(_:Exception){}};picker=null;pickerBitmap?.recycle();pickerBitmap=null;}
    override fun onDestroy(){stopped=true;live=false;running.set(false);main.removeCallbacksAndMessages(null);closePicker();removePanel();try{displayManager.unregisterDisplayListener(displayListener)}catch(_:Exception){};display?.release();projection?.unregisterCallback(projectionCallback);projection?.stop();frames?.close();captureThread.quitSafely();stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy()}
}
