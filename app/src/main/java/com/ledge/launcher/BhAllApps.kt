package com.ledge.launcher

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllAppsGrid(
    apps: List<AppItem>,
    style: Int,
    pal: Pal,
    onOpen: (AppItem) -> Unit,
    onClose: () -> Unit,
    onSettings: () -> Unit = {},
    onMenu: (AppItem) -> Unit = {}
) {
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var menuOpen by remember { mutableStateOf(false) }
    val shown = if (query.isBlank()) apps
        else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }

    // Back closes the search first, then the page
    BackHandler {
        if (searching) { searching = false; query = "" } else onClose()
    }
    val closeByPull = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y > 0f) {
                    pulled += available.y
                    if (pulled > 90f) { pulled = 0f; onClose() }
                } else {
                    pulled = 0f
                }
                return Offset.Zero
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }
            .padding(top = 44.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(66.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searching) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 20.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.weight(1f).padding(start = 24.dp).focusRequester(focus),
                    decorationBox = { field ->
                        Box {
                            if (query.isEmpty()) BasicText(
                                "Search apps...",
                                style = TextStyle(color = Color.White.copy(alpha = 0.4f), fontSize = 20.sp)
                            )
                            field()
                        }
                    }
                )
                BasicText(
                    "✕",
                    style = TextStyle(color = Color.White, fontSize = 20.sp),
                    modifier = Modifier
                        .clickable { searching = false; query = "" }
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                )
            } else {
                BasicText(
                    "All apps",
                    style = TextStyle(color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light),
                    modifier = Modifier.weight(1f).padding(start = 24.dp)
                )
                // Thin white magnifier
                Box(Modifier.clickable { searching = true }.padding(12.dp)) {
                    Canvas(Modifier.size(22.dp)) {
                        val w = size.width
                        val line = 1.6.dp.toPx()
                        drawCircle(Color.White, w * 0.34f, Offset(w * 0.42f, w * 0.42f), style = Stroke(line))
                        drawLine(Color.White, Offset(w * 0.67f, w * 0.67f), Offset(w * 0.92f, w * 0.92f), line, StrokeCap.Round)
                    }
                }
                Box {
                    BasicText(
                        "⋮",
                        style = TextStyle(color = Color.White, fontSize = 26.sp),
                        modifier = Modifier.clickable { menuOpen = true }
                            .padding(start = 12.dp, end = 24.dp, top = 12.dp, bottom = 12.dp)
                    )
                    if (menuOpen) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            offset = IntOffset(-40, 130),
                            onDismissRequest = { menuOpen = false }
                        ) {
                            BasicText(
                                "Settings",
                                style = TextStyle(color = Color.White, fontSize = 16.sp),
                                modifier = Modifier
                                    .background(Color(0xFF1C1C1C), RoundedCornerShape(12.dp))
                                    .clickable { menuOpen = false; onSettings() }
                                    .padding(horizontal = 22.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.fillMaxSize().nestedScroll(closeByPull),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            items(shown.size, key = { shown[it].pkg + "/" + shown[it].cls }) { i ->
                val a = shown[i]
                Column(
                                        Modifier.fillMaxWidth()
                        .combinedClickable(onClick = { onOpen(a) }, onLongClick = { onMenu(a) })
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BhAllAppsIcon(a, style, pal)
                    BasicText(
                        a.label,
                        style = TextStyle(
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}
