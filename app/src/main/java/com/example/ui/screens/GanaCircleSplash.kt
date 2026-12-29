package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.HitSoundEngine
import com.example.model.CareerProfile
import com.example.model.Judge
import com.example.model.Track
import com.example.model.levelFromXp
import com.example.ui.components.PillBadge
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.CircleMascotFamily
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink800
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Mint
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.Rose
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

@Immutable
data class GanaGirl(
    val id: Int,
    val name: String,
    val vibeLine: String,
    @DrawableRes val imageRes: Int,
    val accent: Color,
)

val GANA_GIRLS: List<GanaGirl> = listOf(
    GanaGirl(1, "Amara Arcade", "Cat-Ear Rhythm Queen", R.drawable.img_brown_arcade_girl_1797418727868, Color(0xFFFF7AD9)),
    GanaGirl(2, "Miku-Style Diva", "Cyan Twin-Tail Concert Star", R.drawable.img_famous_twintail_diva_1797418731266, Color(0xFF3FE0FF)),
    GanaGirl(3, "Zara Starlight", "Space-Bun Idol Encore", R.drawable.img_brown_idol_girl_1797418732406, Color(0xFFFF5FD2)),
    GanaGirl(4, "Noa Shibuya", "Rainy Neon Street Runner", R.drawable.img_brown_cyber_girl_1797418732108, Color(0xFFFFA94D)),
    GanaGirl(5, "Maya Rooftop", "Golden Sakura Sunset Boba", R.drawable.img_brown_sunset_girl_1797418732906, Color(0xFFFFC978)),
    GanaGirl(6, "Sakura Momo", "Pastel Idol Petals & Synth", R.drawable.img_girl_02_1797349779943, Color(0xFFFF8BC7)),
    GanaGirl(7, "Yuzu Kitsune", "Aurora Shrine Spirit Beats", R.drawable.img_girl_05_1797349780233, Color(0xFF5CF2D6)),
    GanaGirl(8, "Hoshino Aria", "Starlight Encore Vocalist", R.drawable.img_girl_06_1797349798205, Color(0xFF7EA8FF)),
    GanaGirl(9, "Nova Astro", "Cosmic Visor Nebula Drift", R.drawable.img_girl_08_1797349799338, Color(0xFFC49BFF)),
    GanaGirl(10, "Rei Shibuya", "Midnight Rain Umbrella Pop", R.drawable.img_girl_09_1797349800421, Color(0xFFFF5F87)),
)

private data class FloatingCapsule(
    val xFrac: Float,
    val yOffset: Float,
    val lengthDp: Float,
    val thicknessDp: Float,
    val angleDeg: Float,
    val speed: Float,
    val outlined: Boolean,
    val tint: Color,
    val alpha: Float,
)

private data class InnerTriangle(
    val xFrac: Float,
    val yFrac: Float,
    val sizeFrac: Float,
    val rotation: Float,
    val driftSpeed: Float,
    val alpha: Float,
    val bright: Boolean,
)

private data class SparkDot(
    val xFrac: Float,
    val yStart: Float,
    val radius: Float,
    val speed: Float,
    val star: Boolean,
    val tint: Color,
)

@Composable
fun GanaCircleSplash(
    initialGirlIndex: Int,
    career: CareerProfile,
    hitSoundEngine: HitSoundEngine,
    splashTrack: Track? = null,
    splashMusicEnabled: Boolean = true,
    onNextSplashSong: () -> Unit = {},
    onToggleSplashMusic: () -> Unit = {},
    onPlaySplashSong: (Track) -> Unit = {},
    onGirlChanged: (Int) -> Unit,
    onEnterGame: (Int) -> Unit,
    onStartTutorial: (Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val isInspection = LocalInspectionMode.current
    var girlIndex by remember(initialGirlIndex) {
        mutableIntStateOf(initialGirlIndex.coerceIn(0, GANA_GIRLS.lastIndex))
    }
    var circleEntering by remember { mutableStateOf(false) }

    val rank = remember(career.xp) { levelFromXp(career.xp) }
    val currentGirl = GANA_GIRLS[girlIndex]

    val enterShockwave = remember { Animatable(0f) }
    val shuffleBurst = remember { Animatable(0f) }

    fun pickNextRandomGirl(playSound: Boolean = true) {
        val next = (GANA_GIRLS.indices.filter { it != girlIndex }).randomOrNull() ?: 0
        girlIndex = next
        onGirlChanged(next)
        if (playSound) {
            hitSoundEngine.playHit(Judge.MARVELOUS, Random.nextInt(4))
        }
        scope.launch {
            shuffleBurst.snapTo(1f)
            shuffleBurst.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
        }
    }

    fun triggerEnterCircle() {
        if (circleEntering) return
        circleEntering = true
        hitSoundEngine.playStart()
        scope.launch {
            enterShockwave.snapTo(0f)
            enterShockwave.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            onEnterGame(girlIndex)
        }
    }

    // Auto-shuffle cute anime girl every 6.5 seconds while idling on splash
    LaunchedEffect(isInspection) {
        if (isInspection) return@LaunchedEffect
        while (true) {
            delay(6500L)
            if (!circleEntering) {
                pickNextRandomGirl(playSound = false)
            }
        }
    }

    val beatDurationMs = remember(splashTrack?.bpmHint) {
        (60_000f / (splashTrack?.bpmHint ?: 132).coerceIn(90, 200)).toInt()
    }
    val infinite = rememberInfiniteTransition(label = "gana_splash")
    val beatPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = beatDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "beat",
    )
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "drift",
    )
    val kenBurnsScale by infinite.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ken_burns",
    )

    // Beat bounce curve: snappy punch at 0.0 -> smooth decay toward 1.0
    val beatKick = (1f - beatPhase).pow(2.4f)
    val circleScale by animateFloatAsState(
        targetValue = if (circleEntering) 1.16f else (1f + beatKick * 0.055f + shuffleBurst.value * 0.04f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "circle_scale",
    )
    val wobbleTilt = sin(driftPhase * 2f * PI.toFloat() * 4f) * 2.4f

    val capsules = remember {
        val rng = Random(7741)
        List(26) { idx ->
            FloatingCapsule(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                lengthDp = 42f + rng.nextFloat() * 88f,
                thicknessDp = 12f + rng.nextFloat() * 18f,
                angleDeg = if (idx % 3 == 0) -38f else -42f + rng.nextFloat() * 8f,
                speed = 0.4f + rng.nextFloat() * 0.9f,
                outlined = idx % 2 == 0,
                tint = when (idx % 4) {
                    0 -> Color(0xFFFFD166)
                    1 -> Color(0xFFFF7AD9)
                    2 -> Color(0xFF5CF2D6)
                    else -> Color(0xFF061014)
                },
                alpha = if (idx % 2 == 0) 0.34f else 0.28f,
            )
        }
    }

    val triangles = remember {
        val rng = Random(2026)
        List(24) { idx ->
            InnerTriangle(
                xFrac = 0.12f + rng.nextFloat() * 0.76f,
                yFrac = 0.12f + rng.nextFloat() * 0.76f,
                sizeFrac = 0.08f + rng.nextFloat() * 0.14f,
                rotation = rng.nextFloat() * 360f,
                driftSpeed = (if (idx % 2 == 0) 1f else -1f) * (0.4f + rng.nextFloat() * 0.8f),
                alpha = 0.12f + rng.nextFloat() * 0.18f,
                bright = idx % 2 == 0,
            )
        }
    }

    val sparkles = remember {
        val rng = Random(919)
        List(32) { idx ->
            SparkDot(
                xFrac = rng.nextFloat(),
                yStart = rng.nextFloat(),
                radius = 3f + rng.nextFloat() * 7f,
                speed = 0.6f + rng.nextFloat() * 1.1f,
                star = idx % 4 == 0,
                tint = if (idx % 3 == 0) Color.White else if (idx % 3 == 1) Color(0xFFFF9BD2) else NeonSoft,
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        // 1. Shuffled Full-Bleed Cute Anime Girl Background (tap anywhere on backdrop to shuffle)
        Crossfade(
            targetState = girlIndex,
            animationSpec = tween(durationMillis = 520),
            label = "girl_crossfade",
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "Shuffle background anime girl",
                ) {
                    pickNextRandomGirl(playSound = true)
                },
        ) { idx ->
            val girl = GANA_GIRLS[idx]
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(girl.imageRes),
                    contentDescription = "${girl.name} anime backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(kenBurnsScale),
                )
                // Light vignette so cute brown/anime girls shine vividly while keeping HUD legible
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF102A2E).copy(alpha = 0.14f),
                                    Color(0xFF0A1B20).copy(alpha = 0.42f),
                                    Ink.copy(alpha = 0.72f),
                                ),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Ink.copy(alpha = 0.36f),
                                    girl.accent.copy(alpha = 0.06f),
                                    Ink.copy(alpha = 0.72f),
                                ),
                            ),
                        ),
                )
            }
        }

        // 2. Quirky Floating Capsules & Twinkling Sparkles behind everything
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Diagonal floating rounded capsules (osu! backdrop homage)
            capsules.forEach { cap ->
                val yProg = (cap.yOffset + driftPhase * cap.speed) % 1f
                val px = cap.xFrac * size.width
                val py = (1f - yProg) * (size.height + 160f) - 80f
                val w = cap.lengthDp.dp.toPx()
                val h = cap.thicknessDp.dp.toPx()
                rotate(degrees = cap.angleDeg, pivot = Offset(px, py)) {
                    if (cap.outlined) {
                        drawRoundRect(
                            color = cap.tint.copy(alpha = cap.alpha),
                            topLeft = Offset(px - w / 2f, py - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    } else {
                        drawRoundRect(
                            color = cap.tint.copy(alpha = cap.alpha * 0.72f),
                            topLeft = Offset(px - w / 2f, py - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f),
                        )
                    }
                }
            }

            // Drifting starlights & glowing bokeh orbs
            sparkles.forEach { sp ->
                val yProg = (sp.yStart + driftPhase * sp.speed * 1.4f) % 1f
                val px = sp.xFrac * size.width
                val py = (1f - yProg) * size.height
                val r = sp.radius.dp.toPx() * (0.85f + beatKick * 0.35f)
                if (sp.star) {
                    drawFourPointStar(
                        center = Offset(px, py),
                        outerRadius = r * 1.45f,
                        color = sp.tint.copy(alpha = 0.65f),
                    )
                } else {
                    drawCircle(
                        color = sp.tint.copy(alpha = 0.25f),
                        radius = r * 1.4f,
                        center = Offset(px, py),
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.75f),
                        radius = r * 0.45f,
                        center = Offset(px, py),
                    )
                }
            }
        }

        // 3. Adaptive Vertical Layout: Top Bar + Weighted Circle Stage + Bottom Radio & Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Top Edge-to-Edge Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = Ink800.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, currentGirl.accent.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(currentGirl.accent),
                        )
                        Text(
                            text = "#${currentGirl.id.toString().padStart(2, '0')}/10 · ${currentGirl.name}",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                PillBadge(
                    text = "LV.${rank.level} · ${rank.title.uppercase()}",
                    color = rank.accent,
                )
            }

            // 4. Giant Interactive Quirky Pink "Gana Mania!" Circle Stage
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val stageDiameter = min(maxWidth * 0.72f, maxHeight * 0.80f).coerceIn(184.dp, 326.dp)

                // Radial Audio Visualizer Spikes hugging the Giant Circle dead-center
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val circleRadiusPx = stageDiameter.toPx() / 2f
                    val spikeCount = 72
                    val baseR = circleRadiusPx * circleScale + 6.dp.toPx()
                    for (i in 0 until spikeCount) {
                        val angle = (i.toFloat() / spikeCount) * (2f * PI.toFloat())
                        val wave1 = sin(angle * 6f + driftPhase * 2f * PI.toFloat() * 10f)
                        val wave2 = cos(angle * 11f - beatPhase * 2f * PI.toFloat())
                        val amp = (0.35f + 0.65f * ((wave1 * 0.5f + 0.5f) * 0.6f + (wave2 * 0.5f + 0.5f) * 0.4f))
                        val barLen = (8.dp.toPx() + amp * 30.dp.toPx() * (0.55f + beatKick * 0.75f) + shuffleBurst.value * 22.dp.toPx())
                        val cosA = cos(angle)
                        val sinA = sin(angle)
                        val start = Offset(cx + cosA * baseR, cy + sinA * baseR)
                        val end = Offset(cx + cosA * (baseR + barLen), cy + sinA * (baseR + barLen))
                        val spikeColor = when {
                            i % 6 == 0 -> currentGirl.accent.copy(alpha = 0.75f)
                            i % 2 == 0 -> Color(0xFFFF8BC7).copy(alpha = 0.58f)
                            else -> Color.White.copy(alpha = 0.62f)
                        }
                        drawLine(
                            color = spikeColor,
                            start = start,
                            end = end,
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }

                    val activeBeatGlow = if (splashMusicEnabled) beatKick else 0.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Rose.copy(alpha = 0.28f + activeBeatGlow * 0.16f),
                                currentGirl.accent.copy(alpha = 0.12f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = baseR + 54.dp.toPx(),
                        ),
                        radius = baseR + 54.dp.toPx(),
                        center = Offset(cx, cy),
                    )

                    // Expanding Shockwave Ring on Enter
                    if (enterShockwave.value > 0f) {
                        val expand = baseR + enterShockwave.value * 220.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = (1f - enterShockwave.value).coerceIn(0f, 1f)),
                            radius = expand,
                            center = Offset(cx, cy),
                            style = Stroke(width = (10f * (1f - enterShockwave.value)).coerceAtLeast(1f).dp.toPx()),
                        )
                    }
                }

                // Main Hot-Pink Gana Circle Button
                Box(
                    modifier = Modifier
                        .size(stageDiameter)
                        .scale(circleScale)
                        .shadow(
                            elevation = 28.dp,
                            shape = CircleShape,
                            ambientColor = Rose,
                            spotColor = Color(0xFFFF4DA6),
                        )
                        .clip(CircleShape)
                        .clickable(
                            onClickLabel = "Enter Gana Mania",
                        ) {
                            triggerEnterCircle()
                        }
                        .testTag("splash_enter_circle"),
                    contentAlignment = Alignment.Center,
                ) {
                    // Circle Fill + Geometric Triangle Mosaic + Crisp White Border
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        val c = Offset(size.width / 2f, size.height / 2f)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFF75BB),
                                    Color(0xFFEB4E9E),
                                    Color(0xFFD63286),
                                ),
                                center = Offset(c.x - r * 0.2f, c.y - r * 0.2f),
                                radius = r * 1.2f,
                            ),
                            radius = r,
                            center = c,
                        )

                        // Floating internal triangle mosaic
                        triangles.forEach { tri ->
                            val tx = tri.xFrac * size.width
                            val ty = tri.yFrac * size.height
                            val triSide = tri.sizeFrac * size.minDimension
                            val rot = tri.rotation + driftPhase * 360f * tri.driftSpeed
                            rotate(degrees = rot, pivot = Offset(tx, ty)) {
                                val h = triSide * 0.866f
                                val path = Path().apply {
                                    moveTo(tx, ty - h * 0.6f)
                                    lineTo(tx - triSide / 2f, ty + h * 0.4f)
                                    lineTo(tx + triSide / 2f, ty + h * 0.4f)
                                    close()
                                }
                                drawPath(
                                    path = path,
                                    color = if (tri.bright) {
                                        Color(0xFFFF9BD0).copy(alpha = tri.alpha)
                                    } else {
                                        Color(0xFFB31D6C).copy(alpha = tri.alpha)
                                    },
                                )
                            }
                        }

                        // Glossy highlight arc near top-left
                        drawArc(
                            color = Color.White.copy(alpha = 0.24f),
                            startAngle = 205f,
                            sweepAngle = 110f,
                            useCenter = false,
                            topLeft = Offset(16.dp.toPx(), 16.dp.toPx()),
                            size = Size(size.width - 32.dp.toPx(), size.height - 32.dp.toPx()),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Iconic thick crisp white ring border
                        drawCircle(
                            color = Color.White,
                            radius = r - 5.dp.toPx(),
                            center = c,
                            style = Stroke(width = 10.dp.toPx()),
                        )
                    }

                    // Clean Chunky Geometric Rounded Wordmark Inside Circle
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .rotate(wobbleTilt * 0.42f),
                    ) {
                        val isCompactCircle = stageDiameter < 220.dp
                        val wordmarkStyle = TextStyle(
                            fontFamily = CircleMascotFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = if (isCompactCircle) 34.sp else 46.sp,
                            lineHeight = if (isCompactCircle) 34.sp else 44.sp,
                            letterSpacing = (-1.2).sp,
                            textAlign = TextAlign.Center,
                            shadow = Shadow(
                                color = Color(0xFF6E083E).copy(alpha = 0.72f),
                                offset = Offset(0f, 8f),
                                blurRadius = 12f,
                            ),
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = Color.White)) {
                                    append("gana\nmania")
                                }
                                withStyle(SpanStyle(color = Color(0xFFFFF1A8))) {
                                    append("!")
                                }
                            },
                            style = wordmarkStyle,
                        )
                        Spacer(Modifier.height(if (isCompactCircle) 6.dp else 10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.22f))
                                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "TAP TO PLAY",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 1.4.sp,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // 5. Bottom Cute Anime Radio + Girl Controls & Safe Insets Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Live Cute Anime Song Pill
                if (splashTrack != null) {
                    Surface(
                        color = Ink800.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, currentGirl.accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("splash_anime_radio_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onPlaySplashSong(splashTrack) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .scale(if (splashMusicEnabled) 1f + beatKick * 0.14f else 1f)
                                        .clip(CircleShape)
                                        .background(currentGirl.accent.copy(alpha = 0.22f))
                                        .border(1.dp, currentGirl.accent.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = currentGirl.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = splashTrack.title,
                                        fontFamily = ChakraPetchFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${splashTrack.artist} · ${splashTrack.bpmHint} BPM · ${if (splashMusicEnabled) "Tap to play map" else "Muted"}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = currentGirl.accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onToggleSplashMusic,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("splash_music_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (splashMusicEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                        contentDescription = if (splashMusicEnabled) "Mute anime music" else "Play anime music",
                                        tint = if (splashMusicEnabled) NeonSoft else TextSecondary,
                                    )
                                }
                                IconButton(
                                    onClick = onNextSplashSong,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("splash_next_song_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next random anime song",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

            // Girl vibe caption
            Text(
                text = "${currentGirl.name} — ${currentGirl.vibeLine}",
                fontFamily = ChakraPetchFamily,
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alpha(0.95f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = { pickNextRandomGirl(playSound = true) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("splash_shuffle_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = Ink800.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, currentGirl.accent.copy(alpha = 0.72f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Image(
                            painter = painterResource(currentGirl.imageRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.dp, currentGirl.accent, CircleShape),
                        )
                        Spacer(Modifier.width(7.dp))
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle anime girl",
                            tint = currentGirl.accent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Next Girl",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White,
                        )
                    }
                }

                Surface(
                    onClick = { onStartTutorial(girlIndex) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("splash_tutorial_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = Ink800.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, Mint.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = "Touch tutorial",
                            tint = Mint,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Tutorial",
                            fontFamily = ChakraPetchFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Mint,
                        )
                    }
                }
            }

                Text(
                    text = "Tap background to swap girl · Tap circle to enter",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
) {
    val inner = outerRadius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - outerRadius)
        lineTo(center.x + inner, center.y - inner)
        lineTo(center.x + outerRadius, center.y)
        lineTo(center.x + inner, center.y + inner)
        lineTo(center.x, center.y + outerRadius)
        lineTo(center.x - inner, center.y + inner)
        lineTo(center.x - outerRadius, center.y)
        lineTo(center.x - inner, center.y - inner)
        close()
    }
    drawPath(path = path, color = color)
}
