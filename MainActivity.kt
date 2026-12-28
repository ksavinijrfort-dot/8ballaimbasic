package com.example.eightballaim

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.MotionEvent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.RectF
import kotlin.math.*

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(AimTableView(this))
    }
}

class AimTableView(context: android.content.Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var cueX = 0f
    private var cueY = 0f
    private var targetX = 0f
    private var targetY = 0f
    private var draggingCue = false
    private var aiming = false
    private val table = RectF()
    private var scale = 1f

    private fun drawTable(c: Canvas) {
        val d = resources.displayMetrics.density
        val r = 18f*d
        p.color = Color.rgb(92, 49, 27); c.drawRoundRect(table, r, r, p)
        val inset = 16f*d
        val cloth = RectF(table.left+inset, table.top+inset, table.right-inset, table.bottom-inset)
        p.color = Color.rgb(20, 112, 76); c.drawRoundRect(cloth, 8f*d, 8f*d, p)
        val pocketR = 13f*d
        val pts = listOf(
            cloth.left to cloth.top, cloth.centerX() to cloth.top, cloth.right to cloth.top,
            cloth.left to cloth.bottom, cloth.centerX() to cloth.bottom, cloth.right to cloth.bottom
        )
        p.color = Color.BLACK
        pts.forEach { (x,y) -> c.drawCircle(x,y,pocketR,p) }
        p.color = Color.rgb(235,235,235); p.strokeWidth=2f*d; p.style=Paint.Style.STROKE
        c.drawRect(cloth,p); p.style=Paint.Style.FILL

        val br = 11f*d
        if (cueX == 0f) { cueX = cloth.left + cloth.width()*0.28f; cueY = cloth.centerY() }
        p.color = Color.WHITE; c.drawCircle(cueX,cueY,br,p)
        p.color = Color.rgb(30,30,30); p.textSize=10f*d
        c.drawCircle(cloth.centerX()+cloth.width()*0.22f, cloth.centerY(), br, p)
        p.color = Color.WHITE; c.drawText("8", cloth.centerX()+cloth.width()*0.22f-3f*d, cloth.centerY()+3f*d,p)

        if (aiming) {
            val dx = targetX-cueX; val dy=targetY-cueY
            val len = hypot(dx,dy)
            if (len > 1f) {
                val ux=dx/len; val uy=dy/len
                val startX=cueX+ux*br; val startY=cueY+uy*br
                val end = rayToCushion(startX,startY,ux,uy,cloth)
                p.color=Color.YELLOW; p.strokeWidth=2.5f*d; p.pathEffect=android.graphics.DashPathEffect(floatArrayOf(12f*d,7f*d),0f)
                c.drawLine(startX,startY,end.first,end.second,p)
                p.pathEffect=null
                p.color=Color.CYAN; p.strokeWidth=2f*d
                c.drawLine(cueX,cueY,targetX,targetY,p)
                c.drawCircle(targetX,targetY,4f*d,p)
                // one reflected guide segment
                val reflected = reflectedRay(end.first,end.second,ux,uy,cloth)
                p.color=Color.MAGENTA; p.strokeWidth=2f*d
                c.drawLine(end.first,end.second,reflected.first,reflected.second,p)
            }
        }
        p.color=Color.LTGRAY; p.textSize=12f*d
        c.drawText("YELLOW: projected path   CYAN: aim direction   MAGENTA: cushion rebound", table.left, table.bottom+18f*d,p)
    }

    private fun rayToCushion(x:Float,y:Float,ux:Float,uy:Float,r:RectF):Pair<Float,Float> {
        val ts=mutableListOf<Float>()
        if (ux>0) ts.add((r.right-x)/ux) else if (ux<0) ts.add((r.left-x)/ux)
        if (uy>0) ts.add((r.bottom-y)/uy) else if (uy<0) ts.add((r.top-y)/uy)
        val t=ts.filter { it>0 }.minOrNull() ?: 0f
        return (x+ux*t) to (y+uy*t)
    }
    private fun reflectedRay(x:Float,y:Float,ux:Float,uy:Float,r:RectF):Pair<Float,Float> {
        val hitX = abs(x-r.left)<1f || abs(x-r.right)<1f
        val vx=if(hitX) -ux else ux
        val vy=if(hitX) uy else -uy
        return (x+vx*100f) to (y+vy*100f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d=resources.displayMetrics.density
        canvas.drawColor(Color.rgb(15,20,27))
        p.color=Color.WHITE; p.textSize=22f*d; p.typeface=android.graphics.Typeface.DEFAULT_BOLD
        canvas.drawText("8 BALL AIM  •  BASIC",20f*d,30f*d,p)
        p.textSize=12f*d; p.typeface=android.graphics.Typeface.DEFAULT
        canvas.drawText("Move the cue ball, then drag from it to set your aim.",20f*d,51f*d,p)
        val m=22f*d
        table.set(m,68f*d,width-m,height-34f*d)
        drawTable(canvas)
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val d=resources.displayMetrics.density
        when(e.action) {
            MotionEvent.ACTION_DOWN -> {
                val dist=hypot(e.x-cueX,e.y-cueY)
                draggingCue=dist<34f*d
                if(!draggingCue) { targetX=e.x; targetY=e.y; aiming=true }
                invalidate(); return true
            }
            MotionEvent.ACTION_MOVE -> {
                if(draggingCue) { cueX=e.x; cueY=e.y }
                else { targetX=e.x; targetY=e.y; aiming=true }
                invalidate(); return true
            }
            MotionEvent.ACTION_UP -> { draggingCue=false; invalidate(); return true }
        }
        return true
    }
}
