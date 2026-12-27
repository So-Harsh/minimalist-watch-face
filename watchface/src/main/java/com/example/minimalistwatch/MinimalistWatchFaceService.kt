package com.example.minimalistwatch

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.wear.watchface.ComplicationSlot
import androidx.wear.watchface.ComplicationSlotsInitializer
import androidx.wear.watchface.InteractiveWatchFaceService
import androidx.wear.watchface.WatchFaceService
import androidx.wear.watchface.model.ComplicationData
import androidx.wear.watchface.model.Time
import androidx.wear.watchface.model.WatchFaceStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.PI
import kotlin.math.sin

class MinimalistWatchFaceService : InteractiveWatchFaceService() {
  override fun onCreateEngine(): Engine = MinimalistEngine()

  inner class MinimalistEngine : Engine() {
    private val scope = CoroutineScope(Dispatchers.Main)
    private var ambientJob: Job? = null

    private val bgPaint = Paint().apply { color = Color.BLACK }
    private val handPaint = Paint().apply { color = Color.WHITE; strokeWidth = 7f; strokeCap = Paint.Cap.ROUND; antiAlias = true }
    private val minutePaint = Paint().apply { color = Color.WHITE; strokeWidth = 4.5f; strokeCap = Paint.Cap.ROUND; antiAlias = true }
    private val secondPaint = Paint().apply { color = Color.parseColor("#9aa5ad"); strokeWidth = 2f; strokeCap = Paint.Cap.ROUND; antiAlias = true }
    private val pinPaint = Paint().apply { color = Color.WHITE; antiAlias = true }
    private val ambHandPaint = Paint().apply { color = Color.parseColor("#4a4a4a"); strokeWidth = 6f; strokeCap = Paint.Cap.ROUND; antiAlias = true }
    private val ambPinPaint = Paint().apply { color = Color.parseColor("#4a4a4a"); antiAlias = true }

    private var cx = 226f; private var cy = 226f; private var radius = 220f
    private data class Ember(var x: Float, var y: Float, var vx: Float, var vy: Float,
      var life: Float, var maxLife: Float, var decay: Float, var size: Float,
      var flicker: Float, var flickerSpeed: Float, var prevX: Float, var prevY: Float)
    private val embers = mutableListOf<Ember>()
    private val AMB = 28
    private val ePaint = Paint().apply { antiAlias = true; style = Paint.Style.FILL }
    private val eGlow = Paint().apply { antiAlias = true; style = Paint.Style.FILL; maskFilter = android.graphics.BlurMaskFilter(8f, android.graphics.BlurMaskFilter.Blur.SOLID) }

    private var hrs = 0; private var mins = 0; private var secs = 0; private var ms = 0
    private val uh = Handler(Looper.getMainLooper())
    private val ur = Runnable { updateTimeAndRedraw() }

    override fun createComplicationSlotsInitializer(context: Context): ComplicationSlotsInitializer {
      return ComplicationSlotsInitializer { _ ->
        val s = mutableListOf<ComplicationSlot>()
        s.add(ComplicationSlot.Builder(1, ComplicationSlot.TYPE_TEXT, null).setBounds(android.graphics.Rect(16, 468, 146, 492)).build())
        s.add(ComplicationSlot.Builder(2, ComplicationSlot.TYPE_RANGED_VALUE, null).setBounds(android.graphics.Rect(161, 468, 291, 492)).build())
        s.add(ComplicationSlot.Builder(3, ComplicationSlot.TYPE_RANGED_VALUE, null).setBounds(android.graphics.Rect(306, 468, 436, 492)).build())
        s.add(ComplicationSlot.Builder(4, ComplicationSlot.TYPE_TEXT, null).setBounds(android.graphics.Rect(161, 12, 291, 48)).build())
        s.add(ComplicationSlot.Builder(5, ComplicationSlot.TYPE_RANGED_VALUE, null).setBounds(android.graphics.Rect(16, 12, 146, 36)).build())
        s
      }
    }

    override fun onCreate(holder: android.view.SurfaceHolder) {
      super.onCreate(holder)
      setWatchFaceStyle(WatchFaceStyle.Builder().setBackgroundColor(Color.BLACK).build())
    }

    override fun onGeometryChanged(p: Properties) {
      super.onGeometryChanged(p)
      cx = p.centerX.toFloat(); cy = p.centerY.toFloat()
      radius = (Math.min(p.centerX, p.centerY) * 0.97).toFloat()
    }

    override fun onTimeChanged(t: Time) {
      super.onTimeChanged(t)
      hrs = t.hour; mins = t.minute; secs = t.second; ms = t.millisecond
      invalidate()
    }

    override fun onComplicationData(id: Int, data: ComplicationData?) {
      super.onComplicationData(id, data)
      invalidate()
    }

    override fun onEnterAmbient(details: android.os.Bundle?) {
      super.onEnterAmbient(details)
      uh.removeCallbacks(ur)
      ambientJob?.cancel()
      embers.clear()
      invalidate()
    }

    override fun onExitAmbient() {
      super.onExitAmbient()
      updateTimeAndRedraw()
      startAmbEmbers()
      invalidate()
    }

    override fun onVisibilityChanged(v: Boolean) {
      super.onVisibilityChanged(v)
      if (v) { updateTimeAndRedraw(); if (!isInAmbientMode) startAmbEmbers() }
      else { uh.removeCallbacks(ur); embers.clear() }
    }

    override fun onDraw(c: Canvas, r: android.graphics.Rect) {
      super.onDraw(c, r)
      val w = c.width.toFloat(); val h = c.height.toFloat()
      c.drawRect(0f, 0f, w, h, bgPaint)
      if (!isInAmbientMode) drawEmbers(c)
      drawTicks(c)
      val ha = ((hrs % 12 + mins / 60f) / 12f) * 2f * PI
      val ma = ((mins + secs / 60f) / 60f) * 2f * PI
      val sa = ((secs + ms / 1000f) / 60f) * 2f * PI
      handPaint.color = if (isInAmbientMode) Color.parseColor("#4a4a4a") else Color.WHITE
      handPaint.strokeWidth = if (isInAmbientMode) 6f else 7f
      drawHand(c, ha, radius * 0.41f, handPaint.strokeWidth, handPaint.color)
      minutePaint.color = if (isInAmbientMode) Color.parseColor("#4a4a4a") else Color.WHITE
      minutePaint.strokeWidth = if (isInAmbientMode) 4f else 4.5f
      drawHand(c, ma, radius * 0.67f, minutePaint.strokeWidth, minutePaint.color)
      if (!isInAmbientMode) {
        secondPaint.color = Color.parseColor("#9aa5ad"); secondPaint.strokeWidth = 2f
        drawHand(c, sa, radius * 0.76f, secondPaint.strokeWidth, secondPaint.color)
      }
      c.drawCircle(cx, cy, if (isInAmbientMode) 4f else 6f, if (isInAmbientMode) ambPinPaint else pinPaint)
    }

    private fun drawTicks(c: Canvas) {
      val tp = Paint().apply { strokeCap = Paint.Cap.ROUND; antiAlias = true }
      for (i in 0 until 60) {
        val a = (i / 60f) * 2f * PI - PI / 2f
        val maj = i % 5 == 0
        val ro = if (maj) radius - 6f else radius - 10f
        val ri = radius - 2f
        tp.color = if (maj) (if (isInAmbientMode) Color.parseColor("#2a2a2a") else Color.WHITE)
                   else (if (isInAmbientMode) Color.parseColor("#2a2a2a") else Color.parseColor("#3a3a3a"))
        tp.strokeWidth = if (maj) (if (isInAmbientMode) 2f else 2.6f) else (if (isInAmbientMode) 1f else 1.4f)
        c.drawLine(cx + Math.cos(a) * ri, cy + Math.sin(a) * ri, cx + Math.cos(a) * ro, cy + Math.sin(a) * ro, tp)
      }
    }

    private fun drawHand(c: Canvas, a: Float, len: Float, w: Float, col: Int) {
      val p = when { col == Color.WHITE && w > 5f -> handPaint; col == Color.WHITE -> minutePaint; else -> secondPaint }
      p.color = col; p.strokeWidth = w
      c.save(); c.rotate(a * 180f / PI - 90f, cx, cy)
      c.drawLine(cx, cy + 3f, cx, cy - len + w / 2f, p)
      c.restore()
    }

    private fun drawEmbers(c: Canvas) {
      val sc = c.saveLayer(0f, 0f, cx * 2f, cy * 2f, null)
      for (e in embers) {
        val lr = e.life / e.maxLife; val a = (lr * 0.9f).coerceIn(0f, 1f)
        val col = fireCol(lr)
        eGlow.color = col; eGlow.alpha = (a * 80).toInt()
        c.drawCircle(e.x, e.y, e.size * 3f, eGlow)
        ePaint.color = col; ePaint.alpha = (a * 255).toInt()
        c.drawCircle(e.x, e.y, e.size, ePaint)
        val tp = Paint().apply { color = col; alpha = (a * 115).toInt(); strokeWidth = e.size * 0.5f; strokeCap = Paint.Cap.ROUND; antiAlias = true }
        c.drawLine(e.prevX, e.prevY, e.x, e.y, tp)
      }
      c.restoreToCount(sc)
    }

    private fun fireCol(lr: Float): Int {
      val cols = intArrayOf(0xFFFFFFFF, 0xFFFFEE00, 0xFFFFAA00, 0xFFFF5500, 0xFFAA2200, 0xFF551100)
      val i = ((1f - lr) * (cols.size - 1)).toInt().coerceIn(0, cols.size - 1)
      val n = (i + 1).coerceIn(0, cols.size - 1)
      val t = ((1f - lr) * (cols.size - 1)) % 1f
      return blend(cols[i], cols[n], t)
    }

    private fun blend(c1: Int, c2: Int, t: Float): Int {
      val r1 = (c1 shr 16) and 0xFF; val g1 = (c1 shr 8) and 0xFF; val b1 = c1 and 0xFF
      val r2 = (c2 shr 16) and 0xFF; val g2 = (c2 shr 8) and 0xFF; val b2 = c2 and 0xFF
      return Color.argb(255, (r1 + (r2 - r1) * t).toInt(), (g1 + (g2 - g1) * t).toInt(), (b1 + (b2 - b1) * t).toInt())
    }

    private fun updateEmbers() {
      while (embers.size < AMB) embers.add(rember())
      for (i in embers.indices.reversed()) {
        val p = embers[i]; p.prevX = p.x; p.prevY = p.y
        p.x += p.vx; p.y += p.vy; p.vy += 0.06f; p.vx += kotlin.math.sin(p.flicker) * 0.03f
        p.flicker += p.flickerSpeed; p.life -= p.decay; p.size *= 0.985f
        if (p.life <= 0f || p.size < 0.3f || p.y < -10f || p.y > cy * 2f + 10f || p.x < -20f || p.x > cx * 2f + 20f)
          embers[i] = rember()
      }
    }

    private fun rember(): Ember {
      val a = Math.random() * 2 * PI; val d = Math.random() * radius * 0.85
      return Ember((cx + Math.cos(a) * d).toFloat(), (cy + Math.sin(a) * d).toFloat(),
        ((Math.random() - 0.5) * 0.6).toFloat(), (-0.8 - Math.random() * 1.2).toFloat(),
        (0.5f + Math.random().toFloat() * 0.8f), 1.0f, (0.010f + Math.random().toFloat() * 0.018f),
        (1f + Math.random().toFloat() * 2.5f), (Math.random() * 2 * PI).toFloat(),
        (0.05f + Math.random().toFloat() * 0.1f), 0f, 0f)
    }

    fun fireEmberBurst(dir: String) {
      if (isInAmbientMode) return
      val px = cx; val py = cy + radius - 62f
      val arc = PI / 2f
      val sa = if (dir == "left") PI - PI / 4f else -PI / 4f
      val sgn = if (dir == "left") -1 else 1
      repeat(40) {
        val ang = sa + sgn * (Math.random() * arc - arc / 2f).toFloat()
        val sp = (1.5f + Math.random().toFloat() * 5f)
        embers.add(Ember(px, py, (Math.cos(ang) * sp).toFloat(), (Math.sin(ang) * sp - 1.2f).toFloat(),
          0.6f + Math.random().toFloat() * 0.7f, 1.0f, 0.012f + Math.random().toFloat() * 0.02f,
          2f + Math.random().toFloat() * 3f, 0f, 0f, px, py))
      }
      invalidate()
    }

    override fun onKeyDown(k: Int, e: KeyEvent): Boolean =
      when (k) {
        KeyEvent.KEYCODE_ROTATE_UP -> { fireEmberBurst("right"); true }
        KeyEvent.KEYCODE_ROTATE_DOWN -> { fireEmberBurst("left"); true }
        else -> super.onKeyDown(k, e)
      }

    override fun onKeyUp(k: Int, e: KeyEvent): Boolean = super.onKeyUp(k, e)

    private fun updateTimeAndRedraw() {
      val n = java.util.Calendar.getInstance()
      hrs = n.get(java.util.Calendar.HOUR); mins = n.get(java.util.Calendar.MINUTE)
      secs = n.get(java.util.Calendar.SECOND); ms = n.get(java.util.Calendar.MILLISECOND)
      invalidate()
      uh.postDelayed(ur, 1000L - (ms % 1000L))
    }

    private fun startAmbEmbers() {
      ambientJob?.cancel()
      ambientJob = scope.launch {
        while (isActive) {
          while (embers.size < AMB) embers.add(rember())
          updateEmbers(); invalidate()
          kotlinx.coroutines.delay(1000L / 30L)
        }
      }
    }

    override fun onDestroy() {
      super.onDestroy()
      uh.removeCallbacks(ur)
      ambientJob?.cancel()
      embers.clear()
    }
  }
}

companion object {
  const val COMP_DATE = 1; const val COMP_STEPS = 2; const val COMP_BATT = 3
  const val COMP_WEATHER = 4; const val COMP_HR = 5
}
