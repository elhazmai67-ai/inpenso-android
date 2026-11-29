package com.inpenso.app

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

// region helpers

private fun niceStep(raw: Double): Double {
    if (raw <= 0.0) return 1.0
    val exp = floor(log10(raw))
    val f = raw / 10.0.pow(exp)
    val nf = when {
        f <= 1.0 -> 1.0
        f <= 2.0 -> 2.0
        f <= 5.0 -> 5.0
        else -> 10.0
    }
    return nf * 10.0.pow(exp)
}

/** Returns (step, niceMax) so the axis has ~4 intervals. */
private fun niceAxis(maxValue: Double): Pair<Double, Double> {
    val safe = if (maxValue <= 0.0) 1.0 else maxValue
    val step = niceStep(safe / 4.0)
    val top = step * ceil(safe / step)
    return step to top
}

private fun DrawScope.drawText(
    text: String,
    x: Float,
    y: Float,
    color: Color,
    sizeDp: Float,
    align: Paint.Align,
    bold: Boolean = false
) {
    drawIntoCanvas { canvas ->
        val paint = Paint().apply {
            isAntiAlias = true
            this.color = color.toArgb()
            textSize = sizeDp.dp.toPx()
            textAlign = align
            isFakeBoldText = bold
        }
        canvas.nativeCanvas.drawText(text, x, y, paint)
    }
}

private val dashed: PathEffect get() = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

// endregion

/**
 * Bar chart with y-axis labels, optional dashed average line and optional x labels.
 * `labels[i]` may be "" to hide the label of a bar.
 */
@Composable
fun BarChart(
    values: List<Double>,
    labels: List<String>,
    yMax: Double?,
    average: Double,
    height: Dp,
    barColors: List<Color>,
    textColor: Color,
    gridColor: Color,
    avgColor: Color,
    modifier: Modifier = Modifier,
    avgLabel: String = "Avg",
    yLabel: (Double) -> String = { Fmt.compact(it) },
    referenceLine: Double? = null,
    referenceLabel: String = "",
    referenceColor: Color = Color.Gray
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val dataMax = max(values.maxOrNull() ?: 0.0, max(average, referenceLine ?: 0.0))
        val (step, niceTop) = niceAxis(yMax ?: dataMax)
        val top = if (yMax != null) max(yMax, niceTop) else niceTop

        val leftPad = 38.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val topPad = 8.dp.toPx()
        val chartW = size.width - leftPad
        val chartH = size.height - bottomPad - topPad

        fun yFor(v: Double): Float = topPad + chartH - (v / top * chartH).toFloat()

        // grid + y labels
        var tick = 0.0
        while (tick <= top + step * 0.001) {
            val y = yFor(tick)
            drawLine(gridColor, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1f)
            drawText(yLabel(tick), leftPad - 6.dp.toPx(), y + 4.dp.toPx(), textColor, 10f, Paint.Align.RIGHT)
            tick += step
        }

        val n = values.size
        if (n == 0) return@Canvas
        val slot = chartW / n
        val barW = slot * 0.7f

        values.forEachIndexed { i, v ->
            val x = leftPad + slot * i + (slot - barW) / 2f
            val barH = (v / top * chartH).toFloat()
            if (barH > 0f) {
                val c = barColors.getOrElse(i) { barColors.first() }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(c, c.copy(alpha = 0.7f)),
                        startY = topPad + chartH - barH,
                        endY = topPad + chartH
                    ),
                    topLeft = Offset(x, topPad + chartH - barH),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
            val label = labels.getOrNull(i) ?: ""
            if (label.isNotEmpty()) {
                drawText(label, leftPad + slot * i + slot / 2f, size.height - 4.dp.toPx(), textColor, 10f, Paint.Align.CENTER)
            }
        }

        if (average > 0.0) {
            val y = yFor(average)
            drawLine(avgColor, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1.5.dp.toPx(), pathEffect = dashed)
            drawText(avgLabel, size.width - 4.dp.toPx(), y - 4.dp.toPx(), avgColor, 10f, Paint.Align.RIGHT, bold = true)
        }
        if (referenceLine != null) {
            val y = yFor(referenceLine)
            drawLine(referenceColor, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(), pathEffect = dashed)
            if (referenceLabel.isNotEmpty()) {
                drawText(referenceLabel, size.width - 4.dp.toPx(), y - 4.dp.toPx(), referenceColor, 10f, Paint.Align.RIGHT)
            }
        }
    }
}

/** Smooth line + gradient area (monthly spending). */
@Composable
fun LineAreaChart(
    values: List<Double>,
    labels: List<String>,
    height: Dp,
    lineColor: Color,
    textColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val dataMax = values.maxOrNull() ?: 0.0
        val (step, top) = niceAxis(dataMax)

        val leftPad = 38.dp.toPx()
        val bottomPad = 20.dp.toPx()
        val topPad = 8.dp.toPx()
        val chartW = size.width - leftPad
        val chartH = size.height - bottomPad - topPad

        fun yFor(v: Double): Float = topPad + chartH - (v / top * chartH).toFloat()

        var tick = 0.0
        while (tick <= top + step * 0.001) {
            val y = yFor(tick)
            drawLine(gridColor, Offset(leftPad, y), Offset(size.width, y), strokeWidth = 1f)
            drawText(Fmt.compact(tick), leftPad - 6.dp.toPx(), y + 4.dp.toPx(), textColor, 10f, Paint.Align.RIGHT)
            tick += step
        }

        val n = values.size
        if (n == 0) return@Canvas
        val slot = chartW / n
        val pts = values.mapIndexed { i, v -> Offset(leftPad + slot * i + slot / 2f, yFor(v)) }

        val line = Path()
        pts.forEachIndexed { i, pt ->
            if (i == 0) {
                line.moveTo(pt.x, pt.y)
            } else {
                val prev = pts[i - 1]
                val cx = (prev.x + pt.x) / 2f
                line.cubicTo(cx, prev.y, cx, pt.y, pt.x, pt.y)
            }
        }

        val area = Path()
        area.addPath(line)
        area.lineTo(pts.last().x, topPad + chartH)
        area.lineTo(pts.first().x, topPad + chartH)
        area.close()
        drawPath(
            area,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.3f), lineColor.copy(alpha = 0f)),
                startY = topPad,
                endY = topPad + chartH
            )
        )
        drawPath(line, color = lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        pts.forEach { drawCircle(lineColor, radius = 3.5.dp.toPx(), center = it) }

        labels.forEachIndexed { i, label ->
            drawText(label, leftPad + slot * i + slot / 2f, size.height - 4.dp.toPx(), textColor, 10f, Paint.Align.CENTER)
        }
    }
}

/** Donut chart (spending by category). */
@Composable
fun DonutChart(
    amounts: List<Double>,
    colors: List<Color>,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.height(size).fillMaxWidth()) {
        val total = amounts.sum()
        if (total <= 0.0) return@Canvas
        val diameter = this.size.height
        val strokeW = diameter / 2f * 0.4f
        val arcSize = Size(diameter - strokeW, diameter - strokeW)
        val topLeft = Offset((this.size.width - arcSize.width) / 2f, strokeW / 2f)
        val gap = if (amounts.size > 1) 1.5f else 0f
        var start = -90f
        amounts.forEachIndexed { i, a ->
            val sweep = (a / total * 360.0).toFloat()
            val drawSweep = (sweep - gap).coerceAtLeast(0.5f)
            drawArc(
                color = colors.getOrElse(i) { Color.Gray },
                startAngle = start + gap / 2f,
                sweepAngle = drawSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW)
            )
            start += sweep
        }
    }
}
