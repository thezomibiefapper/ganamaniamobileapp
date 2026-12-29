package com.example.ui.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.model.HighwayView
import com.example.model.Judge
import com.example.model.LaneColorTheme
import com.example.model.NoteSkin
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Runtime note state: 0 pending, 1 hit, 2 missed, 3 holding, 4 broken hold, 5 completed hold */
class RtNote(
    val lane: Int,
    val time: Double,
    val end: Double?,
    var state: Int = 0,
    var releaseAt: Double? = null,
    var judged: Judge? = null,
)

class RenderPopup(
    val text: String,
    val subText: String?,
    val subColor: Color?,
    val color: Color,
    val t: Double,
    val lane: Int,
)

class LaneFlash(
    var t: Double = -1e9,
    var miss: Boolean = false,
)

class HitParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val born: Double,
    val life: Double,
    val size: Float,
)

class TimingTick(
    val offsetMs: Double,
    val color: Color,
    val t: Double,
)

data class LaneColor(val main: Color, val soft: Color)

private val LC_CYAN = LaneColor(Color(0xFF3FE0FF), Color(0xFFD6FAFF))
private val LC_GOLD = LaneColor(Color(0xFFFFC978), Color(0xFFFFF1DC))
private val LC_ROSE = LaneColor(Color(0xFFFF5FD2), Color(0xFFFFD9F4))
private val LC_VIOLET = LaneColor(Color(0xFFA98BFF), Color(0xFFEBE3FF))
private val LC_MINT = LaneColor(Color(0xFF5CF2D6), Color(0xFFD7FFF7))
private val LC_IVORY = LaneColor(Color(0xFFF1F6FF), Color(0xFFFFFFFF))
private val LC_CORAL = LaneColor(Color(0xFFFF7E6B), Color(0xFFFFE0DB))

fun laneColorsFor(keyCount: Int, theme: LaneColorTheme): List<LaneColor> {
    val isOdd = keyCount % 2 == 1
    val mid = keyCount / 2
    val prismRing = listOf(LC_CYAN, LC_MINT, LC_GOLD, LC_CORAL, LC_ROSE, LC_VIOLET, LC_CYAN, LC_GOLD)
    return List(keyCount) { i ->
        if (theme == LaneColorTheme.PRISM) {
            prismRing[i % prismRing.size]
        } else if (isOdd && i == mid) {
            when (theme) {
                LaneColorTheme.SAKURA, LaneColorTheme.PIANO -> LC_GOLD
                LaneColorTheme.EMERALD -> LC_CYAN
                else -> LC_ROSE
            }
        } else {
            val symIdx = if (i < mid) i else keyCount - 1 - i
            val even = symIdx % 2 == 0
            when (theme) {
                LaneColorTheme.SAKURA -> if (even) LC_ROSE else LC_VIOLET
                LaneColorTheme.PIANO -> if (even) LC_IVORY else LC_CYAN
                LaneColorTheme.EMERALD -> if (even) LC_MINT else LC_GOLD
                else -> if (even) LC_CYAN else LC_GOLD
            }
        }
    }
}

fun godColors(keyCount: Int, nowMs: Double): List<LaneColor> = List(keyCount) { i ->
    val hue = ((nowMs * 0.05 + i * (360.0 / keyCount)) % 360.0).toFloat()
    LaneColor(
        main = Color.hsl(hue, 0.95f, 0.60f),
        soft = Color.hsl(hue, 1.0f, 0.88f),
    )
}

data class PlayfieldLayout(
    val x0: Float,
    val x1: Float,
    val topX0: Float,
    val topX1: Float,
    val y0: Float,
    val y1: Float,
    val boardW: Float,
    val topW: Float,
    val boardH: Float,
    val laneW: Float,
    val hitY: Float,
    val farY: Float,
    val capTop: Float,
    val capH: Float,
    val capW: Float,
    val perspective: Boolean,
    val upscroll: Boolean,
)

fun computePlayfieldLayout(
    width: Float,
    height: Float,
    keyCount: Int,
    highwayView: HighwayView,
    upscroll: Boolean,
    density: Float = 2.75f,
): PlayfieldLayout {
    val d = density.coerceAtLeast(1f)
    val pad = max(3f * d, height * 0.006f)
    val y0 = pad
    val y1 = height - pad
    val boardH = (y1 - y0).coerceAtLeast(120f * d)

    // On portrait phones, give the highway maximum finger width while keeping clean tablet caps
    val maxUsableW = (width - 10f * d).coerceAtLeast(180f)
    val tabletCapW = (360f + keyCount * 38f) * d
    val aspectFactor = 0.56f + keyCount * 0.055f
    val boardW = min(maxUsableW, max(min(maxUsableW, 240f * d), min(boardH * aspectFactor, tabletCapW)))
    val x0 = (width - boardW) / 2f
    val x1 = x0 + boardW
    val laneW = boardW / keyCount

    val perspective = highwayView == HighwayView.PERSPECTIVE && !upscroll
    val topScale = if (perspective) 0.68f else 1.0f
    val topW = boardW * topScale
    val topX0 = (width - topW) / 2f
    val topX1 = topX0 + topW

    // Generous ergonomic thumb/finger pad zone scaled in dp across all screen densities
    val capBand = (height * 0.22f).coerceIn(108f * d, 168f * d)
    val hitY = if (upscroll) y0 + max(56f * d, height * 0.11f) else y1 - capBand
    val farY = if (upscroll) y1 - 8f * d else y0 + 5f * d

    val capFieldTop = if (upscroll) y1 - min(156f * d, height * 0.23f) else hitY + max(8f * d, height * 0.012f)
    val capArea = (y1 - capFieldTop).coerceAtLeast(64f * d)
    val capH = (capArea - 8f * d).coerceIn(72f * d, 148f * d)
    val capTop = capFieldTop + max(0f, (capArea - capH) / 2f)
    val gap = (laneW * 0.09f).coerceIn(2f * d, 8f * d)
    val capW = max(16f * d, laneW - gap)

    return PlayfieldLayout(
        x0 = x0,
        x1 = x1,
        topX0 = topX0,
        topX1 = topX1,
        y0 = y0,
        y1 = y1,
        boardW = boardW,
        topW = topW,
        boardH = boardH,
        laneW = laneW,
        hitY = hitY,
        farY = farY,
        capTop = capTop,
        capH = capH,
        capW = capW,
        perspective = perspective,
        upscroll = upscroll,
    )
}

/** Maps a screen touch point to a lane [0..keyCount-1] within the bottom thumb zone or lower highway, capturing outer bezels cleanly. */
fun hitTestTouchLane(
    x: Float,
    y: Float,
    layout: PlayfieldLayout,
    keyCount: Int,
    density: Float = 2.75f,
): Int? {
    val activeTop = if (layout.upscroll) layout.y0 else (layout.hitY - layout.boardH * 0.34f)
    if (y < activeTop) return null
    val padMargin = 48f * density.coerceAtLeast(1f)
    if (x < layout.x0 - padMargin || x > layout.x1 + padMargin) return null
    val lane = ((x - layout.x0) / layout.laneW).toInt()
    return lane.coerceIn(0, keyCount - 1)
}

private data class DepthProj(val y: Float, val leftX: Float, val width: Float, val scale: Float)

private fun projectDepth(L: PlayfieldLayout, uLinear: Double): DepthProj {
    if (!L.perspective) {
        val y = L.farY + (L.hitY - L.farY) * uLinear.toFloat()
        return DepthProj(y, L.x0, L.boardW, 1f)
    }
    val uClamped = uLinear.coerceIn(-0.15, 1.28)
    val uPersp = if (uClamped >= 0.0) uClamped.pow(1.32) else -(-uClamped).pow(1.32)
    val uF = uPersp.toFloat()
    val y = L.farY + (L.hitY - L.farY) * uF
    val width = L.topW + (L.boardW - L.topW) * uF
    val leftX = (L.x0 + L.x1 - width) / 2f
    val scale = width / L.boardW
    return DepthProj(y, leftX, width, scale)
}

data class FrameSnapshot(
    val nowMs: Double,
    val keyCount: Int,
    val padLabels: List<String>,
    val notes: List<RtNote>,
    val held: BooleanArray,
    val laneFlash: Array<LaneFlash>,
    val popups: List<RenderPopup>,
    val particles: List<HitParticle>,
    val timingTicks: List<TimingTick>,
    val combo: Int,
    val comboPulse: Float,
    val hitFlashMs: Double,
    val hp: Double,
    val approachMs: Double,
    val highwayView: HighwayView,
    val upscroll: Boolean,
    val noteSkin: NoteSkin,
    val laneColorTheme: LaneColorTheme,
    val hiddenMod: Boolean,
    val godMode: Boolean,
    val showTimingBar: Boolean,
    val showPadLabels: Boolean,
    val density: Float = 2.75f,
    val startNoteIndex: Int = 0,
)

class RendererPaints(
    displayTypeface: Typeface?,
    monoTypeface: Typeface?,
) {
    val comboPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(displayTypeface ?: Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
    val comboSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(monoTypeface ?: Typeface.MONOSPACE, Typeface.BOLD)
    }
    val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(displayTypeface ?: Typeface.DEFAULT_BOLD, Typeface.BOLD)
        setShadowLayer(12f, 0f, 2f, Color(0xCC000000).toArgb())
    }
    val subPopupPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(monoTypeface ?: Typeface.MONOSPACE, Typeface.BOLD)
        setShadowLayer(8f, 0f, 1f, Color(0xCC000000).toArgb())
    }
    val padLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(displayTypeface ?: Typeface.DEFAULT_BOLD, Typeface.BOLD)
    }
}

fun DrawScope.drawPlayfield(s: FrameSnapshot, paints: RendererPaints) {
    val w = size.width
    val h = size.height
    if (w < 20f || h < 20f) return

    val d = s.density.coerceAtLeast(1f)
    val k = s.keyCount
    val L = computePlayfieldLayout(w, h, k, s.highwayView, s.upscroll, d)
    val colors = if (s.godMode) godColors(k, s.nowMs) else laneColorsFor(k, s.laneColorTheme)

    val highwayPath = Path().apply {
        if (!L.perspective) {
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    L.x0,
                    L.y0,
                    L.x1,
                    L.y1,
                    CornerRadius(12f * d, 12f * d),
                ),
            )
        } else {
            moveTo(L.topX0, L.farY)
            lineTo(L.topX1, L.farY)
            lineTo(L.x1, L.hitY + 6f * d)
            lineTo(L.x1 + 4f * d, L.y1)
            lineTo(L.x0 - 4f * d, L.y1)
            lineTo(L.x0, L.hitY + 6f * d)
            close()
        }
    }

    // Outer shadow / slab fill
    drawPath(path = highwayPath, color = Color(0xFF04070D).copy(alpha = 0.94f))

    clipPath(highwayPath) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF040810), Color(0xFF070E19), Color(0xFF03060B)),
                startY = L.y0,
                endY = L.y1,
            ),
            topLeft = Offset(0f, L.y0),
            size = Size(w, L.boardH),
        )

        // Lanes + held beams + miss flashes
        for (lane in 0 until k) {
            val color = colors[lane]
            val tL0 = if (L.perspective) L.topX0 + (lane.toFloat() / k) * L.topW else L.x0 + lane * L.laneW
            val tL1 = if (L.perspective) L.topX0 + ((lane + 1).toFloat() / k) * L.topW else L.x0 + (lane + 1) * L.laneW
            val bL0 = L.x0 + lane * L.laneW
            val bL1 = L.x0 + (lane + 1) * L.laneW

            val lanePath = Path().apply {
                moveTo(tL0, L.farY)
                lineTo(tL1, L.farY)
                lineTo(bL1, L.hitY)
                lineTo(bL0, L.hitY)
                close()
            }

            val midAlpha = if (lane % 2 == 0) 0.042f else 0.02f
            drawPath(
                path = lanePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.01f),
                        Color.White.copy(alpha = midAlpha),
                        Color.White.copy(alpha = 0.065f),
                    ),
                    startY = min(L.farY, L.hitY),
                    endY = max(L.farY, L.hitY),
                ),
            )

            if (s.held[lane]) {
                val startY = if (L.upscroll) L.hitY else L.farY
                val endY = if (L.upscroll) L.farY else L.hitY
                val beamColors = if (L.upscroll) {
                    listOf(color.main.copy(alpha = 0.38f), color.main.copy(alpha = 0.12f), Color.Transparent)
                } else {
                    listOf(Color.Transparent, color.main.copy(alpha = 0.12f), color.main.copy(alpha = 0.38f))
                }
                drawPath(
                    path = lanePath,
                    brush = Brush.verticalGradient(beamColors, startY = startY, endY = endY),
                )
            }

            val flash = s.laneFlash[lane]
            if (flash.miss) {
                val age = s.nowMs - flash.t
                if (age in 0.0..230.0) {
                    val a = ((1.0 - age / 230.0) * 0.28).toFloat()
                    drawPath(
                        path = lanePath,
                        brush = Brush.verticalGradient(
                            colors = if (L.upscroll) {
                                listOf(Color(0xFFFF607E).copy(alpha = a), Color.Transparent)
                            } else {
                                listOf(Color.Transparent, Color(0xFFFF607E).copy(alpha = a))
                            },
                            startY = min(L.farY, L.hitY),
                            endY = max(L.farY, L.hitY),
                        ),
                    )
                }
            }
        }

        // Perspective horizon grid lines
        for (frac in listOf(0.25, 0.5, 0.75)) {
            val p = projectDepth(L, frac)
            drawLine(
                color = Color(0xFF96D7FF).copy(alpha = 0.055f),
                start = Offset(p.leftX, p.y),
                end = Offset(p.leftX + p.width, p.y),
                strokeWidth = max(1f, 0.7f * d),
            )
        }

        // Lane dividers
        for (i in 1 until k) {
            val tx = if (L.perspective) L.topX0 + (i.toFloat() / k) * L.topW else L.x0 + i * L.laneW
            val bx = L.x0 + i * L.laneW
            val divPath = Path().apply {
                moveTo(tx, L.farY)
                lineTo(bx, L.hitY)
                lineTo(bx, L.y1)
            }
            drawPath(
                path = divPath,
                color = Color(0xFF96D7FF).copy(alpha = 0.20f),
                style = Stroke(width = max(1f, 0.8f * d)),
            )
        }

        // Hit line glow + core
        val hitPulse = (1.0 - (s.nowMs - s.hitFlashMs) / 220.0).coerceIn(0.0, 1.0).toFloat()
        val glowHalf = 14f * d
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFF3FE0FF).copy(alpha = 0.20f + hitPulse * 0.24f),
                    Color.Transparent,
                ),
                startY = L.hitY - glowHalf,
                endY = L.hitY + glowHalf,
            ),
            topLeft = Offset(L.x0, L.hitY - glowHalf),
            size = Size(L.boardW, glowHalf * 2f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0x883FE0FF), Color(0xFFE6FCFF), Color(0x883FE0FF)),
                startX = L.x0,
                endX = L.x1,
            ),
            topLeft = Offset(L.x0 + 2f * d, L.hitY - 1.5f * d),
            size = Size(L.boardW - 4f * d, 3f * d),
            cornerRadius = CornerRadius(1.5f * d, 1.5f * d),
        )

        // Notes & Holds (O(visible) scan starting from startNoteIndex)
        val approach = max(300.0, s.approachMs)
        val baseNoteH = (L.boardH * 0.021f + 4.5f * d).coerceIn(12f * d, 22f * d)
        val startIdx = s.startNoteIndex.coerceIn(0, s.notes.size)

        for (noteIdx in startIdx until s.notes.size) {
            val n = s.notes[noteIdx]
            if (n.lane !in 0 until k) continue
            val activeHold = n.state == 3 || n.state == 4
            if (n.state != 0 && !activeHold) continue
            val dtHead = n.time - s.nowMs
            if (dtHead > approach + 120.0) break
            if (!activeHold && dtHead < -190.0) continue

            val holdEnd = if (n.end == null) null else if (n.state == 4 && n.releaseAt != null) n.releaseAt else n.end
            if (activeHold && holdEnd != null && holdEnd - s.nowMs < -180.0) continue

            val uHead = 1.0 - dtHead / approach
            val pHead = projectDepth(L, uHead)
            val laneWAtHead = pHead.width / k
            val insetHead = max(3.5f, laneWAtHead * 0.09f)
            val wHead = laneWAtHead - insetHead * 2f
            val cxHead = pHead.leftX + (n.lane + 0.5f) * laneWAtHead
            val hHead = max(8f, baseNoteH * pHead.scale)
            val color = colors[n.lane]
            val hiddenAlpha = if (s.hiddenMod) ((0.86 - uHead) / 0.34).coerceIn(0.0, 1.0).toFloat() else 1f

            if (holdEnd != null) {
                val dtTail = holdEnd - s.nowMs
                val uTail = (1.0 - dtTail / approach).coerceIn(0.0, 1.15)
                val uNear = (if (n.state == 3) 1.0 else uHead).coerceIn(0.0, 1.05)
                if (uNear > uTail + 0.005) {
                    val pTail = projectDepth(L, uTail)
                    val pNear = projectDepth(L, uNear)
                    val wTailBody = (pTail.width / k) * 0.58f
                    val wNearBody = (pNear.width / k) * 0.58f
                    val cxTail = pTail.leftX + (n.lane + 0.5f) * (pTail.width / k)
                    val cxNear = pNear.leftX + (n.lane + 0.5f) * (pNear.width / k)
                    val broken = n.state == 4

                    val ribbonPath = Path().apply {
                        moveTo(cxTail - wTailBody / 2f, pTail.y)
                        lineTo(cxTail + wTailBody / 2f, pTail.y)
                        lineTo(cxNear + wNearBody / 2f, pNear.y)
                        lineTo(cxNear - wNearBody / 2f, pNear.y)
                        close()
                    }
                    drawPath(
                        path = ribbonPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                color.soft.copy(alpha = (if (broken) 0.08f else 0.16f) * hiddenAlpha),
                                color.soft.copy(alpha = (if (broken) 0.18f else 0.46f) * hiddenAlpha),
                            ),
                            startY = min(pTail.y, pNear.y),
                            endY = max(pTail.y, pNear.y),
                        ),
                    )
                    drawPath(
                        path = ribbonPath,
                        color = color.main.copy(alpha = (if (broken) 0.24f else 0.6f) * hiddenAlpha),
                        style = Stroke(width = 1.6f),
                    )
                    drawLine(
                        color = color.soft.copy(alpha = (if (broken) 0.10f else 0.34f) * hiddenAlpha),
                        start = Offset(cxTail, pTail.y),
                        end = Offset(cxNear, pNear.y),
                        strokeWidth = max(2f, wNearBody * 0.16f),
                    )
                    if (uTail > 0.01 && uTail < 1.0) {
                        drawNoteHead(
                            skin = NoteSkin.BARS,
                            cx = cxTail,
                            cy = pTail.y,
                            w = wTailBody * 1.08f,
                            h = max(7f, hHead * 0.68f),
                            color = color,
                            alpha = (if (broken) 0.45f else 0.92f) * hiddenAlpha,
                        )
                    }
                }
                if (uHead in -0.02..1.08) {
                    val clampedHead = if (n.state == 3) projectDepth(L, 1.0) else pHead
                    val headCx = clampedHead.leftX + (n.lane + 0.5f) * (clampedHead.width / k)
                    val headW = (clampedHead.width / k) * 0.82f
                    drawNoteHead(
                        skin = s.noteSkin,
                        cx = headCx,
                        cy = clampedHead.y,
                        w = headW,
                        h = max(9f, baseNoteH * clampedHead.scale),
                        color = color,
                        alpha = (if (n.state == 4) 0.55f else 1f) * hiddenAlpha,
                    )
                }
            } else if (uHead in -0.02..1.12) {
                drawNoteHead(s.noteSkin, cxHead, pHead.y, wHead, hHead, color, hiddenAlpha)
            }
        }

        // Far horizon fade
        if (!L.upscroll) {
            val fadeH = 44f * d
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xF2040810), Color(0x66040810), Color.Transparent),
                    startY = L.farY,
                    endY = L.farY + fadeH,
                ),
                topLeft = Offset(0f, L.farY),
                size = Size(w, fadeH),
            )
        }

        // Lead-in 3-2-1 Countdown Ring before the first beats drop
        if (s.nowMs >= 0.0 && s.nowMs < 1850.0) {
            val cy = if (L.upscroll) L.y0 + L.boardH * 0.56f else L.y0 + L.boardH * 0.28f
            val stepFrac = (s.nowMs % 550.0) / 550.0
            val label = when {
                s.nowMs < 550.0 -> "3"
                s.nowMs < 1100.0 -> "2"
                s.nowMs < 1650.0 -> "1"
                else -> "GO"
            }
            val pulseScale = (1.18f - stepFrac.toFloat() * 0.22f)
            val fontPx = (44f * d * pulseScale)
            val alpha = if (s.nowMs > 1650.0) (1.0 - (s.nowMs - 1650.0) / 200.0).toFloat().coerceIn(0f, 1f) else 0.92f
            paints.comboPaint.textSize = fontPx
            paints.comboPaint.color = Color(0xFF9DF1FF).copy(alpha = alpha).toArgb()
            paints.comboPaint.setShadowLayer(12f * d, 0f, 0f, Color(0x883FE0FF).toArgb())
            drawContext.canvas.nativeCanvas.drawText(label, w / 2f, cy, paints.comboPaint)
        } else if (s.combo >= 3) {
            // Ghosted Combo Readout
            val cx = w / 2f
            val cy = if (L.upscroll) L.y0 + L.boardH * 0.58f else L.y0 + L.boardH * 0.24f
            val scale = 1f + s.comboPulse * 0.1f
            val fontPx = (L.boardW * 0.18f).coerceIn(36f * d, 68f * d) * scale
            paints.comboPaint.textSize = fontPx
            paints.comboPaint.color = Color.White.copy(alpha = 0.86f).toArgb()
            paints.comboPaint.setShadowLayer(12f * d, 0f, 0f, Color(0x703FE0FF).toArgb())
            drawContext.canvas.nativeCanvas.drawText(s.combo.toString(), cx, cy, paints.comboPaint)

            paints.comboSubPaint.textSize = 11f * d
            paints.comboSubPaint.color = Color(0x88A0D7F0).toArgb()
            drawContext.canvas.nativeCanvas.drawText("COMBO", cx, cy + fontPx * 0.42f, paints.comboSubPaint)
        }

        // Receptors on Hit Line
        val receptorGap = (L.laneW * 0.14f).coerceIn(3f * d, 10f * d)
        val rw = max(14f * d, L.laneW - receptorGap)
        val rh = (L.laneW * 0.36f).coerceIn(22f * d, 36f * d)
        val recRad = 6f * d
        for (lane in 0 until k) {
            val cx = L.x0 + (lane + 0.5f) * L.laneW
            val color = colors[lane]
            val pressed = s.held[lane]
            val rx = cx - rw / 2f
            val ry = L.hitY - rh / 2f

            drawRoundRect(
                color = if (pressed) color.main.copy(alpha = 0.36f) else Color(0xE0050A11),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(recRad, recRad),
            )
            drawRoundRect(
                color = color.main.copy(alpha = if (pressed) 0.96f else 0.42f),
                topLeft = Offset(rx, ry),
                size = Size(rw, rh),
                cornerRadius = CornerRadius(recRad, recRad),
                style = Stroke(width = if (pressed) 2f * d else 1f * d),
            )

            val flash = s.laneFlash[lane]
            if (!flash.miss) {
                val age = s.nowMs - flash.t
                if (age in 0.0..200.0) {
                    val a = (1.0 - age / 200.0).toFloat()
                    drawRoundRect(
                        color = Color.White.copy(alpha = a * 0.38f),
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(recRad, recRad),
                    )
                    val exp = (age * 0.025f * d).toFloat()
                    drawRoundRect(
                        color = color.main.copy(alpha = a * 0.85f),
                        topLeft = Offset(rx - 2f * d - exp, ry - 2f * d),
                        size = Size(rw + 4f * d + exp * 2f, rh + 4f * d),
                        cornerRadius = CornerRadius(recRad + 2f * d, recRad + 2f * d),
                        style = Stroke(width = 1.6f * d),
                    )
                }
            }

            drawRoundRect(
                color = color.main.copy(alpha = if (pressed) 1f else 0.78f),
                topLeft = Offset(cx - rw * 0.22f, ry + rh - 5f * d),
                size = Size(rw * 0.44f, 2.5f * d),
                cornerRadius = CornerRadius(1.25f * d, 1.25f * d),
            )
        }

        // Tactile Touch Keycaps (Ergonomic Phone Finger Pads)
        val capRad = 10f * d
        for (lane in 0 until k) {
            val color = colors[lane]
            val pressed = s.held[lane]
            val cw = L.capW
            val ch = L.capH
            val cx = L.x0 + lane * L.laneW + (L.laneW - cw) / 2f
            val cy = L.capTop + (if (pressed) 2.5f * d else 0f)

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (pressed) {
                        listOf(color.main.copy(alpha = 0.48f), color.main.copy(alpha = 0.26f), color.main.copy(alpha = 0.14f))
                    } else {
                        listOf(Color(0xFF17263A), Color(0xFF0C1523), Color(0xFF060A12))
                    },
                    startY = cy,
                    endY = cy + ch,
                ),
                topLeft = Offset(cx, cy),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(capRad, capRad),
            )
            drawRoundRect(
                color = if (pressed) color.main.copy(alpha = 0.98f) else color.main.copy(alpha = 0.26f),
                topLeft = Offset(cx, cy),
                size = Size(cw, ch),
                cornerRadius = CornerRadius(capRad, capRad),
                style = Stroke(width = if (pressed) 2f * d else 1f * d),
            )

            // Bottom glowing LED strip on each finger pad
            drawRoundRect(
                color = color.main.copy(alpha = if (pressed) 1f else 0.85f),
                topLeft = Offset(cx + cw * 0.20f, cy + ch - 10f * d),
                size = Size(cw * 0.60f, 3f * d),
                cornerRadius = CornerRadius(1.5f * d, 1.5f * d),
            )

            if (s.showPadLabels && lane < s.padLabels.size) {
                val label = s.padLabels[lane]
                val fontPx = (min(ch * 0.34f, cw * 0.44f)).coerceIn(13f * d, 22f * d)
                paints.padLabelPaint.textSize = fontPx
                paints.padLabelPaint.color = (if (pressed) Color.White else color.soft.copy(alpha = 0.88f)).toArgb()
                if (pressed) {
                    paints.padLabelPaint.setShadowLayer(8f * d, 0f, 0f, color.main.toArgb())
                } else {
                    paints.padLabelPaint.clearShadowLayer()
                }
                drawContext.canvas.nativeCanvas.drawText(label, cx + cw / 2f, cy + ch * 0.46f + fontPx * 0.32f, paints.padLabelPaint)
            }
        }

        // Hit Particles
        for (pt in s.particles) {
            val age = s.nowMs - pt.born
            if (age < 0.0 || age > pt.life) continue
            val prog = (age / pt.life).toFloat()
            val sec = (age / 1000.0).toFloat()
            val px = pt.x + pt.vx * sec
            val py = pt.y + pt.vy * sec + (0.00022 * d * age * age).toFloat()
            val alpha = (1f - prog) * 0.9f
            drawCircle(
                color = pt.color.copy(alpha = alpha),
                radius = max(1.5f * d, pt.size * d * 0.4f * (1f - prog * 0.5f)),
                center = Offset(px, py),
            )
        }

        // Judgement Popups + FAST/SLOW
        for (p in s.popups) {
            val age = s.nowMs - p.t
            if (age !in 0.0..540.0) continue
            val prog = (age / 540.0).toFloat()
            val alpha = (1f - prog * prog).coerceIn(0f, 1f)
            val px = L.x0 + (p.lane.coerceIn(0, k - 1) + 0.5f) * L.laneW
            val dir = if (L.upscroll) 1f else -1f
            val py = L.hitY + dir * (48f * d + prog * 18f * d)
            val fontPx = (L.laneW * 0.25f).coerceIn(13f * d, 20f * d)
            paints.popupPaint.textSize = fontPx
            paints.popupPaint.color = p.color.copy(alpha = alpha).toArgb()
            drawContext.canvas.nativeCanvas.drawText(p.text, px, py, paints.popupPaint)

            if (p.subText != null) {
                paints.subPopupPaint.textSize = 10f * d
                paints.subPopupPaint.color = (p.subColor ?: Color(0xFF9DF1FF)).copy(alpha = alpha).toArgb()
                drawContext.canvas.nativeCanvas.drawText(p.subText, px, py + dir * 15f * d, paints.subPopupPaint)
            }
        }

        // Live Millisecond Hit-Error Scatter Bar
        if (s.showTimingBar) {
            val barW = min(210f * d, L.boardW * 0.65f)
            val barX = w / 2f - barW / 2f
            val barY = if (L.upscroll) L.hitY + 30f * d else L.hitY - 32f * d

            drawRoundRect(
                color = Color(0xAE050A12),
                topLeft = Offset(barX, barY - 3f * d),
                size = Size(barW, 6f * d),
                cornerRadius = CornerRadius(3f * d, 3f * d),
            )
            val perfW = barW * (38f / 150f)
            drawRoundRect(
                color = Color(0x383FE0FF),
                topLeft = Offset(w / 2f - perfW / 2f, barY - 2f * d),
                size = Size(perfW, 4f * d),
                cornerRadius = CornerRadius(2f * d, 2f * d),
            )
            drawRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(w / 2f - 0.8f * d, barY - 5f * d),
                size = Size(1.6f * d, 10f * d),
            )

            for (tick in s.timingTicks) {
                val age = s.nowMs - tick.t
                if (age !in 0.0..2600.0) continue
                val alpha = (1.0 - age / 2600.0).coerceIn(0.12, 0.95).toFloat()
                val norm = (tick.offsetMs / 140.0).coerceIn(-1.0, 1.0).toFloat()
                val tx = w / 2f + norm * (barW / 2f - 2f * d)
                drawRoundRect(
                    color = tick.color.copy(alpha = alpha),
                    topLeft = Offset(tx - 1f * d, barY - 4f * d),
                    size = Size(2f * d, 8f * d),
                    cornerRadius = CornerRadius(1f * d, 1f * d),
                )
            }
        }

        // GOD MODE strobe crown
        if (s.godMode) {
            val hue = ((s.nowMs * 0.12) % 360.0).toFloat()
            val c = Color.hsl(hue, 1f, 0.7f)
            val crownH = 36f * d
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(c.copy(alpha = 0.45f), Color.Transparent),
                    startY = L.farY,
                    endY = L.farY + crownH,
                ),
                topLeft = Offset(L.x0 - 4f * d, L.farY - 3f * d),
                size = Size(L.boardW + 8f * d, crownH),
            )
        }
    }

    // Outer glowing slab rim
    drawPath(
        path = highwayPath,
        color = if (s.godMode) Color.White.copy(alpha = 0.85f) else Color(0x883FE0FF),
        style = Stroke(width = if (s.godMode) 2f * d else 1.2f * d),
    )

    // Right-edge HP Groove Gauge Rail
    val gaugeH = min(210f * d, (L.y1 - L.y0) * 0.42f)
    val gaugeW = 4.5f * d
    val gx = min(w - 6f * d, L.x1 + 4f * d)
    val gy = L.hitY - gaugeH
    if (gx + gaugeW <= w - 1f && gy > L.y0) {
        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            topLeft = Offset(gx, gy),
            size = Size(gaugeW, gaugeH),
            cornerRadius = CornerRadius(2.5f * d, 2.5f * d),
        )
        val hpFrac = (s.hp / 100.0).coerceIn(0.0, 1.0).toFloat()
        val fillH = gaugeH * hpFrac
        if (fillH > 2f) {
            val hpColor = when {
                s.hp > 55 -> Color(0xFF3FE0FF)
                s.hp > 25 -> Color(0xFFFFC978)
                else -> Color(0xFFFF5F87)
            }
            drawRoundRect(
                color = hpColor,
                topLeft = Offset(gx, gy + gaugeH - fillH),
                size = Size(gaugeW, fillH),
                cornerRadius = CornerRadius(2.5f * d, 2.5f * d),
            )
        }
    }
}

private fun DrawScope.drawNoteHead(
    skin: NoteSkin,
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    color: LaneColor,
    alpha: Float,
) {
    if (alpha <= 0.01f || w <= 3f) return
    when (skin) {
        NoteSkin.ORBS -> {
            val r = max(8f, min(w * 0.36f, h * 1.35f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = alpha), color.main.copy(alpha = alpha), color.main.copy(alpha = 0.82f * alpha)),
                    center = Offset(cx - r * 0.2f, cy - r * 0.2f),
                    radius = r * 1.1f,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
        }
        NoteSkin.GEMS -> {
            val rx = w * 0.44f
            val ry = max(10f, h * 0.9f)
            val gemPath = Path().apply {
                moveTo(cx, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
            drawPath(
                path = gemPath,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = alpha), color.main.copy(alpha = alpha), color.main.copy(alpha = 0.8f * alpha)),
                    startY = cy - ry,
                    endY = cy + ry,
                ),
            )
        }
        NoteSkin.PIANO -> {
            val ph = max(16f, h * 1.35f)
            val top = cy - ph / 2f
            val left = cx - w / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = alpha), color.soft.copy(alpha = alpha), color.main.copy(alpha = alpha)),
                    startY = top,
                    endY = top + ph,
                ),
                topLeft = Offset(left, top),
                size = Size(w, ph),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = color.main.copy(alpha = 0.9f * alpha),
                topLeft = Offset(left + 3f, top + ph - 6f),
                size = Size(w - 6f, 4f),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
        NoteSkin.BARS -> {
            val left = cx - w / 2f
            val top = cy - h / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(color.soft.copy(alpha = alpha), color.main.copy(alpha = alpha), color.main.copy(alpha = 0.84f * alpha)),
                    startY = top,
                    endY = top + h,
                ),
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f * alpha),
                topLeft = Offset(left + w * 0.14f, top + 2f),
                size = Size(w * 0.72f, max(2f, h * 0.20f)),
                cornerRadius = CornerRadius(3f, 3f),
            )
        }
    }
}
