package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.LocalMahnegarTheme
import com.example.ui.theme.WeatherCloudShade
import com.example.ui.theme.WeatherFogViolet
import com.example.ui.theme.WeatherRainBlue
import com.example.ui.theme.WeatherSnowBlue
import com.example.ui.theme.WeatherStormOrange
import com.example.ui.theme.WeatherSunGold
import com.example.weather.WeatherKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-contrast, saturated weather illustrations with crisp theme-adaptive outlines.
 */
@Composable
fun RoyalWeatherIcon(
    kind: WeatherKind,
    modifier: Modifier = Modifier,
    outlineColor: Color = LocalMahnegarTheme.current.textPrimary
) {
    Canvas(modifier = modifier) {
        when (kind) {
            WeatherKind.CLEAR -> drawSaturatedSun(
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                radius = size.minDimension * 0.25f,
                outlineColor = outlineColor
            )

            WeatherKind.PARTLY_CLOUDY -> {
                drawSaturatedSun(
                    center = Offset(size.width * 0.66f, size.height * 0.34f),
                    radius = size.minDimension * 0.18f,
                    outlineColor = outlineColor
                )
                drawCrispCloud(
                    center = Offset(size.width * 0.44f, size.height * 0.62f),
                    cloudWidth = size.minDimension * 0.68f,
                    outlineColor = outlineColor
                )
            }

            WeatherKind.CLOUDY -> {
                drawCrispCloud(
                    center = Offset(size.width * 0.50f, size.height * 0.54f),
                    cloudWidth = size.minDimension * 0.78f,
                    outlineColor = outlineColor
                )
            }

            WeatherKind.FOG -> {
                drawCrispCloud(
                    center = Offset(size.width * 0.50f, size.height * 0.38f),
                    cloudWidth = size.minDimension * 0.68f,
                    outlineColor = outlineColor
                )
                val wStroke = size.minDimension * 0.085f
                drawLine(
                    color = outlineColor.copy(alpha = 0.45f),
                    start = Offset(size.width * 0.16f, size.height * 0.71f),
                    end = Offset(size.width * 0.84f, size.height * 0.71f),
                    strokeWidth = wStroke + 1.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = WeatherFogViolet,
                    start = Offset(size.width * 0.16f, size.height * 0.71f),
                    end = Offset(size.width * 0.84f, size.height * 0.71f),
                    strokeWidth = wStroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = outlineColor.copy(alpha = 0.40f),
                    start = Offset(size.width * 0.24f, size.height * 0.86f),
                    end = Offset(size.width * 0.76f, size.height * 0.86f),
                    strokeWidth = wStroke * 0.88f + 1.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = WeatherFogViolet.copy(alpha = 0.85f),
                    start = Offset(size.width * 0.24f, size.height * 0.86f),
                    end = Offset(size.width * 0.76f, size.height * 0.86f),
                    strokeWidth = wStroke * 0.88f,
                    cap = StrokeCap.Round
                )
            }

            WeatherKind.RAIN -> {
                drawCrispCloud(
                    center = Offset(size.width * 0.50f, size.height * 0.39f),
                    cloudWidth = size.minDimension * 0.72f,
                    outlineColor = outlineColor
                )
                val dropLen = size.height * 0.19f
                val strokeW = size.minDimension * 0.095f
                listOf(0.30f, 0.50f, 0.70f).forEachIndexed { i, nx ->
                    val y0 = size.height * (0.67f + if (i == 1) 0.05f else 0f)
                    val start = Offset(size.width * nx, y0)
                    val end = Offset(size.width * nx - size.width * 0.05f, y0 + dropLen)
                    drawLine(
                        color = outlineColor.copy(alpha = 0.55f),
                        start = start,
                        end = end,
                        strokeWidth = strokeW + 1.3f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = WeatherRainBlue,
                        start = start,
                        end = end,
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            }

            WeatherKind.SNOW -> {
                drawCrispCloud(
                    center = Offset(size.width * 0.50f, size.height * 0.39f),
                    cloudWidth = size.minDimension * 0.72f,
                    outlineColor = outlineColor
                )
                listOf(0.30f to 0.75f, 0.50f to 0.85f, 0.70f to 0.75f).forEach { (nx, ny) ->
                    val c = Offset(size.width * nx, size.height * ny)
                    val r = size.minDimension * 0.075f
                    drawCircle(color = outlineColor.copy(alpha = 0.65f), radius = r + 0.9f, center = c)
                    drawCircle(color = WeatherSnowBlue, radius = r, center = c)
                    drawCircle(color = Color.White, radius = r * 0.42f, center = c)
                }
            }

            WeatherKind.STORM -> {
                drawCrispCloud(
                    center = Offset(size.width * 0.50f, size.height * 0.37f),
                    cloudWidth = size.minDimension * 0.72f,
                    outlineColor = outlineColor
                )
                val bolt = Path().apply {
                    moveTo(size.width * 0.54f, size.height * 0.52f)
                    lineTo(size.width * 0.38f, size.height * 0.74f)
                    lineTo(size.width * 0.50f, size.height * 0.74f)
                    lineTo(size.width * 0.42f, size.height * 0.96f)
                    lineTo(size.width * 0.65f, size.height * 0.67f)
                    lineTo(size.width * 0.53f, size.height * 0.67f)
                    close()
                }
                drawPath(
                    path = bolt,
                    brush = Brush.verticalGradient(listOf(WeatherSunGold, WeatherStormOrange))
                )
                drawPath(
                    path = bolt,
                    color = outlineColor.copy(alpha = 0.80f),
                    style = Stroke(width = 1.2f, join = StrokeJoin.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawSaturatedSun(center: Offset, radius: Float, outlineColor: Color) {
    val rayOuter = radius * 1.66f
    val rayInner = radius * 1.26f
    for (i in 0 until 8) {
        val angle = i * (PI / 4.0)
        val p1 = Offset(
            center.x + (cos(angle) * rayInner).toFloat(),
            center.y + (sin(angle) * rayInner).toFloat()
        )
        val p2 = Offset(
            center.x + (cos(angle) * rayOuter).toFloat(),
            center.y + (sin(angle) * rayOuter).toFloat()
        )
        drawLine(
            color = outlineColor.copy(alpha = 0.55f),
            start = p1,
            end = p2,
            strokeWidth = radius * 0.28f + 1.1f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = WeatherSunGold,
            start = p1,
            end = p2,
            strokeWidth = radius * 0.24f,
            cap = StrokeCap.Round
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFD54F), WeatherSunGold),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = outlineColor.copy(alpha = 0.70f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.2f)
    )
}

private fun DrawScope.drawCrispCloud(center: Offset, cloudWidth: Float, outlineColor: Color) {
    val h = cloudWidth * 0.50f
    val left = center.x - cloudWidth * 0.5f
    val top = center.y - h * 0.30f

    drawRoundRect(
        color = WeatherCloudShade.copy(alpha = 0.65f),
        topLeft = Offset(left, top + h * 0.16f),
        size = Size(cloudWidth, h * 0.72f),
        cornerRadius = CornerRadius(h * 0.36f, h * 0.36f)
    )

    val outlineStroke = Stroke(width = 1.25f)
    val leftPuffCenter = Offset(center.x - cloudWidth * 0.17f, center.y - h * 0.18f)
    val leftPuffRadius = cloudWidth * 0.22f
    val rightPuffCenter = Offset(center.x + cloudWidth * 0.12f, center.y - h * 0.26f)
    val rightPuffRadius = cloudWidth * 0.28f

    drawCircle(color = outlineColor.copy(alpha = 0.72f), radius = leftPuffRadius + 1.1f, center = leftPuffCenter)
    drawCircle(color = outlineColor.copy(alpha = 0.72f), radius = rightPuffRadius + 1.1f, center = rightPuffCenter)

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFF3F4FF), WeatherCloudShade.copy(alpha = 0.45f))),
        topLeft = Offset(left + 1.2f, top + h * 0.08f),
        size = Size(cloudWidth - 2.4f, h * 0.72f),
        cornerRadius = CornerRadius(h * 0.36f, h * 0.36f)
    )
    drawCircle(color = Color.White, radius = leftPuffRadius, center = leftPuffCenter)
    drawCircle(color = Color.White, radius = rightPuffRadius, center = rightPuffCenter)

    drawRoundRect(
        color = outlineColor.copy(alpha = 0.72f),
        topLeft = Offset(left + 1.2f, top + h * 0.08f),
        size = Size(cloudWidth - 2.4f, h * 0.72f),
        cornerRadius = CornerRadius(h * 0.36f, h * 0.36f),
        style = outlineStroke
    )
}
