package com.typeday.journal.ui.typewriter

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import com.typeday.journal.R
import com.typeday.journal.data.local.CapsuleSkin
import com.typeday.journal.data.local.PaperTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

@Composable
fun TypewriterMachineCanvas(
    epochDay: Long,
    text: String,
    selectionIndex: Int,
    strikeTrigger: Long,
    paperTheme: PaperTheme,
    capsuleSkin: CapsuleSkin,
    lampLight: Float,
    lampSpread: Float,
    lampReach: Float,
    onPaperTap: () -> Unit,
    onKnobDraggedToColumn: (targetCol: Int, maxCols: Int, commitPadding: Boolean) -> Unit,
    onMaxColsMeasured: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val fontSizePx = with(density) { 18.sp.toPx() }
    val lineHeightPx = with(density) { 29.dp.toPx() }
    val horizontalPaddingPx = with(density) { 28.dp.toPx() }

    val typewriterTypeface = remember(context) {
        ResourcesCompat.getFont(context, R.font.typewriter_mono) ?: Typeface.MONOSPACE
    }

    val textPaint = remember(fontSizePx, typewriterTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typewriterTypeface
            textSize = fontSizePx
        }
    }
    val bleedPaint = remember(fontSizePx, typewriterTypeface) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = typewriterTypeface
            textSize = fontSizePx
        }
    }
    val charAdvance = remember(textPaint) { textPaint.measureText("n").coerceAtLeast(10f) * 1.06f }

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

    val (dateHeaderText, dayHeaderText) = remember(epochDay) {
        val date = LocalDate.ofEpochDay(epochDay)
        val dateStr = date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.getDefault()))
            .uppercase(Locale.getDefault())
        val dayStr = date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
            .uppercase(Locale.getDefault())
        dateStr to dayStr
    }

    val currentOnPaperTap by rememberUpdatedState(onPaperTap)
    val currentOnKnobDraggedToColumn by rememberUpdatedState(onKnobDraggedToColumn)

    var isDraggingKnob by remember { mutableStateOf(false) }
    var dragKnobX by remember { mutableFloatStateOf(0f) }
    var lastRailY by remember { mutableFloatStateOf(0f) }
    var lastCanvasWidth by remember { mutableFloatStateOf(0f) }
    var lastMaxCols by remember { mutableIntStateOf(30) }
    var lastLineLength by remember { mutableIntStateOf(0) }
    var lastReportedCol by remember { mutableIntStateOf(-1) }
    val capsuleTargetX = remember { mutableFloatStateOf(0f) }

    fun maxRailX(): Float {
        val railEndX = horizontalPaddingPx + lastMaxCols * charAdvance
        val canvasMaxX = (lastCanvasWidth - horizontalPaddingPx).coerceAtLeast(horizontalPaddingPx)
        return railEndX.coerceIn(horizontalPaddingPx, canvasMaxX)
    }

    fun columnForKnobX(x: Float): Int {
        return ((x - horizontalPaddingPx) / charAdvance)
            .roundToInt()
            .coerceIn(0, lastMaxCols)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { currentOnPaperTap() }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        if (abs(startOffset.y - lastRailY) <= 56.dp.toPx()) {
                            isDraggingKnob = true
                            val maxX = maxRailX()
                            val grabThreshold = 52.dp.toPx()
                            val initialX = if (abs(startOffset.x - capsuleTargetX.floatValue) <= grabThreshold) {
                                capsuleTargetX.floatValue
                            } else {
                                startOffset.x
                            }
                            dragKnobX = initialX.coerceIn(horizontalPaddingPx, maxX)
                            val targetCol = columnForKnobX(dragKnobX)
                            lastReportedCol = targetCol
                            if (targetCol <= lastLineLength) {
                                currentOnKnobDraggedToColumn(targetCol, lastMaxCols, false)
                            }
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (isDraggingKnob) {
                            change.consume()
                            val maxX = maxRailX()
                            dragKnobX = (dragKnobX + dragAmount).coerceIn(horizontalPaddingPx, maxX)
                            val targetCol = columnForKnobX(dragKnobX)
                            if (targetCol != lastReportedCol) {
                                lastReportedCol = targetCol
                                if (targetCol <= lastLineLength) {
                                    currentOnKnobDraggedToColumn(targetCol, lastMaxCols, false)
                                }
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDraggingKnob) {
                            val targetCol = columnForKnobX(dragKnobX)
                            val snappedX = (horizontalPaddingPx + targetCol * charAdvance)
                                .coerceIn(horizontalPaddingPx, maxRailX())
                            capsuleTargetX.floatValue = snappedX
                            isDraggingKnob = false
                            lastReportedCol = -1
                            currentOnKnobDraggedToColumn(targetCol, lastMaxCols, true)
                        }
                    },
                    onDragCancel = {
                        isDraggingKnob = false
                        lastReportedCol = -1
                    }
                )
            }
    ) {
        val animatedCapsuleX by animateFloatAsState(
            targetValue = if (isDraggingKnob) dragKnobX else capsuleTargetX.floatValue,
            animationSpec = spring(
                dampingRatio = if (isDraggingKnob) 1.0f else 0.78f,
                stiffness = if (isDraggingKnob) 1800f else 460f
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
            label = "typeday_scroll"
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val usableWidth = (w - horizontalPaddingPx * 2).coerceAtLeast(charAdvance * 16)
            val maxCols = (usableWidth / charAdvance).toInt().coerceIn(18, 42)
            val docLayout = TypewriterLayoutEngine.layout(text, selectionIndex, maxCols)

            val railY = h * 0.70f
            lastRailY = railY
            lastCanvasWidth = w
            if (lastMaxCols != maxCols) {
                lastMaxCols = maxCols
                onMaxColsMeasured(maxCols)
            }
            lastLineLength = docLayout.lines[docLayout.cursorLine].text.length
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

                // 3.5 Typewritten Date & Day at Top-Right of Sheet (same size & ink physics as journal text)
                val baseInk = if (paperTheme == PaperTheme.DAY) {
                    Color(0xFF1F1D1A)
                } else {
                    Color(0xFFEBE5D8)
                }
                val headerInk = baseInk.copy(alpha = 0.78f)
                val headerTopY = 34.dp.toPx()
                val headerRightX = w - horizontalPaddingPx

                drawInkedTypewriterLine(
                    line = dateHeaderText,
                    lineIndex = -3,
                    startX = headerRightX - dateHeaderText.length * charAdvance,
                    baselineY = headerTopY,
                    charAdvance = charAdvance,
                    baseInkColor = headerInk,
                    isNight = paperTheme == PaperTheme.NIGHT,
                    lightOriginX = animatedCapsuleX,
                    lightOriginY = railY,
                    lampLight = lampLight,
                    textPaint = textPaint,
                    bleedPaint = bleedPaint
                )
                drawInkedTypewriterLine(
                    line = dayHeaderText,
                    lineIndex = -2,
                    startX = headerRightX - dayHeaderText.length * charAdvance,
                    baselineY = headerTopY + lineHeightPx * 0.85f,
                    charAdvance = charAdvance,
                    baseInkColor = headerInk,
                    isNight = paperTheme == PaperTheme.NIGHT,
                    lightOriginX = animatedCapsuleX,
                    lightOriginY = railY,
                    lampLight = lampLight,
                    textPaint = textPaint,
                    bleedPaint = bleedPaint
                )
                val headerBottomY = headerTopY + lineHeightPx * 1.1f

                // 4. Ghosted prompt when sheet is empty
                if (text.isEmpty()) {
                    val promptPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = typewriterTypeface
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

                for (lineIndex in docLayout.lines.indices) {
                    val lineOffset = lineIndex - animatedScrollLine
                    val baselineY = activeBaselineY + lineOffset * lineHeightPx
                    if (baselineY < headerBottomY + 12.dp.toPx() || baselineY > railY - 8.dp.toPx()) continue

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

                // 6. Brushed Steel Horizontal Rail + Escapement Rack + Paper Bail
                drawSteelRail(railY, w, charAdvance, horizontalPaddingPx)

                // 7. T-Shaped Striker Hammer + Clear-Glass Print-Head Capsule (Exposed Internals)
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

        val charStr = ch.toString()
        val glyphW = textPaint.measureText(charStr)
        val cellCenterOffset = ((charAdvance - glyphW) / 2f).coerceAtLeast(0f)
        val charX = startX + col * charAdvance + cellCenterOffset + dx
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

private fun DrawScope.drawSteelRail(
    railY: Float,
    width: Float,
    charAdvance: Float,
    horizontalPadding: Float
) {
    val railHeight = 14.dp.toPx()
    val top = railY - railHeight / 2f

    // 1. Subtle paper-bail ruler bar above the rail with character tick graduations
    val rulerY = railY - 19.dp.toPx()
    drawLine(
        color = Color(0x456B6E73),
        start = Offset(horizontalPadding, rulerY),
        end = Offset(width - horizontalPadding, rulerY),
        strokeWidth = 1.dp.toPx()
    )
    var tickX = horizontalPadding
    var col = 0
    while (tickX <= width - horizontalPadding) {
        val tickH = if (col % 5 == 0) 4.dp.toPx() else 2.dp.toPx()
        drawLine(
            color = Color(0x5575787D),
            start = Offset(tickX, rulerY - tickH),
            end = Offset(tickX, rulerY),
            strokeWidth = 0.8.dp.toPx()
        )
        tickX += charAdvance
        col++
    }

    // 2. Soft feathered drop shadow under rail (no hard edge)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0x28000000),
                Color(0x12000000),
                Color.Transparent
            ),
            startY = top + railHeight,
            endY = top + railHeight + 10.dp.toPx()
        ),
        topLeft = Offset(0f, top + railHeight),
        size = Size(width, 10.dp.toPx())
    )

    // 3. Brushed metallic cylinder gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF4F5459),
                Color(0xFF8C929A),
                Color(0xFF33373B),
                Color(0xFF17191C)
            ),
            startY = top,
            endY = top + railHeight
        ),
        topLeft = Offset(0f, top),
        size = Size(width, railHeight)
    )

    // Specular highlight line along top of steel rail
    drawLine(
        color = Color(0x55FFFFFF),
        start = Offset(0f, top + 2.dp.toPx()),
        end = Offset(width, top + 2.dp.toPx()),
        strokeWidth = 0.8.dp.toPx()
    )

    // 4. Machined escapement rack teeth along bottom edge of rail
    val toothStep = 5.dp.toPx()
    var tx = 18.dp.toPx()
    while (tx < width - 18.dp.toPx()) {
        drawRect(
            color = Color(0xFF232629),
            topLeft = Offset(tx, top + railHeight),
            size = Size(2.2.dp.toPx(), 2.dp.toPx())
        )
        tx += toothStep
    }

    // 5. Knurled left & right typeday knobs / end-caps
    val capW = 14.dp.toPx()
    val capH = 24.dp.toPx()
    val capTop = railY - capH / 2f
    for (capX in listOf(-2.dp.toPx(), width - capW + 2.dp.toPx())) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF34383D), Color(0xFF1B1D20), Color(0xFF0E1012)),
                startY = capTop,
                endY = capTop + capH
            ),
            topLeft = Offset(capX, capTop),
            size = Size(capW, capH),
            cornerRadius = CornerRadius(4.dp.toPx())
        )
        // Knurl ridges
        for (i in 1..4) {
            val ry = capTop + i * (capH / 5f)
            drawLine(
                color = Color(0x40FFFFFF),
                start = Offset(capX + 2.dp.toPx(), ry),
                end = Offset(capX + capW - 2.dp.toPx(), ry),
                strokeWidth = 0.8.dp.toPx()
            )
        }
    }
}

private fun DrawScope.drawCapsuleAndHammer(
    centerX: Float,
    railY: Float,
    hammerExtension: Float,
    skin: CapsuleSkin,
    isNearMargin: Boolean,
    isAtMargin: Boolean
) {
    val capsuleW = 70.dp.toPx()
    val capsuleH = 30.dp.toPx()
    val left = centerX - capsuleW / 2f
    val top = railY - capsuleH / 2f
    val radius = CornerRadius(capsuleH / 2f)

    // 1. T-Shaped Striker Hammer & Typebar Guide Fork emerging from top slot
    val restStem = 10.dp.toPx()
    val strikeTravel = 13.dp.toPx() * hammerExtension
    val stemHeight = restStem + strikeTravel
    val stemW = 3.2.dp.toPx()
    val headW = 15.dp.toPx()
    val headH = 4.dp.toPx()

    val hammerBaseY = top + 3.dp.toPx()
    val hammerTopY = hammerBaseY - stemHeight

    // Guide fork prongs flanking the hammer slot
    drawRect(
        color = Color(0xFF6B7076),
        topLeft = Offset(centerX - 5.5.dp.toPx(), top - 3.dp.toPx()),
        size = Size(1.6.dp.toPx(), 4.5.dp.toPx())
    )
    drawRect(
        color = Color(0xFF6B7076),
        topLeft = Offset(centerX + 3.9.dp.toPx(), top - 3.dp.toPx()),
        size = Size(1.6.dp.toPx(), 4.5.dp.toPx())
    )

    // Hammer steel stem
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFF7D8288), Color(0xFFD5D9DE), Color(0xFF63676C)),
            startX = centerX - stemW / 2f,
            endX = centerX + stemW / 2f
        ),
        topLeft = Offset(centerX - stemW / 2f, hammerTopY),
        size = Size(stemW, stemHeight)
    )
    // Hammer T-head
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2B2E31), Color(0xFF7C8288), Color(0xFF1F2225)),
            startY = hammerTopY - headH / 2f,
            endY = hammerTopY + headH / 2f
        ),
        topLeft = Offset(centerX - headW / 2f, hammerTopY - headH / 2f),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(1.8.dp.toPx())
    )

    // 2. Soft Multi-Layer Feathered Ambient Shadow (no hard edges)
    val shadowLayers = listOf(
        Triple(8.dp.toPx(), 6.dp.toPx(), 0.06f),
        Triple(5.dp.toPx(), 4.dp.toPx(), 0.10f),
        Triple(2.5.dp.toPx(), 2.5.dp.toPx(), 0.14f)
    )
    for ((expand, offsetY, alpha) in shadowLayers) {
        drawRoundRect(
            color = Color.Black.copy(alpha = alpha),
            topLeft = Offset(left - expand / 2f, top + offsetY),
            size = Size(capsuleW + expand, capsuleH + expand * 0.6f),
            cornerRadius = CornerRadius((capsuleH + expand) / 2f)
        )
    }

    // 3. Clear-Glass Capsule Internals (Clipped inside the capsule)
    val capsulePath = Path().apply {
        addRoundRect(
            androidx.compose.ui.geometry.RoundRect(
                left = left,
                top = top,
                right = left + capsuleW,
                bottom = top + capsuleH,
                cornerRadius = radius
            )
        )
    }

    clipPath(capsulePath) {
        // Inner dark anodized chassis / PCB backplate
        val innerBg = when (skin) {
            CapsuleSkin.CREAM_CERAMIC -> Color(0xBA222427)
            CapsuleSkin.MATTE_OLIVE -> Color(0xC81E231A)
        }
        drawRect(color = innerBg, topLeft = Offset(left, top), size = Size(capsuleW, capsuleH))

        // Internal steel guide rod passing through the glass
        drawRect(
            color = Color(0x4D9DA3AA),
            topLeft = Offset(left, railY - 3.dp.toPx()),
            size = Size(capsuleW, 6.dp.toPx())
        )

        // Miniature copper solenoid coil (drives the hammer)
        val coilLeft = centerX - 7.5.dp.toPx()
        val coilTop = top + 5.dp.toPx()
        val coilW = 15.dp.toPx()
        val coilH = 9.dp.toPx()
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFB87333), Color(0xFFE09F5A), Color(0xFF7A481E)),
                startY = coilTop,
                endY = coilTop + coilH
            ),
            topLeft = Offset(coilLeft, coilTop),
            size = Size(coilW, coilH),
            cornerRadius = CornerRadius(1.5.dp.toPx())
        )
        for (wIdx in 1..3) {
            val wx = coilLeft + wIdx * (coilW / 4f)
            drawLine(
                color = Color(0x663B210B),
                start = Offset(wx, coilTop),
                end = Offset(wx, coilTop + coilH),
                strokeWidth = 0.7.dp.toPx()
            )
        }

        // Micro return spring under the coil
        val springY = coilTop + coilH + 1.5.dp.toPx()
        for (sIdx in 0..2) {
            drawLine(
                color = Color(0xFFB0B5BC),
                start = Offset(centerX - 3.dp.toPx(), springY + sIdx * 2.dp.toPx()),
                end = Offset(centerX + 3.dp.toPx(), springY + (sIdx + 0.5f) * 2.dp.toPx()),
                strokeWidth = 0.85.dp.toPx()
            )
        }

        // Signature safety-orange insulated wire routing inside the glass
        val orangeWire = Path().apply {
            moveTo(left + 9.dp.toPx(), railY + 7.dp.toPx())
            cubicTo(
                left + 19.dp.toPx(), railY + 10.dp.toPx(),
                centerX - 13.dp.toPx(), top + 7.dp.toPx(),
                coilLeft, coilTop + coilH / 2f
            )
        }
        drawPath(
            path = orangeWire,
            color = Color(0xFFFF6B2B),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.4.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        // Secondary fine teal wire to the right terminal
        val rightWire = Path().apply {
            moveTo(coilLeft + coilW, coilTop + coilH / 2f)
            cubicTo(
                centerX + 13.dp.toPx(), top + 8.dp.toPx(),
                left + capsuleW - 16.dp.toPx(), railY + 7.dp.toPx(),
                left + capsuleW - 8.dp.toPx(), railY + 3.dp.toPx()
            )
        }
        drawPath(
            path = rightWire,
            color = Color(0xFF4FD1C5),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.0.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        // Tiny gold PCB solder pads on the right side
        for (padY in listOf(railY - 4.5.dp.toPx(), railY + 3.dp.toPx())) {
            drawCircle(
                color = Color(0xFFD4AF37),
                radius = 1.4.dp.toPx(),
                center = Offset(left + capsuleW - 10.dp.toPx(), padY)
            )
        }

        // Three Status LEDs (Green, Amber, Red) with soft glow
        val ledY = railY - 0.5.dp.toPx()
        val ledRadius = 2.0.dp.toPx()
        val ledStartX = left + 11.dp.toPx()
        val ledSpacing = 6.dp.toPx()

        drawCircle(color = Color(0x444ADE80), radius = ledRadius * 2.1f, center = Offset(ledStartX, ledY))
        drawCircle(color = Color(0xFF4ADE80), radius = ledRadius, center = Offset(ledStartX, ledY))

        if (isNearMargin) {
            drawCircle(color = Color(0x44F59E0B), radius = ledRadius * 2.1f, center = Offset(ledStartX + ledSpacing, ledY))
        }
        drawCircle(
            color = if (isNearMargin) Color(0xFFF59E0B) else Color(0xFF4A3820),
            radius = ledRadius,
            center = Offset(ledStartX + ledSpacing, ledY)
        )

        if (isAtMargin) {
            drawCircle(color = Color(0x44EF4444), radius = ledRadius * 2.1f, center = Offset(ledStartX + ledSpacing * 2f, ledY))
        }
        drawCircle(
            color = if (isAtMargin) Color(0xFFEF4444) else Color(0xFF522727),
            radius = ledRadius,
            center = Offset(ledStartX + ledSpacing * 2f, ledY)
        )

        // 4. Realistic Curved Optical Glass Reflections
        // Upper dome specular sheen
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0x52FFFFFF),
                    0.28f to Color(0x1CFFFFFF),
                    0.55f to Color.Transparent,
                    0.85f to Color(0x0DFFFFFF),
                    1.0f to Color(0x30FFFFFF)
                ),
                startY = top,
                endY = top + capsuleH
            ),
            topLeft = Offset(left, top),
            size = Size(capsuleW, capsuleH)
        )

        // Soft curved primary glass glint
        val primaryGlint = Path().apply {
            moveTo(left + 10.dp.toPx(), top + 2.5.dp.toPx())
            quadraticTo(
                centerX, top + 0.5.dp.toPx(),
                left + capsuleW - 12.dp.toPx(), top + 2.5.dp.toPx()
            )
        }
        drawPath(
            path = primaryGlint,
            color = Color(0x66FFFFFF),
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 1.6.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        )

        // Feathered diagonal glass highlight
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.Transparent,
                    0.38f to Color.Transparent,
                    0.46f to Color(0x22FFFFFF),
                    0.52f to Color(0x0BFFFFFF),
                    0.62f to Color.Transparent,
                    1.0f to Color.Transparent
                ),
                start = Offset(left, top),
                end = Offset(left + capsuleW, top + capsuleH)
            ),
            topLeft = Offset(left, top),
            size = Size(capsuleW, capsuleH)
        )
    }

    // 5. Crisp Optical Glass Rim & 4 Micro Corner Screws
    drawRoundRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xCCFFFFFF),
                Color(0x45FFFFFF),
                Color(0x8CFFFFFF)
            ),
            startY = top,
            endY = top + capsuleH
        ),
        topLeft = Offset(left, top),
        size = Size(capsuleW, capsuleH),
        cornerRadius = radius,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.0.dp.toPx())
    )

    val screwColor = Color(0xFF9EA4AC)
    for (sx in listOf(left + 8.dp.toPx(), left + capsuleW - 8.dp.toPx())) {
        for (sy in listOf(top + 5.5.dp.toPx(), top + capsuleH - 5.5.dp.toPx())) {
            drawCircle(color = screwColor, radius = 1.0.dp.toPx(), center = Offset(sx, sy))
        }
    }
}
