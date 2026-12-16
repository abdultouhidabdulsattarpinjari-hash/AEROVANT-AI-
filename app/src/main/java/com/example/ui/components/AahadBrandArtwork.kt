package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// AAHAD 07 Luxury Futuristic Palette: Midnight Black, Royal Blue, Violet, Silver, Gold
val AahadMidnightBlack = Color(0xFF02040D)
val AahadDeepSpace = Color(0xFF060E24)
val AahadRoyalBlue = Color(0xFF1D4ED8)
val AahadRoyalBlueBright = Color(0xFF38BDF8)
val AahadViolet = Color(0xFF7C3AED)
val AahadVioletGlow = Color(0xFFC084FC)
val AahadSilverLight = Color(0xFFF8FAFC)
val AahadSilverMid = Color(0xFFCBD5E1)
val AahadSilverDark = Color(0xFF475569)
val AahadGoldLight = Color(0xFFFEF08A)
val AahadGoldMid = Color(0xFFF59E0B)
val AahadGoldDeep = Color(0xFFB45309)

/**
 * 60 FPS hardware-accelerated cosmic space backdrop with animated planetary horizon,
 * subtle twinkling stars, twin moons, futuristic skyline spires, and lower tech pedestal.
 */
@Composable
fun AahadCinematicBackdrop(
    shimmerPhase: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        // 1. Deep Midnight Black -> Royal Blue -> Violet Space Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.00f to AahadMidnightBlack,
                    0.30f to Color(0xFF071433),
                    0.62f to Color(0xFF0B1233),
                    0.85f to Color(0xFF121036),
                    1.00f to AahadMidnightBlack
                )
            )
        )

        // 2. Subtle Cosmic Nebula Glows (Royal Blue + Violet)
        val nebulaDrift = sin(shimmerPhase * 2f * PI.toFloat()) * w * 0.04f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AahadRoyalBlue.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(w * 0.50f + nebulaDrift, h * 0.24f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.50f + nebulaDrift, h * 0.24f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AahadViolet.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(w * 0.85f - nebulaDrift, h * 0.58f),
                radius = w * 0.55f
            ),
            radius = w * 0.55f,
            center = Offset(w * 0.85f - nebulaDrift, h * 0.58f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AahadRoyalBlueBright.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(w * 0.14f + nebulaDrift, h * 0.55f),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.14f + nebulaDrift, h * 0.55f)
        )

        // 3. Deterministic Twinkling Starfield
        for (i in 0 until 44) {
            val sx = ((i * 73 + 19) % 100) / 100f * w
            val sy = ((i * 41 + 11) % 85) / 100f * h
            val twinkle = 0.30f + 0.65f * ((sin(shimmerPhase * 2f * PI.toFloat() + i * 0.9f) + 1f) * 0.5f)
            val radius = if (i % 7 == 0) 2.2.dp.toPx() else 1.1.dp.toPx()
            val starColor = when (i % 3) {
                0 -> AahadSilverLight
                1 -> AahadRoyalBlueBright
                else -> AahadGoldLight
            }
            drawCircle(
                color = starColor.copy(alpha = twinkle * 0.75f),
                radius = radius,
                center = Offset(sx, sy)
            )
        }

        // 4. Distant Moons (Upper Left & Upper Right)
        val leftMoonCenter = Offset(w * 0.11f, h * 0.055f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AahadRoyalBlueBright.copy(alpha = 0.42f), Color(0xFF0A1633), Color.Transparent),
                center = Offset(leftMoonCenter.x + w * 0.02f, leftMoonCenter.y + w * 0.02f),
                radius = w * 0.13f
            ),
            radius = w * 0.11f,
            center = leftMoonCenter
        )
        val rightMoonCenter = Offset(w * 0.93f, h * 0.12f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AahadVioletGlow.copy(alpha = 0.32f), Color(0xFF080D20), Color.Transparent),
                center = Offset(rightMoonCenter.x - w * 0.02f, rightMoonCenter.y),
                radius = w * 0.09f
            ),
            radius = w * 0.075f,
            center = rightMoonCenter
        )

        // 5. Glowing Planetary Horizon Behind the AAHAD 07 Emblem
        val planetCenter = Offset(w * 0.50f, h * 0.255f)
        val planetRadius = w * 0.42f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF1E40AF).copy(alpha = 0.55f),
                    Color(0xFF0C1D4A).copy(alpha = 0.72f),
                    Color(0xFF04091B).copy(alpha = 0.40f),
                    Color.Transparent
                ),
                center = Offset(planetCenter.x, planetCenter.y - planetRadius * 0.25f),
                radius = planetRadius * 1.15f
            ),
            radius = planetRadius * 1.15f,
            center = planetCenter
        )
        // Bright atmospheric rim arc
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(
                    AahadRoyalBlueBright.copy(alpha = 0.65f),
                    AahadGoldLight.copy(alpha = 0.55f),
                    AahadVioletGlow.copy(alpha = 0.45f),
                    AahadRoyalBlueBright.copy(alpha = 0.65f)
                ),
                center = planetCenter
            ),
            radius = planetRadius * 0.92f,
            center = planetCenter,
            style = Stroke(width = 2.dp.toPx())
        )

        // 6. Subtle Futuristic Skyline Silhouettes on Left & Right Lower Edges
        val skylineBaseY = h
        val spireHeightsLeft = floatArrayOf(0.13f, 0.19f, 0.11f, 0.16f, 0.09f)
        spireHeightsLeft.forEachIndexed { idx, frac ->
            val bx = idx * (w * 0.036f)
            val bw = w * 0.026f
            val bh = h * frac
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(AahadRoyalBlue.copy(alpha = 0.28f), AahadMidnightBlack.copy(alpha = 0.85f))
                ),
                topLeft = Offset(bx, skylineBaseY - bh),
                size = Size(bw, bh)
            )
            drawLine(
                color = AahadRoyalBlueBright.copy(alpha = 0.30f),
                start = Offset(bx + bw * 0.5f, skylineBaseY - bh),
                end = Offset(bx + bw * 0.5f, skylineBaseY - bh * 0.35f),
                strokeWidth = 1.dp.toPx()
            )
        }
        val spireHeightsRight = floatArrayOf(0.09f, 0.15f, 0.12f, 0.20f, 0.14f)
        spireHeightsRight.forEachIndexed { idx, frac ->
            val bx = w - (idx + 1) * (w * 0.036f)
            val bw = w * 0.026f
            val bh = h * frac
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(AahadViolet.copy(alpha = 0.28f), AahadMidnightBlack.copy(alpha = 0.85f))
                ),
                topLeft = Offset(bx, skylineBaseY - bh),
                size = Size(bw, bh)
            )
            drawLine(
                color = AahadVioletGlow.copy(alpha = 0.30f),
                start = Offset(bx + bw * 0.5f, skylineBaseY - bh),
                end = Offset(bx + bw * 0.5f, skylineBaseY - bh * 0.35f),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 7. Futuristic Holographic Pedestal Rings at Bottom
        val pedestalY = h * 0.965f
        val ringPulse = 0.72f + 0.28f * sin(shimmerPhase * 2f * PI.toFloat())
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(
                    AahadRoyalBlueBright.copy(alpha = 0.36f * ringPulse),
                    AahadViolet.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, pedestalY),
                radius = w * 0.44f
            ),
            topLeft = Offset(w * 0.08f, pedestalY - 26.dp.toPx()),
            size = Size(w * 0.84f, 52.dp.toPx())
        )
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(AahadGoldDeep, AahadRoyalBlueBright, AahadGoldLight, AahadRoyalBlueBright, AahadGoldDeep)
            ),
            topLeft = Offset(w * 0.20f, pedestalY - 12.dp.toPx()),
            size = Size(w * 0.60f, 24.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawOval(
            color = AahadRoyalBlueBright.copy(alpha = 0.55f * ringPulse),
            topLeft = Offset(w * 0.30f, pedestalY - 7.dp.toPx()),
            size = Size(w * 0.40f, 14.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
    }
}

/**
 * Original 3D-styled AAHAD 07 Metallic Crowned Emblem:
 * - Sculpted metallic Silver & Royal Blue beveled "A"
 * - Golden Crown with sapphire & diamond accents
 * - Dynamic Golden Orbital Ring with animated specular star flare
 */
@Composable
fun Aahad3DCrownedLogo(
    shimmerPhase: Float,
    logoSize: Dp = 128.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(logoSize)) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // 1. Soft Ambient Crown & Core Halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AahadRoyalBlueBright.copy(alpha = 0.34f),
                    AahadGoldMid.copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(cx, h * 0.54f),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, h * 0.54f)
        )

        // 2. Back Half of Golden Orbital Ring (behind the "A")
        rotate(degrees = -18f, pivot = Offset(cx, h * 0.58f)) {
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(AahadGoldDeep, AahadGoldMid, AahadGoldLight)
                ),
                startAngle = 185f,
                sweepAngle = 170f,
                useCenter = false,
                topLeft = Offset(w * 0.06f, h * 0.46f),
                size = Size(w * 0.88f, h * 0.25f),
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 3. Luxury Golden Crown Seated Above the Apex
        val crownBaseY = h * 0.26f
        val crownTopY = h * 0.07f
        val crownPath = Path().apply {
            moveTo(cx - w * 0.19f, crownBaseY)
            lineTo(cx - w * 0.24f, crownTopY + h * 0.05f)
            lineTo(cx - w * 0.11f, crownTopY + h * 0.11f)
            lineTo(cx, crownTopY)
            lineTo(cx + w * 0.11f, crownTopY + h * 0.11f)
            lineTo(cx + w * 0.24f, crownTopY + h * 0.05f)
            lineTo(cx + w * 0.19f, crownBaseY)
            close()
        }
        drawPath(
            path = crownPath,
            brush = Brush.linearGradient(
                colors = listOf(AahadGoldDeep, AahadGoldMid, AahadGoldLight, AahadGoldMid, AahadGoldDeep),
                start = Offset(cx - w * 0.24f, crownTopY),
                end = Offset(cx + w * 0.24f, crownBaseY)
            )
        )
        drawPath(
            path = crownPath,
            color = AahadGoldLight.copy(alpha = 0.85f),
            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
        )
        // Crown rim band & royal sapphire jewel
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(AahadGoldDeep, AahadGoldLight, AahadGoldDeep)),
            topLeft = Offset(cx - w * 0.20f, crownBaseY - h * 0.035f),
            size = Size(w * 0.40f, h * 0.045f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Crown tip pearls
        val tipPoints = listOf(
            Offset(cx - w * 0.24f, crownTopY + h * 0.045f),
            Offset(cx, crownTopY - h * 0.005f),
            Offset(cx + w * 0.24f, crownTopY + h * 0.045f)
        )
        tipPoints.forEach { pt ->
            drawCircle(color = AahadGoldLight, radius = 2.6.dp.toPx(), center = pt)
        }
        // Center sapphire gem in crown
        drawCircle(color = AahadRoyalBlueBright, radius = 3.2.dp.toPx(), center = Offset(cx, crownBaseY - h * 0.07f))
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 1.1.dp.toPx(), center = Offset(cx - 1.dp.toPx(), crownBaseY - h * 0.08f))

        // 4. Sculpted 3D Metallic Silver & Royal Blue "A" Monogram
        val apexY = h * 0.29f
        val baseY = h * 0.86f

        // Left Silver Beveled Pillar
        val leftPillar = Path().apply {
            moveTo(cx, apexY)
            lineTo(cx - w * 0.34f, baseY)
            lineTo(cx - w * 0.16f, baseY)
            lineTo(cx, apexY + h * 0.17f)
            close()
        }
        drawPath(
            path = leftPillar,
            brush = Brush.linearGradient(
                colors = listOf(AahadSilverLight, AahadSilverMid, AahadSilverDark, AahadSilverLight),
                start = Offset(cx - w * 0.34f, apexY),
                end = Offset(cx, baseY)
            )
        )

        // Right Silver & Metallic Facet Pillar
        val rightPillar = Path().apply {
            moveTo(cx, apexY)
            lineTo(cx + w * 0.34f, baseY)
            lineTo(cx + w * 0.16f, baseY)
            lineTo(cx, apexY + h * 0.17f)
            close()
        }
        drawPath(
            path = rightPillar,
            brush = Brush.linearGradient(
                colors = listOf(AahadSilverDark, AahadSilverLight, AahadSilverMid, AahadSilverDark),
                start = Offset(cx, apexY),
                end = Offset(cx + w * 0.34f, baseY)
            )
        )

        // Inner Royal-Blue Illuminated Core Facets
        val innerBlueCore = Path().apply {
            moveTo(cx, apexY + h * 0.22f)
            lineTo(cx - w * 0.11f, baseY - h * 0.12f)
            lineTo(cx, baseY - h * 0.23f)
            lineTo(cx + w * 0.11f, baseY - h * 0.12f)
            close()
        }
        drawPath(
            path = innerBlueCore,
            brush = Brush.verticalGradient(
                colors = listOf(AahadRoyalBlueBright, AahadRoyalBlue, AahadViolet)
            )
        )

        // Crisp Metallic Rim Highlight on the "A"
        val outerOutline = Path().apply {
            moveTo(cx, apexY)
            lineTo(cx - w * 0.34f, baseY)
            lineTo(cx - w * 0.16f, baseY)
            lineTo(cx, apexY + h * 0.17f)
            lineTo(cx + w * 0.16f, baseY)
            lineTo(cx + w * 0.34f, baseY)
            close()
        }
        drawPath(
            path = outerOutline,
            brush = Brush.linearGradient(
                colors = listOf(AahadSilverLight, AahadRoyalBlueBright.copy(alpha = 0.7f), AahadGoldLight)
            ),
            style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Miter)
        )

        // 5. Front Half of Golden Orbital Ribbon Sweeping Across the "A"
        rotate(degrees = -18f, pivot = Offset(cx, h * 0.58f)) {
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(AahadGoldDeep, AahadGoldLight, AahadGoldMid, AahadGoldLight)
                ),
                startAngle = -5f,
                sweepAngle = 190f,
                useCenter = false,
                topLeft = Offset(w * 0.05f, h * 0.45f),
                size = Size(w * 0.90f, h * 0.27f),
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 6. Animated Specular Star Flare Riding the Rim
        val flareAngle = shimmerPhase * 2f * PI.toFloat()
        val flareX = cx + cos(flareAngle) * w * 0.29f
        val flareY = h * 0.55f + sin(flareAngle) * h * 0.11f
        val flareIntensity = 0.55f + 0.45f * sin(flareAngle * 2f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = flareIntensity), AahadGoldLight.copy(alpha = 0.45f * flareIntensity), Color.Transparent),
                center = Offset(flareX, flareY),
                radius = 12.dp.toPx()
            ),
            radius = 12.dp.toPx(),
            center = Offset(flareX, flareY)
        )
        drawLine(
            color = Color.White.copy(alpha = 0.9f * flareIntensity),
            start = Offset(flareX - 8.dp.toPx(), flareY),
            end = Offset(flareX + 8.dp.toPx(), flareY),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.9f * flareIntensity),
            start = Offset(flareX, flareY - 8.dp.toPx()),
            end = Offset(flareX, flareY + 8.dp.toPx()),
            strokeWidth = 1.3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
