package com.galeri.app

import android.app.Activity
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Bundle
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import kotlin.math.abs

class ViewerActivity : Activity() {
    private var list: List<Uri> = emptyList()
    private var pos = 0
    private lateinit var iv: ImageView
    private lateinit var label: TextView
    private var scale = 1f
    private var tx = 0f
    private var ty = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK

        val root = FrameLayout(this)
        root.setBackgroundColor(Color.BLACK)
        iv = ImageView(this)
        iv.scaleType = ImageView.ScaleType.FIT_CENTER
        label = TextView(this)
        label.setTextColor(Color.WHITE)
        label.gravity = Gravity.CENTER_HORIZONTAL
        label.setPadding(32, 24, 32, 24)
        root.addView(iv, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(label, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        setContentView(root)

        val first: Uri? = intent.data
        list = try { Photos.load(this) } catch (e: Exception) { emptyList() }
        pos = if (first != null) list.indexOf(first) else 0
        if (first != null && pos < 0) {
            list = listOf(first)
            pos = 0
        }
        if (list.isEmpty()) {
            finish()
            return
        }

        val sg = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(d: ScaleGestureDetector): Boolean {
                scale = (scale * d.scaleFactor).coerceIn(1f, 6f)
                if (scale == 1f) { tx = 0f; ty = 0f }
                applyT()
                return true
            }
        })
        val gd = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, dx: Float, dy: Float): Boolean {
                if (scale > 1f && !sg.isInProgress) { tx -= dx; ty -= dy; applyT() }
                return true
            }
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, vx: Float, vy: Float): Boolean {
                if (scale == 1f && abs(vx) > 800 && abs(vx) > abs(vy)) {
                    move(if (vx < 0) 1 else -1)
                    return true
                }
                return false
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                scale = if (scale > 1f) 1f else 2.5f
                tx = 0f; ty = 0f
                applyT()
                return true
            }
        })
        root.setOnTouchListener { _, e ->
            sg.onTouchEvent(e)
            gd.onTouchEvent(e)
            true
        }
        show()
    }

    private fun move(d: Int) {
        pos = (pos + d + list.size) % list.size
        show()
    }

    private fun applyT() {
        iv.scaleX = scale
        iv.scaleY = scale
        iv.translationX = tx
        iv.translationY = ty
    }

    private fun show() {
        scale = 1f; tx = 0f; ty = 0f
        applyT()
        label.text = (pos + 1).toString() + " / " + list.size
        try {
            val src = ImageDecoder.createSource(contentResolver, list[pos])
            val d = ImageDecoder.decodeDrawable(src) { dec, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val m = maxOf(w, h)
                if (m > 2400) {
                    val k = 2400f / m
                    dec.setTargetSize((w * k).toInt(), (h * k).toInt())
                }
            }
            iv.setImageDrawable(d)
        } catch (e: Exception) {
            iv.setImageDrawable(null)
        }
    }
}
