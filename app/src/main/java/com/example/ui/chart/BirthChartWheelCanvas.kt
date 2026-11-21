package com.example.ui.chart

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.astro.*
import kotlin.math.*

/**
 * Dynamic, interactive astrological birth chart wheel rendered via Compose Canvas.
 * Supports tapping to inspect planets and house cusps with smooth animated highlights.
 */
@Composable
fun BirthChartWheelCanvas(
    chart: CalculatedBirthChart,
    selectedPlanet: PlanetType?,
    onSelectPlanet: (PlanetType) -> Unit,
    modifier: Modifier = Modifier
) {
    // Infinite pulse for the selected planet badge
    val infiniteTransition = rememberInfiniteTransition(label = "planet_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("birth_chart_wheel_canvas")
            .pointerInput(chart) {
                detectTapGestures { tapOffset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val dx = tapOffset.x - centerX
                    val dy = tapOffset.y - centerY
                    val tapDist = sqrt(dx * dx + dy * dy)
                    val radius = min(centerX, centerY) * 0.92f

                    // If tap is within the wheel area
                    if (tapDist in (radius * 0.25f)..(radius * 1.05f)) {
                        // Calculate angle in degrees (0° at Ascendant = 180° math angle, standard counter-clockwise)
                        var tapAngle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        if (tapAngle < 0) tapAngle += 360f

                        // Find the closest planet
                        var closestPlanet: PlanetType? = null
                        var minAngularDist = 180f

                        for (placement in chart.placements) {
                            // Convert placement degree into wheel angle:
                            // Ascendant is anchored to 180° (9 o'clock)
                            val wheelDeg = ((ascendantToWheelAngle(placement.degree, chart.ascendantDegree)) % 360f + 360f) % 360f
                            var diff = abs(wheelDeg - tapAngle)
                            if (diff > 180f) diff = 360f - diff

                            if (diff < minAngularDist && diff < 18f) {
                                minAngularDist = diff
                                closestPlanet = placement.planet
                            }
                        }

                        if (closestPlanet != null) {
                            onSelectPlanet(closestPlanet)
                        } else {
                            // If no direct planet was hit, pick closest planet on wheel
                            var nearest: PlanetType = chart.placements.first().planet
                            var nearestDist = 360f
                            for (p in chart.placements) {
                                val wDeg = ((ascendantToWheelAngle(p.degree, chart.ascendantDegree)) % 360f + 360f) % 360f
                                var d = abs(wDeg - tapAngle)
                                if (d > 180f) d = 360f - d
                                if (d < nearestDist) {
                                    nearestDist = d
                                    nearest = p.planet
                                }
                            }
                            onSelectPlanet(nearest)
                        }
                    }
                }
            }
    ) {
        val width = size.width
        val height = size.height
        val center = Offset(width / 2f, height / 2f)
        val outerRadius = min(width, height) / 2f * 0.94f
        val zodiacBandWidth = outerRadius * 0.22f
        val houseBandRadius = outerRadius - zodiacBandWidth
        val innerAspectRadius = houseBandRadius * 0.62f

        // 1. Draw outer background circle
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF161233), Color(0xFF090618)),
                center = center,
                radius = outerRadius
            ),
            radius = outerRadius,
            center = center
        )

        // 2. Draw 12 Zodiac Segments (Each 30°)
        for (i in 0 until 12) {
            val sign = ZodiacSign.entries[i]
            val signStartDeg = (i * 30.0).toFloat()
            val startWheelAngle = ascendantToWheelAngle(signStartDeg.toDouble(), chart.ascendantDegree)

            // Segment background with elemental tint (counter-clockwise along zodiac order)
            drawArc(
                color = Color(sign.elementColorHex).copy(alpha = 0.16f),
                startAngle = startWheelAngle,
                sweepAngle = -30f,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = androidx.compose.ui.geometry.Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = zodiacBandWidth)
            )

            // Radial divider lines between signs
            val divRad = Math.toRadians(startWheelAngle.toDouble())
            val p1 = Offset(
                center.x + (houseBandRadius * cos(divRad)).toFloat(),
                center.y + (houseBandRadius * sin(divRad)).toFloat()
            )
            val p2 = Offset(
                center.x + (outerRadius * cos(divRad)).toFloat(),
                center.y + (outerRadius * sin(divRad)).toFloat()
            )
            drawLine(
                color = Color(0xFF4A3B78).copy(alpha = 0.6f),
                start = p1,
                end = p2,
                strokeWidth = 1.5f
            )

            // Draw Zodiac glyph in the center of the counter-clockwise 30° arc
            val glyphAngleRad = Math.toRadians((startWheelAngle - 15f).toDouble())
            val glyphR = outerRadius - (zodiacBandWidth / 2f)
            val glyphX = center.x + (glyphR * cos(glyphAngleRad)).toFloat()
            val glyphY = center.y + (glyphR * sin(glyphAngleRad)).toFloat()

            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = sign.colorHex.toInt()
                    textSize = outerRadius * 0.08f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }
                drawText(sign.symbol, glyphX, glyphY + (outerRadius * 0.028f), paint)
            }
        }

        // 3. Draw Concentric Separator Rings
        drawCircle(color = Color(0xFFFFD700).copy(alpha = 0.65f), radius = outerRadius, center = center, style = Stroke(2f))
        drawCircle(color = Color(0xFFA855F7).copy(alpha = 0.5f), radius = houseBandRadius, center = center, style = Stroke(1.5f))
        drawCircle(color = Color(0xFF6366F1).copy(alpha = 0.35f), radius = innerAspectRadius, center = center, style = Stroke(1f))

        // 4. Draw 12 House Cusp Lines (Placidus or Whole Sign from chart.houseCusps)
        val cusps = if (chart.houseCusps.size == 12) {
            chart.houseCusps
        } else {
            (0 until 12).map { h -> (chart.ascendantDegree + h * 30.0) % 360.0 }
        }
        for (h in 0 until 12) {
            val cuspDeg = cusps[h]
            val nextCuspDeg = cusps[(h + 1) % 12]
            val houseAngle = ascendantToWheelAngle(cuspDeg, chart.ascendantDegree)
            val hRad = Math.toRadians(houseAngle.toDouble())
            val cuspInner = Offset(
                center.x + (innerAspectRadius * cos(hRad)).toFloat(),
                center.y + (innerAspectRadius * sin(hRad)).toFloat()
            )
            val cuspOuter = Offset(
                center.x + (houseBandRadius * cos(hRad)).toFloat(),
                center.y + (houseBandRadius * sin(hRad)).toFloat()
            )
            val isWholeSign = chart.houseSystem == HouseSystem.WHOLE_SIGN
            drawLine(
                color = if (isWholeSign) Color(0xFF10B981).copy(alpha = 0.55f) else Color(0xFF94A3B8).copy(alpha = 0.5f),
                start = cuspInner,
                end = cuspOuter,
                strokeWidth = if (h % 3 == 0) 2.0f else 1.2f
            )

            // House number label centered inside the actual house arc
            val arcSpan = (nextCuspDeg - cuspDeg + 360.0) % 360.0
            val midDeg = (cuspDeg + arcSpan / 2.0) % 360.0
            val houseLabelAngleRad = Math.toRadians(ascendantToWheelAngle(midDeg, chart.ascendantDegree).toDouble())
            val labelR = (houseBandRadius + innerAspectRadius) / 2f
            val numX = center.x + (labelR * cos(houseLabelAngleRad)).toFloat()
            val numY = center.y + (labelR * sin(houseLabelAngleRad)).toFloat()

            drawContext.canvas.nativeCanvas.apply {
                val paint = Paint().apply {
                    color = android.graphics.Color.argb(180, 226, 232, 240)
                    textSize = outerRadius * 0.045f
                    textAlign = Paint.Align.CENTER
                    isAntiAlias = true
                }
                drawText("${h + 1}", numX, numY + (outerRadius * 0.015f), paint)
            }
        }

        // 5. Major Chart Axes: Ascendant (AC), Midheaven (MC), Descendant (DC), Imum Coeli (IC)
        // Ascendant is anchored to 180° (West / Left)
        val acOuter = Offset(center.x - outerRadius, center.y)
        val acInner = Offset(center.x + outerRadius, center.y)
        drawLine(
            color = Color(0xFFFFD700),
            start = Offset(center.x - outerRadius, center.y),
            end = Offset(center.x - innerAspectRadius * 0.5f, center.y),
            strokeWidth = 3f
        )
        // DC (Right)
        drawLine(
            color = Color(0xFFF472B6).copy(alpha = 0.7f),
            start = Offset(center.x + innerAspectRadius * 0.5f, center.y),
            end = Offset(center.x + outerRadius, center.y),
            strokeWidth = 2f
        )

        // MC (Top) & IC (Bottom) relative to calculated MC degree
        val mcWheelAngle = ascendantToWheelAngle(chart.midheavenDegree, chart.ascendantDegree)
        val mcRad = Math.toRadians(mcWheelAngle.toDouble())
        val icRad = Math.toRadians((mcWheelAngle + 180.0) % 360.0)

        // Draw MC Line
        drawLine(
            color = Color(0xFFA855F7),
            start = Offset(center.x + (innerAspectRadius * 0.5f * cos(mcRad)).toFloat(), center.y + (innerAspectRadius * 0.5f * sin(mcRad)).toFloat()),
            end = Offset(center.x + (outerRadius * cos(mcRad)).toFloat(), center.y + (outerRadius * sin(mcRad)).toFloat()),
            strokeWidth = 3f
        )
        // Draw IC Line
        drawLine(
            color = Color(0xFF60A5FA).copy(alpha = 0.7f),
            start = Offset(center.x + (innerAspectRadius * 0.5f * cos(icRad)).toFloat(), center.y + (innerAspectRadius * 0.5f * sin(icRad)).toFloat()),
            end = Offset(center.x + (outerRadius * cos(icRad)).toFloat(), center.y + (outerRadius * sin(icRad)).toFloat()),
            strokeWidth = 2f
        )

        // Draw Axis Badges (AC, MC, DC, IC)
        drawContext.canvas.nativeCanvas.apply {
            val axisPaint = Paint().apply {
                color = android.graphics.Color.WHITE
                textSize = outerRadius * 0.055f
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
                isAntiAlias = true
            }
            // AC Badge
            drawText("AC", center.x - outerRadius + 22f, center.y - 10f, axisPaint.apply { color = 0xFFFFD700.toInt() })
            // MC Badge
            val mcLabelX = center.x + ((outerRadius - 20f) * cos(mcRad)).toFloat()
            val mcLabelY = center.y + ((outerRadius - 20f) * sin(mcRad)).toFloat()
            drawText("MC", mcLabelX, mcLabelY - 10f, axisPaint.apply { color = 0xFFA855F7.toInt() })
        }

        // 6. Draw Planetary Aspect Lines inside Inner Circle
        for (aspLink in chart.aspects) {
            val p1Angle = Math.toRadians(ascendantToWheelAngle(chart.placements.first { it.planet == aspLink.planet1 }.degree, chart.ascendantDegree).toDouble())
            val p2Angle = Math.toRadians(ascendantToWheelAngle(chart.placements.first { it.planet == aspLink.planet2 }.degree, chart.ascendantDegree).toDouble())

            val p1Pt = Offset(
                center.x + (innerAspectRadius * cos(p1Angle)).toFloat(),
                center.y + (innerAspectRadius * sin(p1Angle)).toFloat()
            )
            val p2Pt = Offset(
                center.x + (innerAspectRadius * cos(p2Angle)).toFloat(),
                center.y + (innerAspectRadius * sin(p2Angle)).toFloat()
            )

            val aspectAlpha = when (aspLink.aspect) {
                ChartAspect.TRINE, ChartAspect.CONJUNCTION -> 0.7f
                ChartAspect.SEXTILE -> 0.5f
                ChartAspect.SQUARE, ChartAspect.OPPOSITION -> 0.6f
            }

            drawLine(
                color = Color(aspLink.aspect.colorHex).copy(alpha = aspectAlpha),
                start = p1Pt,
                end = p2Pt,
                strokeWidth = if (aspLink.aspect == ChartAspect.TRINE || aspLink.aspect == ChartAspect.SQUARE) 2.2f else 1.5f
            )
        }

        // 7. Draw Planets along the planetary track
        val planetTrackRadius = (houseBandRadius + innerAspectRadius) / 2f
        for (placement in chart.placements) {
            val wheelAngle = ascendantToWheelAngle(placement.degree, chart.ascendantDegree)
            val rad = Math.toRadians(wheelAngle.toDouble())

            val planetX = center.x + (planetTrackRadius * cos(rad)).toFloat()
            val planetY = center.y + (planetTrackRadius * sin(rad)).toFloat()

            val isSelected = placement.planet == selectedPlanet

            // Leader tick line from planet to outer rim degree
            val rimX = center.x + (houseBandRadius * cos(rad)).toFloat()
            val rimY = center.y + (houseBandRadius * sin(rad)).toFloat()
            drawLine(
                color = Color(placement.planet.colorHex).copy(alpha = 0.5f),
                start = Offset(planetX, planetY),
                end = Offset(rimX, rimY),
                strokeWidth = 1f
            )

            // Planet Node Circle
            val baseRadius = outerRadius * 0.055f
            val currentRadius = if (isSelected) baseRadius * pulseScale else baseRadius

            if (isSelected) {
                // Radiant glow ring for selected planet
                drawCircle(
                    color = Color(placement.planet.colorHex).copy(alpha = 0.4f),
                    radius = currentRadius + 8f,
                    center = Offset(planetX, planetY)
                )
            }

            drawCircle(
                color = Color(placement.planet.colorHex),
                radius = currentRadius,
                center = Offset(planetX, planetY)
            )
            drawCircle(
                color = Color(0xFF090618),
                radius = currentRadius - 3f,
                center = Offset(planetX, planetY)
            )

            // Planet Glyph text
            drawContext.canvas.nativeCanvas.apply {
                val glyphPaint = Paint().apply {
                    color = placement.planet.colorHex.toInt()
                    textSize = baseRadius * 1.35f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                    isAntiAlias = true
                }
                drawText(placement.planet.symbol, planetX, planetY + (baseRadius * 0.45f), glyphPaint)
            }
        }
    }
}

/**
 * Converts standard astrological ecliptic degree (0° Aries to 360°) to canvas wheel angle,
 * with the user's Ascendant anchored at 180° (West / Left / 9 o'clock), moving counter-clockwise.
 */
private fun ascendantToWheelAngle(degree: Double, ascendantDeg: Double): Float {
    // Difference from Ascendant:
    // Placements with degree == ascendantDeg are at 180°
    // 1st house goes from 180° down into 4th house (90° = bottom / IC)
    val diffFromAscendant = (degree - ascendantDeg + 360.0) % 360.0
    // In screen coordinates: 180° is left, 90° is bottom, 0° is right, 270° is top
    val wheelAngle = (180.0 - diffFromAscendant + 360.0) % 360.0
    return wheelAngle.toFloat()
}
