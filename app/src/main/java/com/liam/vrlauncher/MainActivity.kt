package com.liam.vrlauncher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        setContentView(VrView(this))
    }
}

class VrView(private val act: AppCompatActivity) : View(act) {
    private val apps: List<ResolveInfo> = run {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        act.packageManager.queryIntentActivities(i, 0)
            .filter { it.activityInfo.packageName != act.packageName }
            .sortedBy { it.loadLabel(act.packageManager).toString().lowercase() }
    }
    private val icons = HashMap<Int, Drawable>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val cols = 4
    private val rows = 2
    private val perPage = cols * rows
    private var page = 0

    override fun onDraw(c: Canvas) {
        c.drawColor(Color.BLACK)
        val half = width / 2f
        for (eye in 0..1) {
            c.save()
            c.clipRect(eye * half, 0f, (eye + 1) * half, height.toFloat())
            c.translate(eye * half, 0f)
            drawPanel(c, half)
            c.restore()
        }
    }

    private fun drawPanel(c: Canvas, pw: Float) {
        val cw = pw * 0.8f / cols
        val ch = height * 0.7f / rows
        val ox = pw * 0.1f
        val oy = height * 0.15f
        val size = minOf(cw, ch) * 0.5f
        paint.color = Color.WHITE
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = size * 0.3f
        for (n in 0 until perPage) {
            val idx = page * perPage + n
            if (idx >= apps.size) break
            val cx = ox + (n % cols) * cw + cw / 2
            val cy = oy + (n / cols) * ch + ch / 2
            val icon = icons.getOrPut(idx) { apps[idx].loadIcon(act.packageManager) }
            icon.setBounds(
                (cx - size / 2).toInt(), (cy - size).toInt(),
                (cx + size / 2).toInt(), cy.toInt()
            )
            icon.draw(c)
            val name = apps[idx].loadLabel(act.packageManager).toString().take(12)
            c.drawText(name, cx, cy + size * 0.4f, paint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.action != MotionEvent.ACTION_UP) return true
        val half = width / 2f
        val x = if (e.x >= half) e.x - half else e.x
        val y = e.y
        if (x < half * 0.1f) {
            if (page > 0) page--
            invalidate()
            return true
        }
        if (x > half * 0.9f) {
            if ((page + 1) * perPage < apps.size) page++
            invalidate()
            return true
        }
        val cw = half * 0.8f / cols
        val ch = height * 0.7f / rows
        val col = ((x - half * 0.1f) / cw).toInt()
        val row = ((y - height * 0.15f) / ch).toInt()
        if (col in 0 until cols && row in 0 until rows) {
            val idx = page * perPage + row * cols + col
            if (idx < apps.size) {
                val info = apps[idx].activityInfo
                val i = Intent(Intent.ACTION_MAIN)
                    .setClassName(info.packageName, info.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                act.startActivity(i)
            }
        }
        return true
    }
}
