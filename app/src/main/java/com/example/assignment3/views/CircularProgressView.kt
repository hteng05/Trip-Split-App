package com.example.assignment3.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.assignment3.R
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Half-circle progress gauge with labels and a percentage indicator.
 * The circle's center is pushed near the bottom so there's no empty space below.
 */
class CircularProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // ---- Paints ------------------------------------------------------------------------------

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 50f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#E0E0E0")
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 50f
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#FF9800")
    }

    private val indicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F57C00")
    }

    private val indicatorStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        color = Color.WHITE
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.parseColor("#212121")
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#757575")
        textSize = 32f
        textAlign = Paint.Align.CENTER
    }

    private val percentLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9E9E9E")
        textSize = 38f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val indicatorPercentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = Color.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // New: top title paint ("Total expenses: ₫…")
    private val topTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#212121")
        textSize = 48f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    // ---- State -------------------------------------------------------------------------------

    private var progress: Float = 0f // 0..1
    private var currentAmount: String = "₫0"
    private var totalAmount: String = "₫0"
    private var label: String = "You've paid"
    private var moneyIcon: Bitmap? = null

    // Working rect for arc bounds
    private val arcRect = RectF()

    // Visual paddings (px)
    private val outerPadding = 50f

    init {
        // Load/tint the money icon once
        val drawable = ContextCompat.getDrawable(context, R.drawable.ic_money)
        drawable?.let {
            it.setTint(Color.parseColor("#FF9800"))
            moneyIcon = Bitmap.createBitmap(
                it.intrinsicWidth.coerceAtLeast(48),
                it.intrinsicHeight.coerceAtLeast(48),
                Bitmap.Config.ARGB_8888
            )
            val c = Canvas(moneyIcon!!)
            it.setBounds(0, 0, c.width, c.height)
            it.draw(c)
        }
    }

    // ---- Public API --------------------------------------------------------------------------

    fun setProgress(current: Double, total: Double, currencySymbol: String = "₫") {
        progress = if (total > 0) (current / total).toFloat().coerceIn(0f, 1f) else 0f
        currentAmount = "$currencySymbol${String.format("%,d", current.toLong())}"
        totalAmount = "$currencySymbol${String.format("%,d", total.toLong())}"
        invalidate()
    }

    fun setLabel(text: String) {
        label = text
        invalidate()
    }

    fun setProgressColor(color: Int) {
        progressPaint.color = color

        // Darken the indicator a bit based on the progress color
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= 0.8f
        indicatorPaint.color = Color.HSVToColor(hsv)

        // Retint the icon
        moneyIcon?.let {
            val d = ContextCompat.getDrawable(context, R.drawable.ic_money)
            d?.setTint(color)
            val bmp = Bitmap.createBitmap(
                d?.intrinsicWidth ?: 48,
                d?.intrinsicHeight ?: 48,
                Bitmap.Config.ARGB_8888
            )
            val c = Canvas(bmp)
            d?.setBounds(0, 0, c.width, c.height)
            d?.draw(c)
            moneyIcon = bmp
        }

        invalidate()
    }

    // ---- Drawing -----------------------------------------------------------------------------

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val stroke = backgroundPaint.strokeWidth
        val cx = width / 2f
        val cy = height - outerPadding - stroke / 2f - 30f

        // Radius is limited by horizontal and vertical available space above the center.
        val radius = min(cx - outerPadding, cy - outerPadding)

        // Arc bounds
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)

        // NEW: draw "Total expenses: <amount>" above the arc, within the view
        // Place it slightly above the arc's top bound.
        val topTextY = arcRect.top - 12f
        // Ensure it doesn't clip; if too high, pull it down to just above the arc.
        val safeTopY = if (topTextY < topTitlePaint.textSize + 8f) arcRect.top + topTitlePaint.textSize else topTextY
        canvas.drawText("Total expenses: $totalAmount", cx, safeTopY -60f, topTitlePaint)

        // Background half-arc (180 degrees)
        canvas.drawArc(arcRect, 180f, 180f, false, backgroundPaint)

        // Progress half-arc
        val sweep = 180f * progress
        canvas.drawArc(arcRect, 180f, sweep, false, progressPaint)

        // 0% (left) and 100% (right) labels along the diameter
        percentLabelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("0%", cx - radius - 12f, cy + 90f, percentLabelPaint)
        percentLabelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("100%", cx + radius + 50f, cy + 90f, percentLabelPaint)

        // Percentage indicator circle at the arc end
        val angleRad = Math.toRadians((180 + sweep).toDouble())
        val ix = cx + radius * cos(angleRad).toFloat()
        val iy = cy + radius * sin(angleRad).toFloat()
        canvas.drawCircle(ix, iy, 48f, indicatorStrokePaint)
        canvas.drawCircle(ix, iy, 44f, indicatorPaint)
        val percentText = "${(progress * 100).toInt()}%"
        indicatorPercentPaint.textSize = if (percentText.length > 3) 30f else 34f
        canvas.drawText(percentText, ix, iy + 8f, indicatorPercentPaint)

        // Icon and texts ABOVE the diameter
        moneyIcon?.let { bmp ->
            val iconSize = 90f
            val iconY = cy - radius * 0.78f - iconSize / 2f + 80f
            val dest = RectF(cx - iconSize / 2, iconY, cx + iconSize / 2, iconY + iconSize)
            canvas.drawBitmap(bmp, null, dest, null)
        }

        labelPaint.textSize = 40f
        canvas.drawText(label, cx, cy - radius * 0.46f + 40f, labelPaint)

        textPaint.textSize = 54f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText(currentAmount, cx, cy - radius * 0.26f + 40f, textPaint)

        labelPaint.textSize = 40f
        canvas.drawText("of total expenses", cx, cy - radius * 0.08f + 40f, labelPaint)
    }

    // ---- Measuring ---------------------------------------------------------------------------

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // Slightly taller to accommodate the new top title
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)

        val desiredWidth = 600
        val measuredWidth = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> min(desiredWidth, widthSize)
            else -> desiredWidth
        }

        val measuredHeight = (measuredWidth * 0.68f).toInt() // was 0.60f
        setMeasuredDimension(measuredWidth, measuredHeight)
    }
}
