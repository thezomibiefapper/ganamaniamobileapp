package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.model.Difficulty
import com.example.model.PlaybackKind
import com.example.model.Track
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ChakraPetchFamily
import com.example.ui.theme.Gold
import com.example.ui.theme.Ink
import com.example.ui.theme.Ink700
import com.example.ui.theme.Ink800
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.Neon
import com.example.ui.theme.NeonSoft
import com.example.ui.theme.TextSecondary

fun padLabelsFor(keyCount: Int): List<String> =
    List(keyCount.coerceIn(3, 8)) { idx -> "${idx + 1}" }

@Composable
fun LogoMark(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension / 64f
        val cyan = Neon
        val gold = Gold

        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color(0xFF0D1725), Color(0xFF05080E))),
            topLeft = Offset(3f * s, 3f * s),
            size = Size(58f * s, 58f * s),
            cornerRadius = CornerRadius(17f * s, 17f * s),
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color(0xFF8BE6FF).copy(alpha = 0.85f), Color(0xFF8BE6FF).copy(alpha = 0.22f)),
                start = Offset(10f * s, 4f * s),
                end = Offset(54f * s, 60f * s),
            ),
            topLeft = Offset(3f * s, 3f * s),
            size = Size(58f * s, 58f * s),
            cornerRadius = CornerRadius(17f * s, 17f * s),
            style = Stroke(width = 2.4f * s),
        )

        val gutterXs = listOf(12f, 22.5f, 33f, 43.5f)
        for (gx in gutterXs) {
            drawRoundRect(
                color = Color.White.copy(alpha = 0.06f),
                topLeft = Offset(gx * s, 13f * s),
                size = Size(8f * s, 34f * s),
                cornerRadius = CornerRadius(4f * s, 4f * s),
            )
        }

        val tiles = listOf(
            Triple(13.2f, 30f, 11f to cyan),
            Triple(23.7f, 18f, 11f to gold),
            Triple(34.2f, 24.5f, 11f to cyan),
            Triple(44.7f, 15f, 14f to gold),
        )
        for ((tx, ty, hCol) in tiles) {
            drawRoundRect(
                color = hCol.second,
                topLeft = Offset(tx * s, ty * s),
                size = Size(5.6f * s, hCol.first * s),
                cornerRadius = CornerRadius(2.8f * s, 2.8f * s),
            )
        }

        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(cyan.copy(alpha = 0.25f), cyan, cyan.copy(alpha = 0.25f)),
                startX = 11f * s,
                endX = 53f * s,
            ),
            topLeft = Offset(11f * s, 48.4f * s),
            size = Size(42f * s, 3.2f * s),
            cornerRadius = CornerRadius(1.6f * s, 1.6f * s),
        )

        drawRoundRect(
            color = gold.copy(alpha = 0.78f),
            topLeft = Offset(13f * s, 53.2f * s),
            size = Size(38f * s, 2.6f * s),
            cornerRadius = CornerRadius(1.3f * s, 1.3f * s),
        )
    }
}

@Composable
fun LogoWordmark(compact: Boolean = false, modifier: Modifier = Modifier) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = Color.White)) {
                append("GANA ")
            }
            withStyle(SpanStyle(color = Neon)) {
                append("MANIA")
            }
        },
        fontFamily = ChakraPetchFamily,
        fontWeight = FontWeight.Bold,
        fontSize = if (compact) 16.sp else 19.sp,
        letterSpacing = 2.sp,
        modifier = modifier,
    )
}

@Composable
fun CoverArt(
    track: Track,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Ink700)
            .border(1.dp, BorderSubtle, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (track.artUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(track.artUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "${track.title} artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    SceneFallbackArt(track = track)
                },
                loading = {
                    SceneFallbackArt(track = track)
                },
            )
        } else {
            SceneFallbackArt(track = track)
        }
    }
}

@Composable
private fun SceneFallbackArt(track: Track) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(track.vibe.imageRes),
            contentDescription = "${track.title} backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Ink.copy(alpha = 0.25f),
                            track.vibe.accent.copy(alpha = 0.25f),
                            Ink.copy(alpha = 0.65f),
                        ),
                    ),
                ),
        )
        val icon = if (track.playbackKind == PlaybackKind.SYNTH) Icons.Rounded.GraphicEq else Icons.Rounded.Audiotrack
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Ink.copy(alpha = 0.68f))
                .border(1.dp, track.vibe.accent.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = track.vibe.accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
fun DifficultyChip(
    difficulty: Difficulty,
    keyCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = difficulty.accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, difficulty.accent.copy(alpha = 0.48f)),
    ) {
        val text = if (keyCount != null) "${difficulty.gameKey} · ${keyCount}K" else "${difficulty.gameKey} · ${difficulty.label}"
        Text(
            text = text,
            color = difficulty.accent,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSubtle,
    containerColor: Color = Ink800.copy(alpha = 0.88f),
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = RoundedCornerShape(cornerRadius),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun EyebrowLabel(text: String, color: Color = NeonSoft, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = text.uppercase(),
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.8.sp,
            color = color,
        )
    }
}

@Composable
fun SectionHeader(
    eyebrow: String,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        EyebrowLabel(text = eyebrow)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
        }
    }
}

@Composable
fun PillBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.42f)),
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
