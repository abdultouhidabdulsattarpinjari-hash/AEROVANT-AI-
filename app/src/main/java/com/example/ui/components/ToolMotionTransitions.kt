package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantViolet
import kotlinx.coroutines.delay

enum class ToolSharedElementPart {
    CONTAINER,
    TITLE,
    CATEGORY_BADGE,
    CREDIT_PILL
}

data class ToolSharedElementKey(
    val toolId: String,
    val part: ToolSharedElementPart
)

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
object ToolMotionSpecs {
    const val BOUND_SPRING_DAMPING = 0.82f
    const val BOUND_SPRING_STIFFNESS = 380f
    const val OPEN_AURA_DURATION_MS = 560
    const val OPEN_STAGGER_STEP_MS = 42L

    val BoundsSpring = BoundsTransform { _, _ ->
        spring(
            dampingRatio = BOUND_SPRING_DAMPING,
            stiffness = BOUND_SPRING_STIFFNESS
        )
    }

    val GridPlacementSpring = spring<IntOffset>(
        dampingRatio = 0.82f,
        stiffness = 420f
    )

    val GridFadeSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 460f
    )

    val PressScaleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * Distinct directional transition for opening vs closing an AI Tool or Lab workspace.
     * Opening zooms smoothly forward from a card anchor with slight upward lift;
     * closing folds back cleanly while revealing the underlying catalog screen.
     */
    fun toolOpenTransition(isOpening: Boolean): ContentTransform {
        return if (isOpening) {
            (fadeIn(tween(durationMillis = 240, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.88f,
                    transformOrigin = TransformOrigin(0.5f, 0.35f),
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 340f
                    )
                ) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 360f
                    )
                ) { fullHeight -> fullHeight / 14 }
            ) togetherWith (
                fadeOut(tween(durationMillis = 190, easing = FastOutSlowInEasing)) +
                    scaleOut(
                        targetScale = 0.93f,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    )
            )
        } else {
            (fadeIn(tween(durationMillis = 210, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(
                        dampingRatio = 0.86f,
                        stiffness = 400f
                    )
                )
            ) togetherWith (
                fadeOut(tween(durationMillis = 175, easing = FastOutSlowInEasing)) +
                    scaleOut(
                        targetScale = 0.89f,
                        transformOrigin = TransformOrigin(0.5f, 0.35f),
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) +
                    slideOutVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) { fullHeight -> fullHeight / 16 }
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedToolBounds(
    key: ToolSharedElementKey
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    if (sharedScope == null || animScope == null) return this
    return with(sharedScope) {
        this@sharedToolBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animScope,
            boundsTransform = ToolMotionSpecs.BoundsSpring
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedToolTitle(
    key: ToolSharedElementKey
): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val animScope = LocalAnimatedVisibilityScope.current
    if (sharedScope == null || animScope == null) return this
    return with(sharedScope) {
        this@sharedToolTitle.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animScope,
            boundsTransform = ToolMotionSpecs.BoundsSpring,
            resizeMode = SharedTransitionScope.ResizeMode.ScaleToBounds()
        )
    }
}

@Composable
fun Modifier.springPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.955f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = ToolMotionSpecs.PressScaleSpring,
        label = "spring_press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Staggered spring entrance reveal for sections inside an opened AI Tool screen.
 * Runs purely on the GPU graphicsLayer (never blocks pointer events or layout).
 */
@Composable
fun Modifier.toolOpenReveal(
    triggerKey: String,
    step: Int
): Modifier {
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        val delayMs = (step.coerceAtLeast(0) * ToolMotionSpecs.OPEN_STAGGER_STEP_MS)
            .coerceAtMost(240L)
        if (delayMs > 0L) {
            delay(delayMs)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 350f
            )
        )
    }
    val value = progress.value
    return this.graphicsLayer {
        alpha = value.coerceIn(0f, 1f)
        translationY = (1f - value) * 28f
        val s = 0.965f + (0.035f * value)
        scaleX = s
        scaleY = s
    }
}

/**
 * Non-blocking luminous launch aura + scanline sheen played across the top bar
 * whenever a tool opens. Draws a radial energy bloom, sweeping light highlight,
 * and glowing accent hairline that settles cleanly without delaying user input.
 */
@Composable
fun ToolOpenLaunchAura(
    toolKey: String,
    accentColor: Color = AerovantCyan,
    secondaryColor: Color = AerovantViolet,
    modifier: Modifier = Modifier
) {
    val progress = remember(toolKey) { Animatable(0f) }
    LaunchedEffect(toolKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = ToolMotionSpecs.OPEN_AURA_DURATION_MS,
                easing = FastOutSlowInEasing
            )
        )
    }

    val p = progress.value
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Expanding radial aura bloom from the tool title anchor (fades out gracefully)
        val bloomAlpha = ((1f - p) * 0.34f).coerceIn(0f, 0.34f)
        if (bloomAlpha > 0.005f) {
            val radius = (w * (0.28f + p * 0.92f)).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = bloomAlpha),
                        secondaryColor.copy(alpha = bloomAlpha * 0.55f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.45f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(w * 0.18f, h * 0.45f)
            )
        }

        // 2. Luminous horizontal scanline sheen sweeping left -> right
        val sweepAlpha = (kotlin.math.sin(p * Math.PI).toFloat() * 0.24f).coerceIn(0f, 0.24f)
        if (sweepAlpha > 0.005f) {
            val bandWidth = w * 0.42f
            val startX = -bandWidth + (w + bandWidth * 2f) * p
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accentColor.copy(alpha = sweepAlpha),
                        secondaryColor.copy(alpha = sweepAlpha * 0.8f),
                        Color.Transparent
                    ),
                    startX = startX,
                    endX = startX + bandWidth
                ),
                topLeft = Offset.Zero,
                size = Size(w, h)
            )
        }

        // 3. Bottom glowing accent pulse hairline (bright on open, settles to subtle hairline)
        val lineAlpha = (0.18f + (1f - p) * 0.68f).coerceIn(0.18f, 0.86f)
        val lineHeightPx = (1.2f + (1f - p) * 1.4f) * density
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    accentColor.copy(alpha = lineAlpha),
                    secondaryColor.copy(alpha = lineAlpha),
                    Color.Transparent
                )
            ),
            topLeft = Offset(0f, h - lineHeightPx),
            size = Size(w, lineHeightPx)
        )
    }
}

/**
 * Holds reactive 3D tilt + spotlight pointer coordinates for an interactive directory card.
 */
class DirectoryCardTiltState {
    var isHovered by mutableStateOf(false)
        internal set
    var isPointerDown by mutableStateOf(false)
        internal set
    var normalizedX by mutableFloatStateOf(0f)
        internal set
    var normalizedY by mutableFloatStateOf(0f)
        internal set
}

@Composable
fun rememberDirectoryCardTiltState(): DirectoryCardTiltState =
    remember { DirectoryCardTiltState() }

/**
 * Smooth staggered entrance animation for cards in the 88 AI Tools directory grid.
 * Animates alpha, subtle vertical lift, scale, and gentle perspective settle purely on the GPU.
 */
@Composable
fun Modifier.directoryCardEntrance(
    itemKey: String,
    rowIndex: Int,
    columnIndex: Int
): Modifier {
    val progress = remember(itemKey) { Animatable(0f) }
    LaunchedEffect(itemKey) {
        val staggerMs = ((columnIndex.coerceAtLeast(0) * 45L) + ((rowIndex.coerceAtLeast(0) % 5) * 32L))
            .coerceAtMost(210L)
        if (staggerMs > 0L) {
            delay(staggerMs)
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.80f,
                stiffness = 340f
            )
        )
    }

    val p = progress.value
    return this.graphicsLayer {
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 28f
        val s = 0.93f + (0.07f * p)
        scaleX = s
        scaleY = s
        rotationX = (1f - p) * 5.5f
        cameraDistance = 14f * density
    }
}

/**
 * Interactive 3D hover and touch tilt effect with a subtle pointer-following specular sheen.
 * Observes pointer events on `PointerEventPass.Initial` without consuming them so parent
 * scrolling and `Modifier.clickable` ripple/launch actions always stay 100% responsive.
 */
@Composable
fun Modifier.interactiveCardHoverTilt(
    tiltState: DirectoryCardTiltState,
    accentColor: Color,
    maxTiltDegrees: Float = 7.5f,
    cornerRadiusDp: Float = 16f
): Modifier {
    var cardSize by remember { mutableStateOf(IntSize.Zero) }

    val targetRotX = when {
        tiltState.isHovered -> -tiltState.normalizedY * maxTiltDegrees
        tiltState.isPointerDown -> -tiltState.normalizedY * (maxTiltDegrees * 0.72f)
        else -> 0f
    }
    val targetRotY = when {
        tiltState.isHovered -> tiltState.normalizedX * maxTiltDegrees
        tiltState.isPointerDown -> tiltState.normalizedX * (maxTiltDegrees * 0.72f)
        else -> 0f
    }
    val targetScale = when {
        tiltState.isPointerDown -> 0.968f
        tiltState.isHovered -> 1.024f
        else -> 1f
    }
    val targetSheenAlpha = when {
        tiltState.isHovered -> 0.20f
        tiltState.isPointerDown -> 0.14f
        else -> 0f
    }

    val animRotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f),
        label = "card_tilt_x"
    )
    val animRotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f),
        label = "card_tilt_y"
    )
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
        label = "card_tilt_scale"
    )
    val animSheenAlpha by animateFloatAsState(
        targetValue = targetSheenAlpha,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "card_tilt_sheen"
    )

    return this
        .onSizeChanged { cardSize = it }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull()
                    if (change != null && cardSize.width > 0 && cardSize.height > 0) {
                        val nx = ((change.position.x / cardSize.width) * 2f - 1f).coerceIn(-1f, 1f)
                        val ny = ((change.position.y / cardSize.height) * 2f - 1f).coerceIn(-1f, 1f)
                        when (event.type) {
                            PointerEventType.Enter -> {
                                tiltState.isHovered = true
                                tiltState.normalizedX = nx
                                tiltState.normalizedY = ny
                            }
                            PointerEventType.Move -> {
                                if (tiltState.isHovered || tiltState.isPointerDown) {
                                    tiltState.normalizedX = nx
                                    tiltState.normalizedY = ny
                                }
                            }
                            PointerEventType.Exit -> {
                                tiltState.isHovered = false
                                if (!tiltState.isPointerDown) {
                                    tiltState.normalizedX = 0f
                                    tiltState.normalizedY = 0f
                                }
                            }
                            PointerEventType.Press -> {
                                tiltState.isPointerDown = true
                                tiltState.normalizedX = nx
                                tiltState.normalizedY = ny
                            }
                            PointerEventType.Release -> {
                                tiltState.isPointerDown = false
                                if (!tiltState.isHovered) {
                                    tiltState.normalizedX = 0f
                                    tiltState.normalizedY = 0f
                                }
                            }
                        }
                    }
                }
            }
        }
        .graphicsLayer {
            rotationX = animRotX
            rotationY = animRotY
            scaleX = animScale
            scaleY = animScale
            cameraDistance = 14f * density
        }
        .drawWithContent {
            drawContent()
            if (animSheenAlpha > 0.005f && size.width > 0f && size.height > 0f) {
                val cx = ((tiltState.normalizedX + 1f) * 0.5f) * size.width
                val cy = ((tiltState.normalizedY + 1f) * 0.5f) * size.height
                val radius = (maxOf(size.width, size.height) * 0.82f).coerceAtLeast(1f)
                val cornerPx = cornerRadiusDp.dp.toPx()
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = animSheenAlpha * 0.72f),
                            accentColor.copy(alpha = animSheenAlpha * 0.58f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = radius
                    ),
                    cornerRadius = CornerRadius(cornerPx, cornerPx)
                )
            }
        }
}

/**
 * Smooth directional odometer/rolling-number animation for category count badges
 * and metric counters. Uses tabular numerals (`tnum`) and clipped vertical digit slots
 * so digits never jitter horizontally while scrolling up or down.
 */
@Composable
fun AnimatedRollingNumberText(
    value: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    minDigits: Int = 1,
    animateOnMount: Boolean = true,
    stepDelayMs: Long = 38L,
    maxSteps: Int = 13,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current
) {
    AnimatedRollingNumberText(
        value = value.toLong(),
        modifier = modifier,
        prefix = prefix,
        suffix = suffix,
        minDigits = minDigits,
        animateOnMount = animateOnMount,
        stepDelayMs = stepDelayMs,
        maxSteps = maxSteps,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        style = style
    )
}

@Composable
fun AnimatedRollingNumberText(
    value: Long,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = "",
    minDigits: Int = 1,
    animateOnMount: Boolean = true,
    stepDelayMs: Long = 38L,
    maxSteps: Int = 13,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current
) {
    var hasInitialized by remember { mutableStateOf(false) }
    var displayValue by remember { mutableLongStateOf(if (animateOnMount) 0L else value) }
    var isIncreasing by remember { mutableStateOf(true) }

    LaunchedEffect(value) {
        val startValue = if (!hasInitialized && animateOnMount) 0L else displayValue
        hasInitialized = true
        if (startValue == value) {
            displayValue = value
            return@LaunchedEffect
        }

        isIncreasing = value >= startValue
        val diff = kotlin.math.abs(value - startValue)
        if (diff <= 1L) {
            displayValue = value
            return@LaunchedEffect
        }

        val steps = diff.toInt().coerceIn(2, maxSteps.coerceAtLeast(2))
        for (step in 1..steps) {
            val t = step.toFloat() / steps.toFloat()
            val eased = 1f - (1f - t) * (1f - t) * (1f - t)
            val nextVal = if (step == steps) {
                value
            } else {
                kotlin.math.round(startValue + (value - startValue) * eased).toLong()
            }
            if (nextVal != displayValue || step == steps) {
                displayValue = nextVal
            }
            if (step < steps) {
                val dynamicDelay = (stepDelayMs * (0.68f + 0.72f * t)).toLong().coerceAtLeast(18L)
                delay(dynamicDelay)
            }
        }
    }

    val mergedStyle = style.copy(
        color = if (color != Color.Unspecified) color else style.color,
        fontSize = if (fontSize != TextUnit.Unspecified) fontSize else style.fontSize,
        fontWeight = fontWeight ?: style.fontWeight,
        letterSpacing = if (letterSpacing != TextUnit.Unspecified) letterSpacing else style.letterSpacing,
        fontFeatureSettings = "tnum"
    )
    val absStr = kotlin.math.abs(displayValue).toString().let {
        if (minDigits > 1) it.padStart(minDigits, '0') else it
    }
    val formattedNumber = if (displayValue < 0L) "-$absStr" else absStr
    val semanticFullText = "$prefix$value$suffix"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start,
        modifier = modifier.clearAndSetSemantics {
            text = AnnotatedString(semanticFullText)
            contentDescription = semanticFullText
        }
    ) {
        if (prefix.isNotEmpty()) {
            Text(
                text = prefix,
                style = mergedStyle,
                maxLines = 1,
                softWrap = false
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clipToBounds()
        ) {
            formattedNumber.forEachIndexed { idx, ch ->
                val placeKey = formattedNumber.length - 1 - idx
                key(placeKey) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val enterOffset: (Int) -> Int = { fullHeight ->
                                if (isIncreasing) (fullHeight * 0.65f).toInt() else -(fullHeight * 0.65f).toInt()
                            }
                            val exitOffset: (Int) -> Int = { fullHeight ->
                                if (isIncreasing) -(fullHeight * 0.65f).toInt() else (fullHeight * 0.65f).toInt()
                            }
                            (slideInVertically(
                                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                initialOffsetY = enterOffset
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                            )) togetherWith (slideOutVertically(
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                targetOffsetY = exitOffset
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                            )) using SizeTransform(clip = true)
                        },
                        label = "rolling_digit_$placeKey"
                    ) { digit ->
                        Text(
                            text = digit.toString(),
                            style = mergedStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (suffix.isNotEmpty()) {
            Text(
                text = suffix,
                style = mergedStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

private sealed interface MetricSegment {
    data class Literal(val text: String) : MetricSegment
    data class Numeric(val number: Long) : MetricSegment
}

private val METRIC_DIGITS_REGEX = Regex("\\d+")

/**
 * Automatically animates every integer segment inside formatted metric strings
 * (such as "₹1,250", "8/10", "15 Pending", or "3 / 2") with rolling digit animations
 * while preserving static currency symbols and labels.
 */
@Composable
fun AnimatedRollingMetricText(
    text: String,
    modifier: Modifier = Modifier,
    animateOnMount: Boolean = true,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis
) {
    val mergedStyle = style.copy(
        color = if (color != Color.Unspecified) color else style.color,
        fontSize = if (fontSize != TextUnit.Unspecified) fontSize else style.fontSize,
        fontWeight = fontWeight ?: style.fontWeight,
        letterSpacing = if (letterSpacing != TextUnit.Unspecified) letterSpacing else style.letterSpacing,
        fontFeatureSettings = "tnum"
    )

    val segments = remember(text) {
        val out = mutableListOf<MetricSegment>()
        var cursor = 0
        METRIC_DIGITS_REGEX.findAll(text).forEach { match ->
            if (match.range.first > cursor) {
                out.add(MetricSegment.Literal(text.substring(cursor, match.range.first)))
            }
            val parsed = match.value.toLongOrNull()
            if (parsed != null) {
                out.add(MetricSegment.Numeric(parsed))
            } else {
                out.add(MetricSegment.Literal(match.value))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            out.add(MetricSegment.Literal(text.substring(cursor)))
        }
        out
    }

    if (segments.none { it is MetricSegment.Numeric }) {
        Text(
            text = text,
            style = mergedStyle,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
        return
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clearAndSetSemantics {
            this.text = AnnotatedString(text)
            contentDescription = text
        }
    ) {
        segments.forEachIndexed { idx, segment ->
            key(idx) {
                when (segment) {
                    is MetricSegment.Literal -> {
                        Text(
                            text = segment.text,
                            style = mergedStyle,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    is MetricSegment.Numeric -> {
                        AnimatedRollingNumberText(
                            value = segment.number,
                            animateOnMount = animateOnMount,
                            style = mergedStyle
                        )
                    }
                }
            }
        }
    }
}

/**
 * Subtle animated live pulse dot with an expanding radial halo ring for real-time
 * pending and active order status indicators. Drawn cleanly on Canvas with zero layout shift.
 */
@Composable
fun LiveStatusPulseDot(
    color: Color,
    isLive: Boolean = true,
    dotSize: Dp = 7.dp,
    pulseScale: Float = 2.25f,
    durationMs: Int = 1600,
    modifier: Modifier = Modifier
) {
    val haloProgress: Float
    val coreScale: Float
    if (isLive) {
        val transition = rememberInfiniteTransition(label = "live_status_pulse")
        val animatedHalo by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "pulse_halo"
        )
        val animatedCore by transition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs / 2, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_core"
        )
        haloProgress = animatedHalo
        coreScale = animatedCore
    } else {
        haloProgress = 0f
        coreScale = 1f
    }

    val containerSize = dotSize * pulseScale
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(containerSize)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = (dotSize.toPx() * 0.5f).coerceAtLeast(1f)
            if (isLive) {
                val haloAlpha = ((1f - haloProgress) * 0.52f).coerceIn(0f, 0.52f)
                val haloRadius = baseRadius * (1f + (pulseScale - 1f) * haloProgress)
                if (haloAlpha > 0.01f) {
                    drawCircle(
                        color = color.copy(alpha = haloAlpha),
                        radius = haloRadius,
                        center = center
                    )
                }
            }
            drawCircle(
                color = color,
                radius = baseRadius * coreScale,
                center = center
            )
        }
    }
}




