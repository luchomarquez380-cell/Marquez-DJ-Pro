package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.DeckId
import com.example.model.JogMode
import com.example.ui.theme.LocalVdjPalette
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-height vinyl JogWheel modeled after top Play Store DJ apps.
 * Center platter displays the auto-extracted song artwork (album cover / MP4 frame)
 * or a glowing rotating music logo when no artwork is embedded.
 */
@Composable
fun JogWheel(
    deckId: DeckId,
    angleDegrees: Float,
    progressFraction: Float,
    isPlaying: Boolean,
    jogMode: JogMode,
    accentColor: Color,
    artworkBitmap: Bitmap?,
    trackTitle: String,
    onJogTouch: (Boolean) -> Unit,
    onJogDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVdjPalette.current
    val density = LocalDensity.current
    var lastAngleRad by remember { mutableFloatStateOf(0f) }
    var isTouched by remember { mutableStateOf(false) }
    var minDimPx by remember { mutableFloatStateOf(0f) }

    val imageBitmap = remember(artworkBitmap) {
        artworkBitmap?.asImageBitmap()
    }

    val hubSizeDp = remember(minDimPx, density) {
        if (minDimPx <= 0f) 48.dp
        else with(density) { (minDimPx * 0.36f).toDp() }.coerceAtLeast(36.dp)
    }

    Box(
        modifier = modifier
            .padding(2.dp)
            .onSizeChanged { size ->
                minDimPx = minOf(size.width, size.height).toFloat()
            }
            .testTag("deck_${deckId.label.lowercase()}_jog_wheel")
            .semantics {
                contentDescription = "Deck ${deckId.label} jog wheel in ${jogMode.label} mode"
            }
            .pointerInput(deckId, jogMode) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        lastAngleRad = atan2(offset.y - cy, offset.x - cx)
                        isTouched = true
                        onJogTouch(true)
                    },
                    onDragEnd = {
                        isTouched = false
                        onJogTouch(false)
                    },
                    onDragCancel = {
                        isTouched = false
                        onJogTouch(false)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val currentRad = atan2(change.position.y - cy, change.position.x - cx)
                        var diff = currentRad - lastAngleRad
                        if (diff > PI.toFloat()) diff -= (2f * PI.toFloat())
                        if (diff < -PI.toFloat()) diff += (2f * PI.toFloat())
                        lastAngleRad = currentRad
                        val normalizedDelta = diff / (2f * PI.toFloat()) * 4f
                        onJogDelta(normalizedDelta)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // Outer Vinyl Platter, Strobe Rim, LED Progress Ring & Rotating Cue Needle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f).coerceAtLeast(1f)
            if (radius <= 2f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)

            // Active glow halo
            if (isTouched || isPlaying) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isTouched) 0.45f else 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }

            // Brushed metallic outer platter bezel
            val platterR = (radius - 2.dp.toPx()).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.surfaceElevated, palette.background),
                    center = Offset(center.x - platterR * 0.25f, center.y - platterR * 0.25f),
                    radius = (platterR * 1.45f).coerceAtLeast(1f)
                ),
                radius = platterR,
                center = center
            )

            // Rotating strobe dots around platter rim
            val dotCount = 32
            val strobeR = (platterR - 2.5.dp.toPx()).coerceAtLeast(1f)
            for (i in 0 until dotCount) {
                val dotAngle = Math.toRadians((i * (360f / dotCount) + angleDegrees * 0.4f).toDouble())
                val dx = center.x + (strobeR * cos(dotAngle)).toFloat()
                val dy = center.y + (strobeR * sin(dotAngle)).toFloat()
                drawCircle(
                    color = if (i % 4 == 0) accentColor.copy(alpha = 0.78f) else palette.border,
                    radius = if (i % 4 == 0) 1.6.dp.toPx() else 1.0.dp.toPx(),
                    center = Offset(dx, dy)
                )
            }

            // Track progress LED ring
            val ringRadius = (radius - 7.dp.toPx()).coerceAtLeast(1f)
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                size = Size(ringRadius * 2, ringRadius * 2),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = if (isTouched) palette.warningAmber else accentColor,
                startAngle = -90f,
                sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                size = Size(ringRadius * 2, ringRadius * 2),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )

            // Concentric vinyl grooves
            val grooveColor = palette.textSecondary.copy(alpha = 0.16f)
            for (factor in listOf(0.80f, 0.70f, 0.60f, 0.50f, 0.42f)) {
                drawCircle(
                    color = grooveColor,
                    radius = (radius * factor).coerceAtLeast(1f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Rotating platter slipmat marker needle
            val angleRad = Math.toRadians((angleDegrees - 90f).toDouble())
            val startR = radius * 0.36f
            val endR = radius * 0.82f
            val p1 = Offset(
                center.x + (startR * cos(angleRad)).toFloat(),
                center.y + (startR * sin(angleRad)).toFloat()
            )
            val p2 = Offset(
                center.x + (endR * cos(angleRad)).toFloat(),
                center.y + (endR * sin(angleRad)).toFloat()
            )
            drawLine(
                color = if (isPlaying || isTouched) accentColor else palette.textPrimary,
                start = p1,
                end = p2,
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = palette.textPrimary,
                radius = 2.8.dp.toPx(),
                center = p2
            )
        }

        // Center Rotating Hub: Auto Song Cover Artwork OR Glowing Music Logo
        Box(
            modifier = Modifier
                .size(hubSizeDp)
                .graphicsLayer { rotationZ = angleDegrees }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(palette.surfaceElevated, palette.background)
                    )
                )
                .border(
                    width = 2.dp,
                    color = if (isTouched) palette.warningAmber else accentColor,
                    shape = CircleShape
                )
                .testTag("deck_${deckId.label.lowercase()}_jog_center_logo"),
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Song artwork for $trackTitle",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Authentic turntable center spindle ring
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(palette.background)
                        .border(1.5.dp, accentColor, CircleShape)
                )
            } else {
                // Vector Music Logo (Double Eighth Note + Vinyl Ring) rotating inside center disc
                val ringGlow = if (trackTitle.isNotBlank()) accentColor else accentColor.copy(alpha = 0.72f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    if (w <= 4f || h <= 4f) return@Canvas
                    val cx = w / 2f
                    val cy = h / 2f
                    val r = minOf(w, h) / 2f

                    // Inner accent ring
                    drawCircle(
                        color = ringGlow.copy(alpha = 0.22f),
                        radius = r * 0.76f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    // Stylized Music Logo (Dual Beamed Note)
                    val noteColor = if (isTouched) palette.warningAmber else ringGlow
                    rotate(degrees = 0f, pivot = Offset(cx, cy)) {
                        val leftX = cx - r * 0.22f
                        val rightX = cx + r * 0.20f
                        val topY = cy - r * 0.28f
                        val bottomLeftY = cy + r * 0.22f
                        val bottomRightY = cy + r * 0.14f

                        // Top beam connecting both stems
                        val beam = Path().apply {
                            moveTo(leftX, topY)
                            lineTo(rightX + r * 0.04f, topY - r * 0.10f)
                            lineTo(rightX + r * 0.04f, topY + r * 0.03f)
                            lineTo(leftX, topY + r * 0.13f)
                            close()
                        }
                        drawPath(path = beam, color = noteColor)

                        // Left & right stems
                        drawLine(
                            color = noteColor,
                            start = Offset(leftX + r * 0.02f, topY + r * 0.06f),
                            end = Offset(leftX + r * 0.02f, bottomLeftY),
                            strokeWidth = (r * 0.09f).coerceAtLeast(2f),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = noteColor,
                            start = Offset(rightX + r * 0.01f, topY - r * 0.04f),
                            end = Offset(rightX + r * 0.01f, bottomRightY),
                            strokeWidth = (r * 0.09f).coerceAtLeast(2f),
                            cap = StrokeCap.Round
                        )

                        // Tilted note heads
                        drawOval(
                            color = noteColor,
                            topLeft = Rect(
                                leftX - r * 0.14f,
                                bottomLeftY - r * 0.09f,
                                leftX + r * 0.06f,
                                bottomLeftY + r * 0.09f
                            ).topLeft,
                            size = Size(r * 0.22f, r * 0.16f)
                        )
                        drawOval(
                            color = noteColor,
                            topLeft = Offset(rightX - r * 0.15f, bottomRightY - r * 0.09f),
                            size = Size(r * 0.22f, r * 0.16f)
                        )
                    }
                }
            }
        }
    }
}
