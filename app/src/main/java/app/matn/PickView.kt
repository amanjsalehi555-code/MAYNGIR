package app.matn
import android.content.Context
import android.graphics.*
import android.view.*
import kotlin.math.*

class Line(val text: String, val box: Rect, var on: Boolean = false)

class PickView(c: Context, val bmp: Bitmap) : View(c) {
    var lines = listOf<Line>(); set(v) { field = v; invalidate() }
    var busy = false; set(v) { field = v; invalidate() }
    var onTap: () -> Unit = {}
    var onCrop: (Rect) -> Unit = {}
    private val m = Matrix(); private val inv = Matrix(); private val p = Paint()
    private var x0 = 0f; private var y0 = 0f; private var drag: RectF? = null

    override fun onDraw(c: Canvas) {
        m.setRectToRect(RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat()), RectF(0f, 0f, width.toFloat(), height.toFloat()), Matrix.ScaleToFit.CENTER)
        m.invert(inv)
        c.drawBitmap(bmp, m, null)
        for (l in lines) {
            val r = RectF(l.box); m.mapRect(r)
            p.style = Paint.Style.FILL; p.color = if (l.on) 0x801E88E5.toInt() else 0x301E88E5
            c.drawRoundRect(r, 8f, 8f, p)
        }
        drag?.let { p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = BLUE; c.drawRect(it, p) }
        if (busy) {
            val y = (System.currentTimeMillis() % 1500) / 1500f * height
            p.style = Paint.Style.FILL; p.color = BLUE; c.drawRect(0f, y, width.toFloat(), y + 8, p)
            postInvalidateOnAnimation()
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (busy) return true
        when (e.action) {
            MotionEvent.ACTION_DOWN -> { x0 = e.x; y0 = e.y }
            MotionEvent.ACTION_MOVE -> if (hypot(e.x - x0, e.y - y0) > 30) drag = RectF(min(x0, e.x), min(y0, e.y), max(x0, e.x), max(y0, e.y))
            MotionEvent.ACTION_UP -> {
                val d = drag; drag = null
                if (d != null) {
                    inv.mapRect(d); val r = Rect(); d.roundOut(r)
                    if (r.intersect(0, 0, bmp.width, bmp.height) && r.width() > 20 && r.height() > 20) onCrop(r)
                } else {
                    val pt = floatArrayOf(e.x, e.y); inv.mapPoints(pt)
                    lines.firstOrNull { it.box.contains(pt[0].toInt(), pt[1].toInt()) }?.let { it.on = !it.on; onTap() }
                }
            }
            MotionEvent.ACTION_CANCEL -> drag = null
        }
        invalidate(); return true
    }
}
