package br.com.qquadros.ui.canvas

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import br.com.qquadros.domain.geometry.BoardGeometry
import br.com.qquadros.domain.model.*
import kotlin.math.*

/** Vista 3D de inspeção, gerada da mesma cena do editor e sem escrita no modelo. */
class Board3DView(context: Context) : View(context) {
    var scene: BoardScene = BoardScene()
        set(value) { field = value.toMutable(); fit = true; invalidate() }
    private data class V(val x: Float,val y: Float,val z: Float)
    private data class P(val x: Float,val y: Float)
    private val f=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.FILL}
    private val s=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE;strokeJoin=Paint.Join.ROUND;strokeCap=Paint.Cap.ROUND}
    private val t=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;typeface=android.graphics.Typeface.create("sans-serif",1)}
    private var yaw=-.62f; private var pitch=.78f; private var zoom=1f; private var panX=0f; private var panY=0f
    private var lx=0f; private var ly=0f; private var fit=true; private var base=1f; private var ox=0f; private var oy=0f
    private val detector=ScaleGestureDetector(context,object:ScaleGestureDetector.SimpleOnScaleGestureListener(){
        override fun onScale(d:ScaleGestureDetector):Boolean{zoom=(zoom*d.scaleFactor).coerceIn(.45f,3.5f);invalidate();return true}
    })
    override fun onSizeChanged(w:Int,h:Int,ow:Int,oh:Int){super.onSizeChanged(w,h,ow,oh);fit=true}
    override fun onDraw(c:Canvas){
        super.onDraw(c);c.drawColor(0xFFF0F3F7.toInt());if(width==0||height==0)return
        val (lo,hi)=bounds()
        if(fit){base=min(width/(max(8f,hi.x-lo.x)*1.5f+max(8f,hi.y-lo.y)*.75f),height/(max(8f,hi.y-lo.y)*1.2f+8f)).coerceIn(5f,90f)*.88f;ox=width*.5f;oy=height*.56f;fit=false}
        val save=c.save();c.translate(ox+panX,oy+panY);c.scale(base*zoom,base*zoom)
        board(c,lo,hi)
        scene.elements.filter{it.type==ElementType.RAIL}.forEach{element(c,it)}
        scene.elements.filter{it.type!=ElementType.RAIL}.sortedBy{it.y}.forEach{element(c,it)}
        wires(c)
        c.restoreToCount(save);hud(c)
    }
    private fun bounds():Pair<V,V>{
        if(scene.elements.isEmpty())return V(-4f,-3f,0f) to V(8f,8f,0f)
        val a=scene.elements.minOf{it.x/BoardGeometry.MODULE_PX}-1.4f;val b=scene.elements.minOf{it.y/BoardGeometry.MODULE_PX}-1.4f
        val x=scene.elements.maxOf{it.x/BoardGeometry.MODULE_PX+max(1,it.modules)}+1.4f
        val y=scene.elements.maxOf{it.y/BoardGeometry.MODULE_PX+depth(it)}+1.4f
        return V(a,b,0f) to V(x,y,0f)
    }
    private fun project(v:V):P{val x=v.x*cos(yaw)-v.y*sin(yaw);val y=v.x*sin(yaw)+v.y*cos(yaw);return P(x,y*cos(pitch)-v.z*sin(pitch))}
    private fun poly(c:Canvas,vs:List<V>,color:Int){
        val p=Path();vs.map{project(it)}.forEachIndexed{i,v->if(i==0)p.moveTo(v.x,v.y)else p.lineTo(v.x,v.y)};p.close()
        f.color=color;c.drawPath(p,f);s.color=0x55303B45;s.strokeWidth=.025f;c.drawPath(p,s)
    }
    private fun box(c:Canvas,x:Float,y:Float,z:Float,w:Float,d:Float,h:Float,color:Int){
        val a=V(x,y,z);val b=V(x+w,y,z);val q=V(x+w,y+d,z);val r=V(x,y+d,z)
        val at=V(x,y,z+h);val bt=V(x+w,y,z+h);val qt=V(x+w,y+d,z+h);val rt=V(x,y+d,z+h)
        poly(c,listOf(a,r,rt,at),shade(color,.68f));poly(c,listOf(b,q,qt,bt),shade(color,.82f));poly(c,listOf(at,bt,qt,rt),color)
    }
    private fun board(c:Canvas,a:V,b:V){
        box(c,a.x,a.y,-.18f,b.x-a.x,b.y-a.y,.18f,0xFFBFC8D0.toInt())
        box(c,a.x+.16f,a.y+.16f,.005f,b.x-a.x-.32f,b.y-a.y-.32f,.035f,0xFFF4F6F8.toInt())
        listOf(a.x+.38f to a.y+.38f,b.x-.38f to a.y+.38f,a.x+.38f to b.y-.38f,b.x-.38f to b.y-.38f).forEach{dot(c,it.first,it.second,.07f,.10f,0xFF68747E.toInt())}
    }
    private fun element(c:Canvas,e:BoardElement){
        val x=e.x/BoardGeometry.MODULE_PX;val y=e.y/BoardGeometry.MODULE_PX;val w=max(1,e.modules).toFloat();val d=depth(e)
        when(e.type){
            ElementType.RAIL->{box(c,x,y+d*.42f,.12f,w,.16f,.16f,0xFFB8C2CA.toInt());var a=x+.2f;while(a<x+w-.08f){dot(c,a,y+d*.5f,.035f,.30f,0xFF58656F.toInt());a+=.42f}}
            ElementType.BUSBAR,ElementType.DISTRIBUTION_BLOCK->busbar(c,e,x,y,w,d)
            ElementType.MARKING,ElementType.TEXT_LABEL->{box(c,x,y,.36f,w,d,.12f,if(e.type==ElementType.MARKING)0xFFFFE9B4.toInt() else color(e.color,0xFFF7F9FC.toInt()));txt(c,e.label.ifBlank{"IDENTIFICAÇÃO"},x+w/2,y+d/2,.50f,.15f)}
            ElementType.LOAD,ElementType.SOURCE,ElementType.CUSTOM_DEVICE->{val col=if(e.type==ElementType.SOURCE)0xFF344D62.toInt() else 0xFF62798D.toInt();box(c,x,y,.38f,w,d,.72f,col);txt(c,e.label.ifBlank{if(e.type==ElementType.SOURCE)"ALIMENTAÇÃO" else "CARGA"},x+w/2,y+d/2,1.13f,.15f,Color.WHITE);terminal(c,x+w*.3f,y+.12f,1.15f,.12f);terminal(c,x+w*.7f,y+d-.12f,1.15f,.12f)}
            ElementType.DEVICE->device(c,e,x,y,w,d)
        }
    }
    /** Modelos frontais por família: cada aparelho tem geometria e comandos próprios. */
    private fun device(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float){
        val cat=e.kind?.category
        val z=.36f
        val h=when(cat){DeviceCategory.CONTACTORS->1.02f;DeviceCategory.METERS,DeviceCategory.INDICATORS->.88f;else->.78f}
        val body=when(cat){
            DeviceCategory.SURGE->0xFFB83F48.toInt()
            DeviceCategory.RESIDUAL->0xFFE7EAED.toInt()
            DeviceCategory.CONTACTORS->0xFFB8C1C8.toInt()
            DeviceCategory.METERS,DeviceCategory.INDICATORS->0xFFD7DDE2.toInt()
            else->0xFFE7EAED.toInt()
        }
        box(c,x,y,z,w,d,h,body)
        // Moldura frontal e pequenos chanfros dão volume sem transformar tudo em um bloco genérico.
        box(c,x+.045f,y+.10f,z+h,w-.09f,d-.20f,.035f,shade(body,.88f))
        val poles=e.poles.coerceIn(1,8).coerceAtMost(max(1,(w/.62f).toInt()))
        val pitch=w/poles
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            terminal(c,cx,y+.12f,z+h+.09f,min(.14f,pitch*.23f))
            terminal(c,cx,y+d-.12f,z+h+.09f,min(.14f,pitch*.23f))
            // Cabeça do parafuso visível em cada borne.
            dot(c,cx,y+.12f,.035f,z+h+.115f,0xFF39444C.toInt())
            dot(c,cx,y+d-.12f,.035f,z+h+.115f,0xFF39444C.toInt())
        }
        when {
            e.kind?.name?.startsWith("DPS_")==true -> drawDps3d(c,e,x,y,w,d,z,h,poles,pitch)
            e.kind?.name?.startsWith("RCD_")==true || e.kind?.name?.startsWith("RCBO_")==true || e.kind?.name?.startsWith("AFDD_")==true -> drawResidual3d(c,e,x,y,w,d,z,h,poles,pitch)
            e.kind?.name?.startsWith("SWITCH_DISC_")==true -> drawSwitch3d(c,e,x,y,w,d,z,h,poles,pitch)
            cat==DeviceCategory.CONTACTORS -> drawContactor3d(c,e,x,y,w,d,z,h,poles,pitch)
            cat==DeviceCategory.METERS || e.kind==DeviceKind.VOLTMETER || e.kind==DeviceKind.AMMETER -> drawMeter3d(c,e,x,y,w,d,z,h)
            cat==DeviceCategory.INDICATORS -> drawIndicator3d(c,e,x,y,w,d,z,h)
            cat==DeviceCategory.CONTROLS -> drawControl3d(c,e,x,y,w,d,z,h)
            else -> drawBreaker3d(c,e,x,y,w,d,z,h,poles,pitch)
        }
        if(e.label.isNotBlank()) txt(c,e.label.take(16),x+w/2,y+d-.16f,z+h+.16f,.095f,0xFF43515C.toInt())
    }

    private fun drawBreaker3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float,poles:Int,pitch:Float){
        val top=z+h+.045f
        box(c,x+.10f,y+.28f,top,w-.20f,.55f,.045f,0xFFF8F9FA.toInt())
        txt(c,e.kind?.title?.replace("Disjuntor ","")?:"MCB",x+w/2,y+.55f,top+.07f,.105f)
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            // Alavanca individual por polo, com base escura e face cinza.
            box(c,cx-pitch*.25f,y+d*.34f,top+.02f,pitch*.50f,d*.34f,.09f,0xFF303940.toInt())
            box(c,cx-pitch*.17f,y+d*.37f,top+.115f,pitch*.34f,d*.25f,.075f,0xFF9AA4AB.toInt())
            box(c,cx-pitch*.13f,y+d*.43f,top+.19f,pitch*.26f,d*.13f,.035f,0xFFE1E5E8.toInt())
            txt(c,if(poles==1) "I" else (i+1).toString(),cx,y+d*.53f,top+.24f,.085f)
        }
        box(c,x+.12f,y+d*.76f,top,w-.24f,.36f,.045f,0xFFE8ECEF.toInt())
        txt(c,e.tripCurve.name.take(1)+e.ratedCurrent+"A",x+w/2,y+d*.91f,top+.07f,.12f)
    }

    private fun drawResidual3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float,poles:Int,pitch:Float){
        val top=z+h+.05f
        box(c,x+.09f,y+.25f,top,w-.18f,.42f,.05f,0xFFF9FAFB.toInt())
        txt(c,e.kind?.title?.replace("Disjuntor ","")?:"DR",x+w/2,y+.49f,top+.08f,.105f)
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            box(c,cx-pitch*.22f,y+d*.35f,top+.02f,pitch*.44f,d*.30f,.08f,0xFF303940.toInt())
            box(c,cx-pitch*.15f,y+d*.39f,top+.11f,pitch*.30f,d*.21f,.055f,0xFFADB6BD.toInt())
        }
        // Botão de teste amarelo e janela de estado são característicos do DR.
        dot(c,x+w*.78f,y+d*.72f,.105f,top+.08f,0xFFFFC928.toInt())
        box(c,x+w*.12f,y+d*.70f,top+.04f,w*.30f,.22f,.035f,0xFF243D43.toInt())
        txt(c,e.ratedCurrent.toString()+"A",x+w*.27f,y+d*.78f,top+.09f,.09f)
        txt(c,"IΔn "+e.sensitivityMa+"mA",x+w*.54f,y+d*.92f,top+.08f,.09f)
        txt(c,"T",x+w*.78f,y+d*.72f,top+.19f,.075f,0xFF3A4147.toInt())
    }

    private fun drawDps3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float,poles:Int,pitch:Float){
        val top=z+h+.04f
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            val cartridgeW=pitch*.76f
            box(c,cx-cartridgeW/2,y+.62f,top,cartridgeW,d-1.02f,.13f,0xFFFFD7D9.toInt())
            box(c,cx-cartridgeW*.36f,y+d*.34f,top+.14f,cartridgeW*.72f,.78f,.06f,0xFF303940.toInt())
            box(c,cx-cartridgeW*.25f,y+d*.38f,top+.21f,cartridgeW*.50f,.48f,.035f,0xFF59656D.toInt())
            dot(c,cx,y+d*.43f,.075f,top+.26f,0xFF39A66A.toInt())
            txt(c,if(poles==1) "U<" else "L"+(i+1),cx,y+d*.66f,top+.19f,.075f)
        }
        txt(c,"DPS",x+w/2,y+.38f,top+.08f,.12f,Color.WHITE)
        txt(c,"U "+e.upVoltage+"V",x+w/2,y+d-.24f,top+.08f,.09f,Color.WHITE)
    }

    private fun drawSwitch3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float,poles:Int,pitch:Float){
        val top=z+h+.05f
        box(c,x+.10f,y+.30f,top,w-.20f,.45f,.05f,0xFFF7F8F9.toInt())
        txt(c,"SECCIONADOR",x+w/2,y+.55f,top+.08f,.09f)
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            box(c,cx-pitch*.25f,y+d*.35f,top+.02f,pitch*.50f,d*.36f,.09f,0xFF35414A.toInt())
            box(c,cx-pitch*.15f,y+d*.40f,top+.12f,pitch*.30f,d*.24f,.06f,0xFFB6C0C7.toInt())
            box(c,cx-pitch*.10f,y+d*.45f,top+.19f,pitch*.20f,d*.16f,.04f,0xFFE6EAED.toInt())
        }
        txt(c,e.ratedCurrent.toString()+"A",x+w/2,y+d-.32f,top+.08f,.11f)
    }

    private fun drawContactor3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float,poles:Int,pitch:Float){
        val top=z+h+.05f
        // Contator: núcleo central, bobina frontal e contatos principais por polo.
        box(c,x+w*.22f,y+.36f,top,w*.56f,.56f,.08f,0xFF34434F.toInt())
        box(c,x+w*.30f,y+.44f,top+.09f,w*.40f,.36f,.05f,0xFFCBD2D7.toInt())
        txt(c,"A1 / A2",x+w/2,y+.28f,top+.08f,.085f)
        repeat(poles){i->
            val cx=x+pitch*(i+.5f)
            box(c,cx-pitch*.30f,y+d*.36f,top+.02f,pitch*.60f,.58f,.07f,0xFF29343D.toInt())
            txt(c,(i+1).toString(),cx,y+d*.52f,top+.11f,.10f,Color.WHITE)
            box(c,cx-pitch*.25f,y+d*.68f,top+.02f,pitch*.50f,.38f,.06f,0xFFE7EBEE.toInt())
        }
        box(c,x+w*.20f,y+d*.78f,top+.02f,w*.60f,.34f,.06f,0xFF45535E.toInt())
        txt(c,e.kind?.title?.replace("Contator ","")?:"CONTATOR",x+w/2,y+d*.91f,top+.10f,.085f,Color.WHITE)
    }

    private fun drawMeter3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float){
        val top=z+h+.05f
        box(c,x+.10f,y+.34f,top,w-.20f,d*.40f,.07f,0xFF263D42.toInt())
        box(c,x+.16f,y+.42f,top+.08f,w-.32f,d*.32f,.035f,0xFFBBD0B9.toInt())
        val display=when{e.kind?.name?.contains("VOLT")==true||e.kind==DeviceKind.VOLTMETER->"230.0 V";e.kind?.name?.contains("AMM")==true||e.kind==DeviceKind.AMMETER->"016.0 A";e.kind==DeviceKind.PHASE_RELAY->"L1 L2 L3";e.kind?.name?.contains("GUARDMOTOR")==true->"MOTOR";e.kind==DeviceKind.TIMER->"00:30";else->"888.88"}
        txt(c,display,x+w/2,y+d*.59f,top+.14f,.13f,0xFF1D342C.toInt())
        txt(c,e.kind?.title?.take(18)?:"MEDIDOR",x+w/2,y+.22f,top+.08f,.09f)
        repeat(2){i->dot(c,x+w*(.38f+i*.24f),y+d*.84f,.065f,top+.08f,0xFF65717A.toInt())}
    }

    private fun drawIndicator3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float){
        val top=z+h+.05f
        val colors=when(e.kind){
            DeviceKind.INDICATOR_BLUE->listOf(0xFF1688D4.toInt());DeviceKind.INDICATOR_RED->listOf(0xFFD93442.toInt());
            DeviceKind.INDICATOR_GREEN->listOf(0xFF2C9A57.toInt());DeviceKind.INDICATOR_WHITE->listOf(0xFFF7F7F0.toInt());
            DeviceKind.INDICATOR_YELLOW->listOf(0xFFFFC928.toInt());DeviceKind.INDICATOR_2_RG->listOf(0xFF2C9A57.toInt(),0xFFD93442.toInt());
            DeviceKind.INDICATOR_3PH,DeviceKind.INDICATOR_3->listOf(0xFFD93442.toInt(),0xFFFFC928.toInt(),0xFF2C9A57.toInt());
            else->listOf(0xFFD93442.toInt(),0xFF2C9A57.toInt(),0xFF1688D4.toInt())
        }
        val count=if(e.kind?.name?.startsWith("INDICATOR_3")==true)3 else if(e.kind?.name?.startsWith("INDICATOR_2")==true)2 else e.indicatorCount.coerceIn(1,3)
        val step=w/(count+1)
        repeat(count){i->
            val cx=x+step*(i+1)
            dot(c,cx,y+d*.52f,.27f,top+.03f,0xFF303A42.toInt())
            dot(c,cx,y+d*.52f,.205f,top+.12f,colors[i%colors.size])
            dot(c,cx-.055f,y+d*.52f-.07f,.055f,top+.17f,0xAAFFFFFF.toInt())
        }
        txt(c,e.kind?.title?.take(18)?:"SINALIZADOR",x+w/2,y+d-.22f,top+.08f,.085f)
    }

    private fun drawControl3d(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float,z:Float,h:Float){
        val top=z+h+.05f
        val name=e.kind?.name.orEmpty()
        box(c,x+.10f,y+.28f,top,w-.20f,d-.56f,.06f,0xFFF7F8F9.toInt())
        when{
            name.contains("TIMER")-> {dot(c,x+w/2,y+d*.50f,.32f,top+.09f,0xFF5A31F4.toInt());txt(c,"T",x+w/2,y+d*.50f,top+.17f,.16f)}
            name.contains("RELAY")-> {box(c,x+w*.22f,y+d*.34f,top+.08f,w*.56f,d*.30f,.07f,0xFF5A31F4.toInt());txt(c,"A1  A2",x+w/2,y+d*.50f,top+.17f,.09f)}
            name.contains("SELECTOR")-> {dot(c,x+w/2,y+d*.50f,.30f,top+.08f,0xFF34465A.toInt());box(c,x+w*.48f,y+d*.28f,top+.16f,.08f,d*.24f,.08f,0xFF26343F.toInt())}
            else->{dot(c,x+w/2,y+d*.50f,.29f,top+.08f,0xFF34465A.toInt());txt(c,if(name.endsWith("_NC"))"NF" else "NA",x+w/2,y+d*.50f,top+.17f,.10f)}
        }
        txt(c,e.kind?.title?.take(18)?:"COMANDO",x+w/2,y+d-.18f,top+.08f,.075f)
    }
    private fun toggle(c:Canvas,x:Float,y:Float,z:Float,w:Float,d:Float){box(c,x-w/2,y-d/2,z,w,d,.12f,0xFF30383F.toInt());box(c,x-w*.34f,y-d*.36f,z+.12f,w*.68f,d*.30f,.055f,0xFF87929A.toInt())}
    private fun busbar(c:Canvas,e:BoardElement,x:Float,y:Float,w:Float,d:Float){
        val n=e.kind?.name.orEmpty();val col=if(n.contains("GROUND"))0xFF25834C.toInt() else if(n.contains("NEUTRAL"))0xFF1678C8.toInt() else 0xFFB8C2C9.toInt()
        box(c,x,y,.42f,w,max(.48f,d),.24f,col);val count=if(n.contains("GROUND")||n.contains("NEUTRAL"))6 else e.contactCount.coerceIn(2,12)
        repeat(count){i->terminal(c,x+w*(i+.5f)/count,y+d*.5f,.70f,min(.15f,w/count*.22f))}
        txt(c,if(n.contains("GROUND"))"PE • TERRA" else if(n.contains("NEUTRAL"))"N • NEUTRO" else e.kind?.title?:"BARRAMENTO",x+w/2,y+d*.5f,.72f,.12f,Color.WHITE)
    }
    private fun wires(c:Canvas){
        val map=scene.elements.associateBy{it.id}
        scene.wires.forEach{w->val a=map[w.fromId]?:return@forEach;val b=map[w.toId]?:return@forEach
            val p=terminalPos(a,w.fromContactIndex);val q=terminalPos(b,w.toContactIndex);val mid=(p.y+q.y)/2f
            val a2=project(p);val b2=project(q);val m1=project(V(p.x,mid,1.62f));val m2=project(V(q.x,mid,1.62f))
            val path=Path();path.moveTo(a2.x,a2.y);path.cubicTo(m1.x,m1.y,m2.x,m2.y,b2.x,b2.y)
            s.color=color(w.color,0xFF2875C7.toInt());s.strokeWidth=.075f;c.drawPath(path,s)
        }
    }
    private fun terminalPos(e:BoardElement,i:Int):V{val x=e.x/BoardGeometry.MODULE_PX;val y=e.y/BoardGeometry.MODULE_PX;val w=max(1,e.modules).toFloat();val d=depth(e);val n=if(e.kind==DeviceKind.BUSBAR_NEUTRAL||e.kind==DeviceKind.BUSBAR_GROUND)6 else e.poles.coerceIn(1,8);val slot=(i/2).coerceIn(0,n-1);return V(x+w*(slot+.5f)/n,if(i%2==0)y+.12f else y+d-.12f,1.25f)}
    private fun terminal(c:Canvas,x:Float,y:Float,z:Float,r:Float){dot(c,x,y,r,z,0xFFB7C0C6.toInt());dot(c,x,y,r*.55f,z+.025f,0xFF46525B.toInt())}
    private fun dot(c:Canvas,x:Float,y:Float,r:Float,z:Float,col:Int){val p=project(V(x,y,z));val a=project(V(x+r,y,z));val b=project(V(x,y+r,z));val rx=hypot(a.x-p.x,a.y-p.y);val ry=hypot(b.x-p.x,b.y-p.y);f.color=col;c.drawOval(p.x-rx,p.y-ry,p.x+rx,p.y+ry,f)}
    private fun txt(c:Canvas,v:String,x:Float,y:Float,z:Float,size:Float,col:Int=0xFF34424D.toInt()){if(v.isBlank())return;val p=project(V(x,y,z));t.color=col;t.textSize=size.coerceIn(.07f,.22f);c.drawText(v.take(24),p.x,p.y+t.textSize*.34f,t)}
    private fun hud(c:Canvas){f.color=0xDDFFFFFF.toInt();c.drawRoundRect(RectF(12f,height-48f,width-12f,height-12f),18f,18f,f);t.color=0xFF43515D.toInt();t.textSize=12f;c.drawText("3D • Arraste para girar  |  Pinça para zoom",width/2f,height-26f,t);f.color=0xDDFFFFFF.toInt();c.drawRoundRect(RectF(12f,12f,132f,40f),14f,14f,f);t.color=0xFF34424D.toInt();t.textSize=11f;c.drawText(scene.elements.size.toString()+" componentes",72f,30f,t)}
    override fun onTouchEvent(e:MotionEvent):Boolean{detector.onTouchEvent(e);when(e.actionMasked){MotionEvent.ACTION_DOWN->{lx=e.x;ly=e.y;return true};MotionEvent.ACTION_MOVE->{if(e.pointerCount==1&&!detector.isInProgress){yaw+=(e.x-lx)*.008f;pitch=(pitch+(e.y-ly)*.006f).coerceIn(.25f,1.28f);lx=e.x;ly=e.y;invalidate()}else if(e.pointerCount>=2){panX+=(e.x-lx)*.003f;panY+=(e.y-ly)*.003f;lx=e.x;ly=e.y;invalidate()};return true};MotionEvent.ACTION_UP->{performClick();return true};MotionEvent.ACTION_CANCEL->return true};return true}
    override fun performClick():Boolean{super.performClick();return true}
    fun resetCamera(){yaw=-.62f;pitch=.78f;zoom=1f;panX=0f;panY=0f;fit=true;invalidate()}
    private fun depth(e:BoardElement)=when(e.type){ElementType.RAIL->.42f;ElementType.BUSBAR,ElementType.DISTRIBUTION_BLOCK->.85f;ElementType.MARKING,ElementType.TEXT_LABEL->.72f;ElementType.LOAD,ElementType.SOURCE->3.2f;else->4.6f}
    private fun color(v:String,fallback:Int)=runCatching{Color.parseColor(v)}.getOrDefault(fallback)
    private fun shade(v:Int,f:Float)=Color.rgb((Color.red(v)*f).toInt().coerceIn(0,255),(Color.green(v)*f).toInt().coerceIn(0,255),(Color.blue(v)*f).toInt().coerceIn(0,255))
}
