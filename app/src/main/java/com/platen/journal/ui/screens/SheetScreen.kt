package com.platen.journal.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.platen.journal.data.local.CapsuleSkin
import com.platen.journal.data.local.PaperTheme
import com.platen.journal.ui.typewriter.TypewriterLayoutEngine
import com.platen.journal.ui.typewriter.TypewriterMachineCanvas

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
    onLampChanged: (light: Float, spread: Float, reach: Float) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var tfValue by remember(epochDay) {
        mutableStateOf(TextFieldValue(content, TextRange(content.length)))
    }
    LaunchedEffect(content) {
        if (tfValue.text != content) {
            tfValue = TextFieldValue(content, TextRange(content.length))
        }
    }

    // Paper + Typewriter Machine
    Box(
        modifier = Modifier.fillMaxSize()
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
                epochDay = epochDay,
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
                onKnobDraggedToColumn = { targetCol, maxCols ->
                    val layout = TypewriterLayoutEngine.layout(content, tfValue.selection.end, maxCols)
                    val line = layout.lines[layout.cursorLine]
                    val clampedCol = targetCol.coerceIn(0, line.text.length)
                    val newIdx = (line.startIndexInSource + clampedCol).coerceIn(0, content.length)
                    tfValue = tfValue.copy(selection = TextRange(newIdx))
                },
                modifier = Modifier.fillMaxSize()
            )
    }
}
