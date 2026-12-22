package com.platen.journal.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.journal.data.local.CapsuleSkin
import com.platen.journal.data.local.PaperTheme
import com.platen.journal.ui.typewriter.ShareCardExporter
import com.platen.journal.ui.typewriter.TypewriterLayoutEngine
import com.platen.journal.ui.typewriter.TypewriterMachineCanvas
import kotlin.math.roundToInt

@Composable
fun SheetScreen(
    epochDay: Long,
    content: String,
    paperTheme: PaperTheme,
    capsuleSkin: CapsuleSkin,
    lampLight: Float,
    lampSpread: Float,
    lampReach: Float,
    strikeTrigger: Long,
    onTextEdited: (newText: String, cursorCol: Int, maxCols: Int) -> Unit,
    onToggleTheme: () -> Unit,
    onLampChanged: (light: Float, spread: Float, reach: Float) -> Unit,
    onOpenArchive: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var showLampSliders by remember { mutableStateOf(false) }

    var tfValue by remember(epochDay) {
        mutableStateOf(TextFieldValue(content, TextRange(content.length)))
    }
    LaunchedEffect(content) {
        if (tfValue.text != content) {
            tfValue = TextFieldValue(content, TextRange(content.length))
        }
    }

    LaunchedEffect(epochDay) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Minimal Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenArchive) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Folio Archive",
                    tint = Color(0xFFA8A39A)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${content.length} / 3 000",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Color(0xFF8C877E),
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            IconButton(
                onClick = { ShareCardExporter.sharePlainText(context, epochDay, content) }
            ) {
                Icon(
                    imageVector = Icons.Outlined.IosShare,
                    contentDescription = "Share sheet",
                    tint = Color(0xFFA8A39A),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Paper + Typewriter Machine
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            // Hidden IME bridge driving the typewriter
            BasicTextField(
                value = tfValue,
                onValueChange = { updated ->
                    tfValue = updated
                    val maxCols = 30
                    val layout = TypewriterLayoutEngine.layout(
                        updated.text,
                        updated.selection.end,
                        maxCols
                    )
                    onTextEdited(updated.text, layout.cursorCol, maxCols)
                },
                textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                cursorBrush = SolidColor(Color.Transparent),
                modifier = Modifier
                    .size(1.dp)
                    .alpha(0f)
                    .focusRequester(focusRequester)
            )

            TypewriterMachineCanvas(
                text = content,
                selectionIndex = tfValue.selection.end,
                strikeTrigger = strikeTrigger,
                paperTheme = paperTheme,
                capsuleSkin = capsuleSkin,
                lampLight = lampLight,
                lampSpread = lampSpread,
                lampReach = lampReach,
                onPaperTap = {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                },
                modifier = Modifier.fillMaxSize()
            )

            // Night Lamp Controls (when in Night mode & expanded)
            androidx.compose.animation.AnimatedVisibility(
                visible = paperTheme == PaperTheme.NIGHT && showLampSliders,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp, start = 16.dp, end = 58.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LampMiniSlider(
                        label = "LIGHT",
                        valueText = if (lampLight < 0.4f) "Low" else if (lampLight < 0.75f) "Med" else "High",
                        value = lampLight,
                        onValueChange = { onLampChanged(it, lampSpread, lampReach) },
                        modifier = Modifier.weight(1f)
                    )
                    LampMiniSlider(
                        label = "SPREAD",
                        valueText = "${(60 + lampSpread * 120).roundToInt()}°",
                        value = lampSpread,
                        onValueChange = { onLampChanged(lampLight, it, lampReach) },
                        modifier = Modifier.weight(1f)
                    )
                    LampMiniSlider(
                        label = "REACH",
                        valueText = "${(100 + lampReach * 150).roundToInt()}%",
                        value = lampReach,
                        onValueChange = { onLampChanged(lampLight, lampSpread, it) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Day / Night Lamp Toggle (bottom right of paper)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (paperTheme == PaperTheme.NIGHT) {
                    Text(
                        text = if (showLampSliders) "HIDE" else "LAMP",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = Color(0xFF8E887B),
                        modifier = Modifier
                            .clickable { showLampSliders = !showLampSliders }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WbSunny,
                        contentDescription = "Toggle Day/Night Lamp",
                        tint = if (paperTheme == PaperTheme.DAY) {
                            Color(0xFF3E3A34)
                        } else {
                            Color(0xFFE5D7BC)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LampMiniSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = Color(0xFF9A9386)
            )
            Text(
                text = valueText,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = Color(0xFFD5CCB8)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.2f..1f,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFE8DFCE),
                activeTrackColor = Color(0xFF8C8577),
                inactiveTrackColor = Color(0xFF3A3834)
            ),
            modifier = Modifier.height(22.dp)
        )
    }
}
