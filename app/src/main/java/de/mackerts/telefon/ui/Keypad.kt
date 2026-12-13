package de.mackerts.telefon.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KEYS = listOf(
    listOf('1' to "", '2' to "ABC", '3' to "DEF"),
    listOf('4' to "GHI", '5' to "JKL", '6' to "MNO"),
    listOf('7' to "PQRS", '8' to "TUV", '9' to "WXYZ"),
    listOf('*' to "", '0' to "+", '#' to ""),
)

/** 4x3 keypad with round keys. */
@Composable
fun Keypad(
    keyColor: Color,
    pressedColor: Color,
    onDown: (Char) -> Unit,
    onUp: (Char) -> Unit = {},
    onLongPress: (Char) -> Boolean = { false },
    keySize: Dp = 78.dp,
    hSpacing: Dp = 26.dp,
    vSpacing: Dp = 16.dp,
    digitWeight: FontWeight = FontWeight.Normal,
    letterColor: Color = Color.White,
    digitColor: Color = Color.White,
) {
    Column(verticalArrangement = Arrangement.spacedBy(vSpacing), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(hSpacing)) {
                row.forEach { (digit, letters) ->
                    KeypadKey(digit, letters, keyColor, pressedColor, keySize, digitWeight, letterColor, digitColor, onDown, onUp, onLongPress)
                }
            }
        }
    }
}

@Composable
private fun KeypadKey(
    digit: Char, letters: String, color: Color, pressedColor: Color, size: Dp,
    digitWeight: FontWeight, letterColor: Color, digitColor: Color,
    onDown: (Char) -> Unit, onUp: (Char) -> Unit, onLongPress: (Char) -> Boolean,
) {
    var pressed by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    // The gesture detector lives across recompositions, so it must always
    // call the *latest* callbacks (otherwise it works on a stale number).
    val down by rememberUpdatedState(onDown)
    val up by rememberUpdatedState(onUp)
    val long by rememberUpdatedState(onLongPress)
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(stiffness = 900f), label = "keyScale")

    Box(
        Modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(if (pressed) pressedColor else color)
            .pointerInput(digit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        down(digit)
                        tryAwaitRelease()
                        pressed = false
                        up(digit)
                    },
                    onLongPress = {
                        if (long(digit)) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val isSymbol = digit == '*' || digit == '#'
            Text(
                digit.toString(),
                color = digitColor,
                fontSize = if (isSymbol) 36.sp else 34.sp,
                fontWeight = digitWeight,
                lineHeight = 36.sp,
            )
            if (letters.isNotEmpty()) {
                Text(letters, color = letterColor, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp, lineHeight = 11.sp)
            } else if (!isSymbol) {
                Text(" ", fontSize = 10.sp, lineHeight = 11.sp)
            }
        }
    }
}
