package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AahadSplashContent
import com.example.model.AppStartupPhase
import com.example.model.AppStartupState
import com.example.model.SplashShowcaseIconType
import com.example.model.SplashShowcaseTool
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * AAHAD 07 Luxury Futuristic Loading & Splash Screen.
 *
 * Driven by real asynchronous initialization state ([AppStartupState]) — zero fake timers.
 * Displays a Retry panel if initialization fails and transitions smoothly once READY.
 */
@Composable
fun LoadingSplashScreen(
    startupState: AppStartupState = AppStartupState(),
    onRetry: () -> Unit = {},
    onLoadingFinished: () -> Unit
) {
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    var revealCompleted by remember { mutableStateOf(false) }
    var finishNotified by remember { mutableStateOf(false) }

    // Smooth 60 FPS shared infinite phase driving stars, specular highlights, floating icons, and bar gleam
    val infiniteTransition = rememberInfiniteTransition(label = "aahad_splash_motion")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )
    val floatPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "float_phase"
    )

    // Real-time progress smoothly interpolated from AppStartupState.progress
    val animatedProgress by animateFloatAsState(
        targetValue = startupState.progress.coerceIn(0.06f, 1f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "startup_progress"
    )

    // Entrance spring reveal (no fake delay loops)
    LaunchedEffect(Unit) {
        val scaleJob = launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        val alphaJob = launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing))
        }
        val bodyJob = launch {
            contentAlpha.animateTo(1f, animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing))
        }
        scaleJob.join()
        alphaJob.join()
        bodyJob.join()
        revealCompleted = true
    }

    // Complete smoothly as soon as BOTH real startup is READY and entrance reveal has landed
    LaunchedEffect(startupState.phase, revealCompleted) {
        if (startupState.phase == AppStartupPhase.READY && revealCompleted && !finishNotified) {
            finishNotified = true
            exitAlpha.animateTo(0f, animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing))
            onLoadingFinished()
        }
    }

    val launchDateDisplay = remember(startupState.availability.officialLaunchDate) {
        startupState.availability.officialLaunchDate
            .ifBlank { AahadSplashContent.DEFAULT_LAUNCH_DATE }
            .uppercase()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AahadMidnightBlack)
            .graphicsLayer { alpha = exitAlpha.value }
            .testTag("aahad_splash_screen")
    ) {
        // 1. Animated Cosmic Space Backdrop
        AahadCinematicBackdrop(shimmerPhase = shimmerPhase)

        // 2. Safe-Area Portrait Responsive Content Container
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isCompactHeight = maxHeight < 700.dp
            val isVeryNarrow = maxWidth < 330.dp
            val logoSize = if (isCompactHeight) 104.dp else 124.dp
            val columns = if (isVeryNarrow) 3 else 5

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 8.dp else 14.dp)
                    .widthIn(max = 560.dp)
                    .align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand Emblem (3D Crowned Silver/Blue/Gold "A")
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                        .semantics { contentDescription = "AAHAD 07 Brand Emblem" },
                    contentAlignment = Alignment.Center
                ) {
                    Aahad3DCrownedLogo(
                        shimmerPhase = shimmerPhase,
                        logoSize = logoSize
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 2.dp else 4.dp))

                // Metallic Wordmark: AAHAD 07
                AahadWordmark(
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = 0.94f + 0.06f * logoScale.value
                        scaleY = 0.94f + 0.06f * logoScale.value
                    },
                    compact = isCompactHeight
                )

                Spacer(modifier = Modifier.height(4.dp))

                // Tagline flanked by golden accent lines
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .graphicsLayer { alpha = contentAlpha.value },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, AahadGoldMid, AahadGoldLight)
                                )
                            )
                    )
                    Text(
                        text = AahadSplashContent.TAGLINE,
                        color = AahadSilverLight,
                        fontSize = if (isCompactHeight) 13.sp else 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.6.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AahadGoldLight, AahadGoldMid, Color.Transparent)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                // COMING SOON Golden Hexagonal Plaque
                ComingSoonPlaque(
                    modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 10.dp))

                // OFFICIAL LAUNCH DATE — 2 DECEMBER 2027 Royal-Blue & Gold Plaque
                LaunchDatePlaque(
                    launchDateText = launchDateDisplay,
                    compact = isCompactHeight,
                    modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 14.dp))

                // Subtitle + Honest Planned Features Indicator
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, AahadRoyalBlueBright)
                                    )
                                )
                        )
                        Text(
                            text = AahadSplashContent.SHOWCASE_SUBTITLE,
                            color = AahadSilverLight,
                            fontSize = if (isCompactHeight) 14.sp else 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 0.4.sp,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(AahadRoyalBlueBright, Color.Transparent)
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        color = AahadRoyalBlue.copy(alpha = 0.24f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.8.dp, AahadRoyalBlueBright.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = AahadSplashContent.PLANNED_FEATURES_NOTE.uppercase(),
                            color = AahadRoyalBlueBright,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (isCompactHeight) 8.dp else 12.dp))

                // 15 Animated Planned Tool Showcase Tiles (5x3 on standard portrait, 3x5 on ultra-narrow)
                SplashToolsShowcaseGrid(
                    tools = AahadSplashContent.showcaseTools,
                    columns = columns,
                    floatPhase = floatPhase,
                    contentAlpha = contentAlpha.value,
                    compact = isCompactHeight
                )

                Spacer(modifier = Modifier.height(if (isCompactHeight) 14.dp else 18.dp))

                // Real Progress Bar OR Retry Error Panel
                AnimatedContent(
                    targetState = startupState.phase == AppStartupPhase.FAILED,
                    transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
                    label = "splash_bottom_state",
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = contentAlpha.value }
                ) { isFailed ->
                    if (isFailed) {
                        SplashRetryCard(
                            errorMessage = startupState.errorMessage
                                ?: "Unable to finish loading app configuration. Please try again.",
                            onRetry = onRetry
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AahadGlowingProgressBar(
                                progress = animatedProgress,
                                shimmerPhase = shimmerPhase,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("splash_progress_bar")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = startupState.statusText,
                                color = AahadSilverLight.copy(alpha = 0.94f),
                                fontSize = if (isCompactHeight) 12.sp else 13.sp,
                                fontWeight = FontWeight.Medium,
                                fontStyle = FontStyle.Italic,
                                letterSpacing = 0.4.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun AahadWordmark(
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val fontSize = if (compact) 34.sp else 40.sp
    val silverBrush = Brush.verticalGradient(
        colors = listOf(AahadSilverLight, AahadSilverMid, AahadSilverLight, AahadSilverDark)
    )
    val goldBrush = Brush.verticalGradient(
        colors = listOf(AahadGoldLight, AahadGoldMid, AahadGoldLight, AahadGoldDeep)
    )
    val wordmark = buildAnnotatedString {
        withStyle(
            SpanStyle(
                brush = silverBrush,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.4.sp
            )
        ) {
            append("AAHAD ")
        }
        withStyle(
            SpanStyle(
                brush = goldBrush,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.6.sp
            )
        ) {
            append("07")
        }
    }

    Text(
        text = wordmark,
        style = TextStyle(fontSize = fontSize, lineHeight = fontSize * 1.05f),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun ComingSoonPlaque(modifier: Modifier = Modifier) {
    val shape = CutCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF060B1A),
                        Color(0xFF101935),
                        Color(0xFF060B1A)
                    )
                )
            )
            .border(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(AahadGoldDeep, AahadGoldLight, AahadGoldMid, AahadGoldLight, AahadGoldDeep)
                ),
                shape = shape
            )
            .padding(horizontal = 28.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = AahadSplashContent.COMING_SOON_BADGE,
            style = TextStyle(
                brush = Brush.verticalGradient(listOf(AahadGoldLight, AahadGoldMid)),
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.2.sp
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun LaunchDatePlaque(
    launchDateText: String,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = CutCornerShape(14.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xCC06112B),
                        Color(0xE60C1E4B),
                        Color(0xCC06112B)
                    )
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(AahadRoyalBlue, AahadRoyalBlueBright, AahadGoldLight, AahadRoyalBlueBright, AahadRoyalBlue)
                ),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = if (compact) 7.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 36.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(AahadGoldMid.copy(alpha = 0.16f))
                .border(1.dp, AahadGoldLight.copy(alpha = 0.65f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = "Official Launch Date Calendar",
                tint = AahadGoldLight,
                modifier = Modifier.size(if (compact) 20.dp else 22.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = AahadSplashContent.LAUNCH_DATE_LABEL,
                color = AahadSilverLight,
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.4.sp,
                maxLines = 1
            )
            Text(
                text = launchDateText,
                style = TextStyle(
                    brush = Brush.horizontalGradient(
                        listOf(AahadGoldLight, AahadGoldMid, AahadGoldLight)
                    ),
                    fontSize = if (compact) 17.sp else 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SplashToolsShowcaseGrid(
    tools: List<SplashShowcaseTool>,
    columns: Int,
    floatPhase: Float,
    contentAlpha: Float,
    compact: Boolean
) {
    val rows = remember(tools, columns) { tools.chunked(columns) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = contentAlpha },
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
    ) {
        rows.forEachIndexed { rowIdx, rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEachIndexed { colIdx, tool ->
                    val globalIndex = rowIdx * columns + colIdx
                    val bobOffsetPx = sin(floatPhase + globalIndex * 0.55f) * 3.2f
                    SplashToolTile(
                        tool = tool,
                        bobOffsetPx = bobOffsetPx,
                        compact = compact,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SplashToolTile(
    tool: SplashShowcaseTool,
    bobOffsetPx: Float,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val accentColor = Color(tool.accentHex)
    val tileShape = CutCornerShape(10.dp)

    Column(
        modifier = modifier
            .graphicsLayer { translationY = bobOffsetPx }
            .clip(tileShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD90A1636),
                        Color(0xE6060C20)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.85f),
                        AahadVioletGlow.copy(alpha = 0.45f),
                        AahadRoyalBlueBright.copy(alpha = 0.70f)
                    )
                ),
                shape = tileShape
            )
            .padding(horizontal = 4.dp, vertical = if (compact) 6.dp else 8.dp)
            .heightIn(min = if (compact) 66.dp else 76.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 28.dp else 32.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.34f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = iconForShowcaseType(tool.iconType),
                contentDescription = "${tool.title} (Planned Feature)",
                tint = accentColor,
                modifier = Modifier.size(if (compact) 19.dp else 21.dp)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = tool.title,
            color = AahadSilverLight.copy(alpha = 0.94f),
            fontSize = if (compact) 8.5.sp else 9.sp,
            lineHeight = if (compact) 10.sp else 10.8.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun iconForShowcaseType(type: SplashShowcaseIconType): ImageVector = when (type) {
    SplashShowcaseIconType.CHAT_BOT -> Icons.Rounded.SmartToy
    SplashShowcaseIconType.IMAGE_GEN -> Icons.Rounded.Image
    SplashShowcaseIconType.VIDEO_GEN -> Icons.Rounded.PlayCircle
    SplashShowcaseIconType.MUSIC_STUDIO -> Icons.Rounded.MusicNote
    SplashShowcaseIconType.PHOTO_EDITOR -> Icons.Rounded.AutoFixHigh
    SplashShowcaseIconType.YOUTUBE_SEO -> Icons.Rounded.SmartDisplay
    SplashShowcaseIconType.STORY_WRITER -> Icons.Rounded.EditNote
    SplashShowcaseIconType.SOCIAL_MEDIA -> Icons.Rounded.Share
    SplashShowcaseIconType.BUSINESS_AI -> Icons.Rounded.BarChart
    SplashShowcaseIconType.STUDENT_ZONE -> Icons.Rounded.School
    SplashShowcaseIconType.PRODUCTIVITY_AI -> Icons.Rounded.RocketLaunch
    SplashShowcaseIconType.DEVELOPER_AI -> Icons.Rounded.Code
    SplashShowcaseIconType.DOCUMENT_PDF -> Icons.Rounded.Description
    SplashShowcaseIconType.RESEARCH_AI -> Icons.Rounded.Search
    SplashShowcaseIconType.PRESENTATION_BUILDER -> Icons.Rounded.Slideshow
}

@Composable
private fun AahadGlowingProgressBar(
    progress: Float,
    shimmerPhase: Float,
    modifier: Modifier = Modifier,
    barHeight: Dp = 18.dp
) {
    Canvas(
        modifier = modifier
            .height(barHeight + 10.dp)
            .semantics {
                contentDescription = "Loading progress ${(progress * 100).toInt()} percent"
            }
    ) {
        val trackHeight = barHeight.toPx()
        val trackTop = (size.height - trackHeight) * 0.5f
        val endNodeRadius = trackHeight * 0.68f
        val trackWidth = (size.width - endNodeRadius * 1.4f).coerceAtLeast(trackHeight)
        val corner = CornerRadius(trackHeight * 0.5f, trackHeight * 0.5f)

        // Outer ambient glow
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    AahadRoyalBlueBright.copy(alpha = 0.25f),
                    AahadViolet.copy(alpha = 0.25f),
                    AahadGoldMid.copy(alpha = 0.22f)
                )
            ),
            topLeft = Offset(0f, trackTop - 3.dp.toPx()),
            size = Size(trackWidth, trackHeight + 6.dp.toPx()),
            cornerRadius = corner
        )

        // Track background
        drawRoundRect(
            color = Color(0xCC060C22),
            topLeft = Offset(0f, trackTop),
            size = Size(trackWidth, trackHeight),
            cornerRadius = corner
        )

        // Animated progress fill (Cyan -> Royal Blue -> Violet -> Gold)
        val fillWidth = (trackWidth * progress.coerceIn(0.06f, 1f)).coerceAtLeast(trackHeight)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(AahadRoyalBlueBright, AahadRoyalBlue, AahadViolet, AahadGoldMid),
                startX = 0f,
                endX = fillWidth
            ),
            topLeft = Offset(0f, trackTop + 2.dp.toPx()),
            size = Size(fillWidth, trackHeight - 4.dp.toPx()),
            cornerRadius = corner
        )

        // Moving specular highlight inside fill
        val gleamX = fillWidth * shimmerPhase
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                center = Offset(gleamX, size.height * 0.5f),
                radius = trackHeight * 0.9f
            ),
            radius = trackHeight * 0.9f,
            center = Offset(gleamX, size.height * 0.5f)
        )

        // Metallic frame border
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(AahadRoyalBlueBright, AahadVioletGlow, AahadGoldLight)
            ),
            topLeft = Offset(0f, trackTop),
            size = Size(trackWidth, trackHeight),
            cornerRadius = corner,
            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
        )

        // Right holographic ring node
        val nodeCenter = Offset(size.width - endNodeRadius, size.height * 0.5f)
        drawCircle(
            color = Color(0xE608122E),
            radius = endNodeRadius,
            center = nodeCenter
        )
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(AahadRoyalBlueBright, AahadGoldLight, AahadVioletGlow, AahadRoyalBlueBright),
                center = nodeCenter
            ),
            radius = endNodeRadius,
            center = nodeCenter,
            style = Stroke(width = 2.dp.toPx())
        )
        // Subtle checkmark-like arc or active core when nearing ready
        val pulseRadius = endNodeRadius * (0.35f + 0.25f * progress)
        drawCircle(
            color = if (progress >= 0.98f) AahadGoldLight else AahadRoyalBlueBright.copy(alpha = 0.75f),
            radius = pulseRadius,
            center = nodeCenter
        )
    }
}

@Composable
private fun SplashRetryCard(
    errorMessage: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        color = Color(0xE610162E),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, AahadGoldMid.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = "Initialization error",
                    tint = AahadGoldLight,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Unable to Prepare Experience",
                    color = AahadSilverLight,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = errorMessage,
                color = AahadSilverMid,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("splash_retry_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AahadRoyalBlue,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Retry startup",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Retry",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
