package com.ledge.launcher

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// true = use the fixed Black Hole home, false = old scrolling list
const val BH_FIXED = true

@Composable
fun BlackHoleHome(
    top: Dp, startPad: Dp, endPad: Dp,
    clock: @Composable () -> Unit,
    panel: @Composable () -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val h = maxHeight
        // small clock row at the top-left
        Box(
            Modifier.align(Alignment.TopStart)
                .padding(top = top + 10.dp, start = startPad, end = endPad)
        ) { clock() }
        // weather panel right under the black hole
        Box(
            Modifier.align(Alignment.TopStart)
                .fillMaxWidth()
                .offset(y = h * 0.53f)
                .padding(start = startPad, end = endPad)
        ) { panel() }
    }
}
