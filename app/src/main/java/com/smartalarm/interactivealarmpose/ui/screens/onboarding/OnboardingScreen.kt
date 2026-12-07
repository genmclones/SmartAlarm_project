package com.smartalarm.interactivealarmpose.ui.screens.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import com.smartalarm.interactivealarmpose.ui.theme.LocalAppPalette

@Composable
fun OnboardingRoute(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    OnboardingScreen(
        onGetStarted = onGetStarted,
        modifier = modifier
    )
}

// ──────────────────────────────────────────────────────────
// Color Tokens — Cold Blue Palette with Subtle Warm Dawn
// ──────────────────────────────────────────────────────────
private val SilhouetteDark = Color(0xFF080D1A)
private val SilhouetteLight = Color(0xFF141D33)
private val WindowFrame = Color(0xFF1A2D5E)

// ──────────────────────────────────────────────────────────
// Easing helpers for phased timeline
// ──────────────────────────────────────────────────────────
private val EaseOutCubic = CubicBezierEasing(0.215f, 0.61f, 0.355f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.645f, 0.045f, 0.355f, 1f)
private val EaseOutBack = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

// Map a 0..1 global progress to a sub-range with easing
private fun phaseProgress(p: Float, start: Float, end: Float): Float {
    if (p <= start) return 0f
    if (p >= end) return 1f
    return (p - start) / (end - start)
}

// ──────────────────────────────────────────────────────────
// Dust particle data
// ──────────────────────────────────────────────────────────
private data class DustMote(
    val baseX: Float,     // 0..1 fraction of width
    val baseY: Float,     // 0..1 fraction of height
    val radius: Float,    // px
    val speed: Float,     // oscillation speed multiplier
    val phase: Float,     // initial phase offset 0..2π
    val depth: Float      // 0..1, higher = closer = brighter
)

@Composable
fun OnboardingScreen(
    onGetStarted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appPalette = LocalAppPalette.current
    val DeepNight = appPalette.backgroundBottom
    val NightSky = appPalette.backgroundMiddle
    val PreDawnBlue = appPalette.backgroundTop
    val DawnBlue = appPalette.surfaceRaised
    val MorningWarmBlue = appPalette.backgroundTop
    val AccentLime = appPalette.accent
    val TextBlue = appPalette.secondaryText
    val StarWhite = appPalette.primaryText
    // ── State ──
    var dragProgress by remember { mutableStateOf(0.15f) }
    var isUserDragging by remember { mutableStateOf(false) }

    // 7-second auto-play with phased easing
    val autoProgress = remember { Animatable(0.0f) }
    LaunchedEffect(Unit) {
        autoProgress.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(7000, easing = EaseInOutCubic)
        )
    }

    val rawProgress = if (isUserDragging) dragProgress else autoProgress.value

    // Smooth filtering
    val smoothProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "smooth-progress"
    )

    // Exit morphing
    var isExiting by remember { mutableStateOf(false) }
    val exitAnim = remember { Animatable(0f) }
    LaunchedEffect(isExiting) {
        if (isExiting) {
            exitAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(800, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1f))
            )
            onGetStarted()
        }
    }

    // ── Phased progress values ──
    val pNightDeep = phaseProgress(smoothProgress, 0.00f, 0.20f)
    val pPreDawn = phaseProgress(smoothProgress, 0.20f, 0.40f)
    val pDawnBreak = phaseProgress(smoothProgress, 0.40f, 0.60f)
    val pWaking = phaseProgress(smoothProgress, 0.60f, 0.80f)
    val pActive = phaseProgress(smoothProgress, 0.80f, 1.00f)

    // ── Dynamic background sky ──
    val skyTopColor = when {
        smoothProgress < 0.2f -> lerp(DeepNight, NightSky, pNightDeep)
        smoothProgress < 0.4f -> lerp(NightSky, PreDawnBlue, pPreDawn)
        smoothProgress < 0.6f -> lerp(PreDawnBlue, DawnBlue, pDawnBreak)
        smoothProgress < 0.8f -> lerp(DawnBlue, MorningWarmBlue, pWaking)
        else -> MorningWarmBlue
    }
    val skyBottomColor = lerp(DeepNight, NightSky, smoothProgress * 0.5f)
    val backgroundBrush = Brush.verticalGradient(listOf(skyTopColor, skyBottomColor))

    // ── Button feedback ──
    var isButtonPressed by remember { mutableStateOf(false) }
    val buttonScale by animateFloatAsState(
        targetValue = if (isButtonPressed) 0.94f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "button-scale"
    )

    // ── Ambient infinite loops ──
    val ambientLoop = rememberInfiniteTransition(label = "ambient")

    val sunPulse by ambientLoop.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sun-pulse"
    )

    // Dust mote oscillation
    val dustTime by ambientLoop.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dust-time"
    )

    // Alarm bell swing
    val bellSwing by ambientLoop.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bell-swing"
    )

    // Star twinkle
    val starTwinkle by ambientLoop.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star-twinkle"
    )

    // ── Parallax ──
    val parallaxOffset = (smoothProgress - 0.5f) * 16.dp.value

    // ── Dust particles (pre-computed) ──
    val dustMotes = remember {
        listOf(
            DustMote(0.30f, 0.22f, 2.5f, 1.0f, 0.0f, 0.8f),
            DustMote(0.38f, 0.28f, 1.8f, 0.7f, 1.2f, 0.5f),
            DustMote(0.45f, 0.20f, 3.0f, 1.3f, 2.5f, 1.0f),
            DustMote(0.52f, 0.32f, 2.0f, 0.9f, 0.8f, 0.6f),
            DustMote(0.25f, 0.35f, 1.5f, 0.6f, 3.0f, 0.4f),
            DustMote(0.48f, 0.26f, 2.2f, 1.1f, 1.8f, 0.7f),
            DustMote(0.35f, 0.38f, 1.8f, 0.8f, 4.2f, 0.5f),
            DustMote(0.42f, 0.24f, 2.8f, 1.2f, 5.0f, 0.9f),
            DustMote(0.55f, 0.30f, 1.6f, 0.7f, 2.2f, 0.3f),
            DustMote(0.33f, 0.30f, 2.3f, 1.0f, 3.8f, 0.8f),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { isUserDragging = true },
                    onDragEnd = { isUserDragging = false },
                    onDragCancel = { isUserDragging = false }
                ) { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount.x / size.width
                    dragProgress = (dragProgress + delta).coerceIn(0f, 1f)
                }
            }
            .graphicsLayer {
                if (isExiting) {
                    scaleX = 1f + exitAnim.value * 0.4f
                    scaleY = 1f + exitAnim.value * 0.4f
                    alpha = 1f - exitAnim.value
                }
            }
    ) {
        // ═══════════════════════════════════════════════════════
        // CINEMATIC HERO CANVAS
        // ═══════════════════════════════════════════════════════
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(translationX = parallaxOffset * 0.4f)
        ) {
            val w = size.width
            val h = size.height
            val density = this.density

            // ──────────────────────────────────────
            // LAYER 0: Stars (deep night → fade out by dawn)
            // ──────────────────────────────────────
            val starAlpha = (1f - smoothProgress * 2f).coerceIn(0f, 1f) * starTwinkle
            if (starAlpha > 0.01f) {
                val stars = listOf(
                    Offset(0.12f, 0.08f), Offset(0.22f, 0.04f), Offset(0.35f, 0.10f),
                    Offset(0.48f, 0.06f), Offset(0.62f, 0.09f), Offset(0.75f, 0.05f),
                    Offset(0.85f, 0.12f), Offset(0.92f, 0.07f), Offset(0.15f, 0.18f),
                    Offset(0.55f, 0.15f), Offset(0.78f, 0.20f), Offset(0.40f, 0.22f),
                )
                stars.forEachIndexed { i, pos ->
                    val twinkle = 0.5f + 0.5f * sin(dustTime * 0.5f + i * 1.3f)
                    drawCircle(
                        color = StarWhite.copy(alpha = starAlpha * twinkle * 0.7f),
                        radius = (1.2f + (i % 3) * 0.6f) * density,
                        center = Offset(pos.x * w, pos.y * h)
                    )
                }
            }

            // ──────────────────────────────────────
            // LAYER 1: Window Frame & Sky Through Window
            // ──────────────────────────────────────
            val windowLeft = w * 0.62f
            val windowRight = w * 0.92f
            val windowTop = h * 0.06f
            val windowBottom = h * 0.42f
            val windowWidth = windowRight - windowLeft
            val windowHeight = windowBottom - windowTop

            // Sky gradient inside window — changes with phases
            val windowSkyTop = when {
                smoothProgress < 0.2f -> lerp(DeepNight, NightSky, pNightDeep)
                smoothProgress < 0.4f -> lerp(NightSky, PreDawnBlue, pPreDawn)
                smoothProgress < 0.6f -> lerp(PreDawnBlue, DawnBlue, pDawnBreak)
                smoothProgress < 0.8f -> lerp(DawnBlue, MorningWarmBlue, pWaking)
                else -> MorningWarmBlue
            }
            val windowSkyBottom = lerp(NightSky, DawnBlue, smoothProgress * 0.6f)

            // Window glass — subtle sky gradient
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(windowSkyTop, windowSkyBottom),
                    startY = windowTop,
                    endY = windowBottom
                ),
                topLeft = Offset(windowLeft, windowTop),
                size = Size(windowWidth, windowHeight)
            )

            // Window frame — thin lines
            val frameColor = WindowFrame.copy(alpha = 0.35f + smoothProgress * 0.15f)
            val frameStroke = 2.dp.toPx()
            // Outer frame
            drawRect(
                color = frameColor,
                topLeft = Offset(windowLeft, windowTop),
                size = Size(windowWidth, windowHeight),
                style = Stroke(width = frameStroke)
            )
            // Cross divider
            drawLine(
                color = frameColor,
                start = Offset(windowLeft + windowWidth / 2f, windowTop),
                end = Offset(windowLeft + windowWidth / 2f, windowBottom),
                strokeWidth = frameStroke * 0.7f
            )
            drawLine(
                color = frameColor,
                start = Offset(windowLeft, windowTop + windowHeight / 2f),
                end = Offset(windowRight, windowTop + windowHeight / 2f),
                strokeWidth = frameStroke * 0.7f
            )

            // Horizon glow through window (appears at dawn)
            val horizonAlpha = pPreDawn * 0.4f + pDawnBreak * 0.3f
            if (horizonAlpha > 0.01f) {
                val horizonY = windowTop + windowHeight * 0.65f
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MorningWarmBlue.copy(alpha = horizonAlpha * sunPulse),
                            Color.Transparent
                        ),
                        startY = horizonY - 20.dp.toPx(),
                        endY = horizonY + 20.dp.toPx()
                    ),
                    topLeft = Offset(windowLeft, horizonY - 20.dp.toPx()),
                    size = Size(windowWidth, 40.dp.toPx())
                )
            }

            // ──────────────────────────────────────
            // LAYER 2: Soft Gradient Lighting (3 sub-layers)
            // ──────────────────────────────────────

            // 2A: Radial glow from window area
            val radialIntensity = (pPreDawn * 0.3f + pDawnBreak * 0.5f + pWaking * 0.2f) * sunPulse
            if (radialIntensity > 0.01f) {
                val glowCenter = Offset(windowLeft + windowWidth * 0.5f, windowBottom)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            TextBlue.copy(alpha = radialIntensity * 0.15f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = w * 0.5f
                    ),
                    center = glowCenter,
                    radius = w * 0.5f
                )
            }

            // 2B: Cone-shaped light beam from window to floor
            val beamIntensity = (pDawnBreak * 0.6f + pWaking * 0.4f) * sunPulse
            if (beamIntensity > 0.01f) {
                val beamPath = Path().apply {
                    moveTo(windowLeft + windowWidth * 0.15f, windowBottom)
                    lineTo(windowRight - windowWidth * 0.15f, windowBottom)
                    lineTo(w * 0.85f, h * 0.78f)
                    lineTo(w * 0.50f, h * 0.78f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.linearGradient(
                        listOf(
                            TextBlue.copy(alpha = beamIntensity * 0.18f),
                            TextBlue.copy(alpha = beamIntensity * 0.04f),
                            Color.Transparent
                        ),
                        start = Offset(windowLeft + windowWidth * 0.5f, windowBottom),
                        end = Offset(w * 0.68f, h * 0.78f)
                    )
                )
            }

            // 2C: Warm wash on floor
            val floorWashAlpha = (pDawnBreak * 0.2f + pWaking * 0.3f + pActive * 0.1f) * sunPulse
            if (floorWashAlpha > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            MorningWarmBlue.copy(alpha = floorWashAlpha * 0.12f)
                        ),
                        startY = h * 0.65f,
                        endY = h
                    ),
                    topLeft = Offset(0f, h * 0.65f),
                    size = Size(w, h * 0.35f)
                )
            }

            // ──────────────────────────────────────
            // LAYER 3: Dust Motes in Light Beam
            // ──────────────────────────────────────
            val dustAlpha = (pPreDawn * 0.3f + pDawnBreak * 0.5f + pWaking * 0.2f)
            if (dustAlpha > 0.01f) {
                dustMotes.forEach { mote ->
                    val oscillation = sin(dustTime * mote.speed + mote.phase) * 12.dp.toPx()
                    val drift = cos(dustTime * mote.speed * 0.7f + mote.phase) * 8.dp.toPx()
                    val px = mote.baseX * w + drift + parallaxOffset * mote.depth
                    val py = mote.baseY * h + oscillation
                    val moteAlpha = dustAlpha * mote.depth * 0.4f
                    drawCircle(
                        color = StarWhite.copy(alpha = moteAlpha),
                        radius = mote.radius * mote.depth * density,
                        center = Offset(px, py)
                    )
                }
            }

            // ──────────────────────────────────────
            // LAYER 4: Organic Silhouettes (Bed, Table, Pillow, Blanket)
            // ──────────────────────────────────────

            // Silhouette gradient brush
            val silBrush = Brush.verticalGradient(
                listOf(SilhouetteDark, SilhouetteLight),
                startY = h * 0.5f,
                endY = h
            )

            // Bed base with rounded top surface
            val bedX = w * 0.06f
            val bedY = h * 0.76f
            val bedW = w * 0.52f
            val bedH = h * 0.17f
            val bedCornerRadius = 8.dp.toPx()

            val bedPath = Path().apply {
                // Rounded rectangle for bed base
                moveTo(bedX + bedCornerRadius, bedY)
                lineTo(bedX + bedW - bedCornerRadius, bedY)
                // Rounded top-right
                cubicTo(
                    bedX + bedW, bedY,
                    bedX + bedW, bedY,
                    bedX + bedW, bedY + bedCornerRadius
                )
                lineTo(bedX + bedW, bedY + bedH)
                lineTo(bedX, bedY + bedH)
                lineTo(bedX, bedY + bedCornerRadius)
                // Rounded top-left
                cubicTo(
                    bedX, bedY,
                    bedX, bedY,
                    bedX + bedCornerRadius, bedY
                )
                close()
            }
            drawPath(path = bedPath, brush = silBrush)

            // Mattress top — slightly lighter, with subtle curve
            val mattressY = bedY + 2.dp.toPx()
            val mattressH = h * 0.04f
            val mattressPath = Path().apply {
                moveTo(bedX + bedCornerRadius, mattressY)
                // Subtle curve on top surface
                cubicTo(
                    bedX + bedW * 0.33f, mattressY - 3.dp.toPx(),
                    bedX + bedW * 0.66f, mattressY - 3.dp.toPx(),
                    bedX + bedW - bedCornerRadius, mattressY
                )
                cubicTo(
                    bedX + bedW, mattressY,
                    bedX + bedW, mattressY,
                    bedX + bedW, mattressY + bedCornerRadius
                )
                lineTo(bedX + bedW, mattressY + mattressH)
                lineTo(bedX, mattressY + mattressH)
                lineTo(bedX, mattressY + bedCornerRadius)
                cubicTo(
                    bedX, mattressY,
                    bedX, mattressY,
                    bedX + bedCornerRadius, mattressY
                )
                close()
            }
            drawPath(
                path = mattressPath,
                brush = Brush.verticalGradient(
                    listOf(SilhouetteLight, SilhouetteDark),
                    startY = mattressY,
                    endY = mattressY + mattressH
                )
            )

            // Pillow — ellipse at head of bed
            val pillowCenterX = bedX + bedW * 0.15f
            val pillowCenterY = mattressY + mattressH * 0.4f
            val pillowW = bedW * 0.18f
            val pillowH = mattressH * 0.8f
            drawOval(
                brush = silBrush,
                topLeft = Offset(pillowCenterX - pillowW / 2f, pillowCenterY - pillowH / 2f),
                size = Size(pillowW, pillowH)
            )

            // Blanket — curved path covering lower 2/3 of bed
            val blanketY = mattressY + mattressH + 6.dp.toPx()
            val blanketPath = Path().apply {
                moveTo(bedX + bedW * 0.22f, blanketY)
                // Wavy top edge
                cubicTo(
                    bedX + bedW * 0.35f, blanketY - 4.dp.toPx(),
                    bedX + bedW * 0.50f, blanketY + 2.dp.toPx(),
                    bedX + bedW * 0.65f, blanketY - 2.dp.toPx()
                )
                cubicTo(
                    bedX + bedW * 0.78f, blanketY + 1.dp.toPx(),
                    bedX + bedW * 0.88f, blanketY,
                    bedX + bedW, blanketY + 3.dp.toPx()
                )
                lineTo(bedX + bedW, bedY + bedH)
                lineTo(bedX + bedW * 0.22f, bedY + bedH)
                close()
            }
            drawPath(
                path = blanketPath,
                brush = Brush.verticalGradient(
                    listOf(SilhouetteLight.copy(alpha = 0.9f), SilhouetteDark),
                    startY = blanketY,
                    endY = bedY + bedH
                )
            )

            // Blanket fold line — subtle
            drawLine(
                color = SilhouetteDark.copy(alpha = 0.5f),
                start = Offset(bedX + bedW * 0.45f, blanketY + 8.dp.toPx()),
                end = Offset(bedX + bedW * 0.45f, bedY + bedH - 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )

            // Bedside table — with legs
            val tableX = w * 0.62f
            val tableY = h * 0.72f
            val tableW = w * 0.14f
            val tableH = h * 0.12f
            val tableLegW = 3.dp.toPx()

            // Table top
            val tableTopPath = Path().apply {
                addRect(Rect(tableX, tableY, tableX + tableW, tableY + 4.dp.toPx()))
            }
            drawPath(path = tableTopPath, brush = silBrush)
            // Table legs
            drawRect(
                brush = silBrush,
                topLeft = Offset(tableX, tableY + 4.dp.toPx()),
                size = Size(tableLegW, tableH)
            )
            drawRect(
                brush = silBrush,
                topLeft = Offset(tableX + tableW - tableLegW, tableY + 4.dp.toPx()),
                size = Size(tableLegW, tableH)
            )
            // Shelf
            drawRect(
                brush = silBrush,
                topLeft = Offset(tableX + tableLegW, tableY + tableH * 0.5f),
                size = Size(tableW - tableLegW * 2f, 2.dp.toPx())
            )

            // ──────────────────────────────────────
            // LAYER 5: Alarm Clock — Glowing, Vibrating, Ripples
            // ──────────────────────────────────────
            val clockX = tableX + tableW * 0.5f
            val clockY = tableY - 24.dp.toPx()
            val clockRadius = 16.dp.toPx()

            // Ringing phase: starts at dawn break, peaks during waking
            val ringingIntensity = (pDawnBreak * 0.6f + pWaking).coerceIn(0f, 1f)
            val isRinging = ringingIntensity > 0.1f

            // Shake — amplitude scales with ringing intensity
            val shakeTime = System.currentTimeMillis() / 30f
            val shakeAmp = if (isRinging) ringingIntensity * 4.dp.toPx() else 0f
            val shakeX = if (isRinging) sin(shakeTime).toFloat() * shakeAmp else 0f
            val shakeY = if (isRinging) sin(shakeTime * 1.7f).toFloat() * shakeAmp * 0.6f else 0f

            // Ripple pulse — 3 concentric rings
            if (isRinging) {
                val pulseCycle = 1200f
                for (i in 0..2) {
                    val phase = i * 0.33f
                    val pulseTime = ((System.currentTimeMillis() + phase * pulseCycle) % pulseCycle) / pulseCycle
                    val pulseAlpha = (1f - pulseTime) * 0.35f * ringingIntensity
                    val pulseRadius = clockRadius + pulseTime * 55.dp.toPx()
                    drawCircle(
                        color = AccentLime.copy(alpha = pulseAlpha),
                        radius = pulseRadius,
                        center = Offset(clockX, clockY),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            // Clock body — classic bell shape
            val clockBodyPath = Path().apply {
                // Main circle body
                addRect(Rect(
                    clockX - clockRadius + shakeX,
                    clockY - clockRadius + shakeY,
                    clockX + clockRadius + shakeX,
                    clockY + clockRadius + shakeY
                ))
            }

            // Two bells on top
            val bellBaseY = clockY - clockRadius + shakeY
            val bellOffset = clockRadius * 0.55f
            val bellSize = 6.dp.toPx()
            val bellSwingAngle = if (isRinging) bellSwing * 12f else 0f

            // Left bell
            rotate(
                degrees = bellSwingAngle,
                pivot = Offset(clockX - bellOffset + shakeX, bellBaseY + shakeY)
            ) {
                drawOval(
                    brush = silBrush,
                    topLeft = Offset(clockX - bellOffset - bellSize + shakeX, bellBaseY - bellSize + shakeY),
                    size = Size(bellSize * 2f, bellSize * 1.5f)
                )
            }
            // Right bell
            rotate(
                degrees = -bellSwingAngle,
                pivot = Offset(clockX + bellOffset + shakeX, bellBaseY + shakeY)
            ) {
                drawOval(
                    brush = silBrush,
                    topLeft = Offset(clockX + bellOffset - bellSize + shakeX, bellBaseY - bellSize + shakeY),
                    size = Size(bellSize * 2f, bellSize * 1.5f)
                )
            }

            // Clock body silhouette
            drawCircle(
                brush = silBrush,
                radius = clockRadius,
                center = Offset(clockX + shakeX, clockY + shakeY)
            )

            // Clock face — transitions from flat white to glowing lime
            val faceGlowAlpha = ringingIntensity * sunPulse
            val faceColor = if (faceGlowAlpha > 0.1f) {
                lerp(
                    Color.White.copy(alpha = 0.92f),
                    AccentLime.copy(alpha = 0.85f),
                    faceGlowAlpha
                )
            } else {
                Color.White.copy(alpha = 0.92f)
            }

            // Face with radial glow when ringing
            if (faceGlowAlpha > 0.1f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            AccentLime.copy(alpha = faceGlowAlpha * 0.3f),
                            Color.Transparent
                        ),
                        center = Offset(clockX + shakeX, clockY + shakeY),
                        radius = clockRadius * 2.5f
                    ),
                    center = Offset(clockX + shakeX, clockY + shakeY),
                    radius = clockRadius * 2.5f
                )
            }

            drawCircle(
                color = faceColor,
                radius = clockRadius * 0.72f,
                center = Offset(clockX + shakeX, clockY + shakeY)
            )

            // Clock hands — accent lime, pointing to ~6:30
            val handCenter = Offset(clockX + shakeX, clockY + shakeY)
            // Hour hand
            drawLine(
                color = SilhouetteDark,
                start = handCenter,
                end = Offset(
                    clockX + shakeX + cos(PI * 1.25).toFloat() * clockRadius * 0.35f,
                    clockY + shakeY + sin(PI * 1.25).toFloat() * clockRadius * 0.35f
                ),
                strokeWidth = 2.5f * density,
                cap = StrokeCap.Round
            )
            // Minute hand
            drawLine(
                color = AccentLime,
                start = handCenter,
                end = Offset(
                    clockX + shakeX + cos(PI * 0.3).toFloat() * clockRadius * 0.55f,
                    clockY + shakeY + sin(PI * 0.3).toFloat() * clockRadius * 0.55f
                ),
                strokeWidth = 2f * density,
                cap = StrokeCap.Round
            )

            // ──────────────────────────────────────
            // LAYER 6: Person - standing squat-jump motion
            // ──────────────────────────────────────

            // The figure rises from bed, then bends and drives upward into a jump.
            val wakeFraction = when {
                smoothProgress < 0.6f -> 0f
                smoothProgress < 0.8f -> EaseOutBack.transform(pWaking)
                else -> 1f
            }

            // Squat-jump energy progress
            val energyFraction = when {
                smoothProgress < 0.8f -> 0f
                else -> EaseOutCubic.transform(pActive)
            }

            val squatDrop = sin(energyFraction * PI.toFloat() * 2f).coerceAtLeast(0f) * 12.dp.toPx()
            val jumpLift = sin(energyFraction * PI.toFloat()).coerceAtLeast(0f) * 22.dp.toPx()

            // Hip drops into a squat, then rises clear of the floor.
            val hipX = bedX + bedW * 0.50f
            val hipY = mattressY + 2.dp.toPx() + squatDrop - jumpLift

            // Shoulder rises from bed into a standing posture before the jump.
            val shoulderLayX = bedX + bedW * 0.12f
            val shoulderLayY = mattressY - 4.dp.toPx()
            val shoulderUpX = hipX - 4.dp.toPx()
            val shoulderUpY = mattressY - 60.dp.toPx() + squatDrop - jumpLift

            // Apply easing to wake fraction for organic motion
            val shoulderX = shoulderLayX + (shoulderUpX - shoulderLayX) * wakeFraction
            val shoulderY = shoulderLayY + (shoulderUpY - shoulderLayY) * wakeFraction

            // Head — follows shoulder with slight lag
            val headLayX = bedX + bedW * 0.05f
            val headLayY = mattressY - 8.dp.toPx()
            val headUpX = shoulderUpX - 2.dp.toPx()
            val headUpY = shoulderUpY - 22.dp.toPx()

            val headLag = wakeFraction * 0.85f // head lags slightly behind
            val headX = headLayX + (headUpX - headLayX) * headLag
            val headY = headLayY + (headUpY - headLayY) * headLag

            // Torso thickness tapers from hip to shoulder
            val torsoStroke = 14.dp.toPx()

            // Draw torso as curved path (not straight line) for organic feel
            val torsoPath = Path().apply {
                moveTo(hipX, hipY)
                // Quadratic bezier with control point for natural curve
                val ctrlX = hipX + (shoulderX - hipX) * 0.3f
                val ctrlY = hipY + (shoulderY - hipY) * 0.5f - 3.dp.toPx()
                quadraticTo(ctrlX, ctrlY, shoulderX, shoulderY)
            }
            drawPath(
                path = torsoPath,
                brush = silBrush,
                style = Stroke(width = torsoStroke, cap = StrokeCap.Round)
            )

            // Head — with slight neck
            drawCircle(
                brush = silBrush,
                radius = 11.dp.toPx(),
                center = Offset(headX, headY)
            )
            // Neck
            drawLine(
                brush = silBrush,
                start = Offset(shoulderX, shoulderY),
                end = Offset(headX, headY + 4.dp.toPx()),
                strokeWidth = 8.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Bent knees make the squat phase readable before takeoff.
            val kneeSpread = 14.dp.toPx() * (0.4f + energyFraction)
            val kneeY = hipY + 28.dp.toPx() - squatDrop * 0.35f
            val ankleY = mattressY + 5.dp.toPx() - jumpLift
            listOf(-1f, 1f).forEach { direction ->
                val knee = Offset(hipX + direction * kneeSpread, kneeY)
                val ankle = Offset(hipX + direction * 10.dp.toPx(), ankleY)
                drawLine(silBrush, Offset(hipX, hipY), knee, 7.dp.toPx(), StrokeCap.Round)
                drawLine(silBrush, knee, ankle, 7.dp.toPx(), StrokeCap.Round)
            }

            // Arms — from resting to stretching up/forward
            val armStroke = 6.dp.toPx()

            // Left arm
            val armLayX = bedX + bedW * 0.20f
            val armLayY = mattressY - 2.dp.toPx()
            // Arms rise as the body returns to standing.
            val armUpX = shoulderX - 18.dp.toPx() - energyFraction * 8.dp.toPx()
            val armUpY = shoulderY - 28.dp.toPx() - energyFraction * 24.dp.toPx()

            val armLX = armLayX + (armUpX - armLayX) * wakeFraction
            val armLY = armLayY + (armUpY - armLayY) * wakeFraction

            val armLPath = Path().apply {
                moveTo(shoulderX, shoulderY)
                val ctrlX = shoulderX + (armLX - shoulderX) * 0.5f
                val ctrlY = shoulderY + (armLY - shoulderY) * 0.3f
                quadraticTo(ctrlX, ctrlY, armLX, armLY)
            }
            drawPath(
                path = armLPath,
                brush = silBrush,
                style = Stroke(width = armStroke, cap = StrokeCap.Round)
            )

            // Right arm
            val armRLayX = bedX + bedW * 0.04f
            val armRLayY = mattressY + 4.dp.toPx()
            val armRUpX = shoulderX + 14.dp.toPx() + energyFraction * 8.dp.toPx()
            val armRUpY = shoulderY - 22.dp.toPx() - energyFraction * 24.dp.toPx()

            val armRX = armRLayX + (armRUpX - armRLayX) * wakeFraction
            val armRY = armRLayY + (armRUpY - armRLayY) * wakeFraction

            val armRPath = Path().apply {
                moveTo(shoulderX, shoulderY)
                val ctrlX = shoulderX + (armRX - shoulderX) * 0.5f
                val ctrlY = shoulderY + (armRY - shoulderY) * 0.3f
                quadraticTo(ctrlX, ctrlY, armRX, armRY)
            }
            drawPath(
                path = armRPath,
                brush = silBrush,
                style = Stroke(width = armStroke, cap = StrokeCap.Round)
            )

            // Energy lines around person during active phase
            if (energyFraction > 0.1f) {
                val energyAlpha = energyFraction * 0.4f
                val energyColor = AccentLime.copy(alpha = energyAlpha)
                val energyTime = System.currentTimeMillis() / 200f
                for (i in 0..3) {
                    val angle = energyTime + i * (PI / 2).toFloat()
                    val startR = 22.dp.toPx()
                    val endR = 30.dp.toPx() + sin(energyTime + i) * 4.dp.toPx()
                    drawLine(
                        color = energyColor,
                        start = Offset(
                            shoulderX + cos(angle) * startR,
                            shoulderY + sin(angle) * startR
                        ),
                        end = Offset(
                            shoulderX + cos(angle) * endR,
                            shoulderY + sin(angle) * endR
                        ),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // ──────────────────────────────────────
            // LAYER 7: Floor shadow under bed
            // ──────────────────────────────────────
            drawOval(
                brush = Brush.radialGradient(
                    listOf(SilhouetteDark.copy(alpha = 0.4f), Color.Transparent),
                    center = Offset(bedX + bedW * 0.5f, bedY + bedH + 8.dp.toPx()),
                    radius = bedW * 0.6f
                ),
                topLeft = Offset(bedX - bedW * 0.1f, bedY + bedH),
                size = Size(bedW * 1.2f, 16.dp.toPx())
            )
        }

        // ═══════════════════════════════════════════════════════
        // STORYTELLING TEXT & NAVIGATION
        // ═══════════════════════════════════════════════════════
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 40.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ── Header Typography ──
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp)
            ) {
                AnimatedVisibility(
                    visible = smoothProgress >= 0.10f,
                    enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { -8 },
                    exit = fadeOut()
                ) {
                    Text(
                        text = "Introducing",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextBlue,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                AnimatedVisibility(
                    visible = smoothProgress >= 0.45f,
                    enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { 10 },
                    exit = fadeOut()
                ) {
                    Text(
                        text = "Smart Alarm",
                        fontSize = 38.sp,
                        color = appPalette.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedVisibility(
                    visible = smoothProgress >= 0.65f,
                    enter = fadeIn(tween(800)) + slideInVertically(tween(800)) { 12 },
                    exit = fadeOut()
                ) {
                    Text(
                        text = "Bangun dengan squat",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextBlue.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // ── Bottom CTA Group ──
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Progress indicator dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    repeat(3) { index ->
                        val active = when (index) {
                            0 -> smoothProgress < 0.4f
                            1 -> smoothProgress >= 0.4f && smoothProgress < 0.8f
                            else -> smoothProgress >= 0.8f
                        }
                        Canvas(Modifier.size(8.dp)) {
                            drawCircle(if (active) AccentLime else Color.White.copy(alpha = 0.3f))
                        }
                    }
                }

                // Vertical connecting line
                Canvas(
                    modifier = Modifier
                        .height(36.dp)
                        .width(2.dp)
                ) {
                    drawLine(
                        color = AccentLime.copy(alpha = 0.5f),
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 2.dp.toPx()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Squat-jump challenge capsule
                AnimatedVisibility(
                    visible = smoothProgress >= 0.85f,
                    enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { 14 }
                ) {
                    Box(
                        modifier = Modifier
                            .background(AccentLime, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Squat Required",
                            color = appPalette.onAccent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // "Get Started" outline button
                AnimatedVisibility(
                    visible = smoothProgress >= 0.92f,
                    enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { 18 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .graphicsLayer {
                                scaleX = buttonScale
                                scaleY = buttonScale
                            }
                            .border(1.5.dp, AccentLime, RoundedCornerShape(20.dp))
                            .clickable { isExiting = true }
                            .pointerInput(Unit) {
                                awaitPointerEventScope {
                                    while (true) {
                                        awaitFirstDown()
                                        isButtonPressed = true
                                        waitForUpOrCancellation()
                                        isButtonPressed = false
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Get Started",
                            color = AccentLime,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
