package com.platen.journal.ui.typewriter

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.journal.data.local.CapsuleSkin
import com.platen.journal.data.local.PaperTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

@Composable
fun TypewriterMachineCanvas(
    text: String,
    selectionIndex: Int,
    strikeTrigger: Long,
    paperTheme: PaperTheme,
    capsuleSkin: CapsuleSkin,
    lampLight: Float,
    lampSpread: Float,
    lampReach: Float,
    onPaperTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSizePx = with(density) { 18.sp.toPx() }
    val lineHeightPx = with(density) { 29.dp.toPx() }
    val horizontalPaddingPx = with(density) { 28.dp.toPx() }

    val textPaint = remember(fontSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = fontSizePx
        }
    }
    val bleedPaint = remember(fontSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.MONOSPACE
            textSize = fontSizePx
        }
    }
    val charAdvance = remember(textPaint) { textPaint.measureText("M").coerceAtLeast(10f) }

    // Hammer strike animation (snaps up and springs back)
    val hammerAnim = remember { Animatable(0f) }
    LaunchedEffect(strikeTrigger) {
        if (strikeTrigger > 0L) {
            hammerAnim.snapTo(0f)
            hammerAnim.animateTo(1f, animationSpec = tween(durationMillis = 22))
            hammerAnim.animateTo(0f, animationSpec = spring(stiffness = Spring.StiffnessHigh))
        }
    }

    // Deterministic paper fiber flecks
    val grainDots = remember {
        val rng = Random(1337)
        List(220) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.5f + rng.nextFloat() * 1.4f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { onPaperTap() }
            }
    ) {
        // Precompute layout for smooth capsule spring
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Empty pass to read size? No, we compute inside Canvas directly,
            // and animate capsule X via Animatable/state if needed.
        }

        val capsuleTargetX = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val animatedCapsuleX by animateFloatAsState(
            targetValue = capsuleTargetX.floatValue,
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = 460f
            ),
            label = "capsule_x"
        )

        val scrollTargetLine = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
        val animatedScrollLine by animateFloatAsState(
            targetValue = scrollTargetLine.floatValue,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = 320f
            ),
            label = "platen_scroll"
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val usableWidth = (w - horizontalPaddingPx * 2).coerceAtLeast(charAdvance * 16)
            val maxCols = (usableWidth / charAdvance).toInt().coerceIn(18, 42)
            val docLayout = TypewriterLayoutEngine.layout(text, selectionIndex, maxCols)

            val railY = h * 0.70f
            val activeBaselineY = railY - 34.dp.toPx()

            capsuleTargetX.floatValue = (horizontalPaddingPx + docLayout.cursorCol * charAdvance)
                .coerceIn(horizontalPaddingPx, w - horizontalPaddingPx)
            scrollTargetLine.floatValue = docLayout.cursorLine.toFloat()

            val paperRadius = 28.dp.toPx()
            val paperPath = Path().apply {
                moveTo(0f, paperRadius)
                quadraticTo(0f, 0f, paperRadius, 0f)
                lineTo(w - paperRadius, 0f)
                quadraticTo(w, 0f, w, paperRadius)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            clipPath(paperPath) {
                // 1. Paper Base
                val paperBg = if (paperTheme == PaperTheme.DAY) {
                    Color(0xFFF5F1E8)
                } else {
                    Color(0xFF1A1A19)
                }
                drawRect(color = paperBg)

                // 2. Subtle paper fiber flecks
                val fleckColor = if (paperTheme == PaperTheme.DAY) {
                    Color(0x185C5244)
                } else {
                    Color(0x14FFFFFF)
                }
                for ((nx, ny, r) in grainDots) {
                    drawCircle(
                        color = fleckColor,
                        radius = r,
                        center = Offset(nx * w, ny * h)
                    )
                }

                // 3. Night Mode Volumetric Spotlight (originates at capsule top)
                if (paperTheme == PaperTheme.NIGHT) {
                    drawVolumetricSpotlight(
                        origin = Offset(animatedCapsuleX, railY - 12.dp.toPx()),
                        canvasSize = size,
                        light = lampLight,
                        spread = lampSpread,
                        reach = lampReach
                    )
                }

                // 4. Ghosted prompt when sheet is empty
                if (text.isEmpty()) {
                    val promptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = Typeface.MONOSPACE
                        textSize = fontSizePx
                        color = if (paperTheme == PaperTheme.DAY) {
                            Color(0x554A443C).toArgb()
                        } else {
                            Color(0x66EAE4D7).toArgb()
                        }
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        "Begin here.",
                        horizontalPaddingPx,
                        activeBaselineY,
                        promptPaint
                    )
                }

                // 5. Typed Lines with Image-3 Ink Spilling & Mechanical Uncertainty
                val baseInk = if (paperTheme == PaperTheme.DAY) {
                    Color(0xFF1F1D1A)
                } else {
                    Color(0xFFEBE5D8)
                }

                for (lineIndex in docLayout.lines.indices) {
                    val lineOffset = lineIndex - animatedScrollLine
                    val baselineY = activeBaselineY + lineOffset * lineHeightPx
                    if (baselineY < -lineHeightPx || baselineY > railY - 8.dp.toPx()) continue

                    val lineText = docLayout.lines[lineIndex].text
                    drawInkedTypewriterLine(
                        line = lineText,
                        lineIndex = lineIndex,
                        startX = horizontalPaddingPx,
                        baselineY = baselineY,
                        charAdvance = charAdvance,
                        baseInkColor = baseInk,
                        isNight = paperTheme == PaperTheme.NIGHT,
                        lightOriginX = animatedCapsuleX,
                        lightOriginY = railY,
                        lampLight = lampLight,
                        textPaint = textPaint,
                        bleedPaint = bleedPaint
                    )
                }

                // 6. Brushed Steel Horizontal Rail
                drawSteelRail(railY, w)

                // 7. T-Shaped Striker Hammer + Print-Head Capsule
                drawCapsuleAndHammer(
                    centerX = animatedCapsuleX,
                    railY = railY,
                    hammerExtension = hammerAnim.value,
                    skin = capsuleSkin,
                    isNearMargin = docLayout.isNearMargin,
                    isAtMargin = docLayout.isAtMargin
                )
            }
        }
    }
}

private fun DrawScope.drawVolumetricSpotlight(
    origin: Offset,
    canvasSize: Size,
    light: Float,
    spread: Float,
    reach: Float
) {
    val w = canvasSize.width
    val intensity = (0.75f + light * 0.25f).coerceIn(0.6f, 1.0f)

    // 1. Wide soft atmospheric wash — zero hard edges
    val outerCenter = Offset(origin.x, origin.y - 52.dp.toPx())
    val outerRadius = w * 1.05f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFE3AD).copy(alpha = 0.26f * intensity),
                0.35f to Color(0xFFD9A15B).copy(alpha = 0.13f * intensity),
                0.70f to Color(0xFF8A5F32).copy(alpha = 0.04f * intensity),
                1.0f to Color.Transparent
            ),
            center = outerCenter,
            radius = outerRadius
        ),
        radius = outerRadius,
        center = outerCenter
    )

    // 2. Soft upward-reaching warm beam (elliptical radial, no hard edges)
    val midCenter = Offset(origin.x, origin.y - 84.dp.toPx())
    val midRadius = w * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFF0CF).copy(alpha = 0.22f * intensity),
                0.45f to Color(0xFFE7B774).copy(alpha = 0.09f * intensity),
                1.0f to Color.Transparent
            ),
            center = midCenter,
            radius = midRadius
        ),
        radius = midRadius,
        center = midCenter
    )

    // 3. Bright warm filament core right above the capsule lamp
    val coreCenter = Offset(origin.x, origin.y - 8.dp.toPx())
    val coreRadius = 56.dp.toPx()
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFFFFF8E8).copy(alpha = 0.52f * intensity),
                0.45f to Color(0xFFFFE0A6).copy(alpha = 0.20f * intensity),
                1.0f to Color.Transparent
            ),
            center = coreCenter,
            radius = coreRadius
        ),
        radius = coreRadius,
        center = coreCenter
    )
}

private fun DrawScope.drawInkedTypewriterLine(
    line: String,
    lineIndex: Int,
    startX: Float,
    baselineY: Float,
    charAdvance: Float,
    baseInkColor: Color,
    isNight: Boolean,
    lightOriginX: Float,
    lightOriginY: Float,
    lampLight: Float,
    textPaint: Paint,
    bleedPaint: Paint
) {
    val canvas = drawContext.canvas.nativeCanvas
    val bleedRadius = 0.65.dp.toPx()
    val jitterYMax = 0.45.dp.toPx()
    val jitterXMax = 0.22.dp.toPx()

    for (col in line.indices) {
        val ch = line[col]
        if (ch == ' ') continue

        val hash = abs((lineIndex * 73856093 xor col * 19349663 xor ch.code * 83492791))
        val density = 0.68f + (hash % 33) / 100f // 0.68..1.00
        val dy = (((hash ushr 4) % 9) - 4) / 4f * jitterYMax
        val dx = (((hash ushr 8) % 5) - 2) / 2f * jitterXMax
        val angleDeg = (((hash ushr 12) % 7) - 3) * 0.22f

        val charX = startX + col * charAdvance + dx
        val charY = baselineY + dy

        val spotlightBoost = if (isNight) {
            val dist = kotlin.math.hypot(charX - lightOriginX, (charY - lightOriginY) * 0.65f)
            val falloff = (1f - (dist / (size.width * 0.85f))).coerceIn(0.22f, 1f)
            (falloff * (0.65f + lampLight * 0.35f)).coerceIn(0.20f, 1f)
        } else {
            1f
        }

        val finalAlpha = (density * spotlightBoost).coerceIn(0.18f, 1f)

        canvas.save()
        canvas.rotate(angleDeg, charX + charAdvance * 0.4f, charY)

        // Ink spill / bleed halo on heavier strikes
        if (density > 0.82f) {
            bleedPaint.color = baseInkColor.copy(alpha = finalAlpha * 0.22f).toArgb()
            canvas.drawText(ch.toString(), charX - bleedRadius * 0.5f, charY + bleedRadius * 0.4f, bleedPaint)
            canvas.drawText(ch.toString(), charX + bleedRadius * 0.4f, charY - bleedRadius * 0.3f, bleedPaint)
        }

        textPaint.color = baseInkColor.copy(alpha = finalAlpha).toArgb()
        canvas.drawText(ch.toString(), charX, charY, textPaint)
        canvas.restore()
    }
}

private fun DrawScope.drawSteelRail(railY: Float, width: Float) {
    val railHeight = 14.dp.toPx()
    val top = railY - railHeight / 2f

    // Subtle drop shadow under rail
    drawRect(
        color = Color(0x30000000),
        topLeft = Offset(0f, top + 3.dp.toPx()),
        size = Size(width, railHeight)
    )

    // Brushed metallic cylinder gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF4F5459),
                Color(0xFF70767D),
                Color(0xFF2B2F33),
                Color(0xFF17191C)
            ),
            startY = top,
            endY = top + railHeight
        ),
        topLeft = Offset(0f, top),
        size = Size(width, railHeight)
    )

    // Rubberized end caps
    val capW = 14.dp.toPx()
    val capH = 20.dp.toPx()
    val capTop = railY - capH / 2f
    drawRoundRect(
        color = Color(0xFF1C1D1F),
        topLeft = Offset(-2.dp.toPx(), capTop),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
    drawRoundRect(
        color = Color(0xFF1C1D1F),
        topLeft = Offset(width - capW + 2.dp.toPx(), capTop),
        size = Size(capW, capH),
        cornerRadius = CornerRadius(4.dp.toPx())
    )
}

private fun DrawScope.drawCapsuleAndHammer(
    centerX: Float,
    railY: Float,
    hammerExtension: Float,
    skin: CapsuleSkin,
    isNearMargin: Boolean,
    isAtMargin: Boolean
) {
    val capsuleW = 84.dp.toPx()
    val capsuleH = 38.dp.toPx()
    val left = centerX - capsuleW / 2f
    val top = railY - capsuleH / 2f

    // 1. T-Shaped Striker Hammer emerging from top slot
    val restStem = 11.dp.toPx()
    val strikeTravel = 14.dp.toPx() * hammerExtension
    val stemHeight = restStem + strikeTravel
    val stemW = 4.dp.toPx()
    val headW = 18.dp.toPx()
    val headH = 4.5.dp.toPx()

    val hammerBaseY = top + 2.dp.toPx()
    val hammerTopY = hammerBaseY - stemHeight

    drawRect(
        color = Color(0xFFB4B8BC),
        topLeft = Offset(centerX - stemW / 2f, hammerTopY),
        size = Size(stemW, stemHeight)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2B2E31), Color(0xFF696E73), Color(0xFF222528)),
            startY = hammerTopY - headH / 2f,
            endY = hammerTopY + headH / 2f
        ),
        topLeft = Offset(centerX - headW / 2f, hammerTopY - headH / 2f),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(2.dp.toPx())
    )

    // 2. Capsule Shadow
    drawRoundRect(
        color = Color(0x42000000),
        topLeft = Offset(left + 1.dp.toPx(), top + 4.dp.toPx()),
        size = Size(capsuleW, capsuleH),
        cornerRadius = CornerRadius(capsuleH / 2f)
    )

    // 3. Capsule Body
    val capsuleColors = when (skin) {
        CapsuleSkin.CREAM_CERAMIC -> listOf(
            Color(0xFFFAF6EE),
            Color(0xFFEDE6D8),
            Color(0xFFD5CCB9)
        )
        CapsuleSkin.MATTE_OLIVE -> listOf(
            Color(0xFF565D45),
            Color(0xFF424835),
            Color(0xFF2C3124)
        )
    }
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = capsuleColors,
            startY = top,
            endY = top + capsuleH
        ),
        topLeft = Offset(left, top),
        size = Size(capsuleW, capsuleH),
        cornerRadius = CornerRadius(capsuleH / 2f)
    )

    // Top hammer slot cutout
    drawRoundRect(
        color = Color(0xFF1A1B1D),
        topLeft = Offset(centerX - 8.dp.toPx(), top + 1.5.dp.toPx()),
        size = Size(16.dp.toPx(), 3.dp.toPx()),
        cornerRadius = CornerRadius(1.5.dp.toPx())
    )

    // 4. Three Status LEDs (Green, Amber, Red)
    val ledY = railY + 1.dp.toPx()
    val ledRadius = 3.2.dp.toPx()
    val ledStartX = left + 18.dp.toPx()
    val ledSpacing = 10.dp.toPx()

    // Green LED (always active)
    drawCircle(
        color = Color(0xFF4ADE80),
        radius = ledRadius,
        center = Offset(ledStartX, ledY)
    )
    // Amber LED (glows near margin)
    drawCircle(
        color = if (isNearMargin) Color(0xFFF59E0B) else Color(0xFF4A3820),
        radius = ledRadius,
        center = Offset(ledStartX + ledSpacing, ledY)
    )
    // Red LED (glows at margin)
    drawCircle(
        color = if (isAtMargin) Color(0xFFEF4444) else Color(0xFF522727),
        radius = ledRadius,
        center = Offset(ledStartX + ledSpacing * 2f, ledY)
    )
}
