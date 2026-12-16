package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.IconEmblemShape
import com.example.model.PremiumAppIcon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp adaptive vector renderer for all 50 original AEROVANT App Icons
 * and Custom Icon Studio concepts (Dark & Light adaptive frame preview).
 */
@Composable
fun AppIconArtwork(
    emblem: IconEmblemShape,
    bgStart: Color,
    bgEnd: Color,
    foregroundPrimary: Color,
    foregroundAccent: Color,
    lightAdaptiveFrame: Boolean = false,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val frameStart = if (lightAdaptiveFrame) Color(0xFFF8FAFC) else bgStart
    val frameEnd = if (lightAdaptiveFrame) Color(0xFFE2E8F0) else bgEnd
    val fgMain = if (lightAdaptiveFrame) bgEnd else foregroundPrimary
    val fgAcc = if (lightAdaptiveFrame) foregroundAccent else foregroundAccent
    val shape = RoundedCornerShape((size.value * 0.24f).dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(listOf(frameStart, frameEnd)))
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(listOf(fgAcc.copy(alpha = 0.7f), fgMain.copy(alpha = 0.35f))),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = minOf(w, h) * 0.32f
            val stroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round)

            // Subtle radial spotlight
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(fgAcc.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(cx, cy)
            )

            when (emblem) {
                IconEmblemShape.APEX_A -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r * 1.05f)
                        lineTo(cx + r * 0.92f, cy + r * 0.88f)
                        lineTo(cx + r * 0.42f, cy + r * 0.88f)
                        lineTo(cx, cy - r * 0.05f)
                        lineTo(cx - r * 0.42f, cy + r * 0.88f)
                        lineTo(cx - r * 0.92f, cy + r * 0.88f)
                        close()
                    }
                    drawPath(path, color = fgMain)
                    drawArc(
                        color = fgAcc,
                        startAngle = 195f,
                        sweepAngle = 155f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 1.15f, cy - r * 0.28f),
                        size = Size(r * 2.3f, r * 0.95f),
                        style = stroke
                    )
                }

                IconEmblemShape.CROWN -> {
                    val path = Path().apply {
                        moveTo(cx - r, cy + r * 0.55f)
                        lineTo(cx - r * 1.05f, cy - r * 0.45f)
                        lineTo(cx - r * 0.42f, cy + r * 0.05f)
                        lineTo(cx, cy - r * 0.85f)
                        lineTo(cx + r * 0.42f, cy + r * 0.05f)
                        lineTo(cx + r * 1.05f, cy - r * 0.45f)
                        lineTo(cx + r, cy + r * 0.55f)
                        close()
                    }
                    drawPath(path, color = fgMain)
                    drawRoundRect(
                        color = fgAcc,
                        topLeft = Offset(cx - r * 0.95f, cy + r * 0.65f),
                        size = Size(r * 1.9f, r * 0.25f),
                        cornerRadius = CornerRadius(r * 0.12f)
                    )
                }

                IconEmblemShape.GAMEPAD -> {
                    drawRoundRect(
                        color = fgMain,
                        topLeft = Offset(cx - r * 1.1f, cy - r * 0.52f),
                        size = Size(r * 2.2f, r * 1.05f),
                        cornerRadius = CornerRadius(r * 0.5f),
                        style = stroke
                    )
                    // D-pad
                    drawLine(fgAcc, Offset(cx - r * 0.58f, cy - r * 0.22f), Offset(cx - r * 0.58f, cy + r * 0.22f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                    drawLine(fgAcc, Offset(cx - r * 0.8f, cy), Offset(cx - r * 0.36f, cy), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                    // Action buttons
                    drawCircle(fgAcc, radius = r * 0.14f, center = Offset(cx + r * 0.48f, cy - r * 0.16f))
                    drawCircle(fgMain, radius = r * 0.14f, center = Offset(cx + r * 0.72f, cy + r * 0.12f))
                }

                IconEmblemShape.LION_SHIELD, IconEmblemShape.CRICKET_SHIELD, IconEmblemShape.FOOTBALL_CREST -> {
                    val shield = Path().apply {
                        moveTo(cx, cy - r * 1.05f)
                        lineTo(cx + r * 0.95f, cy - r * 0.6f)
                        lineTo(cx + r * 0.8f, cy + r * 0.35f)
                        lineTo(cx, cy + r * 1.08f)
                        lineTo(cx - r * 0.8f, cy + r * 0.35f)
                        lineTo(cx - r * 0.95f, cy - r * 0.6f)
                        close()
                    }
                    drawPath(shield, color = fgMain.copy(alpha = 0.22f))
                    drawPath(shield, color = fgMain, style = stroke)
                    drawCircle(fgAcc, radius = r * 0.38f, center = Offset(cx, cy - r * 0.05f))
                    drawCircle(bgStart, radius = r * 0.16f, center = Offset(cx, cy - r * 0.05f))
                }

                IconEmblemShape.WARRIOR_CREST -> {
                    // Original Indian Gaming-Inspired Tactical Crest (Tri-tone chevron + visor emblem)
                    val outer = Path().apply {
                        moveTo(cx, cy - r * 1.08f)
                        lineTo(cx + r * 0.96f, cy - r * 0.35f)
                        lineTo(cx + r * 0.68f, cy + r * 0.85f)
                        lineTo(cx, cy + r * 1.08f)
                        lineTo(cx - r * 0.68f, cy + r * 0.85f)
                        lineTo(cx - r * 0.96f, cy - r * 0.35f)
                        close()
                    }
                    drawPath(outer, color = fgMain.copy(alpha = 0.24f))
                    drawPath(outer, color = fgMain, style = stroke)
                    // Tactical twin chevrons
                    val upperChevron = Path().apply {
                        moveTo(cx - r * 0.56f, cy - r * 0.12f)
                        lineTo(cx, cy - r * 0.58f)
                        lineTo(cx + r * 0.56f, cy - r * 0.12f)
                    }
                    drawPath(upperChevron, color = fgMain, style = stroke)
                    val lowerChevron = Path().apply {
                        moveTo(cx - r * 0.48f, cy + r * 0.34f)
                        lineTo(cx, cy + r * 0.72f)
                        lineTo(cx + r * 0.48f, cy + r * 0.34f)
                    }
                    drawPath(lowerChevron, color = fgAcc, style = stroke)
                    drawCircle(Color.White, radius = r * 0.14f, center = Offset(cx, cy + r * 0.06f))
                }

                IconEmblemShape.DRAGON_FLAME, IconEmblemShape.ROCKET_WING -> {
                    val flame = Path().apply {
                        moveTo(cx, cy - r * 1.08f)
                        quadraticTo(cx + r * 0.95f, cy - r * 0.15f, cx + r * 0.55f, cy + r * 0.82f)
                        lineTo(cx, cy + r * 0.42f)
                        lineTo(cx - r * 0.55f, cy + r * 0.82f)
                        quadraticTo(cx - r * 0.95f, cy - r * 0.15f, cx, cy - r * 1.08f)
                        close()
                    }
                    drawPath(flame, color = fgMain)
                    drawCircle(fgAcc, radius = r * 0.24f, center = Offset(cx, cy + r * 0.05f))
                }

                IconEmblemShape.PRISM_STAR -> {
                    val star = Path()
                    val points = 8
                    for (i in 0 until points) {
                        val angle = (i * 2.0 * PI / points) - PI / 2.0
                        val rad = if (i % 2 == 0) r * 1.05f else r * 0.42f
                        val x = cx + (cos(angle) * rad).toFloat()
                        val y = cy + (sin(angle) * rad).toFloat()
                        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                    }
                    star.close()
                    drawPath(star, color = fgMain)
                    drawCircle(fgAcc, radius = r * 0.24f, center = Offset(cx, cy))
                }

                IconEmblemShape.PANDA_BOT, IconEmblemShape.MECHA_HELM, IconEmblemShape.WOLF_CYBER -> {
                    drawCircle(fgMain, radius = r * 0.82f, center = Offset(cx, cy + r * 0.08f), style = stroke)
                    // Ears / Horns
                    drawCircle(fgAcc, radius = r * 0.24f, center = Offset(cx - r * 0.65f, cy - r * 0.62f))
                    drawCircle(fgAcc, radius = r * 0.24f, center = Offset(cx + r * 0.65f, cy - r * 0.62f))
                    // Visor eyes
                    drawRoundRect(
                        color = fgAcc,
                        topLeft = Offset(cx - r * 0.48f, cy - r * 0.1f),
                        size = Size(r * 0.96f, r * 0.34f),
                        cornerRadius = CornerRadius(r * 0.16f)
                    )
                }

                IconEmblemShape.BOLT_ORBIT -> {
                    val bolt = Path().apply {
                        moveTo(cx + r * 0.18f, cy - r * 1.02f)
                        lineTo(cx - r * 0.58f, cy + r * 0.08f)
                        lineTo(cx + r * 0.02f, cy + r * 0.08f)
                        lineTo(cx - r * 0.18f, cy + r * 1.02f)
                        lineTo(cx + r * 0.58f, cy - r * 0.08f)
                        lineTo(cx - r * 0.02f, cy - r * 0.08f)
                        close()
                    }
                    drawPath(bolt, color = fgMain)
                    drawCircle(fgAcc, radius = r * 0.96f, center = Offset(cx, cy), style = Stroke(width = w * 0.03f))
                }

                IconEmblemShape.DIAMOND_CORE -> {
                    val diamond = Path().apply {
                        moveTo(cx, cy - r * 1.02f)
                        lineTo(cx + r * 0.95f, cy)
                        lineTo(cx, cy + r * 1.02f)
                        lineTo(cx - r * 0.95f, cy)
                        close()
                    }
                    drawPath(diamond, color = fgMain.copy(alpha = 0.25f))
                    drawPath(diamond, color = fgMain, style = stroke)
                    drawLine(fgAcc, Offset(cx - r * 0.72f, cy), Offset(cx + r * 0.72f, cy), strokeWidth = w * 0.04f)
                    drawCircle(fgAcc, radius = r * 0.2f, center = Offset(cx, cy))
                }

                IconEmblemShape.LOTUS_TECH -> {
                    for (deg in listOf(-45f, 0f, 45f)) {
                        val rad = deg * PI / 180.0
                        val px = cx + (sin(rad) * r * 0.65f).toFloat()
                        val py = cy - (cos(rad) * r * 0.35f).toFloat()
                        drawCircle(
                            color = if (deg == 0f) fgMain else fgAcc.copy(alpha = 0.8f),
                            radius = r * 0.42f,
                            center = Offset(px, py),
                            style = stroke
                        )
                    }
                    drawCircle(fgMain, radius = r * 0.22f, center = Offset(cx, cy + r * 0.22f))
                }
            }
        }
    }
}

@Composable
fun AppIconArtwork(
    icon: PremiumAppIcon,
    lightAdaptiveFrame: Boolean = false,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    AppIconArtwork(
        emblem = icon.emblem,
        bgStart = icon.bgStart,
        bgEnd = icon.bgEnd,
        foregroundPrimary = icon.foregroundPrimary,
        foregroundAccent = icon.foregroundAccent,
        lightAdaptiveFrame = lightAdaptiveFrame,
        size = size,
        modifier = modifier
    )
}
