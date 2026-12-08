package br.com.qquadros.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import br.com.qquadros.domain.BoardObject
import br.com.qquadros.domain.BoardWire
import br.com.qquadros.domain.DeviceKind
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class BoardCanvasView(context: Context) : View(context) {
    companion object { const val MODULE_PX=52f }
    val objects = mutableListOf<BoardObject>()
    val wires = mutableListOf<BoardWire>()
    var pendingKind: DeviceKind? = null
        set(value) { field=value; invalidate() }
    var wireMode = false
        set(value) { field=value; wireStart=null; invalidate() }
    var showGrid = true
        set(value) { field=value; invalidate() }
    var darkCanvas = false
        set(value) { field=value; invalidate() }
    var onSceneChanged: (() -> Unit)? = null
    var onSelectionChanged: ((BoardObject?) -> Unit)? = null
    var wireColor: String = "#2875C7"
    var wireSection: String = "2,5"
    var selectedId: String? = null
        private set
    private var moving: BoardObject? = null
    private var dragStarted=false
    private var lastX=0f
    private var lastY=0f
    private var scale=1f
    private var offsetX=0f
    private var offsetY=0f
    private var pinch=false
    private var wireStart: String?=null
    private val history=ArrayDeque<String>()
    private val redo=ArrayDeque<String>()
    private val scaleDetector=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(detector:ScaleGestureDetector):Boolean {
            scale=(scale*detector.scaleFactor).coerceIn(.25f,4f); invalidate(); return true
        }
    })
    private val grid=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFFE2E7EF.toInt(); strokeWidth=1f }
    private val body=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFFF7F9FC.toInt(); style=Paint.Style.FILL }
    private val edge=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF34465C.toInt(); style=Paint.Style.STROKE; strokeWidth=2.4f }
    private val text=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF182A40.toInt(); textSize=19f; textAlign=Paint.Align.CENTER; isFakeBoldText=true }
    private val rail=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF8795A6.toInt(); strokeWidth=8f; style=Paint.Style.STROKE }
    private val wirePaint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF2875C7.toInt(); strokeWidth=5f; style=Paint.Style.STROKE; strokeCap=Paint.Cap.ROUND }
    private val selectedPaint=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF1682D4.toInt(); style=Paint.Style.STROKE; strokeWidth=4f }
    private val dot=Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFFFF8A00.toInt(); style=Paint.Style.FILL }

    fun undo() { if(history.isNotEmpty()){ redo.addLast(snapshot()); restore(history.removeLast()); changed() } }
    fun redo() { if(redo.isNotEmpty()){ history.addLast(snapshot()); restore(redo.removeLast()); changed() } }
    fun deleteSelected() { selectedId?.let { target -> pushHistory(); objects.removeAll { o -> o.id == target }; wires.removeAll { wire -> wire.fromId == target || wire.toId == target }; selectedId=null; onSelectionChanged?.invoke(null); changed() } }
    fun duplicateSelected() { objects.firstOrNull { it.id==selectedId }?.let { pushHistory(); val c=it.copy(id=java.util.UUID.randomUUID().toString(),x=it.x+MODULE_PX,y=it.y+MODULE_PX); objects.add(c); selectedId=c.id; changed() } }
    fun selectedObject()=objects.firstOrNull { it.id==selectedId }
    fun fitView(){ scale=1f; offsetX=0f; offsetY=0f; invalidate() }
    private fun snapshot()=br.com.qquadros.domain.encodeScene(objects,wires)
    private fun pushHistory(){ history.addLast(snapshot()); while(history.size>60) history.removeFirst(); redo.clear() }
    private fun restore(raw:String){ objects.clear(); objects.addAll(br.com.qquadros.domain.decodeObjects(raw)); wires.clear(); wires.addAll(br.com.qquadros.domain.decodeWires(raw)); invalidate() }
    private fun changed(){ invalidate(); onSceneChanged?.invoke() }
    private fun sx(x:Float)=x*scale+offsetX
    private fun sy(y:Float)=y*scale+offsetY
    private fun wx(x:Float)=(x-offsetX)/scale
    private fun wy(y:Float)=(y-offsetY)/scale
    private fun bounds(o:BoardObject)=RectF(o.x,o.y,o.x+max(1,o.kind.modules)*MODULE_PX,o.y+82f)

    override fun onDraw(c:Canvas){
        super.onDraw(c); c.drawColor(if(darkCanvas) 0xFF172333.toInt() else Color.WHITE)
        c.save(); c.translate(offsetX,offsetY); c.scale(scale,scale)
        if(showGrid){
            val p=if(darkCanvas) Paint(grid).apply{color=0xFF334458.toInt()} else grid
            val step=MODULE_PX
            var x=-offsetX/scale%step; while(x<width/scale+step){c.drawLine(x,0f,x,height/scale,p);x+=step}
            var y=-offsetY/scale%step; while(y<height/scale+step){c.drawLine(0f,y,width/scale,y,p);y+=step}
        }
        val byId=objects.associateBy{it.id}
        wires.forEach { w ->
            val a=byId[w.fromId]; val b=byId[w.toId]
            if(a!=null&&b!=null){
                val startX=a.x+a.kind.modules*MODULE_PX/2; val startY=a.y+82f
                val endX=b.x+b.kind.modules*MODULE_PX/2; val endY=b.y+82f
                wirePaint.color=runCatching{Color.parseColor(w.color)}.getOrDefault(0xFF2875C7.toInt())
                val path=Path().apply{moveTo(startX,startY); val mid=w.bendX?:((startX+endX)/2); lineTo(mid,startY); lineTo(mid,w.bendY?:endY); lineTo(endX,endY)}
                c.drawPath(path,wirePaint)
            }
        }
        objects.forEach { o ->
            val r=bounds(o)
            if(o.kind==DeviceKind.RAIL){c.drawLine(r.left,r.centerY(),r.right,r.centerY(),rail); c.drawLine(r.left,r.centerY()-8,r.left,r.centerY()+8,rail); c.drawLine(r.right,r.centerY()-8,r.right,r.centerY()+8,rail)}
            else{
                body.color=runCatching{Color.parseColor(o.color)}.getOrDefault(0xFFF7F9FC.toInt())
                c.drawRoundRect(r,9f,9f,body); c.drawRoundRect(r,9f,9f,edge)
                val caption=o.label.ifBlank { o.kind.title }
                text.color=if(darkCanvas) Color.WHITE else 0xFF182A40.toInt()
                text.textSize=if(r.width()<90) 13f else 17f
                c.drawText(caption.take(22),r.centerX(),r.centerY()-2f,text)
                val detail=when(o.kind.category){br.com.qquadros.domain.DeviceCategory.BREAKERS->"${o.ratedCurrent}A / ${o.tripCurve.name}";br.com.qquadros.domain.DeviceCategory.RESIDUAL->"${o.ratedCurrent}A / ${o.rcdType.name}";else->"${o.poles}P"}
                text.textSize=13f;c.drawText(detail,r.centerX(),r.centerY()+19f,text)
                for(i in 0 until o.poles.coerceIn(1,4)){c.drawCircle(r.left+14f+i*18f,r.top+13f,4f,dot)}
            }
            if(o.id==selectedId){val rr=RectF(r).apply{inset(-5f,-5f)};c.drawRoundRect(rr,11f,11f,selectedPaint)}
        }
        if(wireMode){objects.forEach{val r=bounds(it);c.drawCircle(r.centerX(),r.bottom,8f,dot)}}
        c.restore()
    }

    override fun onTouchEvent(e:MotionEvent):Boolean{
        scaleDetector.onTouchEvent(e)
        if(e.pointerCount>1){pinch=true;moving=null;return true}
        val x=wx(e.x); val y=wy(e.y)
        when(e.actionMasked){
            MotionEvent.ACTION_DOWN->{lastX=x;lastY=y;pinch=false
                val hit=objects.lastOrNull{bounds(it).contains(x,y)}
                if(wireMode){hit?.let{if(wireStart==null)wireStart=it.id else if(wireStart!=it.id){pushHistory();wires.add(BoardWire(fromId=wireStart!!,toId=it.id,color=wireColor,section=wireSection));wireStart=null;changed()}};return true}
                if(hit!=null){selectedId=hit.id;moving=hit;dragStarted=false;onSelectionChanged?.invoke(hit);invalidate()}else{selectedId=null;moving=null;onSelectionChanged?.invoke(null);invalidate()}
                return true}
            MotionEvent.ACTION_MOVE->{if(!pinch&&moving!=null){val dx=x-lastX;val dy=y-lastY;if(kotlin.math.abs(dx)+kotlin.math.abs(dy)>1){if(!dragStarted){pushHistory();dragStarted=true};moving!!.x=((moving!!.x+dx)/MODULE_PX).roundToInt()*MODULE_PX;moving!!.y=((moving!!.y+dy)/MODULE_PX).roundToInt()*MODULE_PX;lastX=x;lastY=y;invalidate()}};return true}
            MotionEvent.ACTION_UP->{if(!pinch&&moving==null&&pendingKind!=null){pushHistory();val k=pendingKind!!;val obj=BoardObject(kind=k,x=(x/MODULE_PX).roundToInt()*MODULE_PX,y=(y/MODULE_PX).roundToInt()*MODULE_PX);objects.add(obj);selectedId=obj.id;pendingKind=null;performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK);changed()}else if(moving!=null&&dragStarted){changed()};moving=null;dragStarted=false;pinch=false;return true}
            MotionEvent.ACTION_CANCEL->{moving=null;pinch=false;return true}
        };return true
    }
}
