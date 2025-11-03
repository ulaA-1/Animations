package ru.netology.nmedia.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.withStyledAttributes
import ru.netology.nmedia.R
import ru.netology.nmedia.util.AndroidUtils
import kotlin.math.min

class StatsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0
) : View(context, attrs, defStyleAttr, defStyleRes) {
    private var radius = 0F
    private var center = PointF(0F, 0F)
    private var oval = RectF()
    private var lineWidth = AndroidUtils.dp(context, 6F).toFloat()
    private var fontSize = AndroidUtils.dp(context, 40F).toFloat()
    private var colors = emptyList<Int>()

    private var animator: ValueAnimator? = null
    private var progressList = mutableListOf<Float>()
    private var offsetAngle = 0F

    init {
        context.withStyledAttributes(attrs, R.styleable.StatsView) {
            lineWidth = getDimension(R.styleable.StatsView_lineWidth, lineWidth)
            fontSize = getDimension(R.styleable.StatsView_fontSize, fontSize)
            val resId = getResourceId(R.styleable.StatsView_colors, 0)
            if (resId != 0) colors = resources.getIntArray(resId).toList()
        }
    }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = lineWidth
        strokeCap = Paint.Cap.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        textAlign = Paint.Align.CENTER
        textSize = fontSize
    }

    var data: List<Float> = emptyList()
        set(value) {
            field = if (value.isNotEmpty()) {
                val sum = value.sum()
                if (sum != 0F) value.map { it / sum } else value
            } else emptyList()
            progressList = MutableList(field.size) { 0f }
            startAnimation()
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        radius = min(w, h) / 2F - lineWidth / 2
        center = PointF(w / 2F, h / 2F)
        oval.set(center.x - radius, center.y - radius, center.x + radius, center.y + radius)
    }

    override fun onDraw(canvas: Canvas) {
        if (data.isEmpty()) return

        var startAngle = -90F + offsetAngle

        for ((index, datum) in data.withIndex()) {
            val sweep = 360F * datum * progressList[index]
            paint.color = colors.getOrNull(index) ?: 0xFF000000.toInt()
            canvas.drawArc(oval, startAngle, sweep, false, paint)
            startAngle += 360F * datum
        }

        canvas.drawText(
            "%.0f%%".format(data.sum() * 100),
            center.x,
            center.y + textPaint.textSize / 4,
            textPaint
        )
    }

    private fun startAnimation() {
        animator?.cancel()
        if (data.isEmpty()) return

        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000L
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedFraction
                offsetAngle = 360f * fraction
                data.forEachIndexed { index, datum ->
                    progressList[index] = (fraction / 1f).coerceIn(0f, 1f)
                }

                invalidate()

                if (fraction >= 1f) {
                    postDelayed({
                        progressList = MutableList(data.size) { 0f }
                        invalidate()
                        startAnimation()
                    }, 500)
                    cancel()
                }
            }
            start()
        }
    }
}