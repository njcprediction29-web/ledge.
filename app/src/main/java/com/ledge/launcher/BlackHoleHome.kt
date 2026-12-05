package com.ledge.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// true = use the fixed Black Hole home, false = old scrolling list
const val BH_FIXED = true

// small white clock like the reference, e.g. "TUE 7:25"
@Composable
private fun BhMiniClock() {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000)
        }
    }
    val text = SimpleDateFormat("EEE  h:mm", Locale.getDefault()).format(now).uppercase()
    BasicText(
        text,
        style = TextStyle(color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
    )
}

@Composable
fun BlackHoleHome(
    top: Dp, startPad: Dp, endPad: Dp,
    clock: @Composable () -> Unit,
    panel: @Composable () -> Unit,
    topRight: @Composable () -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val h = maxHeight
        // small clock row at the top-left
        Box(
            Modifier.align(Alignment.TopStart)
                .padding(top = top + 10.dp, start = startPad, end = endPad)
        ) {
                        clock()
        }        // small weather at the top-right
        Box(
            Modifier.align(Alignment.TopEnd)
                .padding(top = top + 10.dp, end = endPad)
        ) { topRight() }
        // weather panel right under the black hole
        Box(
            Modifier.align(Alignment.TopStart)
                .fillMaxWidth()
                .offset(y = h * 0.54f)
                .padding(start = startPad, end = endPad)
        ) { panel() }
    }
}
