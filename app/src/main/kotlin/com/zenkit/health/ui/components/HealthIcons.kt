package com.zenkit.health.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

/** 健康计步自绘图标集合（24 网格、圆头描边），不引入额外图标依赖，颜色由 tint 控制。 */
enum class HealthGlyph {
    STEPS,
    CHART,
    HISTORY,
    SETTINGS,
    ROUTE,
    FLAME,
    WARNING,
    CHECK,
    TARGET,
    CHEVRON_RIGHT,
    INFO,
    SHIELD,
    POWER,
}

@Composable
fun HealthIcon(
    glyph: HealthGlyph,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val sw = 1.9f * u
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * u, y * u)

        when (glyph) {
            HealthGlyph.STEPS -> {
                // 两只并排略错开的脚印：前掌椭圆 + 脚跟椭圆。
                rotate(degrees = -8f, pivot = p(8.6f, 13f)) {
                    drawOval(tint, topLeft = p(6.0f, 3.6f), size = Size(5.2f * u, 9.2f * u))
                    drawOval(tint, topLeft = p(6.9f, 14.2f), size = Size(4.0f * u, 4.6f * u))
                }
                rotate(degrees = 8f, pivot = p(15.4f, 13f)) {
                    drawOval(tint, topLeft = p(12.8f, 6.9f), size = Size(5.2f * u, 9.2f * u))
                    drawOval(tint, topLeft = p(13.1f, 17.3f), size = Size(4.0f * u, 4.6f * u))
                }
            }

            HealthGlyph.CHART -> {
                drawLine(tint, p(6f, 20f), p(6f, 13.4f), 2.8f * u, StrokeCap.Round)
                drawLine(tint, p(12f, 20f), p(12f, 6.4f), 2.8f * u, StrokeCap.Round)
                drawLine(tint, p(18f, 20f), p(18f, 10f), 2.8f * u, StrokeCap.Round)
            }

            HealthGlyph.HISTORY -> {
                drawRoundRect(
                    color = tint,
                    topLeft = p(4.2f, 5.6f),
                    size = Size(15.6f * u, 14.6f * u),
                    cornerRadius = CornerRadius(3.4f * u, 3.4f * u),
                    style = stroke,
                )
                drawLine(tint, p(8.6f, 3.4f), p(8.6f, 7.6f), sw, StrokeCap.Round)
                drawLine(tint, p(15.4f, 3.4f), p(15.4f, 7.6f), sw, StrokeCap.Round)
                drawLine(tint, p(4.8f, 10.4f), p(19.2f, 10.4f), sw * 0.9f, StrokeCap.Round)
                drawCircle(tint, radius = 1.0f * u, center = p(8.8f, 14.6f))
                drawCircle(tint, radius = 1.0f * u, center = p(12f, 14.6f))
                drawCircle(tint, radius = 1.0f * u, center = p(15.2f, 14.6f))
            }

            HealthGlyph.SETTINGS -> {
                drawLine(tint, p(3.5f, 8f), p(6.4f, 8f), sw, StrokeCap.Round)
                drawLine(tint, p(11.6f, 8f), p(20.5f, 8f), sw, StrokeCap.Round)
                drawCircle(tint, radius = 2.5f * u, center = p(9f, 8f), style = Stroke(sw))
                drawLine(tint, p(3.5f, 16f), p(12.4f, 16f), sw, StrokeCap.Round)
                drawLine(tint, p(17.6f, 16f), p(20.5f, 16f), sw, StrokeCap.Round)
                drawCircle(tint, radius = 2.5f * u, center = p(15f, 16f), style = Stroke(sw))
            }

            HealthGlyph.ROUTE -> {
                val path = Path().apply {
                    moveTo(7.4f * u, 17.0f * u)
                    cubicTo(10.6f * u, 16.0f * u, 9.4f * u, 12.4f * u, 12.2f * u, 10.4f * u)
                    cubicTo(14.0f * u, 9.1f * u, 14.6f * u, 8.2f * u, 16.4f * u, 7.4f * u)
                }
                drawPath(path, tint, style = stroke)
                drawCircle(tint, radius = 2.3f * u, center = p(5.8f, 18.4f), style = Stroke(sw))
                drawCircle(tint, radius = 2.3f * u, center = p(18.2f, 5.8f), style = Stroke(sw))
            }

            HealthGlyph.FLAME -> {
                val outer = Path().apply {
                    moveTo(12.2f * u, 3.0f * u)
                    cubicTo(12.2f * u, 3.0f * u, 6.6f * u, 8.4f * u, 6.6f * u, 13.8f * u)
                    cubicTo(6.6f * u, 17.2f * u, 9.1f * u, 20f * u, 12.2f * u, 20f * u)
                    cubicTo(15.3f * u, 20f * u, 17.6f * u, 17.4f * u, 17.6f * u, 14.2f * u)
                    cubicTo(17.6f * u, 11.2f * u, 15.6f * u, 9.4f * u, 14.2f * u, 7.0f * u)
                    cubicTo(13.9f * u, 8.6f * u, 13.2f * u, 9.4f * u, 12.0f * u, 9.8f * u)
                    cubicTo(12.4f * u, 7.4f * u, 12.8f * u, 5.0f * u, 12.2f * u, 3.0f * u)
                    close()
                }
                drawPath(outer, tint, style = stroke)
                val inner = Path().apply {
                    moveTo(12f * u, 19.4f * u)
                    cubicTo(10.5f * u, 19.4f * u, 9.6f * u, 18.2f * u, 9.6f * u, 16.9f * u)
                    cubicTo(9.6f * u, 15.6f * u, 10.5f * u, 14.8f * u, 12f * u, 13.6f * u)
                    cubicTo(13.5f * u, 14.8f * u, 14.4f * u, 15.6f * u, 14.4f * u, 16.9f * u)
                    cubicTo(14.4f * u, 18.2f * u, 13.5f * u, 19.4f * u, 12f * u, 19.4f * u)
                    close()
                }
                drawPath(inner, tint)
            }

            HealthGlyph.WARNING -> {
                val triangle = Path().apply {
                    moveTo(12f * u, 4.2f * u)
                    lineTo(20.4f * u, 19f * u)
                    lineTo(3.6f * u, 19f * u)
                    close()
                }
                drawPath(triangle, tint, style = stroke)
                drawLine(tint, p(12f, 9.6f), p(12f, 13.8f), sw, StrokeCap.Round)
                drawCircle(tint, radius = 1.05f * u, center = p(12f, 16.4f))
            }

            HealthGlyph.CHECK -> {
                val path = Path().apply {
                    moveTo(5f * u, 12.6f * u)
                    lineTo(10f * u, 17.6f * u)
                    lineTo(19f * u, 7.2f * u)
                }
                drawPath(path, tint, style = stroke)
            }

            HealthGlyph.TARGET -> {
                drawCircle(tint, radius = 8.4f * u, center = p(12f, 12f), style = Stroke(sw))
                drawCircle(tint, radius = 4.6f * u, center = p(12f, 12f), style = Stroke(sw))
                drawCircle(tint, radius = 1.5f * u, center = p(12f, 12f))
            }

            HealthGlyph.CHEVRON_RIGHT -> {
                val path = Path().apply {
                    moveTo(9.5f * u, 5.6f * u)
                    lineTo(16f * u, 12f * u)
                    lineTo(9.5f * u, 18.4f * u)
                }
                drawPath(path, tint, style = stroke)
            }

            HealthGlyph.INFO -> {
                drawCircle(tint, radius = 8.4f * u, center = p(12f, 12f), style = Stroke(sw))
                drawLine(tint, p(12f, 11.2f), p(12f, 16.4f), sw, StrokeCap.Round)
                drawCircle(tint, radius = 1.15f * u, center = p(12f, 7.9f))
            }

            HealthGlyph.SHIELD -> {
                val shield = Path().apply {
                    moveTo(12f * u, 3.2f * u)
                    lineTo(18.8f * u, 5.8f * u)
                    lineTo(18.8f * u, 11.4f * u)
                    cubicTo(18.8f * u, 15.6f * u, 16.0f * u, 18.8f * u, 12f * u, 20.6f * u)
                    cubicTo(8.0f * u, 18.8f * u, 5.2f * u, 15.6f * u, 5.2f * u, 11.4f * u)
                    lineTo(5.2f * u, 5.8f * u)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                val check = Path().apply {
                    moveTo(8.8f * u, 11.9f * u)
                    lineTo(11.2f * u, 14.3f * u)
                    lineTo(15.4f * u, 9.8f * u)
                }
                drawPath(check, tint, style = Stroke(width = sw * 1.05f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }

            HealthGlyph.POWER -> {
                drawArc(
                    color = tint,
                    startAngle = -60f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = p(5f, 5f),
                    size = Size(14f * u, 14f * u),
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
                drawLine(tint, p(12f, 3.4f), p(12f, 11.6f), sw, StrokeCap.Round)
            }
        }
    }
}
