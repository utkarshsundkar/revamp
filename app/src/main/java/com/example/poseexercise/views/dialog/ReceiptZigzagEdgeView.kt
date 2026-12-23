package com.example.poseexercise.views.dialog

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

class ReceiptZigzagEdgeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var pointUp: Boolean = true
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FAF7F0")
        style = Paint.Style.FILL
    }
    private val path = Path()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val toothWidth = h * 1.4f
        val count = (w / toothWidth).toInt().coerceAtLeast(1)
        val step = w / count

        path.reset()
        if (pointUp) {
            path.moveTo(0f, h)
            for (i in 0 until count) {
                val x0 = i * step
                path.lineTo(x0 + step * 0.5f, 0f)
                path.lineTo(x0 + step, h)
            }
            path.close()
        } else {
            path.moveTo(0f, 0f)
            for (i in 0 until count) {
                val x0 = i * step
                path.lineTo(x0 + step * 0.5f, h)
                path.lineTo(x0 + step, 0f)
            }
            path.close()
        }
        canvas.drawPath(path, paint)
    }
}
